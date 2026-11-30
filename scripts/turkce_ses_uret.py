#!/usr/bin/env python3
"""Türkçe anlatım bölümlerini derleme sırasında doğal erkek sesiyle (tr-TR-AhmetNeural) MP3'e çevirir.

Uygulamanın yüksek sesle okuduğu her Türkçe metin BÖLÜM olarak toplanır (tek JSON alanı,
liste maddesi veya string kaynağı). Her bölüm Unicode NFC + boşluk sadeleştirme ile
normalize edilir; dosya adı normalize metnin SHA-256 değerinin ilk 20 onaltılık hanesidir.
Kotlin tarafı (TurkceSesKurali.normalize/anahtar) aynı kuralı uygular.

Arapça yazı ASLA TTS'e gönderilmez: Arapça Unicode aralığı içeren bölüm reddedilir ve iş durur.
"""
from __future__ import annotations

import argparse
import asyncio
import hashlib
import json
import re
import sys
import unicodedata
import xml.etree.ElementTree as ET
from pathlib import Path

KOK = Path(__file__).resolve().parent.parent
ANA = KOK / "app" / "src" / "main"
ICERIK = ANA / "assets" / "content"
CIKTI = ANA / "assets" / "ses" / "turkce"
STRINGS = ANA / "res" / "values" / "strings.xml"
DUA_KURALLARI = ANA / "java" / "com" / "atasoyyazilim" / "kurankerim" / "data" / "DuaKurallari.kt"

SES = "tr-TR-AhmetNeural"
HIZ = "-6%"  # doğal ve sakin anlatım; uygulama içi hız ayarı ayrıca uygulanır
EDGE_TTS_SURUM = "7.4.1"
ANAHTAR_UZUNLUK = 20
ORNEK_STRING = "turkce_ses_ornek"

# Kotlin TurkceSesKurali.BOSLUK ile birebir aynı küme (\s kullanılmaz: Java ve Python farklı yorumlar).
BOSLUK = re.compile("[\t\n\u000b\u000c\r \u0085   -     　]+")
ARAPCA = re.compile("[؀-ۿݐ-ݿࡰ-ࣿﭐ-﷿ﹰ-﻿\U0001ee00-\U0001eeff]")


def normalize(metin: str) -> str:
    return BOSLUK.sub(" ", unicodedata.normalize("NFC", metin)).strip(" ")


def anahtar(metin: str) -> str:
    return hashlib.sha256(normalize(metin).encode("utf-8")).hexdigest()[:ANAHTAR_UZUNLUK]


def arapca_var(metin: str) -> bool:
    return ARAPCA.search(metin) is not None


def _json(yol: str) -> dict:
    return json.loads((ICERIK / yol).read_text(encoding="utf-8"))


def anlami_okunan_dualar(kaynak: str | None = None) -> set[str]:
    """DuaKurallari.anlamGoster kümesini Kotlin kaynağından okur; iki taraf ayrışamaz."""
    metin = kaynak if kaynak is not None else DUA_KURALLARI.read_text(encoding="utf-8")
    m = re.search(r"fun\s+anlamGoster\(id:String\):Boolean=id in setOf\(([^)]*)\)", metin)
    if not m:
        raise SystemExit("DuaKurallari.anlamGoster kümesi bulunamadı")
    return set(re.findall(r'"([^"]+)"', m.group(1)))


def android_string(ad: str, yol: Path = STRINGS) -> str:
    for e in ET.parse(yol).getroot().iter("string"):
        if e.get("name") == ad:
            metin = "".join(e.itertext())
            if any(k in metin for k in ("\\", '"', "'", "@", "%")):
                raise SystemExit(f"{ad}: Android kaçış karakteri içeren örnek metin desteklenmez")
            return metin
    raise SystemExit(f"string bulunamadı: {ad}")


def ham_bolumler() -> list[tuple[str, str]]:
    """(kaynak etiketi, metin) — uygulamadaki çağrı yerleriyle aynı sıra ve alanlar."""
    sonuc: list[tuple[str, str]] = []
    # AyarlarEkrani: örnek ses
    sonuc.append((f"strings:{ORNEK_STRING}", android_string(ORNEK_STRING)))
    # DualarEkrani: DuaKurallari.sesliBolumler -> okunus, (izinliyse) anlam
    izinli = anlami_okunan_dualar()
    for d in _json("dualar/dualar.json")["dualar"]:
        sonuc.append((f"dua:{d['id']}:okunus", d.get("okunus", "")))
        if d["id"] in izinli:
            sonuc.append((f"dua:{d['id']}:anlam", d.get("anlam", "")))
    # NamazEkrani: adim.aciklama (abdest + namaz)
    for dosya in ("namaz/abdest.json", "namaz/namaz.json"):
        for a in _json(dosya)["adimlar"]:
            sonuc.append((f"{dosya}:{a['no']}:aciklama", a.get("aciklama", "")))
    # IlmihalEkrani: baslik + maddeler
    for b in _json("ilmihal/ilmihal.json")["bolumler"]:
        sonuc.append((f"ilmihal:{b['id']}:baslik", b.get("baslik", "")))
        for i, m in enumerate(b.get("maddeler", [])):
            sonuc.append((f"ilmihal:{b['id']}:madde{i}", m))
    # HadisEkrani: turkce + kaynak
    for h in _json("hadis/hadisler.json")["hadisler"]:
        sonuc.append((f"hadis:{h['id']}:turkce", h.get("turkce", "")))
        sonuc.append((f"hadis:{h['id']}:kaynak", h.get("kaynak", "")))
    # EsmaEkrani: okunus + anlam
    for e in _json("esma/esma.json")["isimler"]:
        sonuc.append((f"esma:{e['no']}:okunus", e.get("okunus", "")))
        sonuc.append((f"esma:{e['no']}:anlam", e.get("anlam", "")))
    return sonuc


