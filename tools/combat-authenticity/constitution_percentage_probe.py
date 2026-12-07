import sys
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c,verify_950_lodestones as d,verify_950_ui_scripts as cs
for sid in (16856,21118,21120,16860,10887,11078):
 ins,tail=cs.decode(c.archive(12,sid)[0],d.INVERSE,cs.WIDTHS950_CLIENT)
 print('SCRIPT',sid,'ARGS',tail[10:14].hex(),'\n'+'\n'.join(cs.lines(ins)))
