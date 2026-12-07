"""Verify deployed classes and native assets against the validated immutable snapshot."""
from pathlib import Path
from zipfile import ZipFile
from hashlib import sha256
root = Path(__file__).resolve().parents[2]
target = root / 'OpenNXT/runtime/lib/valthyron-952-1.0-UNTRACKED.jar'
with ZipFile(root / 'tools/skills-authenticity/snapshots/integration-37b/engine.jar') as frozen, ZipFile(target) as deployed:
    entries = [n for n in frozen.namelist() if n.endswith('.class') or n.startswith('native950/') and not n.endswith('/')]
    for entry in entries:
        assert frozen.read(entry) == deployed.read(entry), entry
print('PASS: all %s frozen classes/native resources match integration-37b' % len(entries))
print('SHA256=' + sha256(target.read_bytes()).hexdigest())
