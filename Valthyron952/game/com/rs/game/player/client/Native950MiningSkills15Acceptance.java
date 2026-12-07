package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleSupplier;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS15 mining acceptance: real encrypted client input through a real native session and real ticks
 * ({@link Native950QuestTestFixture}), every random roll pinned. Every new class of the pass is reached by reflection, so
 * the program also compiles and runs against master (the negative control: each scenario fails by name there).
 *
 * <p>Scenarios: presentation/cache pins; instant Prospect with the tooltip's fields; hitmark 243 "Critical swing!" and
 * 239 "xN damage!" on the miner (no invented chat lines); swing sparks 7168/7169 (full stamina) and 7166/7167 (partial)
 * and the owner-only rockertunity cloud 7164/7165 as MAP_ANIM frames; "leaves the area" clearing; the new rocks
 * (havensilver, meteorite, solid crystal with crystal armour, moulding guards incl. enriched); sealed clue scrolls and
 * Tagga's deathspore tips; the Lava Flow Mine (entrance/exit, Foreman Jaak, gauges, flow-scaled crust XP, the saved
 * nymph bar, the Liquid Gold Nymph's suit/XP/gilding, de-gilding, boilers).</p>
 */
public final class Native950MiningSkills15Acceptance {
    static int checks, failures;
    static final List<String> failed = new ArrayList<String>();

    static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    interface Scenario { void run() throws Exception; }

    static void scenario(String name, Scenario body) {
        try { body.run(); System.out.println("PASS scenario: " + name); }
        catch (Throwable t) { failures++; failed.add(name); System.out.println("FAIL scenario: " + name + " -> " + t); }
    }

    // ------------------------------------------------------------------ reflection (O' rule: new classes are optional)

    static Class<?> cls(String simple) throws ClassNotFoundException {
        return Class.forName(simple.contains(".") ? simple : "com.rs.game.player.client." + simple);
    }

    static Object call(String c, String m, Object... args) throws Exception {
        for (Method method : cls(c).getDeclaredMethods())
            if (method.getName().equals(m) && method.getParameterCount() == args.length) {
                method.setAccessible(true);
                try { return method.invoke(null, args); }
                catch (IllegalArgumentException wrongOverload) { continue; }
                catch (java.lang.reflect.InvocationTargetException e) { if (e.getCause() instanceof Exception) throw (Exception) e.getCause(); throw new RuntimeException(e.getCause()); }
            }
        throw new NoSuchMethodException(c + "." + m + "/" + args.length);
    }

    static Object get(String c, String f) throws Exception { Field x = cls(c).getDeclaredField(f); x.setAccessible(true); return x.get(null); }
    static void set(String c, String f, Object v) throws Exception { Field x = cls(c).getDeclaredField(f); x.setAccessible(true); x.set(null, v); }

    static WorldObject rock(Player p, String key) throws Exception {
        Method find = Native950MiningFourthPassAcceptance.class.getDeclaredMethod("findRock", Player.class, String.class);
        find.setAccessible(true);
        try { return (WorldObject) find.invoke(null, p, key); }
        catch (java.lang.reflect.InvocationTargetException e) { throw new AssertionError("no " + key + " rock: " + e.getCause()); }
    }

    // ------------------------------------------------------------------ fixture helpers

    static Native950QuestTestFixture fixture(String name, int x, int y, int plane) throws Exception {
        Native950QuestTestFixture f = new Native950QuestTestFixture(name, new WorldTile(x, y, plane));
        f.clearInventory();
        f.level(Skills.MINING, 99); f.level(Skills.STRENGTH, 1); f.level(Skills.AGILITY, 1);
        f.give(1265, 1); // bronze pickaxe (penetration 0)
        return f;
    }

    /** Hits queued on the player during one tick, decoded the way the update mask encodes them for {@code viewer}. */
    static List<int[]> tickHits(Native950QuestTestFixture f) {
        List<int[]> out = new ArrayList<int[]>();
        f.worldTick(() -> { }, () -> {
            for (Native950PlayerMasks.Hit h : Native950Hits.from(f.player).playerHits(f.player.getIndex())) {
                try {
                    Field type = Native950PlayerMasks.Hit.class.getDeclaredField("type"), damage = Native950PlayerMasks.Hit.class.getDeclaredField("damage");
                    type.setAccessible(true); damage.setAccessible(true);
                    out.add(new int[]{type.getInt(h), damage.getInt(h)});
                } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
            }
        });
        return out;
    }

