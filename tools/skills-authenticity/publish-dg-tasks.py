from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2]
base=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/dg-tasks-stage'
backup=root/'backups/skills-authenticity-20260929/root/dg-tasks-pass28';backup.mkdir(parents=True,exist_ok=True)
def preserve(p):
 if p.exists() and not (backup/p.name).exists():shutil.copy2(p,backup/p.name)
for name in ['Native950DgTasks.java','Native950DgBossEncounter.java','Native950DgBinds.java','Native950DaemonheimResources.java','Native950DgTasksAcceptance.java']:
 preserve(base/name);shutil.copy2(stage/name,base/name)
patches={
 'Native950Dungeoneering.java':[
 ('        Native950DgResourceDungeons.tick(p);','        Native950DgResourceDungeons.tick(p);\n        Native950DgTasks.tick(p);'),
 ('        int floor = run.floor;','        int floor = run.floor, actualDeaths = run.deaths;'),
 ('        Reward reward = allowReward ? s.claim() : null;','        Reward reward = allowReward ? s.claim() : null;\n        if(reward!=null)Native950DgTasks.completedFloor(p,run,actualDeaths);'),
 ('        int partySize = 1;','        int partySize = 1;\n        final long taskStartMillis=com.rs.utils.Utils.currentTimeMillis();\n        int taskStartingCoins,taskLastLoadout=-1;int[] taskLastBindings;boolean taskCoinsPaid,taskAmmo225;'),
 ('                run.generated = f; run.partySize = party.size();','                run.generated = f; run.partySize = party.size();\n                run.taskStartingCoins=Native950DgTasks.completedTasks(m)*100;'),
 ('            if (m.getNative950Combat() == null) return "Dungeoneering combat is not available yet.";','            if (m.getNative950Combat() == null) return "Dungeoneering combat is not available yet.";\n            if(!Native950DgTasks.prepare(m))return "Your Daemonheim task progress cannot be saved right now.";')],
 'Native950AchievementsUi.java':[
 ('        Native950FletchingMasterwork.publish(player);','        Native950FletchingMasterwork.publish(player);\n        Native950DgTasks.publish(player);')],
 'Native950DgPass2Acceptance.java':[
 ('            if (only.contains("remaster"))','            if (only.equals("tasks")) Native950DgTasksAcceptance.run(w,a,b);\n            if (only.contains("remaster"))')]
}
for name,pairs in patches.items():
 p=base/name;s=p.read_bytes().decode('latin1').replace('\r\n','\n');preserve(p)
 for old,new in pairs:
  assert s.count(old)==1 and new not in s,(name,old)
  s=s.replace(old,new)
 p.write_bytes(s.replace('\n','\r\n').encode('latin1'))
resource=root/'Valthyron952/resources/native950/dg-task-bindings-950.properties';preserve(resource)
shutil.copy2(stage/'resources/native950'/resource.name,resource)
print('Published earned Daemonheim tasks, native progress and guarded generated-floor cooking; narrow shared hooks preserve parallel work')
