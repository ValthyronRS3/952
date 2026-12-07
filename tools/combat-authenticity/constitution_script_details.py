import sys
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c,verify_950_lodestones as d,verify_950_ui_scripts as cs
for v in (34553600,34552064,34552320,34960384):print(hex(v),v>>24,(v>>8)&65535,v&255)
for sid in (2915,3126,12001,6451,12391,9379):
 ins,tail=cs.decode(c.archive(12,sid)[0],d.INVERSE,cs.WIDTHS950_CLIENT)
 print('SCRIPT',sid,'ARGS',tail[10:14].hex(),'\n'+'\n'.join(cs.lines(ins)))
