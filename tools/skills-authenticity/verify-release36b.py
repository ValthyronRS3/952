"""Confirm the deployed jar contains the exact frozen UI/reward changes."""
from pathlib import Path
from zipfile import ZipFile
from hashlib import sha256

root = Path(__file__).resolve().parents[2]
package = 'com/rs/game/player/client/'
entries = [package + name + '.class' for name in [
    'Native950DgCompletionUi', 'Native950DungeoneeringRewards',
    'Native950InventionConfirmUi', 'Native950InventionDisassembleUi',
    'Native950ConstructionMasterOutfit', 'Native950PortableFletcher',
]] + ['native950/' + name for name in [
    'dg-completion-ui-950.properties', 'dg-reward-math-950.properties',
    'invention-disassemble-ui-950.properties', 'construction-outfit-arrivals-950.properties',
]]
with ZipFile(root / 'tools/skills-authenticity/snapshots/integration-36b/engine.jar') as frozen:
    with ZipFile(root / 'OpenNXT/runtime/lib/valthyron-952-1.0-UNTRACKED.jar') as deployed:
        for entry in entries:
            assert sha256(frozen.read(entry)).digest() == sha256(deployed.read(entry)).digest(), entry
print('PASS: all 10 selected release classes/resources exactly match frozen integration-36b')
