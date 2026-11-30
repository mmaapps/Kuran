# Uygulama içi sesler

| Klasör | Dosyalar | Kaynak | Şart |
|---|---|---|---|
| `harf/` | `01_elif.m4a` … `28_ye.m4a` (adlar `content/elifba/harfler.json` içinde) | Kendi kaydımız ([HOCA ADI]) | Ses kaydı izin sözleşmesi imzalı |
| `ezan/` | `sabah.m4a`, `ogle.m4a`, `ikindi.m4a`, `aksam.m4a`, `yatsi.m4a` | [MÜEZZİN] | Yazılı izin |

- Biçim: AAC (.m4a), mono, 64 kbps yeterli. Sessizlik baş/sondan kırpılır, ses seviyesi eşitlenir.
- İzni gelmeyen dosya bu klasöre KONMAZ. Dosya yoksa uygulama sessizce sadece bildirim/metin gösterir.
- Tilâvet sesleri burada değil, `quran_audio` asset pack modülündedir.

## 30 Kasım 2026 — açık lisanslı kayıtlar
Derlemede `scripts/gercek_sesleri_hazirla.py` ile hazırlanır. Kaynak ve lisanslar `lisanslar/gercek_ses_kaynaklari.txt` dosyasındadır. Elif, Be ve 5 vakit için 2 ezan kaydı seçildi. Dinleme doğrulaması bekliyor; kalan harfler yok.

## Ek harfler
Te, Se, Cim, Ha, Ra ve Sin için Ruaa GHAREEB CC BY-SA 4.0 kayıtları hazırlanır. 8 harf hedefi; APK ve dinleme doğrulaması bekliyor. Dönüştürülmüş kayıtlar aynı lisansla sunulur.

## 26 harf hedefi
Lâm ve 17 Lingua Libre kaydı eklenmiştir; kaynakların lisansları derlemede kontrol edilir. Ze ve Zı kayıtları yok. APK ve mahreç denetimi bekliyor.

## 28 harf hedefi
Ze ve Zı için de Ruaa GHAREEB kayıtları ve özgün SHA-1 değerleri eklendi. Artık 28 harf ve 5 vakit için 33 benzersiz APK ses dosyası zorunlu. Yeni derleme ve uzman dinleme bekliyor.

## Türkçe anlatım (`turkce/`)
Derlemede `scripts/turkce_ses_uret.py` her Türkçe bölümü tr-TR-AhmetNeural doğal erkek sesiyle MP3'e çevirir; dosya adı normalize metnin SHA-256 ilk 20 hanesidir, `manifest.json` uzunluk ve MP3 SHA-256 içerir. Depoya konmaz; APK içinde `scripts/turkce_ses_dogrula.py` doğrular. Kaynak: `lisanslar/turkce_ses_kaynagi.txt`.
