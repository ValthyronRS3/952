import sys
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'tools'))
import cache950 as c
pairs=[(14678,40935),(14684,40936),(14684,52785),(14701,40941),(14668,45048),(19251,46276),(19342,47221),(19343,45450),(14728,45046),(19254,46275)]
for base,up in pairs:
 a,b=c.params(base),c.params(up)
 print(base,up,b.get(2794),'animation2797:',a.get(2797),b.get(2797),'effect:',a.get(2803),b.get(2803),'typed diffs:',{k:(a.get(k),v) for k,v in b.items() if a.get(k)!=v and k not in (2794,2795)})
