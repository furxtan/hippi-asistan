#!/usr/bin/env bash
T=$(mktemp -d); ~/.local/bin/hermes sessions export --format md --newer-than 65m --redact --yes $T/ 2>&1 | tail -3
echo "dosya: $(ls $T | wc -l)"; ~/.local/bin/hermes sessions export --format md --newer-than 24h --dry-run 2>&1 | tail -3
ls "/mnt/c/Program Files/Tailscale/tailscale.exe" 2>&1; rm -rf $T
