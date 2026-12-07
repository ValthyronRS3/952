from pathlib import Path
import json,hashlib
root=Path(__file__).resolve().parents[2]
source=root/'Valthyron952/game/com/rs/game/player/client/Native950DgFloor.java'
seams=json.loads((root/'Valthyron952/temp/skills-authenticity-gathering/pass77-floor-seams.json').read_text(encoding='utf8'))
raw=source.read_bytes();assert hashlib.sha256(raw).hexdigest()==seams['baseline']
text=raw.decode('cp1252')
for before,after in seams['pairs']:
 assert text.count(before)==1,before
 text=text.replace(before,after)
backup=root/'backups/skills-authenticity-20260929/root/textiles77/Native950DgFloor.java';backup.parent.mkdir(parents=True,exist_ok=True)
assert not backup.exists();backup.write_bytes(raw);source.write_bytes(text.encode('cp1252'))
print('Published all five reviewed textile77 Floor seams')
