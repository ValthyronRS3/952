package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Kami, the Arc's impling-like spirits (RS3 wiki <i>Kami</i>): bakami (23430-23437, Hunter 90, 500-675 XP) wander the
 * named islands and orokami (23438-23445, Hunter 95, 1,000-1,350 XP, rare masks) the uncharted isles. They are
 * "caught barehanded" ([Catch]) for Hunter XP and one item of the kind's wiki drop list. The journal records every kind
 * caught; with all sixteen, Sensei Seaworth (23446) offers the wiki's reward choice - double loot or triple experience
 * on every later catch.
 *
 * <p>Spawning: the wiki's spawn chances (oily/bundling 20%, salty/stalking 15%, foraging/ancestral 10%,
 * murderous/fortunate 5%) pick each spirit's kind. APPROXIMATION: the wiki pins no kami spawn tiles; eight bakami
 * wander near the seven islands' landing tiles and re-appear at another island after a catch. ASSUMPTIONS: the catch
 * chance (65% at the requirement, +3% a level, at most 95%) is not published. PASS 2: the loot is the wiki's jar tables
 * ({@link Native950ArcKamiLoot}), an impling jar catches the spirit in a jar, and Seaworth also gives his 50,000-XP
 * Hunter lamp.
 */
final class Native950ArcKami {
    static final int FIRST_BAKAMI = 23430, FIRST_OROKAMI = 23438, SEAWORTH = 23446;
    static final int[] SPAWN_WEIGHT = {20, 20, 15, 15, 10, 10, 5, 5};
    static final int[] MASKS = {38788, 38790, 38792, 38794, 38796, 38798, 38800, 38802};
    static final int REWARD_DOUBLE_LOOT = 1 << 16, REWARD_TRIPLE_XP = 1 << 17;

    /** The eight named-island bakami, one slot each (slot i starts near island i % 7). */
    private static final NPC[] SLOTS = new NPC[8];

    private Native950ArcKami() { }

    static boolean isKami(int id) { return id >= FIRST_BAKAMI && id < FIRST_OROKAMI + 8; }
    static int kind(int id) { return (id - FIRST_BAKAMI) % 8; }
    static boolean orokami(int id) { return id >= FIRST_OROKAMI; }
    static int level(int id) { return orokami(id) ? 95 : 90; }
    static int xp(int id) { return (orokami(id) ? 1000 : 500) + (orokami(id) ? 50 : 25) * kind(id); }

    /** A kind by the wiki's spawn chances. */
    static int rollKind() {
        int pick = Native950ArcGathering.random.applyAsInt(100), at = 0;
        for (int i = 0; i < SPAWN_WEIGHT.length; i++) { at += SPAWN_WEIGHT[i]; if (pick < at) return i; }
        return 0;
    }

    static int[] npcIds() { int[] ids = new int[17]; for (int i = 0; i < 16; i++) ids[i] = FIRST_BAKAMI + i; ids[16] = SEAWORTH; return ids; }

    /** Region population: places the empty bakami slots whose starting island's landing tile is in this region. */
    static synchronized int populateRegion(int regionId) {
        if (com.rs.cache.Cache.STORE == null) return 0;
        Native950ArcTravel.Island[] islands = Native950ArcTravel.Island.values();
        int placed = 0;
        for (int i = 0; i < SLOTS.length; i++) {
            if (SLOTS[i] != null && !SLOTS[i].hasFinished()) continue;
            Native950ArcTravel.Island island = islands[i % 7];
            if (island.teleport.getRegionId() != regionId) continue;
            if (place(i, island, i)) placed++;
        }
        return placed;
    }

    private static boolean place(int slot, Native950ArcTravel.Island island, int salt) {
        WorldTile t = near(island.teleport, salt);
        if (t == null) return false;
        try {
            NPC n = NPC.createNative950Diagnostic(FIRST_BAKAMI + rollKind(), t);
            Native950World.getInstance().addAuthoredNpc(n, null, 6);
            SLOTS[slot] = n;
            return true;
        } catch (RuntimeException refused) { return false; /* a blocked or unloaded tile: that spirit is skipped */ }
    }

    static WorldTile near(WorldTile base, int salt) {
        World.getRegion(base.getRegionId(), true);
        for (int r = 3; r <= 8; r++) for (int k = 0; k < 8; k++) {
            int dx = (int) Math.round(r * Math.cos((k + salt) * Math.PI / 4)), dy = (int) Math.round(r * Math.sin((k + salt) * Math.PI / 4));
            if (World.isFloorFree(0, base.getX() + dx, base.getY() + dy, 1)) return new WorldTile(base.getX() + dx, base.getY() + dy, 0);
        }
        return null;
    }

    static synchronized List<NPC> wanderers() { List<NPC> out = new ArrayList<>(); for (NPC n : SLOTS) if (n != null && !n.hasFinished()) out.add(n); return out; }
    static synchronized void worldCleared() { java.util.Arrays.fill(SLOTS, null); }

    /** Catch chance: 65% at the requirement, +3% per level above, at most 95% (assumed). */
    static double chance(int level, int need) { return Math.min(0.95, 0.65 + 0.03 * Math.max(0, level - need)); }

