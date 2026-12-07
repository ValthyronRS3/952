from pathlib import Path
import shutil
root=Path('Valthyron952/game/com/rs/game/player/client')
def edit(name,fn):
 p=root/name;b=Path('backups/authenticity-20261001')/p
 if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
 s=p.read_text();n=fn(s);assert s!=n,name;p.write_text(n)
edit('Native950Interactions.java',lambda s:s.replace('Native950GraceOfTheElves.tick(player);','Native950GraceOfTheElves.tick(player);\n        Native950SkillPortals.tick(player);').replace('if(Native950Prifddinas.handlesObject(object,option))return true;', 'if(Native950SkillPortals.handles(player,object,option))return true;\n        if(Native950Prifddinas.handlesObject(object,option))return true;').replace('else if(Native950HarmonyPillars.handles(object,pendingSkillOption))', 'else if(Native950SkillPortals.handles(player,object,pendingSkillOption))Native950SkillPortals.object(player,object,pendingSkillOption);\n        else if(Native950HarmonyPillars.handles(object,pendingSkillOption))').replace('|| Native950Prifddinas.matches(object,id,player)', '|| Native950SkillPortals.matches(object,id,player) || Native950Prifddinas.matches(object,id,player)'))
edit('Native950GraceOfTheElves.java',lambda s:s.replace('if(!necklace(id))return false;','if(!necklace(id))return false;\n        if("Max garden portal".equalsIgnoreCase(option)){Native950SkillPortals.necklace(p,slot,false,-1);return true;}',1).replace('        if(operation==4)', '        if(operation==2||operation==3){Native950SkillPortals.necklace(p,slot,true,operation-2);return true;}\n        if(operation==4)',1))
edit('Native950FeatureState.java',lambda s:s.replace('if(tag==Native950GraceOfTheElves.TAG', 'if(tag==Native950SkillPortals.TAG&&!Native950SkillPortals.valid(data))throw new CustodyException("Invalid skill portal attunements");\n                if(tag==Native950GraceOfTheElves.TAG'))
