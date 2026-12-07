#!/usr/bin/env python3
"""Independently decode current950 social buttons and input scripts; pin the UI assets."""
import argparse, hashlib, json, sys
from pathlib import Path
sys.dont_write_bytecode = True
import verify_950_components as c
ROOT = Path(__file__).resolve().parents[1]
ASSET = ROOT / 'Valthyron952/resources/native950/social-ui-950.properties'
REPORT = ROOT / 'protocol-analysis/social-ui-950-evidence.json'
BUTTONS = [(20,103,2,'Add friend'),(28,104,3,'Remove friend'),(55,105,4,'Add ignore'),(63,1419,5,'Remove ignore')]
SCRIPTS = [103,104,105,111,109,2688,1633,1892,1893,197,195,203,6306,6307,1600,1596,1419,675,9666,1564,2026,112,1548,1750,2018,2019,1122,1175,1176,2254,344,4591,
           4213,4408,123,124,127,128,4551,4552,4553,13914,13961,125,129,3099,10588,10589,11297,3098]
def derive():
    mapping=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950']
    inverse={int(v['opcode950'],16):int(k,16) for k,v in mapping.items()}
    files={}
    for face in [1441,1108,1109,1418,1469,1476]:
        for file,raw in c.archive(3,face).items():files[f'3.{face}.{file}']=raw
    for file in [501,556,732,735,747,749,880]:files[f'3.1477.{file}']=c.archive(3,1477)[file]
    files['22.665.24']=c.archive(22,665)[24] # struct21304 central slot1007
    files['3.1448.5']=c.archive(3,1448)[5]
    files['3.1448.9']=c.archive(3,1448)[9]
    files['22.665.16']=c.archive(22,665)[16] # struct21296: Friends List slot14
    scripts={}
    for script in SCRIPTS:
        raw=c.archive(12,script)[0];files[f'12.{script}.0']=raw
        ins,meta=c.cs.decode(raw,inverse);scripts[str(script)]={'instructions':c.cs.lines(ins),'metadataHex':meta.hex()}
    rows=[]
    for component,script,mode,label in BUTTONS:
        decoded=c.decode(files[f'3.1441.{component}'])
        assert decoded['format']==11 and decoded['type']==0 and decoded['optionMask']==2 and decoded['ops']==[label]
        assert not decoded.get('onOp'), 'Native button unexpectedly invokes a local script'
        ins,_=c.cs.decode(files[f'12.{script}.0'],inverse)
        pairs=[(op,arg) for a,b,op,arg,raw in ins]
        assert any(pairs[n]==(0x511,(0,mode)) and pairs[n+1]==(0x195,33555712) for n in range(len(pairs)-1))
        assert (0x895,675) in pairs and (0x895,1564) in pairs and (0x895,2026) in pairs
        rows.append({'component':component,'operation':1,'slot':-1,'item':-1,'label':label,'script':script,'mode':mode,'componentFields':decoded})
    join=c.decode(files['3.1109.13'])
    assert join['ops']==['Join Chat'] and join['optionMask']==2 and not join.get('onOp')
    ins,_=c.cs.decode(files['12.111.0'],inverse);pairs=[(op,arg) for a,b,op,arg,raw in ins]
    assert any(pairs[n:n+2]==[(0x511,(0,10)),(0x195,33555712)] for n in range(len(pairs)-1))
    setup={str(n):c.decode(files[f'3.1108.{n}']) for n in [4,9,11,13,15,17,20,33]}
    assert setup['4']['onLoad'][-1]==1007 and setup['4']['onLoad'][0]==8420
    assert setup['9']['ops']==['Set prefix','Disable'] and setup['9']['optionMask']==6
    ranks=['Anyone','Any friends','Recruit+','Corporal+','Sergeant+','Lieutenant+','Captain+','General+','Only me']
    for n in ['11','13']:
        assert setup[n]['ops']==ranks and setup[n]['optionMask']==1022 and not setup[n].get('onOp')
    assert setup['15']['ops']==['','','']+ranks[3:] and setup['15']['optionMask']==1008
    assert setup['20']['ops']==['Toggle CoinShare'] and setup['33']['ops']==['Close']
    for script,mode in [(109,8),(2688,15)]:
        ins,_=c.cs.decode(files[f'12.{script}.0'],inverse);pairs=[(op,arg) for a,b,op,arg,raw in ins]
        assert any(pairs[n:n+2]==[(0x511,(0,mode)),(0x195,33555712)] for n in range(len(pairs)-1))
    # The current friend renderer returns on zero before its recycled-child cleanup.
    # The ignore renderer runs that cleanup first. Replaying the same incomplete125 is insufficient.
    zero_returns={}
    for script,local in [(125,14),(129,8)]:
        ins,_=c.cs.decode(files[f'12.{script}.0'],inverse)
        pairs=[(op,arg) for a,b,op,arg,raw in ins]
        guard=[(0x35e,local),(0x511,(0,0)),(0x647,1),(0x713,1),(0x495,0)]
        matches=[n for n in range(len(pairs)-4) if pairs[n:n+5]==guard]
        assert len(matches)==1
        zero=matches[0];hides=[n for n,(op,arg) in enumerate(pairs) if op==0x4a9]
        assert min(hides)>zero if script==125 else max(hides)<zero
        zero_returns[str(script)]={'zeroGuardInstruction':zero,'childHideInstructions':hides}
    ins,_=c.cs.decode(files['12.4552.0'],inverse)
    pairs=[(op,arg) for a,b,op,arg,raw in ins]
    for resolver in [3099,10588,10589,11297,3098]:
        assert any(pairs[n:n+2]==[(0x895,resolver),(0x5,0)] for n in range(len(pairs)-1))
    # Keep the visible tab unchanged: the reset procedure has no IF_SETHIDE operation.
    assert not any(op==0xe4 for op,arg in pairs)
    pins={key:hashlib.sha256(raw).hexdigest() for key,raw in sorted(files.items())}
    asset='# Independently decoded by tools/verify_950_social_ui.py; logical950 cache files.\n'+''.join(f'{k}={v}\n' for k,v in pins.items())
    report=json.dumps({'interface':1441,'mount':'1448:9 or1477:501 (enum7716 key14 struct21296 param3505)','page':'Community/Social4.3','frame':'1477:749 ->1418:2 ->1469',
      'buttons':rows,'friendsChatSetup':setup,'scripts':scripts,'bindings':pins,'zeroCountRendering':zero_returns,'removeRefresh':'On committed REMOVE_FRIEND replay4552 then124 with1441:4, the redraw portion of4553 without changing list mode. REMOVE_IGNORE uses128 with1441:43;129 already clears unused children before its zero return.','confirmation':'112 mode3 invokes2018(8), opening1476 at1477:880.1176 invokes2254 to close it then344 emits REMOVE_FRIEND;1175 cancels via2254.',
      'escape':'112 invokes1750 for the current mode;1750 emits PAUSE then1548 resets input. Prompt675 may emit CLOSE_MODAL; acquisition gives1500ms echo grace.'},indent=2)+'\n'
    return asset,report
if __name__=='__main__':
    p=argparse.ArgumentParser();p.add_argument('--write',action='store_true');a=p.parse_args();asset,report=derive()
    if a.write:ASSET.write_text(asset,newline='\n');REPORT.write_text(report,newline='\n')
    else:assert ASSET.read_text()==asset and REPORT.read_text()==report,'Social UI evidence changed; inspect before --write'
    print('PASS: current950 social UI scripts and cache bindings')