    static List<int[]> mapAnims(Native950QuestTestFixture f) {
        List<int[]> out = new ArrayList<int[]>();
        for (Native950QuestTestFixture.Frame frame : f.frames)
            if (frame.kind == ServerPacket.MAP_ANIM) out.add(new int[]{frame.body[0] & 255, ((frame.body[1] & 255) << 8) | (frame.body[2] & 255)});
        return out;
    }

    static boolean mapAnimAt(Native950QuestTestFixture f, int spot, WorldTile tile) {
        for (int[] a : mapAnims(f)) if (a[1] == spot && a[0] == ((tile.getX() & 7) << 4 | (tile.getY() & 7))) return true;
        return false;
    }

    /** Clicks Mine (option 1) from an adjacent tile and runs until the first swing lands; returns the swing damage. */
    static int firstSwing(Native950QuestTestFixture f, WorldObject rock) {
        f.approach(rock);
        Native950Mining.lastSwingDamage = 0;
        f.frames.clear();
        f.objectClick(rock, 1, rock.getId());
        for (int t = 0; t < 12 && Native950Mining.lastSwingDamage == 0; t++) f.run(1);
        check(Native950Mining.lastSwingDamage > 0, "a native swing landed on " + rock.getId() + " at " + rock.getX() + "," + rock.getY());
        return Native950Mining.lastSwingDamage;
    }

    static int nextSwing(Native950QuestTestFixture f) {
        Native950Mining.lastSwingDamage = 0;
        for (int t = 0; t < 8 && Native950Mining.lastSwingDamage == 0; t++) f.run(1);
        check(Native950Mining.lastSwingDamage > 0, "the next native swing landed");
        return Native950Mining.lastSwingDamage;
    }

    static void stop(Native950QuestTestFixture f) { f.player.getActionManager().forceStop(); f.run(1); }

    static String chat(Native950QuestTestFixture f) { StringBuilder b = new StringBuilder(); for (String m : f.messages()) if (!m.contains("Congratulations")) b.append(m).append(" | "); return b.toString(); }

    static String chatHas(Native950QuestTestFixture f, String text) { for (String m : f.messages()) if (m.contains(text)) return m; return null; }

