package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Disposable world-thread combat deaths, gravestones and the encrypted Death dialogue; no account
 * files or sockets. Every gravestone interaction the owner performs is a real encrypted NPC click
 * (option 1 opcode 60) routed through Native950Interactions, followed by encrypted chatbox responses.
 * The non-owner checks use a second bare native character through the same public entry points,
 * because the fixture's session name and player slot are fixed.
 */
public final class Native950DeathLedgerAcceptance {
    private static int checks,inputs;
    private static final int VERACS_HELM=4753,SIRENIC_MASK=29854,WHIP=4151,AUGMENTED_WHIP=36621,GOBLIN=12353;
    /**
     * r6 deathrules: Ranger boots, Armadyl godsword and Guthan's platebody - wiki guide prices 1,247,079, 5,646,657 and
     * 1,330,778, all dearer than the Sirenic mask (1,136,737) - take the three protected places when a scenario means
     * Death to hold every other stack. Before round 6 a skull did that anywhere; the wiki keeps a skull's effect to the
     * dangerous Wilderness.
     */
    private static final int[] DECOYS={2577,11694,4728};
    public static void main(String[] args)throws Exception {
        require(args.length==1,"Usage: Native950DeathLedgerAcceptance <950-flat-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Gravestones.verifyCacheBindings();
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failure");
        System.out.println("PASS: "+checks+" actual-cache death checks, "+inputs+" encrypted inputs; real combat deaths, production escrow refresh, encrypted warning/confirmation/reclaim"
                +" with option paging, gravestone marker published at the death tile, encrypted owner retrieval with per-item degradation, non-owner refusal, bless/repair timer,"
                +" stage forms, collapse to Death, typed metadata through escrow and reclaim without degradation, logout policy, safe-death sources, keep counts;"
                +" round 2: the cache's own gravestone tier table, Father Aereck's encrypted \"View Gravestones\" purchase, per-tier marker/timer/discount, overflow storage at"
                +" ten times the fee with the cheapest destroyed beyond the 50-stack cap (r6 deathrules: wiki), sign/portents/powder of item protection and the fury shark with the five-item cap,"
                +" signs of respite at death and equipped over a standing grave, the god-book charge rule, Death's deal, the Items Kept on Death preview, and the gravestone timer HUD (interface 1483 in the derived \"Death Status\" slot 1477:620 with its varbit and its \"Go to grave\" op).");
        System.out.println("LIMIT: no client rendering or production account files; fees use the disclosed local cache value; the marker is the tier's own cache family"
                +" (the Memorial plaque NPC 29457 has no menu, and tier 0 resolves to the 6565 family by its param-356 duration of 175); interface 1626 (Death/Items Kept on"
                +" Death) is identified but NOT bound and is replaced by the chatbox; the gravestone timer HUD IS bound now (varbit 52412 -> varp 10748; the client derives its own countdown var),"
                +" while the grave loot box and the hint icon remain unestablished;"
                +" complete god books are destroy-on-death in this cache, so their charge rule is exercised on a planned row rather than a real grave.");
    }
    private static void run()throws Exception {
        require(World.getPlayers().isEmpty()&&World.getNPCs().isEmpty(),"Fresh isolated JVM required");
        NPC death=null,goblin=null,aereck=null;Native950MeleeCombat combat=null;Player other=null;
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()) {
            Player player=f.player;
            Native950NpcView view=new Native950NpcView(null,null);
            Field npcView=Native950Interactions.class.getDeclaredField("npcView");npcView.setAccessible(true);npcView.set(f.input,view);
            Native950DeathLedger.binding(player,true);
            player.setCreationDate(com.rs.utils.Utils.currentTimeMillis()-100L*60*60*1000);
            int[] items={1127,1079,1163,1185,1201,1303};
            for(int id:items)f.give(id,1);
            // Before acknowledgement even an old character keeps everything, and no gravestone appears.
            require(Native950DeathLedger.onDeath(player).contains("Speak to Death"),"Warning gate");
            require(player.getInventory().items.getUsedSlots()==6&&!Native950Gravestones.active(player),"Warning gate removed items or placed a grave");
            NPCDefinitions definition=NPCDefinitions.getNPCDefinitions(Native950DeathLedger.DEATH_NPC);
            require("Death".equals(definition.name),"Actual Death cache identity");
            // The production Um Death is an authored, cache-verified NPC; the viewport publishes only that route (or identity-safe ids).
            death=NPC.createNative950Diagnostic(Native950DeathLedger.DEATH_NPC,new WorldTile(1103,1776,1));
            require(death.getSize()==definition.size&&definition.size==3,"Death footprint");
            Native950World.getInstance().addAuthoredNpc(death,null,0);
            move(f,view,1102,1776,1);
            player.getDialogueManager().startDialogue(new Native950DeathDialogue(death));f.drain();
            require(player.getNative950Dialogues().interfaceId()==1186,"First warning explanation missing");
            f.response(1186,8);inputs++;f.drain();
            require(player.getNative950Dialogues().interfaceId()==1188,"First warning acknowledgement missing");
            require(!Native950DeathLedger.warned(player),"Opening warning silently acknowledged it");
            f.response(1188,8);inputs++;f.drain();
            require(Native950DeathLedger.warned(player),"Encrypted acknowledgement did not persist");
            player.getDialogueManager().finishDialogue();
            // Cache facts the degradation policy depends on.
            require(Native950DeathPolicy.tier(Native950CacheItems.definition(VERACS_HELM))==70,"Verac's helm is level-70 equipment in this cache");
            require(Native950DeathPolicy.tier(Native950CacheItems.definition(SIRENIC_MASK))>=90,"Sirenic mask is level-90 equipment in this cache");
            require(Native950InventionItems.augmentedId(WHIP)==AUGMENTED_WHIP,"Augmented whip reciprocal link");

            move(f,view,3217,3258,0);
            goblin=NPC.createNative950(GOBLIN,new WorldTile(3218,3258,0),1);
            World.addNative950Npc(goblin);World.updateEntityRegion(goblin);
            combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){
                public boolean accurate(long a,long b){return true;}
                // r6 combatmath: creatures' hits are rolled in LIFE POINTS now (Native950CombatUnits), so the
                // smallest landed hit - one engine unit - is 10 LP, not 1.
                public int damage(int maximum){return maximum>0?Math.min(maximum,Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP):0;}
                public double unit(){return 0;}
            });
            combat.register(goblin);combat.attach(player);require(combat.supports(goblin),"Authored goblin unavailable");

