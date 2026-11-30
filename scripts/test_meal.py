"""Meal metni ve meal seslendirme paketi betiklerinin birim testleri (ağ ve TTS gerektirmez)."""
import json
import tempfile
import unittest
import zipfile
from pathlib import Path

import meal_kaynak
import meal_ses_paketle as paketle
import meal_ses_uret as uret

OGG = b"OggS" + b"\0" * 24 + b"OpusHead" + b"\x01" * 300


class MealMetniTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.sayilar = meal_kaynak.ayet_sayilari()
        cls.diyanet = meal_kaynak.oku("tr.diyanet", cls.sayilar)

    def test_pinli_dosyalar_ve_yapi(self):
        for k in meal_kaynak.KAYNAKLAR:
            liste = meal_kaynak.oku(k, self.sayilar)
            self.assertEqual(len(liste), 6236)
            self.assertEqual(liste[0][:2], (1, 1))
            self.assertEqual(liste[-1][:2], (114, 6))
        self.assertEqual(self.diyanet[1][2], "Hamd, Alemlerin Rabbi Allah'a mahsustur.")

    def test_bozuk_metin_reddedilir(self):
        satirlar = [f"{s}|{a}|{m}" for s, a, m in self.diyanet]
        for bozuk in (satirlar[1:], satirlar[:-1], [satirlar[1], satirlar[0]] + satirlar[2:],
                      ["1|1|بسم"] + satirlar[1:], ["1|1| "] + satirlar[1:], ["1|1"] + satirlar[1:]):
            with self.assertRaises(ValueError):
                meal_kaynak.coz("\n".join(bozuk), self.sayilar)
        # Atıf satırları ve boş satırlar yok sayılır.
        self.assertEqual(len(meal_kaynak.coz("# atıf\n\n" + "\n".join(satirlar) + "\n# son\n", self.sayilar)), 6236)

    def test_birlikte_cevrilen_ayetler(self):
        g = meal_kaynak.gruplar(self.diyanet)
        self.assertEqual(g[(2, 26)], (26, 27))
        self.assertEqual(g[(2, 27)], (26, 27))
        self.assertEqual(g[(1, 2)], (2, 2))
        # Farklı sûrelerdeki aynı metin ("Elif, Lam, Mim.") birleştirilmez.
        self.assertEqual(g[(2, 1)], (1, 1))
        self.assertEqual(g[(3, 1)], (1, 1))

    def test_birimler_tum_ayetleri_bir_kez_kapsar(self):
        b = uret.birimler(self.diyanet)
        adlar = [a for x in b for a in x["dosyalar"]]
        self.assertEqual(len(adlar), 6236)
        self.assertEqual(len(set(adlar)), 6236)
        self.assertEqual(adlar, paketle.beklenen_adlar(self.sayilar))
        self.assertLess(len(b), 6236)  # birlikte çevrilenler tek birim

    def test_parcalar_dengeli_ve_ardisik(self):
        b = uret.birimler(self.diyanet)
        for n in (1, 3, 8, 12):
            p = uret.parcala(b, n)
            self.assertEqual(len(p), n)
            self.assertEqual([x for y in p for x in y], b)
            yuk = [sum(len(x["metin"]) for x in y) for y in p]
            self.assertLess(max(yuk), sum(yuk) / n * 1.25 + 1500)

    def test_arapca_birim_reddedilir(self):
        bozuk = list(self.diyanet)
        bozuk[5] = (bozuk[5][0], bozuk[5][1], "ٱلرَّحْمَٰنِ")
        with self.assertRaises(SystemExit):
            uret.birimler(bozuk)


class PaketTest(unittest.TestCase):
    def test_paket_sirasi_stored_ve_dogrulama(self):
        beklenen = ["001001.opus", "001002.opus", "002001.opus"]
        with tempfile.TemporaryDirectory() as td:
            k1, k2, out = Path(td, "a"), Path(td, "b"), Path(td, "o")
            k1.mkdir(); k2.mkdir(); out.mkdir()
            (k1 / "001001.opus").write_bytes(OGG + b"1")
            (k1 / "001002.opus").write_bytes(OGG + b"2")
            (k2 / "002001.opus").write_bytes(OGG + b"3")
            dosyalar, il = paketle.topla([k1, k2], beklenen)
            m = paketle.manifest_olustur(dosyalar, il, beklenen, "f" * 64)
            m["adet"] = 6236  # dogrula() gerçek sayıyı ister; burada yapı testi
            z = out / "p.zip"
            paketle.zip_yaz(z, m, dosyalar, beklenen)
            with zipfile.ZipFile(z) as zz:
                self.assertEqual(zz.namelist(), ["manifest.json"] + beklenen)
                self.assertTrue(all(i.compress_type == zipfile.ZIP_STORED for i in zz.infolist()))
                self.assertEqual(json.loads(zz.read("manifest.json"))["dosyalar"]["002001.opus"]["boyut"], len(OGG) + 1)
            bilgi = paketle.dogrula(z, beklenen, "f" * 64)
            self.assertEqual(bilgi["adet"], 3)
            # Aynı girdiyle aynı bayt dizisi (sabit tarih): yeniden yükleme özeti değişmez.
            z2 = out / "p2.zip"
            paketle.zip_yaz(z2, m, dosyalar, beklenen)
            self.assertEqual(z.read_bytes(), z2.read_bytes())

    def test_eksik_ayet_hata(self):
        with tempfile.TemporaryDirectory() as td:
            k = Path(td)
            (k / "001001.opus").write_bytes(OGG)
            with self.assertRaises(SystemExit):
                paketle.topla([k], ["001001.opus", "001002.opus"])

    def test_opus_baslik_kontrolu(self):
        self.assertTrue(uret.opus_gecerli(OGG))
        self.assertFalse(uret.opus_gecerli(b"ID3" + b"\0" * 400))


if __name__ == "__main__":
    unittest.main()
