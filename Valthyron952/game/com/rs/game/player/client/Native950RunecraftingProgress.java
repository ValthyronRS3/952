package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.ByteBuffer;

/**
 * Runecrafting drops tied to how the player reached the altar (RS3 wiki, state after the 29 Sep 2025 update + hotfix).
 *
 * <ul>
 *   <li>Abyssal runic synapse 58474: one per 10,000 essence crafted with the Abyss buff at level 110 ("Standardised drop
 *       thresholds: Abyssal Runic Synapse now drops after 10,000 essence crafted"). Message: "You find a fleshy growth whilst
 *       crafting runes." The achievement prerequisite (Crafting to Your Own Rune) has no native tracker and is not enforced.</li>
 *   <li>Ilme's thread 58458: once only, after 7,500 essence crafted at level 105+ entering a temple without the Abyss
 *       (necrotic runes included).</li>
 *   <li>Magical thread 47661: "occasionally" when crafting through the Abyss, the odds scaling with the essence (soul runes:
 *       charges) bound at once. The per-essence odds are unpublished; APPROXIMATION 1/544 per essence, derived from the
 *       wiki's only worked figure (Wilderness sword 4, +33.3%: 102 essence per run averages one thread per 4 runs). Level,
 *       rune type and amount crafted do not change it. Wilderness-task boosts have no native tracker.</li>
 * </ul>
 * The Abyss buff is the transient "entered through an Abyss rift" state: set by a rift, cleared by any other entry.
 * Counters persist in feature tag {@link #TAG}: version byte, int synapse essence, int Ilme essence, byte Ilme received,
 * then (version 2) the eternal-weapon project: byte weapon (-1 none), byte tier, byte mode (0 imbue, 1 ascend), int progress,
 * then (version 3) seven ints: essence used on each Runecrafting glove type (air, water, earth, fire, chaos, death, blood).
 */
final class Native950RunecraftingProgress {
    static final int TAG = 44, VERSION = 3, V1_BYTES = 10, V2_BYTES = 17, BYTES = 45, GLOVES = 7;
    static final int SYNAPSE = 58474, ILME_THREAD = 58458, MAGICAL_THREAD = 47661;
    static final int SYNAPSE_ESSENCE = 10000, ILME_ESSENCE = 7500;
    static final double THREAD_PER_ESSENCE = 1D / 544D;
    private static final String VIA_ABYSS = "native950.rc.viaAbyss";

    private Native950RunecraftingProgress() { }

    static void enteredViaAbyss(Player p, boolean abyss) {
        if (p == null) return;
        if (abyss) p.getTemporaryAttributtes().put(VIA_ABYSS, Boolean.TRUE); else p.getTemporaryAttributtes().remove(VIA_ABYSS);
    }
    static boolean viaAbyss(Player p) { return p != null && Boolean.TRUE.equals(p.getTemporaryAttributtes().get(VIA_ABYSS)); }

    /** {synapse essence, Ilme essence, Ilme received}. */
    static int[] read(Player p) { int[] all = readAll(p); return new int[]{all[0], all[1], all[2]}; }
    /** {synapse essence, Ilme essence, Ilme received, project weapon (-1 none), project tier, project mode, project progress}. */
    static int[] readAll(Player p) {
        int[] none = new int[7 + GLOVES]; none[3] = -1;
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (raw == null || !(raw.length == V1_BYTES && raw[0] == 1 || raw.length == V2_BYTES && raw[0] == 2 || raw.length == BYTES && raw[0] == VERSION)) return none;
        ByteBuffer b = ByteBuffer.wrap(raw); b.get();
        int synapse = b.getInt(), ilme = b.getInt(), got = b.get();
        if (synapse < 0 || synapse >= SYNAPSE_ESSENCE || ilme < 0 || ilme > ILME_ESSENCE || got < 0 || got > 1) return none;
        int weapon = -1, tier = 0, mode = 0, progress = 0;
        if (raw.length >= V2_BYTES) { weapon = b.get(); tier = b.get(); mode = b.get(); progress = b.getInt(); }
        if (weapon < -1 || weapon > 2 || tier < 0 || tier > 6 || mode < 0 || mode > 1 || progress < 0 || progress > 100000) { weapon = -1; tier = mode = progress = 0; }
        int[] out = new int[7 + GLOVES]; out[0] = synapse; out[1] = ilme; out[2] = got; out[3] = weapon; out[4] = tier; out[5] = mode; out[6] = progress;
        if (raw.length == BYTES) for (int i = 0; i < GLOVES; i++) { int used = b.getInt(); out[7 + i] = used < 0 || used >= 1000 ? 0 : used; }
        return out;
    }
    static void write(Player p, int[] v) {
        int[] all = readAll(p);
        System.arraycopy(v, 0, all, 0, Math.min(v.length, all.length));
        ByteBuffer b = ByteBuffer.allocate(BYTES); b.put((byte) VERSION).putInt(all[0]).putInt(all[1]).put((byte) all[2])
            .put((byte) all[3]).put((byte) all[4]).put((byte) all[5]).putInt(all[6]);
        for (int i = 0; i < GLOVES; i++) b.putInt(all[7 + i]);
        Native950FeatureState.put(p, TAG, b.array());
    }
    static void project(Player p, int weapon, int tier, int mode, int progress) {
        int[] all = readAll(p); all[3] = weapon; all[4] = tier; all[5] = mode; all[6] = progress; write(p, all);
    }

