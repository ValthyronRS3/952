package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import io.netty.buffer.*;
import java.lang.reflect.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Isolated actual-cache map/ISAAC/dialogue/production/save acceptance; no account writes or listener. */
public final class Native950SheepShearerAcceptance {
    private static int checks,inputs,relogs;
    private static final List<NPC> npcs=new ArrayList<>();
    private static final Map<Native950ProductionThirdPassAcceptance.Fixture,Native950NpcView> views=new IdentityHashMap<>();
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950SheepShearer.verifyCacheBindings();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        Field frames=Native950ProductionThirdPassAcceptance.class.getDeclaredField("frames");frames.setAccessible(true);
        System.out.println("PASS Sheep Shearer: "+checks+" checks, "+inputs+" encrypted inputs, "+frames.getInt(null)+" decoded frames, "+relogs+" full in-memory save/relog rounds; current white-wool gathering/spinning, partial deliveries, 300XP/60+1940coins exactly once, zeroQP.");
    }
    private static void run()throws Exception{
        Native950ProductionThirdPassAcceptance.Fixture f=null;
        try{
            WorldTile fredTile=new WorldTile(3206,3290,0);World.getRegion(fredTile.getRegionId(),true);
            check(Native950SheepShearer.populateRegion(fredTile.getRegionId())==1,"current Fred placement populates");
            check(Native950SheepShearer.populateRegion(fredTile.getRegionId())==0,"Fred placement is idempotent");
            NPC fred=null;for(NPC n:World.getNPCs())if(n!=null&&n.getId()==758&&n.matches(fredTile)){fred=n;break;}
            check(fred!=null,"Fred exists at unchanged current wiki pin");npcs.add(fred);
            NPC sheep=spawn(8876,3188,3291);
            WorldTile wheelTile=new WorldTile(3209,3212,1);World.getRegion(wheelTile.getRegionId(),true);
            WorldObject wheel=World.getObjectWithSlot(wheelTile,2);
            check(wheel!=null&&wheel.getId()==5707&&"Spin".equals(wheel.getDefinitions().options[1]),"actual castle wheel and Spin option2");
            f=create();Player p=f.player;
            check(Native950QuestRegistry.implemented(263)&&Native950QuestCatalog.get(263).miniquest(),"miniquest registered");
            check(Native950QuestCatalog.get(263).points==0&&Native950SheepShearer.stage(p)==0,"fresh miniquest has no quest points");
            check(Native950Toolbelt.has(p,1735),"current default tool belt includes shears");
            Native950QuestCatalog.Quest q=Native950QuestCatalog.get(263);q.skills.add(new int[]{Skills.CRAFTING,99});
            try{check(!Native950QuestRegistry.start(p,263)&&Native950SheepShearer.stage(p)==0,"shared requirements gate quest starts");}finally{q.skills.clear();}
            offer(f,fred);choose(f,2);check(Native950SheepShearer.stage(p)==0,"decline does not start");
            offer(f,fred);f.response(1188,33);inputs++;f.drain();check(Native950SheepShearer.stage(p)==0,"unarmed option cannot start");
            f.input.walking();offer(f,fred);choose(f,1);check(Native950SheepShearer.stage(p)==1,"accepted current stage1");cont(f);choose(f,3);untilOptions(f);check(Native950SheepShearer.stage(p)==1,"The Thing lore does not advance wool progress");choose(f,2);untilOptions(f);choose(f,2);finishSpeech(f);talk(f,fred);choose(f,2);untilOptions(f);for(int help=1;help<=2;help++){choose(f,help);untilOptions(f);check(Native950SheepShearer.stage(p)==1,"shearing/spinning help loops without progress");}choose(f,3);
            f=relog(f);p=f.player;check(Native950SheepShearer.stage(p)==1,"accepted miniquest survives save/relog");
            f.give(1760,20);f.give(15416,20);deliver(f,fred);
            check(Native950SheepShearer.stage(p)==1&&f.amount(1760)==20&&f.amount(15416)==20,"notes and outdated black wool refused");cont(f);f.clear();
            // Full inventory cannot shear or deplete the shared sheep.
            f.give(1511,28);talk(f,sheep);check(f.amount(1737)==0,"full backpack rejects wool");f.clear();
            Native950Toolbelt.state(p).remove(1735);talk(f,sheep);check(f.amount(1737)==0,"missing tool cannot shear");Native950Toolbelt.restore(p,new int[0]);
            talk(f,sheep);check(f.amount(1737)==1,"encrypted Shear gives current ordinary wool");f=relog(f);p=f.player;talk(f,sheep);check(f.amount(1737)==1,"same-tick repeated shearing cannot duplicate wool");
            for(int i=0;i<19;i++)CoresManager.getNative950Scheduler().tick();talk(f,sheep);check(f.amount(1737)==1,"nineteen ticks is before twelve-second regrowth");
            CoresManager.getNative950Scheduler().tick();talk(f,sheep);check(f.amount(1737)==2,"twenty ticks regrows wool");
            for(int i=2;i<7;i++){regrow();talk(f,sheep);}check(f.amount(1737)==7,"seven sheep collections reach inventory");
            spin(f,wheel,7);check(f.amount(1759)==7&&f.amount(1737)==0,"real castle wheel spins seven ordinary wool");
            // Every controller callback is checked against exact identities, state, ownership and movement.
            final int woolSlot=f.slot(1759);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){player.getInventory().items.set(woolSlot,new Item(1759));return true;}});
            deliver(f,fred);check(Native950SheepShearer.stage(p)==1&&f.amount(1759)==7,"same-ID replacement callback cancels hand-in");cont(f);p.getControlerManager().forceStop();
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){player.lock();return true;}});
            deliver(f,fred);check(Native950SheepShearer.stage(p)==1&&f.amount(1759)==7,"locking callback cancels hand-in");p.getControlerManager().forceStop();p.unlock();f.input.walking();
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){Native950QuestProgress.set(player,263,2,0);return true;}});
            deliver(f,fred);check(Native950SheepShearer.stage(p)==2&&f.amount(1759)==7,"state-changing callback is not overwritten");cont(f);p.getControlerManager().forceStop();Native950QuestProgress.set(p,263,1,0);
            final com.rs.game.player.dialogue.Dialogue replacement=new com.rs.game.player.dialogue.Dialogue(){public void start(){sendNPCDialogue(758,NORMAL,"Replacement page");}public void run(int face,int component){end();}public void finish(){}};
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){player.getDialogueManager().startDialogue(replacement);return true;}});
            deliver(f,fred);check(Native950SheepShearer.stage(p)==1&&f.amount(1759)==7&&p.getDialogueManager().getDialogue()==replacement,"replaced dialogue cancels old transaction without closing new owner");cont(f);p.getControlerManager().forceStop();
            final NPC liveFred=fred;p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){check(!Native950SheepShearer.deliver(player,liveFred),"reentrant delivery rejected");return true;}});
            deliver(f,fred);p.getControlerManager().forceStop();check(Native950SheepShearer.stage(p)==8&&f.amount(1759)==0&&f.amount(995)==0,"partial seven-ball delivery commits no reward");cont(f);
            check(String.join(" ",Native950SheepShearer.journal(p)).contains("7 of 20"),"journal reports exact delivered count");
            f=relog(f);p=f.player;check(Native950SheepShearer.stage(p)==8&&Native950SheepShearer.delivered(p)==7,"partial count persists");
            for(int i=0;i<14;i++){regrow();talk(f,sheep);}spin(f,wheel,14);check(f.amount(1759)==14,"fourteen more naturally gathered balls");
            talk(f,fred);choose(f,1);f.input.walking();f.response(1184,15);inputs++;f.drain();check(Native950SheepShearer.stage(p)==8&&f.amount(1759)==14,"walking cancels stale delivery reply");
            // Metadata-bearing input is never matched as an ordinary quest resource.
            Item altered=p.getInventory().getItem(f.slot(1759));altered.setCharges(1);deliver(f,fred);
            check(Native950SheepShearer.stage(p)==8&&f.amount(1759)==14&&altered.getCharges()==1,"modified ball is preserved and refused");cont(f);altered.setCharges(0);
            double xp=f.xp(Skills.CRAFTING);int qp=Native950QuestRegistry.questPoints(p);
            deliver(f,fred);check(Native950SheepShearer.stage(p)==21&&f.amount(1759)==1&&f.amount(995)==60,"final hand-in consumes only remaining thirteen and grants60 coins");
            check(f.xp(Skills.CRAFTING)==xp+300&&Native950QuestRegistry.questPoints(p)==qp,"exact300 rewardXP and zero additionalQP");
            check(Native950QuestCompletion.isOpen(p),"native completion scroll mounted");f.response(1188,8);inputs++;f.drain();
            check(f.amount(995)==60&&f.xp(Skills.CRAFTING)==xp+300,"replayed old delivery reply cannot repeat reward");
            f.nativeButton(859,44,-1,-1);inputs++;f.drain();check(!Native950QuestCompletion.isOpen(p),"encrypted current scroll Continue closes");
            f=relog(f);p=f.player;check(Native950SheepShearer.stage(p)==21&&Native950SheepShearer.flags(p)==0&&f.amount(995)==60,"completion persists before bonus claim");
            // A full backpack succeeds if its existing ordinary coin stack can accept the bonus.
            f.give(1511,26);check(p.getInventory().getFreeSlots()==0,"bonus full-backpack fixture");
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});
            claimBonus(f,fred);check(f.amount(995)==60&&Native950SheepShearer.flags(p)==0,"controller bonus refusal preserves unclaimed reward");cont(f);p.getControlerManager().forceStop();
            claimBonus(f,fred);check(f.amount(995)==2000&&Native950SheepShearer.flags(p)==1&&p.getInventory().getFreeSlots()==0,"postquest1940 coins stack atomically in full backpack");cont(f);
            f=relog(f);p=f.player;check(f.amount(995)==2000&&Native950SheepShearer.flags(p)==1,"separate bonus claim persists");
            claimBonus(f,fred);check(f.amount(995)==2000&&f.xp(Skills.CRAFTING)==xp+300,"revisit after saved bonus never duplicates coins orXP");
            // A final hand-in cannot burn wool or XP if the coin stack would overflow.
            close(f);f=create();p=f.player;Native950QuestProgress.set(p,263,20,0);f.give(1759,1);f.give(995,Integer.MAX_VALUE);
            double capXp=f.xp(Skills.CRAFTING);deliver(f,fred);
            check(f.amount(1759)==1&&f.amount(995)==Integer.MAX_VALUE&&Native950SheepShearer.stage(p)==20&&f.xp(Skills.CRAFTING)==capXp,"overflow refuses final wool/XP/reward atomically");cont(f);
            check(Native950Skilling.consumeItem(p,995,Integer.MAX_VALUE),"clear cap fixture");f.give(1511,27);
            deliver(f,fred);check(p.getInventory().getFreeSlots()==0&&f.amount(1759)==0&&f.amount(995)==60&&Native950SheepShearer.stage(p)==21,"last wool frees reward slot even in full backpack");
            f.nativeButton(859,44,-1,-1);inputs++;f.drain();check(Native950Skilling.consumeItem(p,995,60),"clear reward stack");f.give(1511,1);
            claimBonus(f,fred);check(f.amount(995)==0&&Native950SheepShearer.flags(p)==0,"full backpack without coins preserves unclaimed postquest reward");cont(f);
            check(Native950Skilling.consumeItem(p,1511,1),"free bonus slot");
            final int changedSlot=f.slot(1511);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){player.getInventory().getItem(changedSlot).setCharges(1);return true;}});
            claimBonus(f,fred);check(f.amount(995)==0&&Native950SheepShearer.flags(p)==0&&p.getInventory().getItem(changedSlot).getCharges()==1,"in-place metadata callback cancels bonus");cont(f);p.getControlerManager().forceStop();p.getInventory().getItem(changedSlot).setCharges(0);
            claimBonus(f,fred);check(f.amount(995)==1940&&Native950SheepShearer.flags(p)==1,"bonus retry grants exactly once after space restored");cont(f);
            Native950QuestProgress.set(p,263,22,0);claimBonus(f,fred);check(f.amount(995)==1940&&Native950SheepShearer.stage(p)==22&&Native950SheepShearer.status(p)!=2,"unsupported saved stage does not fabricate completion or rewards");
            // Save boundary at all twenty distinct collection stages, including completion and bonus.
            for(int stage=1;stage<=21;stage++){Native950QuestProgress.set(p,263,stage,stage==21?1:0);f=relog(f);p=f.player;check(Native950SheepShearer.stage(p)==stage,"exact incremental stage roundtrip "+stage);}
        }finally{if(f!=null)close(f);for(NPC n:npcs)if(World.containsNPC(n))World.removeNative950Npc(n);npcs.clear();}
    }
    private static void regrow(){for(int i=0;i<20;i++)CoresManager.getNative950Scheduler().tick();}
    private static void spin(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject wheel,int amount){
        boolean found=false;for(int dx=-1;dx<=1&&!found;dx++)for(int dy=-1;dy<=1&&!found;dy++){
            if(!World.isFloorFree(1,wheel.getX()+dx,wheel.getY()+dy,1))continue;move(f,wheel.getX()+dx,wheel.getY()+dy,1);found=Native950Mining.inReach(f.player,wheel);
        }check(found,"current castle wheel has reachable approach");f.object(wheel,2);inputs++;f.run(2);
        check(f.menu().isOpen(),"encrypted Spin opens current production chooser");
        if(f.menu().isNativeOpen()){
            Native950ProductionUiCatalog.Category c=Native950ProductionUiCatalog.byId(f.menu().currentCategoryId());int ordinal=-1;
            for(int i=0;i<c.displayIds.length;i++)if(c.displayIds[i]==1759)ordinal=i;
            check(ordinal>=0,"wool appears in current native production category");f.nativeButton(1371,22,1+4*ordinal,1759);inputs++;
            f.nativeButton(1371,20,amount-1,-1);inputs++;f.response(1370,30);inputs++;
        }else{f.choose(0);inputs++;f.choose(3);inputs++;}
        f.run(100);check(f.amount(1737)==0,"all collected wool spun through timed action");
    }
    private static void deliver(Native950ProductionThirdPassAcceptance.Fixture f,NPC fred){talk(f,fred);int balls=Native950SheepShearer.ordinaryCount(f.player,1759);int pages=balls>=20-Native950SheepShearer.delivered(f.player)?4:1;choose(f,1);if(balls>0)for(int i=0;i<pages;i++)cont(f);}
    private static void offer(Native950ProductionThirdPassAcceptance.Fixture f,NPC fred){talk(f,fred);cont(f);check(f.player.getNative950Dialogues().interfaceId()==1191,"single quest topic renders player speech");f.response(1191,15);inputs++;f.drain();untilOptions(f);check(Native950SheepShearer.stage(f.player)==0,"work description cannot start miniquest");}
    private static void untilOptions(Native950ProductionThirdPassAcceptance.Fixture f){for(int i=0;i<20&&f.player.getNative950Dialogues().interfaceId()!=1188&&!Native950QuestOffer.isOpen(f.player);i++)cont(f);check(f.player.getNative950Dialogues().interfaceId()==1188||Native950QuestOffer.isOpen(f.player),"bounded dialogue reaches options");}
    private static void finishSpeech(Native950ProductionThirdPassAcceptance.Fixture f){for(int i=0;i<20&&f.player.getDialogueManager().hasDialogue();i++)cont(f);check(!f.player.getDialogueManager().hasDialogue(),"bounded speech finishes");}
    private static void claimBonus(Native950ProductionThirdPassAcceptance.Fixture f,NPC fred){talk(f,fred);int pages=Native950SheepShearer.stage(f.player)==21&&Native950SheepShearer.flags(f.player)==0?3:1;for(int i=0;i<pages;i++)cont(f);}
    private static NPC spawn(int id,int x,int y){WorldTile t=new WorldTile(x,y,0);World.getRegion(t.getRegionId(),true);check(World.canMoveNPC(t,1),"authored sheep floor");NPC n=NPC.createNative950(id,t,1);World.addNative950Npc(n);World.updateEntityRegion(n);npcs.add(n);return n;}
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
    private static void talk(Native950ProductionThirdPassAcceptance.Fixture f,NPC n){
        boolean found=false;for(int dx=-1;dx<=1&&!found;dx++)for(int dy=-1;dy<=1&&!found;dy++){
            if(Math.abs(dx)+Math.abs(dy)!=1||!World.isFloorFree(0,n.getX()+dx,n.getY()+dy,1))continue;
            move(f,n.getX()+dx,n.getY()+dy,0);found=Native950SheepShearer.near(f.player,n);
        }check(found,"reachable current NPC "+n.getId());
        ByteBuf b=Unpooled.buffer(4);b.writeByte((60+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);f.send(b);inputs++;f.run(4);
        if(n.getId()==758)check(f.player.getDialogueManager().hasDialogue(),"encrypted Fred Talk opens owned dialogue");
    }
    private static void cont(Native950ProductionThirdPassAcceptance.Fixture f){int face=f.player.getNative950Dialogues().interfaceId();check(face==1184||face==1191||face==1186,"expected current speech/message, got "+face);f.response(face,face==1186?8:15);inputs++;f.drain();}
    private static void choose(Native950ProductionThirdPassAcceptance.Fixture f,int row){if(Native950QuestOffer.isOpen(f.player)){f.nativeButton(1500,row==1?410:407,-1,-1);inputs++;f.drain();return;} /* DIALOGUE-UI: the quest accept screen */check(f.player.getNative950Dialogues().interfaceId()==1188,"expected owned options");f.response(1188,8+5*(row-1));inputs++;f.drain();}
    private static Native950ProductionThirdPassAcceptance.Fixture relog(Native950ProductionThirdPassAcceptance.Fixture old)throws Exception{
        Player p=old.player;int stage=Native950SheepShearer.stage(p),flags=Native950SheepShearer.flags(p);
        Native950Save base=Native950Skilling.containers(p).saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane());Native950Save saved=Native950PlayerBinder.capture(p,base,1234);
        byte[] encoded=Native950SaveStore.encode(saved);Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);Native950Save loaded=(Native950Save)decode.invoke(null,encoded,saved.username());
        check(Arrays.equals(saved.inventoryIds(),loaded.inventoryIds())&&Arrays.equals(saved.inventoryAmounts(),loaded.inventoryAmounts()),"real save codec preserves inventory");
        close(old);Native950ProductionThirdPassAcceptance.Fixture next=create();Native950Skilling.containers(next.player).restore(loaded);Native950PlayerBinder.restore(next.player,loaded);move(next,loaded.x(),loaded.y(),loaded.plane());Native950QuestRegistry.publish(next.player);next.drain();
        check(Native950SheepShearer.stage(next.player)==stage&&Native950SheepShearer.flags(next.player)==flags,"fresh player restores precise miniquest state");
        check(next.varps.get(2163)!=null&&next.varps.get(2163)==stage,"independently decrypted varp2163 publishes exact stage");relogs++;return next;
    }
}

