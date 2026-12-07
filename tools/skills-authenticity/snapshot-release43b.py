from pathlib import Path
from zipfile import ZipFile
from hashlib import sha256
import shutil
root=Path(__file__).resolve().parents[2];base=root/'tools/skills-authenticity/snapshots';out=base/'integration-43b'
assert not out.exists(),'Snapshot already exists'
built=root/'Valthyron952/build/libs/valthyron-952-1.0-UNTRACKED.jar'
with ZipFile(base/'integration-43/engine.jar') as old,ZipFile(built) as new:
 names=[n for n in old.namelist() if n.endswith('.class') or n.startswith('native950/') and not n.endswith('/')]
 changed=[n for n in names if old.read(n)!=new.read(n)]
 assert changed and all(n.startswith(('com/rs/game/player/client/Native950DgCookingAcceptance','com/rs/game/player/client/Native950DgSmithingAcceptance')) for n in changed),changed
 print('Only fixture classes changed:',changed)
out.mkdir();shutil.copy2(built,out/'engine.jar')
cp=(base/'integration-43/runtime-classpath.txt').read_text().strip().split(';');cp[0]=str(out/'engine.jar');(out/'runtime-classpath.txt').write_text(';'.join(cp));(out/'sha256.txt').write_text(sha256(built.read_bytes()).hexdigest())
print('Immutable43b copied from final tested Gradle jar')
