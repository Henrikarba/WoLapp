from flask import Flask, request, abort
import subprocess

# In case you don't know how to make a secure token, ask ChatGPT for relevant commands for your system.
TOKEN = "PUT_YOUR_SECURE_TOKEN_HERE"

app = Flask(__name__)

@app.route("/wake", methods=["POST"])
def wake():
    if request.headers.get("Authorization") != f"Bearer {TOKEN}":
        abort(403)

    subprocess.run(["/opt/wake_pc.sh"])
    return "OK\n"

app.run(host="0.0.0.0", port=8080)
