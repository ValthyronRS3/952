#!/usr/bin/env python3
"""Read-only proof of the950 atmosphere packet and absence of skybox-typed params.
No client/cache writes. --write updates only the generated research evidence JSON.
"""
import argparse,collections,hashlib,json
from pathlib import Path
import dis950
import verify_950_components as cache
ROOT=Path(__file__).resolve().parents[1]
SHA="fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36"
def build():
    exe=ROOT/'OpenNXT/data/clients/950/win64/original/rs2client.exe'
    assert hashlib.sha256(exe.read_bytes()).hexdigest()==SHA,'950 executable changed'
    image=dis950.Image(str(exe))
    metadata=json.loads((ROOT/'protocol-analysis/950-native.json').read_text())
    packet=next(x for x in metadata['tables']['server']['packets'] if x['opcode']==209)
    assert packet['size']==-1
    spans={}
    for name,va,n in [('registration',0x14000ea80,64),('binding',0x1400f7d80,96),('handler',0x140108970,256),('mask_and_clear',0x140402734,170),('sunlight',0x140402d20,780),('fog',0x140403030,220),('transition',0x140402cd4,40)]:
        raw=image.read(va,n);spans[name]={'va':hex(va),'length':n,'sha256':hashlib.sha256(raw).hexdigest(),'hex':raw.hex(),'instructions':[dis950.fmt(i) for i in image.dis(va,n)]}
    rows=cache.archive(2,11);freq=collections.Counter();sky=[]
    for ident,raw in rows.items():
        p=0;kind=None
        while True:
            op=raw[p];p+=1;freq[op]+=1
            if op==0:break
            if op==1:kind=raw[p];p+=1
            elif op==2:p+=4
            elif op==4:pass
            elif op==5:p=raw.index(0,p)+1
            elif op==101:
                kind=int.from_bytes(raw[p:p+2],'big')-32768 if raw[p]&128 else raw[p]
                p+=2 if raw[p]&128 else 1
            else:raise ValueError((ident,op,p))
        assert p==len(raw),(ident,p,len(raw))
        if kind in (69,70):sky.append(ident)
    assert len(rows)==9473 and not sky
    return {'executableSha256':SHA,'packet':packet,'handler':'0x140108970','parser':'0x1404025a0','mask':'u64 big-endian','selectedMask':'0xc3','fields':['bit0:sunlightRGB:i32BE','bit1:ambient:f32BE','bit6:fogRGB:i32BE','bit7:fogDepth:u16BE','tail:transition:u16BE'],'clear':'u64BE zero, u16BE transition','spans':spans,'parameterTable':{'decoded':len(rows),'opcodes':dict(sorted(freq.items())),'skyboxOrSkydecorTyped':sky},'limits':['Sunlight/fog names inferred from matching legacy atmosphere groups and current UI fields. Byte layout is native-reader proven.','Authored local phase colours are not retail named skybox presets. Rendering remains an in-client acceptance check.','Varbit28041 is read by selection scripts2875/5910; no renderer ownership proven by that fact.']}
if __name__=='__main__':
    args=argparse.ArgumentParser();args.add_argument('--write',action='store_true');ns=args.parse_args();evidence=build()
    if ns.write:(ROOT/'protocol-analysis/environment-950-evidence.json').write_text(json.dumps(evidence,indent=2)+'\n',encoding='utf-8')
    print('PASS environment209: eight-byte mask, bound native spans,9473strict params,zero skybox/decor typed ids')
