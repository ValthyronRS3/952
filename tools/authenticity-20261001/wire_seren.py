from pathlib import Path
import shutil
root=Path('Valthyron952/game/com/rs/game/player')
def edit(name,fn):
 p=root/name;b=Path('backups/authenticity-20261001')/p
 if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
 s=p.read_text();n=fn(s);assert s!=n,name;p.write_text(n)
edit('Skills.java',lambda s:s.replace('com.rs.game.player.client.Native950HarmonyPillars.xp(player,skill,exp);','com.rs.game.player.client.Native950HarmonyPillars.xp(player,skill,exp);\n            com.rs.game.player.client.Native950SerenSpirit.xp(player,skill,exp);'))
edit('client/Native950NpcView.java',lambda s:s.replace('&& Native950FireSpirit.visible(player,npc)', '&& Native950SerenSpirit.visible(player,npc) && Native950FireSpirit.visible(player,npc)'))
edit('client/Native950NpcViewport.java',lambda s:s.replace('|| !Native950FireSpirit.visible(viewer,npc)', '|| !Native950SerenSpirit.visible(viewer,npc) || !Native950FireSpirit.visible(viewer,npc)'))
edit('client/Native950Interactions.java',lambda s:s.replace('        if ("Attack".equalsIgnoreCase(option)) {','        if(Native950SerenSpirit.handles(clicked,action.option())){Native950SerenSpirit.collect(player,clicked,action.option());return;}\n        if ("Attack".equalsIgnoreCase(option)) {',1))
