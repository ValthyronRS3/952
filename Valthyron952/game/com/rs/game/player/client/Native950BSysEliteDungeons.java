package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;
/** Shared original-trilogy reward chest (48 distinct stacks), tokens and player collection preference. */
final class Native950BSysEliteDungeons implements Native950BossModule {
 static final String KEY="sys:elite-dungeons";
 public String key(){return KEY;}
 static final WorldTile TRADER_TILE=new WorldTile(3443,3698,0);
 private NPC trader;
 static int tokens(Player p){return Native950Dungeoneering.tokens(p);}
 static boolean tokens(Player p,int delta){return Native950Dungeoneering.changeTokens(p,delta);}
 static double damageFactor(Player p){return p!=null&&Native950QuestRegistry.status(p,247)==2?.9D:1D;}
 static boolean autoCollect(Player p){return (Native950BossState.getInt(p,KEY,0,1)&1)==0;}
 static boolean upgraded(Player p){return (Native950BossState.getInt(p,KEY,0,1)&2)!=0;}
 static void toggle(Player p){int old=Native950BossState.getInt(p,KEY,0,1);if(Native950BossState.setInt(p,KEY,0,1,old^1))p.sendMessage("Elite Dungeon auto-collect is now "+(autoCollect(p)?"on.":"off."));}
 static boolean roomFor(Player p,int id){List<Item> rows=Native950BossRewardContainers.contents(p,KEY);for(Item item:rows)if(item.getId()==id)return true;return rows.size()<48;}
 static boolean award(Player p,String sourceKey,WorldTile tile,Item item,boolean boss,Native950BossRandom random){
  return awardAmount(p,sourceKey,tile,item,boss,random)>0;
 }
 static int awardAmount(Player p,String sourceKey,WorldTile tile,Item item,boolean boss,Native950BossRandom random){
  if(p==null||item==null||item.getAmount()<1||!pinned(sourceKey,item.getId()))return 0;
  int amount=item.getAmount();double doubleChance=!autoCollect(p)?.2:upgraded(p)?(boss?.2:.05):0;
  boolean doubled=doubleChance>0&&random.chance(doubleChance);if(doubled)amount=(int)Math.min(Integer.MAX_VALUE,(long)amount*2);Item reward=new Item(item.getId(),amount);
  boolean stored=autoCollect(p)&&roomFor(p,reward.getId())&&Native950BossRewardContainers.deposit(p,KEY,Collections.singletonList(reward));
  boolean delivered=stored||Native950BossLoot.dropAuthored(sourceKey,p,tile,reward)!=null;
  if(delivered&&doubled)p.sendMessage("You "+(stored?"stockpiled":"received")+" 2x "+item.getName()+".");return delivered?amount:0;
 }
 /** Atomically combine a final trilogy chest with its already-validated feature plan. */
 static int awardPlanned(Player p,String sourceKey,WorldTile tile,Item item,Native950BossRandom random,Native950FeatureState next){
  if(p==null||item==null||item.getAmount()<1||next==null||!pinned(sourceKey,item.getId()))return 0;
  int amount=item.getAmount();double chance=!autoCollect(p)?.2:upgraded(p)?.2:0;boolean doubled=chance>0&&random.chance(chance);
  if(doubled)amount=(int)Math.min(Integer.MAX_VALUE,(long)amount*2);Item reward=new Item(item.getId(),amount);boolean stored=false;
  if(autoCollect(p)&&roomFor(p,reward.getId()))try{List<Item> contents=new ArrayList<>(Native950BossRewardContainers.contents(p,KEY));contents.add(reward);Native950BossRewardContainers.replaced(next,KEY,contents).commit(p);stored=true;}catch(IllegalArgumentException full){}
  if(!stored){if(Native950BossLoot.dropAuthored(sourceKey,p,tile,reward)==null)return 0;next.commit(p);}
  if(doubled)p.sendMessage("You "+(stored?"stockpiled":"received")+" 2x "+item.getName()+".");return amount;
 }
 private static boolean pinned(String key,int id){String path=Native950BossDataTable.path(key,"pins.properties");Native950QuestPinFile.verify(path);Properties pins=new Properties();try(java.io.InputStream in=Native950BSysEliteDungeons.class.getResourceAsStream(path)){if(in==null)return false;pins.load(in);return pins.containsKey(Native950QuestPinFile.itemKey(id));}catch(java.io.IOException bad){throw new IllegalStateException(bad);}}
 static void search(Player p){List<Item> rows=Native950BossRewardContainers.contents(p,KEY);if(rows.isEmpty()){p.sendMessage("The Elite Dungeon chest is empty.");return;}p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Elite Dungeon chest ("+rows.size()+" / 48)","Collect to backpack.","Collect to bank.","Keep the rewards in the chest.");}public void run(int face,int component){if(face!=1188)return;end();if(component==OPTION_1||component==OPTION_2)Native950BossRewardContainers.claimAvailable(p,KEY,component==OPTION_1?Native950BossLoot.Destination.BACKPACK:Native950BossLoot.Destination.BANK);}public void finish(){}});}
 public void onLogin(Player p){
  // Migrate the short-lived pre-release ED counter exactly once; native Daemonheim is authoritative.
  if(Native950BossState.getInt(p,KEY,0,3)==0){
   int old=Math.max(0,Native950BossState.getInt(p,KEY,0,0));
   if((long)tokens(p)+old>Integer.MAX_VALUE){p.sendMessage("Your saved Elite Dungeon tokens cannot yet fit in your token balance.");return;}
   byte[] prior=Native950BossState.get(p,KEY,0),next=prior==null?new byte[16]:Arrays.copyOf(prior,Math.max(16,prior.length));
   Arrays.fill(next,0,4,(byte)0);next[12]=next[13]=next[14]=0;next[15]=1;
   // Commit the removal and migration marker together before touching the authoritative currency.
   if(!Native950BossState.set(p,KEY,0,next))return;
   if(old>0&&!tokens(p,old))throw new IllegalStateException("Validated Elite Dungeon migration failed");
  }
  sync(p);
 }
 static void sync(Player p){Native950QuestPinFile.verify("/native950/elite-dungeons-950.properties");Native950QuestBase.writeBit(p,44067,upgraded(p)?1:0);}
 public int[] npcIds(){return new int[]{9711};}
 public java.util.List<Native950BossStanding.Row> standing(){return Collections.singletonList(new Native950BossStanding.Row(9711,3443,3698,0,Native950BossStanding.Action.SUPPRESS,KEY,"Current Marmaros identity and native Elite Dungeon upgrade dialogue"));}
 public int populateRegion(int region){if(region!=TRADER_TILE.getRegionId()||trader!=null&&World.containsNPC(trader))return 0;trader=NPC.createNative950Diagnostic(9711,new WorldTile(TRADER_TILE));Native950World.getInstance().addAuthoredNpc(trader,null,0);return 1;}
 public void worldCleared(){trader=null;}
 public boolean handlesNpc(Player p,NPC n,int option){return option==3&&n!=null&&n.getId()==9711&&n.matches(TRADER_TILE);}
 public void interactNpc(Player p,NPC n,int option){if(!handlesNpc(p,n,option))return;p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Marmaros - Elite Dungeon reward","Upgrade the dungeon chests (750,000 tokens).","Never mind.");}public void run(int face,int component){if(face!=1188)return;end();if(component==OPTION_1)p.sendMessage(purchaseUpgrade(p));}public void finish(){}});}
 static String purchaseUpgrade(Player p){if(upgraded(p))return "Your Elite Dungeon chests are already upgraded.";String gate=Native950BossQuestGates.refusal(p,247,"buy this chest upgrade");if(gate!=null)return gate;if(tokens(p)<750000)return "The chest upgrade costs 750,000 Dungeoneering tokens.";int flags=Native950BossState.getInt(p,KEY,0,1);if(!Native950BossState.setInt(p,KEY,0,1,flags|2))return "Your upgrade could not be saved.";if(!tokens(p,-750000))throw new IllegalStateException("Validated token debit failed");sync(p);return "Your Elite Dungeon chests now allow banking and the upgraded double-loot chance.";}
 static void bank(Player p,boolean preset){if(!upgraded(p)){p.sendMessage("Buy the Elite Dungeon chest upgrade from Marmaros first.");return;}if(!preset){p.getBank().openBank();return;}int index=Native950Bankers.lastPreset(p);p.sendMessage(index<0?"Load a bank preset first.":Native950BankPresets.load(p,index));}
 public void verifyCacheBindings(){Native950QuestPinFile.verify("/native950/elite-dungeons-950.properties");if(!"Marmaros the rewards trader".equals(NPCDefinitions.getNPCDefinitions(9711).name)||!"Curse of the Black Stone".equals(Native950QuestCatalog.get(247).name))throw new IllegalStateException("Elite Dungeon service identity changed");}
 static boolean completed(Player p,int dungeon,Native950BossFight fight){return Native950AchievementTrilogy.completed(p,dungeon,fight);}
 static int trilogy(Player p){return Native950BossState.getInt(p,KEY,0,2);}
 static boolean completed(Player p,int dungeon){int old=trilogy(p);int next=dungeon==1?1:dungeon==2&&old==1?2:0;return Native950BossState.setInt(p,KEY,0,2,next)&&dungeon==3&&old==2;}
}
