/**
 * HIPPI — sade, sıcak, kâğıt dokulu arayüz. Krem/kömür zemin, kil turuncusu vurgu,
 * başlıklarda serif, yumuşak köşeler ve sakin geçişler.
 */
export const hippiTheme: DesktopTheme = {
  name: 'hippi',
  label: 'HIPPI',
  description: 'Krem ve kömür zemin, kil turuncusu vurgu, serif başlıklar',
  colors: {
    background: '#faf9f5', foreground: '#29261b', card: '#ffffff', cardForeground: '#29261b',
    muted: '#f0eee6', mutedForeground: '#73726c', popover: '#ffffff', popoverForeground: '#29261b',
    primary: '#c96442', primaryForeground: '#ffffff', secondary: '#f0eee6', secondaryForeground: '#29261b',
    accent: '#ece9df', accentForeground: '#29261b', border: '#e5e2d8', input: '#dedbd0', ring: '#d97757',
    composerRing: '#d97757', destructive: '#b53333', destructiveForeground: '#ffffff',
    sidebarBackground: '#f5f4ed', sidebarBorder: '#e5e2d8', userBubble: '#f0eee6', userBubbleBorder: '#e5e2d8'
  },
  darkColors: {
    background: '#1a0f16', foreground: '#fff4ec', card: 'rgba(34,20,25,.86)', cardForeground: '#fff4ec',
    muted: 'rgba(40,24,30,.80)', mutedForeground: '#d9b8a8', popover: '#221419', popoverForeground: '#fff4ec',
    primary: '#ff7a45', primaryForeground: '#1a0f10', secondary: 'rgba(40,24,30,.80)', secondaryForeground: '#fff4ec',
    accent: 'rgba(255,122,69,.14)', accentForeground: '#fff4ec', border: 'rgba(255,179,71,.18)', input: 'rgba(255,179,71,.24)', ring: '#ff7a45',
    composerRing: '#ff7a45', destructive: '#ff5c5c', destructiveForeground: '#ffffff',
    sidebarBackground: 'rgba(26,15,22,.80)', sidebarBorder: 'rgba(255,179,71,.14)', userBubble: 'rgba(18,9,15,.80)', userBubbleBorder: 'rgba(255,179,71,.20)'
  },
  typography: {
    fontSans: `"Inter", ${SYSTEM_SANS}`,
    fontMono: SYSTEM_MONO,
    fontUrl: 'https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600&family=Lora:wght@400;500;600&display=swap',
    letterSpacing: '0'
  },
  customCSS: `
/* Claude benzeri sade düzen (16.12) */
button[aria-label="Sesli sohbeti başlat"] svg{color:#1a0f16!important;stroke:#1a0f16!important}
@media (max-width:700px){[data-chat-surface]:has(.hippi-intro) .hippi-intro{transform:translateY(-130px)!important} [data-chat-surface]:has(.hippi-intro) [data-slot=composer-dock]{bottom:calc(50% - 190px)!important} [data-slot=composer-dock]{width:calc(100% - 20px)!important}}
[data-slot=aui_turn-pair]{max-width:760px!important;margin-inline:auto!important;width:100%!important}
.composer-human-message{width:auto!important;max-width:85%!important;margin-left:auto!important;display:block!important;border-radius:18px!important;background:rgba(255,122,69,.12)!important;border:1px solid rgba(255,179,71,.18)!important;padding:8px 14px!important}
[data-slot=aui_assistant-message-root]{font-size:15px;line-height:1.65}
button[aria-label="Yerleşim Düzenleyicisi"],button[aria-label="Panelleri yer değiştir"],button[aria-label="Sağ paneli göster"],button[aria-label="HUD Modu"],button[aria-label="Ağ geçitlerini yönet..."],button[aria-label="Sesli sohbet motoru"],button[aria-label^="Çaba"]{display:none!important}
footer[data-slot=statusbar]{display:none!important}
[data-zone-tabstrip="grp-sessions"]{display:none!important}
[data-zone-tabstrip="grp-main"] [role=tablist]{visibility:hidden!important}
[data-slot=composer-dock]{max-width:780px!important;width:calc(100% - 48px)!important}
form[data-slot=composer-root]{border-radius:22px!important}
.dark [data-slot=composer-surface]{border-radius:22px!important;background:rgba(34,20,25,.82)!important;border:1px solid rgba(255,179,71,.22)!important;box-shadow:0 8px 32px rgba(0,0,0,.35)!important}
[data-chat-surface]:has(.hippi-intro) [data-slot=composer-dock]{bottom:calc(50% - 150px)!important;transition:bottom .35s ease}
[data-chat-surface]:has(.hippi-intro) .hippi-intro{transform:translateY(-70px)}
[data-stack-key=desktop-update-available]{display:none!important}
.hippi-intro{flex-direction:row!important;gap:14px!important;justify-content:center!important;align-self:center!important;margin-inline:auto!important}
.hippi-intro img{width:44px!important;height:44px!important}
[data-slot=sidebar] a,[data-slot=sidebar] button{font-size:13.5px}
[data-slot=sidebar-menu-button],[data-sidebar=menu-button]{border-radius:10px!important;padding-block:7px!important}
/* HIPPI koyu: logo renginde turuncu-pembe lekeler + gren (Android ile aynı) */
.dark body, .dark #root {
  background:
    url("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='200' height='200'><filter id='n'><feTurbulence type='fractalNoise' baseFrequency='.9' numOctaves='2' stitchTiles='stitch'/><feColorMatrix values='0 0 0 0 1  0 0 0 0 1  0 0 0 0 1  0 0 0 .09 0'/></filter><rect width='100%' height='100%' filter='url(%23n)'/></svg>"),
    radial-gradient(55% 45% at 12% 10%, rgba(255,122,69,.55), transparent 70%),
    radial-gradient(45% 40% at 95% 35%, rgba(255,92,138,.42), transparent 70%),
    radial-gradient(55% 45% at 35% 98%, rgba(255,179,71,.40), transparent 72%),
    #1a0f16 !important;
  background-attachment: fixed !important;
}
.dark main, .dark [class*="bg-background"] { background-color: transparent !important }
.dark { --ui-chat-surface-background: transparent !important; --ui-bg-chrome: transparent !important; --ui-editor-surface-background: transparent !important }
.dark h1, .dark .hippi-intro { color: #fff4ec }
h1, h2, h3, .hippi-intro, [class*="headline"] { font-family: "Lora", Georgia, "Times New Roman", serif !important; font-weight: 500; letter-spacing: -0.01em }
.hippi-intro { background: none !important; -webkit-text-fill-color: currentColor !important; color: var(--foreground, #29261b) }
textarea, [contenteditable="true"] { font-size: 15px; line-height: 1.6 }
form:has(textarea), [class*="composer"] { border-radius: 20px !important; box-shadow: 0 4px 20px rgba(0,0,0,.05) }
button { border-radius: 10px; transition: background-color .15s ease, color .15s ease, transform .1s ease }
button:active { transform: scale(.98) }
aside a, aside button, nav a, nav button { border-radius: 8px }
.uppercase { text-transform: none !important; letter-spacing: 0 !important }
::selection { background: color-mix(in srgb, #d97757 30%, transparent) }
* { scrollbar-width: thin; scrollbar-color: color-mix(in srgb, currentColor 20%, transparent) transparent }
@keyframes hippi-giris { from { opacity: 0; transform: translateY(6px) } to { opacity: 1; transform: none } }
main > * { animation: hippi-giris .35s ease-out both }
@media (prefers-reduced-motion: reduce) { main > * { animation: none } }
`
}
