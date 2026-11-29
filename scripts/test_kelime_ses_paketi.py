import unittest
from kelime_ses_paketi import align
class AlignTest(unittest.TestCase):
    def test_pause(self):
        self.assertEqual(align("بِسْمِ ۚ ٱللَّهِ",[(1,"بِسْمِ","001_001_001"),(2,"ٱللَّهِ","001_001_002")]),[(1,"بِسْمِ","001_001_001"),(3,"ٱللَّهِ","001_001_002")])
    def test_wrong(self):
        self.assertIsNone(align("بِسْمِ ٱللَّهِ",[(1,"بِسْمِ","001_001_001"),(2,"ٱلرَّحِيمِ","001_001_002")]))
    def test_vowel(self):
        self.assertIsNone(align("ٱللَّهُ",[(1,"ٱللَّهِ","001_001_001")]))
    def test_missing(self):
        self.assertIsNone(align("بِسْمِ ٱللَّهِ",[]))
    def test_tatweel_and_sukun(self):
        self.assertEqual(align("مَـنْ",[(1,"مَنۡ","001_001_001")]),[(1,"مَـنْ","001_001_001")])
    def test_shadda_preserved(self):
        self.assertIsNone(align("رَبِّ",[(1,"رَبِ","001_001_001")]))
    def test_dagger_alif_preserved(self):
        self.assertIsNone(align("مَٰلِكِ",[(1,"مَلِكِ","001_001_001")]))
    def test_letters_preserved(self):
        self.assertIsNone(align("عَلِيمٌ",[(1,"حَلِيمٌ","001_001_001")]))
    def test_token_split_refused(self):
        self.assertIsNone(align("بِسْمِ ٱللَّهِ",[(1,"بِسْمِٱللَّهِ","001_001_001")]))
if __name__=="__main__": unittest.main()
