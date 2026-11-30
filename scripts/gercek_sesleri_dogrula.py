import hashlib,json,sys,zipfile
from pathlib import Path
report=json.loads(Path("gercek-ses-raporu.json").read_text())
with zipfile.ZipFile(sys.argv[1]) as z:
    for row in report:
        name=row["path"]
        assert z.getinfo(name).compress_type==zipfile.ZIP_STORED,name
        assert hashlib.sha256(z.read(name)).hexdigest()==row["sha256"],name
        print("Verified APK audio:",name)
assert len(report)==7
