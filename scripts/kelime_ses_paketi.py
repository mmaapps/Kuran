#!/usr/bin/env python3
"""Build a local word audio archive. Never align across different verse texts."""
import argparse, collections, csv, hashlib, json, pathlib, re, unicodedata, zipfile
import xml.etree.ElementTree as ET

PAUSE = dict.fromkeys(range(0x06D6, 0x06DD))
ID = re.compile(r"[0-9]{3}_[0-9]{3}_[0-9]{3}")
def norm(word):
    # Only presentation elongation and equivalent sukun glyphs are normalized.
    # Do not strip vowels, shadda, hamza, superscript alif or small Quranic letters.
    return unicodedata.normalize("NFC", word.translate(PAUSE).replace("\u0640","").replace("\u06e1","\u0652"))
def key(s,a,w):
    return f"{s:03d}_{a:03d}_{w:03d}"
def mapping(path):
    rows=collections.defaultdict(list)
    with path.open(encoding="utf-8-sig",newline="") as f:
        for r in csv.DictReader(f,delimiter="\t"):
            s,a=int(r["surah"]),int(r["ayah"])
            w=float(r["word"])
            if not w.is_integer() or not 1<=w<=286: raise ValueError(r)
            w=int(w)
            audio=r["wordplay"].strip()
            if not ID.fullmatch(audio): raise ValueError(r)
            if r["word_id"].strip()!=f"#{s}:{a}:{w}": raise ValueError(r)
            rows[s,a].append((w,r["arb_word"],audio))
    for verse,group in rows.items():
        group.sort()
        if [r[0] for r in group]!=list(range(1,len(group)+1)): raise ValueError(f"bad indices {verse}")
    return rows
def align(raw,group):
    tokens=[(i,w,norm(w)) for i,w in enumerate(raw.split(),1) if norm(w)]
    if [v[2] for v in tokens]!=[norm(r[1]) for r in group]: return None
    return [(i,w,r[2]) for (i,w,_),r in zip(tokens,group)]
def available(raw,group):
    """Use full verse match first. For equal token counts, accept only exact,
    unique, same-position words supported by an immediate matching neighbor."""
    full=align(raw,group)
    if full is not None:return full
    tokens=[(i,w,norm(w)) for i,w in enumerate(raw.split(),1) if norm(w)]
    left=[x[2] for x in tokens]
    right=[norm(r[1]) for r in group]
    if len(left)!=len(right):return []
    lc,rc=collections.Counter(left),collections.Counter(right)
    same=[x==y for x,y in zip(left,right)]
    return [(i,w,group[j][2]) for j,(i,w,n) in enumerate(tokens)
            if same[j] and lc[n]==rc[n]==1 and
            ((j>0 and same[j-1]) or (j+1<len(same) and same[j+1]))]

def besmele(raw,donor_raw,donor_group):
    """Only the complete four-word, identically vocalized suffix of 27:30.
    This is an explicit reuse of word recordings, not a different verse reading."""
    source=align(donor_raw,donor_group)
    if source is None:return []
    target=[(i,w) for i,w in enumerate(raw.split(),1) if norm(w)]
    if len(target)!=4 or len(source)<4:return []
    suffix=source[-4:]
    if [norm(w) for _,w in target]!=[norm(w) for _,w,_ in suffix]:return []
    return [(i,w,r[2]) for (i,w),r in zip(target,suffix)]

def verse_records(root,groups):
    donor=root.find("./sura[@index='27']/aya[@index='30']")
    for sura in root.findall("sura"):
        s=int(sura.attrib["index"])
        for aya in sura.findall("aya"):
            a=int(aya.attrib["index"])
            raw=aya.attrib["text"]
            group=groups.get((s,a),[])
            result=available(raw,group)
            mode="full" if align(raw,group) is not None else "partial"
            if (s,a)==(1,1) and not result and donor is not None:
                result=besmele(raw,donor.attrib["text"],groups.get((27,30),[]))
                if result:mode="besmele_reuse_27_30"
            yield s,a,raw,result,mode

def build(args):
    xml=args.xml.read_bytes()
    root=ET.fromstring(xml)
    rows=mapping(args.mapping)
    report={"matched":0,"missing":0,"mismatch_verses":[],"missing_audio":[],"partial_words":0,"besmele_reused":0}
    used=set()
    with zipfile.ZipFile(args.audio) as source, zipfile.ZipFile(args.output,"w",compression=zipfile.ZIP_STORED,allowZip64=True) as out:
        by_name={}
        for info in source.infolist():
            name=pathlib.PurePosixPath(info.filename).name
            if name.endswith(".mp3") and ID.fullmatch(name[:-4]):
                if name in by_name: raise ValueError(f"duplicate source {name}")
                by_name[name]=info
        for sn,an,raw,aligned,mode in verse_records(root,rows):
            expected=sum(bool(norm(w)) for w in raw.split())
            report["missing"]+=expected-len(aligned)
            if expected!=len(aligned):
                report["mismatch_verses"].append(f"{sn}:{an}")
            for i,word,aid in aligned:
                dest=key(sn,an,i); audio=aid+".mp3"
                fix=args.fixes/audio if args.fixes else None
                try:
                    if fix and fix.is_file(): data=fix.read_bytes()
                    else:
                        info=by_name[audio]
                        if not 0<info.file_size<=2*1024*1024: raise ValueError("invalid audio length")
                        data=source.read(info)
                except (KeyError,ValueError):
                    report["missing_audio"].append(dest);report["missing"]+=1;continue
                if not 3<=len(data)<=2*1024*1024 or not (data[:3]==b"ID3" or (data[0]==0xff and data[1]&0xe0==0xe0)):
                    report["missing_audio"].append(dest);report["missing"]+=1;continue
                if dest in used: raise ValueError(dest)
                used.add(dest)
                out.writestr(dest+".mp3",data)
                out.writestr(dest+".json",json.dumps({"metin":word,"dosya":dest+".mp3","sha256":hashlib.sha256(data).hexdigest()},ensure_ascii=False))
                report["matched"]+=1
                if mode=="partial":report["partial_words"]+=1
                if mode=="besmele_reuse_27_30":report["besmele_reused"]+=1
        if not report["matched"]: raise ValueError("No verified matching words")
        out.writestr("manifest.json",json.dumps({"schema":1,"xml_sha256":hashlib.sha256(xml).hexdigest(),"count":report["matched"],"missing":report["missing"],"source":"QuranHive","license":"CC BY 4.0","source_revision":"8577ea2","mapping_revision":"c0aac9f"}))
    args.report.write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding="utf-8")
    print("Additional matched words:",json.dumps({"partial":report["partial_words"],"besmele_reuse":report["besmele_reused"]}))
    print(f"Eşleşen: {report['matched']}; eksik: {report['missing']}; uyuşmayan âyet: {len(report['mismatch_verses'])}")
if __name__=="__main__":
    p=argparse.ArgumentParser()
    for name in ("xml","mapping","audio","output","report"): p.add_argument("--"+name,type=pathlib.Path,required=True)
    p.add_argument("--fixes",type=pathlib.Path)
    build(p.parse_args())