    /**
     * One completed binding at an altar. {@code essence} is the essence bound (for soul runes, the charges used for the
     * thread roll and the essence equivalent for the counters is ignored - soul runes bind charges, not essence).
     */
    static void crafted(Player p, int essence, int threadUnits, Native950BossRandom random) {
        if (p == null || essence < 0) return;
        int level = p.getSkills().getLevelForXp(Skills.RUNECRAFTING);
        int[] v = read(p); boolean changed = false;
        if (viaAbyss(p)) {
            if (threadUnits > 0 && random.chance(Math.min(1D, threadUnits * THREAD_PER_ESSENCE))) award(p, MAGICAL_THREAD, "You find a length of magical thread whilst crafting runes.");
            if (level >= 110 && essence > 0) {
                v[0] += essence; changed = true;
                while (v[0] >= SYNAPSE_ESSENCE) { v[0] -= SYNAPSE_ESSENCE; award(p, SYNAPSE, "You find a fleshy growth whilst crafting runes."); }
            }
        } else if (level >= 105 && v[2] == 0 && essence > 0) {
            v[1] = Math.min(ILME_ESSENCE, v[1] + essence); changed = true;
            if (v[1] >= ILME_ESSENCE) { v[1] = 0; v[2] = 1; award(p, ILME_THREAD, "You find a strand of Ilme's thread whilst crafting runes."); }
        }
        if (changed) write(p, v);
    }

