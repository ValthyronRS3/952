package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import io.netty.buffer.ByteBuf;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Actual950 cache, retail Slayer tables, master dialogue, credited deaths and the reward shop in a
 * disposable world; no live accounts and no listeners.
 */
public final class Native950SlayerAcceptance {
    private static int ticks, packets, slayerStatUpdates, lastSlayerXp;
    private static final int CHICKEN = 41, BANSHEE = 1612, GARGOYLE = 1610, TURAEL = 8461;
    private static final int BIRDS = 5, BANSHEES = 38;
    private static final Map<EmbeddedChannel,Native950Isaac> ciphers = new java.util.IdentityHashMap<>();
    private Native950SlayerAcceptance() { }
    public static void main(String[] args) throws Exception {
        require(args.length == 1,"Usage: Native950SlayerAcceptance <950-flat-cache-directory>; run from Valthyron952");
        require(NativeCacheVerification.isEnforced(),"Keep cache verification enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> { run(); return null; }).get(180,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0,"World scheduler failure");
        System.out.println("PASS: actual950 Slayer pins, retail master/assignment tables, category-credited kills with wiki XP,"
                + " level and protective-gear gates, reward-shop cancel/block/prefer/extend, level-scaled XP purchase and isolated save restore; "
                + ticks + " combat ticks, " + packets + " encrypted native frames, " + slayerStatUpdates + " Slayer stat updates");
        System.out.println("LIMIT: verifies cache/state and encrypted native output, not client input routing/rendering or a live account.");
    }
    /**
     * npccombat (round 6): the master's pool is the static placed-and-admitted index, so Turael may roll
     * any of his populated families. This pins the weighted draw (and the silent prefer re-roll) onto
     * Birds - the family of the chicken this program fights - after proving Birds is in that pool, rather
     * than emptying the world to force it. The amount draw gets the middle of its range.
     */
    private static java.util.function.IntUnaryOperator pinTuraelBirds(Player player) {
        java.util.Set<Integer> pool = Native950Slayer.populatedCategories(player.getSkills().getLevelForXp(Skills.SLAYER));
        require(pool.contains(BIRDS),"Birds must be a placed, admitted Slayer family: " + pool);
        int birdsOffset = -1, weight = 0;
        for (Native950SlayerAssets.Assignment row : Native950Slayer.eligible(Native950Slayer.master(TURAEL),
                player.getSkills().getLevelForXp(Skills.SLAYER),player.getSkills().getCombatLevelWithSummoning(),pool,
                player.getNative950Slayer().blockedSet())) {
            if (row.categoryId == BIRDS) birdsOffset = weight;
            weight += row.weight;
        }
        require(birdsOffset >= 0,"Turael offers no Birds row");
        final int pinned = birdsOffset; final int[] draws = {0};
        return bound -> draws[0]++ < 2 ? pinned : bound / 2;
    }
    private static void run() throws Exception {
        require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(),"Fresh disposable JVM required");
        NPCCombatDefinitionsDataParser.init(); NPCStatsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();

        // --- cache pins and the loaded retail tables ---------------------------------------
        Native950Slayer.verifyCacheBindings();
        require(Native950SlayerAssets.verifyAll(),"Slayer cache pins do not match the running cache");
        require(Native950SlayerAssets.firstUnverified() == null,"Slayer cache pin mismatch");
        require(!Native950SlayerAssets.verified("npc",999999),"An unpinned npc id must never verify");
        require(!Native950SlayerAssets.verified("item",999999),"An unpinned item id must never verify");
        System.out.println("SLAYER TABLES " + Native950Slayer.tables());
        require(Native950SlayerAssets.categories().size() == 183,"Cache enum 1563 category table changed");
        require("Banshees".equals(Native950SlayerAssets.categoryName(BANSHEES)),"Category 38 is no longer Banshees");
        // The cache, not an English name list, owns the family of each creature (NPC param 50).
        require(categoryFromCache(BANSHEE) == BANSHEES,"Banshee 1612 param 50 is not the Banshees category");
        require(categoryFromCache(CHICKEN) == BIRDS,"Chicken 41 param 50 is not the Birds category");
        require(categoryFromCache(1) == 0,"Man 1 must carry no Slayer category");
        // The wiki values are tenths and are handed to Skills.addXp unrounded.
        require(sameXp(Native950SlayerAssets.baseXp(BANSHEE),29.2) && Native950SlayerAssets.slayerLevel(BANSHEE) == 15,
                "Banshee wiki Slayer XP/level changed");
        require(sameXp(Native950SlayerAssets.baseXp(GARGOYLE),197.4) && Native950SlayerAssets.slayerLevel(GARGOYLE) == 75,
                "Gargoyle wiki Slayer XP/level changed");
        require(sameXp(Native950SlayerAssets.baseXp(CHICKEN),19.4),"Chicken wiki Slayer XP changed");

        int verified = 0;
        for (Native950SlayerAssets.Master master : Native950SlayerAssets.masters().values()) {
            if (!master.enabled) continue;
            int id = master.npcId;
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7,id & 127);
            NPCDefinitions definition = raw == null ? null : NPCDefinitions.decodeStrict947(id,raw,null);
            // npccombat (round 6): identity is the 910 comparison OR a pinned wiki table that places
            // the master (Jacquelyn 27734 in Lumbridge) - the rule Native950Slayer itself applies.
            boolean valid = Native950Slayer.verifiedMaster(id,definition)
                    && Native950PlacedIdentities.admitted(id);
            if (valid) verified++;
            System.out.println("SLAYER MASTER " + id + " " + master.name + " combat" + master.combatRequirement
                    + " slayer" + master.slayerRequirement + " points" + master.pointsPerTask + " verified=" + valid);
            require(valid,"Master950 identity/menu is unavailable for " + master.name);
        }
        // npccombat (round 6): 14 - Jacquelyn is enabled (was 13 with her carried disabled).
        require(verified == 14,"Expected the 14 usable retail Slayer masters, found " + verified);

