#!/usr/bin/env python3
"""Diyanet mealinin 6236 âyeti için doğal erkek Türkçe seslendirme (tr-TR-AhmetNeural) üretir.

Aynı ses ayarları uygulama içi Türkçe anlatımla birebir aynıdır (scripts/turkce_ses_uret.py: ses, hız,
normalize kuralı, Arapça yasağı). edge-tts MP3 çıktısı ffmpeg ile mono Opus'a (varsayılan 24 kbps, VoIP/konuşma
profili) dönüştürülür. Birlikte çevrilmiş ardışık âyetler (kaynakta aynı metin) bir kez seslendirilir,
grubun her âyetine aynı ses dosyası yazılır.

İş, sûre sırasına göre karakter yüküne dengeli N parçaya bölünür (--parca/--parca-sayisi): her parça ayrı
GitHub Actions işinde çalışır. Kaldığı yerden sürer: çıktı klasöründeki ilerleme.json metin özetiyle eşleşen
ve geçerli Ogg/Opus olan dosyalar yeniden üretilmez. Her istek üstel beklemeyle yeniden denenir; parçadaki tek
bir âyet bile eksik kalırsa iş hata koduyla biter.
"""
from __future__ import annotations

import argparse
import asyncio
import hashlib
import json
import shutil
import sys
import tempfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import meal_kaynak  # noqa: E402
import turkce_ses_uret as tts  # noqa: E402

BITRATE = "24k"
ILERLEME = "ilerleme.json"


def dosya_adi(sure: int, ayet: int) -> str:
    return f"{sure:03d}{ayet:03d}.opus"


def birimler(liste: list[tuple[int, int, str]]) -> list[dict]:
    """Seslendirme birimleri: birlikte çevrilmiş ardışık âyetler tek birim. Arapça içeren metin reddedilir."""
    g = meal_kaynak.gruplar(liste)
    sonuc: list[dict] = []
    for s, a, m in liste:
        ilk, son = g[(s, a)]
        if a != ilk:
            continue
        metin = tts.normalize(m)
        if not metin:
            raise SystemExit(f"boş meal {s}:{a}")
        if tts.arapca_var(metin):
            raise SystemExit(f"Arapça yazı TTS'e gönderilemez: {s}:{a}")
        sonuc.append({
            "sure": s, "ilk": ilk, "son": son, "metin": metin,
            "metin_sha": hashlib.sha256(metin.encode("utf-8")).hexdigest(),
            "dosyalar": [dosya_adi(s, x) for x in range(ilk, son + 1)],
        })
    if sum(len(b["dosyalar"]) for b in sonuc) != 6236:
        raise SystemExit("birimler 6236 âyeti kapsamıyor")
    return sonuc


def parcala(liste: list[dict], n: int) -> list[list[dict]]:
    """Sırayı bozmadan, karakter toplamına göre dengeli n ardışık parça."""
    if n < 1:
        raise ValueError("n")
    toplam = sum(len(b["metin"]) for b in liste)
    hedef = toplam / n
    parcalar: list[list[dict]] = [[] for _ in range(n)]
    i, birikim = 0, 0
    for b in liste:
        if birikim >= hedef * (i + 1) and i < n - 1:
            i += 1
        parcalar[i].append(b)
        birikim += len(b["metin"])
    return parcalar


def opus_gecerli(veri: bytes) -> bool:
    return len(veri) > 200 and veri[:4] == b"OggS" and b"OpusHead" in veri[:200]


async def _calistir(*komut: str) -> bytes:
    p = await asyncio.create_subprocess_exec(*komut, stdout=asyncio.subprocess.PIPE, stderr=asyncio.subprocess.PIPE)
    out, err = await p.communicate()
    if p.returncode != 0:
        raise RuntimeError(f"{komut[0]}: {err.decode(errors='replace')[-300:]}")
    return out


