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
if __name__=="__main__": unittest.main()
