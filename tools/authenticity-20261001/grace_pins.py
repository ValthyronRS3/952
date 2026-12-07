from pathlib import Path
import sys,hashlib
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()))
import cache950 as c
rows=[]
for id in [44546,44548,44550,53920,53921]+list(range(29275,29287))+[51490,51491,39812,39814,44559,44560,39808,44558,2572,20653,20655,20657,20659,41069,34037,51678,39818,51277,10132,2064,20667,6573,32208,36365]:rows.append((19,id>>8,id&255))
for id in [30214,35985,52157,25054,25055]:rows.append((2,69,id))
for id in [5828,17012,12676,12677,8471]:rows.append((12,id,0))
rows.append((18,26022>>7,26022&127))
rows.append((17,10742>>8,10742&255))
rows.append((2,41,124))
for id in [92239,92240,92241,92242,92243,92244,92245,92246,92247,92248,92249,92250,92251,92252,98306,99425,100858,109556,110588,111299,117415]:rows.append((16,id>>8,id&255))
lines=[]
for idx,archive,file in rows:
 raw=c.archive(idx,archive)[file];lines.append(f'{idx}.{archive}.{file}='+hashlib.sha256(raw).hexdigest())
Path('Valthyron952/resources/native950/grace-of-the-elves-950.properties').write_text('count='+str(len(lines))+'\n'+'\n'.join(lines)+'\n')
print('Grace pins',len(lines))

