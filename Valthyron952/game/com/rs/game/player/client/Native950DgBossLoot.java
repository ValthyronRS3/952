package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.item.*;import com.rs.game.item.floor.FloorItem;import com.rs.game.player.Player;import java.util.*;
/** Floor-owned loot; physical items never enter a persistent ordinary boss reward chest. */
final class Native950DgBossLoot {
 static final Map<Player,Native950Dungeoneering.Run> REWARDED=new IdentityHashMap<>();static final Map<Player,List<FloorItem>> GROUND=new IdentityHashMap<>();
 static void won(Native950DgBossEncounter e){if(e==null||!e.complete||e.run!=Native950Dungeoneering.run(e.player)||REWARDED.get(e.player)==e.run)return;Native950DgRewardData.verify();REWARDED.put(e.player,e.run);
  Native950DgRewardData.Drop d=Native950DgRewardData.roll(e.room.key,e.run.complexity==Native950DungeoneeringRewards.COMPLEXITY_HIGH?6:1,e.battle.random());
  // Dungeoneering#Ending a dungeon: "one player will receive a random item from the boss's drop table" - in a party
  // the receiver is chosen at random among the members standing in the chamber (big8p2); solo it is the player.
  Player to=receiver(e);
  if(!Native950Skilling.giveItem(to,d.id,d.amount))drop(e,new Item(d.id,d.amount),to);int arrows=Native950DgRewardData.arrows(d);if(arrows>0&&!Native950Skilling.giveItem(to,arrows,125))drop(e,new Item(arrows,125),to);to.sendMessage("You receive "+d.amount+" "+Native950CacheItems.definition(d.id).name+". Bind items you wish to keep between floors.");
  if(e.run.generated!=null)for(Player m:e.run.generated.members)if(m!=to&&Native950BDungeoneeringFloorBosses.owns(m))m.sendMessage(to.getDisplayName()+" received "+d.amount+" "+Native950CacheItems.definition(d.id).name+" from the boss.");
  Native950DgRewardState state=Native950DgRewardState.read(e.player);int chron=Native950DgRewardData.CHRONICLES[(e.run.floor-1)/2];if(!state.known(chron)&&e.battle.random().chance(.25))drop(e,new Item(chron));
  Integer note=Native950DgRewardData.NOTES.get(e.room.key);if(note!=null&&!state.known(note)&&e.battle.random().chance(1.0/3))drop(e,new Item(note));}
 static FloorItem drop(Native950DgBossEncounter e,Item item){return drop(e,item,e.player);}
 static FloorItem drop(Native950DgBossEncounter e,Item item,Player owner){WorldTile tile=e.tile(e.room.entryX,e.room.entryY);FloorItem f=World.addGroundItem(item,tile,owner,true,600,2,0,false);if(f==null)throw new IllegalStateException("DG floor loot placement");f.setPublicTransferAllowed(false);GROUND.computeIfAbsent(owner,k->new ArrayList<>()).add(f);return f;}
 /** The party member in the chamber who receives the boss's item (the only player when solo). */
 static Player receiver(Native950DgBossEncounter e){if(e.run.generated==null)return e.player;List<Player> here=new ArrayList<>();for(Player m:e.run.generated.members)if(m==e.player||Native950BDungeoneeringFloorBosses.owns(m)&&Native950Dungeoneering.run(m)!=null)here.add(m);if(here.size()<=1)return e.player;return here.get(e.battle.random().between(0,here.size()-1));}
 static boolean owns(Player p,FloorItem item){return Native950BDungeoneeringFloorBosses.owns(p)&&GROUND.getOrDefault(p,Collections.emptyList()).contains(item);}
 static void retire(Player p){for(FloorItem f:GROUND.getOrDefault(p,Collections.emptyList()))World.getRegion(f.getTile().getRegionId()).getGroundItemsSafe().removeIf(n->n==f);GROUND.remove(p);REWARDED.remove(p);}
}
