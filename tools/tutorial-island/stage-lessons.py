from pathlib import Path
import sys,hashlib,json
sys.path.insert(0,str(Path.cwd()/'tools'))
from cache950 import archive
root=Path('Valthyron952');stage=Path('tools/tutorial-island/lessons-stage')
patches={
'game/com/rs/game/player/Skills.java':('''        int oldLevel = getLevelForXp(skill);\n        int oldXP = (int) xp[skill];\n        if (nativeClient) {''','''        if (nativeClient) {\n            exp = com.rs.game.player.client.Native950TutorialIslandLessons.capXp(player,skill,exp);\n            if (exp <= 0) return 0;\n        }\n        int oldLevel = getLevelForXp(skill);\n        int oldXP = (int) xp[skill];\n        if (nativeClient) {'''),
'content/com/rs/game/player/actions/mining/Mining.java':('''        com.rs.game.player.client.Native950Tutorial.mined(player,oreId);''','''        com.rs.game.player.client.Native950Tutorial.mined(player,oreId);\n        com.rs.game.player.client.Native950TutorialIslandLessons.mined(player,oreId);'''),
'game/com/rs/game/player/client/Native950Production.java':('''            Native950Tutorial.produced(player,skill,inputs,produced);''','''            Native950Tutorial.produced(player,skill,inputs,produced);\n            Native950TutorialIslandLessons.produced(player,skill,inputs,produced);'''),
'game/com/rs/game/player/client/Native950SmithingAction.java':('''        Native950FletchingMasterwork.completed(p,row.id);''','''        Native950FletchingMasterwork.completed(p,row.id);\n        Native950TutorialIslandLessons.smithed(p,row.id);''')}
manifest=[]
for rel,(old,new) in patches.items():
 s=(root/rel).read_bytes().decode('latin1').replace('\r\n','\n');assert s.count(old)==1,(rel,s.count(old));p=stage/rel;p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(s.replace(old,new).replace('\n','\r\n').encode('latin1'));manifest.append({'path':rel,'beforeSha256':hashlib.sha256((root/rel).read_bytes()).hexdigest(),'old':old,'new':new})
(stage/'shared-seams.json').write_text(json.dumps(manifest,indent=2))
ids=[(19,x>>8,x&255) for x in [42297,42298,42299,42300,42301,42302,42303,315,2307,2309,436,438,2349,1205]]+[(16,x>>8,x&255) for x in list(range(110926,110945))+[113026,113028,113029,113030,113031,110954,113258,113259]]+[(18,25285>>7,25285&127)]+[(20,x>>7,x&127) for x in [733,621,897]]+[(17,x>>8,x&255) for x in [6787,6797,6800]]
out=['# Current RS3 Tutorial Island lesson assets. Exact decoded evidence in tools/tutorial-island/.','count='+str(len(ids))]
for i,g,f in ids:out.append('%d.%d.%d=%s'%(i,g,f,hashlib.sha256(archive(i,g)[f]).hexdigest()))
(stage/'resources/native950/tutorial-island-lessons-950.properties').write_text('\n'.join(out)+'\n')
print('Staged four shared seams and',len(ids),'asset pins; main untouched')
