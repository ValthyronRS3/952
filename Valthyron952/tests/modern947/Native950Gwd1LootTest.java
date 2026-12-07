package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class Native950Gwd1LootTest {
 @Test public void bothModesHaveCompleteConditionalTablesAndOneUniqueSelection()throws Exception{
  for(Native950Gwd1Room room:Native950Gwd1Room.ALL){try(InputStream in=getClass().getResourceAsStream("/native950/bosses/"+room.key+"/drops.tsv")){
   assertNotNull(in);Native950DropTables.Data data=Native950DropTables.parse(new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8)),false);
   for(String prefix:new String[]{"","hard:"}){assertEquals(1D,data.byKey.get(prefix+"common").mainTotal(),1e-9);assertEquals(1D,data.byKey.get(prefix+"unique").mainTotal(),1e-9);assertEquals(1,data.byKey.get(prefix+"hilt").always.size());assertEquals(6,data.byKey.get(prefix+"warpriest").always.size());assertFalse(data.byKey.get(prefix+"main").always.isEmpty());}
  }}
 }
 @Test public void pairedSuppliesAreAwardedTogetherFromOneCommonRoll(){
  EmbeddedChannel channel=new EmbeddedChannel();Player p=Player.createNative950("gwd-loot-test",new WorldTile(3218,3258,0),channel);
  try{for(int[] row:new int[][]{{1,3042,163},{1,169,163},{1,6687,3024},{2,169,163},{3,3026,189},{3,145,157},{3,7937,157}}){Kit k=new Kit(p,.9);k.common=new Item(row[1],3);Native950Gwd1Loot.allocate(Native950Gwd1Room.ALL[row[0]],null,null,k);assertEquals(Arrays.asList("main","common"),k.rolled);assertEquals(2,k.awarded.size());assertEquals(row[2],k.awarded.get(1).getId());assertEquals(3,k.awarded.get(1).getAmount());}}
  finally{channel.finishAndReleaseAll();}
 }
 @Test public void uniqueStopsHiltAndCommonAndGivesJournalToEveryPresentPlayer(){
  EmbeddedChannel ca=new EmbeddedChannel(),cb=new EmbeddedChannel();Player a=Player.createNative950("gwd-loot-a",new WorldTile(3218,3258,0),ca),b=Player.createNative950("gwd-loot-b",new WorldTile(3219,3258,0),cb);
  Native950BossBattle battle=Native950BossBattle.open(new Native950BossModule(){public String key(){return "test-gwd";}},null,null,Native950BossAreas.rect(3210,3250,3225,3265,0),Native950BossRandom.scripted(0));
  try{battle.roster().admit(a);battle.roster().admit(b);Kit k=new Kit(a,0,.9);Native950Gwd1Loot.allocate(Native950Gwd1Room.ALL[2],battle,null,k);assertEquals(Arrays.asList("main","unique"),k.rolled);assertEquals(new HashSet<Player>(Arrays.asList(a,b)),k.journals);assertEquals(1,k.awardRecipients.size());assertTrue(k.awardRecipients.contains(a));/* BOSSAUTH gwd1: Kree keeps ground books; Graardor/Zilyana/K'ril books are per-player scenery (Native950BGwdGeneralAuthenticityAcceptance) */for(int faction:new int[]{0,1,3}){Kit s=new Kit(a,0,.9);Native950Gwd1Loot.allocate(Native950Gwd1Room.ALL[faction],battle,null,s);assertEquals(Arrays.asList("main","unique"),s.rolled);assertTrue("no ground book for faction "+faction,s.journals.isEmpty());}}
  finally{battle.close();ca.finishAndReleaseAll();cb.finishAndReleaseAll();}
 }
 private static final class Kit implements Native950BossLoot.Kit {
  final Map<Player,Integer> rank=new LinkedHashMap<Player,Integer>();final Native950BossRandom random;final List<String> rolled=new ArrayList<String>();final List<Item> awarded=new ArrayList<Item>();final Set<Player> journals=new HashSet<Player>(),awardRecipients=new HashSet<Player>();Item common;
  Kit(Player p,double... samples){rank.put(p,100);random=Native950BossRandom.scripted(samples);}
  public List<Item> roll(String group){rolled.add(group);return group.equals("common")?Collections.singletonList(common):group.equals("unique")?Collections.singletonList(new Item(11724,1)):Collections.<Item>emptyList();}
  public List<Item> roll(String group,double multiplier){return roll(group);}public List<Item> rollRow(String g,String r,int n,int d){throw new UnsupportedOperationException();}
  public List<Item> always(String group){return group.equals("journal")?Collections.singletonList(new Item(25042,1)):Collections.<Item>emptyList();}
  public void awardAt(Player p,WorldTile t,List<Item> items){awardRecipients.add(p);awarded.addAll(items);}public void dropAt(Player p,WorldTile t,List<Item> items){journals.add(p);}public void award(Player p,List<Item> items,Native950BossLoot.Destination d){awardRecipients.add(p);awarded.addAll(items);}public boolean owns(Player p,int item){return false;}public Native950BossRandom random(){return random;}public Map<Player,Integer> ranking(){return rank;}
 }
}
