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
 * Vampyre Slayer on the paired 950 map: encrypted NPC, object, Attack, backpack and dialogue inputs from
 * Morgan to the lamp, varbit 9655 decoded on the wire, complete in-memory save/relog rounds, the private
 * Count Draynor credited through the native combat death chain (staked only with an ordinary stake and
 * stake hammer), saved pending lamp, exactly-once reward, and strict malformed saved states.
 */
public final class Native950VampyreSlayerAcceptance {
    private static int checks,inputs,relogs,varFrames;
    private static final int KEY=Native950VampyreSlayer.QUEST_KEY,VARBIT=Native950VampyreSlayer.QUEST_VARBIT;
    private static final List<NPC> npcs=new ArrayList<>();
    private static final Map<Native950ProductionThirdPassAcceptance.Fixture,Native950NpcView> views=new IdentityHashMap<>();
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950VampyreSlayer.verifyCacheBindings();
        Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);
        Field frames=Native950ProductionThirdPassAcceptance.class.getDeclaredField("frames");frames.setAccessible(true);
        System.out.println("PASS Vampyre Slayer: "+checks+" checks, "+inputs+" encrypted inputs, "+(frames.getInt(null)+varFrames)+" decoded frames, "+relogs+" complete in-memory save/relog rounds; Morgan/Harlow/bartender, garlic drawers, private Count Draynor staked through the native death chain on varbit 9655, saved pending 4,825 combat lamp with level-10 skill choice, strict saved states");
    }
    private static void run()throws Exception{
        Native950ProductionThirdPassAcceptance.Fixture f=null;
        Native950MeleeCombat combat=Native950World.getInstance().nativeCombat();
        try{
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
            // The bartender's spawn-file and wiki tile 3226,3399 is a counter tile the paired 950 collision marks solid; he is
            // placed exactly as the spawn file places him and is reached only from the two counter-side tiles 3226,3398/3226,3400
            // (approachNpc below finds whichever is free), see the report.
            NPC morgan=spawn(755,3100,3268),bartender=spawnAsFile(733,3226,3399);
            WorldTile harlowTile=Native950VampyreSlayer.HARLOW_TILE;World.getRegion(harlowTile.getRegionId(),true);
            check(Native950VampyreSlayer.populateRegion(harlowTile.getRegionId())==1,"authored Dr Harlow placed in the Blue Moon Inn");check(Native950VampyreSlayer.populateRegion(harlowTile.getRegionId())==0,"idempotent population");
            NPC harlow=npc(756);WorldObject drawers=object(46250,3096,3270,1),coffin=object(158,3080,9785,0);
            f=create();Player p=f.player;
            check(Native950QuestRegistry.implemented(KEY)&&Native950QuestRegistry.implementation(KEY).key()==KEY,"registry owns catalogue key 16");
            Native950QuestCatalog.Quest q=Native950QuestCatalog.get(KEY);
            check(q.varps.isEmpty()&&q.varbits.size()==1&&q.varbits.get(0)[0]==VARBIT&&q.varbits.get(0)[1]==1&&q.varbits.get(0)[2]==3&&q.points==3,"cache declares varbit 9655 started 1 / completed 3 and 3 quest points");
            check(Native950VampyreSlayer.status(p)==0&&Native950QuestRegistry.questPoints(p)==0,"fresh state");
            // Scenery is inert before the quest starts.
            approach(f,coffin);clickObject(f,coffin);f.run(3);check(Native950VampyreSlayer.count(p)==null&&Native950VampyreSlayer.stage(p)==0,"sealed coffin before the start");
            approach(f,drawers);clickObject(f,drawers);f.run(3);check(f.amount(1550)==0,"drawers hold nothing before the start");
            // Goodbye and 'Not right now' leave the quest untouched; the shared requirement gate and stale replies hold.
            talk(f,morgan);cont(f,1184);choose(f,3);check(Native950VampyreSlayer.stage(p)==0&&!p.getDialogueManager().hasDialogue(),"goodbye ends");
            talk(f,morgan);cont(f,1184);choose(f,1);cont(f,1191);choose(f,2);cont(f,1191);check(Native950VampyreSlayer.stage(p)==0&&!p.getDialogueManager().hasDialogue(),"'Not right now' does not start");
            q.skills.add(new int[]{Skills.ATTACK,99});try{check(!Native950QuestRegistry.start(p,KEY)&&Native950VampyreSlayer.stage(p)==0,"unmet shared requirement refuses the start");}finally{q.skills.clear();}
            talk(f,morgan);cont(f,1184);f.response(1188,33);inputs++;f.drain();check(Native950VampyreSlayer.stage(p)==0,"unarmed sixth option rejected");f.input.walking();
            talk(f,morgan);cont(f,1184);choose(f,2);cont(f,1191);f.input.walking();f.response(1188,8);inputs++;f.drain();check(Native950VampyreSlayer.stage(p)==0,"walking invalidates the queued Accept");
            // Accept.
            talk(f,morgan);cont(f,1184);choose(f,2);cont(f,1191);choose(f,1);
            check(Native950VampyreSlayer.stage(p)==1&&Native950VampyreSlayer.flags(p)==0&&p.getVarsManager().getBitValue(VARBIT)==1,"Accept reaches the cache started value 1");cont(f,1191);wire(f,1);
            f=relog(f);p=f.player;
            // Garlic from Morgan's upstairs drawers: once while owned anywhere, recoverable when lost.
            approach(f,drawers);clickObject(f,drawers);f.run(3);check(f.amount(1550)==1,"garlic from the drawers");
            clickObject(f,drawers);f.run(3);check(f.amount(1550)==1,"no second garlic while one is carried");
            Item[][] oldBank=p.getBank().bankTabs;p.getBank().bankTabs=new Item[][]{{new Item(1550)}};check(Native950Skilling.consumeItem(p,1550,1),"stow garlic");clickObject(f,drawers);f.run(3);check(f.amount(1550)==0,"banked garlic blocks a duplicate");p.getBank().bankTabs=oldBank;
            clickObject(f,drawers);f.run(3);check(f.amount(1550)==1,"lost garlic is recoverable");
            talk(f,morgan);cont(f,1184);choose(f,2);cont(f,1191);check(!p.getDialogueManager().hasDialogue()&&Native950VampyreSlayer.stage(p)==1,"Morgan's directions end");
            // Dr Harlow wants a beer first; the bartender sells one for 2 coins.
            talk(f,harlow);cont(f,1184);choose(f,1);cont(f,1191);check(!Native950VampyreSlayer.askedBeer(p),"refusing Harlow's opening request does not mark the beer briefing complete");
            talk(f,harlow);cont(f,1184);choose(f,3);cont(f,1191);cont(f,1184);check(Native950VampyreSlayer.askedBeer(p),"Harlow records the beer request after explaining it");
            talk(f,harlow);cont(f,1184);choose(f,1);cont(f,1191);check(Native950VampyreSlayer.stage(p)==1&&Native950VampyreSlayer.flags(p)==1&&!p.getDialogueManager().hasDialogue(),"no beer, no teaching");
            check(Native950VampyreSlayer.journal(p).get(0).contains("beer"),"journal names the beer");
            talk(f,bartender);cont(f,1184);choose(f,1);cont(f,1184);check(f.amount(1917)==0,"no coins, no beer");
            f.give(995,2);talk(f,bartender);cont(f,1184);choose(f,1);cont(f,1184);check(f.amount(1917)==1&&f.amount(995)==0,"a beer for exactly 2 coins");
            f=relog(f);p=f.player;
            // The beer buys the stake and stake hammer in one step; a full backpack or a vetoed add refuses atomically.
            f.give(1511,26);talk(f,harlow);cont(f,1184);choose(f,1);cont(f,1184);check(Native950VampyreSlayer.stage(p)==1&&f.amount(1917)==1&&f.amount(1549)==0&&f.amount(15417)==0,"no room for both keeps the beer");
            check(Native950Skilling.consumeItem(p,1511,26),"clear filler");
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return id!=15417;}});talk(f,harlow);cont(f,1184);choose(f,1);cont(f,1184);check(Native950VampyreSlayer.stage(p)==1&&f.amount(1917)==1&&f.amount(1549)==0,"vetoed hammer refuses the whole exchange");p.getControlerManager().forceStop();
            talk(f,harlow);cont(f,1184);choose(f,1);cont(f,1186);check(Native950VampyreSlayer.stage(p)==2&&Native950VampyreSlayer.flags(p)==0&&f.amount(1917)==0&&f.amount(1549)==1&&f.amount(15417)==1&&!p.getDialogueManager().hasDialogue(),"beer exchanged for stake and stake hammer, stage 2");wire(f,2);
            // Replacements before the count is slain never duplicate.
            talk(f,harlow);cont(f,1184);check(f.amount(1549)==1&&f.amount(15417)==1,"nothing duplicated while both are held");
            check(Native950Skilling.consumeItem(p,1549,1),"lose the stake");talk(f,harlow);cont(f,1184);check(f.amount(1549)==1,"lost stake replaced");
            oldBank=p.getBank().bankTabs;p.getBank().bankTabs=new Item[][]{{new Item(15417)}};check(Native950Skilling.consumeItem(p,15417,1),"bank the hammer");talk(f,harlow);cont(f,1184);check(f.amount(15417)==0,"banked hammer is not duplicated");p.getBank().bankTabs=oldBank;
            talk(f,harlow);cont(f,1184);check(f.amount(15417)==1,"lost hammer replaced");
            talk(f,morgan);cont(f,1184);check(!p.getDialogueManager().hasDialogue(),"Morgan's complete-equipment report uses the prepared-for-battle branch");
            f=relog(f);p=f.player;check(Native950VampyreSlayer.stage(p)==2&&f.amount(1549)==1&&f.amount(15417)==1&&f.amount(1550)==1,"stage 2 and quest items survive the codec");
            // The coffin raises a private count on a quest-only profile; without a stake his death is not a kill.
            f.level(Skills.ATTACK,99);f.level(Skills.STRENGTH,99);f.level(Skills.DEFENCE,99);f.level(Skills.HITPOINTS,99);p.setHitpoints(p.getMaxHitpoints());
            check(Native950Skilling.consumeItem(p,1549,1),"fight first without a stake");
            combat.attach(p);approach(f,coffin);clickObject(f,coffin);f.run(3);
            NPC count=Native950VampyreSlayer.count(p);check(count!=null&&World.containsNPC(count)&&combat.supports(count)&&Native950QuestNpcs.visible(p,count)&&count.getId()==9357,"opening the coffin raises a private Count Draynor on a quest combat profile");
            Player other=Player.createNative950("manor-outsider",new WorldTile(3081,9782,0),new io.netty.channel.embedded.EmbeddedChannel());check(!Native950QuestNpcs.visible(other,count),"the count is invisible to other players");other.getRealChannel().close();
            Native950NpcCombatProfile profile=Native950VampyreSlayer.countProfile();
            check(profile.hp==200&&profile.attackLevel==20&&profile.defenceLevel==20&&profile.maxHit==30&&profile.attackSpeed==6&&profile.combatLevel==28&&profile.cacheAccuracy==316&&profile.cacheArmour==316,"wiki 2,000 LP / attack 20 / defence 20 with cache melee ratings 316/316, max hit 300, speed 6");
            approach(f,coffin);clickObject(f,coffin);f.run(3);check(Native950VampyreSlayer.count(p)==count,"a second Open reuses the live count");
            fight(f,combat,count);check(count.isDead()&&Native950VampyreSlayer.stage(p)==2&&Native950VampyreSlayer.flags(p)==0&&f.amount(15417)==1,"without a stake the count's death is not a kill");
            for(int i=0;i<8;i++)Native950QuestNpcs.worldTick();check(!World.containsNPC(count)&&Native950VampyreSlayer.count(p)==null,"the dead count retires after its linger");
            // Replacement stake, then the real kill: the stake is consumed, the hammer stays, the count is slain.
            talk(f,harlow);cont(f,1184);check(f.amount(1549)==1,"Harlow replaces the stake after the failed attempt");
            approach(f,coffin);clickObject(f,coffin);f.run(3);count=Native950VampyreSlayer.count(p);check(count!=null&&World.containsNPC(count)&&combat.supports(count),"the count rises again");
            fight(f,combat,count);check(count.isDead()&&Native950VampyreSlayer.stage(p)==2&&Native950VampyreSlayer.slain(p)&&f.amount(1549)==0&&f.amount(15417)==1,"staked kill consumes the stake, keeps the hammer and marks the count slain");
            for(int i=0;i<8;i++)Native950QuestNpcs.worldTick();approach(f,coffin);clickObject(f,coffin);f.run(3);check(Native950VampyreSlayer.count(p)==null,"the coffin is empty after the kill");
            talk(f,harlow);cont(f,1184);check(!p.getDialogueManager().hasDialogue()&&f.amount(1549)==0,"Harlow does not replace a stake after the kill");
            combat.detach(p);wire(f,2);
            f=relog(f);p=f.player;check(Native950VampyreSlayer.slain(p),"the slain flag survives the codec");
            // Morgan completes: 3 QP once, the lamp stays pending with a full backpack, the native scroll opens.
            f.give(1511,26);int qp=Native950QuestRegistry.questPoints(p);
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){check(!Native950VampyreSlayer.claimRewards(player,null),"reentrant lamp claim refused");return true;}});
            talk(f,morgan);cont(f,1191);cont(f,1184);p.getControlerManager().forceStop();
            check(Native950VampyreSlayer.stage(p)==3&&Native950VampyreSlayer.flags(p)==0&&f.amount(41374)==0&&Native950QuestRegistry.questPoints(p)==qp+3&&p.getVarsManager().getBitValue(VARBIT)==3&&Native950QuestCompletion.isOpen(p),"completion with a full backpack keeps the lamp pending, awards 3 QP once and opens the scroll");
            f.nativeButton(859,44,-1,-1);inputs++;f.drain();check(!Native950QuestCompletion.isOpen(p),"Continue closes the scroll");wire(f,3);
            f=relog(f);p=f.player;check(Native950VampyreSlayer.stage(p)==3&&Native950VampyreSlayer.flags(p)==0&&Native950QuestRegistry.questPoints(p)==qp+3,"pending lamp survives the codec");
            talk(f,morgan);cont(f,1184);choose(f,1);cont(f,1184);check(Native950VampyreSlayer.flags(p)==0&&f.amount(41374)==0&&!p.getDialogueManager().hasDialogue(),"pending lamp still needs a space");
            f.clear();talk(f,morgan);cont(f,1184);choose(f,1);cont(f,1184);check(Native950VampyreSlayer.rewarded(p)&&f.amount(41374)==1,"pending lamp claimed exactly once");
            f=relog(f);p=f.player;talk(f,morgan);cont(f,1184);check(!p.getDialogueManager().hasDialogue()&&!Native950VampyreSlayer.claimRewards(p,morgan)&&f.amount(41374)==1,"paid lamp cannot replay");
            // The lamp: skill choice with a level-10 gate, ordinary instance only, XP unlocked, exactly 4,825 once.
            double attack=f.xp(Skills.ATTACK),necromancy=f.xp(Skills.NECROMANCY);
            // DIALOGUE-UI: the lamp opens the retail lamp skill screen (1263) limited to its seven combat skills.
            f.button(41374,1);inputs++;f.run(2);check(Native950DndSkillChoice.isOpen(p)&&p.getNative950Dialogues().interfaceId()!=1188,"Rub opens the lamp skill screen");
            skill(f,Skills.NECROMANCY);check(f.amount(41374)==1&&f.xp(Skills.NECROMANCY)==necromancy&&!Native950DndSkillChoice.isOpen(p),"level-10 gate keeps the lamp for Necromancy 1");
            f.button(41374,1);inputs++;f.run(2);skill(f,Skills.PRAYER);check(Native950DndSkillChoice.isOpen(p)&&f.amount(41374)==1,"a skill the lamp does not offer is refused and the screen stays");
            Item lamp=p.getInventory().getItem(f.slot(41374));lamp.setCharges(1);skill(f,Skills.ATTACK);check(f.amount(41374)==1&&f.xp(Skills.ATTACK)==attack,"modified lamp refused");lamp.setCharges(0);
            p.setXpLocked(true);f.button(41374,1);inputs++;f.run(2);skill(f,Skills.ATTACK);check(f.amount(41374)==1&&f.xp(Skills.ATTACK)==attack,"XP lock keeps the lamp");p.setXpLocked(false);
            f.button(41374,1);inputs++;f.run(2);skill(f,Skills.ATTACK);check(f.amount(41374)==0&&f.xp(Skills.ATTACK)==attack+4825,"Rub grants exactly 4,825 Attack XP once");
            f=relog(f);p=f.player;check(f.xp(Skills.ATTACK)==attack+4825&&Native950QuestRegistry.questPoints(p)==qp+3&&Native950VampyreSlayer.status(p)==2,"XP and quest points persist");
            for(int[] row:new int[][]{{1,0},{1,1},{2,0},{2,1},{3,0},{3,1}}){Native950QuestProgress.set(p,KEY,row[0],row[1]);f=relog(f);p=f.player;check(Native950VampyreSlayer.stage(p)==row[0]&&Native950VampyreSlayer.flags(p)==row[1],"saved legal row "+row[0]+"/"+row[1]);}
            // Strict saved states: never complete, published as started, no sub-state, no count, no garlic, no reward, preserved.
            for(int[] row:new int[][]{{4,0},{9,0},{175,0},{1,2},{2,255},{3,3}}){
                String label="malformed row "+row[0]+"/"+row[1];Native950QuestProgress.set(p,KEY,row[0],row[1]);Native950VampyreSlayer.publish(p);f.drain();
                check(Native950VampyreSlayer.status(p)==1&&Native950QuestRegistry.status(p,KEY)==1&&p.getVarsManager().getBitValue(VARBIT)==1&&Native950VampyreSlayer.flags(p)==0&&!Native950VampyreSlayer.askedBeer(p)&&!Native950VampyreSlayer.slain(p)&&!Native950VampyreSlayer.rewarded(p),label+" reports in progress, publishes the started value and exposes no sub-state");
                check(!Native950QuestRegistry.start(p,KEY)&&Native950QuestProgress.stage(p,KEY)==row[0]&&Native950QuestProgress.flags(p,KEY)==row[1]&&Native950QuestRegistry.questPoints(p)==0,label+" cannot be restarted, awards no points and is preserved");
                talk(f,morgan);cont(f,1184);check(!p.getDialogueManager().hasDialogue(),label+" Morgan ends without changing anything");
                approach(f,coffin);clickObject(f,coffin);f.run(3);check(Native950VampyreSlayer.count(p)==null,label+" the coffin stays shut");
                approach(f,drawers);clickObject(f,drawers);f.run(3);check(f.amount(1550)==0,label+" the drawers give nothing");
                check(!Native950VampyreSlayer.claimRewards(p,null)&&!Native950VampyreSlayer.complete(p,morgan)&&!Native950VampyreSlayer.teach(p,harlow),label+" every transition refuses");
                check(Native950QuestRegistry.implementation(KEY).journal(p).get(0).startsWith("This saved quest state is not supported"),label+" journal names the unsupported state");
                f=relog(f);p=f.player;check(Native950QuestProgress.stage(p,KEY)==row[0]&&Native950QuestProgress.flags(p,KEY)==row[1]&&Native950VampyreSlayer.status(p)==1,label+" survives the codec unchanged and still never completes");
            }
            Native950QuestProgress.set(p,KEY,0,1);Native950VampyreSlayer.publish(p);check(Native950VampyreSlayer.status(p)==0&&p.getVarsManager().getBitValue(VARBIT)==0&&!Native950QuestRegistry.start(p,KEY)&&Native950QuestProgress.flags(p,KEY)==1,"zero stage with a stray flag is not started, cannot start and is preserved");
            // Authored population saturation refuses the count cleanly without disconnecting.
            f.clear();Native950QuestProgress.set(p,KEY,2,0);Native950VampyreSlayer.publish(p);
            Field authoredField=Native950World.class.getDeclaredField("authoredNpcs");authoredField.setAccessible(true);@SuppressWarnings("unchecked") Set<NPC> authored=(Set<NPC>)authoredField.get(Native950World.getInstance());final Set<NPC> originalAuthored=new HashSet<>(authored);
            Field capField=Native950World.class.getDeclaredField("MAX_AUTHORED_NPCS");capField.setAccessible(true);final int cap=capField.getInt(null);
            try{while(authored.size()<cap)authored.add(NPC.createNative950Diagnostic(755,new WorldTile(morgan)));approach(f,coffin);clickObject(f,coffin);f.run(3);check(Native950VampyreSlayer.count(p)==null&&f.channel.isActive()&&Native950VampyreSlayer.stage(p)==2,"saturated population refuses the count without disconnect");}
            finally{authored.retainAll(originalAuthored);}
        }finally{if(f!=null){combat.detach(f.player);close(f);}combat.clear();for(NPC n:npcs){Native950World.getInstance().removeAuthoredNpc(n);if(World.containsNPC(n))World.removeNative950Npc(n);}npcs.clear();Native950QuestNpcs.worldTick();}
    }
    /** Real encrypted Attack, then engine ticks with the count's own movement until he dies; the fixture heals the player each tick so the test bounds the fight, not the player's gear. */
    private static void fight(Native950ProductionThirdPassAcceptance.Fixture f,Native950MeleeCombat combat,NPC count){
        sync(f);npcClick(f,count,2);
        for(int i=0;i<900&&!count.isDead();i++){f.player.setHitpoints(f.player.getMaxHitpoints());combat.beforeMovement();count.processNative950Movement();f.run(1);combat.afterMovement();f.drain();count.resetMasks();}
        check(count.isDead(),"encrypted Attack fights the count to death hp="+count.getHitpoints()+" engaged="+combat.engagedTarget(f.player));
    }
    private static NPC spawn(int id,int x,int y){WorldTile t=new WorldTile(x,y,0);World.getRegion(t.getRegionId(),true);check(World.canMoveNPC(t,1),"authored NPC floor "+id);NPC n=NPC.createNative950(id,t,1);World.addNative950Npc(n);World.updateEntityRegion(n);npcs.add(n);return n;}
    private static NPC spawnAsFile(int id,int x,int y){WorldTile t=new WorldTile(x,y,0);World.getRegion(t.getRegionId(),true);NPC n=NPC.createNative950(id,t,1);World.addNative950Npc(n);World.updateEntityRegion(n);npcs.add(n);return n;}
    private static NPC npc(int id){for(NPC n:World.getNPCs())if(n!=null&&n.getId()==id){npcs.add(n);return n;}throw new AssertionError("Missing authored NPC "+id);}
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
    private static void approachNpc(Native950ProductionThirdPassAcceptance.Fixture f,NPC n){
        boolean found=false;for(int dx=-1;dx<=1&&!found;dx++)for(int dy=-1;dy<=1&&!found;dy++){
            if(Math.abs(dx)+Math.abs(dy)!=1||!World.isFloorFree(n.getPlane(),n.getX()+dx,n.getY()+dy,1))continue;
            move(f,n.getX()+dx,n.getY()+dy,n.getPlane());found=Native950VampyreSlayer.near(f.player,n);
        }check(found,"reachable current NPC "+n.getId());
    }
    private static void npcClick(Native950ProductionThirdPassAcceptance.Fixture f,NPC n,int option){int[] codes={60,92,27,107};ByteBuf b=Unpooled.buffer(4);b.writeByte((codes[option-1]+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);f.send(b);inputs++;}
    private static void talk(Native950ProductionThirdPassAcceptance.Fixture f,NPC n){approachNpc(f,n);npcClick(f,n,1);f.run(4);check(f.player.getDialogueManager().hasDialogue(),"encrypted Talk to opens an owned dialogue "+n.getId());}
    private static void cont(Native950ProductionThirdPassAcceptance.Fixture f,int face){
        check(f.player.getNative950Dialogues().interfaceId()==face,"expected dialogue "+face+" got "+f.player.getNative950Dialogues().interfaceId());
        for(int guard=0;guard<80;guard++){
            boolean more=f.player.getDialogueManager().getDialogue() instanceof Native950VampyreSlayerDialogue&&((Native950VampyreSlayerDialogue)f.player.getDialogueManager().getDialogue()).hasMoreTranscriptPages();
            int actual=f.player.getNative950Dialogues().interfaceId();check(actual==1184||actual==1191||actual==1186,"transcript page is speech or narration");
            f.response(actual,actual==1186?8:15);inputs++;f.drain();if(!more)return;
        }
        throw new AssertionError("Vampyre transcript page did not terminate");
    }
    /** DIALOGUE-UI: the lamp skill screen's confirmation (1263:74, slot = the client skill code). */ private static void skill(Native950ProductionThirdPassAcceptance.Fixture f,int skill){io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(7);int code=Native950DndSkillChoice.code(skill);b.writeByte((101+f.clientCipher.getAsInt())&255);b.writeInt((1263<<16)|74);b.writeByte(code>>>8);b.writeByte(code+128);f.send(b);inputs++;f.drain();}
    private static void choose(Native950ProductionThirdPassAcceptance.Fixture f,int row){if(Native950QuestOffer.isOpen(f.player)){f.nativeButton(1500,row==1?410:407,-1,-1);inputs++;f.drain();return;} /* DIALOGUE-UI: the quest accept screen */check(f.player.getNative950Dialogues().interfaceId()==1188,"expected owned options, got "+f.player.getNative950Dialogues().interfaceId());f.response(1188,8+5*(row-1));inputs++;f.drain();}
    private static void approach(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject o){for(int dx=-2;dx<=o.getDefinitions().sizeX+2;dx++)for(int dy=-2;dy<=o.getDefinitions().sizeY+2;dy++){if(!World.isFloorFree(o.getPlane(),o.getX()+dx,o.getY()+dy,1))continue;move(f,o.getX()+dx,o.getY()+dy,o.getPlane());if(Native950Mining.inReach(f.player,o))return;}throw new AssertionError("No approach for "+o);}
    private static void clickObject(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject o){ByteBuf b=Unpooled.buffer(10);b.writeByte((34+f.clientCipher.getAsInt())&255);b.writeByte(o.getY()+128);b.writeByte(o.getY()>>>8);b.writeInt(o.getId());b.writeByte(o.getX()>>>8);b.writeByte(o.getX()+128);b.writeByte(0);f.send(b);inputs++;}
    /** Independent literal payload decoding after the real transport's ISAAC encryption. */
    private static void wire(Native950ProductionThirdPassAcceptance.Fixture f,int expected){
        f.drain();Native950VampyreSlayer.publish(f.player);f.channel.flush();Map<Integer,Integer> values=new HashMap<>();Object message;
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
        check(values.get(VARBIT)!=null&&values.get(VARBIT)==expected,"wire publishes varbit 9655 = "+expected+", got "+values.get(VARBIT));
        f.channel.checkException();
    }
    private static Native950ProductionThirdPassAcceptance.Fixture relog(Native950ProductionThirdPassAcceptance.Fixture old)throws Exception{
        Player p=old.player;int stage=Native950QuestProgress.stage(p,KEY),flags=Native950QuestProgress.flags(p,KEY);
        Native950Save base=Native950Skilling.containers(p).saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane());Native950Save saved=Native950PlayerBinder.capture(p,base,1234);
        byte[] encoded=Native950SaveStore.encode(saved);Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);Native950Save loaded=(Native950Save)decode.invoke(null,encoded,saved.username());
        check(Arrays.equals(saved.inventoryIds(),loaded.inventoryIds())&&Arrays.equals(saved.inventoryAmounts(),loaded.inventoryAmounts()),"real save codec preserves inventory");
        close(old);Native950ProductionThirdPassAcceptance.Fixture next=create();Native950Skilling.containers(next.player).restore(loaded);Native950PlayerBinder.restore(next.player,loaded);move(next,loaded.x(),loaded.y(),loaded.plane());Native950QuestRegistry.publish(next.player);next.drain();
        check(Native950QuestProgress.stage(next.player,KEY)==stage&&Native950QuestProgress.flags(next.player,KEY)==flags,"fresh player restores the exact quest stage/flags");
        wire(next,Native950VampyreSlayer.publishedStage(stage,flags));relogs++;return next;
    }
}
