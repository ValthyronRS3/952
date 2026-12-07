package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Zemouregal & Vorkath rewards (wiki "Zemouregal & Vorkath" rev 37182386 and the three "loot" item pages, loot.tsv).
 *
 * <p>Completion puts the mode's casket (story 56070 / normal 56071 / hard 56072) into the reward custody (tag 41) of every
 * eligible player - "All players who dealt damage to Zemouregal and Vorkath will be eligible for a chest, as long as they
 * were in the pre-staging area" - with Zemouregal's nexus at 100 normal + hard kills. Tertiaries (weapon override token,
 * Vorkath's head, the claw through the pet rules) go straight to the backpack. Caskets are opened from the backpack:
 * 1 / 4 / 8 rolls, "The unique items ... are only rolled once per chest, in the first slot", every non-stackable reward noted.
 */
final class Native950BZemouregalVorkathRewards {
    static final int CASKET_STORY = 56070, CASKET_NORMAL = 56071, CASKET_HARD = 56072, NEXUS = 56143;
    static final int[] LOG_ITEMS = {56079, 56321, 56068, 56143};

    static final class Row {
        final String mode, kind, name; final int item, min, max, numerator, denominator;
        Row(Map<String, String> m) {
            mode = Native950BossDataTable.required(m, "mode"); kind = Native950BossDataTable.required(m, "kind"); name = Native950BossDataTable.required(m, "name");
            item = Native950BossDataTable.integer(m, "item"); min = Native950BossDataTable.integer(m, "min"); max = Native950BossDataTable.integer(m, "max");
            numerator = Native950BossDataTable.integer(m, "numerator"); denominator = Native950BossDataTable.integer(m, "denominator");
            if (Long.parseLong(Native950BossDataTable.required(m, "revid")) <= 0 || min < 0 || max < min || numerator < 0 || denominator < 1)
                throw new IllegalArgumentException("Invalid Zemouregal & Vorkath loot row " + name);
        }
    }

    private static List<Row> rows;

    private Native950BZemouregalVorkathRewards() { }

    static synchronized List<Row> rows() {
        if (rows == null) {
            List<Row> parsed = new ArrayList<Row>();
            for (Map<String, String> m : Native950BossDataTable.load(Native950BZemouregalVorkath.KEY, "loot.tsv")) parsed.add(new Row(m));
            for (String mode : new String[]{"story", "normal", "hard"}) {
                int total = 0; for (Row r : parsed) if (r.mode.equals(mode) && r.kind.equals("COMMON")) total += r.numerator;
                if (total != 1000) throw new IllegalStateException("Common loot of " + mode + " must total 1000/1000: " + total);
            }
            rows = Collections.unmodifiableList(parsed);
        }
        return rows;
    }

    static List<Row> rows(String mode, String kind) {
        List<Row> out = new ArrayList<Row>();
        for (Row r : rows()) if (r.mode.equals(mode) && r.kind.equals(kind)) out.add(r);
        return out;
    }

    static int rolls(String mode) { return rows(mode, "ROLLS").get(0).min; }

    static int casket(Native950BZemouregalVorkathFight.Mode mode) { return rows(mode.key, "CHEST").get(0).item; }

    static String modeOfCasket(int item) {
        for (Row r : rows()) if (r.kind.equals("CHEST") && r.item == item) return r.mode;
        return null;
    }

    /** One chest's rewards, noted where not stackable ("All items are awarded in noted form if not stackable"). */
    static List<Item> roll(String mode, Native950BossRandom random) {
        List<Item> out = new ArrayList<Item>();
        for (Item item : rollRaw(mode, random)) out.add(noted(item));
        return merge(out);
    }

    /** The chest's picks before noting: slot 1 tries the uniques once, every other slot (and a missed unique) a common. */
    static List<Item> rollRaw(String mode, Native950BossRandom random) {
        List<Item> out = new ArrayList<Item>();
        int count = rolls(mode);
        List<Row> uniques = rows(mode, "UNIQUE"), commons = rows(mode, "COMMON");
        for (int slot = 0; slot < count; slot++) {
            Row chosen = slot == 0 ? unique(uniques, random.unit()) : null;
            if (chosen == null) chosen = common(commons, random.between(0, 999));
            if (chosen != null) out.add(new Item(chosen.item, random.between(chosen.min, chosen.max)));
        }
        return out;
    }

