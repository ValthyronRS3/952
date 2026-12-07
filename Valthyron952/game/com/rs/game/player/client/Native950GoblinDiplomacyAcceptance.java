package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.*;
import java.lang.reflect.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Goblin Diplomacy on the paired 950 map: encrypted NPC, object, item-on-item, item-on-NPC, backpack and
 * dialogue inputs from start to reward, varbit 9363 decoded on the wire, complete in-memory save/relog
 * rounds, atomic crate/handover/reward transactions, the private per-player Grubfoot, and strict
 * malformed saved states. Save bytes stay in memory; no listener, account or player file is touched.
 */
public final class Native950GoblinDiplomacyAcceptance {
    private static int checks,inputs,relogs,varFrames;
    private static final int KEY=Native950GoblinDiplomacy.QUEST_KEY,VARBIT=Native950GoblinDiplomacy.QUEST_VARBIT;
    private static final List<NPC> npcs=new ArrayList<>();
    private static final Map<Native950ProductionThirdPassAcceptance.Fixture,Native950NpcView> views=new IdentityHashMap<>();
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950GoblinDiplomacy.verifyCacheBindings();Native950DyeMakers.verifyCacheBindings();
        Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);
        Field frames=Native950ProductionThirdPassAcceptance.class.getDeclaredField("frames");frames.setAccessible(true);
        System.out.println("PASS Goblin Diplomacy: "+checks+" checks, "+inputs+" encrypted inputs, "+(frames.getInt(null)+varFrames)+" decoded frames, "+relogs+" complete in-memory save/relog rounds; actual map crates, Aggie/Wyson dyes, three handovers on varbit 9363, private Grubfoot, saved pending gold bar + 200 Crafting lamp exactly once, strict saved states");
    }
    private static void run()throws Exception{
        Native950ProductionThirdPassAcceptance.Fixture f=null;
        try{
            NPC bentnoze=spawn(4493,2956,3510),wartface=spawn(4494,2957,3510),aggie=spawn(922,3086,3261),wyson=spawn(36,2998,3376);
            WorldObject west=object(16560,2949,3507,0),behind=object(16559,2959,3517,0),ladder=object(16561,2955,3497,2);
            f=create();Player p=f.player;
            check(Native950QuestRegistry.implemented(KEY)&&Native950QuestRegistry.implementation(KEY).key()==KEY,"registry owns catalogue key 6");
            Native950QuestCatalog.Quest q=Native950QuestCatalog.get(KEY);
            check(q.varps.isEmpty()&&q.varbits.size()==1&&q.varbits.get(0)[0]==VARBIT&&q.varbits.get(0)[1]==1&&q.varbits.get(0)[2]==6&&q.points==5,"cache declares varbit 9363 started 1 / completed 6 and 5 quest points");
            check(Native950GoblinDiplomacy.status(p)==0&&Native950QuestRegistry.questPoints(p)==0,"fresh state");
            // Crates are inert before the generals ask for armour.
            approach(f,west);clickObject(f,west);f.run(3);check(f.amount(288)==0&&Native950GoblinDiplomacy.flags(p)==0,"crate gives nothing before the quest starts");
            // Goodbye, red, green and 'Not right now' leave the quest untouched.
            talk(f,bentnoze);cont(f,1184);cont(f,1184);choose(f,3);check(Native950GoblinDiplomacy.stage(p)==0&&!p.getDialogueManager().hasDialogue(),"goodbye ends the argument");
            talk(f,wartface);cont(f,1184);cont(f,1184);choose(f,2);choose(f,1);cont(f,1184);check(Native950GoblinDiplomacy.stage(p)==0&&!p.getDialogueManager().hasDialogue(),"red is rejected");
            talk(f,wartface);cont(f,1184);cont(f,1184);choose(f,2);choose(f,2);cont(f,1184);check(Native950GoblinDiplomacy.stage(p)==0&&!p.getDialogueManager().hasDialogue(),"green is rejected");
            talk(f,bentnoze);cont(f,1184);cont(f,1184);choose(f,2);choose(f,3);cont(f,1184);choose(f,2);check(Native950GoblinDiplomacy.stage(p)==0&&!p.getDialogueManager().hasDialogue(),"'Not right now' does not start");
            q.skills.add(new int[]{Skills.CRAFTING,99});try{check(!Native950QuestRegistry.start(p,KEY)&&Native950GoblinDiplomacy.stage(p)==0,"unmet shared requirement refuses the start");}finally{q.skills.clear();}
            talk(f,bentnoze);cont(f,1184);cont(f,1184);f.response(1188,33);inputs++;f.drain();check(Native950GoblinDiplomacy.stage(p)==0,"unarmed sixth option rejected");f.input.walking();
            talk(f,bentnoze);cont(f,1184);cont(f,1184);choose(f,2);choose(f,3);cont(f,1184);f.input.walking();f.response(1188,8);inputs++;f.drain();check(Native950GoblinDiplomacy.stage(p)==0,"walking invalidates the queued Accept");
            // Accept: the cache's started value reaches the varbit and the wire.
            talk(f,bentnoze);cont(f,1184);cont(f,1184);choose(f,2);choose(f,3);cont(f,1184);choose(f,1);
            check(Native950GoblinDiplomacy.stage(p)==1&&Native950GoblinDiplomacy.flags(p)==0&&p.getVarsManager().getBitValue(VARBIT)==1,"Accept reaches the cache started value 1");cont(f,1184);wire(f,1);
            f=relog(f);p=f.player;check(Native950GoblinDiplomacy.stage(p)==1,"accepted quest survives the save codec");
            // Three once-only crates, the third up the ladder on plane 2; a full backpack and a locking callback refuse atomically.
            approach(f,west);clickObject(f,west);f.run(3);check(f.amount(288)==1&&Native950GoblinDiplomacy.flags(p)==1,"west crate yields one goblin mail");
            clickObject(f,west);f.run(3);check(f.amount(288)==1&&Native950GoblinDiplomacy.flags(p)==1,"west crate is once-only");
            approach(f,behind);clickObject(f,behind);f.run(3);check(f.amount(288)==2&&Native950GoblinDiplomacy.flags(p)==3,"generals' crate yields the second mail");
            f.give(1511,26);approach(f,ladder);clickObject(f,ladder);f.run(3);check(f.amount(288)==2&&Native950GoblinDiplomacy.flags(p)==3,"full backpack refuses the ladder crate atomically");
            check(Native950Skilling.consumeItem(p,1511,26),"clear filler");
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){player.lock();return true;}});clickObject(f,ladder);f.run(3);check(f.amount(288)==2&&Native950GoblinDiplomacy.flags(p)==3,"callback lock cancels the crate");p.unlock();p.getControlerManager().forceStop();
            clickObject(f,ladder);f.run(3);check(f.amount(288)==3&&Native950GoblinDiplomacy.flags(p)==7,"plane-2 ladder crate yields the third mail");
            clickObject(f,ladder);f.run(3);check(f.amount(288)==3,"ladder crate is once-only");
            f=relog(f);p=f.player;check(f.amount(288)==3&&Native950GoblinDiplomacy.flags(p)==7&&p.getPlane()==2,"crate flags and plane survive the codec");
            // Wyson: Talk haggles at 15/one or 20/two; direct Buy requests an amount at 25 per leaf.
            woadMenu(f,wyson);choose(f,3);servicePages(f);check(f.amount(1793)==0&&!p.getDialogueManager().hasDialogue(),"no coins, no leaves");
            f.give(995,25);woadMenu(f,wyson);choose(f,4);servicePages(f);check(f.amount(1793)==2&&f.amount(995)==5,"20 coins buy two woad leaves through haggling");
            woadMenu(f,wyson);choose(f,3);servicePages(f);check(f.amount(1793)==2&&f.amount(995)==5,"15-coin leaf refused with 5 coins");
            npcClick(f,wyson,4);f.run(4);check(Native950DyeMakersDialogue.inputActive(p),"direct Buy woad leaves opens numeric quantity");
            woadCount(f,1);servicePages(f);check(f.amount(1793)==2&&f.amount(995)==5,"direct Buy needs 25 per leaf");
            // Aggie: one dye per visit for its ingredients and 5 coins, through the cache Make-dyes option and through Talk to.
            f.give(1951,3);f.give(1957,2);f.give(995,10);
            approachNpc(f,aggie);npcClick(f,aggie,3);f.run(4);dyePurchase(f,1);check(f.amount(1763)==1&&f.amount(1951)==0&&f.amount(995)==10,"red dye from 3 redberries and 5 coins");
            npcClick(f,aggie,3);f.run(4);dyePurchase(f,2);check(f.amount(1765)==1&&f.amount(1957)==0&&f.amount(995)==5,"yellow dye from 2 onions and 5 coins");
            talk(f,aggie);servicePages(f);choose(f,4);choose(f,2);servicePages(f);dyePurchase(f,3);check(f.amount(1767)==1&&f.amount(1793)==0&&f.amount(995)==0,"blue dye from 2 woad leaves and 5 coins via Talk to");
            npcClick(f,aggie,3);f.run(4);dyePurchase(f,1);check(f.amount(1763)==1&&f.amount(995)==0,"missing ingredients make nothing");
            npcClick(f,aggie,3);f.run(4);choose(f,4);servicePages(f);check(!p.getDialogueManager().hasDialogue(),"declining dyes ends");
            // The existing ordinary dye recipes: orange dye, then the two dyed mails, by real item-on-item inputs.
            f.use(1763,1765);inputs++;f.run(2);check(f.amount(1769)==1&&f.amount(1763)==0&&f.amount(1765)==0,"red + yellow make orange dye");
            f.use(1769,288);inputs++;f.run(2);check(f.amount(286)==1&&f.amount(288)==2&&f.amount(1769)==0,"orange dye on goblin mail");
            f.use(1767,288);inputs++;f.run(2);check(f.amount(287)==1&&f.amount(288)==1&&f.amount(1767)==0,"blue dye on goblin mail");
            f=relog(f);p=f.player;
            // Wrong colours are refused by name and nothing is taken.
            useItemOnNpc(f,288,bentnoze);check(Native950GoblinDiplomacy.stage(p)==1&&f.amount(288)==1&&!p.getDialogueManager().hasDialogue(),"plain mail refused while orange is wanted");
            useItemOnNpc(f,287,wartface);check(Native950GoblinDiplomacy.stage(p)==1&&f.amount(287)==1,"blue mail refused while orange is wanted");
            talk(f,wartface);cont(f,1184);choose(f,1);cont(f,1184);cont(f,1184);check(!p.getDialogueManager().hasDialogue()&&Native950GoblinDiplomacy.stage(p)==1,"hint pages end");
            // Modified mail, a vetoed deletion and a same-id replacement under a callback cannot be handed over.
            Item orange=p.getInventory().getItem(f.slot(286));orange.setCharges(1);talk(f,bentnoze);cont(f,1184);choose(f,2);cont(f,1184);check(Native950GoblinDiplomacy.stage(p)==1&&f.amount(286)==1,"modified orange mail is not ordinary");orange.setCharges(0);
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){return false;}});useItemOnNpc(f,286,bentnoze);check(Native950GoblinDiplomacy.stage(p)==1&&f.amount(286)==1,"controller veto keeps the orange mail");p.getControlerManager().forceStop();
            final int orangeSlot=f.slot(286);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){player.getInventory().items.set(orangeSlot,new Item(286));return true;}});useItemOnNpc(f,286,bentnoze);check(Native950GoblinDiplomacy.stage(p)==1&&f.amount(286)==1,"same-id replacement during the callback cancels the handover");p.getControlerManager().forceStop();
            // Orange through the dialogue: stage 2, Grubfoot appears in orange, private to the owner.
            talk(f,bentnoze);cont(f,1184);choose(f,2);check(Native950GoblinDiplomacy.stage(p)==2&&Native950GoblinDiplomacy.flags(p)==7&&f.amount(286)==0&&p.getVarsManager().getBitValue(VARBIT)==2,"orange handover reaches stage 2");
            NPC grub=Native950GoblinDiplomacy.grubfoot(p);check(grub!=null&&grub.getId()==4497&&World.containsNPC(grub)&&Native950QuestNpcs.visible(p,grub),"private orange Grubfoot summoned");
            Player other=Player.createNative950("goblin-outsider",new WorldTile(2955,3511,0),new io.netty.channel.embedded.EmbeddedChannel());check(!Native950QuestNpcs.visible(other,grub),"Grubfoot is invisible to other players");other.getRealChannel().close();
            cont(f,1184);cont(f,1186);cont(f,1184);check(!p.getDialogueManager().hasDialogue(),"changing-room narration ends");wire(f,2);
            talk(f,grub);cont(f,1184);check(!p.getDialogueManager().hasDialogue(),"orange Grubfoot has his line");
            f=relog(f);p=f.player;check(Native950GoblinDiplomacy.stage(p)==2&&Native950GoblinDiplomacy.flags(p)==7&&Native950GoblinDiplomacy.grubfoot(p)==null&&!World.containsNPC(grub),"stage 2 survives the codec; the private Grubfoot does not survive logout");
            // Blue by item-on-general: stage 3, Grubfoot re-dressed.
            useItemOnNpc(f,287,wartface);check(Native950GoblinDiplomacy.stage(p)==3&&f.amount(287)==0&&p.getVarsManager().getBitValue(VARBIT)==3,"blue handover by item-on-general reaches stage 3");
            grub=Native950GoblinDiplomacy.grubfoot(p);check(grub!=null&&grub.getId()==4498,"Grubfoot re-dressed in blue");
            cont(f,1184);cont(f,1186);cont(f,1184);check(!p.getDialogueManager().hasDialogue(),"blue narration ends");wire(f,3);
            talk(f,grub);cont(f,1184);check(!p.getDialogueManager().hasDialogue(),"blue Grubfoot has his line");
            // Brown with a full backpack: the quest completes, 5 QP once, both rewards stay pending, the native scroll opens.
            f.give(1511,27);int qp=Native950QuestRegistry.questPoints(p);useItemOnNpc(f,288,wartface);
            check(Native950GoblinDiplomacy.stage(p)==6&&Native950GoblinDiplomacy.flags(p)==7&&f.amount(288)==0&&f.amount(2357)==0&&f.amount(41353)==0&&Native950QuestRegistry.questPoints(p)==qp+5,"full backpack completion keeps both rewards pending and awards 5 QP once");
            check(!Native950GoblinDiplomacy.rewarded(p)&&p.getVarsManager().getBitValue(VARBIT)==6&&Native950GoblinDiplomacy.status(p)==2,"varbit reaches the cache completed value 6");
            grub=Native950GoblinDiplomacy.grubfoot(p);check(grub!=null&&grub.getId()==4496,"Grubfoot back in brown");
            cont(f,1184);cont(f,1186);cont(f,1184);cont(f,1184);check(!p.getDialogueManager().hasDialogue()&&Native950QuestCompletion.isOpen(p),"completion scroll opens after the narration");
            f.nativeButton(859,44,-1,-1);inputs++;f.drain();check(!Native950QuestCompletion.isOpen(p),"Continue closes the scroll");wire(f,6);
            approach(f,west);clickObject(f,west);f.run(3);check(f.amount(288)==0,"emptied crates stay empty after completion");
            f=relog(f);p=f.player;check(Native950GoblinDiplomacy.stage(p)==6&&Native950GoblinDiplomacy.flags(p)==7&&Native950QuestRegistry.questPoints(p)==qp+5,"pending reward and quest points survive the codec");
            // The pending pair needs two spaces at once; callback mutation refuses the whole plan; then exactly once.
            talk(f,wartface);cont(f,1184);choose(f,1);cont(f,1184);check(Native950GoblinDiplomacy.flags(p)==7&&f.amount(2357)==0&&f.amount(41353)==0&&!p.getDialogueManager().hasDialogue(),"pending claim needs two spaces");
            f.clear();
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){check(!Native950GoblinDiplomacy.claimRewards(player,null),"reentrant reward claim refused");if(id==41353)player.getInventory().items.set(0,new Item(1511));return true;}});
            talk(f,wartface);cont(f,1184);choose(f,1);cont(f,1184);check(Native950GoblinDiplomacy.flags(p)==7&&f.amount(2357)==0&&f.amount(41353)==0&&f.amount(1511)==1,"callback inventory mutation refuses the whole reward");p.getControlerManager().forceStop();f.clear();
            talk(f,bentnoze);cont(f,1184);choose(f,1);cont(f,1184);check(Native950GoblinDiplomacy.flags(p)==15&&Native950GoblinDiplomacy.rewarded(p)&&f.amount(2357)==1&&f.amount(41353)==1,"pending gold bar and lamp claimed exactly once");
            f=relog(f);p=f.player;
            talk(f,bentnoze);cont(f,1184);check(!p.getDialogueManager().hasDialogue()&&!Native950GoblinDiplomacy.claimRewards(p,bentnoze)&&f.amount(2357)==1&&f.amount(41353)==1,"paid rewards cannot replay");
            // The quest's own lamp: fixed 200 Crafting XP, once, only for an ordinary lamp with XP unlocked.
            double crafting=f.xp(Skills.CRAFTING);Item lamp=p.getInventory().getItem(f.slot(41353));lamp.setCharges(1);f.button(41353,1);inputs++;f.run(2);check(f.amount(41353)==1&&f.xp(Skills.CRAFTING)==crafting,"modified lamp refused");lamp.setCharges(0);
            p.setXpLocked(true);f.button(41353,1);inputs++;f.run(2);check(f.amount(41353)==1&&f.xp(Skills.CRAFTING)==crafting,"XP lock keeps the lamp");p.setXpLocked(false);
            final int lampSlot=f.slot(41353);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){player.getInventory().items.set(lampSlot,new Item(41353));return true;}});f.button(41353,1);inputs++;f.run(2);check(f.amount(41353)==1&&f.xp(Skills.CRAFTING)==crafting,"same-id lamp replacement cancels the rub");p.getControlerManager().forceStop();
            f.button(41353,1);inputs++;f.run(2);check(f.amount(41353)==0&&f.xp(Skills.CRAFTING)==crafting+200,"Rub grants exactly 200 Crafting XP once");
            f=relog(f);p=f.player;check(f.xp(Skills.CRAFTING)==crafting+200&&Native950QuestRegistry.questPoints(p)==qp+5&&Native950GoblinDiplomacy.status(p)==2,"XP and quest points persist");
            // Every legal saved row round-trips exactly.
            for(int[] row:new int[][]{{1,0},{1,7},{2,3},{3,7},{6,7},{6,15}}){Native950QuestProgress.set(p,KEY,row[0],row[1]);f=relog(f);p=f.player;check(Native950GoblinDiplomacy.stage(p)==row[0]&&Native950GoblinDiplomacy.flags(p)==row[1],"saved legal row "+row[0]+"/"+row[1]);}
            // Strict saved states: never complete, published as started, no sub-state, no scene, no crate, no reward, preserved.
            for(int[] row:new int[][]{{4,0},{5,0},{7,0},{9,0},{175,0},{1,8},{3,255},{6,16},{6,255}}){
                String label="malformed row "+row[0]+"/"+row[1];Native950QuestProgress.set(p,KEY,row[0],row[1]);Native950GoblinDiplomacy.publish(p);f.drain();
                check(Native950GoblinDiplomacy.status(p)==1&&Native950QuestRegistry.status(p,KEY)==1&&p.getVarsManager().getBitValue(VARBIT)==1&&Native950GoblinDiplomacy.flags(p)==0&&!Native950GoblinDiplomacy.rewarded(p),label+" reports in progress, publishes the started value and exposes no sub-state");
                check(!Native950QuestRegistry.start(p,KEY)&&Native950QuestProgress.stage(p,KEY)==row[0]&&Native950QuestProgress.flags(p,KEY)==row[1]&&Native950QuestRegistry.questPoints(p)==0,label+" cannot be restarted, awards no points and is preserved");
                talk(f,bentnoze);cont(f,1184);check(!p.getDialogueManager().hasDialogue()&&Native950GoblinDiplomacy.grubfoot(p)==null,label+" generals end without a scene");
                approach(f,west);clickObject(f,west);f.run(3);check(f.amount(288)==0,label+" crates give nothing");
                check(!Native950GoblinDiplomacy.claimRewards(p,null)&&Native950GoblinDiplomacy.deliver(p,bentnoze,0)==0,label+" reward and delivery refuse");
                check(Native950QuestRegistry.implementation(KEY).journal(p).get(0).startsWith("This saved quest state is not supported"),label+" journal names the unsupported state");
                f=relog(f);p=f.player;check(Native950QuestProgress.stage(p,KEY)==row[0]&&Native950QuestProgress.flags(p,KEY)==row[1]&&Native950GoblinDiplomacy.status(p)==1,label+" survives the codec unchanged and still never completes");
            }
            Native950QuestProgress.set(p,KEY,0,3);Native950GoblinDiplomacy.publish(p);check(Native950GoblinDiplomacy.status(p)==0&&p.getVarsManager().getBitValue(VARBIT)==0&&!Native950QuestRegistry.start(p,KEY)&&Native950QuestProgress.flags(p,KEY)==3,"zero stage with stray flags is not started, cannot start and is preserved");
            // Authored population saturation skips the scene without disconnecting; the dialogue still runs.
            f.clear();Native950QuestProgress.set(p,KEY,2,7);Native950GoblinDiplomacy.publish(p);
            Field authoredField=Native950World.class.getDeclaredField("authoredNpcs");authoredField.setAccessible(true);@SuppressWarnings("unchecked") Set<NPC> authored=(Set<NPC>)authoredField.get(Native950World.getInstance());final Set<NPC> originalAuthored=new HashSet<>(authored);
            Field capField=Native950World.class.getDeclaredField("MAX_AUTHORED_NPCS");capField.setAccessible(true);final int cap=capField.getInt(null);
            try{while(authored.size()<cap)authored.add(NPC.createNative950Diagnostic(4493,new WorldTile(bentnoze)));talk(f,bentnoze);check(Native950GoblinDiplomacy.grubfoot(p)==null&&f.channel.isActive(),"saturated population skips Grubfoot without disconnect");cont(f,1184);choose(f,3);}
            finally{authored.retainAll(originalAuthored);}
            // A private Grubfoot retires when its owner walks away.
            talk(f,bentnoze);grub=Native950GoblinDiplomacy.grubfoot(p);check(grub!=null&&World.containsNPC(grub),"Grubfoot summoned again once capacity returns");cont(f,1184);choose(f,3);
            move(f,2956,3540,0);for(int i=0;i<3;i++)Native950QuestNpcs.worldTick();check(Native950GoblinDiplomacy.grubfoot(p)==null&&!World.containsNPC(grub),"Grubfoot retires when the owner leaves");
        }finally{if(f!=null)close(f);for(NPC n:npcs){Native950World.getInstance().removeAuthoredNpc(n);if(World.containsNPC(n))World.removeNative950Npc(n);}npcs.clear();Native950QuestNpcs.worldTick();}
    }
    private static NPC spawn(int id,int x,int y){WorldTile t=new WorldTile(x,y,0);World.getRegion(t.getRegionId(),true);check(World.canMoveNPC(t,1),"authored NPC floor "+id);NPC n=NPC.createNative950(id,t,1);World.addNative950Npc(n);World.updateEntityRegion(n);npcs.add(n);return n;}
    private static WorldObject object(int id,int x,int y,int plane){WorldTile t=new WorldTile(x,y,plane);World.getRegion(t.getRegionId(),true);WorldObject o=World.getObjectWithSlot(t,2);check(o!=null&&o.getId()==id,"current map object "+id);return o;}
    private static Native950ProductionThirdPassAcceptance.Fixture create()throws Exception{
        Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture();Native950NpcView view=new Native950NpcView(null,null);
        Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);views.put(f,view);return f;
    }
    private static void close(Native950ProductionThirdPassAcceptance.Fixture f){Native950NpcView v=views.remove(f);if(v!=null)v.close();f.close();}
    private static void move(Native950ProductionThirdPassAcceptance.Fixture f,int x,int y,int plane){
        f.input.walking();f.player.resetWalkSteps();f.player.unlock();f.player.setNextWorldTile(null);f.player.setLocation(new WorldTile(x,y,plane));World.updateEntityRegion(f.player);
        f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(2);sync(f);
    }
    private static void sync(Native950ProductionThirdPassAcceptance.Fixture f){views.get(f).synchronize(f.player,f.channel,15,true);f.drain();}
    private static boolean near(Player p,NPC n){return Native950GoblinDiplomacy.near(p,n)||Native950DyeMakers.near(p,n);}
    private static void approachNpc(Native950ProductionThirdPassAcceptance.Fixture f,NPC n){
        boolean found=false;for(int dx=-1;dx<=1&&!found;dx++)for(int dy=-1;dy<=1&&!found;dy++){
            if(Math.abs(dx)+Math.abs(dy)!=1||!World.isFloorFree(n.getPlane(),n.getX()+dx,n.getY()+dy,1))continue;
            move(f,n.getX()+dx,n.getY()+dy,n.getPlane());found=near(f.player,n);
        }check(found,"reachable current NPC "+n.getId());
    }
    private static void npcClick(Native950ProductionThirdPassAcceptance.Fixture f,NPC n,int option){int[] codes={60,92,27,107};ByteBuf b=Unpooled.buffer(4);b.writeByte((codes[option-1]+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);f.send(b);inputs++;}
    private static void talk(Native950ProductionThirdPassAcceptance.Fixture f,NPC n){approachNpc(f,n);npcClick(f,n,1);f.run(4);check(f.player.getDialogueManager().hasDialogue(),"encrypted Talk to opens an owned dialogue "+n.getId());}
    private static void cont(Native950ProductionThirdPassAcceptance.Fixture f,int face){
        check(f.player.getNative950Dialogues().interfaceId()==face,"expected dialogue "+face+" got "+f.player.getNative950Dialogues().interfaceId());
        for(int guard=0;guard<40;guard++){
            boolean more=f.player.getDialogueManager().getDialogue() instanceof Native950GoblinDiplomacyDialogue&&((Native950GoblinDiplomacyDialogue)f.player.getDialogueManager().getDialogue()).hasMoreTranscriptPages();
            int actual=f.player.getNative950Dialogues().interfaceId();check(actual==1184||actual==1191||actual==1186,"transcript page is NPC/player speech or narration");
            f.response(actual,actual==1186?8:15);inputs++;f.drain();if(!more)return;
        }
        throw new AssertionError("Goblin transcript page did not terminate");
    }
    private static void choose(Native950ProductionThirdPassAcceptance.Fixture f,int row){if(Native950QuestOffer.isOpen(f.player)){f.nativeButton(1500,row==1?410:407,-1,-1);inputs++;f.drain();return;} /* DIALOGUE-UI: the quest accept screen */check(f.player.getNative950Dialogues().interfaceId()==1188,"expected owned options, got "+f.player.getNative950Dialogues().interfaceId());f.response(1188,8+5*(row-1));inputs++;f.drain();}
    private static void servicePages(Native950ProductionThirdPassAcceptance.Fixture f){for(int limit=0;limit<20;limit++){int face=f.player.getNative950Dialogues().interfaceId();if(face==-1||face==1188)return;check(face==1184||face==1191||face==1186,"service speech/narration surface");cont(f,face);}throw new AssertionError("Service dialogue did not reach menu/end");}
    private static void woadMenu(Native950ProductionThirdPassAcceptance.Fixture f,NPC wyson){talk(f,wyson);servicePages(f);choose(f,1);servicePages(f);}
    private static void dyePurchase(Native950ProductionThirdPassAcceptance.Fixture f,int colour){choose(f,colour);servicePages(f);choose(f,1);servicePages(f);}
    private static void woadCount(Native950ProductionThirdPassAcceptance.Fixture f,long amount){ByteBuf b=Unpooled.buffer(9);b.writeByte((120+f.clientCipher.getAsInt())&255);b.writeLong(amount);f.send(b);inputs++;f.drain();}
    private static void approach(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject o){for(int dx=-2;dx<=o.getDefinitions().sizeX+2;dx++)for(int dy=-2;dy<=o.getDefinitions().sizeY+2;dy++){if(!World.isFloorFree(o.getPlane(),o.getX()+dx,o.getY()+dy,1))continue;move(f,o.getX()+dx,o.getY()+dy,o.getPlane());if(Native950Mining.inReach(f.player,o))return;}throw new AssertionError("No approach for "+o);}
    private static void clickObject(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject o){ByteBuf b=Unpooled.buffer(10);b.writeByte((34+f.clientCipher.getAsInt())&255);b.writeByte(o.getY()+128);b.writeByte(o.getY()>>>8);b.writeInt(o.getId());b.writeByte(o.getX()>>>8);b.writeByte(o.getX()+128);b.writeByte(0);f.send(b);inputs++;}
    /** Client opcode 19 (12 bytes): NPC index BE, item LE24, negated modifier, slot LE, backpack hash BE32. */
    private static void useItemOnNpc(Native950ProductionThirdPassAcceptance.Fixture f,int id,NPC n){
        approachNpc(f,n);int slot=f.slot(id),hash=(1473<<16)|5;ByteBuf b=Unpooled.buffer(13);b.writeByte((19+f.clientCipher.getAsInt())&255);
        b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex());b.writeByte(id);b.writeByte(id>>>8);b.writeByte(id>>>16);b.writeByte(0);b.writeByte(slot);b.writeByte(slot>>>8);b.writeInt(hash);f.send(b);inputs++;f.run(4);
    }
    /** Independent literal payload decoding after the real transport's ISAAC encryption. */
    private static void wire(Native950ProductionThirdPassAcceptance.Fixture f,int expected){
        f.drain();Native950GoblinDiplomacy.publish(f.player);f.channel.flush();Map<Integer,Integer> values=new HashMap<>();Object message;
        while((message=f.channel.readOutbound())!=null)try{
            check(message instanceof ByteBuf,"encrypted varbit output is bytes");ByteBuf b=(ByteBuf)message;
            while(b.isReadable()){
                int opcode=(b.readUnsignedByte()-f.cipher.getAsInt())&255;
                if(opcode>=128)opcode=((opcode-128)<<8)|((b.readUnsignedByte()-f.cipher.getAsInt())&255);
                ServerPacket kind=null;for(ServerPacket candidate:ServerPacket.values())if(candidate.opcode()==opcode){kind=candidate;break;}
                check(kind!=null,"recognized independently decrypted output opcode");int length=kind.size();if(length==-1)length=b.readUnsignedByte();else if(length==-2)length=b.readUnsignedShort();
                check(length>=0&&length<=b.readableBytes(),"complete independent output frame");int end=b.readerIndex()+length;
                if(kind==ServerPacket.VARBIT_SMALL){check(length==3,"literal small-varbit width 3");int value=(b.readUnsignedByte()-128)&255;int id=b.readUnsignedByte()|(b.readUnsignedByte()<<8);values.put(id,value);}
                b.readerIndex(end);varFrames++;
            }
        }finally{io.netty.util.ReferenceCountUtil.release(message);}
        check(values.get(VARBIT)!=null&&values.get(VARBIT)==expected,"wire publishes varbit 9363 = "+expected+", got "+values.get(VARBIT));
        f.channel.checkException();
    }
    private static Native950ProductionThirdPassAcceptance.Fixture relog(Native950ProductionThirdPassAcceptance.Fixture old)throws Exception{
        Player p=old.player;int stage=Native950QuestProgress.stage(p,KEY),flags=Native950QuestProgress.flags(p,KEY);
        Native950Save base=Native950Skilling.containers(p).saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane());Native950Save saved=Native950PlayerBinder.capture(p,base,1234);
        byte[] encoded=Native950SaveStore.encode(saved);Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);Native950Save loaded=(Native950Save)decode.invoke(null,encoded,saved.username());
        check(Arrays.equals(saved.inventoryIds(),loaded.inventoryIds())&&Arrays.equals(saved.inventoryAmounts(),loaded.inventoryAmounts()),"real save codec preserves inventory");
        close(old);Native950ProductionThirdPassAcceptance.Fixture next=create();Native950Skilling.containers(next.player).restore(loaded);Native950PlayerBinder.restore(next.player,loaded);move(next,loaded.x(),loaded.y(),loaded.plane());Native950QuestRegistry.publish(next.player);next.drain();
        check(Native950QuestProgress.stage(next.player,KEY)==stage&&Native950QuestProgress.flags(next.player,KEY)==flags,"fresh player restores the exact quest stage/flags");
        wire(next,Native950GoblinDiplomacy.publishedStage(stage,flags));relogs++;return next;
    }
}