    static NPC npcNear(WorldTile t, int id, int radius) {
        for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == id && n.getPlane() == t.getPlane()
                && Math.abs(n.getX() - t.getX()) <= radius && Math.abs(n.getY() - t.getY()) <= radius) return n;
        return null;
    }

    static void answer(Native950QuestTestFixture f, int row) {
        if (Native950OptionSelector.isOpen(f.player)) f.select(row); else f.choose(row);
        f.run(1);
    }

    static void next(Native950QuestTestFixture f) { f.cont(); f.run(1); }

    static Native950BossModule module() {
        Native950BossModule m = Native950BossRegistry.module("sys:mining");
        check(m != null, "module sys:mining (id 200) is registered");
        return m;
    }

    // ------------------------------------------------------------------ main

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { runAll(); return null; }).get(900, TimeUnit.SECONDS);
        if (failures > 0) { System.out.println("FAIL: " + failures + " mining SKILLS15 scenario(s) failed " + failed + " after " + checks + " checks"); System.exit(1); }
        System.out.println("PASS: " + checks + " mining SKILLS15 checks (hitsplats, effects, prospect, new rocks, secondary drops, Lava Flow Mine)");
        System.exit(0);
    }

    static void runAll() {
        final DoubleSupplier critical0;
        try { critical0 = (DoubleSupplier) get("com.rs.game.player.actions.mining.Mining", "nativeCriticalRoll"); }
        catch (Exception e) { scenario("critical-roll seam present", () -> { throw new AssertionError("Mining.nativeCriticalRoll missing: " + e); }); runRest(null); return; }
        runRest(critical0);
    }

    static void runRest(DoubleSupplier critical0) {
        scenario("cache and presentation pins", () -> {
            Native950MiningData.verifyCacheBindings();
            call("Native950MiningSkills15", "verifyPresentation");
            check(Native950ZoneEffects.admitsGraphic(7164) && Native950ZoneEffects.admitsGraphic(7165) && Native950ZoneEffects.admitsGraphic(7166)
                    && Native950ZoneEffects.admitsGraphic(7167) && Native950ZoneEffects.admitsGraphic(7168) && Native950ZoneEffects.admitsGraphic(7169),
                    "spots 7164-7169 admitted on the zone-effect route");
        });

        scenario("prospect is instant with the tooltip's five fields", () -> {
            try (Native950QuestTestFixture f = fixture("prospect", 3285, 3365, 0)) {
                WorldObject copper = rock(f.player, "copper");
                f.approach(copper); f.frames.clear();
                f.objectClick(copper, 4, copper.getId()); f.run(1);
                check(!f.player.isLocked(), "Prospect does not lock the player");
                String line = chatHas(f, "This is a Copper rock.");
                check(line != null && line.contains("Level requirement : <col=ff981f>1</col>") && line.contains("Hitpoints : <col=ff981f>40</col>")
                        && line.contains("Hardness : <col=ff981f>0</col>") && line.contains("XP Multiplier : <col=ff981f>66</col>"), "Prospect text " + f.messages());
                check(chatHas(f, "You examine the rock for ores") == null, "no pre-2019 'examine the rock' line");
            }
        });

        scenario("critical swing hitmark 243, sparks 7168 then 7166, no chat line", () -> {
            try (Native950QuestTestFixture f = fixture("crit", 3285, 3365, 0)) {
                set("com.rs.game.player.actions.mining.Mining", "nativeCriticalRoll", (DoubleSupplier) () -> 0.0);
                WorldObject copper = rock(f.player, "copper");
                f.approach(copper); f.frames.clear(); Native950Mining.lastSwingDamage = 0;
                f.objectClick(copper, 1, copper.getId());
                List<int[]> hits = new ArrayList<int[]>();
                for (int t = 0; t < 12 && Native950Mining.lastSwingDamage == 0; t++) hits.addAll(tickHits(f));
                check(Native950Mining.lastSwingDamage > 0, "copper swing landed");
                boolean crit = false; for (int[] h : hits) crit |= h[0] == 243;
                check(crit, "hitmark 243 'Critical swing!' queued on the miner, saw " + describe(hits));
                check(chatHas(f, "Critical swing!") == null, "no invented 'Critical swing!' chat line");
                boolean large = Math.max(copper.getDefinitions().sizeX, copper.getDefinitions().sizeY) >= 2;
                check(mapAnimAt(f, large ? 7169 : 7168, copper), "full-stamina sparks " + (large ? 7169 : 7168) + " on the rock tile, saw " + describe(mapAnims(f)));
                f.frames.clear(); nextSwing(f);
                check(mapAnimAt(f, large ? 7167 : 7166, copper), "partial-stamina sparks " + (large ? 7167 : 7166) + ", saw " + describe(mapAnims(f)));
                // hitsplats setting (struct 4124, inverted): off -> nothing queued
                Native950GameSettings.set(f.player, 4124, 1); f.run(1);
                List<int[]> hidden = new ArrayList<int[]>();
                Native950Mining.lastSwingDamage = 0;
                for (int t = 0; t < 8 && Native950Mining.lastSwingDamage == 0; t++) hidden.addAll(tickHits(f));
                boolean any = false; for (int[] h : hidden) any |= h[0] == 243;
                check(!any, "Mining hitsplats setting off hides hitmark 243");
                stop(f);
            } finally { set("com.rs.game.player.actions.mining.Mining", "nativeCriticalRoll", critical0); }
        });

        scenario("rockertunity cloud 7164/7165 (owner only), hitmark 239, leaving the area clears it", () -> {
            try (Native950QuestTestFixture f = fixture("rocker", 3285, 3365, 0)) {
                set("com.rs.game.player.actions.mining.Mining", "nativeCriticalRoll", (DoubleSupplier) () -> 1.0);
                WorldObject copper = rock(f.player, "copper");
                firstSwing(f, copper);
                Object state = Native950Rockertunities.state(f.player);
                check(field(state, "active", Boolean.class), "a rockertunity spawned after the first core swing");
                WorldObject target = (WorldObject) field(state, "target", Object.class);
                check(target != null, "the rockertunity remembers its rock");
                int spot = Math.max(target.getDefinitions().sizeX, target.getDefinitions().sizeY) >= 2 ? 7165 : 7164;
                check(mapAnimAt(f, spot, target), "cloud " + spot + " on the rockertunity rock, saw " + describe(mapAnims(f)));
                check(chatHas(f, "A rockertunity has appeared") == null, "no invented compass chat line");
                f.frames.clear(); f.run(2);
                check(mapAnimAt(f, spot, target), "cloud re-sent within two ticks");
                stop(f);
                // mine the rockertunity: hitmark 239 with the multiplier
                f.approach(target); f.frames.clear(); Native950Mining.lastSwingDamage = 0;
                f.objectClick(target, 1, target.getId());
                List<int[]> hits = new ArrayList<int[]>();
                for (int t = 0; t < 12 && Native950Mining.lastSwingDamage == 0; t++) hits.addAll(tickHits(f));
                int multiplier = Native950MiningData.rockByKey("copper").rockertunityMultiplier(99);
                boolean seen = false; for (int[] h : hits) seen |= h[0] == 239 && h[1] == multiplier;
                check(seen, "hitmark 239 'x" + multiplier + " damage!' queued, saw " + describe(hits));
                check(chatHas(f, "Rockertunity!") == null, "no invented rockertunity chat line");
                check(mapAnimAt(f, 0xFFFF, target), "mining the rockertunity removes its cloud, saw " + describe(mapAnims(f)));
                stop(f);
                // a fresh rockertunity, then the owner walks away: cleared
                Native950Rockertunities.clear(f.player);
                setField(state, "cooldownUntil", 0L);
                firstSwing(f, copper);
                check(field(Native950Rockertunities.state(f.player), "active", Boolean.class), "second rockertunity spawned");
                WorldObject second = (WorldObject) field(Native950Rockertunities.state(f.player), "target", Object.class);
                stop(f);
                f.frames.clear();
                f.move(copper.getX() + 25, copper.getY(), copper.getPlane());
                f.run(3);
                check(!field(Native950Rockertunities.state(f.player), "active", Boolean.class), "leaving the area clears the rockertunity");
                check(second != null && mapAnimAt(f, 0xFFFF, second), "leaving the area removes the cloud, saw " + describe(mapAnims(f)));
            } finally { set("com.rs.game.player.actions.mining.Mining", "nativeCriticalRoll", critical0); }
        });

        scenario("havensilver rock: level 1, ore 60295, XP = damage x 0.66 x 0.4", () -> {
            try (Native950QuestTestFixture f = fixture("haven", 3489, 8091, 0)) {
                set("com.rs.game.player.actions.mining.Mining", "nativeCriticalRoll", (DoubleSupplier) () -> 1.0);
                f.level(Skills.MINING, 15);
                WorldObject rock = rock(f.player, "havensilver");
                f.approach(rock); double before = f.xp(Skills.MINING);
                Native950Mining.lastSwingDamage = 0; f.objectClick(rock, 1, rock.getId());
                for (int t = 0; t < 12 && Native950Mining.lastSwingDamage == 0; t++) f.run(1);
                int damage = Native950Mining.lastSwingDamage;
                check(damage > 0, "havensilver swing");
                check(Math.abs(f.xp(Skills.MINING) - before - damage * 0.66 * 0.4) < 0.05, "havensilver XP " + (f.xp(Skills.MINING) - before) + " for damage " + damage);
                for (int t = 0; t < 40 && f.amount(60295) == 0; t++) f.run(1);
                check(f.amount(60295) > 0, "havensilver ore received");
                stop(f);
            } finally { set("com.rs.game.player.actions.mining.Mining", "nativeCriticalRoll", critical0); }
        });

        scenario("meteorite: level 85 gate, meteorite chunk 59757", () -> {
            try (Native950QuestTestFixture f = fixture("meteor", 4882, 5462, 1)) {
                wield(f, 45652); // primal pickaxe: penetration covers hardness 125
                WorldObject rock = rock(f.player, "meteorite");
                f.level(Skills.MINING, 84); f.approach(rock); f.frames.clear();
                f.objectClick(rock, 1, rock.getId()); f.run(3);
                check(chatHas(f, "You need a Mining level of 85 to mine this rock.") != null, "level 84 refused, saw " + f.messages());
                f.level(Skills.MINING, 110); f.level(Skills.STRENGTH, 99);
                f.objectClick(rock, 1, rock.getId());
                for (int t = 0; t < 80 && f.amount(59757) == 0; t++) f.run(1);
                check(f.amount(59757) > 0, "meteorite chunk received; chat " + chat(f) + " action " + f.player.getActionManager().getAction());
                stop(f);
            }
        });

        scenario("solid crystal: crystal armour raises the fragments per cut", () -> {
            IntUnaryOperator saved = (IntUnaryOperator) get("Native950MiningSkills15", "random");
            try (Native950QuestTestFixture f = fixture("crystal", 3970, 6505, 0)) {
                wield(f, 45652); f.level(Skills.STRENGTH, 99); f.level(Skills.MINING, 110);
                set("Native950MiningSkills15", "random", (IntUnaryOperator) bound -> bound - 1); // maximum extra; never a clue or tip
                for (int[] piece : (int[][]) get("Native950MiningSkills15", "CRYSTAL_PIECES")) f.player.getEquipment().getItems().set(slotFor(piece[0]), new Item(piece[0]));
                f.player.getEquipment().refresh();
                check((Integer) call("Native950MiningSkills15", "crystalPieces", f.player) == 5, "five crystal armour pieces counted");
                WorldObject rock = rock(f.player, "solid_crystal");
                firstSwing(f, rock);
                for (int t = 0; t < 120 && f.amount(35442) == 0; t++) f.run(1);
                check(f.amount(35442) == 6, "one cut gives 1 + 5 fragments with five pieces (max of the APPROX uniform roll), got " + f.amount(35442) + " chat " + chat(f) + " action " + f.player.getActionManager().getAction());
                stop(f);
            } finally { set("Native950MiningSkills15", "random", saved); }
        });

        scenario("moulding guard: calcified fungus, enriched form at 92", () -> {
            IntUnaryOperator saved = (IntUnaryOperator) get("Native950MiningSkills15", "random");
            try (Native950QuestTestFixture f = fixture("fungus", 1902, 1266, 0)) {
                wield(f, 45652); f.level(Skills.STRENGTH, 99); f.level(Skills.MINING, 110);
                set("Native950MiningSkills15", "random", (IntUnaryOperator) bound -> bound == 10 ? 0 : bound - 1); // turn enriched
                WorldObject guard = rock(f.player, "moulding_guard");
                firstSwing(f, guard);
                for (int t = 0; t < 120 && f.amount(52317) == 0; t++) f.run(1);
                check(f.amount(52317) > 0, "calcified fungus 52317 from a regular guard; chat " + f.messages() + " action " + f.player.getActionManager().getAction());
                stop(f);
                WorldObject enriched = World.getObjectWithType(new WorldTile(guard.getX(), guard.getY(), guard.getPlane()), guard.getType());
                check(enriched != null && enriched.getId() == guard.getId() + 1, "the regular guard turned enriched (" + (enriched == null ? null : enriched.getId()) + ")");
                check(Native950Mining.rock(enriched) != null && Native950Mining.rock(enriched).level == 92 && Native950Mining.rock(enriched).outputItem == 52319, "enriched row: level 92, enriched fungus");
                f.level(Skills.MINING, 91); f.frames.clear(); f.approach(enriched); f.objectClick(enriched, 1, enriched.getId()); f.run(3);
                check(chatHas(f, "You need a Mining level of 92") != null, "enriched guard needs 92");
                f.level(Skills.MINING, 110); f.objectClick(enriched, 1, enriched.getId());
                for (int t = 0; t < 120 && f.amount(52319) == 0; t++) f.run(1);
                check(f.amount(52319) > 0, "enriched calcified fungus 52319");
                stop(f);
            } finally { set("Native950MiningSkills15", "random", saved); }
        });

        scenario("sealed clue scrolls (soft cap 25) and Tagga's deathspore tips", () -> {
            IntUnaryOperator saved = (IntUnaryOperator) get("Native950MiningSkills15", "random");
            try (Native950QuestTestFixture f = fixture("clues", 3285, 3365, 0)) {
                set("Native950MiningSkills15", "random", (IntUnaryOperator) bound -> bound == 22_500_000 ? 0 : bound - 1);
                WorldObject copper = rock(f.player, "copper");
                firstSwing(f, copper);
                for (int t = 0; t < 40 && f.amount(436) == 0; t++) f.run(1);
                check(f.amount(42006) == 1, "copper ore rolls an easy sealed clue (70/225,000)");
                stop(f);
                f.give(42006, 24);
                firstSwing(f, copper); int ores = f.amount(436);
                for (int t = 0; t < 40 && f.amount(436) == ores; t++) f.run(1);
                check(f.amount(42006) == 25, "the 25 soft cap stops further easy clues");
                stop(f);
                f.player.getEquipment().getItems().set(slotFor(52242), new Item(52242)); f.player.getEquipment().refresh(); // Tagga's corehammer
                set("Native950MiningSkills15", "random", (IntUnaryOperator) bound -> bound == 1000 ? 0 : bound - 1);
                int ores0 = f.amount(436);
                firstSwing(f, copper); ores = f.amount(436);
                for (int t = 0; t < 40 && f.amount(436) == ores; t++) f.run(1);
                check(f.amount(436) > ores0 && f.amount(52294) >= 1 && f.amount(52294) <= f.amount(436) - ores0, "Tagga's corehammer: one deathspore arrow tip per ore receipt (1/1,000, wiki quantity unknown -> 1; a double-ore receipt rolls once): tips "
                        + f.amount(52294) + " ores " + (f.amount(436) - ores0));
                stop(f);
            } finally { set("Native950MiningSkills15", "random", saved); }
        });

        scenario("Lava Flow Mine: entrance, Jaak, gauges, flow XP, nymph bar, suit, gilding, boilers, exit", () -> {
            IntUnaryOperator savedFlow = (IntUnaryOperator) get("Native950MiningLavaFlow", "random");
            IntUnaryOperator savedBoil = (IntUnaryOperator) get("Native950MiningLavaFlowBoilers", "random");
            set("com.rs.game.player.actions.mining.Mining", "nativeCriticalRoll", (DoubleSupplier) () -> 1.0);
            Native950QuestTestFixture f = fixture("lfm", 2938, 10196, 0);
            try {
                Native950BossModule m = module();
                Native950RegionMusicCatalog.Track track = new Native950RegionMusicCatalog().lookup(8792);
                check(track != null && "Go with the Flow".equals(track.name) && track.trackId == 964, "Lava Flow Mine region music is Go with the Flow (964)");
                // entrance (56990, Keldagrim) -> inside
                WorldObject entrance = World.getObjectWithType(new WorldTile(2940, 10196, 0), 10);
                check(entrance != null && entrance.getId() == 56990, "Keldagrim Entrance 56990 placed");
                f.approach(entrance); f.objectClick(entrance, 1, 56990); f.run(3);
                WorldTile inside = (WorldTile) get("Native950MiningLavaFlow", "INSIDE");
                check(f.player.getX() == inside.getX() && f.player.getY() == inside.getY(), "Enter takes the player into the mine, at " + f.player);
                f.move(inside.getX(), inside.getY(), 0);
                // Jaak
                m.populateRegion(new WorldTile(2179, 5664, 0).getRegionId());
                NPC jaak = npcNear(new WorldTile(2179, 5664, 0), 13395, 1);
                check(jaak != null, "Foreman Jaak placed at the wiki pin");
                WorldObject crust = rock(f.player, "crust");
                int channel = (Integer) call("Native950MiningLavaFlow", "channel", crust.getX()), segment = (Integer) call("Native950MiningLavaFlow", "segment", crust.getY());
                set("Native950MiningLavaFlow", "blockedChannel", channel); set("Native950MiningLavaFlow", "blockedSegment", segment);
                set("Native950MiningLavaFlow", "nextShift", Long.MAX_VALUE);
                f.frames.clear(); f.talk(jaak);
                String greet = f.text(1184, 10);
                check(("Get to work! There's a blockage in channel " + (char) ('A' + channel) + ".").equals(greet), "Jaak names the blocked channel, said " + greet);
                f.player.getDialogueManager().finishDialogue();
                // gauge
                WorldObject gauge = null; int best = Integer.MAX_VALUE;
                for (WorldObject o : World.getRegion(crust.getRegionId(), true).getAllObjects())
                    if (o != null && o.getId() == 57033) { int d = Math.abs(o.getX() - crust.getX()) + Math.abs(o.getY() - crust.getY()); if (d < best) { best = d; gauge = o; } }
                check(gauge != null, "a steam gauge near the crust");
                f.approach(gauge); f.frames.clear(); f.objectClick(gauge, 1, 57034); f.run(2);
                int gaugeFlow = (Integer) call("Native950MiningLavaFlow", "flow", (WorldTile) gauge);
                check(chatHas(f, "The gauge shows the lava flowing at " + gaugeFlow + "% of its normal rate.") != null, "gauge Check reports its segment, saw " + f.messages());
                // crust XP at 50% flow (x1.0) then at 100% (x0.5)
                f.level(Skills.MINING, 99); f.level(Skills.STRENGTH, 99); wield(f, 45652);
                double before = f.xp(Skills.MINING); int damage = firstSwing(f, crust);
                check(Math.abs(f.xp(Skills.MINING) - before - damage * 0.78 * 0.4) < 0.05, "crust XP at the blockage = damage x 0.78 x 0.4: " + (f.xp(Skills.MINING) - before) + " for " + damage);
                set("Native950MiningLavaFlow", "blockedChannel", (channel + 1) % 4);
                before = f.xp(Skills.MINING); damage = nextSwing(f);
                check(Math.abs(f.xp(Skills.MINING) - before - damage * 0.78 * 0.4 * 0.5) < 0.05, "crust XP at 100% flow is halved: " + (f.xp(Skills.MINING) - before) + " for " + damage);
                check(f.player.getInventory().getFreeSlots() == 27, "crust gives no item (only the bronze pickaxe is carried): free " + f.player.getInventory().getFreeSlots());
                int stored = (Integer) call("Native950MiningLavaFlow", "storedProgress", f.player);
                check(stored > 0, "the nymph bar is saved (tag 320): " + stored);
                stop(f);
                f = f.relog("lfm2");
                check((Integer) call("Native950MiningLavaFlow", "storedProgress", f.player) == stored, "the nymph bar survives relog");
                // fill the bar -> nymph
                call("Native950MiningLavaFlow", "storeProgress", f.player, 64_999);
                wield(f, 45652); f.level(Skills.MINING, 99); f.level(Skills.STRENGTH, 99);
                f.frames.clear(); firstSwing(f, crust);
                check(chatHas(f, "A Liquid Gold Nymph rises out of the lava as you mine.") != null, "nymph message, saw " + f.messages());
                stop(f);
                NPC nymph = npcNear(f.player, 14, 2);
                check(nymph != null, "Liquid Gold Nymph beside the miner");
                try (Native950QuestTestFixture other = new Native950QuestTestFixture("lfmother", new WorldTile(f.player.getX() + 1, f.player.getY() + 1, 0), 2)) {
                    check(m.visible(f.player, nymph) && !m.visible(other.player, nymph), "the nymph is drawn for her owner only");
                }
                // talk: first piece = boots
                f.talk(nymph);
                check(f.text(1184, 10) != null && f.text(1184, 10).startsWith("Oh, darling, that outfit you're wearing is so DREARY."), "nymph greeting with no gold worn");
                next(f); answer(f, 1); next(f);
                check(f.amount(20788) == 1, "golden mining boots first");
                next(f);
                check(npcNear(f.player, 14, 3) == null, "the nymph leaves after her gift");
                f.player.getDialogueManager().finishDialogue();
                // owning the whole suit: 2,500 XP and gilding
                for (int id : new int[]{20787, 20789, 20790, 20791}) f.give(id, 1);
                call("Native950MiningLavaFlow", "progressFilled", f.player);
                nymph = npcNear(f.player, 14, 2); check(nymph != null, "a second nymph");
                double xp = f.xp(Skills.MINING); f.talk(nymph); next(f); answer(f, 2); next(f); next(f); next(f);
                check(Math.abs(f.xp(Skills.MINING) - xp - 2500) < 0.01, "'Don't you have anything apart from gold?' gives 2,500 Mining XP");
                f.player.getDialogueManager().finishDialogue();
                call("Native950MiningLavaFlow", "progressFilled", f.player);
                nymph = npcNear(f.player, 14, 2); check(nymph != null, "a third nymph");
                f.approachNpc(nymph); f.useItemOnNpc(1265, nymph); f.run(2);
                check(f.amount(20780) == 1 && f.amount(1265) == 0, "a bronze pickaxe used on the nymph is gilded (20780)");
                f.player.getDialogueManager().finishDialogue();
                // Jaak removes the gold
                jaak = npcNear(new WorldTile(2179, 5664, 0), 13395, 1);
                f.approachNpc(jaak); f.useItemOnNpc(20780, jaak); f.run(2);
                check(f.text(1184, 10) != null && f.text(1184, 10).equals("Do you want me to remove the gold from that pickaxe?"), "Jaak asks about the gold");
                next(f); answer(f, 1); next(f);
                check(f.amount(1265) == 1 && f.amount(20780) == 0, "Jaak removes the gilding");
                f.player.getDialogueManager().finishDialogue();
                // boilers
                set("Native950MiningLavaFlowBoilers", "random", (IntUnaryOperator) bound -> bound == 21 ? 20 : 0); // level 90
                WorldObject broken = (WorldObject) call("Native950MiningLavaFlowBoilers", "breakOne");
                check(broken != null && broken.getId() == 57187, "a boiler breaks (57187)");
                f.level(Skills.SMITHING, 89); f.give(2347, 1); f.approach(broken); f.frames.clear();
                f.objectClick(broken, 1, 57187); f.run(2);
                check(chatHas(f, "You need a Smithing level of 90 to repair this boiler.") != null, "level 89 refused, saw " + f.messages());
                f.level(Skills.SMITHING, 99); double smith = f.xp(Skills.SMITHING);
                f.objectClick(broken, 1, 57187); f.run(2);
                check(Math.abs(f.xp(Skills.SMITHING) - smith - 6000) < 0.01, "repair gives 150 x 90 - 7500 = 6,000 Smithing XP");
                WorldObject fixed = World.getObjectWithType(new WorldTile(broken.getX(), broken.getY(), broken.getPlane()), broken.getType());
                check(fixed != null && fixed.getId() == 57186, "the boiler is whole again");
                WorldObject again = (WorldObject) call("Native950MiningLavaFlowBoilers", "breakOne");
                f.approach(again); f.frames.clear(); f.objectClick(again, 1, 57187); f.run(2);
                check(chatHas(f, "You can only repair one boiler per hour.") != null, "one repair per hour");
                // exit
                WorldObject exit = World.getObjectWithType(new WorldTile(2176, 5663, 0), 10);
                check(exit != null && exit.getId() == 56989, "mine Exit 56989");
                f.approach(exit); f.objectClick(exit, 1, 56989); f.run(3);
                WorldTile outside = (WorldTile) get("Native950MiningLavaFlow", "OUTSIDE");
                check(f.player.getX() == outside.getX() && f.player.getY() == outside.getY(), "Exit returns to Keldagrim");
            } finally {
                f.close();
                set("Native950MiningLavaFlow", "random", savedFlow); set("Native950MiningLavaFlowBoilers", "random", savedBoil);
                set("com.rs.game.player.actions.mining.Mining", "nativeCriticalRoll", critical0);
                call("Native950MiningLavaFlow", "worldCleared");
            }
        });
    }

    /** Equipped beats the tool belt's default bronze pickaxe (Mining#Pickaxes: "Equipped > Tool belt > Inventory"). */
    static void wield(Native950QuestTestFixture f, int pickaxe) {
        f.player.getEquipment().getItems().set(3, new Item(pickaxe)); f.player.getEquipment().refresh();
    }

    static int slotFor(int item) {
        int slot = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(item).getEquipSlot();
        check(slot >= 0, "equip slot of " + item);
        return slot;
    }

    @SuppressWarnings("unchecked")
    static <T> T field(Object o, String name, Class<T> type) throws Exception {
        Field f = o.getClass().getDeclaredField(name); f.setAccessible(true); return (T) f.get(o);
    }

    static void setField(Object o, String name, Object value) throws Exception {
        Field f = o.getClass().getDeclaredField(name); f.setAccessible(true); f.set(o, value);
    }

    static String describe(List<int[]> rows) {
        StringBuilder s = new StringBuilder("[");
        for (int[] r : rows) s.append(java.util.Arrays.toString(r));
        return s.append(']').toString();
    }
}
