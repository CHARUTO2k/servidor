#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"

if [[ ! -x .venv/bin/python ]]; then
  python3 -m venv .venv
  .venv/bin/python -m pip install -r requirements.txt
fi

if [[ ! -x .venv/bin/cloudflared ]]; then
  curl -fsSL https://github.com/cloudflare/cloudflared/releases/latest/download/cloudflared-linux-amd64 -o .venv/bin/cloudflared
  chmod 700 .venv/bin/cloudflared
fi

IFS= read -rs -p 'Cole o token que voce ja usa no Checker e pressione Enter: ' CHECKER_ACCESS_TOKEN </dev/tty
printf '\n'
if [[ ! $CHECKER_ACCESS_TOKEN =~ ^[A-Za-z0-9_-]{16,}$ ]]; then
  echo 'Token invalido. Cole o valor inteiro, sem espacos.'
  exit 1
fi
export CHECKER_ACCESS_TOKEN

.venv/bin/python -u - <<'PY' &
import google.auth
from google.auth import impersonated_credentials
from google.auth.transport.requests import AuthorizedSession
from werkzeug.serving import run_simple

import main

source, _ = google.auth.default(
    scopes=["https://www.googleapis.com/auth/cloud-platform"]
)
credentials = impersonated_credentials.Credentials(
    source_credentials=source,
    target_principal=(
        "checker-play-integrity@"
        "project-9e7da617-3ef2-4375-999.iam.gserviceaccount.com"
    ),
    target_scopes=["https://www.googleapis.com/auth/playintegrity"],
)
main.AuthorizedSession = lambda _: AuthorizedSession(credentials)
run_simple("127.0.0.1", 8080, main.app, threaded=True)
PY
checker_pid=$!
trap 'kill "$checker_pid" 2>/dev/null || true' EXIT


echo 'Aguardando a URL do Checker...'
.venv/bin/cloudflared tunnel --protocol http2 --url http://127.0.0.1:8080 2>&1 |
  sed -u -n -E '
    s#^.*[[:space:]](https://[a-z0-9-]+\.trycloudflare\.com)([[:space:]].*)?$#\nURL PARA COLAR NO CHECKER\n\1/verify\n#p
    / ERR /p
  '
