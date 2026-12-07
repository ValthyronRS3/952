package com.rs.game.player.client;

/** Current Tutorial Island rat. Wiki stats; the retained rat950 and25282 share model61009/BAS1900.
 * Only their authored matching animations are reused. Blank armour/affinities use engine defaults;
 * six-tick death animation and 60-tick respawn are retained engine policy, not a retail claim. */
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
