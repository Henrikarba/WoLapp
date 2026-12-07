from flask import Flask, Response, jsonify, request, abort
import base64
import json
import subprocess
import threading
import time
import urllib.request

# In case you don't know how to make a secure token, ask ChatGPT for relevant commands for your system.
TOKEN = "PUT_YOUR_SECURE_TOKEN_HERE"
PALWORLD_UNIT = "palworld"
# PalWorldSettings.ini: RESTAPIEnabled=True, RESTAPIPort, AdminPassword
PALWORLD_API = "http://127.0.0.1:8212/v1/api"
PALWORLD_ADMIN_PASSWORD = "PUT_PALWORLD_ADMIN_PASSWORD_HERE"
IDLE_SHUTDOWN_SEC = 60  # 0 = off
STARTUP_GRACE_SEC = 300

app = Flask(__name__)
idle_since = None


@app.before_request
def check_token():
    if request.headers.get("Authorization") != f"Bearer {TOKEN}":
        abort(403)


@app.route("/wake", methods=["POST"])
def wake():
    subprocess.run(["/opt/wake_pc.sh"])
    return "OK\n"


def pal_api(path, method="GET", body=None, timeout=5):
    auth = base64.b64encode(f"admin:{PALWORLD_ADMIN_PASSWORD}".encode()).decode()
    req = urllib.request.Request(
        f"{PALWORLD_API}/{path}", method=method,
        data=json.dumps(body).encode() if body is not None else None,
        headers={"Authorization": f"Basic {auth}", "Content-Type": "application/json"},
    )
    with urllib.request.urlopen(req, timeout=timeout) as r:
        raw = r.read()
    return json.loads(raw) if raw.strip() else None


def unit_state():
    r = subprocess.run(["systemctl", "is-active", PALWORLD_UNIT], capture_output=True, text=True)
    return r.stdout.strip()


def systemctl(action):
    # --no-block: start runs a steamcmd update first and can take minutes
    if action == "stop":
        try:
            pal_api("save", method="POST", timeout=20)
        except Exception:
            pass
    return subprocess.run(
        ["sudo", "-n", "/usr/bin/systemctl", "--no-block", action, PALWORLD_UNIT],
        capture_output=True, text=True,
    )


def idle_watcher():
    global idle_since
    while True:
        time.sleep(10 if idle_since else 60)
        try:
            if unit_state() != "active":
                idle_since = None
                continue
            m = pal_api("metrics")
            if m["currentplayernum"] > 0 or m["uptime"] < STARTUP_GRACE_SEC:
                idle_since = None
                continue
            idle_since = idle_since or time.time()
            if time.time() - idle_since >= IDLE_SHUTDOWN_SEC:
                print(f"palworld: nobody online for {IDLE_SHUTDOWN_SEC}s, stopping", flush=True)
                r = systemctl("stop")
                if r.returncode != 0:
                    print(f"palworld: stop failed: {r.stderr.strip()}", flush=True)
                idle_since = None
        except Exception:
            # REST API not up yet (still booting) or unreachable
            idle_since = None


@app.route("/palworld/info")
def palworld_info():
    try:
        shutdown_in = None
        if IDLE_SHUTDOWN_SEC and idle_since:
            shutdown_in = max(0, int(IDLE_SHUTDOWN_SEC - (time.time() - idle_since)))
        return jsonify(
            metrics=pal_api("metrics"),
            players=pal_api("players")["players"],
            idle_shutdown_in=shutdown_in,
        )
    except Exception as e:
        return jsonify(error=str(e)), 503


@app.route("/palworld/<action>", methods=["POST"])
def palworld_ctl(action):
    if action not in ("start", "stop"):
        abort(404)
    r = systemctl(action)
    if r.returncode != 0:
        return r.stderr or "systemctl failed\n", 500
    return "OK\n"


@app.route("/palworld/status")
def palworld_status():
    return unit_state() + "\n"


@app.route("/palworld/logs")
def palworld_logs():
    p = subprocess.Popen(
        ["journalctl", "-u", PALWORLD_UNIT, "-f", "-n", "200", "-o", "cat", "--no-pager"],
        stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=1,
    )

    def stream():
        try:
            for line in p.stdout:
                yield line
        finally:
            p.kill()
            p.wait()

    return Response(stream(), mimetype="text/plain")


if IDLE_SHUTDOWN_SEC:
    threading.Thread(target=idle_watcher, daemon=True).start()
app.run(host="0.0.0.0", port=8080, threaded=True)