    /** Runecrafting gloves (Fist of Guthix): {glove item, rune}. Double experience for that rune for 1,000 essence, then they crumble. */
    static final int[][] GLOVE_RUNES = {{12863, 556}, {12864, 555}, {12865, 557}, {35351, 554}, {35352, 562}, {35353, 560}, {35354, 565}};
    /**
     * Essence of this binding that the worn gloves double. Spends the gloves' charges and destroys them at 1,000 essence
     * ("The charges in your gloves have been used up and they crumble to dust.").
     */
    static int gloveEssencePreview(Player p, int rune, int essence) {
        Item hands = p.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_HANDS);
        if (hands == null || essence <= 0) return 0;
        for (int i = 0; i < GLOVE_RUNES.length; i++)
            if (GLOVE_RUNES[i][0] == hands.getId() && GLOVE_RUNES[i][1] == rune)
                return Math.min(essence, 1000 - readAll(p)[7 + i]);
        return 0;
    }
    static int gloveEssence(Player p, int rune, int essence) {
        int hands = p.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_HANDS) == null ? -1 : p.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_HANDS).getId();
        for (int i = 0; i < GLOVE_RUNES.length; i++) {
            if (GLOVE_RUNES[i][0] != hands || GLOVE_RUNES[i][1] != rune || essence <= 0) continue;
            int[] all = readAll(p); int doubled = Math.min(essence, 1000 - all[7 + i]);
            all[7 + i] += doubled;
            if (all[7 + i] >= 1000) {
                all[7 + i] = 0; p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS, null); p.getEquipment().refresh(com.rs.game.player.Equipment.SLOT_HANDS);
                p.getAppearence().generateAppearenceData(); p.sendMessage("The charges in your gloves have been used up and they crumble to dust.");
            }
            write(p, all); return doubled;
        }
        return 0;
    }
    /** Ring of imbuing: +10% to the runes an altar makes (not combination runes, Ourania or ascension); fractions roll. */
    static final int RING_OF_IMBUING = 56418;
    static int ringOfImbuing(Player p, int runes, Native950BossRandom random) {
        com.rs.game.item.Item ring = p.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_RING);
        if (ring == null || ring.getId() != RING_OF_IMBUING || runes <= 0) return runes;
        double extra = runes * 0.1; int whole = (int) extra;
        return runes + whole + (random.chance(extra - whole) ? 1 : 0);
    }

    /**
     * Anima stones (RS3 wiki "Elemental/Catalytic/Necrotic anima stone"): +2 to the rune multiplier, one stone consumed from the
     * backpack per essence (per charge for soul runes), no extra experience, never for combination runes. The Runecrafting cape
     * family "provides an unknown chance to act as an anima stone whilst crafting runes" ("Your skillcape perk triggers and acts
     * as an anima stone."): APPROXIMATION 10% per essence not already covered by a stone, the chance being unpublished.
     * Returns the extra runes; the stones are removed here.
     */
    static final int ELEMENTAL_ANIMA = 54018, CATALYTIC_ANIMA = 54019, NECROTIC_ANIMA = 59361;
    static final double CAPE_ANIMA_CHANCE = 0.10;
    static int animaStone(int rune) {
        if (rune >= 554 && rune <= 557) return ELEMENTAL_ANIMA;
        if (rune >= 55337 && rune <= 55340) return NECROTIC_ANIMA;
        switch (rune) { case 558: case 559: case 560: case 561: case 562: case 563: case 564: case 565: case 566: case 9075: case 58450: case 21773: return CATALYTIC_ANIMA; default: return -1; }
    }
    /** Stones and their extra runes belong to the same exchange as the essence. */
    static final class Anima {
        final int stone, stones, rune, extra, cape;
        Anima(int stone, int stones, int rune, int cape) {
            this.stone = stone; this.stones = stones; this.rune = rune; this.cape = cape;
            extra = Math.multiplyExact(stones + cape, 2);
        }
        void ingredients(java.util.List<Item> into) { if (stones > 0) into.add(new Item(stone, stones)); }
        Item[] outputs(Item[] base) {
            if (extra == 0) return base;
            java.util.List<Item> out = new java.util.ArrayList<>(); boolean merged = false;
            for (Item item : base) {
                if (item.getId() == rune && !merged) {
                    out.add(new Item(rune, Math.addExact(item.getAmount(), extra))); merged = true;
                } else out.add(item);
            }
            if (!merged) out.add(new Item(rune, extra));
            return out.toArray(new Item[0]);
        }
        void completed(Player p) {
            if (cape > 0) p.sendMessage("<col=3cb71e>Your skillcape perk triggers and acts as an anima stone.</col>");
        }
    }
    static Anima animaPlan(Player p, int rune, int units, Native950BossRandom random) {
        int stone = animaStone(rune);
        int stones = stone < 0 || units <= 0 ? 0 : Math.min(units, p.getInventory().getAmountOf(stone));
        int cape = 0;
        if (stone >= 0 && Native950SkillcapePerks.runecrafting(p))
            for (int i = stones; i < units; i++) if (random.chance(CAPE_ANIMA_CHANCE)) cape++;
        return new Anima(stone, stones, rune, cape);
    }
    static int animaBonus(Player p, int rune, int units, Native950BossRandom random) {
        Anima plan = animaPlan(p, rune, units, random);
        if (plan.stones > 0 && !Native950Skilling.consumeItem(p, plan.stone, plan.stones)) return 0;
        plan.completed(p); return plan.extra;
    }

    private static void award(Player p, int item, String message) {
        if (!Native950Skilling.giveItem(p, item, 1)) World.addGroundItem(new Item(item, 1), new WorldTile(p), p, true, 60);
        p.sendMessage("<col=00ff00>" + message + "</col>");
    }
}
