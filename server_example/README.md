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

1. Ensure your firewall allows incoming connections on port 8080 (or your chosen port) if you want devices outside the server host to send requests.

## Notes

* This server does not provide authentication beyond the token.
* Only run this on a trusted network.
* The server executes `wake_pc.sh` to send a Wake-on-LAN packet to the target PC.