            // ---- Death 1: ordinary loadout. Keep three, escrow three, gravestone at the death tile.
            WorldTile deathTile=new WorldTile(player);
            int npcInfoBefore=f.count(ServerPacket.NPC_INFO);
            int opensubBefore=f.count(ServerPacket.IF_OPENSUB),varpBefore=f.count(ServerPacket.VARP_LARGE),closesubBefore=f.count(ServerPacket.IF_CLOSESUB);
            die(f,combat,goblin);
            require(Native950DeathLedger.rows(player).size()==3,"Death did not escrow three stacks");
            require(player.getInventory().items.getUsedSlots()==3,"Death did not retain three items");
            require(Native950Gravestones.active(player)&&Native950Gravestones.held(player).size()==3,"No gravestone holding the three seized stacks");
            NPC marker=Native950Gravestones.marker(player);
            require(marker!=null&&World.containsNPC(marker)&&marker.getId()==Native950Gravestones.MARKER&&marker.matches(deathTile),"Marker is not the grave marker at the death tile");
            require(Native950Gravestones.ticksLeft(player)==Native950Gravestones.DEFAULT_TICKS,"Default timer is not 1:45 (175 ticks)");
            // Round 2 (verify follow-up): the client's own countdown HUD, mounted in the cache-derived "Death Status" slot.
            require(f.count(ServerPacket.IF_OPENSUB)>opensubBefore,"No IF_OPENSUB mounting the grave timer HUD");
            require(f.count(ServerPacket.VARP_LARGE)>varpBefore,"No VARP frame carrying the grave timer varbit");
            require(Native950GraveTimerHud.shown(player)==Native950Gravestones.DEFAULT_TICKS,"HUD varbit 52412 is not the grave's remaining ticks");
            require(((player.getVarsManager().getValue(Native950GraveTimerHud.TIMER_VARP)>>>Native950GraveTimerHud.TIMER_START_BIT)&2047)
                    ==Native950Gravestones.DEFAULT_TICKS,"The grave timer is not in varp 10748 bits 21..31");
            recover(f,combat);
            view.synchronize(player,f.channel,15,true);f.drain();
            require(f.count(ServerPacket.NPC_INFO)>npcInfoBefore,"No NPC_INFO frame after the marker was placed");
            require(view.canInteract(player,marker.getIndex()),"Marker not published to the owner's viewport");
            require(Native950Gravestones.handles(marker,1)&&!Native950Gravestones.handles(marker,3)&&Native950Gravestones.handles(marker,4),"Intact marker options are Inspect/Bless only");
            java.lang.reflect.Method route=Native950Interactions.class.getDeclaredMethod("npcSkill",NPC.class,int.class);route.setAccessible(true);
            require(Boolean.TRUE.equals(route.invoke(f.input,marker,1)),"Central NPC routing does not admit the marker");
            // Encrypted Inspect -> owner dialogue -> choose an item -> second stack -> retrieve.
            List<Native950DeathLedger.Row> held=Native950Gravestones.held(player);
            // The HUD's own "Go to grave" op (1483:4, no client onOp) as a real encrypted interface click.
            int messagesBefore=f.count(ServerPacket.MESSAGE_GAME);
            hudButton(f,Native950GraveTimerHud.INTERFACE,Native950GraveTimerHud.GO_TO_GRAVE,1);f.drain();
            require(f.count(ServerPacket.MESSAGE_GAME)>messagesBefore,"\"Go to grave\" produced no answer");
            npcClick(f,marker,1);f.run(4);
            int varpTicks=f.count(ServerPacket.VARP_LARGE);
            for(int tick=0;tick<3;tick++)Native950Gravestones.worldTick();
            f.drain();
            require(Native950Gravestones.ticksLeft(player)==Native950Gravestones.DEFAULT_TICKS-3
                    &&Native950GraveTimerHud.shown(player)==Native950Gravestones.ticksLeft(player),"The HUD did not follow the grave's countdown");
            require(f.count(ServerPacket.VARP_LARGE)==varpTicks+3,"One varp write per counted-down tick was expected");
            require(player.getNative950Dialogues().interfaceId()==1186,"Owner Inspect did not open the gravestone dialogue");
            f.response(1186,8);inputs++;f.drain();
            require(player.getNative950Dialogues().interfaceId()==1188,"No retrieval menu");
            f.response(1188,13);inputs++;f.drain(); // Choose an item.
            require(player.getNative950Dialogues().interfaceId()==1188,"No item list");
            f.response(1188,13);inputs++;f.drain(); // second listed stack
            require(player.getNative950Dialogues().interfaceId()==1188,"No retrieval confirmation");
            Native950DeathLedger.Row second=held.get(1);
            require(f.amount(second.id)==0&&Native950DeathLedger.rows(player).size()==3,"Confirmation page moved an item");
            f.response(1188,8);inputs++;f.drain(); // Retrieve it.
            require(f.amount(second.id)==1,"Second stack not retrieved from the gravestone");
            require(Native950DeathLedger.rows(player).size()==2&&!Native950DeathLedger.rows(player).contains(second),"Free retrieval left the ledger row");
            require(Native950Gravestones.held(player).size()==2,"Grave still lists the retrieved stack");
            player.getDialogueManager().finishDialogue();
            // Retrieve everything.
            npcClick(f,marker,1);f.run(4);f.response(1186,8);inputs++;f.drain();
            f.response(1188,8);inputs++;f.drain(); // Retrieve everything.
            require(player.getInventory().items.getUsedSlots()==6&&Native950DeathLedger.rows(player).isEmpty(),"Retrieve everything did not return the remaining stacks free");
            require(!Native950Gravestones.active(player)&&!World.containsNPC(marker),"Empty gravestone did not crumble");
            require(Native950GraveTimerHud.shown(player)==0,"The HUD timer was not cleared when the grave crumbled");
            require(f.count(ServerPacket.IF_CLOSESUB)>closesubBefore,"No IF_CLOSESUB unmounting the grave timer HUD");
            messagesBefore=f.count(ServerPacket.MESSAGE_GAME);
            hudButton(f,Native950GraveTimerHud.INTERFACE,Native950GraveTimerHud.GO_TO_GRAVE,1);f.drain();
            require(f.count(ServerPacket.MESSAGE_GAME)>messagesBefore,"\"Go to grave\" with no grave produced no answer");
            player.getDialogueManager().finishDialogue();

