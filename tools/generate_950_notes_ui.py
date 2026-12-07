#!/usr/bin/env python3
"""Independently pin the current native Notes rows, toolbar and input contract."""
import sys,json,hashlib,argparse
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
ROOT=Path(__file__).resolve().parents[1]
def derive():
 m=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950'];inv={int(v['opcode950'],16):int(k,16) for k,v in m.items()}
 files={};evidence={}
 for face in [34,1417,975,979,1418,1469]:
  for child,raw in c.archive(3,face).items():files[f'3.{face}.{child}']=raw
 for child in [747,749,787,788]:files[f'3.1477.{child}']=c.archive(3,1477)[child]
 for sid in [2442,2443,2445,2448,2449,2450,2451,2452,2453,7799,16543,16544,16545,16546,16547,16554,16555,16557,16559,15938,7858,16561,16565,16563,16564,16569,13536,110,112,1548,1564,2026]:
  raw=c.archive(12,sid)[0];files[f'12.{sid}.0']=raw;ins,meta=c.cs.decode(raw,inv);evidence[str(sid)]={'instructions':c.cs.lines(ins),'metadata':meta.hex()}
 for row in [6006,6007]:files[f'2.41.{row}']=c.archive(2,41)[row]
 for row in [5134,5135,10607]:files[f'17.{row>>8}.{row&255}']=c.archive(17,row>>8)[row&255]
 assert c.decode(files['3.34.12'])['onLoad']==[2442,34]
 assert c.decode(files['3.1417.9'])['onLoad']==[2442,1417]
 assert c.decode(files['3.34.16'])['onLoad']==[16554,-2147483645,11]
 assert c.decode(files['3.1417.13'])['onLoad']==[16554,-2147483645,11]
 assert b'Add Note' in files['2.41.6006']
 # The client-local spinner and server palette MUST share the same native host. Decimal
 # hashes cannot be treated as947 component numbers: 1477:916 is a session warning label.
 for sid,expected in [(16569,(1477<<16)|788),(16547,(1477<<16)|788),(13536,(1477<<16)|787)]:
  ins,_=c.cs.decode(files[f'12.{sid}.0'],inv)
  assert any(op==0x511 and arg==(0,expected) for a,b,op,arg,raw in ins)
 assert c.decode(files['3.1477.788'])['parent']==787
 assert c.decode(files['3.1477.787'])['hidden'] is True

 # Authored Add Note is enum10607 row0 -> DBrow6006. Script16557's text/icon button sets
 # local16=1 before CC_FINDCHILD3(parent,row,local16), then16563 installs Add Note on that actor.
 # The native resolver encodes group0 directly; group>0 becomes((group+15)<<8)+child.
 import dis950
 from verify_950_social import assert_instruction
 im=dis950.Image(dis950.EXE_950)
 assert_instruction(im,0x1401f5ece,'test','eax, eax')
 assert_instruction(im,0x1401f5ed0,'jle','0x1401f5eda')
 assert_instruction(im,0x1401f5ed2,'add','eax, 0xf')
 assert_instruction(im,0x1401f5ed5,'shl','eax, 8')
 assert_instruction(im,0x1401f5ed8,'add','edx, eax')
 ins,_=c.cs.decode(files['12.16557.0'],inv);pairs=[(op,arg) for a,b,op,arg,raw in ins]
 assert [(0x511,(0,1)),(0x592,16)] in [pairs[n:n+2] for n in range(len(pairs)-1)]
 target=[(0x35e,0),(0x35e,4),(0x35e,16),(0x3c2,0),(0x511,(0,1)),(0x647,1),(0x713,19),(0x35e,19),(0x895,16563)]
 assert target in [pairs[n:n+len(target)] for n in range(len(pairs)-len(target)+1)]
 # Every authored note is its own dynamic group, with menu operations on child0.
 ins,_=c.cs.decode(files['12.2445.0'],inv);pairs=[(op,arg) for a,b,op,arg,raw in ins]
 target=[(0x35e,4),(0x35e,2),(0x511,(0,0)),(0x3c2,0),(0x511,(0,1)),(0x647,1),(0x713,49)]
 assert target in [pairs[n:n+len(target)] for n in range(len(pairs)-len(target)+1)]
 pins={k:hashlib.sha256(v).hexdigest() for k,v in sorted(files.items())}
 asset='# Native950 Notes cache bindings; tools/generate_950_notes_ui.py\n'+''.join(f'{k}={v}\n' for k,v in pins.items())
 report=json.dumps({'facts':{'faces':[34,1417],'rows':[12,9],'toolbar':[16,13],'addActor':1,'addActorProof':'16557 creates grouped toolbar row0, sets actionable child index1; native CC_FINDCHILD3 encodes group0 child1 as slot1','rowActors':[0]+[(n+15)<<8 for n in range(1,30)],'count':30,'strings':'2254..2283','varps':{'97':'enabled','98':'selection','99':'colours0..15','100':'colours16..29'},'rowOps':['Select','Edit','Colour','Delete'],'colourFace':975,'colourHost':'1477:788','colourWrapper':'1477:787','colourHostProof':'CS16569 and16547 literal96797460;CS13536 literal96797459','colourComponents':{'13':0,'11':1,'6':2,'9':3},'input':'script110 mode9 -> decoded STRING_DIALOGUE opcode17','onLoad':'2442 clears all strings; republish after mount, run2443 to render'},'scripts':evidence,'pins':pins},indent=2)+'\n'
 return asset,report
if __name__=='__main__':
 p=argparse.ArgumentParser();p.add_argument('--write',action='store_true');a=p.parse_args();asset,report=derive();ap=ROOT/'Valthyron952/resources/native950/notes-ui-950.properties';rp=ROOT/'protocol-analysis/notes-ui-950-evidence.json'
 if a.write:ap.write_text(asset);rp.write_text(report)
 else:assert ap.read_text()==asset and rp.read_text()==report
 print('PASS: current Notes rows, toolbar, colour and input bindings')
