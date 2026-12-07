package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;
/** Chaos Elemental Members table: one minor roll, d2h pre-roll and the nested major table. */
final class Native950BChaosElementalLoot {
 private Native950BChaosElementalLoot(){}
 static final Native950BossLoot.Policy POLICY=Native950BossLoot.Policy.custom((battle,killed,kit)->{
  if(kit.ranking().isEmpty())return;Player owner=kit.ranking().keySet().iterator().next();List<Item> out=new ArrayList<Item>(kit.roll("minor"));
  if(kit.random().chance(1.0/128))out.addAll(kit.roll("dragon2h"));
  else{int major=kit.random().between(1,128);if(major<=107)out.addAll(kit.roll("direct"));else if(major<=125){int rolls=kit.random().between(1,18)<=5?1:3;for(int i=0;i<rolls;i++)out.addAll(kit.roll("seeds"));}
   else if(major==126){int sub=kit.random().between(1,224);if(sub<=45)out.addAll(kit.roll("warrior"));else if(sub<=143){for(int i=0;i<3;i++)out.addAll(kit.roll("herbs"));}else out.addAll(kit.roll(sub<=214?"antipoison":"weapon-poison"));}
   else out.addAll(kit.roll("gems"));}
  // The source template declares independent RDT access at 1/100, twice, beside GDT 2/128.
  out.addAll(kit.roll("rare"));out.addAll(kit.roll("clues"));out.addAll(kit.roll("trophy"));
  kit.award(owner,out,Native950BossLoot.Destination.GROUND);
 });
}
