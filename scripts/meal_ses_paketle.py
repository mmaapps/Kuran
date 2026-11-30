#!/usr/bin/env python3
"""Parça çıktılarını tek meal ses paketinde birleştirir ve doğrular.

Paket (Android MealSesPaketi ile aynı sözleşme):
  meal-ses-diyanet-v1.zip  (ZIP_STORED, sabit tarih; ilk girdi manifest.json, sonra 001001.opus .. 114006.opus)
  manifest.json: schema=1, kaynak=tr.diyanet, meal_sha256, ses, hiz, motor, bicim, bitrate, adet=6236,
                 dosyalar{ad: {sha256, boyut, ms}}
Herhangi bir âyet eksik, fazla ya da bozuksa iş hata verir.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import sys
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import meal_kaynak  # noqa: E402
import meal_ses_uret as uret  # noqa: E402
import turkce_ses_uret as tts  # noqa: E402

PAKET = "meal-ses-diyanet-v1.zip"
TARIH = (2026, 11, 30, 0, 0, 0)


def beklenen_adlar(sayilar: list[int]) -> list[str]:
    return [uret.dosya_adi(s + 1, a + 1) for s, n in enumerate(sayilar) for a in range(n)]


def topla(klasorler: list[Path], beklenen: list[str]) -> tuple[dict[str, Path], dict[str, dict]]:
    dosyalar: dict[str, Path] = {}
    ilerleme: dict[str, dict] = {}
    for k in klasorler:
        il = k / uret.ILERLEME
        kayit = json.loads(il.read_text(encoding="utf-8")) if il.is_file() else {}
        for f in sorted(k.glob("*.opus")):
            if f.name in dosyalar:
                raise SystemExit(f"çift dosya: {f.name}")
            dosyalar[f.name] = f
            if f.name in kayit:
                ilerleme[f.name] = kayit[f.name]
    eksik = [a for a in beklenen if a not in dosyalar]
    fazla = sorted(set(dosyalar) - set(beklenen))
    if eksik or fazla:
        raise SystemExit(f"eksik {len(eksik)} {eksik[:30]} / fazla {fazla[:10]}")
    return dosyalar, ilerleme


def manifest_olustur(dosyalar: dict[str, Path], ilerleme: dict[str, dict], beklenen: list[str], meal_sha: str,
                     ses: str = tts.SES, hiz: str = tts.HIZ, bitrate: str = uret.BITRATE) -> dict:
    girdiler = {}
    for ad in beklenen:
        veri = dosyalar[ad].read_bytes()
        if not uret.opus_gecerli(veri):
            raise SystemExit(f"geçersiz Opus: {ad}")
        g = {"sha256": hashlib.sha256(veri).hexdigest(), "boyut": len(veri)}
        k = ilerleme.get(ad)
        if k:
            if k.get("sha256") != g["sha256"]:
                raise SystemExit(f"ilerleme SHA uyuşmuyor: {ad}")
            g["ms"] = k.get("ms")
        girdiler[ad] = g
    return {"schema": 1, "kaynak": "tr.diyanet", "meal_sha256": meal_sha, "ses": ses, "hiz": hiz,
            "motor": f"edge-tts {tts.EDGE_TTS_SURUM}", "bicim": "opus", "bitrate": bitrate, "adet": len(beklenen),
            "dosyalar": girdiler}


def zip_yaz(hedef: Path, manifest: dict, dosyalar: dict[str, Path], beklenen: list[str]) -> None:
    def bilgi(ad: str) -> zipfile.ZipInfo:
        z = zipfile.ZipInfo(ad, TARIH)
        z.compress_type = zipfile.ZIP_STORED
        z.external_attr = 0o644 << 16
        return z
    with zipfile.ZipFile(hedef, "w", zipfile.ZIP_STORED, allowZip64=True) as z:
        z.writestr(bilgi("manifest.json"), json.dumps(manifest, ensure_ascii=False, sort_keys=True).encode("utf-8"))
        for ad in beklenen:
            z.writestr(bilgi(ad), dosyalar[ad].read_bytes())


def dogrula(paket: Path, beklenen: list[str], meal_sha: str) -> dict:
    with zipfile.ZipFile(paket) as z:
        adlar = z.namelist()
        if adlar[0] != "manifest.json" or adlar[1:] != beklenen:
            raise SystemExit("paket sırası/adları hatalı")
        if any(i.compress_type != zipfile.ZIP_STORED for i in z.infolist()):
            raise SystemExit("sıkıştırılmış girdi var")
        m = json.loads(z.read("manifest.json"))
        if m["meal_sha256"] != meal_sha or m["adet"] != 6236 or list(m["dosyalar"]) != beklenen:
            raise SystemExit("manifest hatalı")
        toplam_ms = 0
        for ad in beklenen:
            veri = z.read(ad)
            g = m["dosyalar"][ad]
            if hashlib.sha256(veri).hexdigest() != g["sha256"] or len(veri) != g["boyut"]:
                raise SystemExit(f"SHA/boyut: {ad}")
            toplam_ms += g.get("ms") or 0
    veri = paket.read_bytes()
    return {"paket": paket.name, "boyut": len(veri), "sha256": hashlib.sha256(veri).hexdigest(),
            "adet": len(beklenen), "ses_toplam": sum(g["boyut"] for g in m["dosyalar"].values()),
            "sure_saat": round(toplam_ms / 3600000, 2)}


def main() -> int:
    p = argparse.ArgumentParser()
    p.add_argument("klasorler", nargs="+", type=Path)
    p.add_argument("--cikti", type=Path, default=Path("."))
    a = p.parse_args()
    beklenen = beklenen_adlar(meal_kaynak.ayet_sayilari())
    meal_sha = meal_kaynak.sha256()
    dosyalar, ilerleme = topla(a.klasorler, beklenen)
    manifest = manifest_olustur(dosyalar, ilerleme, beklenen, meal_sha)
    a.cikti.mkdir(parents=True, exist_ok=True)
    paket = a.cikti / PAKET
    zip_yaz(paket, manifest, dosyalar, beklenen)
    (a.cikti / "meal-ses-diyanet-v1.manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, sort_keys=True), encoding="utf-8")
    bilgi = dogrula(paket, beklenen, meal_sha)
    (a.cikti / "paket-bilgi.json").write_text(json.dumps(bilgi, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(json.dumps(bilgi, ensure_ascii=False), flush=True)
    return 0


if __name__ == "__main__":
    sys.exit(main())
