#!/usr/bin/env bash
# Çoklu hesap havuzu: CLIProxyAPI (Gemini AI Pro, ChatGPT, Claude, Qwen hesaplarıyla OAuth girişi, sırayla kullanım)
set -e
D=~/hippi/hesap-havuzu; mkdir -p "$D/auths"; cd "$D"
V=8.1.13
[ -x cli-proxy-api ] || { curl -fsSL "https://github.com/router-for-me/CLIProxyAPI/releases/download/v$V/CLIProxyAPI_${V}_linux_amd64_no-plugin.tar.gz" | tar xz; }
[ -f anahtar ] || head -c 24 /dev/urandom | base64 | tr -d '/+=' > anahtar
cat > config.yaml <<Y
host: "127.0.0.1"
port: 8317
auth-dir: "$D/auths"
api-keys:
  - "$(cat anahtar)"
routing:
  strategy: "round-robin"
quota-exceeded:
  switch-project: true
  switch-preview-model: true
request-retry: 3
Y
mkdir -p ~/.config/systemd/user
cat > ~/.config/systemd/user/hippi-hesap-havuzu.service <<S
[Unit]
Description=HIPPI hesap havuzu (CLIProxyAPI)
[Service]
WorkingDirectory=$D
ExecStart=$D/cli-proxy-api -config $D/config.yaml
Restart=always
[Install]
WantedBy=default.target
S
systemctl --user daemon-reload
systemctl --user enable --now hippi-hesap-havuzu
sleep 2; curl -s -o /dev/null -w "havuz %{http_code}\n" -H "Authorization: Bearer $(cat anahtar)" http://127.0.0.1:8317/v1/models
