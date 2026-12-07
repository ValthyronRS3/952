from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2]
stage=root/'tools/skills-authenticity/spring-stage'
client=root/'Valthyron952/game/com/rs/game/player/client'
backup=root/'backups/skills-authenticity-20260929/root'
router=(client/'Native950Interactions.java').read_bytes().decode('latin1')
if 'Native950InventionSpringUi.count(player,' not in router:
 router=router.replace('            if(Native950InventionSiphonUi.count(player,','            if(Native950InventionSpringUi.count(player,((Native950Actions.CountDialogueAction)action).count()))return;\r\n            if(Native950InventionSiphonUi.count(player,')
 router=router.replace('        if (action instanceof Native950Actions.PauseButtonAction && Native950InventionSiphonUi.cancel(player)) return;','        if (action instanceof Native950Actions.PauseButtonAction && Native950InventionSpringUi.cancel(player)) return;\r\n        if (action instanceof Native950Actions.PauseButtonAction && Native950InventionSiphonUi.cancel(player)) return;')
assert router.count('Native950InventionSpringUi.')==2
(stage/'Native950Interactions.java').write_bytes(router.encode('latin1'))
names=('Native950InventionDeviceState.java','Native950InventionSpringCleaner.java','Native950InventionScreens.java',
       'Native950InventionSpringUi.java','Native950InventionSpringUiAcceptance.java','Native950InventionSpringCleanerAcceptance.java','Native950Interactions.java')
for name in names:
 target=client/name;saved=backup/target.relative_to(root)
 if target.exists() and not saved.exists():saved.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(target,saved)
 content=(stage/name).read_bytes().decode('latin1').replace('\r\n','\n').replace('\n','\r\n')
 target.write_bytes(content.encode('latin1'))
shutil.copy2(stage/'resources/native950/invention-spring-ui-950.properties',root/'Valthyron952/resources/native950/invention-spring-ui-950.properties')
print('Published native Spring Cleaner1615, optional79 subsection5, and two freshly rebased router hooks')
