#!/usr/bin/env python3
"""APK içinde beklenen her Türkçe anlatım MP3'ünün sıkıştırmasız ve manifest SHA256 ile aynı olduğunu doğrular."""
import hashlib
import json
import sys
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import turkce_ses_uret as t  # noqa: E402

beklenen = t.bolumler()
manifest = json.loads((t.CIKTI / "manifest.json").read_text(encoding="utf-8"))
kayit = manifest["bolumler"]
assert set(kayit) == set(beklenen), (sorted(set(beklenen) ^ set(kayit)))[:10]
for k, m in beklenen.items():
    assert kayit[k]["metin"] == m and t.anahtar(m) == k, k
with zipfile.ZipFile(sys.argv[1]) as z:
    assert z.read("assets/ses/turkce/manifest.json") == (t.CIKTI / "manifest.json").read_bytes()
    for k in sorted(beklenen):
        ad = f"assets/ses/turkce/{k}.mp3"
        assert z.getinfo(ad).compress_type == zipfile.ZIP_STORED, ad
        assert hashlib.sha256(z.read(ad)).hexdigest() == kayit[k]["mp3_sha256"], ad
    fazla = [n for n in z.namelist() if n.startswith("assets/ses/turkce/") and n.endswith(".mp3")
             and Path(n).stem not in beklenen]
    assert not fazla, fazla
print(f"APK Türkçe anlatım doğrulandı: {len(beklenen)} MP3, ses {manifest['ses']}")
