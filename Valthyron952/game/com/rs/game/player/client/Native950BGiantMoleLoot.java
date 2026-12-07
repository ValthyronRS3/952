package com.rs.game.player.client;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;
/** Current top-three distribution, with the rare recipient excluded from main quantity remainders. */
final class Native950BGiantMoleLoot {
 /** Wiki: a mole nose for every participant with Falador shield 4 unlocked; owning the shield stands in for the elite diary. */
 static final int FALADOR_SHIELD_4=19749,MOLE_NOSE=19769;
 static final Native950BossLoot.Policy POLICY=Native950BossLoot.Policy.custom((b,n,kit)->{
  List<Player> ranked=new ArrayList<Player>(kit.ranking().keySet());if(ranked.isEmpty())return;List<Player> top=ranked.size()>3?new ArrayList<Player>(ranked.subList(0,3)):ranked;
  Map<Player,List<Item>> loot=new LinkedHashMap<>();for(Player p:top)loot.put(p,new ArrayList<Item>());Player rare=null;
  if(kit.random().chance(.1)){rare=top.get(kit.random().between(0,top.size()-1));List<Item> unique=kit.roll("unique");loot.get(rare).addAll(unique);announce(ranked,rare,unique);}
  loot.get(top.get(0)).addAll(kit.roll("always"));split(kit.roll("skins"),top,null,loot,kit.random());split(kit.roll("main"),top,rare,loot,kit.random());loot.get(top.get(0)).addAll(kit.roll("tertiary"));
  for(Player p:ranked)if(kit.owns(p,FALADOR_SHIELD_4))loot.computeIfAbsent(p,k->new ArrayList<Item>()).add(new Item(MOLE_NOSE,1));
  for(Map.Entry<Player,List<Item>> e:loot.entrySet())kit.award(e.getKey(),e.getValue(),Native950BossLoot.Destination.GROUND);
 });
 /** Wiki: "Whenever someone receives a special drop from the mole, it will be announced in the message box." */
 private static void announce(List<Player> ranked,Player rare,List<Item> unique){
  for(Item item:unique){String name=ItemDefinitions.getItemDefinitions(item.getId()).getName(),what=item.getAmount()>1?item.getAmount()+" x "+name:name;
   for(Player p:ranked)p.sendMessage(p==rare?"You receive a special drop from the Giant Mole: "+what+".":rare.getDisplayName()+" receives a special drop from the Giant Mole: "+what+".");}
 }
 private static void split(List<Item> items,List<Player> top,Player rare,Map<Player,List<Item>> out,Native950BossRandom rng){
  for(Item item:items){int each=item.getAmount()/top.size(),left=item.getAmount()%top.size();if(each>0)for(Player p:top)out.get(p).add(new Item(item.getId(),each));if(left>0){List<Player> extra=new ArrayList<>(top);if(extra.size()>1)extra.remove(rare);out.get(extra.get(rng.between(0,extra.size()-1))).add(new Item(item.getId(),left));}}
 }
 private Native950BGiantMoleLoot(){}
}
