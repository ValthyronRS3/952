package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;

import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 Fletching: Fenmoor Totems on the 2721 map (hotspot multilocs 140872-140874, totem deposit pile 140887,
 * Mossteeth 25641) through real encrypted object / NPC / backpack input and real ticks: Mossteeth's refusal before the
 * talk, the transcript conversation and promise, Deposit/Check (100 cap), carving lowest tier first and pile after
 * backpack with 310/430/705 XP, the first-totem head start, the drawn forms (varbit 61959), Complete -> bundle kept by
 * Mossteeth, Collect rewards, opening a bundle, the Fenshell knife's faster carving. Only master APIs and literal cache
 * ids are used, so on master's classes every check fails at the first one (nothing answers the pile).
 */
public final class Native950FletchingFenmoorAcceptance {
    static int checks;
    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("ok " + checks + " " + why); }
    static final int PILE = 140887, TOAD = 140872, MOLLUSC = 140873, MOSSTEETH = 25641, ROOTS = 63888, BARK = 63889, LOGS = 63890;

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950QuestTestFixture f = new Native950QuestTestFixture("fenmoor-s15", new WorldTile(3916, 1428, 0));
            try { run(f); } finally { f.close(); }
            return null;
        }).get(600, TimeUnit.SECONDS);
        System.out.println("PASS: SKILLS15 Fenmoor Totems " + checks + " checks");
        System.exit(0);
    }

    static WorldObject find(int id) {
        for (int region : new int[]{(61 << 8) | 22, (60 << 8) | 22}) {
            com.rs.game.Region r = World.getRegion(region, true); List<WorldObject> all = r.getAllObjects();
            if (all != null) for (WorldObject o : all) if (o.getId() == id) return o;
        }
        throw new AssertionError("object " + id + " is not placed in the 2721 map");
    }
    static byte[] state(Native950QuestTestFixture f) { return Native950FeatureState.stored(f.player).get(366); }
    static int progress(Native950QuestTestFixture f, int t) { byte[] b = state(f); return b == null ? -1 : ((b[10 + 2 * t] & 255) << 8) | (b[11 + 2 * t] & 255); }
    static int pile(Native950QuestTestFixture f, int m) { byte[] b = state(f); return b == null ? -1 : b[4 + m] & 255; }
    static int bundles(Native950QuestTestFixture f, int t) { byte[] b = state(f); return b == null ? -1 : b[7 + t] & 255; }
    /** Click through a conversation: options take row 1, every other box continues. */
    static void talkThrough(Native950QuestTestFixture f, int max) {
        for (int i = 0; i < max && f.dialogue() > 0; i++) {
            if (Native950OptionSelector.isOpen(f.player)) f.select(1); else if (f.dialogue() == 1188) f.choose(1); else f.cont();
            f.run(1);
        }
    }
    static void click(Native950QuestTestFixture f, WorldObject o, int option, int drawn) { f.approach(o); f.run(1); f.objectClick(o, option, drawn); f.run(2); }
    static double xp(Native950QuestTestFixture f) { return f.xp(Skills.FLETCHING); }

    static void run(Native950QuestTestFixture f) throws Exception {
        f.level(Skills.FLETCHING, 110);
        WorldObject pile = find(PILE), toad = find(TOAD), mollusc = find(MOLLUSC);
        check(pile.getX() == 3917 && pile.getY() == 1431 && toad.getX() == 3922 && toad.getY() == 1424, "The pile and the toad hotspot are placed where the 2721 map has them");
        f.give(ROOTS, 20); f.run(2); f.frames.clear();
        click(f, pile, 1, PILE);
        check(f.amount(ROOTS) == 20 && f.dialogue() == 1184, "Before speaking to Mossteeth the pile refuses with his line (Transcript: \"No no! Don't touch that. Speak to me first!\")");
        talkThrough(f, 5);
        NPC moss = Native950Dnd.spawnNpc(MOSSTEETH, new WorldTile(3921, 1432, 0), 0);
        check(moss != null && "Mossteeth".equals(moss.getName()), "Mossteeth (25641) stands east of the pile");
        f.sync(); f.approachNpc(moss); f.npcClick(moss, 1); f.run(2);
        check(f.dialogue() == 1184, "Talk to Mossteeth opens his conversation");
        talkThrough(f, 200);
        byte[] st = state(f);
        check(st != null && (st[1] & 3) == 3, "The first conversation ends with \"All right, I'll help.\" and the promise is saved (tag 366)");
        // Deposit and Check.
        f.give(BARK, 5); f.run(2); f.frames.clear();
        click(f, pile, 1, PILE);
        check(f.amount(ROOTS) == 0 && f.amount(BARK) == 0 && pile(f, 0) == 20 && pile(f, 1) == 5, "Deposit moves the petrified wood into the pile");
        for (int round = 0; round < 4; round++) { f.give(ROOTS, 20); f.run(2); click(f, pile, 1, PILE); }
        f.give(ROOTS, 10); f.run(2); click(f, pile, 1, PILE);
        check(pile(f, 0) == 100 && f.amount(ROOTS) == 10, "The pile holds at most 100 of each type (wiki Totem deposit pile); the rest stays in the backpack");
        f.frames.clear(); click(f, pile, 2, PILE);
        check(f.said("100 petrified roots") && f.said("5 petrified bark"), "Check reports the pile " + f.messages());
        // Carve the toad totem: backpack roots first (10), then pile roots; the first totem jumps to the frame.
        f.give(LOGS, 10); f.run(2); double before = xp(f); f.frames.clear();
        click(f, toad, 1, 140875);
        f.run(6);
        check(progress(f, 0) >= 280 && f.amount(ROOTS) == 9, "The first carve uses a backpack root and advances the first toad totem to the frame (" + progress(f, 0) + ")");
        check(f.player.getVarsManager().getBitValue(61959) == 1, "Varbit 61959 draws Totem frame (roots) (140878)");
        f.run(400);
        int roots = 10 - f.amount(ROOTS) + (100 - pile(f, 0));
        check(progress(f, 0) == 1000 && f.player.getVarsManager().getBitValue(61959) == 3, "The toad totem is finished (Finished totem (toad) 140884)");
        check(roots == 41 && f.amount(ROOTS) == 0 && f.amount(LOGS) == 10 && pile(f, 1) == 5, "Roots (lowest tier) finish it, backpack before pile: 41 roots (wiki 54-56 for a whole totem, less the first-time head start), bark and logs untouched (" + roots + ")");
        check(Math.abs(xp(f) - before - 41 * 310) < 1e-6, "310 XP per petrified root (wiki), got " + (xp(f) - before));
        // Complete: Mossteeth keeps the small bundle; the hotspot returns to the log.
        click(f, toad, 1, 140884);
        check(bundles(f, 0) == 1 && progress(f, 0) == 0 && f.player.getVarsManager().getBitValue(61959) == 0, "Complete stores a small totem reward bundle with Mossteeth and resets the totem");
        f.sync(); f.approachNpc(moss); f.npcClick(moss, 2); f.run(2);
        check(f.amount(63895) == 1 && bundles(f, 0) == 0, "Collect rewards hands over the bundle (Transcript: \"There. Enjoy.\")");
        talkThrough(f, 3);
        try { java.lang.reflect.Field r = Class.forName("com.rs.game.player.client.Native950FletchingFenmoor").getDeclaredField("random"); r.setAccessible(true);
            r.set(null, (java.util.function.IntUnaryOperator) n -> 0); } catch (ReflectiveOperationException absent) { }
        int at = f.slot(63895); String[] ops = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(63895).inventoryOptions; int open = -1;
        for (int i = 0; i < ops.length; i++) if ("Open".equalsIgnoreCase(ops[i])) open = i + 1;
        f.itemOption(at, open); f.run(1);
        check(f.amount(63895) == 0 && f.amount(63901) == 1, "Opening the small bundle makes its one roll (RNG pinned to the first row: the Fenshell knife)");
        // Mollusc totem with logs and bark: 85 Fletching; Fenshell knife wielded carves every 3 ticks instead of 4.
        f.give(BARK, 10); f.run(2);
        f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(63901));
        before = xp(f); click(f, mollusc, 1, 140876); f.run(12);
        double fast = xp(f) - before;
        f.player.getActionManager().forceStop(); f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null); f.run(2);
        before = xp(f); click(f, mollusc, 1, 140879); f.run(12);
        double slow = xp(f) - before;
        f.player.getActionManager().forceStop();
        check(fast > slow && Math.abs(fast % 430) < 1e-6 && Math.abs(slow % 430) < 1e-6, "Mollusc totem uses bark (430 XP each); a wielded Fenshell knife carves faster (" + fast + " vs " + slow + " XP in 12 ticks)");
    }
}
