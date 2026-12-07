from pathlib import Path
import sys,json,struct
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as v
import verify_950_ui_scripts as d
m=json.loads((root/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950']
normal=v.INVERSE[0x7e3]
print('cam_forceangle normalized opcode',hex(normal))
for path in (root/'cache/12').glob('*.dat'):
 sid=int(path.stem)
 try:ins,tail=v.script(sid)
 except Exception:continue
 hits=[n for n,row in enumerate(ins) if row[2]==normal]
 if hits:
  print('SCRIPT',sid,'arity',struct.unpack('>I6H',tail[:16]),'length',len(ins))
  for n in hits:print('context',n,'\n'+'\n'.join(d.lines(ins[max(0,n-5):min(len(ins),n+5)])))
