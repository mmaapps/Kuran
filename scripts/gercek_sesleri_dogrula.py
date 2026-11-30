import hashlib,json,sys,zipfile
from pathlib import Path
report=json.loads(Path("gercek-ses-raporu.json").read_text())
with zipfile.ZipFile(sys.argv[1]) as z:
    for row in report:
        name=row["path"]
        assert z.getinfo(name).compress_type==zipfile.ZIP_STORED,name
        assert hashlib.sha256(z.read(name)).hexdigest()==row["sha256"],name
        print("Verified APK audio:",name)
catalog=json.loads(Path("app/src/main/assets/content/elifba/harfler.json").read_text(encoding="utf-8"))
expected={"assets/ses/harf/"+r["ses"] for r in catalog["harfler"] if r["sira"] not in (11,17)}
expected.update("assets/ses/ezan/"+n+".m4a" for n in ("sabah","ogle","ikindi","aksam","yatsi"))
assert len(report)==len(expected)==31
assert {r["path"] for r in report}==expected
