package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Current950 ordinary Restless Ghost loop; saved rewards are an idempotent pending entitlement. */
public final class Native950RestlessGhost {
 public static final int QUEST_KEY=11,QUEST_DEFINITION=27,QUEST_VARP=2324,COMPLETE=5;
 public static final int AERECK=456,URHNEY=458,GHOST=457,WARLOCK=459,AMULET=552,SKULL=553,LAMP=41379,BONES=15410;
 static final WorldTile AERECK_TILE=new WorldTile(3244,3205,0),URHNEY_TILE=new WorldTile(3208,3150,0),
  COFFIN_TILE=new WorldTile(3250,3192,0),GHOST_TILE=new WorldTile(3249,3192,0),MOUND_TILE=new WorldTile(3235,3146,0);
 private static final Object BUSY=new Object(),OPENING=new Object();private static Object verifiedStore;private static Native950NpcCombatProfile encounterProfile;
 private static final Map<Player,NPC> GHOSTS=new IdentityHashMap<>();
 private static final Map<NPC,Player> OWNERS=new IdentityHashMap<>();
 private static final Map<NPC,Long> WARLOCKS=new IdentityHashMap<>();private static final Map<Player,NPC> ENCOUNTERS=new IdentityHashMap<>();private static long tick;
 private Native950RestlessGhost(){}
 public static int stage(Player p){return Native950QuestProgress.stage(p,QUEST_KEY);}
 static int flags(Player p){return Native950QuestProgress.flags(p,QUEST_KEY);}
 static boolean valid(Player p){int s=stage(p),f=flags(p);return s>=0&&s<=COMPLETE&&(s==COMPLETE?f==0||f==1:f==0);}
 public static int status(Player p){return valid(p)?stage(p)==COMPLETE?2:stage(p)>0?1:0:0;}
 static Native950QuestRegistry.Native950Quest registryEntry(){return new Native950QuestRegistry.Native950Quest(){
  public int key(){return QUEST_KEY;}public int status(Player p){return Native950RestlessGhost.status(p);}
  public boolean start(Player p){if(!ready(p)||!valid(p)||stage(p)!=0||!Native950QuestRequirements.met(p,Native950QuestRequirements.definition(QUEST_KEY)))return false;verifyCacheBindings();set(p,1,0);return true;}
  public List<String> journal(Player p){return Native950RestlessGhost.journal(p);}public void publish(Player p){Native950RestlessGhost.publish(p);}
  public String rewards(Player p){return "125 Prayer XP lamp<br>Five ancient bones (200 Prayer XP each)"+(flags(p)==0?"<br>Collect your items from Father Aereck after making room.":"");}
 };}
 static boolean ready(Player p){return Native950SheepShearer.ready(p);}
 private static void set(Player p,int s,int f){Native950QuestProgress.set(p,QUEST_KEY,s,f);publish(p);Native950Quests.progressChanged(p);refreshGuide(p);}
 /** Quest-helper arrow for the current Restless Ghost objective. Cleared once the quest is complete. */
 public static void refreshGuide(Player p){
  if(p==null||!valid(p))return;
  int s=stage(p);
  if(s<=0||s>=COMPLETE){Native950QuestGuide.clear(p);return;}
  Native950QuestGuide.aimResolved(p,QUEST_KEY,Native950RestlessGhost::guideTarget);
 }
 static Native950QuestGuide.Target guideTarget(Player p){
  int s=stage(p);
  switch(s){
   case 1:
    return Native950QuestGuide.Target.npc(URHNEY_TILE,"Speak to Father Urhney in his hut west of Lumbridge Swamp.",URHNEY);
   case 2:
    if(!owns(p,AMULET))
     return Native950QuestGuide.Target.npc(URHNEY_TILE,"Get a ghostspeak amulet from Father Urhney.",URHNEY);
    if(!wearing(p))
     return Native950QuestGuide.Target.object(COFFIN_TILE,89480,"Wear the ghostspeak amulet, then open the coffin in Lumbridge cemetery.");
    NPC g=ghost(p);
    if(g!=null&&!g.hasFinished())
     return Native950QuestGuide.Target.npc(GHOST_TILE,"Talk to the restless ghost (with the amulet worn).",GHOST);
    return Native950QuestGuide.Target.object(COFFIN_TILE,89480,"Open the coffin in Lumbridge cemetery to summon the ghost.");
   case 3:
    return Native950QuestGuide.Target.object(MOUND_TILE,47713,"Search the burial mound at the southeast Lumbridge Swamp mine.");
   case 4:
    if(owns(p,SKULL))
     return Native950QuestGuide.Target.object(COFFIN_TILE,89480,"Return the muddy skull to the coffin in Lumbridge cemetery.");
    return Native950QuestGuide.Target.object(MOUND_TILE,47713,"Recover the muddy skull from the burial mound.");
   default:
    return null;
  }
 }
 public static void publish(Player p){
  if(p==null||p.getVarsManager()==null||Cache.STORE==null)return;int s=valid(p)?stage(p):0;p.getVarsManager().setVar(QUEST_VARP,s);
  p.getVarsManager().setVarBit(10790,s==COMPLETE?1:0);p.getVarsManager().setVarBit(10791,s>=4?1:0);
  if(p.isNative950()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()){
   p.getRealChannel().write(Native950Packets.varp(QUEST_VARP,s));Set<Integer> parents=new HashSet<>();for(int id:new int[]{10790,10791})parents.add(VarBitDefinitions.getClientVarpBitDefinitions(id).baseVar);
   for(int id:parents)p.getRealChannel().write(Native950Packets.varp(id,p.getVarsManager().getValue(id)));
   int points=Native950QuestRegistry.questPoints(p);p.getVarsManager().setVar(1297,points);p.getRealChannel().write(Native950Packets.varp(1297,points));
  }
 }
 private static boolean role(NPC n){return n!=null&&n.isNative950()&&n.getPlane()==0&&(n.getId()==AERECK&&n.getX()>=3238&&n.getX()<=3249&&n.getY()>=3202&&n.getY()<=3210||n.getId()==URHNEY&&n.getX()>=3203&&n.getX()<=3213&&n.getY()>=3145&&n.getY()<=3155/* NPCSPAWNS3 misthalin-edges: box follows the wiki tile 3208,3150 (was 3142-3152,3171-3180) */||n.getId()==GHOST&&OWNERS.containsKey(n));}
 public static boolean handlesNpc(NPC n,int option){return role(n)&&option==1&&"Talk to".equals(n.getNative950MenuOption(option));}
 public static boolean visible(Player p,NPC n){Player owner=OWNERS.get(n);return owner==null||owner==p&&GHOSTS.get(p)==n&&valid(p)&&stage(p)!=COMPLETE;}
 static boolean near(Player p,NPC n){return ready(p)&&role(n)&&visible(p,n)&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&p.getPlane()==n.getPlane()&&p.withinDistance(n,2)&&RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative();}
 public static void interactNpc(Player p,NPC n,int option){
  if(!handlesNpc(n,option)||!near(p,n)||p.getTemporaryAttributtes().containsKey(OPENING))return;verifyCacheBindings();Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler(),dialogue=p.getDialogueManager().getDialogue();WorldTile origin=new WorldTile(p),target=new WorldTile(n);int id=n.getId();
  p.getTemporaryAttributtes().put(OPENING,true);try{
   if(!p.getControlerManager().processNPCClick1(n)||!near(p,n)||n.getId()!=id||!origin.matches(p)||!target.matches(n)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||p.getDialogueManager().getDialogue()!=dialogue)return;
   Native950FaceLock.lock(p,n);p.getDialogueManager().startDialogue(new Native950RestlessGhostDialogue(n));
  }finally{p.getTemporaryAttributtes().remove(OPENING);}
 }
 /** True when this exact (id, tile) is a quest NPC {@link #populateRegion} authors. */
 static boolean isAuthoredRow(int npcId,int x,int y,int plane){
  return plane==0&&(npcId==AERECK&&x==3244&&y==3205||npcId==URHNEY&&x==3208&&y==3150); // NPCSPAWNS3 misthalin-edges: Urhney's shack moved south of the Zanaris shed (RS3 wiki NPC map 3208,3150), was 3147,3175
 }
 public static int populateRegion(int region){int count=0;for(int[]row:new int[][]{{AERECK,3244,3205},{URHNEY,3208,3150}}){WorldTile t=new WorldTile(row[1],row[2],0);if(region!=t.getRegionId())continue;verifyCacheBindings();boolean found=false;for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==row[0]&&n.getPlane()==0&&n.withinDistance(t,7)){found=true;break;}if(found||!Native950World.getInstance().hasAuthoredNpcCapacity())continue;if(!World.isFloorFree(0,t.getX(),t.getY(),1))throw new IllegalStateException("Quest NPC anchor blocked "+t);NPC n=NPC.createNative950Diagnostic(row[0],t);Native950World.getInstance().addAuthoredNpc(n,null,0);count++;}return count;}
 private static boolean ordinary(Item i){return i!=null&&i.getAmount()==1&&Native950ItemState.supported(i)&&Native950ItemState.capture(i).isEmpty();}
 static boolean owns(Player p,int id){for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==id&&i.getAmount()>0)return true;for(Item i:p.getEquipment().getItems().getItems())if(i!=null&&i.getId()==id&&i.getAmount()>0)return true;for(Item[]tab:p.getBank().bankTabs)if(tab!=null)for(Item i:tab)if(i!=null&&i.getId()==id&&i.getAmount()>0)return true;return false;}
 static boolean wearing(Player p){Item i=p.getEquipment().getItems().get(2);return i!=null&&i.getId()==AMULET&&ordinary(i);}
 static boolean giveAmulet(Player p,NPC n){if(!near(p,n)||n.getId()!=URHNEY||!valid(p)||stage(p)<1)return false;int before=stage(p);if(owns(p,AMULET)){if(before==1)set(p,2,0);return true;}return exchange(p,-1,-1,new Item[]{new Item(AMULET)},()->near(p,n)&&n.getId()==URHNEY&&!owns(p,AMULET),()->{if(before==1)set(p,2,0);});}
 static boolean learnSkull(Player p,NPC n){if(!near(p,n)||n.getId()!=GHOST||!valid(p)||stage(p)!=2||!wearing(p))return false;set(p,3,0);return true;}
 private static boolean coffin(WorldObject o){return o!=null&&o.getId()==89480&&o.getX()==3250&&o.getY()==3192&&o.getPlane()==0&&o.getType()==10&&o.getRotation()==1;}
 private static boolean mound(WorldObject o){return o!=null&&o.getId()==47713&&o.getX()==3235&&o.getY()==3146&&o.getPlane()==0&&o.getType()==10&&o.getRotation()==2;}
 private static boolean beside(Player p,WorldObject o){return ready(p)&&o!=null&&World.getRegion(o.getRegionId()).getObjectWithType(o.getPlane(),o.getXInRegion(),o.getYInRegion(),o.getType())==o&&Native950Mining.inReach(p,o);}
 public static boolean accepts(Player p,WorldObject o,int option){return option==1&&(coffin(o)||mound(o));}
 public static boolean matches(WorldObject o,int clicked,Player p){return coffin(o)&&clicked==(valid(p)&&stage(p)==COMPLETE?89482:89481)||mound(o)&&clicked==(valid(p)&&stage(p)>=4?47715:47714);}
 public static boolean acceptsItem(WorldObject o,int id){return id==SKULL&&coffin(o);}
 public static void useObject(Player p,WorldObject o,int option){
  if(!accepts(p,o,option)||!beside(p,o)||!valid(p))return;verifyCacheBindings();
  if(mound(o)){takeSkull(p,o);return;}
  if(stage(p)==COMPLETE){p.sendMessage("The skeleton is complete. The ghost can rest now.");return;}
  if(stage(p)==4){int slot=find(p,SKULL);if(slot>=0){finish(p,o,slot);return;}}
  if(summonGhost(p)){p.sendMessage("You open the coffin. A restless spirit appears beside it.");refreshGuide(p);}
  else p.sendMessage("The spirit cannot appear here right now. Please try again shortly.");
 }
 public static void useItem(Player p,WorldObject o,int slot,int id){if(acceptsItem(o,id)&&beside(p,o)&&valid(p)&&stage(p)==4)finish(p,o,slot);}
 private static int find(Player p,int id){for(int s=0;s<28;s++){Item i=p.getInventory().getItem(s);if(i!=null&&i.getId()==id&&ordinary(i))return s;}return -1;}
 private static void takeSkull(Player p,WorldObject o){
  if(stage(p)<3||stage(p)>=COMPLETE){p.sendMessage("There is nothing here that you need.");return;}
  if(owns(p,SKULL)){p.sendMessage("You already have the muddy skull. Check your backpack or bank.");return;}
  if(!warlockAvailable(p)){p.sendMessage("You cannot search safely right now. Please try again shortly.");return;}
  if(!exchange(p,-1,-1,new Item[]{new Item(SKULL)},()->beside(p,o)&&mound(o)&&!owns(p,SKULL)&&warlockAvailable(p),()->set(p,4,0))){p.sendMessage("Make room in your backpack before taking the muddy skull.");return;}
  p.sendMessage("You recover the muddy skull. A skeleton warlock rises from the rocks!");summonWarlock(p,o);
 }
 private static void finish(Player p,WorldObject o,int slot){
  if(!beside(p,o)||!coffin(o)||!valid(p)||stage(p)!=4)return;
  if(!exchange(p,slot,SKULL,new Item[0],()->beside(p,o)&&coffin(o),()->set(p,COMPLETE,0)))return;
  removeGhost(p);claimRewards(p,null);p.sendMessage("You return the skull to the coffin, releasing the restless spirit.");
  Native950QuestRegistry.complete(p,QUEST_KEY);
  Native950QuestGuide.clear(p);
 }
 static boolean claimRewards(Player p,NPC n){
  if(!ready(p)||!valid(p)||stage(p)!=COMPLETE||flags(p)!=0||n!=null&&(!near(p,n)||n.getId()!=AERECK))return false;
  Item[] rewards={new Item(LAMP),new Item(BONES),new Item(BONES),new Item(BONES),new Item(BONES),new Item(BONES)};
  boolean okay=exchange(p,-1,-1,rewards,()->n==null||near(p,n)&&n.getId()==AERECK,()->set(p,COMPLETE,1));
  if(!okay)p.sendMessage("Make six spaces in your backpack, then speak to Father Aereck for your saved rewards.");return okay;
 }
 public static boolean handlesItem(int id,String option){return id==LAMP&&"Rub".equalsIgnoreCase(option);}
 public static boolean useInventory(Player p,int slot,int id){
  if(id!=LAMP)return false;if(!ready(p)||!valid(p)||stage(p)!=COMPLETE||flags(p)!=1||p.isXpLocked())return true;verifyCacheBindings();
  if(exchange(p,slot,LAMP,new Item[0],()->!p.isXpLocked(),()->p.getSkills().addNative950RewardXp(Skills.PRAYER,125)))p.sendMessage("The lamp grants you 125 Prayer XP.");return true;
 }
 private static boolean exchange(Player p,int source,int id,Item[] output,BooleanSupplier condition,Runnable commit){
  if(!ready(p)||!valid(p)||p.getTemporaryAttributtes().containsKey(BUSY)||!condition.getAsBoolean())return false;
  Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return false;
  Item item=source<0?null:source<28?p.getInventory().getItem(source):null;if(source>=0&&(item==null||item.getId()!=id||!ordinary(item)))return false;
  Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler(),dialogue=p.getDialogueManager().getDialogue();WorldTile origin=new WorldTile(p);int s=stage(p),f=flags(p);
  Native950Containers.EquipmentChange plan;try{plan=c.prepareItemExchange(source<0?new int[0]:new int[]{source},source<0?new int[0]:new int[]{id},source<0?new int[0]:new int[]{1},output);}catch(IllegalArgumentException|IllegalStateException bad){return false;}if(plan==null||plan.result.moved==0)return false;
  p.getTemporaryAttributtes().put(BUSY,true);try{
   if(source>=0&&!p.getControlerManager().canDeleteInventoryItem(id,1))return false;for(Item product:output)if(!p.getControlerManager().canAddInventoryItem(product.getId(),product.getAmount()))return false;
   if(!ready(p)||!valid(p)||stage(p)!=s||flags(p)!=f||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||p.getDialogueManager().getDialogue()!=dialogue||!origin.matches(p)||Native950Skilling.containers(p)!=c||!c.ownsInventory(p)||!condition.getAsBoolean())return false;
   try{if(plan.commit().moved==0)return false;}catch(IllegalArgumentException|IllegalStateException bad){return false;}commit.run();return true;
  }finally{p.getTemporaryAttributtes().remove(BUSY);}
 }
 static NPC ghost(Player p){return GHOSTS.get(p);}
 private static boolean summonGhost(Player p){NPC old=GHOSTS.get(p);if(old!=null&&World.containsNPC(old)&&!old.hasFinished())return true;removeGhost(p);WorldTile t=new WorldTile(3249,3192,0);if(!Native950World.getInstance().hasAuthoredNpcCapacity()||!World.isFloorFree(0,t.getX(),t.getY(),1))return false;NPC n=NPC.createNative950Diagnostic(GHOST,t);Native950World.getInstance().addAuthoredNpc(n,null,0);GHOSTS.put(p,n);OWNERS.put(n,p);return true;}
 private static void removeGhost(Player p){NPC n=GHOSTS.remove(p);if(n!=null){OWNERS.remove(n);Native950World.getInstance().removeAuthoredNpc(n);World.removeNative950Npc(n);}}
 /** Wiki leaves combat skill levels unknown; retain authored zero levels only for this encounter.
  * Magic accuracy/max hit are params3/965, not melee params29/641. The shared RS2 loop remains approximate. */
 static Native950NpcCombatProfile warlockProfile(){verifyCacheBindings();if(encounterProfile!=null)return encounterProfile;NPCDefinitions n=NPCDefinitions.getNPCDefinitions(WARLOCK);
  return encounterProfile=new Native950NpcCombatProfile(WARLOCK,n.size,n.combatLevel,50,0,0,param(n,965)/100,param(n,14),1,100000,-1,-1,-1,
   (int)Math.round(param(n,3)/com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ACCURACY_RATING_DIVISOR),
   (int)Math.round(param(n,2865)/com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ARMOUR_RATING_DIVISOR),n.name,true,true,true,0,param(n,2865),param(n,3),param(n,26),param(n,2848),null,Native950CombatStyles.MAGIC,7,false);
 }
 /** Preserve sub-ten engine damage for this precise quest profile; other encounters keep their established rolls. */
 static Integer npcDamage(Native950NpcCombatProfile profile,double roll){if(profile==null||profile!=encounterProfile||verifiedStore!=Cache.STORE)return null;return (int)Math.min(profile.maxHit,Math.floor(Math.max(0,Math.min(1,roll))*(profile.maxHit+1)));}
 private static int param(NPCDefinitions n,int key){Object value=n.clientScriptData.get(key);if(!(value instanceof Integer))throw new IllegalStateException("Missing warlock parameter "+key);return (Integer)value;}
 private static boolean warlockAvailable(Player p){NPC n=ENCOUNTERS.get(p);return n!=null&&World.containsNPC(n)&&!n.isDead()&&!n.hasFinished()||Native950World.getInstance().hasAuthoredNpcCapacity()&&World.isFloorFree(0,3235,3145,1);}
 private static void summonWarlock(Player p,WorldObject source){
  NPC n=ENCOUNTERS.get(p);if(n==null||!World.containsNPC(n)||n.isDead()){
   WorldTile t=new WorldTile(3235,3145,0);if(!World.isFloorFree(0,t.getX(),t.getY(),1))return;
   n=NPC.createNative950Diagnostic(WARLOCK,t);if(!Native950AuthoredSources.placeAuthored(n,warlockProfile(),0,"restlessGhost"))return;WARLOCKS.put(n,tick+120);ENCOUNTERS.put(p,n);
  }
  Native950World.getInstance().nativeCombat().provoke(p,n);
 }
 static NPC warlock(Player p){return ENCOUNTERS.get(p);}
 public static void onLogout(Player p){removeGhost(p);ENCOUNTERS.remove(p);Native950QuestGuide.clear(p);}
 public static void worldTick(){tick++;for(Player p:new ArrayList<>(GHOSTS.keySet())){NPC n=GHOSTS.get(p);if(p==null||!p.isActive()||p.hasFinished()||p.isDead()||p.getRealChannel()==null||!p.getRealChannel().isActive()||!valid(p)||stage(p)==COMPLETE||p.getPlane()!=0||!p.withinDistance(n,18))removeGhost(p);}for(Map.Entry<NPC,Long> row:new ArrayList<>(WARLOCKS.entrySet()))if(!World.containsNPC(row.getKey())||row.getKey().isDead()||tick>=row.getValue()){WARLOCKS.remove(row.getKey());ENCOUNTERS.values().removeIf(n->n==row.getKey());Native950World.getInstance().removeAuthoredNpc(row.getKey());World.removeNative950Npc(row.getKey());}}
 public static List<String> journal(Player p){if(!valid(p))return Collections.singletonList("This saved quest state is not supported.");switch(stage(p)){
  case 0:return Arrays.asList("Talk to Father Aereck in Lumbridge church.","He needs help with a restless spirit in the cemetery.");
  case 1:return Arrays.asList("Find Father Urhney in the hut west of Lumbridge Swamp.","Ask for help with the ghost haunting Father Aereck's cemetery.");
  case 2:return Arrays.asList("Wear the ghostspeak amulet.","Open the coffin south of the Lumbridge catacombs, then talk to the ghost.");
  case 3:return Arrays.asList("The ghost's skull is missing.","Search the burial mound at the southeast Lumbridge Swamp mine.","Be ready to escape or fight a level 7 skeleton warlock.");
  case 4:return Arrays.asList("Return the muddy skull to the coffin in Lumbridge cemetery.","If it was lost, search the burial mound again. If banked, withdraw it first.");
  default:return Arrays.asList("The ghost has been laid to rest. Quest complete.",flags(p)==0?"Make six backpack spaces and collect the saved reward from Father Aereck.":"Rewards received: a 125 Prayer XP lamp and five ancient bones worth 200 Prayer XP each.","Father Urhney can replace a lost ghostspeak amulet.");
 }}
 public static synchronized void verifyCacheBindings(){
  if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Current950 cache required");Properties pins=new Properties();
  try(InputStream in=Native950RestlessGhost.class.getResourceAsStream("/native950/restless-ghost-950.properties")){
   if(in==null)throw new IllegalStateException("Missing Restless Ghost pins");pins.load(in);if(pins.size()!=24)throw new IllegalStateException("Incomplete Restless Ghost pins");
   for(String key:pins.stringPropertyNames()){String[] f=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));if(raw==null)throw new IllegalStateException("Missing quest asset "+key);StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed quest asset "+key);}
  }catch(Exception e){throw new IllegalStateException("Restless Ghost cache verification failed",e);}
  Native950QuestCatalog.Quest q=Native950QuestCatalog.get(QUEST_KEY);if(q==null||q.id!=27||!"The Restless Ghost".equals(q.name)||q.points!=1||q.miniquest()||q.varps.size()!=1||!q.varbits.isEmpty()||!Arrays.equals(q.varps.get(0),new int[]{2324,1,5})||!q.skills.isEmpty()||!q.prerequisites.isEmpty()||q.pointRequirement!=0||!q.text(7821).equals("125 Prayer XP lamp<br>Five ancient bones that each give 200 Prayer XP"))throw new IllegalStateException("Restless Ghost quest changed");
  int[] ids={AERECK,URHNEY,GHOST,WARLOCK};String[] names={"Father Aereck","Father Urhney","Restless ghost","Skeleton warlock"};for(int i=0;i<ids.length;i++){NPCDefinitions n=NPCDefinitions.getNPCDefinitions(ids[i]);if(n.transformTo!=null||!names[i].equals(n.name))throw new IllegalStateException("Quest NPC changed");}
  NPCDefinitions w=NPCDefinitions.getNPCDefinitions(WARLOCK);if(w.combatLevel!=7||w.size!=1||param(w,3)!=150||param(w,965)!=200||param(w,14)!=4||param(w,2865)!=150||param(w,26)!=3)throw new IllegalStateException("Warlock combat changed");
  if(Native950CacheItems.definition(LAMP).getCSOpcode(58)!=1250||Native950CacheItems.definition(LAMP).getCSOpcode(4242)!=5||Native950CacheItems.definition(BONES).getCSOpcode(238)!=2000)throw new IllegalStateException("Quest reward changed");encounterProfile=null;verifiedStore=Cache.STORE;
 }
}
