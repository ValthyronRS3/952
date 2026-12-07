import pathlib, shutil
root=pathlib.Path('.')
backup=root/'backups/authenticity-20261001'
files=['Valthyron952/game/com/rs/game/player/TemporaryAttributes.java']
files += ['Valthyron952/game/com/rs/game/player/client/'+n+'.java' for n in ['Native950ItemState','Native950Containers','Native950Magic','Native950CombatRuneCost','Native950Skilling','Native950Production','Native950Interactions']]
for rel in files:
 dest=backup/rel
 if not dest.exists():
  dest.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(root/rel,dest)
(backup/'initial-files.txt').write_text('\n'.join(files))
p=root/'tools/authenticity-20261001/fetch_pouches.py'
s=p.read_text();s=s.replace("titles=['Small rune pouch','Large rune pouch','Grasping rune pouch','Small rune pouch (red)','Large rune pouch (red)','Grasping rune pouch (red)']", "titles=[base+suffix for base in ['Small rune pouch','Large rune pouch','Grasping rune pouch'] for suffix in ['']+[' ('+c+')' for c in ['red','blue','yellow','green','purple','orange','pink','black']]]")
p.write_text(s)
