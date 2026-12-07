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
/** Actual paired cache and map, ISAAC inputs, combat death, private pickup, all save boundaries. */
public final class Native950WitchsPotionAcceptance {
    private static int checks,inputs,relogs;
    private static final List<NPC> npcs=new ArrayList<>();
    private static final Map<Native950ProductionThirdPassAcceptance.Fixture,Native950NpcView> views=new IdentityHashMap<>();
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950WitchsPotion.verifyCacheBindings();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        Field frames=Native950ProductionThirdPassAcceptance.class.getDeclaredField("frames");frames.setAccessible(true);
        System.out.println("PASS Witch's Potion: "+checks+" checks, "+inputs+" encrypted inputs, "+frames.getInt(null)+" decoded frames, "+relogs+" complete in-memory save/relogin rounds; ordinary four-ingredient gathering, atomic handover, personal cauldron, exact325MagicXP/zeroQP.");
    }
    private static void run()throws Exception{
        Native950ProductionThirdPassAcceptance.Fixture f=null;
        try{
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
            com.rs.utils.data.parsers.misc.ShopsDataParser.init(); // r6: production boot loads the stores Betty's Trade opens
            for(WorldTile t:new WorldTile[]{new WorldTile(2968,3206,0),new WorldTile(3011,3258,0)}){World.getRegion(t.getRegionId(),true);check(Native950WitchsPotion.populateRegion(t.getRegionId())>0,"authored quest NPCs populate");check(Native950WitchsPotion.populateRegion(t.getRegionId())==0,"population idempotent");}
            NPC hetty=npc(307),betty=npc(583),rat=npc(47);WorldObject pot=object(2024,2967,3205),onion=object(3366,2946,3251),range=object(71899,2970,3213);
            check(pot.getType()==11&&pot.getRotation()==1,"actual cauldron shape/rotation");
            f=create();Player p=f.player;
            check(Native950QuestRegistry.implemented(264)&&Native950QuestCatalog.get(264).points==0,"current miniquest registered withoutQP");
            move(f,2954,3204,0);rat.setHitpoints(0);check(Native950WitchsPotion.onNpcDeath(p,rat)==null,"no tail before accepting");rat.setHitpoints(4);Native950WitchsPotion.worldTick();
            approach(f,pot);clickObject(f,pot,14339);f.run(3);check(Native950WitchsPotion.stage(p)==0,"forged drink child before accepting rejected");
            offer(f,hetty);choose(f,2);check(Native950WitchsPotion.stage(p)==0,"decline preserves not started");
            talk(f,hetty);cont(f);f.response(1188,33);inputs++;f.drain();check(Native950WitchsPotion.stage(p)==0,"unarmed option rejected");f.input.walking();
            Native950QuestCatalog.Quest q=Native950QuestCatalog.get(264);q.skills.add(new int[]{Skills.MAGIC,99});try{check(!Native950QuestRegistry.start(p,264),"shared requirement gate");}finally{q.skills.clear();}
            offer(f,hetty);choose(f,1);check(Native950WitchsPotion.stage(p)==1,"accept miniquest reaches actual started stage");untilOptions(f); for(int ingredient=1;ingredient<=4;ingredient++){choose(f,ingredient);check(f.player.getNative950Dialogues().interfaceId()==1191,"ingredient question uses player speech");cont(f);check(f.player.getNative950Dialogues().interfaceId()==1184,"ingredient has its own answer");cont(f);check(f.player.getNative950Dialogues().interfaceId()==1188&&Native950WitchsPotion.stage(p)==1,"ingredient help returns to menu without mutation");} choose(f,5); talk(f,hetty);cont(f);check(f.player.getNative950Dialogues().interfaceId()==1191,"no ingredients gives player progress line");cont(f);cont(f);choose(f,5);
            f=relog(f);p=f.player;
            // Actual Attack packet routes to the ordinary combat loop and credited death hook.
            move(f,2954,3204,0);f.level(Skills.ATTACK,99);f.level(Skills.STRENGTH,99);
            Native950MeleeCombat combat=Native950World.getInstance().nativeCombat();
            combat.attach(p);npcClick(f,rat,2);
            for(int i=0;i<120&&!rat.isDead();i++){combat.beforeMovement();f.run(1);combat.afterMovement();f.drain();}
            check(rat.isDead(),"real encrypted Attack kills cache rat");FloorItem tail=null;for(FloorItem item:World.getRegion(rat.getRegionId()).getGroundItemsSafe())if(item.getId()==300&&p.getUsername().equals(item.getOwner()))tail=item;
            check(tail!=null&&!tail.isPublicTransferAllowed(),"real credited death creates owner-private quest tail");
            check(Native950WitchsPotion.onNpcDeath(p,rat)==null,"same corpse callback cannot duplicate tail");combat.detach(p);combat.clear();
            f.give(1511,28);pickup(f,tail);check(f.amount(300)==0&&World.getRegion(tail.getTile().getRegionId()).getGroundItemsSafe().contains(tail),"full backpack leaves quest tail on ground");f.clear();pickup(f,tail);check(f.amount(300)==1,"encrypted ground pickup collects tail");
            f=relog(f);p=f.player;
            // Pickup2 is the cache-authored onion action, and gathering obeys controller rules.
            approach(f,onion);f.give(1511,27);f.object(onion,2);inputs++;f.run(3);check(f.amount(1957)==0,"full backpack refuses onion");check(Native950Skilling.consumeItem(p,1511,27),"clear gathering fixture");
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});f.object(onion,2);inputs++;f.run(3);check(f.amount(1957)==0,"controller refuses onion");p.getControlerManager().forceStop();
            f.object(onion,2);inputs++;f.run(3);check(f.amount(1957)==1,"actual onion Pick supplies ingredient");
            // Betty's native Trade option shares the exact purchase transaction with Talk-to.
            talk(f,betty);choose(f,1);check(f.amount(221)==0,"no coins means no free eye");cont(f);f.give(995,6);
            talk(f,betty);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});choose(f,1);check(f.amount(995)==6&&f.amount(221)==0,"coin controller veto preserves both sides");cont(f);p.getControlerManager().forceStop();
            // r6: Betty's Trade is her real shop (shop 2017, eye of newt at 3 coins); Native950Shops is routed before any quest claimant.
            approachNpc(f,betty);npcClick(f,betty,3);f.run(3);com.rs.game.player.content.shops.ShopViewer shop=Native950ShopUi.viewing(p);
            check(shop!=null&&!p.getDialogueManager().hasDialogue(),"encrypted Trade on Betty opens her shop, not a quest dialogue");
            int eye=-1;for(int i=0;i<shop.getStoreSize()&&eye<0;i++)if(shop.nativeStockItemId(p,i)==221)eye=i;check(eye>=0,"Betty's shelf stocks eye of newt");
            shopBuy(f,eye,221);check(f.amount(995)==3&&f.amount(221)==1,"encrypted shop Buy-1 sells one ordinary eye of newt for 3 coins");
            p.getTemporaryAttributtes().put(Native950ShopUi.OPENED_AT,com.rs.utils.Utils.currentTimeMillis()-Native950ShopUi.CLOSE_GRACE_MILLIS-1); // the player's X, after the open has settled
            closeModal(f);check(Native950ShopUi.viewing(p)==null,"encrypted close retires Betty's shop");
            // Deliberate reburning is available regardless of quest stage or cooking level.
            f.give(2142,2);f.level(Skills.COOKING,120);approach(f,range);double cooking=f.xp(Skills.COOKING);
            final int meatSlot=f.slot(2142);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){player.getInventory().items.set(meatSlot,new Item(2142));return true;}});
            burn(f,range,meatSlot);check(f.amount(2142)==2&&f.amount(2146)==0,"same-ID replacement callback cancels burn");p.getControlerManager().forceStop();
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean handleItemOnObject(WorldObject o,Item item){player.getInventory().items.set(meatSlot,new Item(2142));return true;}});
            burn(f,range,meatSlot);check(f.amount(2142)==2&&f.amount(2146)==0,"source callback replacement rejected by shared item-use boundary");p.getControlerManager().forceStop();
            final WorldObject[] replacementStation=new WorldObject[1];
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean handleItemOnObject(WorldObject o,Item item){replacementStation[0]=new WorldObject(o.getId(),o.getType(),o.getRotation(),o.getX(),o.getY(),o.getPlane());World.spawnObject(replacementStation[0]);return true;}});
            burn(f,range,meatSlot);check(f.amount(2142)==2&&f.amount(2146)==0,"source callback same-ID station replacement rejected");p.getControlerManager().forceStop();World.removeObject(replacementStation[0]);check(World.getRegion(range.getRegionId()).getObjectWithType(0,range.getXInRegion(),range.getYInRegion(),range.getType())==range,"cache range restored after replacement fixture");
            p.getInventory().getItem(meatSlot).setCharges(1);burn(f,range,meatSlot);check(f.amount(2142)==2&&f.amount(2146)==0,"modified meat never consumed");p.getInventory().getItem(meatSlot).setCharges(0);
            int secondMeat=-1;for(int slot=0;slot<28;slot++)if(slot!=meatSlot&&p.getInventory().getItem(slot)!=null&&p.getInventory().getItem(slot).getId()==2142)secondMeat=slot;check(secondMeat>=0,"second identical meat fixture");
            burn(f,range,secondMeat);check(p.getInventory().getItem(meatSlot)!=null&&p.getInventory().getItem(meatSlot).getId()==2142,"burn consumes the selected second item only");check(f.amount(2142)==1&&f.amount(2146)==1&&f.xp(Skills.COOKING)==cooking,"cooked meat burns at120 withoutXP cooked="+f.amount(2142)+" burnt="+f.amount(2146)+" XP="+f.xp(Skills.COOKING)+" prior="+cooking);
            f.give(2146,4);f.give(1957,1);f.give(221,1);double magic=f.xp(Skills.MAGIC);int qp=Native950QuestRegistry.questPoints(p);
            // Reject each typed ingredient independently; retain all inputs and their metadata.
            for(int id:new int[]{300,2146,221,1957}){talk(f,hetty);cont(f);Item changed=p.getInventory().getItem(f.slot(id));changed.setCharges(1);check(!Native950WitchsPotion.deliver(p,hetty)&&Native950WitchsPotion.stage(p)==1&&changed.getCharges()==1,"modified ingredient refused before wire snapshot "+id);changed.setCharges(0);f.input.walking();}
            final NPC h=hetty;final int tailSlot=f.slot(300);
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){player.getInventory().items.set(tailSlot,new Item(300));return true;}});deliver(f,hetty);check(Native950WitchsPotion.stage(p)==1&&f.amount(300)==1,"replacement tail cancels handover");cont(f);p.getControlerManager().forceStop();
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){player.lock();return true;}});deliver(f,hetty);check(Native950WitchsPotion.stage(p)==1&&f.amount(300)==1,"callback lock cancels handover");p.unlock();p.getControlerManager().forceStop();f.input.walking();
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){Native950QuestProgress.set(player,264,2,0);return true;}});deliver(f,hetty);check(Native950WitchsPotion.stage(p)==2&&f.amount(300)==1,"callback quest mutation not overwritten");cont(f);p.getControlerManager().forceStop();Native950QuestProgress.set(p,264,1,0);
            final com.rs.game.player.dialogue.Dialogue replacement=new com.rs.game.player.dialogue.Dialogue(){public void start(){sendNPCDialogue(307,NORMAL,"Replacement");}public void run(int face,int component){end();}public void finish(){}};
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){player.getDialogueManager().startDialogue(replacement);return true;}});deliver(f,hetty);check(Native950WitchsPotion.stage(p)==1&&f.amount(300)==1&&p.getDialogueManager().getDialogue()==replacement,"replacement dialogue survives refused handover");cont(f);p.getControlerManager().forceStop();
            talk(f,hetty);cont(f);cont(f);f.input.walking();f.response(1184,15);inputs++;f.drain();check(Native950WitchsPotion.stage(p)==1&&f.amount(300)==1,"walking invalidates stale handover reply");
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){check(!Native950WitchsPotion.deliver(player,h),"reentrant handover refused");return true;}});
            deliver(f,hetty);p.getControlerManager().forceStop();check(Native950WitchsPotion.stage(p)==2&&f.amount(300)==0&&f.amount(2146)==4&&f.amount(221)==1&&f.amount(1957)==1,"consumes exactly one of each including stacked burnt meat");check(f.xp(Skills.MAGIC)==magic,"handover does not pay earlyXP");cont(f);
            f=relog(f);p=f.player;check(Native950WitchsPotion.stage(p)==2,"ready cauldron persists across disconnect");
            talk(f,hetty);cont(f);check(f.amount(2146)==4,"prepared dialogue does not consume again");approach(f,pot);
            clickObject(f,pot,14338);f.run(3);check(Native950WitchsPotion.stage(p)==2,"stale inert cauldron child cannot finish");
            clickObject(f,pot,14339);f.run(3);check(Native950WitchsPotion.stage(p)==3&&f.xp(Skills.MAGIC)==magic+325&&Native950QuestRegistry.questPoints(p)==qp,"real visible Drink-from completes exactly325XP zeroQP stage="+Native950WitchsPotion.stage(p)+" xp="+f.xp(Skills.MAGIC)+" old="+magic+" qp="+Native950QuestRegistry.questPoints(p)+" oldqp="+qp);
            check(Native950QuestCompletion.isOpen(p),"native completion scroll mounted");f.nativeButton(859,44,-1,-1);inputs++;f.drain();check(!Native950QuestCompletion.isOpen(p),"scroll Continue closes");
            clickObject(f,pot,14339);f.run(3);check(f.xp(Skills.MAGIC)==magic+325,"replayed drink cannot repeatXP");f=relog(f);p=f.player;talk(f,hetty);cont(f);check(f.xp(Skills.MAGIC)==magic+325&&Native950WitchsPotion.stage(p)==3,"saved completion visit stays idempotent");
            // Unsupported save state is honest and cannot drink, start or claim a reward.
            Native950QuestProgress.set(p,264,4,0);check(Native950WitchsPotion.status(p)==0&&!Native950QuestRegistry.start(p,264),"unknown saved stage refuses progression");
            for(int stage=0;stage<=3;stage++){Native950QuestProgress.set(p,264,stage,0);f=relog(f);p=f.player;check(Native950WitchsPotion.stage(p)==stage,"exact stage save boundary "+stage);}
            Native950QuestProgress.set(p,264,3,1);Native950WitchsPotion.publish(p);f.drain();check(Native950WitchsPotion.status(p)==0&&f.varps.get(2473)==0&&!Native950QuestRegistry.start(p,264),"unknown saved flags cannot claim completion or unlock the cauldron");
            Native950QuestProgress.set(p,264,3,0);move(f,2954,3204,0);rat.setHitpoints(1);Native950WitchsPotion.worldTick();rat.setHitpoints(0);check(Native950WitchsPotion.onNpcDeath(p,rat)==null,"completed miniquest produces no more tails");
            Native950QuestProgress.set(p,264,1,0);check(Native950WitchsPotion.onNpcDeath(p,rat)==null,"changing stage cannot replay a refused corpse callback");rat.setHitpoints(1);Native950WitchsPotion.worldTick();rat.setHitpoints(0);FloorItem respawnTail=Native950WitchsPotion.onNpcDeath(p,rat);check(respawnTail!=null,"new rat life can supply a replacement tail");World.removeGroundItem(respawnTail);
            // Notes are not ordinary ingredients, even though their display names match.
            Native950QuestProgress.set(p,264,1,0);f.clear();f.give(300,1);f.give(2146,1);f.give(222,1);f.give(1958,1);deliver(f,hetty);check(Native950WitchsPotion.stage(p)==1&&f.amount(300)==1&&f.amount(222)==1&&f.amount(1958)==1,"noted ingredients rejected atomically");choose(f,5);
            // Exact range permission applies to deliberate burning as to ordinary Cooking.
            f.clear();WorldObject gated=f.station(114);approach(f,gated);f.give(2142,1);burn(f,gated,f.slot(2142));check(f.amount(2142)==1&&f.amount(2146)==0,"reburning cannot bypass Cook-o-matic quest permission");
            Native950QuestProgress.set(p,1,2,0);burn(f,gated,f.slot(2142));check(f.amount(2142)==0&&f.amount(2146)==1,"completed Cook quest permits reburning");
            // Backpack capacity is checked after debiting coins, without losing either side.
            f.clear();f.give(995,6);f.give(1511,27);talk(f,betty);choose(f,1);check(f.amount(995)==6&&f.amount(221)==0,"full backpack with remaining coins refuses purchase");cont(f);
            check(Native950Skilling.consumeItem(p,995,3),"reduce coin stack to exact price");talk(f,betty);choose(f,1);check(f.amount(995)==0&&f.amount(221)==1&&p.getInventory().getFreeSlots()==0,"exact-price coins free the only purchase slot");cont(f);
            // A consumed station swapped during add/delete permission cannot complete the old claim.
            f.clear();f.give(2142,1);approach(f,range);final WorldObject[] replacedOnDebit=new WorldObject[1];
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){replacedOnDebit[0]=new WorldObject(range.getId(),range.getType(),range.getRotation(),range.getX(),range.getY(),range.getPlane());World.spawnObject(replacedOnDebit[0]);return true;}});
            burn(f,range,f.slot(2142));check(f.amount(2142)==1&&f.amount(2146)==0,"exact station ownership rechecked after inventory callback");p.getControlerManager().forceStop();World.removeObject(replacedOnDebit[0]);
        }finally{if(f!=null)close(f);for(NPC n:npcs)if(World.containsNPC(n))World.removeNative950Npc(n);npcs.clear();Native950WitchsPotion.worldTick();}
    }
    private static NPC npc(int id){for(NPC n:World.getNPCs())if(n!=null&&n.getId()==id){npcs.add(n);return n;}throw new AssertionError("Missing authored NPC "+id);}
    private static WorldObject object(int id,int x,int y){WorldTile t=new WorldTile(x,y,0);World.getRegion(t.getRegionId(),true);WorldObject o=World.getObjectWithSlot(t,2);check(o!=null&&o.getId()==id,"actual paired-cache map object "+id);return o;}
    private static void approach(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject o){for(int dx=-2;dx<=o.getDefinitions().sizeX+2;dx++)for(int dy=-2;dy<=o.getDefinitions().sizeY+2;dy++){if(!World.isFloorFree(o.getPlane(),o.getX()+dx,o.getY()+dy,1))continue;move(f,o.getX()+dx,o.getY()+dy,o.getPlane());if(Native950Mining.inReach(f.player,o))return;}throw new AssertionError("No approach for "+o);}
    private static void burn(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject o,int slot){f.run(2);f.useObject(2142,slot,(1473<<16)|5,o);inputs++;f.run(4);}
    private static void deliver(Native950ProductionThirdPassAcceptance.Fixture f,NPC n){talk(f,n);cont(f);cont(f);cont(f);}
    private static void offer(Native950ProductionThirdPassAcceptance.Fixture f,NPC n){talk(f,n);cont(f);choose(f,3);untilOptions(f);check(Native950WitchsPotion.stage(f.player)==0,"work introduction cannot start the miniquest");}
    private static void untilOptions(Native950ProductionThirdPassAcceptance.Fixture f){for(int i=0;i<20&&f.player.getNative950Dialogues().interfaceId()!=1188&&!Native950QuestOffer.isOpen(f.player);i++)cont(f);check(f.player.getNative950Dialogues().interfaceId()==1188||Native950QuestOffer.isOpen(f.player),"bounded dialogue reaches options");}
    private static void clickObject(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject o,int id){ByteBuf b=Unpooled.buffer(10);b.writeByte((34+f.clientCipher.getAsInt())&255);b.writeByte(o.getY()+128);b.writeByte(o.getY()>>>8);b.writeInt(id);b.writeByte(o.getX()>>>8);b.writeByte(o.getX()+128);b.writeByte(0);f.send(b);inputs++;}
    /** Shop grid (1265:20) option 2 = Buy 1, as the client sends it. */
    private static void shopBuy(Native950ProductionThirdPassAcceptance.Fixture f,int slot,int id){int h=(1265<<16)|20;ByteBuf b=Unpooled.buffer(10);b.writeByte((122+f.clientCipher.getAsInt())&255);b.writeMedium(id);b.writeByte(h>>>16);b.writeByte(h>>>24);b.writeByte(h);b.writeByte(h>>>8);b.writeShort(slot);f.send(b);inputs++;f.drain();}
    /** The window's X arrives as CloseModalAction (opcode 5). */
    private static void closeModal(Native950ProductionThirdPassAcceptance.Fixture f){ByteBuf b=Unpooled.buffer(1);b.writeByte((5+f.clientCipher.getAsInt())&255);f.send(b);inputs++;f.drain();}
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
            move(f,n.getX()+dx,n.getY()+dy,0);found=Native950WitchsPotion.near(f.player,n);
        }check(found,"reachable current NPC "+n.getId());
    }
    private static void talk(Native950ProductionThirdPassAcceptance.Fixture f,NPC n){approachNpc(f,n);npcClick(f,n,1);f.run(4);check(f.player.getDialogueManager().hasDialogue(),"encrypted NPC Talk opens owned dialogue");}
    private static void cont(Native950ProductionThirdPassAcceptance.Fixture f){int face=f.player.getNative950Dialogues().interfaceId();check(face==1184||face==1191||face==1186,"expected current speech/message, got "+face);f.response(face,face==1186?8:15);inputs++;f.drain();}
    private static void choose(Native950ProductionThirdPassAcceptance.Fixture f,int row){if(Native950QuestOffer.isOpen(f.player)){f.nativeButton(1500,row==1?410:407,-1,-1);inputs++;f.drain();return;} /* DIALOGUE-UI: the quest accept screen */check(f.player.getNative950Dialogues().interfaceId()==1188,"expected owned options");f.response(1188,8+5*(row-1));inputs++;f.drain();}
    private static Native950ProductionThirdPassAcceptance.Fixture relog(Native950ProductionThirdPassAcceptance.Fixture old)throws Exception{
        Player p=old.player;int stage=Native950WitchsPotion.stage(p),flags=Native950QuestProgress.flags(p,264);
        Native950Save base=Native950Skilling.containers(p).saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane());Native950Save saved=Native950PlayerBinder.capture(p,base,1234);
        byte[] encoded=Native950SaveStore.encode(saved);Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);Native950Save loaded=(Native950Save)decode.invoke(null,encoded,saved.username());
        check(Arrays.equals(saved.inventoryIds(),loaded.inventoryIds())&&Arrays.equals(saved.inventoryAmounts(),loaded.inventoryAmounts()),"real save codec preserves inventory");
        close(old);Native950ProductionThirdPassAcceptance.Fixture next=create();Native950Skilling.containers(next.player).restore(loaded);Native950PlayerBinder.restore(next.player,loaded);move(next,loaded.x(),loaded.y(),loaded.plane());Native950QuestRegistry.publish(next.player);next.drain();
        check(Native950WitchsPotion.stage(next.player)==stage&&Native950QuestProgress.flags(next.player,264)==flags,"fresh player restores precise miniquest state");
        check(next.varps.get(2473)!=null&&next.varps.get(2473)==stage,"independently decrypted varp2473 publishes exact stage");relogs++;return next;
    }
}

