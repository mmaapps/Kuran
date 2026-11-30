import unittest
from gercek_sesleri_hazirla import source_url_matches, commons_path, BASE

class SourceUrlTest(unittest.TestCase):
    def setUp(self):
        self.remote=commons_path("LL-Q13955_(ara)-Spotless_Mind1988-و.wav")
        self.url=BASE+self.remote
    def test_real_vav_response(self):
        self.assertEqual(self.remote,"3/31/LL-Q13955_%28ara%29-Spotless_Mind1988-%D9%88.wav")
        self.assertTrue(source_url_matches(self.url+"?utm_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=original",self.remote))
    def test_clean(self):
        self.assertTrue(source_url_matches(self.url,self.remote))
    def test_encoding_equivalence(self):
        self.assertTrue(source_url_matches(self.url.replace("%28","(").replace("%29",")"),self.remote))
    def test_wrong_host(self):
        self.assertFalse(source_url_matches(self.url.replace("upload.wikimedia.org","example.org"),self.remote))
    def test_wrong_scheme(self):
        self.assertFalse(source_url_matches(self.url.replace("https:","http:"),self.remote))
    def test_wrong_path(self):
        self.assertFalse(source_url_matches(self.url.replace("%D9%88","%D8%B2"),self.remote))
    def test_userinfo(self):
        self.assertFalse(source_url_matches(self.url.replace("https://","https://user@"),self.remote))
    def test_fragment(self):
        self.assertFalse(source_url_matches(self.url+"#fragment",self.remote))
if __name__=="__main__":unittest.main()
