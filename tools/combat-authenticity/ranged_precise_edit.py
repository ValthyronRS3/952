from pathlib import Path
p=Path('Valthyron952/game/com/rs/game/player/client/Native950RangedMagicAbilityExpansion.java')
s=p.read_text()
rows=s.splitlines()
changed=0
for at,line in enumerate(rows):
 if 'hit(p,' not in line or 'rolls' not in line or 'private static' in line or 'return hit' in line:continue
 if 't.strike' in line:
  if 'rolls,t.index)' in line:line=line.replace('rolls,t.index)','rolls,t.index,t.strike.loadout.precise)')
  else:line=line.replace(',rolls)',',rolls,t.strike.loadout.precise)')
 elif 'b.strike' in line:line=line.replace(',rolls)',',rolls,b.strike.loadout.precise)')
 elif 'st.base' in line:line=line.replace(',rolls)',',rolls,st.loadout.precise)')
 elif 'strike.base' in line:line=line.replace(',rolls)',',rolls,strike.loadout.precise)')
 else:raise AssertionError(line)
 assert line!=rows[at],line
 rows[at]=line;changed+=1
assert changed==9,changed
p.write_text('\n'.join(rows)+'\n')
print('Migrated',changed,'secondary/delayed hit sites')

