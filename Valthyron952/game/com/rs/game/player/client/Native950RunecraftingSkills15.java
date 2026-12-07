package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/**
 * SKILLS15 runecrafting: the rune bonuses, crafting sounds and exalted essence rules the RS3 wiki states for altar crafting.
 *
 * <ul>
 *   <li>Crafting sounds - RS3 wiki "File:Crafting &lt;rune&gt; runes.ogg" pages, each
 *       {@code {{Sound effect license|Runecrafting|id=N}}}: air 45001, mind 45005, water 45003, earth 44992, fire 45000,
 *       body 44999, cosmic 44997, chaos 44995, astral 45004, nature 45002, law 44998, death 44993, blood 44994, soul 44996.
 *       The Ourania page plays "Crafting air runes.ogg" for "Crafting runes at the Ourania altar". None of them is a frame
 *       sound of any 950 sequence (tools/skills15/RcSeqScan over every sequence), so the server sends them; the craft
 *       sequence 791 has no frame sounds, so nothing is doubled. Armadyl runes are crafted at the air altar and use the air
 *       sound (INFERRED); the time altar has no wiki sound and stays silent (LIMIT).</li>
 *   <li>Explorer's ring 2/3/4 worn: "10% chance of an extra rune per essence at the air, water, earth, or fire altars"
 *       (Runecrafting -> Achievement diary rewards; Air altar: "a further 10% more runes when wearing ... explorer's ring 2
 *       (or higher)").</li>
 *   <li>Morytania legs 2/3/4 worn: "10% chance of an extra rune per essence at the blood altar"; ethereal legs "act as
 *       Morytania legs 2 if owned, at the blood altar" (Runecrafting -> Ethereal outfits) - read here as: the full ethereal
 *       outfit worn while Morytania legs 2 or better are owned.</li>
 *   <li>Ardougne cloak 2/3/4 owned: Ourania "rune output is increased by roughly 15%, though no extra experience is gained.
 *       The cloak does not need to be equipped or in the backpack" (Ourania Runecrafting Altar -> Mechanics).
 *       APPROX (wiki silent on the rule): each essence has a 15% chance of one extra rune drawn from the same Ourania table.</li>
 *   <li>Hero's Welcome: "a passive increase to crafted runes by 5% across the board" (Runecrafting -> Other). Granted only when
 *       that quest is native and complete (a reward cannot be earned from an unimplemented quest).</li>
 *   <li>Exalted essence 63938 (Havenhythe Part II, 28 Sep 2026): "quadrupling the runes crafted and providing three times as
 *       much experience for every exalted essence used. This uses up the essence one at a time (3 tick per essence) ...
 *       Using exalted essence requires level 65 Runecrafting ... They can be put into runecrafting pouches ... used with both
 *       catalytic and elemental anima stones. It will not work with powerburst of sorcery" and not at the soul altar or the
 *       necromancy altars (Exalted essence).</li>
 * </ul>
 */
final class Native950RunecraftingSkills15 {
    private Native950RunecraftingSkills15() { }

    static final int EXALTED_ESSENCE = 63938, EXALTED_LEVEL = 65, EXALTED_TICKS = 3, EXALTED_RUNES = 4, EXALTED_XP = 3;
    static final int[] EXPLORERS_RINGS = {13561, 13562, 19760};
    static final int[] MORYTANIA_LEGS = {24135, 24136, 24137};
    static final int[] ARDOUGNE_CLOAKS = {15347, 15349, 19748};
    static final double DIARY_CHANCE = 0.10, CLOAK_CHANCE = 0.15, HEROS_WELCOME = 0.05;

    /** Wiki sound id for crafting this rune at its altar, or -1. */
    static int craftSound(int rune) {
        switch (rune) {
            case 556: case 21773: return 45001; // air (Armadyl runes are crafted at the air altar: INFERRED)
            case 558: return 45005;
            case 555: return 45003;
            case 557: return 44992;
            case 554: return 45000;
            case 559: return 44999;
            case 564: return 44997;
            case 562: return 44995;
            case 9075: return 45004;
            case 561: return 45002;
            case 563: return 44998;
            case 560: return 44993;
            case 565: return 44994;
            case 566: return 44996;
            default: return -1;
        }
    }
    /** Ourania: "Crafting runes at the Ourania altar" plays Crafting air runes.ogg (Ourania Runecrafting Altar). */
    static final int OURANIA_SOUND = 45001;

    static void playCraftSound(Player p, int soundId) {
        if (p == null || soundId < 0 || !p.isNative950()) return;
        Native950QuestPresentation.sound(p, soundId);
    }

    static boolean wearing(Player p, int slot, int[] ids) {
        Item worn = p.getEquipment().getItem(slot);
        if (worn == null) return false;
        for (int id : ids) if (worn.getId() == id) return true;
        return false;
    }

