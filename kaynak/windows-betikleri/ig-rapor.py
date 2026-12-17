# ig_parca/*.out + ig_tum.json -> INSTAGRAM_KAYDEDILENLER_TUMU.md (kategori başlıkları, her öğe: ne işe yarar + link)
import json,glob,sys,datetime,collections,os
K=r"H:/22.11.26 hippi aşamaları"; D=K+"/gece_ekran/ig_parca"
ham={x['c']:x for x in json.load(open(K+"/instagram_kaydedilen_tum.json",encoding='utf-8'))}
s={}
for f in sorted(glob.glob(D+"/p*.out")):
    for l in open(f,encoding='utf-8',errors='replace'):
        p=l.rstrip("\n").split("\t")
        if len(p)>=3 and p[0].strip() in ham: s[p[0].strip()]=(p[1].strip(),p[2].strip())
SIRA=["Yapay zekâ araçları","Claude / kodlama ajanları","Ücretsiz AI-API kaynakları","Yazılım & bilgisayar ipuçları","Video-foto düzenleme & içerik üretimi","Tasarım / grafik","Sosyal medya büyütme & pazarlama","E-ticaret / Alibaba / girişim / para","Drone / FPV / İHA","3D baskı / maker / elektronik","Akıllı ev / otomasyon","Araba / oto aksesuar","Teknoloji ürünleri / gadget","Seyahat","Eğitim / sınav / öğrenme","Ev / DIY / dekor","Yemek","Spor / sağlık","Oyun","Mizah / eğlence / müzik","Diğer"]
YARAR={"Yapay zekâ araçları","Claude / kodlama ajanları","Ücretsiz AI-API kaynakları","Yazılım & bilgisayar ipuçları","Video-foto düzenleme & içerik üretimi","Tasarım / grafik","Sosyal medya büyütme & pazarlama","E-ticaret / Alibaba / girişim / para","Akıllı ev / otomasyon","3D baskı / maker / elektronik","Drone / FPV / İHA"}
g=collections.defaultdict(list)
for c,x in ham.items():
    kat,ne=s.get(c,("Sınıflandırılmadı",(x['cap'] or '(açıklama yok)')[:120].replace("\n"," ")))
    if kat not in SIRA: kat="Diğer" if c in s else kat
    g[kat].append((x.get('t') or 0,c,x['u'],ne))
sira=SIRA+(["Sınıflandırılmadı"] if g.get("Sınıflandırılmadı") else [])
o=[f"# Instagram kaydedilenler — TÜMÜ ({len(ham)} gönderi, @furxtan, 17.12.2026)",
"Her gönderi için 'ne işe yarar' HIPPI tarafından gönderi açıklamasından yazıldı (video izlenmedi; açıklaması olmayanlarda '(açıklama yok)' = hesap adından tahmin). ⭐ = HIPPI/işlerimiz için işe yarar kategori.","","## İçindekiler","| Kategori | Adet | İşe yarar mı |","|---|---|---|"]
for k in sira:
    if g.get(k): o.append(f"| {k} | {len(g[k])} | {'⭐ evet' if k in YARAR else 'kişisel/ilgi'} |")
for k in sira:
    if not g.get(k): continue
    o+=["",f"## {'⭐ ' if k in YARAR else ''}{k} ({len(g[k])})",""]
    for t,c,u,ne in sorted(g[k],reverse=True):
        tar=datetime.datetime.fromtimestamp(t).strftime('%d.%m.%Y') if t else ''
        o.append(f"- **{ne.replace('|','/')}**  \n  @{u} · {tar} · https://www.instagram.com/p/{c}/")
open(K+"/INSTAGRAM_KAYDEDILENLER_TUMU.md","w",encoding='utf-8').write("\n".join(o))
print(len(s),"sınıflandı /",len(ham)); [print(k,len(g[k])) for k in sira if g.get(k)]
