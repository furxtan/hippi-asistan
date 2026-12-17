set -e
cd ~/.hermes/hermes-agent/apps/desktop/src/i18n
tail -1 ~/dl/tr.log; ls tr*.ts | wc -l
grep -q "'tr'" types.ts || sed -i "s/| 'ru' |/| 'ru' | 'tr' |/" types.ts
grep -q "import { tr } from './tr'" catalog.ts || { sed -i "s#^import { ru } from './ru'#&\nimport { tr } from './tr'#" catalog.ts; sed -i "0,/^  ru,/s//  ru,\n  tr,/" catalog.ts; }
grep -q "id: 'tr'" languages.ts || sed -i "0,/  {\n    id: 'ru'/s//&/; /^  {$/{N;/id: 'ru'/s/^  {/  {\n    id: 'tr',\n    name: 'Türkçe',\n    englishName: 'Turkish',\n    configValue: 'tr'\n  },\n  {/}" languages.ts
grep -n "id: 'tr'" -A3 languages.ts | head -4
grep -q "^  tr: 'tr'" languages.ts || sed -i "s/^  ru: 'ru',/&\n  tr: 'tr',\n  'tr-tr': 'tr',\n  turkish: 'tr',/" languages.ts