    static void interact(Player p, NPC n, String label) {
        if (n.getId() == SEAWORTH) { seaworth(p, n); return; }
        int need = level(n.getId());
        if (p.getSkills().getLevel(Skills.HUNTER) < need) { p.sendMessage("You need a Hunter level of " + need + " to catch this spirit."); return; }
        p.setNextAnimation(new Animation(6605));
        p.setNextFaceEntity(n);
        if (!Native950ArcGathering.roll(chance(p.getSkills().getLevel(Skills.HUNTER), need))) { p.sendMessage("The spirit slips through your fingers."); return; }
        catchKami(p, n);
    }

    static boolean catchKami(Player p, NPC n) {
        // PASS 2: the wiki's jar loot tables (Native950ArcKamiLoot); an impling jar in the backpack catches the kami in it.
        int id = n.getId(), table = id - FIRST_BAKAMI;
        Native950ArcState s = Native950ArcState.get(p);
        if (p.getInventory().containsItem(Native950ArcKamiLoot.IMPLING_JAR, 1)) {
            if (!Native950Skilling.exchange(p, new Item[]{new Item(Native950ArcKamiLoot.IMPLING_JAR, 1)}, new Item[]{new Item(Native950ArcKamiLoot.FIRST_JAR + table, 1)})) {
                p.sendMessage("You need more backpack space to hold the jar."); return false;
            }
        } else {
            List<Item> rolls = new ArrayList<>();
            rolls.add(Native950ArcKamiLoot.roll(table));
            if ((s.kamiCaught & REWARD_DOUBLE_LOOT) != 0) rolls.add(Native950ArcKamiLoot.roll(table)); // "the loot table is rolled twice"
            if (!Native950Skilling.giveItems(p, Native950ArcKamiLoot.expand(rolls))) { p.sendMessage("You need more backpack space to hold what the spirit carries."); return false; }
        }
        double xp = xp(id) * ((s.kamiCaught & REWARD_TRIPLE_XP) != 0 ? 3 : 1);
        p.getSkills().addXp(Skills.HUNTER, xp);
        int bit = 1 << (id - FIRST_BAKAMI);
        boolean fresh = (s.kamiCaught & bit) == 0;
        s.kamiCaught |= bit; s.save(p);
        p.sendMessage("You catch the " + n.getName().toLowerCase() + (fresh ? " - a new kami for your Arc journal (" + Integer.bitCount(s.kamiCaught & 0xFFFF) + " of 16)." : "."));
        relocate(n);
        return true;
    }

    /** A caught named-island bakami re-appears at another island; an uncharted orokami is gone. */
    static synchronized void relocate(NPC n) {
        if (Native950ArcUncharted.forgetKami(n)) return;
        for (int i = 0; i < SLOTS.length; i++) if (SLOTS[i] == n) {
            SLOTS[i] = null;
            Native950World.getInstance().removeAuthoredNpc(n);
            World.removeNative950Npc(n);
            Native950ArcTravel.Island[] islands = Native950ArcTravel.Island.values();
            place(i, islands[Native950ArcGathering.random.applyAsInt(7)], Native950ArcGathering.random.applyAsInt(8));
            return;
        }
    }

    static void seaworth(Player p, NPC n) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            Native950ArcState s = Native950ArcState.get(p);
            int caught = Integer.bitCount(s.kamiCaught & 0xFFFF);
            if (caught < 16) return steps(say(SEAWORTH, "The kami of the Arc are mischievous things. You have caught " + caught + " of the 16 kinds. Catch them all and I shall teach you something."));
            if ((s.kamiCaught & (REWARD_DOUBLE_LOOT | REWARD_TRIPLE_XP)) != 0)
                return steps(say(SEAWORTH, "You have mastered the kami. Would you change your focus?"),
                        menu("Kami reward", labels("Double loot.", "Triple experience.", "Keep it as it is."),
                                steps(perform(() -> choose(p, REWARD_DOUBLE_LOOT))), steps(perform(() -> choose(p, REWARD_TRIPLE_XP))), steps(END)));
            return steps(say(SEAWORTH, "Every kami of the Arc! Choose how the spirits will reward you from now on."),
                    menu("Kami reward", labels("Double loot.", "Triple experience."),
                            steps(perform(() -> choose(p, REWARD_DOUBLE_LOOT))), steps(perform(() -> choose(p, REWARD_TRIPLE_XP)))));
        }, () -> p.withinDistance(n, 4)));
    }

    /** Seaworth's 50,000-XP Hunter lamp (wiki "Hunter XP lamp (The Arc)", 38771), given with the first choice. */
    static final int HUNTER_LAMP = 38771;

    static void choose(Player p, int reward) {
        Native950ArcState s = Native950ArcState.get(p);
        boolean first = (s.kamiCaught & (REWARD_DOUBLE_LOOT | REWARD_TRIPLE_XP)) == 0;
        if (first && !Native950Skilling.giveItem(p, HUNTER_LAMP, 1)) { p.sendMessage("You need a free backpack space for Seaworth's reward."); return; }
        s = Native950ArcState.get(p);
        s.kamiCaught = (s.kamiCaught & 0xFFFF) | reward; s.save(p);
        if (first) p.sendMessage("Sensei Seaworth hands you a Hunter XP lamp.");
        p.sendMessage(reward == REWARD_DOUBLE_LOOT ? "Kami will now give you double loot." : "Kami will now give you triple experience.");
    }
}
