import unittest

import turkce_ses_uret as t


class TurkceSesTest(unittest.TestCase):
    def test_normalize(self):
        self.assertEqual(t.normalize("  Amél\n\t ancak niyete  "), "Amél ancak niyete")
        self.assertEqual(t.normalize("İ"), "İ")

    def test_bilinen_anahtarlar(self):
        # Kotlin TurkceSesAnahtarTest ile aynı değerler.
        self.assertEqual(t.anahtar("Allah'a iman"), "dd16490cfaa76320d356")
        self.assertEqual(t.anahtar("  Allah'a\n iman "), t.anahtar("Allah'a iman"))
        self.assertEqual(t.anahtar("Şükür, ığdır, Öğün, çü"), "023571731860a01be1d8")
        self.assertEqual(len(t.anahtar("x")), 20)

    def test_arapca_reddedilir(self):
        for x in ("بِسْمِ", "ﷲ", "ٱ", "ﺍ", "Türkçe ve ۖ"):
            self.assertTrue(t.arapca_var(x), x)
        self.assertFalse(t.arapca_var("Bismillâhirrahmânirrahîm, Allâhu ekber"))
        with self.assertRaises(SystemExit):
            t.bolumler([("x", "Türkçe بِسْمِ")])

    def test_bos_ve_tekrar_atlanir(self):
        b = t.bolumler([("a", "  "), ("b", "Bir"), ("c", " Bir ")])
        self.assertEqual(list(b.values()), ["Bir"])

    def test_dua_kurali_okunur(self):
        self.assertEqual(t.anlami_okunan_dualar('fun anlamGoster(id:String):Boolean=id in setOf("d003","d004")'), {"d003", "d004"})
        with self.assertRaises(SystemExit):
            t.anlami_okunan_dualar("yok")

    def test_gercek_icerik(self):
        ham = t.ham_bolumler()
        etiketler = {e for e, _ in ham}
        self.assertIn("hadis:h001:kaynak", etiketler)
        self.assertIn("esma:1:anlam", etiketler)
        self.assertIn("namaz/abdest.json:1:aciklama", etiketler)
        self.assertIn("ilmihal:iman:madde0", etiketler)
        self.assertIn("strings:turkce_ses_ornek", etiketler)
        # Kur'an âyeti olan dualarda meal okunmaz (DuaKurallari.anlamGoster).
        self.assertNotIn("dua:d001:anlam", etiketler)
        b = t.bolumler()
        self.assertGreater(len(b), 50)
        self.assertFalse(any(t.arapca_var(m) for m in b.values()))
        self.assertTrue(all(t.anahtar(m) == k for k, m in b.items()))

    def test_mp3_basligi(self):
        self.assertTrue(t.mp3_gecerli(b"ID3" + b"\0" * 2000))
        self.assertTrue(t.mp3_gecerli(b"\xff\xf3" + b"\0" * 2000))
        self.assertFalse(t.mp3_gecerli(b"<html>" + b"\0" * 2000))
        self.assertFalse(t.mp3_gecerli(b"ID3"))


if __name__ == "__main__":
    unittest.main()
