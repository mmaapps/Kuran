import unittest
from kelime_ses_paketi import align, available, besmele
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
    def test_partial_anchor(self):
        self.assertEqual(available("بِسْمِ ٱللَّهِ رَبِّ",[(1,"بِسْمِ","001_001_001"),(2,"ٱللَّهِ","001_001_002"),(3,"رَبِ","001_001_003")]),[(1,"بِسْمِ","001_001_001"),(2,"ٱللَّهِ","001_001_002")])
    def test_partial_no_neighbor(self):
        self.assertEqual(available("بِسْمِ ٱللَّهِ",[(1,"بِسْمِ","001_001_001"),(2,"ٱللَّهُ","001_001_002")]),[])
    def test_partial_repeat_refused(self):
        self.assertEqual(available("بِسْمِ بِسْمِ رَبِّ",[(1,"بِسْمِ","001_001_001"),(2,"بِسْمِ","001_001_002"),(3,"رَبِ","001_001_003")]),[])
    def test_partial_count_refused(self):
        self.assertEqual(available("بِسْمِ ٱللَّهِ رَبِّ",[(1,"بِسْمِ","001_001_001"),(2,"ٱللَّهِ","001_001_002")]),[])
    def test_besmele_exact_suffix(self):
        words="بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        donor="وَإِنَّهُ "+words
        rows=[(i,w,f"027_030_{i:03d}") for i,w in enumerate(donor.split(),1)]
        result=besmele(words,donor,rows)
        self.assertEqual(len(result),4)
        self.assertEqual(result[1],(2,"ٱللَّهِ","027_030_003"))
        self.assertEqual(besmele(words.replace("ٱللَّهِ","ٱللَّهُ"),donor,rows),[])
        self.assertEqual(besmele(words,donor,rows[:-1]),[])
if __name__=="__main__": unittest.main()
