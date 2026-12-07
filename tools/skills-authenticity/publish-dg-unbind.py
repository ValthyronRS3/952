from pathlib import Path
root=Path(__file__).resolve().parents[2]
stage=root/'tools/skills-authenticity/dg-unbind-stage'
for source in stage.glob('*.java'):
    target=(root/'Valthyron952/content/com/rs/game/player/content' if source.name=='InterfaceManager.java' else root/'Valthyron952/game/com/rs/game/player/client')/source.name
    backup=root/'backups/skills-authenticity-20260929/root'/target.relative_to(root)
    if target.exists() and not backup.exists():
        backup.parent.mkdir(parents=True,exist_ok=True);backup.write_bytes(target.read_bytes())
    target.write_bytes(source.read_bytes().replace(b'\r\n',b'\n').replace(b'\n',b'\r\n'))
print('Published native1183 unbinding with guarded saved-bind/copy custody and shared prompt service')
