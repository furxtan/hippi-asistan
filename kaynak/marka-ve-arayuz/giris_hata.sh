journalctl --user -u hermes-gateway --since "-6min" --no-pager | grep -iE "error|Traceback|KeyError|ValueError|login_page" | tail -8 | cut -c1-220
F=~/.hermes/hermes-agent/hermes_cli/dashboard_auth/login_page.py
grep -n 'format(\|f"""\|f\x27\x27\x27\|{{' $F | head -8
