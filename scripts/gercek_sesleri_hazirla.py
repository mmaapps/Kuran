#!/usr/bin/env python3
"""Prepare documented real recordings, preserving the whole recorded utterance."""
import hashlib
import json
import pathlib
import subprocess
import tempfile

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
    return digest[0]+"/"+digest[:2]+"/"+name

# Ruaa GHAREEB, CC BY-SA 4.0. Exact original file names checked against Commons.
# No guessed or ambiguous recordings (e.g. Dalp.wav is inconsistently labeled).
MORE_LETTERS=[
    ("te","Taaudio.wav",None,"03_te.m4a"),
    ("se","Thaaudio.wav","a7e36f7765bdedc831fe474034423b9ae794e509","04_se.m4a"),
    ("cim","Jeemaudio.wav","469aa015a822e5006377409b786998fede1d31d9","05_cim.m4a"),
    ("ha","Haaudio.wav","906a01f5196c3888bd835cb0cc1dcbbf41fcf10f","06_ha.m4a"),
    ("ra","RAAUDIO.wav","c37d647e248a07bf46199a93e5e6b19b395dca4c","10_ra.m4a"),
    ("sin","Senaudio.wav",None,"12_sin.m4a"),
]
SOURCES.extend((label,commons_path(name),sha,["harf/"+dest],0.5,5)
               for label,name,sha,dest in MORE_LETTERS)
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
    with tempfile.TemporaryDirectory() as tmp:
        p=pathlib.Path(tmp)
        for label,url,sha1,paths,lo,hi in SOURCES:
            source=p/(label+".source")
            subprocess.run(["curl","--fail","--location","--silent","--show-error","--retry","3","--max-time","180","--max-filesize","100000000","--proto","=https","--proto-redir","=https","--user-agent","KuranKerimAudioBuilder/1.0 (https://github.com/mmaapps/Kuran)","-o",str(source),BASE+url],check=True)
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
            print(f"{label}: AAC, {seconds:.2f}s, {len(paths)} file(s)")
    assert len(report)==13
    pathlib.Path("gercek-ses-raporu.json").write_text(json.dumps(report,indent=2),encoding="utf-8")
    print("8 letter recordings and 5 prayer-time audio files prepared")
if __name__=="__main__":main()
