from pathlib import Path
root=Path(__file__).resolve().parents[2]
stage=root/'tools/skills-authenticity/runecrafting-grip-stage'
for source in stage.glob('*.java'):
    target=root/'Valthyron952/game/com/rs/game/player/client'/source.name
    backup=root/'backups/skills-authenticity-20260929/root'/target.relative_to(root)
    if target.exists() and not backup.exists():
        backup.parent.mkdir(parents=True,exist_ok=True);backup.write_bytes(target.read_bytes())
    target.write_bytes(source.read_bytes().replace(b'\r\n',b'\n').replace(b'\n',b'\r\n'))
print('Published verified Runecrafting staff-grip dialogue-to-Make-X and bounded quantity action')
