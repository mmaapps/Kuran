#!/usr/bin/env python3
"""Türkçe meal metinlerinin (Tanzil çevirileri) doğrulanması ve CI'da kaynaktan yeniden indirilip karşılaştırılması.

Depodaki dosyalar Tanzil'den indirildiği gibi (değiştirilmeden) tutulur:
  app/src/main/assets/content/meal/tr.diyanet.txt, tr.yazir.txt  (txt-2: sûre|âyet|meal + sonda '#' atıf satırları)

Varsayılan: depodaki dosyaların pinli SHA-256'sı ve yapısı (114 sûre / 6236 âyet, sıra, boş/Arapça yok) doğrulanır.
--indir: Tanzil'deki pinli adresten tekrar indirilir; SHA-256 pin ve depodaki bayt bayt eşitlik zorunludur.
Tanzil erişilemezse Al Quran Cloud aynı baskısı (api.alquran.cloud/v1/quran/<id>) metin metin karşılaştırılır.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import sys
import time
import unicodedata
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path

KOK = Path(__file__).resolve().parent.parent
ICERIK = KOK / "app" / "src" / "main" / "assets" / "content"
MEAL = ICERIK / "meal"
METADATA = ICERIK / "quran" / "quran-data.xml"

KAYNAKLAR = {
    "tr.diyanet": {
        "url": "https://tanzil.net/trans/?transID=tr.diyanet&type=txt-2",
        "yedek": "https://api.alquran.cloud/v1/quran/tr.diyanet",
        "sha256": "a9be7b4f291d8cf6f72dbd22dbc4b58f4716c137e56dbdc562aee3fc8c4bc4af",
    },
    "tr.yazir": {
        "url": "https://tanzil.net/trans/?transID=tr.yazir&type=txt-2",
        "yedek": "https://api.alquran.cloud/v1/quran/tr.yazir",
        "sha256": "4c9a6bea6a1a093dde296c60fe22b7c5c06cdaedf808fb052c0589bd9910f926",
    },
}
VARSAYILAN = "tr.diyanet"
# Tanzil tr.diyanet'te birlikte çevrilmiş âyet çiftleri her iki âyete aynı metinle yazılmıştır;
# Al Quran Cloud kopyasında bu 4 âyet ayrı çevrilmiş. Yedek karşılaştırmada yalnız bu bilinen farklar kabul edilir.
BILINEN_FARK = {"tr.diyanet": {"2:27", "2:160", "3:177", "3:178"}, "tr.yazir": set()}
ARAPCA = re.compile("[؀-ۿݐ-ݿࢠ-ࣿﭐ-﷿ﹰ-﻿]")


def ayet_sayilari(yol: Path = METADATA) -> list[int]:
    kok = ET.parse(yol).getroot()
    sureler = kok.find("suras").findall("sura")
    sayilar = [int(s.get("ayas")) for s in sureler]
    if len(sayilar) != 114 or sum(sayilar) != 6236:
        raise SystemExit("metadata: 114 sûre / 6236 âyet değil")
    return sayilar


def coz(metin: str, sayilar: list[int]) -> list[tuple[int, int, str]]:
    """Kotlin MealVerisi.coz ile aynı kurallar."""
    if len(sayilar) != 114 or sum(sayilar) != 6236:
        raise ValueError("âyet sayıları")
    beklenen = [(s + 1, a + 1) for s, n in enumerate(sayilar) for a in range(n)]
    sonuc: list[tuple[int, int, str]] = []
    for ham in metin.split("\n"):
        satir = ham.rstrip("\r")
        if not satir.strip() or satir.startswith("#"):
            continue
        p = satir.split("|", 2)
        if len(p) != 3:
            raise ValueError(f"biçim: {satir[:40]}")
        s, a, m = int(p[0]), int(p[1]), p[2].strip()
        i = len(sonuc)
        if i >= 6236 or (s, a) != beklenen[i]:
            raise ValueError(f"sıra: {s}:{a}")
        if not m:
            raise ValueError(f"boş meal {s}:{a}")
        if ARAPCA.search(m):
            raise ValueError(f"Arapça yazı {s}:{a}")
        sonuc.append((s, a, m))
    if len(sonuc) != 6236:
        raise ValueError(f"eksik meal: {len(sonuc)}/6236")
    return sonuc


def oku(kimlik: str = VARSAYILAN, sayilar: list[int] | None = None) -> list[tuple[int, int, str]]:
    yol = MEAL / f"{kimlik}.txt"
    veri = yol.read_bytes()
    beklenen = KAYNAKLAR[kimlik]["sha256"]
    if hashlib.sha256(veri).hexdigest() != beklenen:
        raise SystemExit(f"{yol.name}: SHA-256 pin uyuşmuyor")
    return coz(veri.decode("utf-8"), sayilar or ayet_sayilari())


def sha256(kimlik: str = VARSAYILAN) -> str:
    return hashlib.sha256((MEAL / f"{kimlik}.txt").read_bytes()).hexdigest()


def _getir(url: str, deneme: int = 4) -> bytes:
    son = None
    for i in range(deneme):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "KuranKerim-CI/1.0"})
            with urllib.request.urlopen(req, timeout=90) as r:
                return r.read()
        except Exception as e:  # ağ hataları yeniden denenir
            son = e
            print(f"  {url}: {e!r}; yeniden deneme {i + 1}/{deneme}", flush=True)
            time.sleep(3 * (i + 1))
    raise RuntimeError(f"{url}: {son!r}")


def gruplar(liste: list[tuple[int, int, str]]) -> dict[tuple[int, int], tuple[int, int]]:
    """(sûre, âyet) -> (ilk, son): aynı sûrede ardışık ve birebir aynı metinli âyetler (Kotlin MealVerisi.grup)."""
    sonuc: dict[tuple[int, int], tuple[int, int]] = {}
    i = 0
    while i < len(liste):
        j = i
        while j + 1 < len(liste) and liste[j + 1][0] == liste[i][0] and liste[j + 1][2] == liste[i][2]:
            j += 1
        for k in range(i, j + 1):
            sonuc[(liste[k][0], liste[k][1])] = (liste[i][1], liste[j][1])
        i = j + 1
    return sonuc


def _nfc(m: str) -> str:
    return unicodedata.normalize("NFC", " ".join(m.split()))


def indir_karsilastir(kimlik: str, sayilar: list[int]) -> dict:
    k = KAYNAKLAR[kimlik]
    depo = (MEAL / f"{kimlik}.txt").read_bytes()
    try:
        veri = _getir(k["url"])
        sha = hashlib.sha256(veri).hexdigest()
        if sha != k["sha256"]:
            raise SystemExit(f"{kimlik}: Tanzil dosyası pinli SHA-256 ile uyuşmuyor ({sha})")
        if veri != depo:
            raise SystemExit(f"{kimlik}: depodaki dosya Tanzil ile bayt bayt aynı değil")
        coz(veri.decode("utf-8"), sayilar)
        return {"kimlik": kimlik, "kaynak": k["url"], "sha256": sha, "yontem": "tanzil-bayt-esit"}
    except RuntimeError as e:
        print(f"Tanzil erişilemedi ({e}); Al Quran Cloud yedeği ile metin karşılaştırılıyor", flush=True)
    j = json.loads(_getir(k["yedek"]).decode("utf-8"))
    yedek = [(s["number"], a["numberInSurah"], _nfc(a["text"])) for s in j["data"]["surahs"] for a in s["ayahs"]]
    yerel = [(s, a, _nfc(m)) for s, a, m in coz(depo.decode("utf-8"), sayilar)]
    farkli = [f"{s}:{a}" for (s, a, m), (_, _, y) in zip(yerel, yedek) if m != y and f"{s}:{a}" not in BILINEN_FARK[kimlik]]
    if len(yedek) != 6236 or farkli:
        raise SystemExit(f"{kimlik}: Al Quran Cloud metni farklı: {len(yedek)} âyet, {farkli[:10]}")
    return {"kimlik": kimlik, "kaynak": k["yedek"], "sha256": hashlib.sha256(depo).hexdigest(), "yontem": "alquran-metin-esit"}


def main() -> int:
    p = argparse.ArgumentParser()
    p.add_argument("--indir", action="store_true", help="kaynaktan yeniden indir ve karşılaştır")
    p.add_argument("--rapor", type=Path, default=KOK / "meal-kaynak-raporu.json")
    a = p.parse_args()
    sayilar = ayet_sayilari()
    rapor = []
    for kimlik in KAYNAKLAR:
        liste = oku(kimlik, sayilar)
        bilgi = {"kimlik": kimlik, "ayet": len(liste), "karakter": sum(len(m) for _, _, m in liste), "sha256": sha256(kimlik)}
        if a.indir:
            bilgi.update(indir_karsilastir(kimlik, sayilar))
        print(json.dumps(bilgi, ensure_ascii=False), flush=True)
        rapor.append(bilgi)
    a.rapor.write_text(json.dumps(rapor, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    return 0


if __name__ == "__main__":
    sys.exit(main())
