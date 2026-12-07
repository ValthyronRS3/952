import sys,hashlib;from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).resolve().parent))
import cache950 as c
root=Path(__file__).resolve().parents[1];rows=['catalog.version=1']
for index,group,files in [(3,320,list(c.archive(3,320))),(3,1446,list(c.archive(3,1446)))]+[(12,s,[0])for s in [8488,8489,1522,8272,8273,8274,8019]]:
 for f in files:rows.append('pin.%d/%d/%d=%s'%(index,group,f,hashlib.sha256(c.archive(index,group)[f]).hexdigest()))
(root/'Valthyron952/resources/native950/hero-summary-950.properties').write_text('\n'.join(rows)+'\n')
print('Pinned',len(rows)-1,'Summary cache files')
