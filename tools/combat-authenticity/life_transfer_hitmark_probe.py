import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'tools'))
from verify_950_hitbars import cache,hitmark
from verify_950_zero_hits import sprite
rows={}
for id,raw in cache.archive(2,46).items():
 try:d=hitmark(raw)
 except Exception as exc:
  print('UNDECODED',id,type(exc).__name__,str(exc));continue
 if id>=470 or 'second' in d.get('text','').lower() or '+' in d.get('text',''):
  rows[id]={'sha256':hashlib.sha256(raw).hexdigest(),'decoded':d}
(ROOT/'protocol-analysis/combat-authenticity-2026-09-30-life-transfer-hitmarks.json').write_text(json.dumps(rows,indent=2)+'\n',encoding='utf-8')
mark=rows[496]
assert mark['decoded']['text']=='+%1s' and mark['decoded']['numerator']==mark['decoded']['denominator']==1
assert 'sprite0' not in mark['decoded'] and 'targets' not in mark['decoded']
evidence={'definition':mark,'wire_value_for_21_seconds':21,'sprites':{}}
from PIL import Image,ImageDraw
canvas=Image.new('RGBA',(480,150),(25,25,25,255));draw=ImageDraw.Draw(canvas)
for col,id in enumerate((31328,31329,31330)):
 raw=cache.archive(8,id)[0];rgba,description=sprite(raw)
 evidence['sprites'][id]={'address':f'8/{id}/0','sha256':hashlib.sha256(raw).hexdigest(),'decoded':description}
 im=Image.new('RGBA',(len(rgba[0]),len(rgba)));im.putdata([p for row in rgba for p in row]);im=im.resize((im.width*4,im.height*4),Image.Resampling.NEAREST)
 canvas.alpha_composite(im,(col*150+10,35));draw.text((col*150+10,10),str(id),fill='white')
canvas.save(ROOT/'protocol-analysis/combat-authenticity-2026-09-30-life-transfer-sprites.png')
(ROOT/'protocol-analysis/combat-authenticity-2026-09-30-life-transfer-effect.json').write_text(json.dumps(evidence,indent=2)+'\n',encoding='utf-8')
print(json.dumps(evidence,indent=2))
