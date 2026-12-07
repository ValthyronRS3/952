package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS11 hunter: the implings the port lacked - pirate, divine, zombie, crystal and ghost (RS3 wiki "Implings", each
 * creature page and each "&lt;Name&gt; impling jar" page). Catching is the same netted route as the existing implings
 * ({@link Native950Hunter}: wielded butterfly net, an empty impling jar, the impling's Hunter level, the port's declared
 * catch curve with the magic-net bonus and worn Hunter boosts); the jar's Loot option rolls the jar page's table from
 * {@code resources/native950/hunter-rare-implings-950.tsv}, and the empty jar comes back 9/10 of the time.
 *
 * <p>Quest gate: the pirate impling "cannot be caught until the quest Rocking Out has been completed". Rocking Out is not a
 * native quest, so {@link #rockingOutDone} stays open (standing rule) until it is.
 * Divine impling tiers follow the Divination weave levels in {@code divination-weave-950.tsv} and the energy harvest levels
 * (wiki "Divination": pale 1, flickering 10, bright 20, glowing 30, sparkling 40, gleaming 50, vibrant 60, lustrous 70,
 * elder 75, brilliant 80, radiant 85, luminous 90, incandescent 95).
 * APPROX (wiki silent on which): the crystal triskelion row gives a random fragment and the thinker row gloves or boots at
 * random (the wiki gives "one that isn't owned", which needs ownership tracking the port does not have).
 *
 * <p>SKILLS11P2 hunter (29 Sep 2026): the twelve ordinary implings (baby .. kingly) moved off the 910 FlyingEntities data
 * onto this table ({@code resources/native950/hunter-implings-950.tsv}: wiki "Implings" levels, Gielinor and Puro-Puro XP,
 * each jar page's loot), and every impling now follows wiki "Impling netting" / each creature page:
 * <ul>
 *   <li>"In Puro-Puro, a net and empty jars are required to catch any implings" - the Puro-Puro NPC ids (each creature
 *       page's second infobox id) need a wielded net and an empty impling jar and give the "XP in Puro-Puro".</li>
 *   <li>"In Gielinor, they can also be caught barehanded or while wielding any item, with or without an empty impling jar.
 *       Without an empty jar the player will immediately receive the loot from the impling, instead of the impling
 *       itself." - Gielinor ids give the "XP in Gielinor"; with an empty jar the filled jar is produced, without one the
 *       jar table is rolled straight into the backpack (no jar return).</li>
 *   <li>Spirit impling: "Players roughly have a 2/3 chance to get a charms drop" (gold x6, green x2, crimson x2, blue x1,
 *       all "Common"), "Charms are automatically looted ... and will not result in a spirit impling jar", and "The jar which
 *       would've held it still does have a chance of breaking" (the jar pages' 9/10 return).</li>
 * </ul>
 * APPROX (wiki silent): catch chance = the port's net curve ({@link Native950Hunter#catchChance}); barehanded it drops the
 * net bonus and adds Agility/10 ("Higher Agility gives the player a higher chance of success"); the four charm rows are
 * equally likely ("Common" each); a netless Gielinor catch without a jar needs room for the loot before the swing.
 * The Daffyd triple-XP/double-loot enhancement is not built.
 */
public final class Native950HunterRareImplings {
    static final int EMPTY_JAR = 11260, NET = 10010, MAGIC_NET = 11259, CATCH_ANIMATION = 6606, RESPAWN_TICKS = 100;
    /** Energy ids by harvest level, and the harvest levels (wiki Divination). */
    static final int[] ENERGY = {29313, 29314, 29315, 29316, 29317, 29318, 29319, 29320, 31312, 29321, 29322, 29323, 29324};
    static final int[] ENERGY_LEVEL = {1, 10, 20, 30, 40, 50, 60, 70, 75, 80, 85, 90, 95};
    /** Sign of the porter I-VI and Portent of restoration I-X with their weave levels (divination-weave-950.tsv). */
    static final int[][] PORTER = {{29275, 6}, {29277, 28}, {29279, 48}, {29281, 68}, {29283, 88}, {29285, 94}};
    static final int[][] RESTORATION = {{29239, 2}, {29241, 15}, {29243, 25}, {29245, 35}, {29247, 45}, {29249, 55},
            {29251, 65}, {29253, 75}, {29255, 86}, {29257, 97}};
    static final int[] TRISKELION = {28547, 28548, 28549};
    static final int[] THINKER = {32189, 32190};
    /** SKILLS11P2 hunter: Spirit impling charms (wiki "Spirit impling" ===Charms===): gold 6, green 2, crimson 2, blue 1. */
    static final int SPIRIT_JAR = 15513;
    static final int[][] SPIRIT_CHARMS = {{12158, 6}, {12159, 2}, {12160, 2}, {12163, 1}};

    static final class Line {
        final int weight; final String token; final int item, min, max; final String name;
        Line(int weight, String token, int item, int min, int max, String name) {
            this.weight = weight; this.token = token; this.item = item; this.min = min; this.max = max; this.name = name;
        }
    }
    static final class Kind {
        final String name; final int jar, level; final double xp; final int[] npcIds;
        final List<Line> main = new ArrayList<Line>(), tertiary = new ArrayList<Line>();
        int total;
        /** SKILLS11P2 hunter: Puro-Puro NPC ids and XP (0 = not caught in Puro-Puro); ordinary = hunter-implings-950.tsv row. */
        final java.util.Set<Integer> puro = new java.util.HashSet<Integer>(); double puroXp; boolean ordinary;
        Kind(String name, int jar, int level, double xp, int[] npcIds) { this.name = name; this.jar = jar; this.level = level; this.xp = xp; this.npcIds = npcIds; }
    }

    private static final Map<Integer, Kind> BY_JAR = new LinkedHashMap<Integer, Kind>();
    private static final Map<Integer, Kind> BY_NPC = new LinkedHashMap<Integer, Kind>();
    static { load(); }

    private Native950HunterRareImplings() { }

    static Kind forNpc(int id) { return BY_NPC.get(id); }
    static Kind forJar(int id) { return BY_JAR.get(id); }
    static java.util.Collection<Kind> kinds() { return BY_JAR.values(); }

    /** Standing rule: Rocking Out is not native yet, so the gate is coded but open. */
    static boolean rockingOutDone(Player p) { return true; }

    /** Population term (spawn admission): one of these implings. */
    static boolean candidate(int npcId) { Kind k = BY_NPC.get(npcId); return k != null && !k.ordinary; } // SKILLS11P2: ordinary implings keep their own admission
    static boolean verifiedNpc(int npcId, NPCDefinitions definition) {
        return candidate(npcId) && definition != null && definition.hasOption("Catch") && Native950HunterAssets.verified("npc", npcId);
    }

    static boolean supported(Kind k) {
        if (k == null || !pinnedItem(k.jar) || !pinnedItem(EMPTY_JAR)) return false;
        for (int id : k.npcIds) if (!pinnedNpc(id)) return false;
        for (int id : k.puro) if (!pinnedNpc(id)) return false;
        return true;
    }
    /** SKILLS11P2 hunter: the ordinary implings' identities are pinned in impling-assets-950.properties (Native950Implings). */
    static boolean pinnedNpc(int id) { return Native950HunterAssets.verified("npc", id) || Native950Implings.pin("npc", id); }
    static boolean pinnedItem(int id) { return Native950HunterAssets.item(id) || Native950Implings.item(id); }

    public static boolean handlesNpc(NPC npc, int option) {
        return npc != null && option >= 1 && option <= 5 && "Catch".equalsIgnoreCase(npc.getNative950MenuOption(option)) && supported(forNpc(npc.getId()));
    }

    public static boolean isJar(int itemId) { return supported(forJar(itemId)); }

    public static boolean start(Player p, NPC npc, int option) {
        return handlesNpc(npc, option) && p != null && p.isNative950() && p.getActionManager().setAction(new CatchAction(npc, option, forNpc(npc.getId()), bound -> ThreadLocalRandom.current().nextInt(bound)));
    }

    /** SKILLS11P2 hunter: barehanded chance (APPROX, see class doc): the net curve without the net bonus, plus Agility/10. */
    static int barehandChance(int level, int required, int agility) { return Math.min(95, Math.max(5, 35 + Math.max(0, level - required) * 2 + agility / 10)); }

    /** Wiki "Impling netting": Puro-Puro needs net + jar; in Gielinor any weapon, with or without a jar (see class doc). */
    static final class CatchAction extends Action {
        private final NPC npc; private final int option; private final Kind kind; private final IntUnaryOperator rolls;
        private WorldTile origin; private Object controller; private boolean resolved;
        CatchAction(NPC npc, int option, Kind kind, IntUnaryOperator rolls) { this.npc = npc; this.option = option; this.kind = kind; this.rolls = rolls; }
        private boolean puro() { return kind.puro.contains(npc.getId()); }
        private static boolean net(Player p) { int weapon = p.getEquipment().getWeaponId(); return weapon == NET || weapon == MAGIC_NET; }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!process(p)) return false;
            p.setNextFaceEntity(npc); p.setNextAnimation(new Animation(CATCH_ANIMATION));
            p.sendMessage(net(p) ? "You swing your net..." : "You attempt to catch the impling...");
            setActionDelay(p, 2); return true;
        }
        @Override public boolean process(Player p) {
            if (resolved || !Native950ThievingHunterAssets.ready(p, origin, controller) || npc.hasFinished()
                    || !Native950World.getInstance().nativeNpcs().contains(npc) || !Native950ThievingHunterAssets.npcReach(p, npc)
                    || forNpc(npc.getId()) != kind || Native950Thieving.underCombat(p)) return false;
            if (p.getSkills().getLevel(Skills.HUNTER) < kind.level) { p.sendMessage("You need Hunter level " + kind.level + " to catch this impling."); return false; }
            if (kind.jar == 13337 && !rockingOutDone(p)) { p.sendMessage("You need to complete Rocking Out to catch pirate implings."); return false; }
            boolean jar = p.getInventory().containsItem(EMPTY_JAR, 1);
            if (puro()) {
                if (!net(p)) { p.sendMessage("Equip a butterfly net to catch implings in Puro-Puro."); return false; }
                if (!jar) { p.sendMessage("You need an empty impling jar."); return false; }
            }
            if (jar) return Native950Skilling.canExchange(p, new Item[]{new Item(EMPTY_JAR, 1)}, new Item[]{new Item(kind.jar, 1)});
            if (p.getInventory().getFreeSlots() < 1) { p.sendMessage("You need a free backpack space to loot the impling."); return false; }
            return true;
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            Native950SkillingPets.timed(p, Skills.HUNTER, 3);
            int level = Native950HunterBoosts.effectiveLevel(p);
            int chance = net(p) ? Native950Hunter.catchChance(level, kind.level, p.getEquipment().getWeaponId() == MAGIC_NET)
                    : barehandChance(level, kind.level, p.getSkills().getLevel(Skills.AGILITY));
            chance = Math.min(95, chance + Native950HunterBoosts.successBonus(p));
            if (!Native950LeagueRelics.animalWrangler(p) && rolls.applyAsInt(100) >= chance) { resolved = true; p.sendMessage("You stumble and miss the impling."); return -1; }
            boolean jar = p.getInventory().containsItem(EMPTY_JAR, 1), puro = puro();
            String caught;
            if (kind.jar == SPIRIT_JAR && rolls.applyAsInt(3) != 0) {
                int[] charm = SPIRIT_CHARMS[rolls.applyAsInt(SPIRIT_CHARMS.length)];
                boolean breaks = jar && rolls.applyAsInt(10) == 0;
                Item[] in = breaks ? new Item[]{new Item(EMPTY_JAR, 1)} : new Item[0];
                Item[] out = {new Item(charm[0], charm[1])};
                if (!(breaks ? Native950Skilling.canExchange(p, in, out) : Native950Skilling.canGiveItems(p, out))) { p.sendMessage("You need a free backpack space to loot the impling."); return -1; }
                if (!(breaks ? Native950Skilling.exchange(p, in, out) : Native950Skilling.giveItems(p, out))) return -1;
                caught = "You catch the spirit impling and loot its charms.";
                if (breaks) p.sendMessage("The empty jar shatters in your hands.");
            } else if (jar) {
                if (!Native950Skilling.exchange(p, new Item[]{new Item(EMPTY_JAR, 1)}, new Item[]{new Item(kind.jar, 1)})) return -1;
                caught = "You catch the " + kind.name.toLowerCase(java.util.Locale.ROOT) + ".";
            } else {
                List<Item> loot = roll(kind, p, rolls);
                Item[] out = loot.toArray(new Item[loot.size()]);
                if (!Native950Skilling.canGiveItems(p, out)) { p.sendMessage("You need more backpack space to loot the impling."); return -1; }
                if (!Native950Skilling.giveItems(p, out)) return -1;
                caught = "You catch the " + kind.name.toLowerCase(java.util.Locale.ROOT) + " and loot it.";
            }
            resolved = true;
            double xp = puro ? kind.puroXp : kind.xp;
            Native950HunterBoosts.award(p, xp);
            Native950Urns.fill(p, Skills.HUNTER, kind.level, xp);
            p.addCreaturesCaught();
            Native950LeaguesGlobal.hunted(p);
            Native950LeaguesGlobal.impling(p, kind.name);
            if (puro) Native950LeaguesLumbridge.impling(p);
            p.sendMessage(caught);
            if (!Native950HunterSkills15PuroPuro.captured(npc)) // SKILLS15 hunter: a Puro-Puro maze impling respawns somewhere random
                Native950World.getInstance().respawnCapturedButterfly(npc, RESPAWN_TICKS);
            return -1;
        }
        @Override public void stop(Player p) { if (!resolved) p.setNextAnimation(new Animation(-1)); p.setNextFaceEntity(null); setActionDelay(p, 1); }
    }

    // ------------------------------------------------------------------ loot

    static int energyTier(int divination) {
        int tier = 0;
        for (int i = 0; i < ENERGY_LEVEL.length; i++) if (divination >= ENERGY_LEVEL[i]) tier = i;
        return tier;
    }
    static int tiered(int[][] table, int divination) {
        int id = table[0][0];
        for (int[] row : table) if (divination >= row[1]) id = row[0];
        return id;
    }

    /** The items one jar pays (without the empty jar). */
    static List<Item> roll(Kind k, Player p, IntUnaryOperator rolls) {
        List<Item> out = new ArrayList<Item>();
        int divination = p == null ? 1 : p.getSkills().getLevel(Skills.DIVINATION);
        if (k.jar == 31335) { // divine: one batch of the top energy, 19/20 80-120, 1/20 800-1200
            boolean big = rolls.applyAsInt(20) == 0;
            out.add(new Item(ENERGY[energyTier(divination)], big ? 800 + rolls.applyAsInt(401) : 80 + rolls.applyAsInt(41)));
        }
        int r = rolls.applyAsInt(k.total);
        for (Line line : k.main) {
            if (r >= line.weight) { r -= line.weight; continue; }
            Item item = resolve(line, divination, rolls);
            if (item != null) out.add(item);
            break;
        }
        for (Line line : k.tertiary) if (rolls.applyAsInt(line.weight) == 0) { Item item = resolve(line, divination, rolls); if (item != null) out.add(item); } // SKILLS11P2: token rows (kingly triskelion)
        return out;
    }

    private static int amount(Line line, IntUnaryOperator rolls) { return line.min >= line.max ? line.min : line.min + rolls.applyAsInt(line.max - line.min + 1); }

    private static Item resolve(Line line, int divination, IntUnaryOperator rolls) {
        switch (line.token) {
            case "NOTHING": return null;
            case "TIER_PORTER": return new Item(tiered(PORTER, divination), 1);
            case "TIER_RESTORATION": return new Item(tiered(RESTORATION, divination), 1);
            case "TIER_ENERGY_LOWER": return new Item(ENERGY[Math.max(0, energyTier(divination) - 1)], amount(line, rolls));
            case "TRISKELION": return new Item(TRISKELION[rolls.applyAsInt(TRISKELION.length)], 1);
            case "THINKER": return new Item(THINKER[rolls.applyAsInt(THINKER.length)], 1);
            default: return new Item(line.item, amount(line, rolls));
        }
    }

    public static boolean loot(Player p, int slot, int id, int option) { return loot(p, slot, id, option, bound -> ThreadLocalRandom.current().nextInt(bound)); }

    static boolean loot(Player p, int slot, int id, int option, IntUnaryOperator rolls) {
        Kind k = forJar(id);
        if (!Native950ThievingHunterAssets.ready(p) || Native950Thieving.underCombat(p) || slot < 0 || slot >= 28 || option != 3 || !supported(k)) return false;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != id || held.getAmount() != 1 || held.getAttributes() != null || held.getCharges() != 0) return false;
        List<Item> rewards = roll(k, p, rolls);
        boolean breaks = rolls.applyAsInt(10) == 0; // "Impling jar ... 9/10"
        if (!breaks) rewards.add(new Item(EMPTY_JAR, 1));
        Item[] output = rewards.toArray(new Item[rewards.size()]);
        if (!Native950Skilling.canExchangeSlot(p, slot, id, 1, output)) { p.sendMessage("Free some backpack space before looting this impling jar."); return false; }
        if (!Native950Skilling.exchangeSlot(p, slot, id, 1, output)) return false;
        p.getActionManager().forceStop();
        p.sendMessage("You loot the impling jar.");
        if (breaks) p.sendMessage("The empty jar shatters in your hands.");
        return true;
    }

    /** Every table item still carries the jar page's name in the 950 cache (noted rows are checked by their base). */
    static List<String> drifted() {
        List<String> out = new ArrayList<String>();
        for (Kind k : kinds()) for (List<Line> lines : java.util.Arrays.asList(k.main, k.tertiary)) for (Line l : lines) {
            if (l.item <= 0) continue;
            try {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(l.item);
                String name = d.getName();
                if (d.certTemplateId != -1 && d.certId != -1) name = ItemDefinitions.getItemDefinitions(d.certId).getName();
                if (!l.name.equals(name)) out.add(l.item + " " + l.name + " != " + name);
            } catch (RuntimeException e) { out.add(l.item + " " + l.name + " unreadable"); }
        }
        return out;
    }

    private static void load() { load("/native950/hunter-rare-implings-950.tsv", false); load("/native950/hunter-implings-950.tsv", true); } // SKILLS11P2 hunter
    private static void load(String resource, boolean ordinary) {
        try (InputStream in = Native950HunterRareImplings.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Missing 950 impling table " + resource);
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "ISO-8859-1"));
            for (String line = r.readLine(); line != null; line = r.readLine()) {
                if (line.endsWith("\r")) line = line.substring(0, line.length() - 1);
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t", -1);
                if (c[0].equals("IMPLING")) {
                    String[] ids = c[5].split(",");
                    int[] npcs = new int[ids.length];
                    for (int i = 0; i < ids.length; i++) npcs[i] = Integer.parseInt(ids[i].trim());
                    Kind k = new Kind(c[1], Integer.parseInt(c[2]), Integer.parseInt(c[3]), Double.parseDouble(c[4]), npcs);
                    k.ordinary = ordinary;
                    if (c.length > 7) { k.puroXp = Double.parseDouble(c[6]); for (String id : c[7].split(",")) { k.puro.add(Integer.parseInt(id.trim())); BY_NPC.put(Integer.parseInt(id.trim()), k); } }
                    BY_JAR.put(k.jar, k);
                    for (int id : npcs) BY_NPC.put(id, k);
                } else {
                    Kind k = BY_JAR.get(Integer.parseInt(c[1]));
                    boolean numeric = c[3].matches("\\d+");
                    Line l = new Line(Integer.parseInt(c[2]), numeric ? "ITEM" : c[3], numeric ? Integer.parseInt(c[3]) : 0,
                            Integer.parseInt(c[4]), Integer.parseInt(c[5]), c[6]);
                    if (c[0].equals("MAIN")) { k.main.add(l); k.total += l.weight; }
                    else if (c[0].equals("TERT")) k.tertiary.add(l);
                    else throw new IllegalStateException("Bad rare impling row: " + line);
                }
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
    }
}
