package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;
import static com.rs.game.player.client.Native950QDesertTreasure.*;
/** Wiki mummy37176335, sarcophagus mummy37176327, sarcophagus37176310; paired cache geometry. */
final class Native950QDesertMummies {
 static final int[] LIT={942,2533,2535,2537,2539,2541,11222,29622};
 // The seven existing authored spawns. Do not create duplicates or adopt an arbitrary same-ID creature.
 static final int[][] HOMES={{1962,3210,9334,0},{1963,3219,9334,0},{1961,3224,9334,0},{1964,3211,9333,0},{1962,3251,9336,0},{1964,3246,9334,0},{1961,3233,9334,0}};
 // The cache collision-connected altar room has130 walkable cells inside these bounds, with a closed door to the north.
 static boolean safe(WorldTile p){return p!=null&&p.getPlane()==0&&p.getX()>=3227&&p.getX()<=3239&&p.getY()>=9310&&p.getY()<=9323;}
 static boolean publicMummy(NPC n){if(n==null||!n.isNative950()||Native950QuestNpcs.owned(n)||!World.containsNPC(n)||n.hasFinished())return false;for(int[]h:HOMES)if(n.getId()==h[0]&&n.getRespawnTile().matches(t(h[1],h[2],h[3])))return true;return false;}
 static void populate(int region){Native950MeleeCombat combat=Native950World.getInstance().nativeCombat();for(NPC n:World.getNPCs())if(n!=null&&n.getRegionId()==region&&publicMummy(n)&&!combat.supports(n))combat.register(n,Native950QDesertCombat.profile(n.getId(),2750,55,55,50));}
 static WorldObject coffin(Player p){if(safe(p))return null;for(int dx=-2;dx<=2;dx++)for(int dy=-2;dy<=2;dy++){WorldTile tile=t(p.getX()+dx,p.getY()+dy,p.getPlane());WorldObject[] objects=World.getRegion(tile.getRegionId(),true).getAllObjects(tile.getPlane(),tile.getX()&63,tile.getY()&63);if(objects==null)continue;for(WorldObject o:objects)if(o.getId()>=6512&&o.getId()<=6517&&Native950QDesertPyramid.floor(o)>0&&!safe(o))return o;}return null;}
 static boolean basic(Native950BossFight.Incoming h){if(h.kind()==Native950BossFight.Kind.BASIC)return true;Native950AbilityBook.Ability a=h.kind()==Native950BossFight.Kind.ABILITY?Native950AbilityBook.byName(h.ability()):null;return a!=null&&Native950AbilityExpansion.basic(a);}
 static boolean fiery(Native950BossFight.Incoming h){if(h==null||!basic(h))return false;if(h.style()==Native950CombatStyles.MAGIC)return h.spell()!=null&&h.spell().element==Native950Magic.FIRE;if(h.style()==Native950CombatStyles.RANGED)for(int id:LIT)if(h.ammunitionId()==id)return true;return false;}
 static final class Mummy extends Native950QDesertCombat.Actor {
  final Native950QDesertPyramid.Traversal run;long messageAt;
  Mummy(Native950QDesertPyramid.Traversal run,WorldTile home){super(module().shadow,run.p,14,1958,home,2750,55,55,Native950QDesertPyramid.FLOORS[run.floor-1],()->run.valid()&&module().pyramid.runs.get(run.p)==run);this.run=run;}
  @Override boolean questReady(){return branch.q.ready(p)||branch.q.valid(p)&&branch.q.status(p)==2&&Native950QDesertTrace.valid(p);}
  @Override public void incoming(Native950BossFight f,Native950BossFight.Incoming h){super.incoming(f,h);if(h.lifePoints()>0&&!fiery(h)){h.setLifePoints(0);if(f.now()>=messageAt){messageAt=f.now()+4;p.sendMessage("This mummy can only be harmed by fire.");}}}
  @Override void committedDeath(){}
 }
 private Native950QDesertMummies(){}
}
