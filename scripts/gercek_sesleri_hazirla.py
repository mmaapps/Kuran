#!/usr/bin/env python3
"""Prepare documented real recordings, preserving the whole recorded utterance."""
import hashlib
import json
import pathlib
import re
import subprocess
import tempfile
import time
import urllib.parse
import urllib.request

ROOT=pathlib.Path("app/src/main/assets/ses")
BASE="https://upload.wikimedia.org/wikipedia/commons/"
SOURCES=[
    ("elif","1/15/Letra_alif_por_la_Escuela_Internacional_de_%C3%81rabe.ogg",None,["harf/01_elif.m4a"],0.5,5),
    ("be","e/ee/Letra_ba%27_por_la_Escuela_Internacional_de_%C3%81rabe.ogg",None,["harf/02_be.m4a"],0.5,5),
    ("sabah","b/b1/Eid_al-Fitr_Fajr_azan_at_Malm%C3%B6_Mosque_-_19_August_2012.webm","bc75d5cee271efb67f03d3f35474a9362fce103f",["ezan/sabah.m4a"],120,300),
    ("normal","a/a7/Adhan%2C_Great_Mosque_of_Mecca_-_Jan_21%2C_2013.webm","818becd553dde887095641bd1c86549db44060bc",["ezan/ogle.m4a","ezan/ikindi.m4a","ezan/aksam.m4a","ezan/yatsi.m4a"],120,300),
]
# Wikimedia's original file storage path is derived from the exact file name.
def commons_path(name):
    digest=hashlib.md5(name.encode("utf-8")).hexdigest()
    return digest[0]+"/"+digest[:2]+"/"+urllib.parse.quote(name,safe="")

# Ruaa GHAREEB, CC BY-SA 4.0. Exact original file names checked against Commons.
# No guessed or ambiguous recordings (e.g. Dalp.wav is inconsistently labeled).
MORE_LETTERS=[
    ("te","Taaudio.wav",None,"03_te.m4a"),
    ("se","Thaaudio.wav","a7e36f7765bdedc831fe474034423b9ae794e509","04_se.m4a"),
    ("cim","Jeemaudio.wav","469aa015a822e5006377409b786998fede1d31d9","05_cim.m4a"),
    ("ha","Haaudio.wav","906a01f5196c3888bd835cb0cc1dcbbf41fcf10f","06_ha.m4a"),
    ("ra","RAAUDIO.wav","c37d647e248a07bf46199a93e5e6b19b395dca4c","10_ra.m4a"),
    ("sin","Senaudio.wav",None,"12_sin.m4a"),
    ("lam","Lamudio.wav","7f4717812cff57134085e6303947f96fa4871d32","23_lam.m4a"),
    ("ze","ZaiAUDIO.wav","bb0141467b0c9c996df3793c4864345934c9413c","11_ze.m4a"),
    ("zi","Dddaudio.wav","b202f30b2ac216f3a30cc3b34c1153a389131c07","17_zi.m4a"),
]
SOURCES.extend((label,commons_path(name),sha,["harf/"+dest],0.5,5)
               for label,name,sha,dest in MORE_LETTERS)

# Lingua Libre exact transcription filenames from Commons, per-file license
# and original file checksum checked through the official imageinfo API.
LL_LETTERS=[
    ["hi","خ","07_hi.m4a","AlNatiq","CC0"],
    ["zel","ذ","09_zel.m4a","AlNatiq","CC0"],
    ["shin","ش","13_sin.m4a","AlNatiq","CC0"],
    ["sad","ص","14_sad.m4a","AlNatiq","CC0"],
    ["dad","ض","15_dad.m4a","AlNatiq","CC0"],
    ["ti","ط","16_ti.m4a","AlNatiq","CC0"],
    ["ayn","ع","18_ayn.m4a","AlNatiq","CC0"],
    ["gayn","غ","19_gayn.m4a","AlNatiq","CC0"],
    ["fe","ف","20_fe.m4a","AlNatiq","CC0"],
    ["kaf","ق","21_kaf.m4a","AlNatiq","CC0"],
    ["kef","ك","22_kef.m4a","AlNatiq","CC0"],
    ["mim","م","24_mim.m4a","AlNatiq","CC0"],
    ["nun","ن","25_nun.m4a","AlNatiq","CC0"],
    ["he","ه","27_he.m4a","AlNatiq","CC0"],
    ["ye","ي","28_ye.m4a","AlNatiq","CC0"],
    ["dal","د","08_dal.m4a","Nehaoua","CC BY-SA 4.0"],
    ["vav","و","26_vav.m4a","Spotless Mind1988","CC BY-SA 4.0"],
]
def source_url_matches(url,remote):
    # API may attach utm_* analytics parameters; download uses our derived,
    # query-free URL, not the API URL. Keep origin and exact path validation.
    actual=urllib.parse.urlsplit(url)
    expected=urllib.parse.urlsplit(BASE+remote)
    return (actual.scheme==expected.scheme and actual.netloc==expected.netloc
            and not actual.fragment
            and urllib.parse.unquote(actual.path)==urllib.parse.unquote(expected.path))

def license_url_matches(url,license):
    """Accept equivalent localized CC deed/legalcode links, not other licenses."""
    expected={"CC0":"/publicdomain/zero/1.0","CC BY-SA 4.0":"/licenses/by-sa/4.0"}.get(license)
    if expected is None or not isinstance(url,str):
        return False
    actual=urllib.parse.urlsplit(url)
    if actual.scheme not in ("http","https") or actual.netloc!="creativecommons.org" or actual.fragment:
        return False
    path=urllib.parse.unquote(actual.path).rstrip("/")
    if path==expected:
        return True
    if not path.startswith(expected+"/"):
        return False
    suffix=path[len(expected)+1:]
    return re.fullmatch(r"(?:deed|legalcode)(?:\.[a-zA-Z]{2,8}(?:[-_][a-zA-Z0-9]{2,8})*)?",suffix) is not None

