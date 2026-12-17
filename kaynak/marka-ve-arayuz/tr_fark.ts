// Birleşmiş en ve tr çevirilerini gezip Türkçede İngilizce kalan metinleri listeler (tr_ek.py çağırır).
import { writeFileSync } from 'node:fs'
import { en } from './en'
import { tr } from './tr'

const out: [string[], string][] = []
let fonksiyon = 0
const fn: [string[], string][] = []
const gez = (e: any, t: any, yol: string[]) => {
  if (typeof e === 'string') {
    if (t === e && /[A-Za-z]{2,}/.test(e) && !/^[A-Z0-9_\-.:/ ]+$/.test(e) && !/^https?:\/\//.test(e)) out.push([yol, e])
    return
  }
  if (typeof e === 'function') { if (t === e) { fonksiyon++; fn.push([yol, e.toString()]) } return }
  if (e && typeof e === 'object') for (const k of Object.keys(e)) gez(e[k], t?.[k], [...yol, k])
}
gez(en, tr, [])
writeFileSync('/tmp/trf/ingilizce.json', JSON.stringify(out))
writeFileSync('/tmp/trf/fonksiyonlar.json', JSON.stringify(fn))
console.log('ingilizce_kalan', out.length, 'cevrilmemis_fonksiyon', fonksiyon)
