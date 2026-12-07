from pathlib import Path
root=Path(r'C:\Users\developer\Desktop\950RevTest'); main=root/'Valthyron952'; stage=root/'tools/tutorial-island/admission-stage/Valthyron952'; pkg=Path('game/com/rs/game/player/client')
def write(p,t): p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(t.replace('\r\n','\n').replace('\n','\r\n').encode('latin1'))
t=(main/pkg/'Native950NpcCombatCatalog.java').read_text(encoding='latin1'); anchor='        if(npcId<0 || npcId>0x7fffff) return refused("invalid NPC id");'; assert t.count(anchor)==1;t=t.replace(anchor,anchor+'\n        if(npcId==Native950TutorialCombat.RAT) return new Resolution(Native950TutorialCombat.profile(),null);');write(stage/pkg/'Native950NpcCombatCatalog.java',t)
t=(main/pkg/'Native950MeleeCombat.java').read_text(encoding='latin1');a='Native950Dungeoneering.onNpcDeath(player,npc);';assert t.count(a)==1;t=t.replace(a,a+'Native950TutorialIsland.onNpcDeath(player,npc);');a='&&Native950QuestNpcs.visible(player,npc);';assert t.count(a)==1;t=t.replace(a,'&&Native950TutorialIsland.mayAttack(player,npc)\n                '+a);write(stage/pkg/'Native950MeleeCombat.java',t)
write(stage/pkg/'Native950TutorialCombat.java','''package com.rs.game.player.client;

/** Current Tutorial Island rat. Wiki stats; the retained rat950 and25282 share model61009/BAS1900.
 * Only their authored matching animations are reused. Blank armour/affinities use engine defaults;
 * six-second death display and 60-tick respawn are retained engine policy, not a retail claim. */
final class Native950TutorialCombat {
 static final int RAT=25282;
 private Native950TutorialCombat(){}
 static Native950NpcCombatProfile profile(){
  Native950QuestPinFile.verify("/native950/tutorial-rat-950.properties");
  for(int seq:new int[]{5327,5328,5329})
   if(!Native950NpcCombatAnimations.acceptedFromRunningCache(seq)||!Native950NpcCombatAnimations.compatibleWithRender(1900,seq))
    throw new IllegalStateException("Tutorial rat animation binding changed");
  return new Native950NpcCombatProfile(RAT,1,3,25,1,1,0,4,1,60,5327,5328,5329,0,0,
   "Giant rat",false,false,false,6,0,0,1,7,null,Native950CombatStyles.MELEE,1,false,true,
   Native950CombatStyles.MELEE,0,0);
 }
}
''')
write(stage/'resources/native950/tutorial-rat-950.properties','''count=6
18.197.66=a585babd5615ab480657640a18b22040900e57cb209066cbc0820f07ad7fc500
18.7.54=0281ab139775bb147d26ea6307499ce985f40871a9d406b88b575d92990d72a8
2.32.1900=35096893964a81d04b6ed437e0cd8f644a489baa5545fd3c556cc6f31ba4d210
20.41.79=2d74b0f594dee6ff42f15b302c7d6d590822b4e0d50b18766f9ccce5adbf3f13
20.41.80=5e627c58907d5319a7741dd7146544ebc4ae06fdaee38db40b113055080c153c
20.41.81=e155c6f2dee1fbadb22a713eafe1217f07b3b89b953c80e45ab2bfaaabf35e46
''')
print('staged rat profile and two combat seams')