    /** One roll against the listed rare chances in wiki order; "If not chosen, a common drop is given." */
    static Row unique(List<Row> uniques, double roll) {
        double cumulative = 0;
        for (Row u : uniques) { cumulative += (double) u.numerator / u.denominator; if (roll < cumulative) return u; }
        return null;
    }

    static Row common(List<Row> commons, int perMille) {
        int cumulative = 0;
        for (Row c : commons) { cumulative += c.numerator; if (perMille < cumulative) return c; }
        return null;
    }

    static Item noted(Item item) {
        ItemDefinitions def = ItemDefinitions.getItemDefinitions(item.getId());
        if (def == null || def.isStackable() || def.isNoted() || def.certId < 0) return item;
        return new Item(def.certId, item.getAmount());
    }

    static List<Item> merge(List<Item> items) {
        Map<Integer, Integer> merged = new LinkedHashMap<Integer, Integer>();
        for (Item i : items) merged.merge(i.getId(), i.getAmount(), Integer::sum);
        List<Item> out = new ArrayList<Item>();
        for (Map.Entry<Integer, Integer> e : merged.entrySet()) out.add(new Item(e.getKey(), e.getValue()));
        return out;
    }

    /** Backpack "Open" on a casket: transactional (the casket is consumed only when every reward fits). */
    static boolean open(Player p, int slot, int casketId) {
        String mode = modeOfCasket(casketId);
        if (p == null || mode == null) return false;
        List<Item> loot = roll(mode, Native950BossRandom.live());
        if (!Native950Skilling.exchangeSlot(p, slot, casketId, 1, loot.toArray(new Item[0]))) {
            p.sendMessage("You need more free backpack space to open this casket.");
            return false;
        }
        for (Item item : loot) {
            int base = unnoted(item.getId());
            for (int log : LOG_ITEMS) if (log == base) Native950BossRecords.recordDrop(p, Native950BZemouregalVorkath.VORKATH, base, item.getAmount());
        }
        return true;
    }

    static int unnoted(int id) {
        ItemDefinitions def = ItemDefinitions.getItemDefinitions(id);
        return def != null && def.isNoted() && def.certId >= 0 ? def.certId : id;
    }

    static boolean unclaimed(Player p) { return !Native950BossRewardContainers.contents(p, Native950BZemouregalVorkath.KEY).isEmpty(); }

    /** Sofia "Spoils of war" / Claim loot and the statue's Claim loot. */
    /**
     * BOSSAUTH citadel: the transcripts' wording and form - Sofia's "Spoils of war" answers in chatbox boxes ({{tbox}}: the
     * casket's item box "Sofia hands over a casket containing the spoils of the battle.", plain boxes for "Please make room in
     * your backpack to claim the reward." / "You have already claimed all the rewards."); the statue's Claim loot answers
     * with its own lines ("You find a casket next to the statue."; Transcript:Commemorative statue (Zemouregal & Vorkath)).
     */
    static void say(Player p, boolean statue, String text) {
        if (statue) p.sendMessage(text); else com.rs.game.player.dialogue.Dialogue.sendSingleDialogue(p, text);
    }

    static void claim(Player p, boolean statue) {
        List<Item> stored = Native950BossRewardContainers.contents(p, Native950BZemouregalVorkath.KEY);
        if (stored.isEmpty()) { say(p, statue, "You have already claimed all the rewards."); return; }
        int casket = -1; for (Item i : stored) if (modeOfCasket(i.getId()) != null) casket = i.getId();
        boolean hasNexus = false; for (Item i : stored) if (i.getId() == NEXUS) hasNexus = true;
        if (hasNexus && p.getInventory().getFreeSlots() < 2) {
            if (statue && p.getInventory().getFreeSlots() >= 1) {
                // "Claiming the loot from the commemorative statue with only one backpack space for the loot chest will drop the nexus on the floor."
                if (Native950BossRewardContainers.claimGroundItem(p, Native950BZemouregalVorkath.KEY, NEXUS)) {
                    Native950BossRewardContainers.claim(p, Native950BZemouregalVorkath.KEY, Native950BossLoot.Destination.BACKPACK);
                    return;
                }
            }
            say(p, statue, "Please make room in your backpack to claim the reward.");
            return;
        }
        if (!Native950BossRewardContainers.claim(p, Native950BZemouregalVorkath.KEY, Native950BossLoot.Destination.BACKPACK)) {
            say(p, statue, "Please make room in your backpack to claim the reward.");
            return;
        }
        if (statue) p.sendMessage("You find a casket next to the statue.");
        else if (casket < 0 || !Native950QuestPresentation.itemDialogue(p, casket, "Sof\u00eda hands over a casket containing the spoils of the battle."))
            say(p, false, "Sof\u00eda hands over a casket containing the spoils of the battle.");
    }