    static boolean owns(Player p, int[] ids) {
        for (int id : ids) {
            try {
                if (p.getInventory().containsItem(id, 1)) return true;
                for (int slot = 0; slot < 19; slot++) { Item worn = p.getEquipment().getItem(slot); if (worn != null && worn.getId() == id) return true; }
                if (p.getBank() != null && p.getBank().getItem(id) != null) return true;
            } catch (RuntimeException unavailable) { /* no bank in this context */ }
        }
        return false;
    }

    static boolean elementalAltar(int rune) { return rune >= 554 && rune <= 557; }

    /** Morytania legs 2+ worn, or a complete ethereal outfit worn while Morytania legs 2+ are owned. */
    static boolean bloodLegs(Player p) {
        if (wearing(p, Equipment.SLOT_LEGS, MORYTANIA_LEGS)) return true;
        return Native950RunecraftingPouchTxn.outfitProtection(p) > 0 && owns(p, MORYTANIA_LEGS);
    }

    /** Extra runes from the achievement-diary items for {@code essence} essence crafted into {@code rune}. */
    static int diaryRunes(Player p, int rune, int essence, Native950BossRandom random) {
        if (p == null || essence <= 0) return 0;
        boolean ring = elementalAltar(rune) && wearing(p, Equipment.SLOT_RING, EXPLORERS_RINGS);
        boolean legs = rune == 565 && bloodLegs(p);
        if (!ring && !legs) return 0;
        int extra = 0;
        for (int i = 0; i < essence; i++) if (random.chance(DIARY_CHANCE)) extra++;
        return extra;
    }

    static boolean heroesWelcome(Player p) {
        if (p == null) return false;
        try {
            for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all())
                if ("Hero's Welcome".equalsIgnoreCase(q.name))
                    return Native950QuestRegistry.implemented(q.key) && Native950QuestRegistry.status(p, q.key) == 2;
        } catch (RuntimeException unavailable) { return false; }
        return false;
    }

    /** +5% runes after Hero's Welcome; the fraction rolls (the same rule as the ring of imbuing). */
    static int heroesWelcome(Player p, int runes, Native950BossRandom random) {
        if (runes <= 0 || !heroesWelcome(p)) return runes;
        double extra = runes * HEROS_WELCOME; int whole = (int) extra;
        return runes + whole + (random.chance(extra - whole) ? 1 : 0);
    }

    /** Ardougne cloak 2+ owned: extra Ourania runes (no experience); appended to {@code base}. */
    static Item[] ardougneCloak(Player p, Item[] base, int essence, Native950BossRandom random) {
        if (p == null || essence <= 0 || !owns(p, ARDOUGNE_CLOAKS)) return base;
        int extra = 0;
        for (int i = 0; i < essence; i++) if (random.chance(CLOAK_CHANCE)) extra++;
        if (extra == 0) return base;
        java.util.Map<Integer, Integer> counts = new java.util.LinkedHashMap<>();
        for (Item item : base) counts.merge(item.getId(), item.getAmount(), Integer::sum);
        for (Item item : Native950RunecraftingOurania.roll(extra)) counts.merge(item.getId(), item.getAmount(), Integer::sum);
        java.util.List<Item> out = new java.util.ArrayList<>();
        for (java.util.Map.Entry<Integer, Integer> e : counts.entrySet()) out.add(new Item(e.getKey(), e.getValue()));
        return out.toArray(new Item[0]);
    }

    // ------------------------------------------------------------------ exalted essence

    /** Altars that accept exalted essence: every fixed-rune altar (not Ourania, soul, necromancy) - Armadyl excluded. */
    static boolean exaltedAltar(Native950Runecrafting.Altar altar) {
        return altar != null && !altar.randomOutput();
    }

    static int exalted(Player p) {
        return p.getInventory().getAmountOf(EXALTED_ESSENCE) + Native950RunecraftingPouches.available(p, EXALTED_ESSENCE)
            + Native950RunecraftingSkills15Ethereal.available(p, EXALTED_ESSENCE);
    }

    /**
     * A client varbit for this skill's own UI state (attuner, wicked hood): stored in the vars manager and written as a native
     * VARBIT frame. The legacy send path refuses varps the 947 binding table does not declare (varp 11831, 2976, 2363).
     */
    static void varbit(Player p, int id, int value) {
        if (p == null || !p.isNative950()) return;
        try { p.getVarsManager().setVarBit(id, value); } catch (RuntimeException noStore) { /* no store */ }
        io.netty.channel.Channel c = p.getRealChannel();
        if (c != null && c.isActive())
            c.write(value >= 0 && value <= 255 ? com.rs.network.protocol.modern950.Native950Packets.varbitSmall(id, value)
                : com.rs.network.protocol.modern950.Native950Packets.varbitLarge(id, value));
    }

    static boolean exaltedItem(Native950ItemCatalog.Entry entry) {
        return entry != null && "Exalted essence".equals(entry.name) && !entry.stackable;
    }
}
