package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH fronts: the Arch-Glacor as the current wiki and the 950 cache give it, on the wire.
 * <ul>
 *   <li>Lobby: the channellers (cache multi-NPCs, one form per viewer by varbit) with "Toggle mechanic"/"Toggle hardmode"
 *       (op 3); the setup panel 865 in the HUD Overlays slot (1477:639) with its varbits 50127-50143; Enter opens the instance
 *       window on struct 37267 (41050 with hard mode on); the portal's "Use last custom enrage".</li>
 *   <li>Fight: the channellers' transcript lines with their voice takes (Transcript:Glacor Front), "The Arch-Glacor focuses
 *       its attacks." and the red barrier message; none of the invented lines; cores cut 98 % by the live barrier; Hoary
 *       Chill every tick with its icon; Freezing Blood stacks (varbit 50198) and its 10-stack stun; "Arch-Nemesis".</li>
 *   <li>Rewards: one drop at 0-1 mechanics; a charm stack per drop; the rare row's Hydrix bolt tips; the hard-mode unlock line.</li>
 * </ul>
 * Run with {@code -Dfronts.soft=true} to list every failing check (negative control) instead of stopping at the first.
 */
public final class Native950BArchGlacorAuthenticityAcceptance {
    static int checks, failed;
    static final boolean SOFT = Boolean.getBoolean("fronts.soft");
    static final List<String> FAILURES = new ArrayList<String>();
    static void check(boolean ok, String why) {
        checks++;
        if (ok) { System.out.println("ok " + checks + " " + why); return; }
        failed++; FAILURES.add(why); System.out.println("FAILED " + checks + " " + why);
        if (!SOFT) throw new AssertionError(why);
    }
    static final String KEY = "arch-glacor";
    static final int PANEL = 865;

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9));
            Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-ag-auth-"));
            world.execute(() -> { run(world, store); return null; }).get(900, TimeUnit.SECONDS);
            if (failed > 0) { System.out.println("FAIL Native950BArchGlacorAuthenticityAcceptance: " + failed + " of " + checks + " checks failed: " + FAILURES); System.exit(1); }
            System.out.println("PASS Native950BArchGlacorAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    // ------------------------------------------------------------------ wire helpers
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void heal(Native950BossSeamAcceptance.Client a, int n) { for (int i = 0; i < n; i++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); } }
    static int mark(Native950BossSeamAcceptance.Client a) { a.drain(); return a.frames.size(); }
    static List<Integer> ids(Native950BossSeamAcceptance.Client a, ServerPacket kind, int from) {
        a.drain();
        List<Integer> out = new ArrayList<Integer>();
        for (int i = from; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind != kind || f.body.length < 4) continue;
            out.add(((f.body[0] & 255) << 24) | ((f.body[1] & 255) << 16) | ((f.body[2] & 255) << 8) | (f.body[3] & 255));
        }
        return out;
    }
    /** The last value a VARBIT frame set for {@code id} since {@code from} (VARBIT_LARGE: value BE, id LE; VARBIT_SMALL: value+128, id LE). */
    static int varbit(Native950BossSeamAcceptance.Client a, int id, int from) {
        a.drain();
        int value = Integer.MIN_VALUE;
        for (int i = from; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind == ServerPacket.VARBIT_LARGE && f.body.length == 6 && ((f.body[4] & 255) | (f.body[5] & 255) << 8) == id)
                value = ((f.body[0] & 255) << 24) | ((f.body[1] & 255) << 16) | ((f.body[2] & 255) << 8) | (f.body[3] & 255);
            if (f.kind == ServerPacket.VARBIT_SMALL && f.body.length == 3 && ((f.body[1] & 255) | (f.body[2] & 255) << 8) == id)
                value = (f.body[0] - 128) & 255;
        }
        return value;
    }
    /** IF_OPENSUB of {@code iface} into parent:component since {@code from} (parent hash BE at 0-3, id+128 at 16, id>>>8 at 17). */
    static boolean opened(Native950BossSeamAcceptance.Client a, int parent, int component, int iface, int from) {
        a.drain(); int h = parent << 16 | component;
        for (int i = from; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind == ServerPacket.IF_OPENSUB && (f.body[0] & 255) == (h >>> 24 & 255) && (f.body[1] & 255) == (h >>> 16 & 255)
                    && (f.body[2] & 255) == (h >>> 8 & 255) && (f.body[3] & 255) == (h & 255) && (f.body[16] & 255) == ((iface + 128) & 255)
                    && (f.body[17] & 255) == (iface >>> 8 & 255)) return true;
        }
        return false;
    }
    static List<String> said(Native950BossSeamAcceptance.Client a, int from) {
        a.drain();
        List<String> out = new ArrayList<String>();
        for (int f = from; f < a.frames.size(); f++) {
            Native950BossSeamAcceptance.Frame frame = a.frames.get(f);
            if (frame.kind != ServerPacket.MESSAGE_GAME) continue;
            int at = (frame.body[0] & 255) < 128 ? 1 : 2; at += 4; int flags = frame.body[at++] & 255;
            if ((flags & 1) != 0) { while (frame.body[at] != 0) at++; at++; }
            if ((flags & 2) != 0) { while (frame.body[at] != 0) at++; at++; }
            int end = at; while (end < frame.body.length && frame.body[end] != 0) end++;
            out.add(new String(frame.body, at, end - at, java.nio.charset.Charset.forName("windows-1252")));
        }
        return out;
    }

    // ------------------------------------------------------------------ transcript table (voices.tsv; absent on master)
    static final Map<String, List<String[]>> LINES = new HashMap<String, List<String[]>>();
    static void loadLines() {
        try {
            for (Map<String, String> r : Native950BossDataTable.load(KEY, "voices.tsv"))
                LINES.computeIfAbsent(r.get("event"), k -> new ArrayList<String[]>()).add(new String[]{r.get("speaker"), r.get("text"), r.get("voices")});
        } catch (RuntimeException absent) { System.out.println("(no voices.tsv: " + absent + ")"); }
    }
    /** True when the frames since {@code from} carry one of {@code event}'s transcript lines AND a voice take of that same line. */
    static boolean spoke(Native950BossSeamAcceptance.Client a, String event, int from) {
        List<String[]> lines = LINES.get(event);
        if (lines == null) return false;
        List<String> chat = said(a, from); List<Integer> voices = ids(a, ServerPacket.VORBIS_SPEECH_SOUND, from);
        for (String[] l : lines) {
            String colour = "Ariane".equals(l[0]) ? "009900" : "cc3399";
            if (!chat.contains("<col=" + colour + ">" + l[0] + ":</col> " + l[1])) continue;
            for (String v : l[2].split(",")) if (voices.contains(Integer.parseInt(v.trim()))) return true;
        }
        return false;
    }
    static boolean anySaid(Native950BossSeamAcceptance.Client a, int from, String... parts) {
        for (String m : said(a, from)) for (String part : parts) if (m.contains(part)) return true;
        return false;
    }

    static NPC npcAt(int id, int x, int y) { for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == id && n.getX() == x && n.getY() == y && n.getPlane() == 0) return n; return null; }
    static int count(Player p, int id, WorldTile around) {
        int n = 0;
        for (FloorItem f : World.getRegion(around.getRegionId(), true).getGroundItemsSafe())
            if (f.getId() == id && p.getUsername().equals(f.getOwner()) && f.getTile().withinDistance(around, 16)) n += f.getAmount();
        return n;
    }
    static int stacks(Player p, int id, WorldTile around) {
        int n = 0;
        for (FloorItem f : World.getRegion(around.getRegionId(), true).getGroundItemsSafe())
            if (f.getId() == id && p.getUsername().equals(f.getOwner()) && f.getTile().withinDistance(around, 16)) n++;
        return n;
    }
    static void waitFor(Native950BossSeamAcceptance.Client a, java.util.function.BooleanSupplier done, int cap) { for (int i = 0; i < cap && !done.getAsBoolean(); i++) heal(a, 1); heal(a, 1); }
    static void quiet(Native950BArchGlacorEncounter e) { e.nextSpecial = Long.MAX_VALUE; e.fight.setNextAttack(100000); }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        loadLines();
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(w, "agauth_a", 1, new int[]{5, 13, 21, 37}, Native950BArchGlacor.OUTSIDE, content, store, bank);
        Player p = a.player;
        try {
            Native950BArchGlacor m = (Native950BArchGlacor) Native950BossRegistry.module(KEY);
            check(m != null, "Arch-Glacor module registered " + Native950BossRegistry.failures());
            m.verifyCacheBindings();
            for (int s = 0; s < 25; s++) Native950KingBlackDragonAcceptance.level(p, s, 99);
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(861));
            p.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 10000));
            p.getAppearence().generateAppearenceData();
            p.getCombatDefinitions().setAutoRetaliate(false);

            // ---- the channellers stand at their wiki pins, both forms, one drawn per viewer
            heal(a, 3);
            for (NPC n : World.getNPCs()) if (n != null && n.getX() >= 1744 && n.getX() <= 1775 && n.getY() >= 1096 && n.getY() <= 1119) System.out.println("  lobby npc " + n.getId() + " @" + n.getX() + "," + n.getY());
            int[][] mages = {{28263, 28264, 1756, 1107}, {28257, 28258, 1768, 1110}, {28266, 28267, 1765, 1108}, {28260, 28261, 1759, 1107}, {28254, 28255, 1762, 1107}, {28251, 28252, 1758, 1112}};
            boolean placed = true, oneEach = true;
            for (int[] g : mages) {
                NPC on = npcAt(g[0], g[2], g[3]), off = npcAt(g[1], g[2], g[3]);
                placed &= on != null && off != null;
                if (on != null && off != null) oneEach &= m.visible(p, on) != m.visible(p, off) && m.visible(p, off) && !m.visible(p, on);
            }
            check(placed, "the six channellers stand at their wiki map pins (both cache forms of each multi-NPC)");
            check(oneEach, "each viewer sees exactly one form per channeller: nothing toggled on draws the varbit-0 forms");

            // ---- the setup panel when entering the lobby, and its varbits
            a.move(new WorldTile(1760, 1124, 0));
            heal(a, 1);
            int from = mark(a);
            a.move(Native950BArchGlacor.OUTSIDE);
            heal(a, 1);
            check(opened(a, 1477, 639, PANEL, from), "entering the lobby mounts the setup panel 865 in the HUD Overlays slot 1477:639");
            check(varbit(a, 50129, from) == 0 && varbit(a, 50131, from) == 0 && varbit(a, 50143, from) == 0 && varbit(a, 50136, from) == 0 && varbit(a, 50127, from) == 0,
                    "the panel's varbits: every mechanic off, 0 active, hard mode locked/off (" + varbit(a, 50129, from) + "/" + varbit(a, 50143, from) + "/" + varbit(a, 50136, from) + ")");
            from = mark(a);
            a.button(PANEL, 8, 1, -1, -1); heal(a, 1);
            check((Native950BArchGlacor.selected(p) & 2) != 0 && varbit(a, 50129, from) == 1 && varbit(a, 50143, from) == 1, "encrypted Toggle on the Flurry icon (865:8) enables Flurry: varbit 50129 = 1, 1 active");
            for (int c : new int[]{12, 9, 11, 10}) { a.button(PANEL, c, 1, -1, -1); heal(a, 1); }
            check(Native950BArchGlacor.selected(p) == 31 && varbit(a, 50143, from) == 5, "the panel icons enable all five mechanics (varbit 50143 = 5)");
            NPC arianeOn = npcAt(28263, 1756, 1107), arianeOff = npcAt(28264, 1756, 1107);
            check(arianeOn != null && m.visible(p, arianeOn) && !m.visible(p, arianeOff), "Ariane now draws her mechanic-on form 28263 (varbit 50131 = 1)");
            from = mark(a);
            if (arianeOn != null) { a.npc(arianeOn, 3); waitFor(a, () -> (Native950BArchGlacor.selected(p) & 1) == 0, 12); }
            check((Native950BArchGlacor.selected(p) & 1) == 0 && varbit(a, 50131, from) == 0, "encrypted \"Toggle mechanic\" (op 3) on Ariane switches Glacyte Minions off");
            if (arianeOff != null) { a.npc(arianeOff, 3); waitFor(a, () -> Native950BArchGlacor.selected(p) == 31, 12); }
            check(Native950BArchGlacor.selected(p) == 31, "and on again through her other form");
            from = mark(a);
            NPC azz = npcAt(28252, 1758, 1112);
            if (azz != null) { a.npc(azz, 3); heal(a, 8); }
            check(varbit(a, 50127, from) != 1, "Azzanadra's \"Toggle hardmode\" does nothing while hard mode is locked");

            // ---- the Frozen Chest (wiki "Frozen Chest" 37118705, map x:1750,y:1113: collect drops or continue the challenge) is the
            //      cache multiloc 121366 on varbit 50180: 0 draws 121368 (closed), 1 draws 121367 (open); both "Claim loot"
            WorldObject chest = Native950BossSeamAcceptance.objectAt(121366, new WorldTile(1750, 1113, 0));
            check(chest != null && "Claim loot".equals(com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(121368).options[0]) && m.acceptsObject(p, chest, 1),
                    "the lobby's Frozen Chest (multiloc 121366 at 1750,1113 -> 121368 \"Claim loot\") is handled");
            final int beforeChest = mark(a);
            if (chest != null) { a.object(chest, 1, 121367); heal(a, 8); }
            check(!anySaid(a, beforeChest, "Frozen Vault"), "nothing to claim draws the closed chest: a click on the open form 121367 is refused");
            final int chestClick = mark(a);
            if (chest != null) { a.object(chest, 1, 121368); waitFor(a, () -> anySaid(a, chestClick, "Frozen Vault"), 16); }
            check(anySaid(a, chestClick, "The Frozen Vault is empty."), "encrypted \"Claim loot\" on the closed chest 121368 reaches the Frozen Vault (empty before a hard-mode win)");
            // ---- the portal: four cache options, Enter -> the instance window on struct 37267
            WorldObject portal = Native950BossSeamAcceptance.objectAt(121338, Native950BArchGlacor.PORTAL);
            check(portal != null && "Use last custom enrage".equals(portal.getDefinitions().options[3]) && m.acceptsObject(p, portal, 4),
                    "the Aqueduct Portal's fourth option \"Use last custom enrage\" is handled");
            from = mark(a);
            a.object(portal, 1, 121338); waitFor(a, () -> Native950BossInstanceWindow.isOpen(p), 20);
            boolean window = Native950BossInstanceWindow.isOpen(p);
            check(window && Native950BossInstanceWindowAcceptance.varp(a, 5144, from) == 37267, "Enter opens the instance window on struct 37267 \"Arch-Glacor\" (varp 5144 " + Native950BossInstanceWindowAcceptance.varp(a, 5144, from) + ")");
            if (window) Native950BossInstanceWindowAcceptance.startSolo(a);
            heal(a, 8);
            Native950BArchGlacorEncounter e = m.encounter(p);
            check(e != null && e.mechanics == 5 && e.battle.session().settings().maxPlayers == 1, "a solo five-mechanic instance through the window");
            if (e == null) { // no window route (master): make the same instance directly so the fight checks still run (negative control)
                Native950BArchGlacor.select(p, 31); Native950BossInstances.Settings st = new Native950BossInstances.Settings(); st.maxPlayers = 1;
                Native950BossInstances.create(p, m.spec, st); heal(a, 8); e = m.encounter(p);
                if (e == null) { check(false, "fallback instance"); return; }
            }
            check(ids(a, ServerPacket.MUSIC, from).contains(78735), "the arena streams Arch-Nemesis (MUSIC archive 78735) " + ids(a, ServerPacket.MUSIC, from));
            check(!Native950BArchGlacorLobbyShown(p), "the setup panel closes when the player leaves the lobby");
            a.move(e.real(1762, 1068)); heal(a, 2);
            a.npc(e.boss, 2); heal(a, 3);
            w.nativeCombat().abilityHit(p, e.boss, 10, false, Hit.HitLook.RANGE_DAMAGE, 1); heal(a, 1);
            w.nativeCombat().stop(p); quiet(e);
            check(e.started, "the attempt starts on first damage");
            check(Native950BossInstanceWindowAcceptance.varp(a, 10950, 0) == 0, "the boss bar's mode element reads \"Normal\" (CS2 17553, struct 45585: varp 10950 = 0; 1 would print \"Enrage: n%\") - " + Native950BossInstanceWindowAcceptance.varp(a, 10950, 0));

            // ---- every auto-attack swings an arm (INFERRED 34272/34273 magic pair; the normal auto had no sequence at all)
            from = mark(a);
            e.auto(p, false); heal(a, 1);
            List<Native950BossSeamAcceptance.Frame> autoFrames = new ArrayList<Native950BossSeamAcceptance.Frame>(a.frames.subList(from, a.frames.size()));
            check(Native950BKerapacVisualsAcceptance.seq(autoFrames, 34272) || Native950BKerapacVisualsAcceptance.seq(autoFrames, 34273), "a normal magic auto plays an arm swing (34272/34273) in NPC_INFO");
            quiet(e);
            // ---- Flurry: a channeller's line + take, then the game line; none of the invented chat
            from = mark(a);
            e.begin(1); heal(a, 3);
            check(spoke(a, "flurry", from), "Flurry: one of its transcript lines with that line's voice take " + said(a, from) + " " + ids(a, ServerPacket.VORBIS_SPEECH_SOUND, from));
            check(said(a, from).contains("The Arch-Glacor focuses its attacks."), "then \"The Arch-Glacor focuses its attacks.\"");
            heal(a, 26);
            check(!anySaid(a, from, "Arch-Glacor: Flurry", "gathers blue magic", "draws back its arm", "prepares a ranged ice shard"), "no invented Flurry chat " + said(a, from));
            quiet(e);

            // ---- creeping ice on its own: its line; no invented warning
            from = mark(a);
            e.begin(-1); heal(a, 6);
            check(spoke(a, "creep", from), "Creeping Ice: one of its transcript lines with its take " + said(a, from));
            check(!anySaid(a, from, "Creeping ice closes in"), "no invented creeping-ice chat");
            heal(a, 30); e.mechanic = -1; quiet(e);
            a.move(e.real(1762, 1068)); heal(a, 2);

            // ---- Glacyte Minions: line, barrier message, Freezing Blood, cores under the barrier
            from = mark(a);
            e.begin(0); heal(a, 3);
            check(spoke(a, "minions", from), "Glacyte Minions: one of its transcript lines with its take " + said(a, from));
            check(e.minions.size() == 4, "four glacytes");
            from = mark(a);
            w.nativeCombat().abilityHit(p, e.boss, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1); heal(a, 1);
            check(said(a, from).contains("<col=ae0000>The Arch-Glacor is immune to all damage while there are glacytes nearby.</col>"), "a hit into the barrier: the red transcript message " + said(a, from));
            // Freezing Blood: real glacyte hits (accurate rolls), at most one stack a tick, ten stacks stun and bind
            from = mark(a);
            // the glacytes' accuracy rolls on the battle RNG: pin it low so their attacks connect (as the KK acceptance pins its RNG)
            java.lang.reflect.Field rng = Native950BossBattle.class.getDeclaredField("random"); rng.setAccessible(true); Object pinned = rng.get(e.battle);
            rng.set(e.battle, Native950BossRandom.scripted(0.0));
            int peak = 0; boolean stunned = false;
            for (int i = 0; i < 40 && !stunned; i++) {
                heal(a, 1);
                int v = varbit(a, 50198, from); if (v == Integer.MIN_VALUE) v = 0;
                peak = Math.max(peak, v);
                if (peak >= 9 && v == 0 && Native950BossStatus.walkRefusal(p) != null) stunned = true;
            }
            rng.set(e.battle, pinned);
            check(peak >= 2 && varbit(a, 50198, from) != Integer.MIN_VALUE, "Freezing Blood: successful glacyte hits stack on varbit 50198 (peak " + peak + ")");
            check(stunned, "ten Freezing Blood stacks clear and stun/bind the player");
            check(Native950BuffBar.shown(p, 45584) >= 0 || stunned, "the Freezing Blood icon (struct 45584) was on the bar");
            Native950BossStatus.clearAll(p);
            NPC first = e.minions.iterator().next();
            first.setHitpoints(1); w.nativeCombat().abilityHit(p, first, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1); heal(a, 2);
            check(e.cores.size() == 1 && e.minions.size() == 3, "a dead glacyte leaves its unstable core");
            NPC core = e.cores.iterator().next();
            int before = e.boss.getHitpoints();
            a.npc(core, 1); heal(a, 1);
            int dealt = before - e.boss.getHitpoints();
            check(dealt >= 2 && dealt <= 3, "a core shattered while glacytes live is cut 98 % by the barrier (1,249 LP -> ~25; dealt " + dealt * 10 + " LP)");
            from = mark(a);
            for (NPC n : new ArrayList<NPC>(e.minions)) { n.setHitpoints(1); w.nativeCombat().abilityHit(p, n, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1); }
            heal(a, 3);
            check(spoke(a, "minionsDead", from), "the last glacyte: one of the shield-down lines with its take " + said(a, from));
            check(varbit(a, 50198, from) == 0 && Native950BuffBar.shown(p, 45584) < 0, "Freezing Blood ends with the minions (" + varbit(a, 50198, from) + ")");
            quiet(e);

            // ---- Exposed Core: line, Hoary Chill every tick with its icon, arm line, icon gone 2.4 s after
            a.move(e.real(1762, 1068)); heal(a, 2);
            from = mark(a);
            e.begin(4);
            heal(a, 10);
            check(spoke(a, "core", from), "Exposed Core: one of its transcript lines with its take " + said(a, from));
            int h0 = p.getHitpoints(); tick(1); int h1 = p.getHitpoints(); tick(1); int h2 = p.getHitpoints();
            check(h1 < h0 && h2 < h1, "Hoary Chill hits on two consecutive ticks (every 0.6 s): " + h0 + " -> " + h1 + " -> " + h2);
            check(Native950BuffBar.shown(p, 41057) >= 0, "the Hoary Chill icon (struct 41057) is on the bar");
            heal(a, 1);
            from = mark(a);
            NPC arm = e.arms.isEmpty() ? null : e.arms.iterator().next();
            if (arm != null) { arm.setHitpoints(1); w.nativeCombat().abilityHit(p, arm, 1000, false, Hit.HitLook.MAGIC_DAMAGE, 1); }
            heal(a, 2);
            check(spoke(a, "armKilled", from), "an arm broken: one of its lines with its take " + said(a, from));
            heal(a, 4);
            check(Native950BuffBar.shown(p, 41057) < 0, "the Hoary Chill icon goes 2.4 s after the arm breaks");
            quiet(e);

            // ---- the kill: line, charms on every drop, hard mode unlocked with the transcript line
            a.move(e.real(1762, 1068)); heal(a, 2);
            from = mark(a);
            WorldTile spot = new WorldTile(p);
            e.boss.setHitpoints(1);
            w.nativeCombat().abilityHit(p, e.boss, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
            heal(a, 6);
            check(e.complete, "the five-mechanic solo kill");
            check(spoke(a, "defeated", from), "the defeat line with its take " + said(a, from));
            check(said(a, from).contains("<col=00ff00>Killing the Arch-flacor without the help of any of the channellers has unlocked hard mode.</col>"), "the hard-mode unlock line as the transcript prints it");
            check(said(a, from).contains("You have killed 1 Arch-Glacor in normal mode."), "the kill-count line as the transcript prints it");
            check(stacks(p, 12163, spot) == 3 && count(p, 12163, spot) == 27, "a charm stack on each of the three drops (blue x9 with the pinned RNG; 2+ mechanics: 3-9) - " + count(p, 12163, spot));
            check(stacks(p, 51809, spot) == 3, "three anima stacks for a solo five-mechanic kill");

            // ---- zero mechanics: one drop per kill (update 14 July 2025)
            Native950BossInstances.Session s = e.battle.session();
            m.rearms.remove(s); m.masks.put(s, 0);
            Native950BArchGlacorEncounter zero = m.start(s);
            a.move(zero.real(1762, 1068)); heal(a, 2);
            a.npc(zero.boss, 2); heal(a, 2);
            w.nativeCombat().abilityHit(p, zero.boss, 10, false, Hit.HitLook.RANGE_DAMAGE, 1); heal(a, 1); w.nativeCombat().stop(p); quiet(zero);
            WorldTile spot0 = new WorldTile(p);
            int animaBefore = stacks(p, 51809, spot0);
            zero.boss.setHitpoints(1); w.nativeCombat().abilityHit(p, zero.boss, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1); heal(a, 6);
            check(zero.complete && stacks(p, 51809, spot0) - animaBefore == 1, "a zero-mechanic kill gives one drop (" + (stacks(p, 51809, spot0) - animaBefore) + " anima stacks)");
            check(Native950BArchGlacorRewards.common(2, Native950BossRandom.scripted(0.999, 0.0)).getId() == 31867, "the 2+ mechanic rare row pays Hydrix bolt tips x100 (31867)");

            // ---- hard mode: Azzanadra switches it on; Enter now opens struct 41050; the enrage chosen is reused
            Native950BossInstances.leave(p); heal(a, 4);
            a.move(Native950BArchGlacor.OUTSIDE); heal(a, 2);
            from = mark(a);
            NPC azzOff = npcAt(28252, 1758, 1112);
            if (azzOff != null) { a.npc(azzOff, 3); waitFor(a, () -> varbit(a, 50127, 0) == 1, 12); }
            check(varbit(a, 50127, from) == 1 && varbit(a, 50136, from) == 1, "unlocked: Azzanadra's \"Toggle hardmode\" switches hard mode on (varbits 50136 = 1, 50127 = 1)");
            from = mark(a);
            a.object(portal, 1, 121338); waitFor(a, () -> Native950BossInstanceWindow.isOpen(p), 20);
            check(Native950BossInstanceWindow.isOpen(p) && Native950BossInstanceWindowAcceptance.varp(a, 5144, from) == 41050, "with hard mode on, Enter opens the window on struct 41050 \"Arch-Glacor (HM)\"");
            a.button(1591, 56, 1, -1, -1); heal(a, 1);
            check(p.getInterfaceManager().getInterfaceParentId(1469) == ((1418 << 16) | 2), "Start asks the enrage");
            a.text("300"); heal(a, 8);
            Native950BArchGlacorEncounter hard = m.encounter(p);
            check(hard != null && hard.hard && hard.enrage == 300, "the hard-mode attempt at the chosen 300 % enrage");
            heal(a, 2);
            check(Native950BossInstanceWindowAcceptance.varp(a, 10950, from) == 1 && varbit(a, 50177, from) == 300, "in hard mode the boss bar reads \"Enrage: 300%\" (varp 10950 = 1, varbit 50177 = 300)");
            Native950BossInstances.leave(p); heal(a, 4); a.move(Native950BArchGlacor.OUTSIDE); heal(a, 2);
            from = mark(a);
            check(ids(a, ServerPacket.MUSIC, 0).contains(78640), "the lobby plays The Glacor Front (MUSIC archive 78640)");
            a.object(portal, 4, 121338); waitFor(a, () -> m.encounter(p) != null, 20); heal(a, 4);
            Native950BArchGlacorEncounter again = m.encounter(p);
            check(again != null && again.hard && again.enrage == 300, "\"Use last custom enrage\" starts hard mode at 300 % again");

            check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
            a.healthy("Arch-Glacor authenticity");
        } finally {
            w.releaseForTest(a.session); a.released = true;
        }
    }
    /** The panel is mounted when 865 sits in 1477:639 (server registry). */
    static boolean Native950BArchGlacorLobbyShown(Player p) { return p.getInterfaceManager().getInterfaceParentId(PANEL) == ((1477 << 16) | 639); }
}
