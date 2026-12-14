"""Signed backup / restore of DEVE's memory file to your own DEVE Cloud server.
Set once in Termux:  export DEVE_CLOUD_URL=https://your-server  DEVE_TOKEN=<same 24+ char token>
The token is never sent; each request carries an HMAC signature that expires in 2 minutes.
"""
import hashlib, hmac, os, time, urllib.request, urllib.parse
URL = os.environ.get("DEVE_CLOUD_URL", "").rstrip("/")
TOKEN = os.environ.get("DEVE_TOKEN", "").encode()
FILE = "long_term.json"

def _req(method, body=b""):
    path = "/backup"
    ts = int(time.time())
    msg = f"{method}\n{path}\n{ts}\n{hashlib.sha256(body).hexdigest()}".encode()
    sig = hmac.new(TOKEN, msg, hashlib.sha256).hexdigest()
    r = urllib.request.Request(URL + path, body if method == "PUT" else None,
                               {"X-Time": str(ts), "X-Sig": sig, "Content-Type": "application/json"}, method=method)
    return urllib.request.urlopen(r, timeout=20)

def backup():
    if not URL.startswith("https://") and "127.0.0.1" not in URL: return "Use an https address for the cloud."
    try: _req("PUT", open(FILE, "rb").read()); return "Memory backed up."
    except Exception: return "Backup failed."

def restore():
    if not URL.startswith("https://") and "127.0.0.1" not in URL: return "Use an https address for the cloud."
    try: open(FILE, "wb").write(_req("GET").read()); return "Memory restored. Restart me."
    except Exception: return "Restore failed."
