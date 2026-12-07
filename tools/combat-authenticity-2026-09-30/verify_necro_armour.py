"""Read-only paired950 armour graph oracle; --write saves its exact runtime source pins."""
from pathlib import Path
import hashlib,sys
sys.dont_write_bytecode=True
ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'tools'))
import cache950
pins={}
def pin(index,group,file):
    pins[f'{index}.{group}.{file}']=hashlib.sha256(cache950.archive(index,group)[file]).hexdigest()
ids={56414,56415,59933,59935,55386,55489,55491}
for sid in range(48414,48421):
    row=cache950.params(sid);pin(22,sid>>5,sid&31)
    ids.update(value for value in row.values() if isinstance(value,int) and value>50000)
    if sid<48420:
        chance=('1%','1.5%','2%')[(sid-48414)%3]
        assert chance in row[2795] and ('dodge' if sid<48417 else 'Death Mark') in row[2795]
assert cache950.params(48420)[5818]==2 and cache950.params(48420)[5819]==4
assert cache950.params(52526)[2794]=='Veil Breach'
pin(22,52526>>5,52526&31)
for id in ids:pin(19,id>>8,id&255)
text='# Exact paired950 Necromancy set graphs, all authored variants and negative controls.\n'+''.join(k+'='+v+'\n' for k,v in sorted(pins.items()))
out=ROOT/'Valthyron952/resources/native950/necro-armour-950.properties'
if '--write' in sys.argv:out.write_text(text,encoding='ascii')
else:assert out.read_text(encoding='ascii')==text,'Necromancy armour source pins changed'
print(f'PASS {len(pins)} exact pins, {len(ids)} item records, seven set structs and Veil Breach')
