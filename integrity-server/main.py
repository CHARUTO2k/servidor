import os, hmac, time
from flask import Flask, request, jsonify
import google.auth
from google.auth.transport.requests import AuthorizedSession

app = Flask(__name__)
app.config["MAX_CONTENT_LENGTH"] = 65536
PACKAGE = "org.universal.playchecker"

@app.post("/verify")
def verify():
    secret = os.environ.get("CHECKER_ACCESS_TOKEN", "")
    if not secret or not hmac.compare_digest(request.headers.get("Authorization", ""), "Bearer " + secret):
        return jsonify(error="unauthorized"), 401
    body = request.get_json(silent=True)
    if not isinstance(body, dict):
        return jsonify(error="invalid request"), 400
    token, expected = body.get("token"), body.get("requestHash")
    if not isinstance(token, str) or not isinstance(expected, str) or not token or not expected or len(expected)>500:
        return jsonify(error="invalid request"), 400
    try:
        credentials, _ = google.auth.default(scopes=["https://www.googleapis.com/auth/playintegrity"])
        with AuthorizedSession(credentials) as session:
            response = session.post("https://playintegrity.googleapis.com/v1/" + PACKAGE + ":decodeIntegrityToken", json={"integrity_token": token}, timeout=20)
        response.raise_for_status()
        payload = response.json()["tokenPayloadExternal"]
        details = payload["requestDetails"]
        age = int(time.time()*1000) - int(details["timestampMillis"])
        if details["requestPackageName"] != PACKAGE or not hmac.compare_digest(details.get("requestHash",""), expected) or not -30000 <= age <= 120000:
            return jsonify(error="request binding or freshness failed"), 422
        verdicts = payload.get("deviceIntegrity", {}).get("deviceRecognitionVerdict", [])
        return jsonify(deviceRecognitionVerdict=verdicts, appRecognitionVerdict=payload.get("appIntegrity",{}).get("appRecognitionVerdict","UNEVALUATED"), timestampMillis=details["timestampMillis"])
    except Exception:
        return jsonify(error="Google validation unavailable"), 502