def ll_sources():
    names={}
    catalog=json.loads((ROOT.parent/"content/elifba/harfler.json").read_text(encoding="utf-8"))
    actual={r["ses"]:r["harf"] for r in catalog["harfler"]}
    assert len(actual)==28
    for label,letter,dest,speaker,license in LL_LETTERS:
        assert actual[dest]==letter,(dest,letter)
        name="LL-Q13955 (ara)-"+speaker+"-"+letter+".wav"
        names["File:"+name]=(label,letter,dest,speaker,license)
    query=urllib.parse.urlencode({"action":"query","format":"json","formatversion":"2","prop":"imageinfo","iiprop":"url|sha1|extmetadata","titles":"|".join(names)})
    req=urllib.request.Request("https://commons.wikimedia.org/w/api.php?"+query,headers={"User-Agent":"KuranKerimAudioBuilder/1.0 (https://github.com/mmaapps/Kuran)"})
    with urllib.request.urlopen(req,timeout=60) as response:
        payload=json.load(response)
    assert "error" not in payload,payload
    found=set()
    verified=[]
    errors=[]
    for page in payload["query"]["pages"]:
        title=page.get("title","?")
        try:
            assert title in names and "missing" not in page and title not in found,title
            label,letter,dest,speaker,license=names[title]
            info=page["imageinfo"][0]
            metadata=info["extmetadata"]
            url=metadata["LicenseUrl"]["value"]
            assert license_url_matches(url,license),("license",title,url,license)
            sha=info["sha1"].lower()
            if len(sha)!=40:sha=f"{int(sha,36):040x}"
            assert len(sha)==40 and all(x in "0123456789abcdef" for x in sha),title
            name=title.removeprefix("File:").replace(" ","_")
            remote=commons_path(name)
            assert source_url_matches(info["url"],remote),("source",title,info["url"])
            found.add(title)
            verified.append((label,remote,sha,["harf/"+dest],0.3,5))
            print("Source metadata verified:",title,license,flush=True)
        except (AssertionError,KeyError,ValueError,TypeError,IndexError) as exc:
            errors.append(f"{title}: {type(exc).__name__}: {exc}")
    if found!=set(names):errors.append("Missing verified metadata: "+repr(sorted(set(names)-found)))
    if errors:raise ValueError("Source metadata validation errors:\n"+"\n".join(errors))
    yield from verified

def probe(path):
    return json.loads(subprocess.check_output(["ffprobe","-v","error","-show_streams","-show_format","-of","json",str(path)]))
def audio_duration(path,lo,hi,codec=None):
    j=probe(path)
    audio=[s for s in j["streams"] if s["codec_type"]=="audio"]
    assert len(audio)==1, path
    if codec:assert len(j["streams"])==1 and audio[0]["codec_name"]==codec,path
    duration=float(j["format"]["duration"])
    assert lo<=duration<=hi,(path,duration)
    return duration
def main():
    report=[]
    sources=SOURCES+list(ll_sources())
    expected={"harf/"+r["ses"] for r in json.loads((ROOT.parent/"content/elifba/harfler.json").read_text(encoding="utf-8"))["harfler"]}
    expected.update("ezan/"+n+".m4a" for n in ("sabah","ogle","ikindi","aksam","yatsi"))
    all_paths=[n for row in sources for n in row[3]]
    assert len(all_paths)==len(set(all_paths))==33 and set(all_paths)==expected
    with tempfile.TemporaryDirectory() as tmp:
        p=pathlib.Path(tmp)
        for label,url,sha1,paths,lo,hi in sources:
            print("Preparing source:",label,flush=True)
            time.sleep(1.0)
            source=p/(label+".source")
            subprocess.run(["curl","--fail","--location","--silent","--show-error","--retry","4","--max-time","180","--max-filesize","100000000","--proto","=https","--proto-redir","=https","--user-agent","KuranKerimAudioBuilder/1.0 (https://github.com/mmaapps/Kuran)","-o",str(source),BASE+url],check=True)
            raw=source.read_bytes()
            if sha1:assert hashlib.sha1(raw).hexdigest()==sha1,label
            source_seconds=audio_duration(source,lo,hi)
            target=p/(label+".m4a")
            # No splice, synthetic voice, speed change or invented recitation.
            subprocess.run(["ffmpeg","-nostdin","-v","error","-y","-i",str(source),"-map","0:a:0","-vn","-ac","1","-ar","44100","-c:a","aac","-b:a","96k","-movflags","+faststart",str(target)],check=True)
            seconds=audio_duration(target,lo,hi,"aac")
            assert abs(seconds-source_seconds)<1.0,(label,seconds,source_seconds)
            data=target.read_bytes()
            assert len(data)>1000,label
            for name in paths:
                dest=ROOT/name
                dest.parent.mkdir(parents=True,exist_ok=True)
                dest.write_bytes(data)
                report.append({"path":"assets/ses/"+name,"seconds":seconds,"sha256":hashlib.sha256(data).hexdigest(),"source_sha256":hashlib.sha256(raw).hexdigest(),"source":BASE+url})
            print(f"{label}: AAC, {seconds:.2f}s, {len(paths)} file(s)",flush=True)
    assert len(report)==33
    pathlib.Path("gercek-ses-raporu.json").write_text(json.dumps(report,indent=2),encoding="utf-8")
    print("28 letter recordings and 5 prayer-time audio files prepared")
if __name__=="__main__":main()
