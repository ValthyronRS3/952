from pathlib import Path
import runpy
root=Path(__file__).resolve().parents[2]
runpy.run_path(str(root/'tools/skills-authenticity/divination-stage.py'))
stage=root/'tools/skills-authenticity/divination-stage'
names=('Native950DivinationConversionUi.java','Native950DivinationConversionUiAcceptance.java','Native950Divination.java','Native950Interactions.java')
for name in names:
    target=root/'Valthyron952/game/com/rs/game/player/client'/name
    backup=root/'backups/skills-authenticity-20260929/root'/target.relative_to(root)
    if target.exists() and not backup.exists():
        backup.parent.mkdir(parents=True,exist_ok=True);backup.write_bytes(target.read_bytes())
    target.write_bytes((stage/name).read_bytes())
resource='divination-conversion-ui-950.properties'
(root/'Valthyron952/resources/native950'/resource).write_bytes((stage/'resources/native950'/resource).read_bytes())
print('Published four Divination files plus45 raw-cache pins; router rebased before publication')
