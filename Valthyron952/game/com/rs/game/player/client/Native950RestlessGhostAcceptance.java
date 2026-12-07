package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.tasks.WorldTasksManager;
import io.netty.buffer.*;
import java.lang.reflect.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Actual paired map, encrypted input routes, saved stages, guarded quest items/rewards and encounter. */
public final class Native950RestlessGhostAcceptance {
 private static int checks,inputs,relogs;
 private static final List<NPC> npcs=new ArrayList<>();
 private static final Map<Native950ProductionThirdPassAcceptance.Fixture,Native950NpcView> views=new IdentityHashMap<>();
 private static void check(boolean okay,String why){checks++;if(!okay)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950RestlessGhost.verifyCacheBindings();
  Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
  Field frames=Native950ProductionThirdPassAcceptance.class.getDeclaredField("frames");frames.setAccessible(true);
  System.out.println("PASS Restless Ghost: "+checks+" checks, "+inputs+" encrypted inputs, "+frames.getInt(null)+" decoded frames, "+relogs+" complete save/relogin rounds; ordinary quest, personal ghost, hostile warlock, pending rewards, exact125lamp+5x200basePrayerXP(existing7xrate)/1QP.");
 }
 private static void run()throws Exception{
  Native950ProductionThirdPassAcceptance.Fixture f=null;
  Native950MeleeCombat combat=Native950World.getInstance().nativeCombat();
  try{
   com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
   for(WorldTile t:new WorldTile[]{new WorldTile(3244,3205,0),new WorldTile(3208,3150,0)/* NPCSPAWNS3 misthalin-edges: wiki tile, was 3147,3175 */}){World.getRegion(t.getRegionId(),true);check(Native950RestlessGhost.populateRegion(t.getRegionId())==1,"authored current quest NPC populated");check(Native950RestlessGhost.populateRegion(t.getRegionId())==0,"idempotent population");}
   NPC aereck=npc(456),urhney=npc(458);WorldObject coffin=object(89480,3250,3192),mound=object(47713,3235,3146);
   f=create();Player p=f.player;check(Native950QuestRegistry.implemented(11),"registered current quest");
   approach(f,mound);clickObject(f,mound,47714);f.run(4);check(f.amount(553)==0,"natural mound cannot skip quest before accepting");
   talk(f,aereck);cont(f);choose(f,2);check(Native950RestlessGhost.stage(p)==0,"decline preserves state");
   talk(f,aereck);cont(f);f.response(1188,18);inputs++;f.drain();check(Native950RestlessGhost.stage(p)==0,"unarmed third option rejected");f.input.walking();
   talk(f,aereck);cont(f);choose(f,1);check(Native950RestlessGhost.stage(p)==1,"accept starts actualstage1");cont(f);f=relog(f);p=f.player;
   f.give(1511,28);requestAmulet(f,urhney);check(f.amount(552)==0&&Native950RestlessGhost.stage(p)==1,"full backpack cannot advance amulet handover");cont(f);f.clear();
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});requestAmulet(f,urhney);check(f.amount(552)==0&&Native950RestlessGhost.stage(p)==1,"amulet permission veto preserves progress");cont(f);p.getControlerManager().forceStop();
   final NPC u=urhney;p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){check(!Native950RestlessGhost.giveAmulet(player,u),"reentrant amulet claim refused");return true;}});requestAmulet(f,urhney);check(f.amount(552)==1&&Native950RestlessGhost.stage(p)==2,"ordinary Urhney handover");cont(f);p.getControlerManager().forceStop();
   requestAmulet(f,urhney);check(f.amount(552)==1,"duplicate amulet request does not mint another");cont(f);f=relog(f);p=f.player;
   approach(f,coffin);clickObject(f,coffin,89481);f.run(3);NPC ghost=Native950RestlessGhost.ghost(p);check(ghost!=null&&World.containsNPC(ghost),"actual coffin opens personal ghost");
   Player other=Player.createNative950("ghost-outsider",new WorldTile(3249,3193,0),new io.netty.channel.embedded.EmbeddedChannel());check(!Native950RestlessGhost.visible(other,ghost),"ghost private to its owner");other.getRealChannel().close();
   talk(f,ghost);cont(f);check(Native950RestlessGhost.stage(p)==2,"amulet in inventory cannot translate");
   f.button(552,2);inputs++;f.run(3);check(Native950RestlessGhost.wearing(p)&&f.amount(552)==0,"real Wear packet equips cache ghostspeak amulet");
   talk(f,ghost);cont(f);choose(f,2);check(Native950RestlessGhost.stage(p)==2,"declining the ghost's request does not learn skull location");
   talk(f,ghost);cont(f);choose(f,1);check(Native950RestlessGhost.stage(p)==3,"equipped amulet and offer of help permit missing-skull conversation");cont(f);f=relog(f);p=f.player;
   approach(f,mound);clickObject(f,mound,47715);f.run(3);check(f.amount(553)==0,"wrong personal mound morph rejected");
   f.give(1511,28);clickObject(f,mound,47714);f.run(3);check(f.amount(553)==0&&Native950RestlessGhost.stage(p)==3,"full backpack preserves buried skull");f.clear();approach(f,mound);
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){player.lock();return true;}});clickObject(f,mound,47714);f.run(3);check(f.amount(553)==0&&Native950RestlessGhost.stage(p)==3,"callback lock cancels skull pickup");p.unlock();p.getControlerManager().forceStop();
   p.getCombatDefinitions().setAutoRetaliate(false);combat.attach(p);clickObject(f,mound,47714);f.run(3);
   check(f.amount(553)==1&&Native950RestlessGhost.stage(p)==4,"real natural mound search supplies exact skull");NPC warlock=Native950RestlessGhost.warlock(p);check(warlock!=null&&combat.supports(warlock),"quest-only current warlock combat profile registered");
   Native950NpcCombatProfile profile=Native950RestlessGhost.warlockProfile();check(profile.hp==50&&profile.maxHit==2&&profile.cacheAccuracy==150&&profile.cacheArmour==150&&profile.attackSpeed==4&&profile.attackLevel==0&&profile.defenceLevel==0,"proven magic ratings, HP and preserved unknown levels");
   check(Native950RestlessGhost.npcDamage(profile,0)==0&&Native950RestlessGhost.npcDamage(profile,1)==2,"bounded engine-unit max20LP");
   int hp=p.getHitpoints();for(int i=0;i<80;i++){combat.beforeMovement();warlock.processNative950Movement();f.run(1);combat.afterMovement();f.drain();warlock.resetMasks();}
   check(p.getHitpoints()<hp&&!warlock.isDead()&&combat.engagedTarget(p)==null,"warlock attacks without forcing player attack hp="+p.getHitpoints()+" before="+hp+" dead="+warlock.isDead()+" engaged="+combat.engagedTarget(p)+" status="+combat.status()+" tile="+p.getX()+","+p.getY()+" npc="+warlock.getX()+","+warlock.getY());
   move(f,3245,3180,0);int escapedHp=p.getHitpoints();for(int i=0;i<20;i++){combat.beforeMovement();warlock.processNative950Movement();f.run(1);combat.afterMovement();f.drain();warlock.resetMasks();}check(p.getHitpoints()==escapedHp,"fleeing stops quest encounter damage");combat.detach(p);
   approach(f,mound);clickObject(f,mound,47715);f.run(3);check(f.amount(553)==1&&Native950RestlessGhost.warlock(p)==warlock,"duplicate skull search never duplicates item or encounter");
   f=relog(f);p=f.player;check(Native950RestlessGhost.ghost(p)==null,"personal ghost does not survive owner disconnect");
   approach(f,coffin);final int skullSlot=f.slot(553);Item skull=p.getInventory().getItem(skullSlot);skull.setCharges(1);useSkull(f,coffin,skullSlot);check(f.amount(553)==1&&Native950RestlessGhost.stage(p)==4,"modified skull cannot be destroyed");skull.setCharges(0);
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean handleItemOnObject(WorldObject object,Item item){player.getInventory().items.set(skullSlot,new Item(553));return true;}});useSkull(f,coffin,skullSlot);check(f.amount(553)==1&&Native950RestlessGhost.stage(p)==4,"same-ID skull replacement callback refuses completion");p.getControlerManager().forceStop();
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){return false;}});useSkull(f,coffin,skullSlot);check(f.amount(553)==1&&Native950RestlessGhost.stage(p)==4,"controller cannot delete skull means no completion");p.getControlerManager().forceStop();
   final WorldObject[] replaced={null};p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){replaced[0]=new WorldObject(coffin.getId(),coffin.getType(),coffin.getRotation(),coffin.getX(),coffin.getY(),0);World.spawnObject(replaced[0]);return true;}});useSkull(f,coffin,skullSlot);check(f.amount(553)==1&&Native950RestlessGhost.stage(p)==4,"exact coffin replacement during callback rejects completion");p.getControlerManager().forceStop();World.removeObject(replaced[0]);
   f.give(1511,27);double prayer=f.xp(Skills.PRAYER);int qp=Native950QuestRegistry.questPoints(p);useSkull(f,coffin,f.slot(553));
   check(Native950RestlessGhost.stage(p)==5&&Native950RestlessGhost.flags(p)==0&&f.amount(553)==0&&f.amount(41379)==0&&Native950QuestRegistry.questPoints(p)==qp+1,"full backpack completion saves pending reward and exactly1QP");
   check(f.xp(Skills.PRAYER)==prayer&&Native950QuestCompletion.isOpen(p),"no instant old1125XP, native completion scroll opens");f.nativeButton(859,44,-1,-1);inputs++;f.drain();f=relog(f);p=f.player;
   talk(f,aereck);cont(f);choose(f,1);check(Native950RestlessGhost.flags(p)==0&&f.amount(41379)==0,"pending rewards require all six slots atomically");cont(f);f.clear();
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){if(id==15410)player.getInventory().items.set(0,new Item(1511));return true;}});talk(f,aereck);cont(f);choose(f,1);check(Native950RestlessGhost.flags(p)==0&&f.amount(41379)==0&&f.amount(15410)==0&&f.amount(1511)==1,"reward callback inventory mutation refuses entire plan");cont(f);p.getControlerManager().forceStop();f.clear();
   talk(f,aereck);cont(f);choose(f,1);check(Native950RestlessGhost.flags(p)==1&&f.amount(41379)==1&&f.amount(15410)==5,"pending reward claimed exactlyonce through dialogue");cont(f);f=relog(f);p=f.player;
   talk(f,aereck);cont(f);check(f.amount(41379)==1&&f.amount(15410)==5&&!Native950RestlessGhost.claimRewards(p,aereck),"saved paid rewards cannot replay");
   Item lamp=p.getInventory().getItem(f.slot(41379));lamp.setCharges(1);f.button(41379,1);inputs++;f.run(2);check(f.amount(41379)==1&&f.xp(Skills.PRAYER)==prayer,"modified reward lamp rejected");lamp.setCharges(0);
   p.setXpLocked(true);f.button(41379,1);inputs++;f.run(2);check(f.amount(41379)==1&&f.xp(Skills.PRAYER)==prayer,"XP lock retains lamp");p.setXpLocked(false);
   f.button(41379,1);inputs++;f.run(2);check(f.amount(41379)==0&&f.xp(Skills.PRAYER)==prayer+125,"real Rub grants fixed125PrayerXP once");
   for(int i=0;i<5;i++){p.unlock();f.button(15410,1);inputs++;f.run(5);}p.unlock();check(f.amount(15410)==0&&f.xp(Skills.PRAYER)==prayer+1125,"ordinary five Bury actions use200baseXP at 1x (5x200 plus the unscaled 125) amount="+f.amount(15410)+" xp="+f.xp(Skills.PRAYER)+" before="+prayer);
   f=relog(f);p=f.player;check(f.xp(Skills.PRAYER)==prayer+1125&&Native950QuestRegistry.questPoints(p)==qp+1,"quest XP andQP persist exactly");
   // Replacements and invalid saves remain bounded without touching player files.
   p.getEquipment().getItems().set(2,null);requestAmulet(f,urhney);check(f.amount(552)==1&&Native950RestlessGhost.stage(p)==5&&Native950RestlessGhost.flags(p)==1,"lost amulet replaceable after completion without reward reset");cont(f);
   // Existing ownership anywhere blocks replacement; lost skulls remain naturally recoverable.
   f.clear();Item[][] oldBank=p.getBank().bankTabs;p.getBank().bankTabs=new Item[][]{{new Item(552)}};
   requestAmulet(f,urhney);check(f.amount(552)==0,"banked amulet cannot be duplicated by replacement service");cont(f);p.getBank().bankTabs=oldBank;
   Native950QuestProgress.set(p,11,3,0);approach(f,mound);p.getBank().bankTabs=new Item[][]{{new Item(553)}};clickObject(f,mound,47714);f.run(3);check(f.amount(553)==0&&Native950RestlessGhost.stage(p)==3,"banked skull blocks natural duplicate");p.getBank().bankTabs=oldBank;
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){Native950QuestProgress.set(player,11,4,0);return true;}});clickObject(f,mound,47714);f.run(3);check(f.amount(553)==0&&Native950RestlessGhost.stage(p)==4,"quest progress callback is preserved without item mint");p.getControlerManager().forceStop();
   clickObject(f,mound,47715);f.run(3);check(f.amount(553)==1&&Native950RestlessGhost.stage(p)==4,"lost skull replacement works naturally atstage4");
   Native950Skilling.consumeItem(p,553,1);clickObject(f,mound,47715);f.run(3);check(f.amount(553)==1,"lost skull can be recovered repeatedly without stage bypass");
   NPC secondWarlock=Native950RestlessGhost.warlock(p);check(secondWarlock!=null,"recovery has ordinary encounter");
   Native950RestlessGhost.onLogout(p);for(int i=0;i<121;i++)Native950RestlessGhost.worldTick();check(!World.containsNPC(secondWarlock),"orphan encounter expires after owner logout");
   f.clear();Native950QuestProgress.set(p,11,1,0);
   // Controller/NPC/session ownership is retained across every dialogue continuation.
   approachNpc(f,urhney);final com.rs.game.player.dialogue.Dialogue replacement=new com.rs.game.player.dialogue.Dialogue(){public void start(){sendNPCDialogue(458,NORMAL,"Replacement dialogue.");}public void run(int face,int component){end();}public void finish(){}};
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processNPCClick1(NPC n){player.getDialogueManager().startDialogue(replacement);return true;}});npcClick(f,urhney,1);f.run(3);check(p.getDialogueManager().getDialogue()==replacement,"NPC controller replacement dialogue retained");cont(f);p.getControlerManager().forceStop();
   talk(f,urhney);cont(f);p.getControlerManager().startControler(new Controller(){public void start(){}});choose(f,1);check(f.amount(552)==0&&Native950RestlessGhost.stage(p)==1&&!p.getDialogueManager().hasDialogue(),"stale controller invalidates amulet response");p.getControlerManager().forceStop();
   talk(f,urhney);cont(f);f.input.walking();f.response(1188,8);inputs++;f.drain();check(f.amount(552)==0&&Native950RestlessGhost.stage(p)==1,"walking invalidates queued old amulet reply");
   final WorldTile oldUrhney=new WorldTile(urhney);approachNpc(f,urhney);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processNPCClick1(NPC n){n.setLocation(new WorldTile(n.getX()+20,n.getY(),0));return true;}});npcClick(f,urhney,1);f.run(3);check(!p.getDialogueManager().hasDialogue()&&f.amount(552)==0,"NPC moved by controller cannot begin dialogue");urhney.setLocation(oldUrhney);World.updateEntityRegion(urhney);p.getControlerManager().forceStop();
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){player.getDialogueManager().startDialogue(replacement);return true;}});requestAmulet(f,urhney);check(p.getDialogueManager().getDialogue()==replacement&&f.amount(552)==0&&Native950RestlessGhost.stage(p)==1,"reward callback cannot replace dialogue then commit old claim");cont(f);p.getControlerManager().forceStop();
   for(int stage=0;stage<=5;stage++){Native950QuestProgress.set(p,11,stage,0);f=relog(f);p=f.player;check(Native950RestlessGhost.stage(p)==stage,"saved stage boundary "+stage);}
   // Authored population saturation refuses cleanly, including capacity consumed by a callback.
   f.clear();Native950RestlessGhost.onLogout(p);Native950QuestProgress.set(p,11,3,0);
   Field authoredField=Native950World.class.getDeclaredField("authoredNpcs");authoredField.setAccessible(true);@SuppressWarnings("unchecked") Set<NPC> authored=(Set<NPC>)authoredField.get(Native950World.getInstance());final Set<NPC> originalAuthored=new HashSet<>(authored);
   Field capField=Native950World.class.getDeclaredField("MAX_AUTHORED_NPCS");capField.setAccessible(true);final int cap=capField.getInt(null);
   try{
    while(authored.size()<cap)authored.add(NPC.createNative950Diagnostic(456,new WorldTile(aereck)));approach(f,coffin);clickObject(f,coffin,89481);f.run(3);check(Native950RestlessGhost.ghost(p)==null&&f.channel.isActive(),"full authored population refuses ghost without disconnect");
    approach(f,mound);clickObject(f,mound,47714);f.run(3);check(f.amount(553)==0&&Native950RestlessGhost.stage(p)==3&&f.channel.isActive(),"full authored population preserves skull and progress");
   }finally{authored.retainAll(originalAuthored);}
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){while(authored.size()<cap)authored.add(NPC.createNative950Diagnostic(456,new WorldTile(aereck)));return true;}});
   try{clickObject(f,mound,47714);f.run(3);check(f.amount(553)==0&&Native950RestlessGhost.stage(p)==3&&f.channel.isActive(),"capacity filled in callback cancels skull transaction");}finally{authored.retainAll(originalAuthored);p.getControlerManager().forceStop();}
   f.clear();Native950QuestProgress.set(p,11,4,0);f.give(553,1);approach(f,coffin);int beforeLamp=f.amount(41379);int beforeBones=f.amount(15410);
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){check(!Native950RestlessGhost.claimRewards(player,null),"reentrant completion reward refused");return true;}});
   clickObject(f,coffin,89481);f.run(3);check(Native950RestlessGhost.stage(p)==5&&Native950RestlessGhost.flags(p)==1&&f.amount(553)==0&&f.amount(41379)==beforeLamp+1&&f.amount(15410)==beforeBones+5,"modern Open coffin action returns skull and pays complete reward with room");p.getControlerManager().forceStop();f.nativeButton(859,44,-1,-1);inputs++;f.drain();
   double beforeRub=f.xp(Skills.PRAYER);final int rubSlot=f.slot(41379);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){player.getInventory().items.set(rubSlot,new Item(41379));return true;}});f.button(41379,1);inputs++;f.run(3);check(f.amount(41379)==1&&f.xp(Skills.PRAYER)==beforeRub,"same-ID reward lamp replacement cancels exact-source consume/XP");p.getControlerManager().forceStop();
   clickObject(f,coffin,89482);f.run(3);check(f.amount(41379)==1&&f.amount(15410)==5,"completed current coffin stays inert without duplicate rewards");
   Native950QuestProgress.set(p,11,5,2);Native950RestlessGhost.publish(p);f.drain();check(Native950RestlessGhost.status(p)==0&&f.varps.get(2324)==0&&!Native950QuestRegistry.start(p,11),"poisoned saved flags refuse progress and publication");
   for(int i=0;i<121;i++)Native950RestlessGhost.worldTick();check(!World.containsNPC(warlock),"temporary warlock removed without forcedkill or respawn");
  }finally{if(f!=null){combat.detach(f.player);close(f);}combat.clear();for(NPC n:npcs){Native950World.getInstance().removeAuthoredNpc(n);if(World.containsNPC(n))World.removeNative950Npc(n);}npcs.clear();Native950RestlessGhost.worldTick();}
 }
 private static void requestAmulet(Native950ProductionThirdPassAcceptance.Fixture f,NPC n){talk(f,n);cont(f);choose(f,1);}
 private static void useSkull(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject object,int slot){f.run(2);f.useObject(553,slot,(1473<<16)|5,object);inputs++;f.run(4);}
    private static NPC npc(int id){for(NPC n:World.getNPCs())if(n!=null&&n.getId()==id){npcs.add(n);return n;}throw new AssertionError("Missing authored NPC "+id);}
    private static WorldObject object(int id,int x,int y){WorldTile t=new WorldTile(x,y,0);World.getRegion(t.getRegionId(),true);WorldObject o=World.getObjectWithSlot(t,2);check(o!=null&&o.getId()==id,"actual paired-cache map object "+id);return o;}
    private static void approach(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject o){for(int dx=-2;dx<=o.getDefinitions().sizeX+2;dx++)for(int dy=-2;dy<=o.getDefinitions().sizeY+2;dy++){if(!World.isFloorFree(o.getPlane(),o.getX()+dx,o.getY()+dy,1))continue;move(f,o.getX()+dx,o.getY()+dy,o.getPlane());if(Native950Mining.inReach(f.player,o))return;}throw new AssertionError("No approach for "+o);}
    private static void clickObject(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject o,int id){ByteBuf b=Unpooled.buffer(10);b.writeByte((34+f.clientCipher.getAsInt())&255);b.writeByte(o.getY()+128);b.writeByte(o.getY()>>>8);b.writeInt(id);b.writeByte(o.getX()>>>8);b.writeByte(o.getX()+128);b.writeByte(0);f.send(b);inputs++;}
    private static void npcClick(Native950ProductionThirdPassAcceptance.Fixture f,NPC n,int option){int code=option==1?60:option==2?92:27;ByteBuf b=Unpooled.buffer(4);b.writeByte((code+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);f.send(b);inputs++;}
    private static void pickup(Native950ProductionThirdPassAcceptance.Fixture f,FloorItem floor){Native950GroundItemsView ground=new Native950GroundItemsView(Thread.currentThread(),p->f.channel.write(p));f.input.attachGroundItems(ground);ground.refresh(f.player);f.drain();ByteBuf b=Unpooled.buffer(9);b.writeByte((22+f.clientCipher.getAsInt())&255);b.writeByte(128);b.writeShort(floor.getTile().getX());b.writeShort(floor.getTile().getY());b.writeMedium(floor.getId());f.send(b);inputs++;for(int i=0;i<4;i++){WorldTasksManager.processTasks();f.run(1);}}
    private static Native950ProductionThirdPassAcceptance.Fixture create()throws Exception{
        Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture();Native950NpcView view=new Native950NpcView(null,null);
        Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);views.put(f,view);return f;
    }
    private static void close(Native950ProductionThirdPassAcceptance.Fixture f){Native950NpcView v=views.remove(f);if(v!=null)v.close();f.close();}
    private static void move(Native950ProductionThirdPassAcceptance.Fixture f,int x,int y,int plane){
        f.input.walking();f.player.resetWalkSteps();f.player.unlock();f.player.setNextWorldTile(null);f.player.setLocation(new WorldTile(x,y,plane));World.updateEntityRegion(f.player);
        f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(2);
        views.get(f).synchronize(f.player,f.channel,15,true);f.drain();
    }
    private static void approachNpc(Native950ProductionThirdPassAcceptance.Fixture f,NPC n){
        boolean found=false;for(int dx=-1;dx<=1&&!found;dx++)for(int dy=-1;dy<=1&&!found;dy++){
            if(Math.abs(dx)+Math.abs(dy)!=1||!World.isFloorFree(0,n.getX()+dx,n.getY()+dy,1))continue;
            move(f,n.getX()+dx,n.getY()+dy,0);found=Native950RestlessGhost.near(f.player,n);
        }check(found,"reachable current NPC "+n.getId());
    }
    private static void talk(Native950ProductionThirdPassAcceptance.Fixture f,NPC n){approachNpc(f,n);npcClick(f,n,1);f.run(4);check(f.player.getDialogueManager().hasDialogue(),"encrypted NPC Talk opens owned dialogue");}
    private static void cont(Native950ProductionThirdPassAcceptance.Fixture f){check(f.player.getNative950Dialogues().interfaceId()==1184,"expected current NPC dialogue, got "+f.player.getNative950Dialogues().interfaceId());f.response(1184,15);inputs++;f.drain();}
    private static void choose(Native950ProductionThirdPassAcceptance.Fixture f,int row){if(Native950QuestOffer.isOpen(f.player)){f.nativeButton(1500,row==1?410:407,-1,-1);inputs++;f.drain();return;} /* DIALOGUE-UI: the quest accept screen */check(f.player.getNative950Dialogues().interfaceId()==1188,"expected owned options");f.response(1188,8+5*(row-1));inputs++;f.drain();}
    private static Native950ProductionThirdPassAcceptance.Fixture relog(Native950ProductionThirdPassAcceptance.Fixture old)throws Exception{
        Player p=old.player;int stage=Native950RestlessGhost.stage(p),flags=Native950QuestProgress.flags(p,11);
        Native950Save base=Native950Skilling.containers(p).saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane());Native950Save saved=Native950PlayerBinder.capture(p,base,1234);
        byte[] encoded=Native950SaveStore.encode(saved);Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);Native950Save loaded=(Native950Save)decode.invoke(null,encoded,saved.username());
        check(Arrays.equals(saved.inventoryIds(),loaded.inventoryIds())&&Arrays.equals(saved.inventoryAmounts(),loaded.inventoryAmounts()),"real save codec preserves inventory");
        close(old);Native950ProductionThirdPassAcceptance.Fixture next=create();Native950Skilling.containers(next.player).restore(loaded);Native950PlayerBinder.restore(next.player,loaded);move(next,loaded.x(),loaded.y(),loaded.plane());Native950QuestRegistry.publish(next.player);next.drain();
        check(Native950RestlessGhost.stage(next.player)==stage&&Native950QuestProgress.flags(next.player,11)==flags,"fresh player restores precise quest state");
        check(next.varps.get(2324)!=null&&next.varps.get(2324)==stage,"independently decrypted varp2324 publishes exact stage");relogs++;return next;
    }
}
