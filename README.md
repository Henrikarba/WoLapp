# WakeApp

A minimal **Wake-on-LAN (WoL) helper app** for Android.

Clicking the button sends a wake request to a server on your local network. For waking devices over the internet, you need a device on the target network to receive and relay the request — no external service is provided.

---

## Features

* Single-button wake request
* Configurable target IP, port, and authorization token
* Stores settings securely using Android’s `EncryptedSharedPreferences`
* Handles common network errors with informative messages

---

## How it works

1. You run a **server/relay** on the target device’s local network that listens for POST requests at `/wake`.
2. Configure the app with the server’s IP, port, and token.
3. Tap the power button to send the wake request.

> ⚠️ Note: The app itself does **not send raw WoL packets**. It relies on a server/relay to forward the wake command to the target device.

---

## Usage

1. Open **Settings** from the menu.
2. Enter the target server’s IP, port, and token.
3. Save settings.
4. Tap the floating power button to send the wake request.

---

## Requirements

* Android device running **API 23+**
* A server/relay on the same network (or a reachable network for remote wake) that handles `/wake` requests

---

## License

This project is open source. Use at your own risk.
