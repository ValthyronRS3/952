package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.*;
import java.lang.reflect.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Current map and real encrypted NPC/object/item/dialogue inputs. Save bytes remain in memory. */
public final class Native950DruidicRitualAcceptance {
    private static int checks,inputs,relogs,varFrames;
    private static final List<NPC> npcs=new ArrayList<>();
    private static final Map<Native950ProductionThirdPassAcceptance.Fixture,Native950NpcView> views=new IdentityHashMap<>();
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950DruidicRitual.verifyCacheBindings();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        Field frames=Native950ProductionThirdPassAcceptance.class.getDeclaredField("frames");frames.setAccessible(true);
        System.out.println("PASS Druidic Ritual: "+checks+" checks, "+inputs+" encrypted inputs, "+(frames.getInt(null)+varFrames)+" decoded frames, "+relogs+" complete in-memory save/relog rounds; actual map, varbits, items, dialogue and exactly-once reward");
    }
    private static void run()throws Exception{
        Native950ProductionThirdPassAcceptance.Fixture f=null;
        try{
            NPC kaq=spawn(455,2924,3484),sanfew=spawn(454,2916,3438),plant=spawn(15110,2916,3381);
            WorldObject entrance=object(67043,2915,3465),exit=object(67044,2220,4531),spring=object(67045,2206,4489),spot=object(67686,2906,3398);
            f=create();Player p=f.player;
            check(Native950QuestRegistry.implemented(33)&&Native950QuestRegistry.implementation(33).key()==33,"quest registry owns current key33");
            check(Native950QuestCatalog.get(33).varbits.get(0)[0]==13366,"current quest uses a varbit, not the historical varp");
            check(Native950DruidicRitual.status(p)==0,"fresh quest state");
            check(!Native950Achievements.complete(p,18),"Druidic Ritual achievement is incomplete before the walkthrough");
            check(!Native950DruidicRitual.matches(spot,67687,p),"unbriefed personal fishing morph is unavailable");
            check(!Native950DruidicRitual.accepts(p,new WorldObject(67043,10,3,2916,3465,0),1),"unlisted duplicate cave is refused");
            check(Native950Toolbelt.has(p,307)&&Native950Toolbelt.has(p,1755),"native free rod/chisel are present");
            // Ordinary registry starts enforce the shared live requirements, not display-only journal text.
            Native950QuestCatalog.Quest q=Native950QuestCatalog.get(33);q.skills.add(new int[]{Skills.HERBLORE,99});
            try{check(!Native950QuestRegistry.start(p,33)&&Native950DruidicRitual.stage(p)==0,"unmet registry requirement cannot start the quest");}finally{q.skills.clear();}
            talk(f,kaq);cont(f,1184);choose(f,2);cont(f,1184);choose(f,2);cont(f,1184);check(Native950DruidicRitual.stage(p)==0&&p.getNative950Dialogues().interfaceId()==1188,"Kaqemeex personal history returns to the opening topics without starting");f.input.walking();
            offer(f,kaq);choose(f,2);cont(f,1191);check(Native950DruidicRitual.stage(p)==0,"declining does not start quest");
            offer(f,kaq);choose(f,1);check(Native950DruidicRitual.stage(p)==2&&p.getVarsManager().getBitValue(13366)==2,"accepted authored stage2 reaches varbit");cont(f,1191);wireVarbits(f);
            f=relog(f);p=f.player;check(Native950DruidicRitual.stage(p)==2&&Native950DruidicRitual.flags(p)==0,"accepted quest survives complete save codec");
            // Full inventory must not mark Sanfew's briefing done without delivering its required vial.
            f.give(1511,28);talk(f,sanfew);cont(f,1184);choose(f,4);
            check(f.amount(229)==0&&Native950DruidicRitual.flags(p)==0,"full backpack refuses briefing vial atomically");cont(f,1186);
            check(Native950Skilling.consumeItem(p,1511,28),"clear capacity fixture");
            talk(f,sanfew);cont(f,1184);choose(f,4);check(f.amount(229)==1&&Native950DruidicRitual.flags(p)==1,"Sanfew gives vial and persists collecting phase");cont(f,1184);
            p.getVarsManager().setVar(2694,p.getVarsManager().getValue(2694)|(1<<12));Native950DruidicRitual.publish(p);
            check((p.getVarsManager().getValue(2694)&(1<<12))!=0&&p.getVarsManager().getBitValue(13372)==1,"fishing gate preserves unrelated neighbouring varp bits");wireVarbits(f);
            f=relog(f);p=f.player;check(f.amount(229)==1&&Native950DruidicRitual.flags(p)==1&&p.getVarsManager().getBitValue(13372)==1,"collecting phase and fishing morph survive relog");
            // The real authored cave pair, including the exit's fixed reachable approach.
            move(f,2919,3466);clickObject(f,entrance,entrance.getId());f.run(4);com.rs.game.tasks.WorldTasksManager.processTasks();
            check(destination(p,2219,4532),"encrypted cave entrance reaches current cave endpoint");
            move(f,2219,4532);
            int route=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,2219,4532,0,1,new FixedTileStrategy(2207,4492),false);
            check(route>=0&&!RouteFinder.lastIsAlternative(),"cave arrival connects to spring approach");
            // Replacing a vial works even when all backpack slots are occupied.
            int originalVial=f.slot(229);Item retainedVial=p.getInventory().getItem(originalVial);f.give(229,1);int selectedVial=-1;
            for(int slot=0;slot<28;slot++)if(slot!=originalVial&&p.getInventory().getItem(slot)!=null&&p.getInventory().getItem(slot).getId()==229)selectedVial=slot;
            check(selectedVial>=0,"second vial exists for selected-slot proof");f.give(1511,26);move(f,2207,4492);
            f.useObject(229,f.slot(1511),(1473<<16)|5,spring);inputs++;f.run(4);
            check(f.amount(229)==2&&f.amount(23096)==0,"forged item-on-spring source cannot transform another vial");
            f.useObject(229,selectedVial,(1473<<16)|5,spring);inputs++;f.run(4);
            check(f.amount(229)==1&&f.amount(23096)==1&&f.amount(1511)==26&&p.getInventory().getItem(originalVial)==retainedVial,"real spring replaces selected second vial in a full backpack");
            check(Native950Skilling.consumeItem(p,229,1)&&Native950Skilling.consumeItem(p,1511,26),"clear full backpack fixture");
            move(f,2219,4532);clickObject(f,exit,exit.getId());f.run(4);com.rs.game.tasks.WorldTasksManager.processTasks();
            check(destination(p,2919,3466),"encrypted cave exit returns to verified surface tile");
            f=relog(f);p=f.player;check(f.amount(23096)==1&&f.amount(229)==0,"water inventory transaction survives save/relog");
            talk(f,plant);check(f.amount(23097)==1,"encrypted current wyrmwood NPC gives leaves");talk(f,plant);check(f.amount(23097)==1,"duplicate leaves are refused");
            move(f,2905,3398);check(Native950DruidicRitual.matches(spot,67687,p),"visible fishing child resolves to authored base placement");
            clickObject(f,spot,67687);f.run(4);check(f.amount(23098)==0,"no coin cannot create a stone fish");
            f.give(995,2);f.give(1511,25);clickObject(f,spot,67687);f.run(4);check(f.amount(995)==2&&f.amount(23098)==0,"full backpack does not consume bait coin");
            check(Native950Skilling.consumeItem(p,1511,1),"free fish output slot");clickObject(f,spot,67687);f.run(4);
            check(f.amount(995)==1&&f.amount(23098)==1,"authored fishing morph consumes one coin and produces one fish");
            item(f,23098);choose(f,2);check(f.amount(23098)==1&&f.amount(23099)==0,"wrong tool leaves fish unchanged");
            item(f,23098);final int replacedFish=f.slot(23098);
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){player.getInventory().items.set(replacedFish,new Item(23098));return true;}});
            choose(f,1);check(f.amount(23098)==1&&f.amount(23099)==0,"same-ID controller replacement invalidates selected fish claim");p.getControlerManager().forceStop();
            item(f,23098);choose(f,1);check(f.amount(23098)==0&&f.amount(23099)==1,"encrypted chisel choice exchanges selected fish for scales");
            check(Native950Skilling.consumeItem(p,1511,24),"clear fishing capacity fixture");
            f=relog(f);p=f.player;check(f.amount(23096)==1&&f.amount(23097)==1&&f.amount(23099)==1,"all gathered ingredients survive relog");
            check(Native950QuestRegistry.implementation(33).journal(p).toString().contains("I have stone scales"),"native journal follows current ingredients");
            // A stale response after moving away cannot hand over items.
            talk(f,sanfew);cont(f,1184);p.setLocation(new WorldTile(2925,3445,0));World.updateEntityRegion(p);choose(f,1);
            check(Native950DruidicRitual.flags(p)==1&&f.amount(23096)==1,"walking out of reach cancels pending handover");
            // Controller mutation occurs inside the item transaction, after the ordinary dialogue gate.
            talk(f,sanfew);cont(f,1184);
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){player.lock();return true;}});
            choose(f,1);check(Native950DruidicRitual.flags(p)==1&&f.amount(23096)==1&&f.amount(23097)==1&&f.amount(23099)==1,"controller lock prevents all three removals");p.getControlerManager().forceStop();p.unlock();
            talk(f,sanfew);cont(f,1184);choose(f,1);
            check(Native950DruidicRitual.flags(p)==3&&f.amount(23096)==0&&f.amount(23097)==0&&f.amount(23099)==0,"three-ingredient handover commits once before ritual");
            check(p.getVarsManager().getBitValue(13366)==2&&p.getVarsManager().getBitValue(13372)==0,"handover uses saved flags and closes personal fishing morph");wireVarbits(f);
            f=relog(f);p=f.player;check(Native950DruidicRitual.flags(p)==3,"interrupted ritual resumes after relog without ingredient duplication");
            talk(f,sanfew);cont(f,1186);cont(f,1186);check(Native950DruidicRitual.flags(p)==7,"narrated ritual progress persisted before reward");
            f.give(1511,27);double xp=f.xp(Skills.HERBLORE);cont(f,1184);
            check(Native950DruidicRitual.stage(p)==2&&f.xp(Skills.HERBLORE)==xp&&f.amount(200)==0&&f.amount(222)==0,"full reward backpack gives neither partial items nor XP");cont(f,1186);
            check(!Native950Achievements.complete(p,18),"Refused completion cannot award Druidic Ritual");
            check(Native950Skilling.consumeItem(p,1511,27),"free reward slots");
            f=relog(f);p=f.player;check(Native950DruidicRitual.flags(p)==7,"reward-pending state survives save codec");
            int points=Native950QuestRegistry.questPoints(p);talk(f,sanfew);cont(f,1184);
            check(Native950DruidicRitual.stage(p)==8&&Native950DruidicRitual.status(p)==2&&Native950DruidicRitual.flags(p)==0,"completion publishes authored varbit stage8");wireVarbits(f);
            check(Native950Achievements.complete(p,18)&&p.getVarsManager().getValue(2695)==0,"Actual ritual completion awards18 through canonical definition111 without the old quest variable");
            check(f.xp(Skills.HERBLORE)==xp+250&&f.amount(200)==15&&f.amount(222)==15,"exact cache-derived XP and noted rewards");
            check(Native950QuestRegistry.questPoints(p)==points+4&&p.getVarsManager().getValue(1297)==points+4,"four quest points derive from completed registry state");
            check(p.getInterfaceManager().containsInterface(859),"native completion scroll859 is actually mounted");
            f.response(1184,15);inputs++;f.drain();check(f.amount(200)==15&&f.xp(Skills.HERBLORE)==xp+250,"replayed old Continue cannot pay twice");
            check(!Native950DruidicRitual.finish(p,sanfew),"direct duplicate reward commit is refused");
            f=relog(f);p=f.player;talk(f,sanfew);cont(f,1184);
            check(Native950DruidicRitual.stage(p)==8&&f.amount(200)==15&&f.amount(222)==15&&f.xp(Skills.HERBLORE)==xp+250,"completed relog and repeat talk never pay again");
            check(Native950Achievements.complete(p,18),"Druidic Ritual achievement survives the actual character relog");
            check(Native950QuestRegistry.implementation(33).journal(p).get(0).equals("Quest complete."),"completed native journal");
            // A separate fresh player exercises current guide's money-pouch bait path through the same encrypted router.
            close(f);f=create();p=f.player;offer(f,kaq);choose(f,1);cont(f,1191);talk(f,sanfew);cont(f,1184);choose(f,4);cont(f,1184);
            p.setMoneyPouchValue(2);f.give(1511,27);move(f,2905,3398);clickObject(f,spot,67687);f.run(4);
            check(f.amount(23098)==0&&p.getMoneyPouchValue()==2,"full backpack never debits pouch bait");check(Native950Skilling.consumeItem(p,1511,1),"free pouch fish output slot");
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){player.setMoneyPouchValue(1);return true;}});
            clickObject(f,spot,67687);f.run(4);check(f.amount(23098)==0&&p.getMoneyPouchValue()==1,"changed pouch during callback cancels debit and fish");p.getControlerManager().forceStop();
            clickObject(f,spot,67687);f.run(4);check(f.amount(23098)==1&&f.amount(995)==0&&p.getMoneyPouchValue()==0,"pouch-only coin purchases exactly one fish");
            f=relog(f);p=f.player;check(f.amount(23098)==1&&p.getMoneyPouchValue()==0,"pouch debit and fish commit survive full save codec");
            // Strict saved states: a row this implementation never writes is reported in progress, published as the
            // started value, exposes no sub-state, cannot be restarted, advanced or paid, and survives untouched.
            for(int[] row:new int[][]{{9,0},{15,0},{175,0},{3,0},{2,8},{2,255},{8,1},{8,7}}){
                String label="malformed row "+row[0]+"/"+row[1];Native950QuestProgress.set(p,33,row[0],row[1]);Native950DruidicRitual.publish(p);f.drain();
                check(Native950DruidicRitual.status(p)==1&&Native950QuestRegistry.status(p,33)==1&&p.getVarsManager().getBitValue(13366)==2&&Native950DruidicRitual.flags(p)==0,label+" reports in progress and publishes the started value");
                check(!Native950QuestRegistry.start(p,33)&&Native950QuestProgress.stage(p,33)==row[0]&&Native950QuestProgress.flags(p,33)==row[1],label+" cannot be restarted and is preserved");
                double herb=f.xp(Skills.HERBLORE);int guam=f.amount(200),newt=f.amount(222),vial=f.amount(229);
                talk(f,sanfew);cont(f,1184);check(!p.getDialogueManager().hasDialogue()&&f.amount(200)==guam&&f.amount(222)==newt&&f.amount(229)==vial&&f.xp(Skills.HERBLORE)==herb,label+" Sanfew ends without paying or handing anything over");
                check(!Native950DruidicRitual.finish(p,sanfew)&&!Native950DruidicRitual.brief(p,sanfew)&&!Native950DruidicRitual.witness(p,sanfew)&&!Native950DruidicRitual.matches(spot,67687,p),label+" every transition and the personal morph refuse");
                check(Native950QuestRegistry.implementation(33).journal(p).get(0).startsWith("This saved quest state is not supported"),label+" journal names the unsupported state");
                f=relog(f);p=f.player;check(Native950QuestProgress.stage(p,33)==row[0]&&Native950QuestProgress.flags(p,33)==row[1]&&Native950DruidicRitual.status(p)==1,label+" survives the save codec unchanged and still never completes");
            }
            Native950QuestProgress.set(p,33,0,5);Native950DruidicRitual.publish(p);check(Native950DruidicRitual.status(p)==0&&p.getVarsManager().getBitValue(13366)==0&&!Native950QuestRegistry.start(p,33)&&Native950QuestProgress.flags(p,33)==5,"zero stage with stray flags is not started, cannot start and is preserved");
        }finally{if(f!=null)close(f);for(NPC n:npcs)if(n.getIndex()>0)World.removeNative950Npc(n);npcs.clear();}
    }
    private static NPC spawn(int id,int x,int y){WorldTile t=new WorldTile(x,y,0);World.getRegion(t.getRegionId(),true);check(World.canMoveNPC(t,1),"authored NPC floor "+id);NPC n=NPC.createNative950(id,t,1);World.addNative950Npc(n);World.updateEntityRegion(n);npcs.add(n);return n;}
    private static WorldObject object(int id,int x,int y){WorldTile t=new WorldTile(x,y,0);World.getRegion(t.getRegionId(),true);WorldObject o=World.getObjectWithSlot(t,2);check(o!=null&&o.getId()==id,"current map object "+id);return o;}
    private static Native950ProductionThirdPassAcceptance.Fixture create()throws Exception{
        Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture();Native950NpcView view=new Native950NpcView(null,null);
        Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);views.put(f,view);return f;
    }
    private static void close(Native950ProductionThirdPassAcceptance.Fixture f){Native950NpcView v=views.remove(f);if(v!=null)v.close();f.close();}
    private static void move(Native950ProductionThirdPassAcceptance.Fixture f,int x,int y){
        f.input.walking();f.player.resetWalkSteps();f.player.unlock();f.player.setNextWorldTile(null);f.player.setLocation(new WorldTile(x,y,0));World.updateEntityRegion(f.player);
        f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(2);
        views.get(f).synchronize(f.player,f.channel,15,true);f.drain();
    }
    private static void talk(Native950ProductionThirdPassAcceptance.Fixture f,NPC n){
        boolean found=false;for(int dx=-1;dx<=1&&!found;dx++)for(int dy=-1;dy<=1&&!found;dy++){
            if(Math.abs(dx)+Math.abs(dy)!=1||!World.isFloorFree(0,n.getX()+dx,n.getY()+dy,1))continue;
            move(f,n.getX()+dx,n.getY()+dy);found=Native950DruidicRitual.near(f.player,n);
        }
        check(found,"reachable actual quest NPC "+n.getId());
        ByteBuf b=Unpooled.buffer(4);b.writeByte((60+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);f.send(b);inputs++;f.run(4);
        if(n.getId()==454||n.getId()==455)check(f.player.getDialogueManager().hasDialogue(),"encrypted quest NPC opens dialogue "+n.getId());
    }
    private static void offer(Native950ProductionThirdPassAcceptance.Fixture f,NPC kaq){talk(f,kaq);cont(f,1184);choose(f,1);cont(f,1184);choose(f,1);cont(f,1184);}
    private static void cont(Native950ProductionThirdPassAcceptance.Fixture f,int face){
        check(f.player.getNative950Dialogues().interfaceId()==face,"expected current dialogue "+face+" got "+f.player.getNative950Dialogues().interfaceId());
        for(int guard=0;guard<80;guard++){
            boolean more=f.player.getDialogueManager().getDialogue() instanceof Native950DruidicDialogue&&((Native950DruidicDialogue)f.player.getDialogueManager().getDialogue()).hasMoreTranscriptPages();
            int actual=f.player.getNative950Dialogues().interfaceId();check(actual==1184||actual==1191||actual==1186,"transcript page is speech or narration");
            f.response(actual,actual==1186?8:15);inputs++;f.drain();if(!more)return;
        }
        throw new AssertionError("Druidic transcript page did not terminate");
    }
    private static void choose(Native950ProductionThirdPassAcceptance.Fixture f,int row){if(Native950QuestOffer.isOpen(f.player)){f.nativeButton(1500,row==1?410:407,-1,-1);inputs++;f.drain();return;} /* DIALOGUE-UI: the quest accept screen */check(f.player.getNative950Dialogues().interfaceId()==1188,"expected armed option page");f.response(1188,8+5*(row-1));inputs++;f.drain();}
    private static void item(Native950ProductionThirdPassAcceptance.Fixture f,int id){f.button(id,1);inputs++;f.drain();check(f.player.getNative950Dialogues().interfaceId()==1188,"actual item menu opens tool choice");}
    private static void clickObject(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject o,int id){
        ByteBuf b=Unpooled.buffer(10);b.writeByte((34+f.clientCipher.getAsInt())&255);b.writeByte(o.getY()+128);b.writeByte(o.getY()>>>8);b.writeInt(id);b.writeByte(o.getX()>>>8);b.writeByte(o.getX()+128);b.writeByte(0);f.send(b);inputs++;
    }
    /** Independent literal payload decoding after the real transport's ISAAC encryption. */
    private static void wireVarbits(Native950ProductionThirdPassAcceptance.Fixture f){
        f.drain();Native950DruidicRitual.publish(f.player);f.channel.flush();Map<Integer,Integer> values=new HashMap<>();Object message;
        while((message=f.channel.readOutbound())!=null)try{
            check(message instanceof ByteBuf,"encrypted varbit output is bytes");ByteBuf b=(ByteBuf)message;
            while(b.isReadable()){
                int opcode=(b.readUnsignedByte()-f.cipher.getAsInt())&255;
                if(opcode>=128)opcode=((opcode-128)<<8)|((b.readUnsignedByte()-f.cipher.getAsInt())&255);
                ServerPacket kind=null;for(ServerPacket candidate:ServerPacket.values())if(candidate.opcode()==opcode){kind=candidate;break;}
                check(kind!=null,"recognized independently decrypted output opcode");int length=kind.size();if(length==-1)length=b.readUnsignedByte();else if(length==-2)length=b.readUnsignedShort();
                check(length>=0&&length<=b.readableBytes(),"complete independent output frame");int end=b.readerIndex()+length;
                if(kind==ServerPacket.VARBIT_SMALL){check(length==3,"literal small-varbit width3");int value=(b.readUnsignedByte()-128)&255;int id=b.readUnsignedByte()|(b.readUnsignedByte()<<8);values.put(id,value);}
                b.readerIndex(end);varFrames++;
            }
        }finally{io.netty.util.ReferenceCountUtil.release(message);}
        check(values.get(13366)!=null&&values.get(13366)==Native950DruidicRitual.publishedStage(Native950DruidicRitual.stage(f.player),Native950QuestProgress.flags(f.player,33)),"wire publishes exact stage13366");
        check(values.get(13372)!=null&&values.get(13372)==(Native950DruidicRitual.collecting(f.player)?1:0),"wire publishes personal fishing gate13372");
        f.channel.checkException();
    }
    private static boolean destination(Player p,int x,int y){WorldTile target=new WorldTile(x,y,0);return p.matches(target)||p.getNextWorldTile()!=null&&p.getNextWorldTile().matches(target);}
    private static Native950ProductionThirdPassAcceptance.Fixture relog(Native950ProductionThirdPassAcceptance.Fixture old)throws Exception{
        Player p=old.player;int stage=Native950DruidicRitual.stage(p),flags=Native950DruidicRitual.flags(p);
        Native950Save base=Native950Skilling.containers(p).saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane());Native950Save saved=Native950PlayerBinder.capture(p,base,1234);
        byte[] encoded=Native950SaveStore.encode(saved);Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);Native950Save loaded=(Native950Save)decode.invoke(null,encoded,saved.username());
        check(Arrays.equals(saved.inventoryIds(),loaded.inventoryIds())&&Arrays.equals(saved.inventoryAmounts(),loaded.inventoryAmounts()),"real save codec preserves inventory");
        close(old);Native950ProductionThirdPassAcceptance.Fixture next=create();Native950Skilling.containers(next.player).restore(loaded);Native950PlayerBinder.restore(next.player,loaded);move(next,loaded.x(),loaded.y());Native950QuestRegistry.publish(next.player);next.drain();wireVarbits(next);
        check(Native950DruidicRitual.stage(next.player)==stage&&Native950DruidicRitual.flags(next.player)==flags,"fresh player restores exact quest stage/substage");relogs++;return next;
    }
}
