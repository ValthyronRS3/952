"""Bounded functional EZK census and deliberately rejected broken/noted records."""
from pathlib import Path
import sys, hashlib, json
sys.dont_write_bytecode=True
sys.path.insert(0,'tools')
import cache950 as c
functional=[52511,52513,52515,52516,52518,52519,52521,52522,52524,52525,52527,52528,52533,52535,52537,52539,52541,52543,54336,54337,54339,55137,55138,55140]
rejected=[52512,52514,52517,52520,52523,52526,52529,52534,52536,52538,52540,52542,52544,54338,54340,55139,55141]
addresses={(19,i>>8,i&255) for i in functional+rejected}
addresses.update((22,i>>5,i&31) for i in [51671,51672,51667,50073,14930])
addresses.update((2,11,i) for i in [8928,4332,4333,4338,5524,5525,5527,3793,5200,3382,3385,2796,686])
pins=[]
for index,group,file in sorted(addresses):
 raw=c.archive(index,group)[file]
 assert raw,(index,group,file)
 pins.append(f'{index}.{group}.{file}={hashlib.sha256(raw).hexdigest()}')
Path('Valthyron952/resources/native950/ekzekkil-950.properties').write_text('# Current Igneous Showdown and physical Ashen Vow: exact950 items, including rejected variants.\ncount='+str(len(pins))+'\n'+'\n'.join(pins)+'\n',encoding='utf-8')
Path('protocol-analysis/combat-authenticity-2026-09-30-ezk-cache.json').write_text(json.dumps({'functional':functional,'rejected':rejected,'pins':len(pins),'structs':{i:c.params(i) for i in [51671,51672,51667,50073]}},indent=2),encoding='utf-8')
print('PASS',len(pins),'EZK pins')
