import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
from dis950 import Image,EXE_950,fmt
d=json.loads((root/'protocol-analysis/950-native.json').read_text());img=Image(EXE_950)
spans={'client14Entry':(0x140154780,60),'client14Descriptor':(0x140154b50,0x35),'client14Header':(0x140154b7b,0x31),'client14Record':(0x140154c14,0x73),'client14Final':(0x140154cd5,0x67),'client14Domain':(0x140154bb3,0x19),'nativeVarcDomain':(0x1402ab6b0,0x12),'nativeVarcInput':(0x140141e05,0x27),'flushCall':(0x1401489b4,0x29),'ack136':(0x140141630,0x69)}
spans.update({'integerCodec':(0x1403f2eb0,0x35),'integerTypeSelector':(0x1403f2d10,0x36),'integerCodecRegistration':(0x1402aab63,0x28),'nativeEditorClose':(0x1401fafe0,0x1c)})
report={'clientSha256':hashlib.sha256(Path(EXE_950).read_bytes()).hexdigest(),'inputDescriptor':d['tables']['client']['packets'][14],'ackDescriptor':d['tables']['server']['packets'][136],'ackBinding':next(h for h in d['handlers'] if h['opcode']==136),'spans':{}}
for name,(a,n) in spans.items():
 report['spans'][name]={'address':hex(a),'length':n,'bytes':img.read(a,n).hex(),'instructions':[fmt(i) for i in img.dis(a,n)]}
(Path(__file__).resolve().parent/'protocol-proof.json').write_text(json.dumps(report,indent=2),encoding='utf-8')
print('SHA',report['clientSha256']);print('Input',report['inputDescriptor']);print('Ack',report['ackDescriptor']);print('Ack native binding',report['ackBinding']['binding'])
