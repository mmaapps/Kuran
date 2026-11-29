#!/usr/bin/env python3
"""Measure orthographic differences without silently accepting unmatched audio."""
import argparse, collections, itertools, json, pathlib, unicodedata
import xml.etree.ElementTree as ET
from kelime_ses_paketi import mapping, norm, PAUSE, verse_records

def old(w): return unicodedata.normalize("NFC",w.translate(PAUSE))
def report(xml, table):
    groups=mapping(table)
    totals=collections.Counter()
    pairs=collections.Counter()
    examples=[]
    for sura in ET.parse(xml).getroot().findall("sura"):
        s=int(sura.attrib["index"])
        for aya in sura.findall("aya"):
            a=int(aya.attrib["index"])
            g=groups.get((s,a),[])
            raw=aya.attrib["text"]
            t=[w for w in raw.split() if norm(w)]
            u=[r[1] for r in g]
            totals["verses"]+=1
            totals["words"]+=len(t)
            if [old(w) for w in t]==[old(w) for w in u]:
                totals["strict_words"]+=len(t)
            if [norm(w) for w in t]==[norm(w) for w in u]:
                totals["safe_words"]+=len(t)
                continue
            totals["unmatched_verses"]+=1
            if len(t)!=len(u):
                totals["token_count_mismatch"]+=1
                if len(examples)<50:examples.append({"verse":f"{s}:{a}","reason":"token_count","tanzil":t,"source":u})
                continue
            for i,(x,y) in enumerate(zip(t,u),1):
                if norm(x)==norm(y):continue
                import difflib
                for tag,i1,i2,j1,j2 in difflib.SequenceMatcher(None,norm(x),norm(y),autojunk=False).get_opcodes():
                    if tag=="equal":continue
                    l=" ".join(f"U+{ord(c):04X}" for c in norm(x)[i1:i2])
                    r=" ".join(f"U+{ord(c):04X}" for c in norm(y)[j1:j2])
                    pairs[(l,r)]+=1
                if len(examples)<50:examples.append({"verse":f"{s}:{a}","word":i,"tanzil":x,"source":y})
    for s,a,raw,items,mode in verse_records(ET.parse(xml).getroot(),groups):
        totals["available_words"]+=len(items)
        if mode=="partial":totals["partial_words"]+=len(items)
        if mode=="besmele_reuse_27_30":totals["besmele_reuse"]+=len(items)
    assert totals["available_words"]>=totals["safe_words"]>=totals["strict_words"],totals
    return {"totals":dict(totals),"differences":[{"tanzil":l,"source":r,"count":n} for (l,r),n in pairs.most_common(30)],"examples":examples}
if __name__=="__main__":
    p=argparse.ArgumentParser()
    for k in ("xml","mapping","output"):p.add_argument("--"+k,type=pathlib.Path,required=True)
    args=p.parse_args()
    result=report(args.xml,args.mapping)
    args.output.write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding="utf-8")
    print("Alignment totals:",json.dumps(result["totals"]))
    print("Top remaining differences:",json.dumps(result["differences"][:12]))
    print("Sample remaining mismatches:",json.dumps(result["examples"][:6],ensure_ascii=False))
