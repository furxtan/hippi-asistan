#!/usr/bin/env bash
# Instagram kaydedilenleri HIPPI ile parça parça sınıflandırır. Çıktı: .../ig_parca/pNN.out (kod<TAB>kategori<TAB>ne işe yarar)
D="/mnt/h/22.11.26 hippi aşamaları/gece_ekran/ig_parca"
KAT="Yapay zekâ araçları | Claude / kodlama ajanları | Ücretsiz AI-API kaynakları | Yazılım & bilgisayar ipuçları | Video-foto düzenleme & içerik üretimi | Tasarım / grafik | Sosyal medya büyütme & pazarlama | E-ticaret / Alibaba / girişim / para | Drone / FPV / İHA | 3D baskı / maker / elektronik | Akıllı ev / otomasyon | Araba / oto aksesuar | Teknoloji ürünleri / gadget | Seyahat | Eğitim / sınav / öğrenme | Ev / DIY / dekor | Yemek | Spor / sağlık | Oyun | Mizah / eğlence / müzik | Diğer"
cd ~
for f in "$D"/p*.txt; do o="${f%.txt}.out"; n=$(wc -l < "$f")
  for deneme in 1 2; do
    [ -f "$o" ] && [ "$(grep -c $'\t' "$o")" -ge $((n-3)) ] && break
    timeout 900 ~/.local/bin/hermes -z "Dosyayı oku: $f (her satır: kod<TAB>@hesap<TAB>açıklama). HER satır için tam bir satır üret: kod<TAB>kategori<TAB>ne işe yarar (Türkçe, en çok 15 kelime, yalnız açıklamaya dayan; açıklama yoksa hesap adından tahmin et ve sonuna '(açıklama yok)' ekle). Kategori YALNIZ şu listeden: $KAT. Sonucu terminalle $o dosyasına yaz (başlık yok, $n satır). Uydurma yok. En sonda yalnız 'tamam <satır sayısı>' yaz." > /dev/null 2>&1
  done
  echo "$(date +%T) $(basename $o) $(grep -c $'\t' "$o" 2>/dev/null)/$n" >> "$D/ilerleme.log"
done
echo BITTI >> "$D/ilerleme.log"
