import sys,json
sys.dont_write_bytecode=True
sys.path.insert(0,'tools')
import cache950
from inspect_native947_interface_slots import params,archive
import verify_950_ui_scripts as cs
from pathlib import Path
r=Path('tools/settings-pass/combat')
x=params(14690);(r/'regenerate-struct.json').write_text(json.dumps(x,indent=2));print(x)
m=json.loads(Path('protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950'];iv={int(v['opcode950'],16):int(k,16) for k,v in m.items()}
i,t=cs.decode(archive(12,9670)[0],iv,cs.WIDTHS950_CLIENT);(r/'cs9670.txt').write_text('\n'.join(cs.lines(i)));print('\n'.join(cs.lines(i)))
