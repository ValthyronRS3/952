from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2]
base=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/dg-reward-stage'
backup=root/'backups/skills-authenticity-20260929/root/dg-reward-pass29'
backup.mkdir(parents=True,exist_ok=True)
def preserve(p):
 if p.exists() and not (backup/p.name).exists():shutil.copy2(p,backup/p.name)
for name in ['Native950DungeoneeringRewards.java','Native950DungeoneeringAcceptance.java','Native950DgRewardParityAcceptance.java']:
 preserve(base/name);shutil.copy2(stage/name,base/name)
p=base/'Native950Dungeoneering.java';preserve(p)
s=p.read_bytes().decode('latin1').replace('\r\n','\n')
for old,new in [
 ('        int partySize = 1;','        int partySize = 1, deathReductionStacks;'),
 ('        ROOM_OWNERS[room] = p; s.run = run;','        run.deathReductionStacks=s.progress.buffStacks(Native950DungeoneeringProgress.BUFF_DEATH_PENALTY);\n        ROOM_OWNERS[room] = p; s.run = run;'),
 ('                run.generated = f; run.partySize = party.size();','                run.generated = f; run.partySize = party.size();\n                run.deathReductionStacks=s.progress.buffStacks(Native950DungeoneeringProgress.BUFF_DEATH_PENALTY);'),
 ('                        floorXpStacks, partySize, generated.difficulty);','                        floorXpStacks, partySize, generated.difficulty, deathReductionStacks);'),
 ('                    0, 0, objectives.total - objectives.remaining(), objectives.total, floorXpStacks);','                    0, 0, objectives.total - objectives.remaining(), objectives.total, floorXpStacks,1,1,deathReductionStacks);')]:
 assert s.count(old)==1 and new not in s,old
 s=s.replace(old,new)
p.write_bytes(s.replace('\n','\r\n').encode('latin1'))
p=root/'Valthyron952/tests/modern947/Native950DungeoneeringFourthPassTest.java';preserve(p);shutil.copy2(stage/p.name,p)
p=root/'Valthyron952/resources/native950/dg-reward-math-950.properties';preserve(p);shutil.copy2(stage/'resources/native950'/p.name,p)
print('Published reward basis-point factors and earned mitigation with narrow shared Run hooks')