        WorldTile masterTile = new WorldTile(3219,3258,0);
        World.getRegion(masterTile.getRegionId(),true);
        require(World.isFloorFree(0,3219,3258,1),"Turael dev spawn tile is blocked");
        WorldTile playerTile = new WorldTile(3218,3258,0), targetTile = new WorldTile(3217,3258,0);
        require(World.isFloorFree(0,3218,3258,1) && World.isFloorFree(0,3217,3258,1),"Slayer probe combat tiles are blocked");
        EmbeddedChannel channel = channel(), restoredChannel = channel();
        NPC master = NPC.createNative950(TURAEL,masterTile,1), target = NPC.createNative950(CHICKEN,targetTile,1);
        NPC banshee = null, gargoyle = null;
        Player player = null;
        Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls() {
            public boolean accurate(long attack,long defence) { return true; }
            public int damage(int maximum) { return maximum; }
        });
        try {
            World.addNative950Npc(master); World.updateEntityRegion(master);
            World.addNative950Npc(target); World.updateEntityRegion(target); combat.register(target);
            require(combat.supports(target),"Current chicken profile unavailable");
            player = Player.createNative950("slayerprobe",playerTile,channel);
            player.setActive(true); World.addNative950Player(player,1); World.updateEntityRegion(player); player.loadMapRegions();
            Native950World.installVarpSink(player);
            player.setNative950Dialogues(new Native950Dialogues(player,channel,() -> {}));
            // Retail accuracy divides by the target's armour rating, so an Attack-1 probe would
            // need hundreds of ticks to finish a goblin. Give it the levels a Slayer probe has.
            player.getSkills().setLevelWithoutRefresh(Skills.ATTACK,20);
            player.getSkills().setLevelWithoutRefresh(Skills.STRENGTH,20);
            player.getSkills().setLevelWithoutRefresh(Skills.HITPOINTS,20); player.setHitpoints(200);
            combat.attach(player);
            int talk = -1;
            for (int option = 1; option <= 5; option++)
                if (Native950Slayer.isTalkOption(master.getNative950MenuOption(option))) talk = option;
            require(talk > 0 && Native950Slayer.handles(master,talk),"Actual master Talk-to menu was not routed");
            Native950Slayer.interact(player,master,talk);
            require(player.getDialogueManager().getDialogue() instanceof Native950SlayerDialogue,"Native master dialogue not opened");
            // npccombat (round 6): the pool is the static placed-and-admitted index, so Turael may roll
            // any of his populated families; pin the weighted draw onto Birds (the chicken below) and
            // prove the family is in that pool rather than emptying the world to force it.
            Native950Slayer.rollSource = pinTuraelBirds(player);
            try { player.getDialogueManager().continueDialogue(1188,8); }
            finally { Native950Slayer.rollSource = null; }
            require(player.getNative950Slayer().hasTask(),"Master failed to assign the populated Birds family");
            int initial = player.getNative950Slayer().remaining();
            // [[Module:Slayer assignments/Turael]]: Birds 10-20.
            require(initial >= 10 && initial <= 20,"Retail Turael Birds count range violated: " + initial);
            require(player.getNative950Slayer().categoryId() == BIRDS,"Assigned an unavailable family");
            require(player.getNative950Slayer().initialAmount() == initial,"Initial amount was not recorded for Extend");
            require(player.getNative950Slayer().description().toLowerCase().contains("birds"),"Task text is not the cache family name");
            player.getDialogueManager().continueDialogue(1186,8); drain(channel);

            double before = player.getSkills().getXp(Skills.SLAYER);
            Native950Slayer.onDeath(player,target);
            require(player.getSkills().getXp(Skills.SLAYER) == before,"A living NPC awarded Slayer XP");
            require(combat.attack(player,target) == null,"Native Slayer combat did not start");
            for (int count = 0; count < 200 && !target.isDead(); count++) tick(combat,player,target,channel);
            require(target.isDead(),"Native chicken encounter did not reach death");
            require(player.getNative950Slayer().remaining() == initial - 1,"Credited death did not decrement exactly once");
            double earned = player.getSkills().getXp(Skills.SLAYER);
            require(earned > before,"Matching credited kill awarded no Slayer XP");
            // The award is the wiki base XP through the account rate, never the old engine HP/10 (A1).
            require(earned - before >= Native950SlayerAssets.baseXp(CHICKEN),"Slayer XP is below the wiki base value");
            require(earned - before != target.getNative950CombatProfile().hp / 10.0,"Slayer XP still uses engine HP/10");
            require(slayerStatUpdates == 1 && lastSlayerXp == (int)earned,"Matching kill omitted authoritative encrypted Slayer XP");
            for (int count = 0; count < 100 && target.isDead(); count++) tick(combat,player,target,channel);
            require(!target.isDead(),"Chicken failed to respawn");
            require(player.getNative950Slayer().remaining() == initial - 1 && player.getSkills().getXp(Skills.SLAYER) == earned,
                    "Death display/respawn repeated Slayer reward");

            int[] empty = new int[28]; Arrays.fill(empty,-1);
            Native950Save base = new Native950Save("slayerprobe",3218,3258,0,empty,new int[28],new int[0],new int[0]);
            Native950Save saved = Native950PlayerBinder.capture(player,base,1234L);
            Path folder = Files.createTempDirectory("native950-slayer-acceptance-");
            Native950SaveStore store = new Native950SaveStore(folder); store.save(saved);
            Player restored = Player.createNative950("slayerprobe",playerTile,restoredChannel);
            Native950PlayerBinder.restore(restored,store.load("slayerprobe"));
            require(restored.getNative950Slayer().remaining() == initial - 1,"Remaining task did not survive save reload");
            require(restored.getSkills().getXp(Skills.SLAYER) == earned,"Slayer XP did not survive save reload");

            Map<String,Integer> oneLeft = new LinkedHashMap<>(); player.getNative950Slayer().writeSettings(oneLeft);
            oneLeft.put(Native950Slayer.REMAINING,1); player.getNative950Slayer().restore(oneLeft);
            player.setHitpoints(200);
            require(combat.attack(player,target) == null,"Respawned task NPC could not be attacked");
            for (int count = 0; count < 100 && !target.isDead(); count++) tick(combat,player,target,channel);
            require(target.isDead() && !player.getNative950Slayer().hasTask() && player.getNative950Slayer().completed() == 1,
                    "Final credited task kill did not complete once");
            require(player.getNative950Slayer().points() == 0 && player.getNative950Slayer().streak() == 0,
                    "Turael awarded unsupported points/streak");
            drain(channel); drain(restoredChannel);
            require(slayerStatUpdates == 2 && lastSlayerXp == (int)player.getSkills().getXp(Skills.SLAYER),
                    "Completion omitted authoritative encrypted Slayer XP");

            // --- level and protective-gear attack gates ------------------------------------
            WorldTile bansheeTile = freeTile(2,masterTile,playerTile,targetTile);
            WorldTile gargoyleTile = freeTile(3,masterTile,playerTile,targetTile,bansheeTile);
            banshee = NPC.createNative950(BANSHEE,bansheeTile,2);
            World.addNative950Npc(banshee); World.updateEntityRegion(banshee); combat.register(banshee);
            gargoyle = NPC.createNative950(GARGOYLE,gargoyleTile,3);
            World.addNative950Npc(gargoyle); World.updateEntityRegion(gargoyle); combat.register(gargoyle);
            require(combat.supports(banshee) && combat.supports(gargoyle),"Banshee/Gargoyle melee profiles unavailable");
            setSlayer(player,14);
            String refusal = Native950Slayer.attackRefusal(player,banshee);
            require(refusal != null && refusal.contains("Slayer level 15"),"Banshee is not gated at Slayer 15: " + refusal);
            setSlayer(player,15);
            refusal = Native950Slayer.attackRefusal(player,banshee);
            require(refusal != null && refusal.toLowerCase().contains("earmuffs"),"Banshee protective gear is not enforced: " + refusal);
            player.getEquipment().getItems().set(0,new com.rs.game.item.Item(4166,1));
            require(Native950Slayer.attackRefusal(player,banshee) == null,"Earmuffs did not satisfy the Banshee gate");
            player.getEquipment().getItems().set(0,new com.rs.game.item.Item(13263,1));
            require(Native950Slayer.attackRefusal(player,banshee) == null,"Slayer helmet did not substitute for earmuffs");
            player.getEquipment().getItems().set(0,null);
            setSlayer(player,74);
            require(Native950Slayer.attackRefusal(player,gargoyle) != null,"Gargoyle is not gated at Slayer 75");
            setSlayer(player,75);
            require(Native950Slayer.attackRefusal(player,gargoyle) == null,"Gargoyle has no protective requirement");
            String finishing = Native950Slayer.finishingRefusal(player,GARGOYLE);
            require(finishing != null && finishing.toLowerCase().contains("rock hammer"),"Gargoyle finishing item not required");
            player.getInventory().addItem(4162,1);
            require(Native950Slayer.finishingRefusal(player,GARGOYLE) == null,"Carried rock hammer did not satisfy the gate");
            require(Native950Slayer.finishingRefusal(player,CHICKEN) == null,"An ordinary creature must need no finishing item");
            // A gear-refused creature never credits a task, even with the right category.
            player.getInventory().deleteItem(4162,1);
            setSlayer(player,120);
            Map<String,Integer> bansheeTask = new LinkedHashMap<>();
            bansheeTask.put(Native950Slayer.TASK,BANSHEES); bansheeTask.put(Native950Slayer.MASTER,8464);
            bansheeTask.put(Native950Slayer.REMAINING,50); bansheeTask.put(Native950Slayer.COMPLETED,0);
            bansheeTask.put(Native950Slayer.STREAK,0); bansheeTask.put(Native950Slayer.POINTS,0);
            player.getNative950Slayer().restore(bansheeTask);
            require(player.getNative950Slayer().hasTask() && player.getNative950Slayer().categoryId() == BANSHEES,
                    "A retail Mazchna Banshees tuple was rejected");
            double guarded = player.getSkills().getXp(Skills.SLAYER);
            Native950Slayer.onDeath(player,banshee);
            require(player.getSkills().getXp(Skills.SLAYER) == guarded && player.getNative950Slayer().remaining() == 50,
                    "An unequipped Banshee kill was credited");

            // --- reward shop on the bound chatbox ------------------------------------------
            setSlayer(player,1);
            Map<String,Integer> rich = new LinkedHashMap<>(); player.getNative950Slayer().writeSettings(rich);
            rich.put(Native950Slayer.POINTS,430); rich.put(Native950Slayer.COMPLETED,12); rich.put(Native950Slayer.STREAK,9);
            player.getNative950Slayer().restore(rich);
            require(player.getNative950Slayer().points() == 430,"Reward-shop fixture points were not restored");
            reward(player,master,talk,8,8); // Rewards -> Cancel -> confirm.
            require(!player.getNative950Slayer().hasTask() && player.getNative950Slayer().points() == 400
                    && player.getNative950Slayer().streak() == 9 && player.getNative950Slayer().completed() == 12,
                    "Confirmed paid cancel damaged progress");
            player.getDialogueManager().continueDialogue(1186,8);
            // Level-scaled Slayer XP purchase: 250 base XP at Slayer 1 ([[Slayer Rewards]]).
            before = player.getSkills().getXp(Skills.SLAYER);
            reward(player,master,talk,28,8);
            player.getDialogueManager().continueDialogue(1188,8); // Confirm the purchase.
            require(player.getNative950Slayer().points() == 0,"Confirmed XP purchase did not debit 400 points");
            require(player.getSkills().getXp(Skills.SLAYER) - before >= 250,"Level1 XP purchase paid less than 250 base XP");
            require(player.getSkills().getXp(Skills.SLAYER) - before < 2000,"Level1 XP purchase paid the level35 amount");
            earned = player.getSkills().getXp(Skills.SLAYER);
            player.getDialogueManager().continueDialogue(1186,8);
            reward(player,master,talk,28,8);
            player.getDialogueManager().continueDialogue(1188,8); // Confirm the purchase.
            require(player.getSkills().getXp(Skills.SLAYER) == earned,"A pointless XP purchase still paid out");
            player.getDialogueManager().continueDialogue(1186,8);
            require(Native950Slayer.purchasedExperience(1) == 250 && Native950Slayer.purchasedExperience(35) == 10000
                    && Native950Slayer.purchasedExperience(34) == 9026,"XP reward breakdown table changed");

            // Block, prefer and extend, each confirmed before any points move. QUICKWINS: list slots are one per 50
            // quest points (wiki); this fixture has completed no quests, so it is given the 400-point maximum.
            Native950Slayer.questPointSource = ignored -> 400;
            rich.put(Native950Slayer.POINTS,500); rich.put(Native950Slayer.TASK,BANSHEES);
            rich.put(Native950Slayer.MASTER,8464); rich.put(Native950Slayer.REMAINING,50);
            player.getNative950Slayer().restore(rich);
            reward(player,master,talk,13,13); // Rewards -> Block -> decline.
            require(player.getNative950Slayer().points() == 500 && player.getNative950Slayer().hasTask(),
                    "Block spent points before confirmation");
            player.getDialogueManager().continueDialogue(1186,8);
            reward(player,master,talk,18,8); // Rewards -> Prefer -> confirm.
            require(player.getNative950Slayer().points() == 400 && player.getNative950Slayer().preferredSet().contains(BANSHEES)
                    && player.getNative950Slayer().hasTask(),"Confirmed Prefer did not charge 100 and keep the task");
            player.getDialogueManager().continueDialogue(1186,8);
            reward(player,master,talk,23,8); // Rewards -> Extend -> confirm.
            require(player.getNative950Slayer().points() == 370 && player.getNative950Slayer().remaining() == 60
                    && player.getNative950Slayer().extended(),"Extend did not add 20% of the initial amount for 30 points");
            player.getDialogueManager().continueDialogue(1186,8);
            reward(player,master,talk,23,8);
            require(player.getNative950Slayer().remaining() == 60 && player.getNative950Slayer().points() == 370,
                    "A second Extend was accepted");
            player.getDialogueManager().continueDialogue(1186,8);
            reward(player,master,talk,13,8); // Rewards -> Block -> confirm.
            require(player.getNative950Slayer().points() == 270 && !player.getNative950Slayer().hasTask()
                    && player.getNative950Slayer().blockedSet().contains(BANSHEES),"Confirmed Block did not clear the task");
            player.getDialogueManager().continueDialogue(1186,8);

            // Turael's free replacement resets the streak ([[Slayer Masters]]).
            rich.put(Native950Slayer.TASK,BANSHEES); rich.put(Native950Slayer.MASTER,8464);
            rich.put(Native950Slayer.REMAINING,50); rich.put(Native950Slayer.STREAK,9);
            player.getNative950Slayer().restore(rich);
            require(player.getNative950Slayer().blockedSet().contains(BANSHEES),
                    "A settings restore must not clear the reward-shop lists");
            Native950Slayer.interact(player,master,talk);
            player.getDialogueManager().continueDialogue(1188,23); // "Give me an easier assignment."
            // npccombat (round 6): the replacement rolls the static pool too; pin it onto Birds.
            Native950Slayer.rollSource = pinTuraelBirds(player);
            try { player.getDialogueManager().continueDialogue(1188,8); } // Confirm.
            finally { Native950Slayer.rollSource = null; }
            require(player.getNative950Slayer().categoryId() == BIRDS,"Turael did not replace the task with one of his own");
            require(player.getNative950Slayer().streak() == 0,"A Turael replacement did not reset the task streak");
            player.getDialogueManager().continueDialogue(1186,8);

            // --- version5 persistence of the reward-shop lists -------------------------------
            store.save(Native950PlayerBinder.capture(player,base,1235L));
            Native950PlayerBinder.restore(restored,store.load("slayerprobe"));
            require(restored.getNative950Slayer().blockedSet().contains(BANSHEES),"Blocked list did not survive the save");
            require(restored.getNative950Slayer().preferredSet().contains(BANSHEES),"Preferred list did not survive the save");
            require(restored.getNative950Slayer().categoryId() == player.getNative950Slayer().categoryId()
                    && restored.getNative950Slayer().remaining() == player.getNative950Slayer().remaining(),
                    "Replacement task did not survive the save");

            // --- enchanted gem / ring of slaying report the task ------------------------------
            require(Native950Slayer.handlesItem(4155,"Kills-left") && Native950Slayer.handlesItem(13281,"Kills-left")
                    && !Native950Slayer.handlesItem(4155,"Drop") && !Native950Slayer.handlesItem(995,"Kills-left"),
                    "Task-progress item options are not routed");
            drain(channel);drain(restoredChannel);
        } finally {
            if (player != null) {combat.detach(player);World.removeNative950Player(player);}
            combat.clear();
            if (gargoyle != null) World.removeNative950Npc(gargoyle);
            if (banshee != null) World.removeNative950Npc(banshee);
            World.removeNative950Npc(target);World.removeNative950Npc(master);
            channel.finishAndReleaseAll();restoredChannel.finishAndReleaseAll();
        }
        require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(),"Disposable registry cleanup failed");
    }
    private static int categoryFromCache(int npcId) {
        byte[] raw = Cache.STORE.getIndexes()[18].getFile(npcId >>> 7,npcId & 127);
        NPCDefinitions definition = raw == null ? null : NPCDefinitions.decodeStrict947(npcId,raw,null);
        Object param = definition == null || definition.clientScriptData == null ? null : definition.clientScriptData.get(50);
        return param instanceof Integer ? (Integer)param : 0;
    }
    private static void setSlayer(Player player,int level) {
        player.getSkills().setXpWithoutRefresh(Skills.SLAYER,Skills.getXPForLevel(Skills.SLAYER,level));
        player.getSkills().setLevelWithoutRefresh(Skills.SLAYER,level);
    }
    /** A clear size x size block inside the already loaded Lumbridge region, away from the fixture. */
    private static WorldTile freeTile(int size,WorldTile... occupied) {
        for (int y = 3245; y <= 3260; y++)
            for (int x = 3200; x <= 3255; x++) {
                if (!World.isFloorFree(0,x,y,size)) continue;
                boolean clash = false;
                for (WorldTile taken : occupied)
                    if (Math.abs(taken.getX() - x) <= size + 1 && Math.abs(taken.getY() - y) <= size + 1) clash = true;
                if (!clash) return new WorldTile(x,y,0);
            }
        throw new IllegalStateException("No free " + size + "x" + size + " probe block in the loaded region");
    }
    private static void reward(Player player,NPC master,int talk,int entry,int confirm) {
        Native950Slayer.interact(player,master,talk);
        player.getDialogueManager().continueDialogue(1188,18); // "Rewards and task management."
        player.getDialogueManager().continueDialogue(1188,entry);
        player.getDialogueManager().continueDialogue(1188,confirm);
    }
    private static void tick(Native950MeleeCombat combat,Player player,NPC target,EmbeddedChannel channel) {
        ticks++;combat.beforeMovement();player.processMovement();target.processNative950Movement();combat.afterMovement();
        player.resetMasks();target.resetMasks();drain(channel);
    }
    private static EmbeddedChannel channel() {
        int[] in = {9,5,0,8}, out = {59,55,50,58};
        EmbeddedChannel channel = new EmbeddedChannel(new Native950GameTransport(
                new Native950Isaac(in),new Native950Isaac(out),Thread.currentThread()));
        ciphers.put(channel,new Native950Isaac(out));return channel;
    }
    private static void drain(EmbeddedChannel channel) {
        channel.flush();channel.runPendingTasks();Object message;
        Native950Isaac cipher = ciphers.get(channel);
        while ((message = channel.readOutbound()) != null) {
            try {
                require(message instanceof ByteBuf,"Native transport did not emit bytes");
                ByteBuf bytes = (ByteBuf)message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket candidate : ServerPacket.values()) if (candidate.opcode() == opcode) {kind=candidate;break;}
                    require(kind != null,"Unknown encrypted native output opcode " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte(); else if (length == -2) length = bytes.readUnsignedShort();
                    require(length >= 0 && length <= bytes.readableBytes(),"Native output frame length mismatch");
                    byte[] body = new byte[length];bytes.readBytes(body);packets++;
                    if (kind == ServerPacket.UPDATE_STAT && ((-body[0]) & 255) == Skills.SLAYER) {
                        require(length == 6,"Slayer stat frame width changed");slayerStatUpdates++;
                        lastSlayerXp = ((body[2]&255)<<24)|((body[3]&255)<<16)|((body[4]&255)<<8)|(body[5]&255);
                    }
                }
            } finally {ReferenceCountUtil.release(message);}
        }
        channel.checkException();require(channel.isActive(),"Native packet channel closed");
        require(channel.pipeline().get(Native950GameTransport.class).terminalFailure()==null,"Native transport failure");
    }
    private static boolean sameXp(double actual,double wiki){return Math.abs(actual-wiki)<1.0E-9;}

    private static void require(boolean value,String message) {if (!value) throw new IllegalStateException(message);}
}
