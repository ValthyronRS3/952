from pathlib import Path
import sys,re
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()))
import verify_950_lodestones as c
import verify_950_ui_scripts as d
queue=[(9566,[8471,14994,10767,9565,9566])];seen=set()
while queue and len(seen)<160:
 sid,path=queue.pop(0)
 if sid in seen:continue
 seen.add(sid)
 try:ins,tail=c.script(sid)
 except Exception:continue
 lines=list(d.lines(ins))
 if any('(0, 6712)' in line or '(0, 6713)' in line for line in lines):
  print('FOUND',path);Path(f'tools/authenticity-20261001/grace-script-{sid}.txt').write_text('\n'.join(str(i)+' '+line for i,line in enumerate(lines)));continue
 if len(path)<10:
  for line in lines:
   match=re.search(r'gosub\s+(\d+)',line)
   if match:queue.append((int(match[1]),path+[int(match[1])]))
print('Visited',len(seen),'pending',len(queue))
