package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Corporate Egg-spionage (catalogue key 368, definition 530, varbit 60888: started 5, completed 45).
 * RS3 wiki Quick guide + Transcript:Corporate_Egg-spionage, read 31 Oct 2026. Free to play, 0 quest points.
 * Requires Great Egg-spectations (definition 510, key 349) through the normal cache requirement gate.
 *
 * <p>Mid stages are not published by the cache (the varbit is only 8 bits, started 5 / completed 45).
 * Spy and showdown progress live in flags.
 *
 * <p><b>Approximations.</b> Corporate Synergy is narrated with chat messages
 * (100/80/60/40/20/defeated) rather than a boss health bar. The Blooming Spycatcher outfit is
 * granted as the three wearable items plus the unlock message (no customisations interface).
 * Previous Easter emotes are announced in chat; this port has no emote-unlock varbits for them.
 * Encoded missives open as scroll-style message boxes (the item's Look/Read), not interface 13 scroll chrome.
 */
final class Native950QCorporateEggSpionage extends Native950QuestBase {
    static final int KEY = 368, DEFINITION = 530, QUEST_VARBIT = 60888, BASE_VARP = 12785;
    static final int GREAT_EGG = 349;
    static final int STARTED = 5, MET = 10, HUNT = 15, MISSIVES = 20, TRANSLATE = 25, SHOWDOWN = 30, DEFEATED = 35, COMPLETE = 45;

    static final int SPY_SUS = 1, SPY_LOIT = 2, SPY_ODD = 4, SPY_ALL = SPY_SUS | SPY_LOIT | SPY_ODD;
    static final int HIT1 = 8, HIT2 = 16, HIT3 = 32, HIT4 = 64, HITS_ALL = HIT1 | HIT2 | HIT3 | HIT4;
    static final int FLAG_ALLOW = SPY_ALL | HITS_ALL;

    static final int EASTER = 30816;
    static final int CHAD = 5161, CHAD_B = 5162;
    static final int CARMILLA = 5163, CARMILLA_B = 5168;
    static final int ANGUS = 5169, ANGUS_B = 5170;
    static final int SUSPICIOUS = 11705, LOITERING = 12363, ODD = 12362, RIVANCE = 12365;

    static final int MISSIVE = 60818, MISSIVE_CHAD = 60819, MISSIVE_CARMILLA = 60820, MISSIVE_ANGUS = 60821;
    static final int LAMP = 60822, TOKENS = 51395;
    static final int HAT = 60813, BODY = 60814, LEGS = 60815;
    static final int TOKEN_AMOUNT = 3000;

    static final WorldTile HOUSE = new WorldTile(3810, 4984, 0);
    static final WorldTile FACTORY_EB = new WorldTile(3759, 4945, 0);
    static final WorldTile CHAD_TILE = new WorldTile(3759, 4942, 0);
    static final WorldTile CARMILLA_TILE = new WorldTile(3758, 4941, 0);
    static final WorldTile ANGUS_TILE = new WorldTile(3760, 4941, 0);
    static final WorldTile SUS_TILE = new WorldTile(3783, 4962, 0);
    static final WorldTile LOIT_TILE = new WorldTile(3830, 4926, 0);
    static final WorldTile ODD_TILE = new WorldTile(3850, 4905, 0);
    static final WorldTile RIVANCE_TILE = new WorldTile(3017, 3221, 0);

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP, 1), new Item(HAT, 1), new Item(BODY, 1), new Item(LEGS, 1));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        // House Easter Bunny is also spawned by Great Egg-spectations; keep a copy so Corporate
        // remains startable if that module's spawn is ever gated. Dedupe radius collapses doubles.
        rows.add(Native950QuestSpawns.at(EASTER, HOUSE.getX(), HOUSE.getY(), 0));
        rows.add(Native950QuestSpawns.at(EASTER, FACTORY_EB.getX(), FACTORY_EB.getY(), 0)
                .shownTo((v, n) -> active(v)));
        rows.add(Native950QuestSpawns.at(CHAD, CHAD_TILE.getX(), CHAD_TILE.getY(), 0).shownTo((v, n) -> active(v)));
        rows.add(Native950QuestSpawns.at(CARMILLA, CARMILLA_TILE.getX(), CARMILLA_TILE.getY(), 0).shownTo((v, n) -> active(v)));
        rows.add(Native950QuestSpawns.at(ANGUS, ANGUS_TILE.getX(), ANGUS_TILE.getY(), 0).shownTo((v, n) -> active(v)));
        rows.add(Native950QuestSpawns.at(ODD, ODD_TILE.getX(), ODD_TILE.getY(), 0)
                .shownTo((v, n) -> {
                    Native950QCorporateEggSpionage m = module();
                    return m != null && m.valid(v) && m.stage(v) == HUNT;
                }));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QCorporateEggSpionageTalk talk = new Native950QCorporateEggSpionageTalk(this);

    Native950QCorporateEggSpionage() { super(KEY, DEFINITION, "Corporate Egg-spionage"); }

    static Native950QCorporateEggSpionage module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QCorporateEggSpionage ? (Native950QCorporateEggSpionage) m : null;
    }

    /** Factory copy of the Easter Bunny, the triumvirate, and the odd jackrabbit while this quest is underway. */
    private static boolean active(Player v) {
        Native950QCorporateEggSpionage m = module();
        return m != null && m.valid(v) && m.stage(v) >= STARTED && m.stage(v) < COMPLETE;
    }

    boolean flag(Player p, int mask) { return valid(p) && (questFlags(p) & mask) == mask; }
    int spyCount(Player p) { return Integer.bitCount(questFlags(p) & SPY_ALL); }
    int hits(Player p) { return Integer.bitCount(questFlags(p) & HITS_ALL); }
    boolean eggDone(Player p) { return Native950QuestRegistry.status(p, GREAT_EGG) == 2; }

    boolean advanceTo(Player p, int next) {
        if (!valid(p) || next <= stage(p) || !legalRow(next, questFlags(p))) return false;
        set(p, next, questFlags(p));
        refreshGuide(p);
        return true;
    }

    boolean holding(Player p, int id) { return p.getInventory().containsItem(id, 1); }
    int count(Player p, int id) { return p.getInventory().getItems().getNumberOf(id); }
    int free(Player p) { return p.getInventory().getFreeSlots(); }
    /** Encoded missives stack, so a second one needs a free slot only when none is held. */
    boolean missiveSpace(Player p) { return free(p) > 0 || holding(p, MISSIVE); }

    int translatedMissing(Player p) {
        int n = 0;
        if (!holding(p, MISSIVE_CHAD)) n++;
        if (!holding(p, MISSIVE_CARMILLA)) n++;
        if (!holding(p, MISSIVE_ANGUS)) n++;
        return n;
    }

    /** Free slots required. Removing the encoded stack frees its slot. */
    int translationSlots(Player p) {
        int n = translatedMissing(p);
        if (holding(p, MISSIVE)) n = Math.max(0, n - 1);
        return n;
    }

    static boolean factory(NPC n) {
        return n != null && Math.max(Math.abs(n.getX() - FACTORY_EB.getX()), Math.abs(n.getY() - FACTORY_EB.getY())) <= 24;
    }
    static boolean opt(NPC n, int option, String label) {
        if (n == null) return false;
        String got = n.getNative950MenuOption(option);
        return got != null && got.equalsIgnoreCase(label);
    }
    static boolean triad(int id) {
        return id == CHAD || id == CHAD_B || id == CARMILLA || id == CARMILLA_B || id == ANGUS || id == ANGUS_B;
    }
    static boolean spy(int id) { return id == SUSPICIOUS || id == LOITERING || id == ODD; }
    static int spyBit(int id) {
        if (id == SUSPICIOUS) return SPY_SUS;
        if (id == LOITERING) return SPY_LOIT;
        if (id == ODD) return SPY_ODD;
        return 0;
    }

    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (stage != STARTED && stage != MET && stage != HUNT && stage != MISSIVES && stage != TRANSLATE
                && stage != SHOWDOWN && stage != DEFEATED && stage != COMPLETE) return false;
        return (flags & ~FLAG_ALLOW) == 0;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        boolean met = stage >= MET;
        boolean hunt = stage >= HUNT;
        boolean missives = stage >= MISSIVES;
        boolean translated = stage >= TRANSLATE;
        boolean showdown = stage >= SHOWDOWN;
        boolean defeated = stage >= DEFEATED;
        List<String> lines = new ArrayList<String>();
        lines.add(strike(met, "Meet the Treat Triumvirate at the Egg Plant."));
        lines.add(strike(hunt, "Talk to the Easter Bunny about the visitors."));
        lines.add(strike((flags & SPY_SUS) != 0, "Confront the Suspicious Rabbit outside the Egg Plant."));
        lines.add(strike((flags & SPY_LOIT) != 0, "Confront the Loitering Hare east of the bridges."));
        lines.add(strike((flags & SPY_ODD) != 0, "Confront the Odd Jackrabbit from behind (approach from the west)."));
        lines.add(strike(missives, "Show the missives to the Easter Bunny."));
        lines.add(strike(translated, "Have Count Rivance in Port Sarim translate the missives."));
        lines.add(strike(showdown, "Read the missives, then face the triumvirate."));
        lines.add(strike(defeated, "Break their corporate synergy (" + Integer.bitCount(flags & HITS_ALL) + "/4)."));
        if (!met) lines.add("The factory is on the western side of the Blooming Burrow.");
        else if (!hunt) lines.add("Talk to the Easter Bunny again, just north of the visitors.");
        else if ((flags & SPY_ALL) != SPY_ALL) lines.add("You have confronted " + Integer.bitCount(flags & SPY_ALL) + "/3 spies.");
        else if (!missives) lines.add("Return to the Easter Bunny with the missives.");
        else if (!translated) lines.add("Count Rivance is outside Gerrant's Fishy Business.");
        else if (!showdown) lines.add("Tell the Easter Bunny what the missives say.");
        else if (!defeated) lines.add("Accuse Angus, Carmilla, and Chad with what you read.");
        else lines.add("Talk to the Easter Bunny for your reward.");
        return lines;
    }

    private static String strike(boolean done, String text) {
        return done ? "<str>" + text + "</str>" : text;
    }

    @Override protected String owedLine(Player p) {
        return "Make room for the lamp and Blooming Spycatcher outfit, then collect them from the Easter Bunny.";
    }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(HOUSE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Corporate Egg-spionage state var changed");
        if (q.members || q.points != 0 || q.pointRequirement != 0 || !q.skills.isEmpty())
            throw new IllegalStateException("Corporate Egg-spionage requirements changed");
        if (q.prerequisites.size() != 1) throw new IllegalStateException("Corporate Egg-spionage prerequisite count changed");
        Native950QuestCatalog.Quest pre = Native950QuestCatalog.byDefinition(q.prerequisites.get(0));
        if (pre == null || pre.key != GREAT_EGG || pre.id != 510)
            throw new IllegalStateException("Corporate Egg-spionage prerequisite is not Great Egg-spectations");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 7)
            throw new IllegalStateException("Varbit 60888 layout changed");
        npc(EASTER, "Easter Bunny", "Talk to");
        npc(CHAD, "Chad Berry", "Talk to");
        npc(CARMILLA, "Carmilla Caramel", "Talk to");
        npc(ANGUS, "Angus Almond", "Talk to");
        npc(SUSPICIOUS, "Suspicious Rabbit", "Confront");
        npc(LOITERING, "Loitering Hare", "Confront");
        npc(ODD, "Odd Jackrabbit", "Confront");
        npc(RIVANCE, "Count Rivance", "Talk to");
        pinItem(MISSIVE, "Spy's missive");
        pinItem(MISSIVE_CHAD, "Spy's missive (chad berry)");
        pinItem(MISSIVE_CARMILLA, "Spy's missive (carmilla caramel)");
        pinItem(MISSIVE_ANGUS, "Spy's missive (angus almond)");
        pinItem(LAMP, "Thieving XP lamp");
        pinItem(HAT, "Blooming Spycatcher Hat");
        pinItem(BODY, "Blooming Spycatcher Body");
        pinItem(LEGS, "Blooming Spycatcher Legs");
        ItemDefinitions lamp = ItemDefinitions.getItemDefinitions(LAMP);
        if (lamp.getCSOpcode(58) != 50000 || lamp.getCSOpcode(4242) != Skills.THIEVING)
            throw new IllegalStateException("Thieving XP lamp params changed");
    }

    private static void npc(int id, String name, String opt) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("NPC " + id + " name: " + d.getName());
        boolean found = false;
        if (d.menuOptions != null) for (String o : d.menuOptions) if (opt.equals(o)) found = true;
        if (!found) throw new IllegalStateException("NPC " + id + " missing " + opt);
    }
    private static void pinItem(int id, String name) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("Item " + id + " name: " + d.getName());
    }

    @Override public int[] npcIds() {
        return new int[]{EASTER, CHAD, CHAD_B, CARMILLA, CARMILLA_B, ANGUS, ANGUS_B, SUSPICIOUS, LOITERING, ODD, RIVANCE};
    }
    @Override public int[] itemIds() {
        return new int[]{MISSIVE, MISSIVE_CHAD, MISSIVE_CARMILLA, MISSIVE_ANGUS, LAMP, HAT, BODY, LEGS};
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null) return false;
        int id = n.getId();
        int s = stage(p);
        if (id == EASTER) return opt(n, option, "Talk to") && (s > 0 || eggDone(p));
        if (triad(id)) return opt(n, option, "Talk to") && s >= STARTED;
        if (spy(id)) return opt(n, option, "Confront") && s >= HUNT && s < COMPLETE;
        if (id == RIVANCE) return opt(n, option, "Talk to") && s >= MISSIVES;
        return false;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        int id = n.getId();
        if (id == EASTER) talk.easter(p, n);
        else if (triad(id)) talk.triad(p, n);
        else if (spy(id)) talk.confront(p, n);
        else if (id == RIVANCE) talk.rivance(p, n);
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p) || stage(p) <= 0) return false;
        if (id == MISSIVE && "Look".equalsIgnoreCase(option)) return true;
        if ((id == MISSIVE_CHAD || id == MISSIVE_CARMILLA || id == MISSIVE_ANGUS) && "Read".equalsIgnoreCase(option)) return true;
        return false;
    }

    @Override public void useInventory(Player p, int slot, int id, String option) {
        talk.readMissive(p, id);
    }

    boolean grantSpy(Player p, int bit) {
        if (!at(p, HUNT) || flag(p, bit) || !missiveSpace(p)) return false;
        int next = questFlags(p) | bit;
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(MISSIVE, 1)},
                () -> word(p), () -> at(p, HUNT) && (questFlags(p) & bit) == 0, () -> set(p, HUNT, next));
        if (ok) {
            refreshGuide(p);
            p.sendMessage("You have confronted " + spyCount(p) + "/3 spies.");
        }
        return ok;
    }

    /** Remove encoded missives and hand over whichever translations are missing. */
    boolean grantTranslations(Player p) {
        if (!at(p, MISSIVES)) return false;
        int missing = translatedMissing(p);
        if (translationSlots(p) > free(p)) return false;
        int encoded = count(p, MISSIVE);
        Item[] consume = encoded > 0 ? new Item[]{new Item(MISSIVE, encoded)} : new Item[0];
        List<Item> produced = new ArrayList<Item>();
        if (!holding(p, MISSIVE_CHAD)) produced.add(new Item(MISSIVE_CHAD, 1));
        if (!holding(p, MISSIVE_CARMILLA)) produced.add(new Item(MISSIVE_CARMILLA, 1));
        if (!holding(p, MISSIVE_ANGUS)) produced.add(new Item(MISSIVE_ANGUS, 1));
        boolean ok = Native950QuestExchange.exchange(p, consume, produced.toArray(new Item[produced.size()]),
                () -> word(p), () -> at(p, MISSIVES) && translationSlots(p) <= free(p),
                () -> set(p, TRANSLATE, questFlags(p)));
        if (ok) refreshGuide(p);
        return ok;
    }

    /** Replace translations lost after Rivance has already decoded them. */
    boolean replaceTranslations(Player p) {
        if (!valid(p) || stage(p) < TRANSLATE || stage(p) >= COMPLETE) return false;
        int missing = translatedMissing(p);
        if (missing == 0 || missing > free(p)) return false;
        List<Item> produced = new ArrayList<Item>();
        if (!holding(p, MISSIVE_CHAD)) produced.add(new Item(MISSIVE_CHAD, 1));
        if (!holding(p, MISSIVE_CARMILLA)) produced.add(new Item(MISSIVE_CARMILLA, 1));
        if (!holding(p, MISSIVE_ANGUS)) produced.add(new Item(MISSIVE_ANGUS, 1));
        return Native950QuestExchange.exchange(p, new Item[0], produced.toArray(new Item[produced.size()]),
                () -> word(p), () -> stage(p) >= TRANSLATE && stage(p) < COMPLETE, () -> { });
    }

    void noteHit(Player p, int bit, String percent) {
        if (!at(p, SHOWDOWN) || flag(p, bit)) return;
        set(p, SHOWDOWN, questFlags(p) | bit);
        p.sendMessage("Corporate Synergy: " + percent + ".");
    }

    void defeat(Player p) {
        if (!at(p, SHOWDOWN) || !flag(p, HITS_ALL)) return;
        if (advanceTo(p, DEFEATED)) p.sendMessage("Corporate Synergy: defeated.");
    }

    void finish(Player p) {
        if (!at(p, DEFEATED)) return;
        Native950QuestGuide.clear(p);
        Native950QuestRewards.complete(p, this, DEFEATED, questFlags(p) & ~Native950QuestRewards.DELIVERED, REWARD,
                () -> at(p, DEFEATED));
        if (stage(p) >= COMPLETE) payTokens(p);
    }

    void payTokens(Player p) {
        Native950CurrencyPouch.credit(p, TOKENS, TOKEN_AMOUNT);
        p.sendMessage("The following has been added to your currency pouch: 3,000 x Spring tokens.");
        p.sendMessage("Congratulations! You've unlocked: Blooming Spycatcher Outfit.");
        p.sendMessage("You have unlocked the Egg Juggler emote.");
        p.sendMessage("You have unlocked the Cabbage Facepunch Bonanza emote.");
        p.sendMessage("You have unlocked the Butterfly Dervish emote.");
        p.sendMessage("You have unlocked the Easter Trick or Treat emote.");
    }

    @Override public void onLogin(Player p) {
        if (!valid(p) || stage(p) <= 0 || stage(p) >= COMPLETE) return;
        refreshGuide(p);
    }

    void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s <= 0 || s >= COMPLETE) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, KEY, this::guideTarget);
    }

    Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p);
        int f = questFlags(p);
        if (s == STARTED)
            return Native950QuestGuide.Target.npc(CHAD_TILE,
                    "Go to the Egg Plant and talk to the Easter Bunny, Angus, Carmilla, or Chad.",
                    EASTER, CHAD, CHAD_B, CARMILLA, CARMILLA_B, ANGUS, ANGUS_B);
        if (s == MET)
            return Native950QuestGuide.Target.npc(FACTORY_EB,
                    "Talk to the Easter Bunny about the Treat Triumvirate.", EASTER);
        if (s == HUNT) {
            if ((f & SPY_ALL) == SPY_ALL)
                return Native950QuestGuide.Target.npc(FACTORY_EB,
                        "Return to the Easter Bunny with the three missives.", EASTER);
            if ((f & SPY_SUS) == 0)
                return Native950QuestGuide.Target.npc(SUS_TILE,
                        "Confront the Suspicious Rabbit, north-east of the Egg Plant.", SUSPICIOUS);
            if ((f & SPY_LOIT) == 0)
                return Native950QuestGuide.Target.npc(LOIT_TILE,
                        "Confront the Loitering Hare east of the bridges.", LOITERING);
            return Native950QuestGuide.Target.npc(ODD_TILE,
                    "Confront the Odd Jackrabbit from the west (stand behind him).", ODD);
        }
        if (s == MISSIVES)
            return Native950QuestGuide.Target.npc(RIVANCE_TILE,
                    "Talk to Count Rivance outside Gerrant's Fishy Business in Port Sarim.", RIVANCE);
        if (s == TRANSLATE)
            return Native950QuestGuide.Target.npc(HOUSE,
                    "Bring the translated missives back to the Easter Bunny.", EASTER);
        if (s == SHOWDOWN)
            return Native950QuestGuide.Target.npc(CHAD_TILE,
                    "Talk to Angus, Carmilla, or Chad and break their corporate synergy.",
                    CHAD, CHAD_B, CARMILLA, CARMILLA_B, ANGUS, ANGUS_B);
        if (s == DEFEATED)
            return Native950QuestGuide.Target.npc(HOUSE,
                    "Talk to the Easter Bunny for your reward.", EASTER);
        return null;
    }
}