def bolumler(ham: list[tuple[str, str]] | None = None) -> dict[str, str]:
    """anahtar -> normalize metin. Arapça içeren bölüm varsa iş durur."""
    ham = ham_bolumler() if ham is None else ham
    sonuc: dict[str, str] = {}
    hatalar = []
    for etiket, metin in ham:
        n = normalize(metin)
        if not n:
            continue
        if arapca_var(n):
            hatalar.append(etiket)
            continue
        k = anahtar(n)
        if k in sonuc and sonuc[k] != n:
            raise SystemExit(f"anahtar çakışması: {k}")
        sonuc[k] = n
    if hatalar:
        raise SystemExit("Arapça yazı TTS'e gönderilemez: " + ", ".join(hatalar))
    return sonuc


def mp3_gecerli(veri: bytes) -> bool:
    return len(veri) > 1024 and (veri[:3] == b"ID3" or (veri[0] == 0xFF and (veri[1] & 0xE0) == 0xE0))


async def _uret(metin: str, hedef: Path, ses: str, hiz: str, deneme: int) -> None:
    import edge_tts  # yalnız üretimde gerekir

    gecici = hedef.with_suffix(".tmp")
    son_hata: Exception | None = None
    for i in range(deneme):
        try:
            await edge_tts.Communicate(metin, ses, rate=hiz).save(str(gecici))
            veri = gecici.read_bytes()
            if not mp3_gecerli(veri):
                raise RuntimeError(f"geçersiz MP3 ({len(veri)} bayt)")
            gecici.replace(hedef)
            return
        except Exception as e:  # ağ/servis hataları yeniden denenir
            son_hata = e
            gecici.unlink(missing_ok=True)
            bekle = min(60, 2 ** (i + 1))
            print(f"  yeniden deneme {i + 1}/{deneme} ({e!r}); {bekle}s", flush=True)
            await asyncio.sleep(bekle)
    raise RuntimeError(f"{hedef.name}: {son_hata!r}")


async def hepsini_uret(liste: dict[str, str], cikti: Path, ses: str, hiz: str, es_zaman: int, deneme: int) -> list[str]:
    sinir = asyncio.Semaphore(es_zaman)
    hatalar: list[str] = []

    async def tek(k: str, metin: str) -> None:
        async with sinir:
            try:
                await _uret(metin, cikti / f"{k}.mp3", ses, hiz, deneme)
                print(f"OK {k} ({len(metin)} karakter)", flush=True)
            except Exception as e:
                hatalar.append(f"{k}: {e}")
                print(f"HATA {k}: {e}", flush=True)

    await asyncio.gather(*(tek(k, m) for k, m in liste.items()))
    return hatalar


def main() -> int:
    p = argparse.ArgumentParser()
    p.add_argument("--cikti", type=Path, default=CIKTI)
    p.add_argument("--ses", default=SES)
    p.add_argument("--hiz", default=HIZ)
    p.add_argument("--es-zaman", type=int, default=4)
    p.add_argument("--deneme", type=int, default=5)
    p.add_argument("--sadece-liste", action="store_true", help="TTS çağırmadan bölümleri yazdır")
    a = p.parse_args()

    liste = bolumler()
    print(f"{len(liste)} Türkçe bölüm", flush=True)
    if a.sadece_liste:
        for k, m in liste.items():
            print(k, m)
        return 0

    a.cikti.mkdir(parents=True, exist_ok=True)
    for eski in a.cikti.glob("*.mp3"):
        if eski.stem not in liste:
            eski.unlink()
    hatalar = asyncio.run(hepsini_uret(liste, a.cikti, a.ses, a.hiz, a.es_zaman, a.deneme))
    if hatalar:
        print(f"{len(hatalar)} bölüm üretilemedi", file=sys.stderr)
        return 1
    manifest = {
        "ses": a.ses,
        "hiz": a.hiz,
        "motor": f"edge-tts {EDGE_TTS_SURUM}",
        "anahtar": f"sha256(NFC+bosluk)[:{ANAHTAR_UZUNLUK}]",
        "bolumler": {
            k: {
                "uzunluk": len(m),
                "ses": a.ses,
                "mp3_sha256": hashlib.sha256((a.cikti / f"{k}.mp3").read_bytes()).hexdigest(),
                "metin": m,
            }
            for k, m in sorted(liste.items())
        },
    }
    (a.cikti / "manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(f"{len(liste)} MP3 ve manifest hazır: {a.cikti}", flush=True)
    return 0


if __name__ == "__main__":
    sys.exit(main())
