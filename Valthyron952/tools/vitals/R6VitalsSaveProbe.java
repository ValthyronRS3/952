package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Round 6 stream vitals: the survey's live repro on a COPY of the user's save
 * (temp/top50/r6/player-save-copy-2026-09-22-1147.950: Constitution 10, hp 10, Bronze 2h worn, coins,
 * Attack potion (3), Knife; Death holds Grimy tarromin and Grimy marrentill). A real Native950Session is
 * restored from it in a disposable directory (players/ is never touched), left alone for 120 ticks with
 * the production legacy restore task queued, then killed by a Lumbridge Man through the real melee loop
 * with live rolls, and followed through the respawn. Uses only APIs that existed at 029136b, so it runs
 * unchanged against the baseline and the branch.
 * Usage: R6VitalsSaveProbe &lt;950-flat-cache&gt; [save copy]
 */
public final class R6VitalsSaveProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        String save = args.length > 1 ? args[1] : "C:\\Users\\developer\\Desktop\\950RevTest\\temp\\top50\\r6\\player-save-copy-2026-09-22-1147.950";
        Path dir = Files.createTempDirectory("r6vitals");
        byte[] hash = MessageDigest.getInstance("SHA-256").digest("x".getBytes("US-ASCII"));
        StringBuilder name = new StringBuilder();
        for (byte b : hash) name.append(Character.forDigit((b >>> 4) & 15, 16)).append(Character.forDigit(b & 15, 16));
        Files.copy(Paths.get(save), dir.resolve(name + ".950"));
        final Native950SaveStore store = new Native950SaveStore(dir);
        Native950World.getInstance().execute(() -> { run(store); return null; }).get(300, TimeUnit.SECONDS);
        System.exit(0);
    }

    static final int[] IN = {9, 5, 0, 31}, OUT = {59, 55, 50, 81};
    static EmbeddedChannel channel;
    static Native950Session session;
    static Native950EntityFrames entities = new Native950EntityFrames();
    static Player p;
    static NPC man;
    static Native950MeleeCombat combat;
    static int tick;
    static StringBuilder messages = new StringBuilder();

    static void run(Native950SaveStore store) throws Exception {
        Native950Bindings table = Native950Bindings.tryLoad();
        Native950Save saved = store.load("x");
        Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(IN), new Native950Isaac(OUT), Thread.currentThread());
        channel = new EmbeddedChannel(transport);
        WorldTile home = new WorldTile(3220, 3248, 0);
        World.getRegion(home.getRegionId(), true);
        combat = new Native950MeleeCombat(Thread.currentThread());
        man = NPC.createNative950(7873, home, 1);
        World.addNative950Npc(man); World.updateEntityRegion(man);
        combat.register(man);
        WorldTile start = Native950MeleeReach.contactTiles(home, man.getSize()).get(0);
        p = Player.createNative950("x", start, channel);
        p.setActive(true); p.setRunning(true);
        Native950World.installVarpSink(p);
        World.addNative950Player(p, 1); World.updateEntityRegion(p); p.loadMapRegions();
        Native950World.SceneConfig scene = new Native950World.SceneConfig(p.getX(), p.getY(), p.getPlane(), 1, 7, Native950MapAreas.defaultAreaType(), 0, 0);
        NPC banker = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        Native950World.getInstance().addAuthoredNpc(banker, null, 0);
        session = new Native950Session(p, channel, transport, scene, Native950InstanceAcceptance.content(table), store, saved, banker);
        combat.attach(p);
        p.getAppearence().generateAppearenceData();
        Native950World.SceneConfig entry = new Native950World.SceneConfig(p.getX(), p.getY(), p.getPlane(), 1, 7,
                Native950MapAreas.areaTypeFor(p.getX(), p.getY(), scene.areaType), scene.hash1, scene.hash2);
        for (com.rs.network.protocol.modern950.Native950Packets.Packet packet : entities.admit(p, entry, Collections.singletonList(p))) channel.write(packet);
        p.consumeNative950MapRefresh();
        session.ready(entities);
        drain();
        World.queueRestoreHitPointsTask(); World.queueRestoreSkillsTask();
        say("logged in from the save copy (acceptAid=" + p.isAcceptingAid() + ", Death holds "
                + Native950DeathLedger.rows(p).size() + " rows)");
        for (int i = 1; i <= 120; i++) { step(); if (i % 20 == 0) say("idle, out of combat, " + (i * 0.6) + " s"); }
        // Unarmed, as in the survey: the Bronze 2h one-shots the Man (live defect D4, not this stream's).
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON, null); Native950MeleeGear.refreshLifeBonus(p);
        p.getInventory().addItem(new com.rs.game.item.Item(1307, 1)); // the 2h stays carried
        System.out.println("attack: " + combat.attack(p, man));
        for (int i = 0; i < 400 && !p.isDead(); i++) step();
        say("dead=" + p.isDead());
        WorldTile stoodUp = null;
        for (int i = 0; i < 20 && stoodUp == null; i++) { step(); if (!p.isDead() && !p.isLocked()) stoodUp = new WorldTile(p); }
        for (int i = 0; i < 6; i++) step();
        say("after respawn: stood up at " + (stoodUp == null ? "nowhere" : stoodUp.getX() + "," + stoodUp.getY())
                + ", office=" + (Native950DeathsOffice.officeOf(p) != null) + ", Death holds " + Native950DeathLedger.rows(p).size()
                + " rows, backpack " + p.getInventory().items.getUsedSlots() + " stacks");
    }

    static void say(String what) {
        System.out.println("[" + what + "] tick=" + tick + " hp=" + p.getHitpoints() + " (" + p.getHitpoints() * 10 + " LP) max="
                + p.getMaxHitpoints() + " constitution=" + p.getSkills().getLevel(Skills.HITPOINTS)
                + " tile=" + p.getX() + "," + p.getY() + "," + p.getPlane());
    }

    static void step() {
        tick++;
        WorldTasksManager.processTasks();
        session.tickInput();
        combat.beforeMovement();
        session.tickMove();
        man.processNative950Movement();
        combat.afterMovement();
        Native950Instances.Instance instance = Native950Instances.of(p);
        List<NPC> roster = instance == null || instance.released() ? Collections.<NPC>singletonList(man) : instance.npcs();
        entities.beginFrames(Collections.singletonList(p));
        session.tickFrame(entities, roster, Collections.singletonList(p));
        session.tickEnd();
        man.resetMasks();
        drain();
    }

    static void drain() {
        channel.flush(); channel.runPendingTasks(); Object m;
        while ((m = channel.readOutbound()) != null) ReferenceCountUtil.release(m);
    }
}