async def sure_ms(yol: Path) -> int:
    out = await _calistir("ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "default=nw=1:nk=1", str(yol))
    return int(float(out.decode().strip()) * 1000)


async def uret_birim(b: dict, cikti: Path, ses: str, hiz: str, bitrate: str, deneme: int) -> dict:
    import edge_tts  # yalnız üretimde gerekir

    son_hata: Exception | None = None
    with tempfile.TemporaryDirectory() as td:
        mp3 = Path(td) / "a.mp3"
        opus = Path(td) / "a.opus"
        for i in range(deneme):
            try:
                await edge_tts.Communicate(b["metin"], ses, rate=hiz).save(str(mp3))
                veri = mp3.read_bytes()
                if not tts.mp3_gecerli(veri):
                    raise RuntimeError(f"geçersiz MP3 ({len(veri)} bayt)")
                await _calistir("ffmpeg", "-nostdin", "-loglevel", "error", "-y", "-i", str(mp3), "-map_metadata", "-1",
                                "-ac", "1", "-c:a", "libopus", "-b:a", bitrate, "-vbr", "on", "-application", "voip", str(opus))
                o = opus.read_bytes()
                if not opus_gecerli(o):
                    raise RuntimeError("geçersiz Opus")
                ms = await sure_ms(opus)
                # Kaba akıl kontrolü: konuşma hızı karakter başına ~15-200 ms aralığında olmalı.
                if ms < 400 or ms < len(b["metin"]) * 15 or ms > len(b["metin"]) * 200 + 3000:
                    raise RuntimeError(f"süre uyumsuz: {ms} ms / {len(b['metin'])} karakter")
                for ad in b["dosyalar"]:
                    hedef = cikti / ad
                    gecici = hedef.with_suffix(".tmp")
                    shutil.copyfile(opus, gecici)
                    gecici.replace(hedef)
                return {"metin_sha": b["metin_sha"], "sha256": hashlib.sha256(o).hexdigest(), "boyut": len(o), "ms": ms}
            except Exception as e:  # ağ/servis/kodlama hataları yeniden denenir
                son_hata = e
                bekle = min(90, 2 ** (i + 1))
                print(f"  {b['dosyalar'][0]} yeniden deneme {i + 1}/{deneme} ({e!r}); {bekle}s", flush=True)
                await asyncio.sleep(bekle)
    raise RuntimeError(f"{b['dosyalar'][0]}: {son_hata!r}")


def mevcut_gecerli(b: dict, ilerleme: dict, cikti: Path) -> bool:
    for ad in b["dosyalar"]:
        k = ilerleme.get(ad)
        f = cikti / ad
        if not k or k.get("metin_sha") != b["metin_sha"] or not f.is_file():
            return False
        veri = f.read_bytes()
        if len(veri) != k.get("boyut") or not opus_gecerli(veri) or hashlib.sha256(veri).hexdigest() != k.get("sha256"):
            return False
    return True


async def calis(parca: list[dict], cikti: Path, ses: str, hiz: str, bitrate: str, es_zaman: int, deneme: int) -> list[str]:
    cikti.mkdir(parents=True, exist_ok=True)
    yol = cikti / ILERLEME
    ilerleme: dict = json.loads(yol.read_text(encoding="utf-8")) if yol.is_file() else {}
    bekleyen = [b for b in parca if not mevcut_gecerli(b, ilerleme, cikti)]
    print(f"{len(parca)} birim, {len(parca) - len(bekleyen)} hazır, {len(bekleyen)} üretilecek", flush=True)
    sinir = asyncio.Semaphore(es_zaman)
    hatalar: list[str] = []
    kilit = asyncio.Lock()
    sayac = 0

    async def kaydet() -> None:
        gecici = yol.with_suffix(".tmp")
        gecici.write_text(json.dumps(ilerleme, ensure_ascii=False, sort_keys=True), encoding="utf-8")
        gecici.replace(yol)

    async def tek(b: dict) -> None:
        nonlocal sayac
        async with sinir:
            try:
                k = await uret_birim(b, cikti, ses, hiz, bitrate, deneme)
                async with kilit:
                    for ad in b["dosyalar"]:
                        ilerleme[ad] = k
                    sayac += 1
                    if sayac % 25 == 0:
                        await kaydet()
                        print(f"  {sayac}/{len(bekleyen)}", flush=True)
            except Exception as e:
                hatalar.append(f"{b['dosyalar'][0]}: {e}")
                print(f"HATA {b['dosyalar'][0]}: {e}", flush=True)

    await asyncio.gather(*(tek(b) for b in bekleyen))
    await kaydet()
    return hatalar


def main() -> int:
    p = argparse.ArgumentParser()
    p.add_argument("--cikti", type=Path, required=True)
    p.add_argument("--parca", type=int, default=0)
    p.add_argument("--parca-sayisi", type=int, default=1)
    p.add_argument("--ses", default=tts.SES)
    p.add_argument("--hiz", default=tts.HIZ)
    p.add_argument("--bitrate", default=BITRATE)
    p.add_argument("--es-zaman", type=int, default=6)
    p.add_argument("--deneme", type=int, default=7)
    p.add_argument("--sadece-liste", action="store_true")
    a = p.parse_args()

    liste = meal_kaynak.oku(meal_kaynak.VARSAYILAN)
    tum = birimler(liste)
    parca = parcala(tum, a.parca_sayisi)[a.parca]
    ayetler = [ad for b in parca for ad in b["dosyalar"]]
    print(f"parça {a.parca + 1}/{a.parca_sayisi}: {len(parca)} birim, {len(ayetler)} âyet, "
          f"{sum(len(b['metin']) for b in parca)} karakter ({ayetler[0]}..{ayetler[-1]})", flush=True)
    if a.sadece_liste:
        return 0
    hatalar = asyncio.run(calis(parca, a.cikti, a.ses, a.hiz, a.bitrate, a.es_zaman, a.deneme))
    ilerleme = json.loads((a.cikti / ILERLEME).read_text(encoding="utf-8"))
    eksik = [ad for b in parca for ad in b["dosyalar"] if not mevcut_gecerli(b, ilerleme, a.cikti)]
    if hatalar or eksik:
        print(f"EKSİK {len(eksik)} âyet: {eksik[:40]}", file=sys.stderr, flush=True)
        return 1
    (a.cikti / "parca.json").write_text(json.dumps({"parca": a.parca, "parca_sayisi": a.parca_sayisi, "ayetler": ayetler,
        "ses": a.ses, "hiz": a.hiz, "bitrate": a.bitrate, "meal_sha256": meal_kaynak.sha256()}, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"parça tamam: {len(ayetler)} âyet", flush=True)
    return 0


if __name__ == "__main__":
    sys.exit(main())