            // ---- Death 2: typed loadout, skulled (everything seized); metadata through escrow; non-owner; bless/repair; collapse; reclaim from Death.
            f.clear();
            Item helm=charged(VERACS_HELM,1000,1000),mask=charged(SIRENIC_MASK,100000,50000),whip=augmented();
            player.getInventory().items.set(0,helm);player.getInventory().items.set(1,mask);player.getInventory().items.set(2,whip);player.getInventory().items.set(3,new Item(1127,1));
            UUID helmId=uuid(helm),maskId=uuid(mask),whipId=uuid(whip);
            Native950FeatureState.put(player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,100000L*Native950ChargePack.UNIT).encode());
            require(Native950ChargePack.installed(player)&&Native950ChargePack.powered(player,whip),"Charge pack fixture not powering the augmented whip");
            double rate=Native950ChargePack.rate(player,whip);require(rate>0,"Augmented whip drain rate");
            // r6 deathrules: a skull outside the dangerous Wilderness no longer empties a death (wiki "Skull (status)":
            // the skulled-anywhere rule is Historical gameplay), so three dearer stacks take the protected places and
            // every typed stack is still seized. Was: require(usedSlots==0,"Skulled death retained items").
            player.setSkullInfiniteDelay(0);require(player.hasSkull(),"Skull fixture");
            giveDecoys(f);
            die(f,combat,goblin);recover(f,combat);
            require(player.getInventory().items.getUsedSlots()==3&&decoysKept(player),"A skull at Lumbridge did not keep the ordinary three (the dearer stacks)");
            removeDecoys(player);
            List<Native950DeathLedger.Row> rows=Native950DeathLedger.rows(player);
            require(rows.size()==4&&Native950Gravestones.held(player).size()==4,"Typed loadout did not enter escrow and the grave");
            Native950DeathLedger.Row helmRow=row(rows,VERACS_HELM),maskRow=row(rows,SIRENIC_MASK),whipRow=row(rows,AUGMENTED_WHIP);
            require(helmRow.typed()&&maskRow.typed()&&whipRow.typed()&&!row(rows,1127).typed(),"Typed rows lost their state");
            require(helmRow.state.instanceId().equals(helmId)&&maskRow.state.instanceId().equals(maskId)&&whipRow.state.instanceId().equals(whipId),"Escrow changed instance identities");
            require(whipRow.state.materialize(AUGMENTED_WHIP,1).getInventionData().getOriginalItemId()==WHIP,"Augmented row lost its original item");
            // r6 deathrules: valued at the base item's Grand Exchange guide price (wiki "Death (mechanic)": "Its Grand
            // Exchange price ... degraded items using the price of their ... non-degraded counterparts"). Was: cache value.
            require(whipRow.unitValue==Native950GuidePrices.price(WHIP)&&helmRow.unitValue==Native950GuidePrices.price(VERACS_HELM),"Typed rows are not valued by their base item's guide price");
            marker=Native950Gravestones.marker(player);
            // Non-owner: cannot retrieve, cannot release, cannot repair an intact grave, needs 70 Prayer to bless, blesses once.
            other=Player.createNative950("grave-outsider",new WorldTile(3216,3258,0),new io.netty.channel.embedded.EmbeddedChannel());
            other.setActive(true);Native950World.installVarpSink(other);World.addNative950Player(other,2);World.updateEntityRegion(other);
            require(Native950Gravestones.retrieve(other,helmRow).contains("not at your gravestone"),"Outsider retrieved from another player's grave");
            require(Native950DeathLedger.release(other,helmRow,helmRow.state.materialize(VERACS_HELM,1),()->{}).contains("cannot"),"Outsider released another player's row");
            // 1079 is not in this grave (and 1127's cache value really is 1, so a Row(1127,1,1) would be the real row).
            String unknown=Native950Gravestones.retrieve(player,new Native950DeathLedger.Row(1079,1,1));
            require(unknown.contains("no longer"),"Unknown row retrieved: '"+unknown+"' player="+player.getX()+","+player.getY()+","+player.getPlane()+" locked="+player.isLocked()+" dead="+player.isDead()
                    +" next="+player.getNextWorldTile()+" marker="+(marker==null?"none":marker.getX()+","+marker.getY()+" live="+World.containsNPC(marker)+" finished="+marker.hasFinished()));
            Native950Gravestones.interact(other,marker,3);
            require(Native950Gravestones.ticksLeft(player)==Native950Gravestones.DEFAULT_TICKS,"Repair changed an intact grave");
            Native950Gravestones.interact(other,marker,4);
            require(Native950Gravestones.ticksLeft(player)==Native950Gravestones.DEFAULT_TICKS,"Blessing without 70 Prayer extended the grave");
            other.getSkills().setXpWithoutRefresh(Skills.PRAYER,Skills.getXPForLevel(Skills.PRAYER,70));other.getSkills().setLevelWithoutRefresh(Skills.PRAYER,70);
            Native950Gravestones.interact(other,marker,4);
            require(Native950Gravestones.ticksLeft(player)==Native950Gravestones.BLESS_TICKS,"Blessing did not extend the grave to five minutes");
            Native950Gravestones.interact(other,marker,4);
            require(Native950Gravestones.ticksLeft(player)==Native950Gravestones.BLESS_TICKS,"Second blessing changed the timer");
            Native950Gravestones.interact(player,marker,4);
            require(Native950Gravestones.ticksLeft(player)==Native950Gravestones.BLESS_TICKS,"Owner blessed their own grave");
            // Timer: broken at 100 (Repair appears), repaired once (+2 minutes, intact again), collapsing at 50, gone at 0; rows stay with Death.
            while(Native950Gravestones.ticksLeft(player)>Native950Gravestones.BROKEN_AT)Native950Gravestones.worldTick();
            require(Native950Gravestones.form(player)==Native950Gravestones.BROKEN,"Grave is not broken one minute before collapse");
            marker=Native950Gravestones.marker(player);
            require(marker.getId()==Native950Gravestones.BROKEN&&World.containsNPC(marker)&&marker.matches(deathTile),"Broken form not placed at the death tile");
            require(Native950Gravestones.handles(marker,3),"Broken marker has no Repair");
            Native950Gravestones.interact(other,marker,3);
            require(Native950Gravestones.ticksLeft(player)==Native950Gravestones.BROKEN_AT+Native950Gravestones.REPAIR_TICKS&&Native950Gravestones.form(player)==Native950Gravestones.MARKER,"Repair did not add two minutes and restore the intact form");
            while(Native950Gravestones.ticksLeft(player)>Native950Gravestones.BROKEN_AT)Native950Gravestones.worldTick();
            marker=Native950Gravestones.marker(player);Native950Gravestones.interact(other,marker,3);
            require(Native950Gravestones.ticksLeft(player)==Native950Gravestones.BROKEN_AT,"A second repair extended the grave");
            while(Native950Gravestones.ticksLeft(player)>Native950Gravestones.COLLAPSING_AT)Native950Gravestones.worldTick();
            require(Native950Gravestones.form(player)==Native950Gravestones.COLLAPSING&&Native950Gravestones.marker(player).getId()==Native950Gravestones.COLLAPSING,"Grave is not collapsing 30 seconds before collapse");
            marker=Native950Gravestones.marker(player);
            for(int i=0;i<Native950Gravestones.COLLAPSING_AT+1;i++)Native950Gravestones.worldTick();
            require(!Native950Gravestones.active(player)&&!World.containsNPC(marker),"Grave did not collapse at zero");
            require(Native950DeathLedger.rows(player).size()==4,"Collapse lost rows from Death");
            require(Native950Gravestones.retrieve(player,helmRow).contains("not at your gravestone"),"Retrieval after collapse");
            // Reclaim the augmented whip from Death: fee, no degradation, same identity; option paging past the first three rows.
            f.give(995,1000000);
            move(f,view,1102,1776,1);
            npcClick(f,death,1);f.run(4);
            require(player.getNative950Dialogues().interfaceId()==1188,"Encrypted Talk to Death did not open Death's menu");
            f.response(1188,8);inputs++;f.drain(); // Reclaim items.
            require(player.getNative950Dialogues().interfaceId()==1188,"Death's menu did not open the reclaim list");
            int index=rows.indexOf(whipRow);require(index>=0,"Whip row index");
            int page=0;while(index>=page+3){f.response(1188,8+5*Math.min(3,rows.size()-page));inputs++;f.drain();page+=3;require(player.getNative950Dialogues().interfaceId()==1188,"Next items closed the list");}
            f.response(1188,8+5*(index-page));inputs++;f.drain();
            require(player.getNative950Dialogues().interfaceId()==1188,"No fee confirmation for the typed row");
            int coins=f.amount(995);long packBefore=(long)(Native950ChargePack.charges(player)*Native950ChargePack.UNIT);
            f.response(1188,8);inputs++;f.drain();
            require(f.amount(995)==coins-Native950DeathLedger.reclaimFee(player,whipRow)
                    &&Native950DeathLedger.reclaimFee(player,whipRow)==whipRow.fee(),"Typed reclaim fee mismatch");
            Item reclaimed=find(player,AUGMENTED_WHIP);
            require(reclaimed!=null&&uuid(reclaimed).equals(whipId)&&reclaimed.getInventionData().getOriginalItemId()==WHIP,"Reclaimed whip lost its metadata");
            require((long)(Native950ChargePack.charges(player)*Native950ChargePack.UNIT)==packBefore,"Death drained the charge pack");
            require(Native950DeathLedger.rows(player).size()==3&&!Native950DeathLedger.rows(player).contains(whipRow),"Whip row not removed");
            player.getDialogueManager().finishDialogue();
            // The remaining typed rows come back from Death untouched too.
            for(Native950DeathLedger.Row row:new Native950DeathLedger.Row[]{helmRow,maskRow,row(rows,1127)}) {
                int at=Native950DeathLedger.rows(player).indexOf(row);
                require(Native950DeathLedger.reclaim(player,at,row).startsWith("You reclaim"),"Reclaim of "+row.id);
            }
            require(find(player,VERACS_HELM).getChargesData().getChargesLeft()==1000&&find(player,SIRENIC_MASK).getChargesData().getChargesLeft()==50000,"Death degraded a charge record");
            require(Native950DeathLedger.rows(player).isEmpty(),"Ledger not empty after full reclaim");

            // ---- Death 3: gravestone retrieval degrades per item: 20% lesser, 10% level 90, two hours of divine charge, ordinary intact.
            move(f,view,3217,3258,0);
            Item helm2=find(player,VERACS_HELM),mask2=find(player,SIRENIC_MASK),whip2=find(player,AUGMENTED_WHIP);
            giveDecoys(f); // r6 deathrules: see Death 2 - the dearer stacks are protected, the typed four are seized.
            die(f,combat,goblin);recover(f,combat);removeDecoys(player);
            require(Native950Gravestones.active(player)&&Native950Gravestones.held(player).size()==4,"Third death did not place a grave with four stacks");
            marker=Native950Gravestones.marker(player);view.synchronize(player,f.channel,15,true);f.drain();
            long expectedDrain=Native950DeathPolicy.augmentedDrainUnits(rate,100000L*Native950ChargePack.UNIT);
            npcClick(f,marker,1);f.run(4);
            require(player.getNative950Dialogues().interfaceId()==1186,"Owner Inspect on the typed grave did not open: "+diag(f,view,marker));
            f.response(1186,8);inputs++;f.drain();
            require(player.getNative950Dialogues().interfaceId()==1188,"No retrieval menu on the typed grave");
            f.response(1188,8);inputs++;f.drain();
            List<Native950DeathLedger.Row> left=Native950Gravestones.held(player);
            // Four retrieved stacks plus the coin stack left over from the Um reclaim.
            require(player.getInventory().items.getUsedSlots()==5&&f.amount(995)>0&&find(player,VERACS_HELM)!=null&&find(player,SIRENIC_MASK)!=null&&find(player,AUGMENTED_WHIP)!=null
                    &&Native950DeathLedger.rows(player).isEmpty()&&!Native950Gravestones.active(player),"Retrieve everything after the typed death: slots="
                    +player.getInventory().items.getUsedSlots()+" rows="+Native950DeathLedger.rows(player).size()+" held="+left.size()+(left.isEmpty()?"":" first="+left.get(0).id+" -> '"+Native950Gravestones.retrieve(player,left.get(0))+"' "+diag(f,view,marker)));
            require(find(player,VERACS_HELM).getChargesData().getChargesLeft()==800,"Level-70 helm did not lose 20% of maximum charge");
            require(find(player,SIRENIC_MASK).getChargesData().getChargesLeft()==40000,"Level-90 mask did not lose 10% of maximum charge");
            require(uuid(find(player,VERACS_HELM)).equals(helmId)&&uuid(find(player,SIRENIC_MASK)).equals(maskId)&&uuid(find(player,AUGMENTED_WHIP)).equals(whipId),"Gravestone retrieval changed identities");
            require((long)Math.round(Native950ChargePack.charges(player)*Native950ChargePack.UNIT)==100000L*Native950ChargePack.UNIT-expectedDrain&&expectedDrain>0,"Augmented whip did not drain two hours of divine charge");
            require(f.amount(1127)==1,"Ordinary item was not returned intact");
            player.getDialogueManager().finishDialogue();

            // ---- Logout policy: the marker goes, Death keeps the rows.
            player.removeSkull();require(!player.hasSkull(),"Skull removal");
            f.clear();for(int id:new int[]{1127,1079,1163,1185})f.give(id,1);
            die(f,combat,goblin);recover(f,combat);
            require(Native950Gravestones.active(player)&&Native950DeathLedger.rows(player).size()==1&&player.getInventory().items.getUsedSlots()==3,"Unskulled death keeps three, escrows one");
            marker=Native950Gravestones.marker(player);
            Native950Gravestones.onLogout(player);
            require(!Native950Gravestones.active(player)&&!World.containsNPC(marker)&&Native950DeathLedger.rows(player).size()==1,"Logout did not remove the marker while keeping the row with Death");
            // A second death with a live grave replaces it; the earlier rows stay with Death.
            f.clear();for(int id:new int[]{1127,1079,1163,1185})f.give(id,1);
            die(f,combat,goblin);recover(f,combat);NPC first=Native950Gravestones.marker(player);
            f.clear();for(int id:new int[]{1127,1079,1163,1185})f.give(id,1);
            die(f,combat,goblin);recover(f,combat);
            require(!World.containsNPC(first)&&Native950Gravestones.active(player)&&Native950Gravestones.held(player).size()==1&&Native950DeathLedger.rows(player).size()==3,"Second death did not replace the grave while Death kept every row");
            Native950Gravestones.onLogout(player);
            // ---- Safe deaths: the legacy attribute and a declaring controller keep everything and place nothing.
            f.clear();for(int id:new int[]{1127,1079,1163,1185})f.give(id,1);
            player.getTemporaryAttributtes().put("safedeath",Boolean.TRUE);
            die(f,combat,goblin);recover(f,combat);
            require(player.getInventory().items.getUsedSlots()==4&&!Native950Gravestones.active(player)&&Native950DeathLedger.rows(player).size()==3,"Safe-death attribute did not keep everything");
            player.getTemporaryAttributtes().remove("safedeath");
            player.getControlerManager().startControler(new SafeArena());
            die(f,combat,goblin);recover(f,combat);
            require(player.getInventory().items.getUsedSlots()==4&&!Native950Gravestones.active(player),"Safe-death controller did not keep everything");
            player.getControlerManager().forceStop();
            // ---- Protect Item keeps a fourth item; the keep counts are unchanged.
            f.give(1201,1);
            player.getSkills().setXpWithoutRefresh(Skills.PRAYER,Skills.getXPForLevel(Skills.PRAYER,99));player.getSkills().setLevelWithoutRefresh(Skills.PRAYER,99);
            player.getPrayer().setPrayerpoints(990);player.getPrayer().switchPrayer(9,false);
            require(player.getPrayer().isProtectingItem(),"Protect Item fixture");
            die(f,combat,goblin);recover(f,combat);
            require(player.getInventory().items.getUsedSlots()==4&&Native950DeathLedger.rows(player).size()==4,"Protect Item did not keep four");
            Native950Gravestones.onLogout(player);
            // ---- Stale distance gate on the Death dialogue (unchanged).
            f.give(995,100000);move(f,view,1102,1776,1);
            player.getDialogueManager().startDialogue(new Native950DeathDialogue(death));f.drain();
            f.response(1188,8);inputs++;f.drain(); // Reclaim items.
            f.response(1188,8);inputs++;f.drain(); // first listed stack -> fee confirmation
            int held0=Native950DeathLedger.rows(player).size(),coins0=f.amount(995);
            player.setLocation(new WorldTile(1110,1776,1));World.updateEntityRegion(player);
            f.response(1188,8);inputs++;f.drain();
            require(Native950DeathLedger.rows(player).size()==held0&&f.amount(995)==coins0,"Distant stale confirmation acted");
            player.getDialogueManager().finishDialogue();
            // ---- Legacy Player.sendDeath (the Entity.processHit route): one policy. Before the fix the 910 manager
            // seized a native character's items into its own list, which no native route can reclaim.
            move(f,view,3217,3258,0);f.clear();for(int id:new int[]{1127,1079,1163,1185})f.give(id,1);
            player.heardDeathsWarning=true;player.getPrayer().closeAllPrayers();
            int ledgerBefore=Native950DeathLedger.rows(player).size();
            player.sendDeath(goblin);
            require(player.isLocked(),"Legacy sendDeath returned before scheduling its death task");
            // schedule(task,0,1) runs every other pump; loop 3 (reset/unlock) is the seventh.
            for(int i=0;i<10;i++)com.rs.game.tasks.WorldTasksManager.processTasks();
            f.drain();
            require(!player.isDead()&&!player.isLocked(),"Legacy sendDeath did not complete for a native character: locked="+player.isLocked()+" hp="+player.getHitpoints());
            require(player.getInventory().items.getUsedSlots()==3&&Native950DeathLedger.rows(player).size()==ledgerBefore+1,"Legacy sendDeath bypassed the native ledger: slots="
                    +player.getInventory().items.getUsedSlots()+" rows="+Native950DeathLedger.rows(player).size()+"/"+ledgerBefore+" legacy="+player.deathItemsManager.getItemCount()
                    +" safe="+Native950DeathPolicy.safeDeathReason(player,com.rs.utils.Utils.currentTimeMillis())+" durable="+Native950DeathLedger.durable(player));
            require(player.deathItemsManager.getItemCount()==0,"Legacy sendDeath seized native items into the 910 manager");
            require(Native950Gravestones.active(player),"Legacy sendDeath placed no gravestone");
            Native950Gravestones.onLogout(player);
            // The consumed "safedeath" attribute still reaches the policy through the captured flag.
            f.clear();for(int id:new int[]{1127,1079,1163,1185})f.give(id,1);
            player.getTemporaryAttributtes().put("safedeath",Boolean.TRUE);
            player.sendDeath(goblin);
            for(int i=0;i<10;i++)com.rs.game.tasks.WorldTasksManager.processTasks();
            f.drain();
            require(!player.isDead()&&player.getInventory().items.getUsedSlots()==4&&Native950DeathLedger.rows(player).size()==ledgerBefore+1&&!Native950Gravestones.active(player),"Legacy safe death seized items");
            require(player.getTemporaryAttributtes().get("safedeath")==null,"Legacy safe-death attribute was not consumed");

            aereck=roundTwo(f,view,combat,goblin,death,aereck);
        }finally {
            if(combat!=null)combat.clear();
            if(goblin!=null)World.removeNative950Npc(goblin);
            if(death!=null){Native950World.getInstance().removeAuthoredNpc(death);World.removeNative950Npc(death);}
            if(aereck!=null){Native950World.getInstance().removeAuthoredNpc(aereck);World.removeNative950Npc(aereck);}
            if(other!=null){World.removeNative950Player(other);other.getRealChannel().close();}
        }
    }

    // ------------------------------------------------------------------ round 2 (stream death2)

    /** Overflow storage, gravestone tiers and their shop, item protection, respite, god books, Death's deal. */
    private static NPC roundTwo(Native950ProductionUiAcceptance.Fixture f,Native950NpcView view,
            Native950MeleeCombat combat,NPC goblin,NPC death,NPC aereck)throws Exception {
        Player player=f.player;
        reset(f);
        // ---- The tier table is the cache's, and it is the wiki's table.
        List<Native950GravestoneTiers.Tier> tiers=Native950GravestoneTiers.tiers();
        require(tiers.size()==16,"Gravestone tier table size");
        require("Memorial plaque".equals(tiers.get(0).name)&&tiers.get(0).cost==0&&tiers.get(0).ticks==175&&tiers.get(0).reductionPercent==0
                &&tiers.get(0).marker==Native950Gravestones.MARKER,"Tier 0 is the 1:45 Memorial plaque on the 6565 family");
        require("Flag".equals(tiers.get(1).name)&&tiers.get(1).cost==50&&tiers.get(1).ticks==200&&tiers.get(1).reductionPercent==1,"Tier 1 Flag 50c 2:00 -1%");
        require("Small gravestone".equals(tiers.get(2).name)&&tiers.get(2).cost==500&&tiers.get(2).ticks==200&&tiers.get(2).reductionPercent==1,"Tier 2 Small 500c 2:00 -1%");
        require("Ornate gravestone".equals(tiers.get(3).name)&&tiers.get(3).cost==5000&&tiers.get(3).ticks==225&&tiers.get(3).reductionPercent==2,"Tier 3 Ornate 5000c 2:15 -2%");
        require(tiers.get(13).ticks==300&&tiers.get(13).reductionPercent==5&&!tiers.get(13).available(),"Royal dwarven is 3:00/-5% and unavailable in this tree");
        require(Native950GravestoneTiers.available().size()==3,"Only the three Restless Ghost tiers are for sale");

        // ---- Father Aereck's cache-published "View Gravestones" route.
        WorldTile church=new WorldTile(3244,3205,0);
        aereck=NPC.createNative950Diagnostic(Native950GravestoneShop.AERECK,church);
        Native950World.getInstance().addAuthoredNpc(aereck,null,0);
        require("View Gravestones".equals(aereck.getNative950MenuOption(3)),"Father Aereck does not publish View Gravestones at option 3");
        require(Native950GravestoneShop.handles(aereck,3)&&!Native950GravestoneShop.handles(aereck,1),"Shop claims the wrong Aereck option");
        move(f,view,3243,3205,0);
        Native950QuestProgress.set(player,Native950RestlessGhost.QUEST_KEY,0,0);
        npcClick(f,aereck,3);f.run(4);
        require(player.getNative950Dialogues().interfaceId()==1184,"Locked shop did not answer through the NPC chatbox");
        player.getDialogueManager().finishDialogue();
        Native950QuestProgress.set(player,Native950RestlessGhost.QUEST_KEY,Native950RestlessGhost.COMPLETE,1);
        require(Native950RestlessGhost.status(player)==2,"Restless Ghost completion fixture");
        f.give(995,6000);
        npcClick(f,aereck,3);f.run(4);
        require(player.getNative950Dialogues().interfaceId()==1188,"Unlocked shop did not list gravestones");
        f.response(1188,13);inputs++;f.drain(); // Small gravestone
        require(player.getNative950Dialogues().interfaceId()==1188,"No purchase confirmation");
        int coinsBefore=f.amount(995);
        f.response(1188,8);inputs++;f.drain(); // Buy it.
        require(f.amount(995)==coinsBefore-500&&Native950DeathExtras.tier(player)==2,"Small gravestone purchase: coins="+f.amount(995)+" tier="+Native950DeathExtras.tier(player));
        player.getDialogueManager().finishDialogue();
        // Buying again is refused without taking coins, and the default is always free.
        require(Native950GravestoneShop.buy(player,aereck,2).contains("already"),"Re-buying the same tier was not refused");
        require(Native950GravestoneShop.buy(player,aereck,13).contains("cannot carve"),"An unavailable tier was sold");
        int before=f.amount(995);
        require(Native950GravestoneShop.buy(player,aereck,3).startsWith("Your grave")&&f.amount(995)==before-5000&&Native950DeathExtras.tier(player)==3,"Ornate purchase");
        // Going back to the free default is reachable from the chatbox, not only from buy(): the offered
        // list carries the Memorial plaque last, so it is the first entry of the second page.
        int keptCoins=f.amount(995);
        npcClick(f,aereck,3);f.run(4);
        require(player.getNative950Dialogues().interfaceId()==1188,"Shop did not reopen for the default tier");
        f.response(1188,8+5*3);inputs++;f.drain(); // Next gravestones
        f.response(1188,8);inputs++;f.drain();     // Memorial plaque
        require(player.getNative950Dialogues().interfaceId()==1188,"No confirmation for the free default");
        f.response(1188,8);inputs++;f.drain();     // Go back to it.
        require(Native950DeathExtras.tier(player)==0&&f.amount(995)==keptCoins,
                "Encrypted return to the free Memorial plaque: tier="+Native950DeathExtras.tier(player)+" coins="+f.amount(995));
        player.getDialogueManager().finishDialogue();
        // The feature checkpoint has to accept the record BEFORE the coins move. With the envelope full,
        // the purchase is refused and nothing is charged (before the guard, the coins left and the write threw).
        int filler=100;
        while(filler<140) {
            try { Native950FeatureState.stored(player).with(Native950DeathExtras.TAG,new byte[19]); }
            catch(IllegalArgumentException full) { break; }
            Native950FeatureState.put(player,filler++,new byte[1]);
        }
        int fullCoins=f.amount(995);
        require(Native950GravestoneShop.buy(player,aereck,1).contains("taken nothing")&&f.amount(995)==fullCoins
                &&Native950DeathExtras.tier(player)==0,"A full feature checkpoint was charged for a gravestone anyway");
        for(int tag=100;tag<filler;tag++)Native950FeatureState.put(player,tag,null);

        // ---- The bought tier decides the marker family, the timer and the reclaim discount.
        Native950GravestoneShop.buy(player,aereck,2);
        require(Native950DeathExtras.tier(player)==2,"Tier fixture");
        reset(f);
        for(int id:new int[]{1127,1079,1163,1185})f.give(id,1);
        die(f,combat,goblin);recover(f,combat);
        NPC marker=Native950Gravestones.marker(player);
        require(marker!=null&&marker.getId()==tiers.get(2).marker,"Tier 2 grave is not the Small gravestone family: "+(marker==null?"none":marker.getId()));
        require(Native950Gravestones.ticksLeft(player)==200,"Tier 2 timer is not 2:00");
        Native950DeathLedger.Row tierRow=Native950DeathLedger.rows(player).get(0);
        require(Native950DeathLedger.reclaimFee(player,tierRow)==Native950GravestoneTiers.reduce(tierRow.fee(),1),"Tier discount not applied to Death's fee");
        while(Native950Gravestones.ticksLeft(player)>Native950Gravestones.BROKEN_AT)Native950Gravestones.worldTick();
        require(Native950Gravestones.marker(player).getId()==tiers.get(2).broken,"Broken form is not the tier's own");
        Native950Gravestones.onLogout(player);

        // ---- Overflow storage: the older rows move over at ten times the fee, the new ones do not.
        reset(f);
        for(int id:new int[]{1127,1079,1163,1185})f.give(id,1);
        die(f,combat,goblin);recover(f,combat);
        List<Native950DeathLedger.Row> firstRows=Native950DeathLedger.rows(player);
        require(firstRows.size()==1&&!firstRows.get(0).overflow(),"First death should escrow one ordinary row");
        int ordinaryFee=firstRows.get(0).fee();
        f.clear();for(int id:new int[]{1127,1079,1163,1185})f.give(id,1);
        die(f,combat,goblin);recover(f,combat);
        List<Native950DeathLedger.Row> both=Native950DeathLedger.rows(player);
        require(both.size()==2&&both.get(0).overflow()&&!both.get(1).overflow(),"Second death did not move the earlier row to overflow");
        require(both.get(0).fee()==ordinaryFee*Native950DeathLedger.OVERFLOW_MULTIPLIER,"Overflow fee is not ten times the ordinary fee");
        require(both.get(0).baseFee()==ordinaryFee,"Overflow changed the underlying 0.1% fee");
        require(!Native950Gravestones.held(player).contains(both.get(0)),"An overflow row is still in the new grave");
        Native950Gravestones.onLogout(player);
        // r6 deathrules (user decision: the wiki replaces round 2's refusal). Wiki "Death (mechanic)": "If the overflow
        // storage becomes full, cheaper items will be permanently destroyed in priority to make room for the more
        // expensive ones." Was: the 50-stack cap refused the death and kept every item.
        List<Native950DeathLedger.Row> full=new ArrayList<>();
        for(int i=0;i<Native950DeathLedger.MAX_OVERFLOW_ROWS+1;i++)
            full.add(new Native950DeathLedger.Row(1127,1,1,Native950ItemState.EMPTY,Native950DeathLedger.FLAG_OVERFLOW));
        Native950FeatureState.put(player,Native950DeathLedger.TAG,Native950DeathLedger.encode(new Native950DeathLedger.State(true,full)));
        f.clear();for(int id:new int[]{1127,1079,1163,1185})f.give(id,1);
        String admitted=Native950DeathLedger.onDeath(player);
        int overflowRows=0;for(Native950DeathLedger.Row row:Native950DeathLedger.rows(player))if(row.overflow())overflowRows++;
        require(admitted.contains("Death holds 1 item stacks")&&player.getInventory().items.getUsedSlots()==3
                &&overflowRows==Native950DeathLedger.MAX_OVERFLOW_ROWS&&Native950DeathLedger.rows(player).size()==Native950DeathLedger.MAX_OVERFLOW_ROWS+1,
                "Full overflow did not destroy the cheapest stack to admit the death: '"+admitted+"' overflow="+overflowRows);

        // ---- Item protection: the sign, the portents, the powder and the fury shark, and the five-item cap.
        reset(f);
        for(int id:new int[]{1127,1079,1163,1185,1201})f.give(id,1);
        player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET,new Item(Native950DeathProtection.SIGN,1));
        require(Native950DeathProtection.plan(player).extraKept==1,"Worn sign of item protection is not worth one item");
        die(f,combat,goblin);recover(f,combat);
        require(player.getInventory().items.getUsedSlots()==4&&Native950DeathLedger.rows(player).size()==1,"Sign of item protection did not keep a fourth stack");
        require(player.getEquipment().getItems().get(com.rs.game.player.Equipment.SLOT_POCKET)==null,"Sign of item protection was not consumed");
        for(Native950DeathLedger.Row row:Native950DeathLedger.rows(player))
            require(row.id!=Native950DeathProtection.SIGN,"The consumed sign entered escrow");
        Native950Gravestones.onLogout(player);
        reset(f);
        for(int id:new int[]{1127,1079,1163,1185,1201,1303})f.give(id,1);
        f.give(Native950DeathProtection.PORTENT,1);f.give(Native950DeathProtection.PORTENT,1);
        require(Native950DeathProtection.plan(player).extraKept==2,"Two portents must each keep an item");
        die(f,combat,goblin);recover(f,combat);
        require(player.getInventory().items.getUsedSlots()==5&&Native950DeathLedger.rows(player).size()==1,"Two portents did not keep five stacks: slots="
                +player.getInventory().items.getUsedSlots()+" rows="+Native950DeathLedger.rows(player).size());
        require(f.amount(Native950DeathProtection.PORTENT)==0,"Credited portents were not consumed");
        Native950Gravestones.onLogout(player);
        // The five-item cap: a sign, two portents and Protect Item cannot keep more than five.
        reset(f);
        for(int id:new int[]{1127,1079,1163,1185,1201,1303})f.give(id,1);
        f.give(Native950DeathProtection.PORTENT,1);f.give(Native950DeathProtection.PORTENT,1);
        player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET,new Item(Native950DeathProtection.SIGN,1));
        player.getPrayer().setPrayerpoints(990);player.getPrayer().switchPrayer(9,false);
        require(player.getPrayer().isProtectingItem(),"Protect Item fixture for the cap");
        require(Native950DeathProtection.plan(player).extraKept==1
                &&Native950DeathLedger.keepCount(false,true,Native950DeathProtection.plan(player).extraKept)==Native950DeathProtection.MAX_KEPT,
                "The five-item hard cap was exceeded");
        die(f,combat,goblin);recover(f,combat);
        // Five stacks kept and three seized: an uncredited portent is an ordinary carried item, and its
        // 2,029-coin cache value ranks it above the rune stacks, so it is one of the five that stay.
        require(player.getInventory().items.getUsedSlots()==5&&Native950DeathLedger.rows(player).size()==3,
                "The cap did not keep exactly five stacks: slots="
                +player.getInventory().items.getUsedSlots()+" rows="+Native950DeathLedger.rows(player).size());
        require(f.amount(Native950DeathProtection.PORTENT)==2&&player.getEquipment().getItems().get(com.rs.game.player.Equipment.SLOT_POCKET)==null,
                "Uncredited portents were consumed, or the credited sign was not");
        player.getPrayer().closeAllPrayers();
        Native950Gravestones.onLogout(player);
        // Powder of item protection: scattered through the encrypted backpack option, +1 only with Protect Item.
        reset(f);
        f.give(Native950DeathProtection.POWDER,2);
        f.button(Native950DeathProtection.POWDER,1);inputs++;f.run(2);
        require(f.amount(Native950DeathProtection.POWDER)==1,"Encrypted Scatter did not consume one powder");
        require(Native950DeathProtection.powderActive(player,com.rs.utils.Utils.currentTimeMillis()),"Scatter did not arm the 30-minute buff");
        player.getPrayer().closeAllPrayers();
        require(Native950DeathProtection.plan(player).extraKept==0,"The powder protects an item without the Protect Item prayer");
        player.getPrayer().setPrayerpoints(990);player.getPrayer().switchPrayer(9,false);
        require(player.getPrayer().isProtectingItem()&&Native950DeathProtection.plan(player).extraKept==1,"The powder does not add an item while Protect Item is on");
        player.getPrayer().closeAllPrayers();
        // Fury shark: eaten through the encrypted backpack option, heals and arms a one-minute buff.
        reset(f);
        f.give(Native950DeathProtection.FURY_SHARK,1);
        player.setHitpoints(Math.max(1,player.getMaxHitpoints()/2));
        int hp=player.getHitpoints();
        f.button(Native950DeathProtection.FURY_SHARK,1);inputs++;f.run(2);
        require(f.amount(Native950DeathProtection.FURY_SHARK)==0,"Encrypted Eat did not consume the fury shark");
        require(player.getHitpoints()>hp,"Fury shark healed nothing");
        require(Native950DeathProtection.furyActive(player,com.rs.utils.Utils.currentTimeMillis())
                &&Native950DeathProtection.plan(player).extraKept==1,"Fury shark did not protect an extra item");
        Native950DeathExtras.write(player,Native950DeathExtras.read(player).withFury(0).withPowder(0));

        // ---- Signs of respite: at death, and equipped while a grave stands.
        reset(f);
        for(int id:new int[]{1127,1079,1163,1185})f.give(id,1);
        player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET,new Item(Native950DeathProtection.RESPITE_III,1));
        require(Native950DeathProtection.plan(player).respiteTicks==Native950DeathProtection.RESPITE_III_TICKS,"Sign of respite III is not 30 seconds");
        die(f,combat,goblin);recover(f,combat);
        require(Native950Gravestones.ticksLeft(player)==200+Native950DeathProtection.RESPITE_III_TICKS,"Sign of respite III did not extend the tier-2 grave: "+Native950Gravestones.ticksLeft(player));
        require(player.getEquipment().getItems().get(com.rs.game.player.Equipment.SLOT_POCKET)==null,"Sign of respite was not consumed at death");
        int standing=Native950Gravestones.ticksLeft(player);
        f.give(Native950DeathProtection.RESPITE_I,1);
        f.button(Native950DeathProtection.RESPITE_I,2);inputs++;f.run(2);
        require(f.amount(Native950DeathProtection.RESPITE_I)==0&&player.getEquipment().getItems().get(com.rs.game.player.Equipment.SLOT_POCKET)==null,
                "Equipping a sign of respite over a standing grave did not consume it");
        require(Native950Gravestones.ticksLeft(player)==standing+Native950DeathProtection.RESPITE_I_TICKS,"Sign of respite I did not extend the standing grave");
        int room=Native950Gravestones.BLESS_TICKS-Native950Gravestones.ticksLeft(player);
        require(Native950Gravestones.extend(player,Native950Gravestones.BLESS_TICKS)==room
                &&Native950Gravestones.ticksLeft(player)==Native950Gravestones.BLESS_TICKS
                &&Native950Gravestones.extend(player,Native950DeathProtection.RESPITE_I_TICKS)==0,
                "Respite passed the five-minute maximum");
        Native950Gravestones.onLogout(player);

        // ---- God books lose their charge in a grave, and nothing when reclaimed from Death.
        int book=com.rs.game.player.content.items.PrayerBooks.BOOKS[0]+1;
        reset(f);
        for(int id:new int[]{1127,1079,1163,1185})f.give(id,1);
        // A bare charge count needs the instance UUID the state codec records alongside it.
        Item charged=new Item(book,1);charged.setCharges(2400);charged.generateUUID();
        player.getInventory().items.set(player.getInventory().items.getFreeSlot(),charged);
        player.setSkullInfiniteDelay(0);require(player.hasSkull(),"Skull fixture for the god book");
        die(f,combat,goblin);recover(f,combat);
        // r6 deathrules: the wiki rules the god book "reclaimable" (kept_on_death), so it is ranked like any stack
        // (the cache's Destroy option and the legacy keep list no longer decide it); here it is the dearest stack
        // and one of the three protected. Was: "a retained destroy item" kept by the local filters under a skull.
        require(Native950KeptOnDeath.rule(book)==Native950KeptOnDeath.Rule.RECLAIMABLE,
                "God book "+book+" no longer carries the wiki's reclaimable rule on this cache");
        require(find(player,book)!=null&&find(player,book).getCharges()==2400,"A retained god book lost charge on death");
        for(Native950DeathLedger.Row row:Native950DeathLedger.rows(player))require(row.id!=book,"A retained god book entered escrow");
        // The rule itself, against the live cache: a god-book row planned for gravestone retrieval loses
        // every charge, and half as many when Death's deal covered that death.
        Native950DeathLedger.Row bookRow=new Native950DeathLedger.Row(book,1,Native950CacheItems.definition(book).getValue(),
                Native950ItemState.capture(charged));
        require(Native950Gravestones.plan(player,bookRow).note.contains("loses 2400 god-book charges")
                &&Native950Gravestones.plan(player,bookRow).produced.getCharges()==0,
                "God-book charge loss not planned: "+Native950Gravestones.plan(player,bookRow).note);
        require(Native950Gravestones.plan(player,bookRow.withFlags(Native950DeathLedger.FLAG_DEATHS_DEAL)).produced.getCharges()==1200,
                "Death's deal did not halve the god-book charge loss");
        player.removeSkull();
        Native950Gravestones.onLogout(player);

        // ---- Death's deal: bought from Death for Slayer points, halves the next death's fee and degradation.
        reset(f);
        move(f,view,1102,1776,1);
        player.setSlayerPoints(Native950DeathDialogue.DEAL_SLAYER_POINTS);
        npcClick(f,death,1);f.run(4);
        require(player.getNative950Dialogues().interfaceId()==1188,"Death's menu missing");
        f.response(1188,8+5*3);inputs++;f.drain(); // Buy Death's deal.
        require(player.getSlayerPoints()==0&&Native950DeathExtras.read(player).dealArmed(),"Death's deal was not bought");
        player.getDialogueManager().finishDialogue();
        move(f,view,3217,3258,0);
        Item helm3=charged(VERACS_HELM,1000,1000);
        player.getInventory().items.set(player.getInventory().items.getFreeSlot(),helm3);
        for(int id:new int[]{1127,1079,1163,1185})f.give(id,1);
        player.setSkullInfiniteDelay(0);
        giveDecoys(f); // r6 deathrules: see Death 2 - the dearer stacks are protected so the helm is held.
        die(f,combat,goblin);recover(f,combat);removeDecoys(player);
        require(!Native950DeathExtras.read(player).dealArmed(),"Death's deal was not consumed by the death");
        Native950DeathLedger.Row dealRow=null,dealHelm=null;
        for(Native950DeathLedger.Row row:Native950DeathLedger.rows(player)) {
            require(row.deathsDeal(),"A row from the covered death is not marked");
            if(row.id==VERACS_HELM)dealHelm=row;else if(dealRow==null)dealRow=row;
        }
        // The expectation uses the character's OWN tier reduction, not a fixed percentage: with the
        // 100-coin minimum, 1% and 2% round to the same number and would not tell the two apart.
        int dealDiscount=Native950GravestoneTiers.of(player).reductionPercent;
        require(dealDiscount==Native950GravestoneTiers.tier(Native950DeathExtras.tier(player)).reductionPercent,"Tier discount fixture");
        require(dealRow!=null&&Native950DeathLedger.reclaimFee(player,dealRow)
                ==Native950GravestoneTiers.reduce(dealRow.fee()/2,dealDiscount),"Death's deal did not halve the reclaim fee before the tier discount");
        require(dealHelm!=null&&Native950Gravestones.plan(player,dealHelm).note.contains("10% charge (100)"),
                "Death's deal did not halve the 20% gravestone degradation: "+Native950Gravestones.plan(player,dealHelm).note);
        player.removeSkull();
        Native950Gravestones.onLogout(player);

        // ---- The Items Kept on Death preview answers with the same policy the death uses.
        reset(f);
        for(int id:new int[]{1127,1079,1163,1185,1201})f.give(id,1);
        Native950DeathLedger.Preview preview=Native950DeathLedger.preview(player,
                Native950DeathLedger.keepCount(player.hasSkull(),false,0));
        require(preview.rows.size()==2&&preview.totalFee>0,"Preview did not price the two stacks a death would take");
        die(f,combat,goblin);recover(f,combat);
        require(Native950DeathLedger.rows(player).size()==preview.rows.size(),"The preview disagreed with the death it predicted");
        Native950Gravestones.onLogout(player);
        return aereck;
    }

    private static void giveDecoys(Native950ProductionUiAcceptance.Fixture f){for(int id:DECOYS)f.give(id,1);}
    private static boolean decoysKept(Player player){for(int id:DECOYS)if(find(player,id)==null)return false;return true;}
    private static void removeDecoys(Player player) {
        for(int slot=0;slot<player.getInventory().items.getSize();slot++) {
            Item item=player.getInventory().items.get(slot);
            if(item!=null)for(int id:DECOYS)if(item.getId()==id){player.getInventory().items.set(slot,null);break;}
        }
        player.getInventory().refresh();
    }

    /** A clean character: no escrow, no grave, no armed effects, empty backpack and pocket. */
    private static void reset(Native950ProductionUiAcceptance.Fixture f)throws Exception {
        Player player=f.player;
        Native950Gravestones.onLogout(player);
        f.clear();
        player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET,null);
        Native950FeatureState.put(player,Native950DeathLedger.TAG,
                Native950DeathLedger.encode(new Native950DeathLedger.State(true,java.util.Collections.<Native950DeathLedger.Row>emptyList())));
        Native950DeathExtras.State extras=Native950DeathExtras.readSafely(player);
        Native950DeathExtras.write(player,new Native950DeathExtras.State(extras.tier,0,0,0));
        player.getPrayer().closeAllPrayers();
        player.setHitpoints(player.getMaxHitpoints());
        // Eating leaves a real 1.8-second food delay, which gates the player's own swings and therefore
        // the goblin's retaliation; the next scripted death must not wait on wall-clock time.
        player.addFoodDelay(-5000);
        player.getActionManager().forceStop();
    }
    private static final class SafeArena extends com.rs.game.player.controllers.Controller implements Native950DeathPolicy.SafeDeath { @Override public void start(){} }
    /** Every fight starts from the tile beside the goblin: the grave lands there, so recovery stands one tile west of it. */
    private static final WorldTile FIGHT=new WorldTile(3217,3258,0),STAND=new WorldTile(3216,3258,0);
    private static void die(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC goblin) {
        f.player.setNextWorldTile(null);f.player.setLocation(FIGHT);World.updateEntityRegion(f.player);f.player.resetMasks();
        f.player.setHitpoints(1);require(combat.attack(f.player,goblin)==null,"Cannot begin real combat");
        // The goblin's own attack timer decides the lethal tick; advance real combat ticks until it lands.
        for(int tick=0;tick<30&&!f.player.isDead();tick++){combat.beforeMovement();combat.afterMovement();f.drain();if(!f.player.isDead())f.player.setHitpoints(1);}
        if(!f.player.isDead())System.out.println("[debug] status="+combat.status()+" engaged="+combat.engagedTarget(f.player)+" teleported="+f.player.hasTeleported()+" next="+f.player.getNextWorldTile()+" locked="+f.player.isLocked()+" active="+f.player.isActive()+" dead="+f.player.isDead()+" player="+f.player.getX()+","+f.player.getY()+","+f.player.getPlane()+" goblin="+goblin.getX()+","+goblin.getY()+","+goblin.getPlane()+" goblinDead="+goblin.isDead()+" goblinHp="+goblin.getHitpoints()+" force="+f.player.isNative950ForceMovementActive()+" hp="+f.player.getHitpoints());
        require(f.player.isDead()&&f.player.isLocked()&&!goblin.isDead(),"Goblin did not trigger player death");
    }
    private static void recover(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat) {
        for(int i=0;i<8;i++)combat.beforeMovement();
        require(!f.player.isDead()&&!f.player.isLocked(),"Death did not recover");
        // Round 4: an unsafe death now also hands the character to Death's office (wiki: "placed at
        // Death's office if there was wealth risked upon death"). This program is about the grave and
        // the reclaim chatbox, so it walks straight back out; that the office opened at all is proved
        // by Native950DeathPathAcceptance.
        leaveOffice(f.player);
        // Beside the grave, never on it: an NPC click on one's own tile would walk the player off the fight tile.
        f.player.setNextWorldTile(null);f.player.setLocation(STAND);World.updateEntityRegion(f.player);f.player.resetMasks();
        f.run(2);
    }
    /** Releases the Death's office an unsafe death now builds, so this program's world is the real one. */
    private static void leaveOffice(Player player) {
        Native950Instances.Instance office=Native950DeathsOffice.officeOf(player);
        if(office==null)return;
        Native950DeathsOffice.leaveIfInside(player);
        Native950Instances.release(office);
        require(Native950Instances.of(player)==null,"Death's office was not released");
    }
    private static String diag(Native950ProductionUiAcceptance.Fixture f,Native950NpcView view,NPC marker) {
        Player p=f.player;
        return "player="+p.getX()+","+p.getY()+","+p.getPlane()+" locked="+p.isLocked()+" dead="+p.isDead()+" next="+p.getNextWorldTile()+" skull="+p.hasSkull()
                +" marker="+(marker==null?"none":marker.getId()+"@"+marker.getX()+","+marker.getY()+" live="+World.containsNPC(marker)+" handles="+Native950Gravestones.handles(marker,1)
                +" near="+Native950Gravestones.near(p,marker)+" view="+view.canInteract(p,marker.getIndex()))+" dialogue="+p.getNative950Dialogues().interfaceId();
    }
    private static void move(Native950ProductionUiAcceptance.Fixture f,Native950NpcView view,int x,int y,int plane) {
        f.input.walking();f.player.resetWalkSteps();f.player.setNextWorldTile(null);f.player.setLocation(new WorldTile(x,y,plane));World.updateEntityRegion(f.player);
        f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(2);
        view.synchronize(f.player,f.channel,15,true);f.drain();
    }
    /** NPC option 1 is client opcode 60 (Native950Actions.NPC_OPCODES); payload modifier, index>>>8, index+128. */
    /** A real encrypted interface click on a component with no slot and no item (the HUD's own op). */
    private static void hudButton(Native950ProductionUiAcceptance.Fixture f,int face,int component,int option) {
        int hash=(face<<16)|component;int[] opcodes={18,122,89,100,81};
        ByteBuf b=Unpooled.buffer(10);b.writeByte((opcodes[option-1]+f.clientCipher.getAsInt())&255);
        b.writeMedium(0xffffff);
        b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);
        b.writeShort(65535);f.send(b);inputs++;
    }

    private static void npcClick(Native950ProductionUiAcceptance.Fixture f,NPC n,int option) {
        int[] opcodes={60,92,27,107,13,36};
        ByteBuf b=Unpooled.buffer(4);b.writeByte((opcodes[option-1]+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);f.send(b);inputs++;
    }
    private static Item charged(int id,int max,int left){Item item=new Item(id,1);item.setChargesData(new ChargesData(id,id,-1,max,left));item.generateUUID();return item;}
    private static Item augmented(){Item item=new Item(AUGMENTED_WHIP,1);InventionData data=new InventionData(0);data.setOriginalItemId(WHIP);item.setInventionData(data);item.generateUUID();return item;}
    private static UUID uuid(Item item){return Native950ItemState.capture(item).instanceId();}
    private static Native950DeathLedger.Row row(List<Native950DeathLedger.Row> rows,int id){for(Native950DeathLedger.Row r:rows)if(r.id==id)return r;throw new AssertionError("No row "+id);}
    private static Item find(Player p,int id){for(Item item:p.getInventory().items.getItems())if(item!=null&&item.getId()==id)return item;return null;}
    private static void require(boolean ok,String reason){if(!ok)throw new AssertionError(reason);checks++;}
}
