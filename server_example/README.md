## Setup

1. Set the `TOKEN` in `server.py` to match the token in your Android app.
2. Ensure `wake_pc.sh` is executable:

```bash
chmod +x wake_pc.sh
```

3. Edit `wake_pc.sh` to include the MAC address of the target PC.
4. Run the Flask server:

```bash
python3 server.py
```

5. Ensure your firewall allows incoming connections on port 8080 (or your chosen port) if you want devices outside the server host to send requests.

## Routes

All need `Authorization: Bearer <TOKEN>`.

| Route | Does |
|---|---|
| `POST /wake` | runs `/opt/wake_pc.sh` |
| `POST /palworld/start` | `systemctl --no-block start palworld` |
| `POST /palworld/stop` | REST API world save, then `systemctl --no-block stop palworld` |
| `GET /palworld/status` | `systemctl is-active palworld` |
| `GET /palworld/info` | REST API metrics + player list (JSON) |
| `GET /palworld/logs` | streams `journalctl -u palworld -f` |

### Palworld permissions

The user running `server.py` needs passwordless sudo for start/stop only (replace `nuc` with that user):

```bash
echo 'nuc ALL=(root) NOPASSWD: /usr/bin/systemctl --no-block start palworld, /usr/bin/systemctl --no-block stop palworld' \
  | sudo tee /etc/sudoers.d/palworld && sudo chmod 440 /etc/sudoers.d/palworld && sudo visudo -c
```

For logs it must be in the `adm` or `systemd-journal` group.

`/palworld/info` and the save-on-stop need the REST API on. In `PalWorldSettings.ini` set `RESTAPIEnabled=True`, `RESTAPIPort=8212` and an `AdminPassword`, then copy that password into `PALWORLD_ADMIN_PASSWORD`. Edit the ini while the server is stopped. Keep port 8212 closed to the outside.

With `IDLE_SHUTDOWN_SEC` set (default 60), the relay saves and stops Palworld once nobody has been online that long. It checks every 60s, then every 10s once the server is empty. The first `STARTUP_GRACE_SEC` (300) after a start don't count. Needs the REST API and the sudo rule.

## Notes

* This server does not provide authentication beyond the token.
* Only run this on a trusted network, or reach it over Tailscale/WireGuard.
