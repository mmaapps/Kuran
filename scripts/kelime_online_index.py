#!/usr/bin/env python3
"""Index verified word audio by exact ZIP ranges and decoded SHA-256."""
import argparse, hashlib, json, pathlib, struct, zipfile, urllib.request, zlib
import xml.etree.ElementTree as ET
from kelime_ses_paketi import verse_records, mapping, ID, norm

SOURCE="https://huggingface.co/datasets/quranhive/quran_word_by_word_audio/resolve/8577ea2/"
ARCHIVE=SOURCE+"qh-quran-word-audio-files.zip"
FIXES={"002_281_008","003_152_032","003_161_014","019_077_006","019_097_004","055_014_005"}
LIMIT=2*1024*1024
def index(args):
    groups=mapping(args.mapping)
    xml=args.xml.read_bytes()
    root=ET.fromstring(xml)
    total=args.audio.stat().st_size
    records={}; mismatches=[]; absent=0; partial=0; besmele=0
    with zipfile.ZipFile(args.audio) as z,args.audio.open("rb") as raw:
        names={}
        for info in z.infolist():
            name=pathlib.PurePosixPath(info.filename).name
            if name.endswith(".mp3") and ID.fullmatch(name[:-4]):
                if name in names: raise ValueError("duplicate "+name)
                names[name]=info
        for s,a,rawtext,words,mode in verse_records(root,groups):
            if len(words)!=sum(bool(norm(w)) for w in rawtext.split()):mismatches.append(f"{s}:{a}")
            verse={}
            for i,text,aid in words:
                file=aid+".mp3"
                if aid in FIXES:
                    data=(args.fixes/file).read_bytes()
                    row=[text,aid,0,len(data),0,len(data),hashlib.sha256(data).hexdigest(),True]
                else:
                    info=names.get(file)
                    if not info or not 0<info.file_size<=LIMIT or not 0<info.compress_size<=LIMIT or info.compress_type not in (0,8) or info.flag_bits&1:
                        absent+=1;continue
                    raw.seek(info.header_offset)
                    head=raw.read(30)
                    if head[:4]!=b"PK\x03\x04": raise ValueError("invalid ZIP header")
                    name_len,extra_len=struct.unpack_from("<HH",head,26)
                    offset=info.header_offset+30+name_len+extra_len
                    if offset<0 or offset+info.compress_size>total: raise ValueError("invalid range")
                    data=z.read(info)
                    row=[text,aid,offset,info.compress_size,info.compress_type,info.file_size,hashlib.sha256(data).hexdigest(),False]
                if not 3<=len(data)<=LIMIT or not (data[:3]==b"ID3" or (data[0]==255 and data[1]&224==224)):
                    absent+=1;continue
                verse[str(i)]=row
                if mode=="partial":partial+=1
                if mode=="besmele_reuse_27_30":besmele+=1
            if verse: records[f"{s}:{a}"]=verse
    count=sum(map(len,records.values()))
    if count<58392: raise ValueError(f"Coverage regression: {count}")
    print(f"Additional matched words: partial={partial}; besmele_reuse={besmele}")
    print("Fatiha first verse audio keys:",json.dumps(sorted(records.get("1:1",{}))))
    out={"schema":1,"xml_sha256":hashlib.sha256(xml).hexdigest(),"archive_size":total,"count":count,"verses":records}
    args.output.parent.mkdir(parents=True,exist_ok=True)
    args.output.write_text(json.dumps(out,ensure_ascii=False,separators=(",",":")),encoding="utf-8")
    print(f"Online verified words: {count}; unmatched verses: {len(mismatches)}; absent audio: {absent}")
    if args.smoke:
        row=records.get("1:1",{}).get("2") or next(r for v in records.values() for r in v.values() if not r[7])
        if row[7]:row=next(r for v in records.values() for r in v.values() if not r[7])
        _,_,start,n,method,size,digest,_=row
        req=urllib.request.Request(ARCHIVE,headers={"Range":f"bytes={start}-{start+n-1}","Accept-Encoding":"identity"})
        with urllib.request.urlopen(req,timeout=30) as response:
            if response.status!=206 or response.headers.get("Content-Range")!=f"bytes {start}-{start+n-1}/{total}":
                raise ValueError("Server did not return requested partial content")
            data=response.read(n+1)
        if len(data)!=n: raise ValueError("Bad range length")
        decoded=zlib.decompress(data,-15) if method==8 else data
        if len(decoded)!=size or hashlib.sha256(decoded).hexdigest()!=digest: raise ValueError("Remote archive mismatch")
        print("Remote exact byte range + decoded SHA-256 OK")
if __name__=="__main__":
    p=argparse.ArgumentParser()
    for n in ("xml","mapping","audio","fixes","output"): p.add_argument("--"+n,required=True,type=pathlib.Path)
    p.add_argument("--smoke",action="store_true")
    index(p.parse_args())
