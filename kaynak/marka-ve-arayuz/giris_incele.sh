F=~/.hermes/hermes-agent/hermes_cli/dashboard_auth/login_page.py
wc -l $F; grep -n '</style>\|</head>\|class="brand"\|--[a-z-]*:\|font-family\|<body' $F | head -30
