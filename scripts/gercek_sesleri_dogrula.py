import hashlib,json,sys,zipfile
from pathlib import Path
report=json.loads(Path("gercek-ses-raporu.json").read_text())
with zipfile.ZipFile(sys.argv[1]) as z:
    for row in report:
        name=row["path"]
        assert z.getinfo(name).compress_type==zipfile.ZIP_STORED,name
        assert hashlib.sha256(z.read(name)).hexdigest()==row["sha256"],name
        print("Verified APK audio:",name)
expected={"assets/ses/harf/"+n for n in ("01_elif.m4a","02_be.m4a","03_te.m4a","04_se.m4a","05_cim.m4a","06_ha.m4a","10_ra.m4a","12_sin.m4a")}
expected.update("assets/ses/ezan/"+n+".m4a" for n in ("sabah","ogle","ikindi","aksam","yatsi"))
assert len(report)==13
assert {r["path"] for r in report}==expected
