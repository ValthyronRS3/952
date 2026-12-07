from pathlib import Path
root=Path(__file__).resolve().parents[2]
for source in (root/'tools/skills-authenticity/dg-recess-stage').glob('*.java'):
 target=root/'Valthyron952/game/com/rs/game/player/client'/source.name
 backup=root/'backups/skills-authenticity-20260929/root'/target.relative_to(root)
 if target.exists() and not backup.exists():
  backup.parent.mkdir(parents=True,exist_ok=True);backup.write_bytes(target.read_bytes())
 target.write_bytes(source.read_bytes().replace(b'\r\n',b'\n').replace(b'\n',b'\r\n'))
print('Published remastered coloured recess placement and guarded Mix All')