    /** True when p already owns a nexus anywhere the loot kit can see (backpack, worn, bank, custody). */
    static boolean ownsNexus(Player p) {
        for (Item item : p.getInventory().items.getItems()) if (item != null && item.getId() == NEXUS) return true;
        for (Item item : p.getEquipment().getItems().getItems()) if (item != null && item.getId() == NEXUS) return true;
        for (Item[] tab : p.getBank().bankTabs) for (Item item : tab) if (item != null && item.getId() == NEXUS) return true;
        for (Item item : Native950BossRewardContainers.contents(p, Native950BZemouregalVorkath.KEY)) if (item.getId() == NEXUS) return true;
        return false;
    }

    static int combinedKills(Player p) {
        return Native950BossKillCount.kills(p, Native950BZemouregalVorkath.KEY) + Native950BossKillCount.hardModeKills(p, Native950BZemouregalVorkath.KEY);
    }

    /**
     * The completion allocator (custom loot policy; KC has already been recorded by the reward chain). Every ranked participant
     * who stood in the fort when the gate opened receives the mode's chest; the backpack tertiaries and the pet roll follow.
     */
    static void allocate(Native950BZemouregalVorkathFight fight, Native950BossLoot.Kit kit) {
        String mode = fight.mode.key;
        Native950BossRandom random = kit.random();
        for (Player p : kit.ranking().keySet()) {
            if (!fight.eligible(p)) continue;
            List<Item> chest = new ArrayList<Item>();
            chest.add(new Item(casket(fight.mode), 1));
            Row nexus = rows(mode, "NEXUS").isEmpty() ? null : rows(mode, "NEXUS").get(0);
            if (nexus != null && combinedKills(p) >= nexus.numerator && !ownsNexus(p)) {
                chest.add(new Item(NEXUS, 1));
                // BOSSAUTH citadel: Transcript "Reaching 100 combined killcount" - a #0f0 game message, repeated in a #0f0
                // {{popup}} (the compact centre popup CS2 1211, gathering-popups-950 pins)
                String earned = "<col=00ff00>Congratulations! You've defeated Zemouregal " + nexus.numerator + " times. You've earned Zemouregal's Nexus. Claim your spoils from Sof\u00eda or the commemorative statue.</col>";
                p.sendMessage(earned);
                Native950GatheringPopups.centre(p, earned);
            }
            kit.award(p, chest, Native950BossLoot.Destination.CONTAINER);
            List<Item> tertiary = new ArrayList<Item>();
            for (Row t : rows(mode, "TERTIARY")) if (random.chance((double) t.numerator / t.denominator)) tertiary.add(new Item(t.item, 1));
            // The pet roll (finishPets) follows the last destination: the backpack while it has room, else the custody.
            boolean room = Native950Skilling.canGiveItems(p, tertiary.toArray(new Item[0])) && p.getInventory().getFreeSlots() > tertiary.size();
            kit.award(p, tertiary, room ? Native950BossLoot.Destination.BACKPACK : Native950BossLoot.Destination.CONTAINER);
        }
    }

    /** Story mode: no kill count and no uniques; the story chest only. */
    static void story(Native950BZemouregalVorkathFight fight, List<Player> participants) {
        for (Player p : participants) {
            if (!fight.eligible(p)) continue;
            // BOSSAUTH citadel: no invented completion message (the transcript gives none for story mode)
            Native950BossRewardContainers.deposit(p, Native950BZemouregalVorkath.KEY, Collections.singletonList(new Item(CASKET_STORY, 1)));
        }
    }
}
