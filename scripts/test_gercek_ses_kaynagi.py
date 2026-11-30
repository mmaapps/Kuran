import unittest
from gercek_sesleri_hazirla import source_url_matches, commons_path, BASE, license_url_matches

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
class LicenseUrlTest(unittest.TestCase):
    def test_real_fe_response(self):
        self.assertTrue(license_url_matches("https://creativecommons.org/publicdomain/zero/1.0/deed.en","CC0"))
    def test_cc0_forms(self):
        for suffix in ("","/","/deed","/deed.tr","/deed.zh-Hant","/legalcode","/legalcode.en/"):
            with self.subTest(suffix=suffix):
                self.assertTrue(license_url_matches("https://creativecommons.org/publicdomain/zero/1.0"+suffix,"CC0"))
    def test_bysa_forms(self):
        for suffix in ("","/","/deed.en","/deed.tr","/legalcode.en"):
            with self.subTest(suffix=suffix):
                self.assertTrue(license_url_matches("http://creativecommons.org/licenses/by-sa/4.0"+suffix,"CC BY-SA 4.0"))
    def test_wrong_license(self):
        for path in ("/licenses/by/4.0","/licenses/by-nc-sa/4.0","/licenses/by-sa/3.0","/publicdomain/zero/1.0"):
            self.assertFalse(license_url_matches("https://creativecommons.org"+path,"CC BY-SA 4.0"))
    def test_wrong_origin(self):
        for u in ("https://creativecommons.org.example.com/publicdomain/zero/1.0","https://creativecommons.org@evil.example/publicdomain/zero/1.0","ftp://creativecommons.org/publicdomain/zero/1.0","https://creativecommons.org:444/publicdomain/zero/1.0"):
            self.assertFalse(license_url_matches(u,"CC0"))
    def test_wrong_suffix(self):
        for suffix in ("/other","/deed.en/extra","/../1.0","0","/deed.en#fragment"):
            self.assertFalse(license_url_matches("https://creativecommons.org/publicdomain/zero/1.0"+suffix,"CC0"))
    def test_unsupported(self):
        self.assertFalse(license_url_matches("https://creativecommons.org/licenses/by/4.0","unknown"))
        self.assertFalse(license_url_matches(None,"CC0"))

if __name__=="__main__":unittest.main()
