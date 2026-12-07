package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.ForceTalk;
import com.rs.game.WorldObject;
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
 * Wolf Whistle (catalogue key 131, definition 324): RS3 wiki <a href="https://runescape.wiki/w/Wolf_Whistle">Wolf Whistle</a>,
 * its Quick guide and <a href="https://runescape.wiki/w/Transcript:Wolf_Whistle">Transcript:Wolf Whistle</a>, read 23 Sep 2026.
 *
 * <p><b>Stages</b> are values of varbit 12334 (varp 2506 bits 0-5): the cache fixes started 5 and completed 35, and its only
 * morph is multi-NPC 15056 (Bowloftrix, drawn only at 35). The intermediate values are monotonic inside [5, 35]
 * (no client script reads them: a scan of all 21,098 950 scripts finds 12334 only in the quest-status script 2193):
 * 5 find the assistants, 10 Scalectrix found, 15 gathering the pouch materials, 20 materials enchanted, 25 pouch
 * infused, 30 pouch approved, 32 trolls routed (the pouch spent, Bowloftrix not yet thanked), 35 complete.
 * Sibling varbit 12335 (bit 6) is the cache's own switch for Stikklebrix's body (multiloc 67488 -> 28586), published
 * while the quest is in progress, stages 5-32 (wiki "Stikklebrix's body": "If the quest is not in progress, the dead
 * body will not appear on the mountain at all."). The amulet is handed out only from stage 15, once Pikkupstix has
 * asked for it; before that the body answers the transcript's "You rifle the pockets..." line (a choice: the
 * transcript has no search line for the stages before the plan).
 *
 * <p><b>Flags</b> at 15: which materials were handed out (pouch found, meat given, amulet taken, rare items given), so
 * a lost one is reclaimed from its source with the transcript's "lost" lines. At 35: the gold charms Pikkupstix hands
 * over in the post-quest conversation ("Here are the gold charms I promised you."), bit 4. The lamp is the
 * framework's give-or-pend reward (DELIVERED).
 */
final class Native950QWolfWhistle extends Native950QuestBase {
    static final int QUEST_KEY = 131, DEFINITION = 324;
    static final String NAME = "Wolf Whistle";
    static final int STARTED = 5, MET_SCALECTRIX = 10, GATHERING = 15, ENCHANTED = 20, POUCH_MADE = 25, POUCH_APPROVED = 30, TROLLS_ROUTED = 32, COMPLETE = 35;
    /** Flags at {@link #GATHERING}: what has been handed out (bits 0-3). */
    static final int POUCH_FOUND = 1, MEAT_GIVEN = 2, AMULET_TAKEN = 4, RARE_GIVEN = 8, GATHER_MASK = 15;
    /** Flag at {@link #COMPLETE}: Pikkupstix has handed over the 275 gold charms. */
    static final int CHARMS_GIVEN = 16;
    static final int QUEST_VARBIT = 12334, BODY_VARBIT = 12335, QUEST_VARP = 2506;

    // ---- NPCs (dumps/npcs.txt names; pinned) ----
    static final int PIKKUPSTIX = 6988, SCALECTRIX = 15055, BOWLOFTRIX_MULTI = 15056, BOWLOFTRIX = 15057, PET_SHOP_OWNER = 6893, WOLF_MEAT = 15058, WOLF_BONES = 15059;
    /** Wiki "Mountain troll (well)" LocLine pins in the troll cave: {id, x, y}. */
    static final int[][] CAVE_TROLLS = {{15075, 1436, 4459}, {15075, 1440, 4452}, {15076, 1441, 4456}, {15077, 1435, 4453}, {15078, 1433, 4451}, {15079, 1435, 4449}, {15080, 1440, 4449}};
    // ---- items ----
    static final int AMULET = 23066, HARE_MEAT = 23067, EMBROIDERED_POUCH = 23068, RARE_ITEMS = 23069, WOLPERTINGER_POUCH = 23070, LAMP = 41541, GOLD_CHARM = 12158;
    static final int GOLD_CHARMS = 275, LAMP_XP = 276;
    /** Sequence 725: the ordinary obelisk infusion's animation ({@link Native950Summoning#ANIMATION}), played by the quest infusion too. */
    static final int INFUSE_ANIMATION = 725;
    static final int[] MATERIALS = {AMULET, HARE_MEAT, EMBROIDERED_POUCH, RARE_ITEMS};
    // ---- objects (map ids from the 950 cache map; pinned) ----
    static final int WELL = 67498, BODY = 67488, BODY_DRAWN = 28586, DRAWERS = 28641, OBELISK = 67036, ROPE = 67490;
    /** Pikkupstix's upstairs clutter: Heaped books, Untidy/Cluttered/Crowded Shelves, Discarded books ("Searching anywhere else"). */
    static final int[] CLUTTER = {67494, 67495, 67496, 67497, 65849};
    // ---- tiles ----
    static final WorldTile PIKKUPSTIX_TILE = new WorldTile(2929, 3448, 0), SCALECTRIX_TILE = new WorldTile(2881, 3430, 0),
            PET_SHOP_TILE = new WorldTile(2932, 3433, 0), BOWLOFTRIX_TILE = new WorldTile(2922, 3445, 0),
            WELL_TILE = new WorldTile(2879, 3430, 0), WELL_EXIT = new WorldTile(2880, 3431, 0), CAVE_ARRIVAL = new WorldTile(1438, 4440, 0),
            ROPE_TILE = new WorldTile(1438, 4439, 0), BODY_TILE = new WorldTile(2857, 3479, 0), DRAWERS_TILE = new WorldTile(2928, 3451, 1),
            OBELISK_TILE = new WorldTile(2932, 3447, 0);

    /** The completion reward Scalectrix's scene ends with (Transcript: "receives Summoning XP lamp"). */
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(LAMP, 1));

    /** Wiki infobox "Mountain troll (well)": 1,650 life points, Attack 7, Defence 7, melee, not aggressive; the rest from the cache params. */
    static final int TROLL_LIFE_POINTS = 1650, TROLL_ATTACK = 7, TROLL_DEFENCE = 7;
    /** The native combat rows' ordinary death and respawn delays when no source gives one (Native950NativeCombatRows: 1 and 60). */
    static final int TROLL_DEATH_TICKS = 1, TROLL_RESPAWN_TICKS = 60;
    private volatile List<Native950QuestSpawns.Spawn> spawns;
    /**
     * The troll cave's mountain trolls (no other owner places them; none has a native combat row, so each carries the
     * wiki's life points and levels over its own cache combat params, {@link Native950QuestKills#bossProfile}).
     * Built once the cache is open, then constant.
     */
    private static List<Native950QuestSpawns.Spawn> trollRows() {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<>();
        // wander 2, dedupe 3: the two 15075 rows are 7 tiles apart, so a wandering troll never hides the other row.
        for (int[] t : CAVE_TROLLS) rows.add(Native950QuestSpawns.at(t[0], t[1], t[2], 0, 2, 3, trollProfile(t[0])));
        return Collections.unmodifiableList(rows);
    }
    /**
     * {@link Native950QuestKills#bossProfile}'s recipe (cache params 641 max hit, 14 speed, 29 accuracy, 2865 armour, 26
     * class, 2848 weakness; wiki life points and levels; no guessed animations) for a world creature: it respawns.
     */
    static Native950NpcCombatProfile trollProfile(int npcId) {
        NPCDefinitions n = NPCDefinitions.getNPCDefinitions(npcId);
        return new Native950NpcCombatProfile(npcId, n.size, n.combatLevel, TROLL_LIFE_POINTS / 10, TROLL_ATTACK, TROLL_DEFENCE, param(n, 641) / 100, param(n, 14),
                TROLL_DEATH_TICKS, TROLL_RESPAWN_TICKS, -1, -1, -1,
                (int) Math.round(param(n, 29) / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ACCURACY_RATING_DIVISOR),
                (int) Math.round(param(n, 2865) / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ARMOUR_RATING_DIVISOR),
                n.name, true, true, true, 0, param(n, 2865), param(n, 29), param(n, 26), param(n, 2848), null, Native950CombatStyles.MELEE, 1, false);
    }
    private static int param(NPCDefinitions n, int key) {
        Object v = n.clientScriptData == null ? null : n.clientScriptData.get(key);
        if (!(v instanceof Integer)) throw new IllegalStateException("NPC " + n.getId() + " lacks combat parameter " + key);
        return (Integer) v;
    }

    private final Native950QWolfWhistleDialogue talk = new Native950QWolfWhistleDialogue(this);

    Native950QWolfWhistle() { super(QUEST_KEY, DEFINITION, NAME); }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        switch (stage) {
            case 0: case STARTED: case MET_SCALECTRIX: case ENCHANTED: case POUCH_MADE: case POUCH_APPROVED: case TROLLS_ROUTED: return flags == 0;
            case GATHERING: return (flags & ~GATHER_MASK) == 0;
            case COMPLETE: return flags == 0 || flags == CHARMS_GIVEN;
            default: return false;
        }
    }

    /** Stikklebrix's body (varbit 12335) is shown while the quest is in progress: stages 5-32 of a legal row. */
    boolean bodyShown(Player p) {
        if (p == null) return false;
        int s = stage(p);
        return s >= STARTED && s < COMPLETE && legalRow(s, flags(p));
    }
    @Override protected void extraVars(Player p) { writeBit(p, BODY_VARBIT, bodyShown(p) ? 1 : 0); }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        switch (stage) {
            case 0: return Arrays.asList("I can start this quest by talking to Pikkupstix in his house in Taverley.");
            case STARTED: return Arrays.asList("Pikkupstix asked me to look for his assistants, Scalectrix and Bowloftrix.",
                    "They were by the old dry well in west Taverley, opposite the watermill.");
            case MET_SCALECTRIX: return Arrays.asList("Scalectrix says trolls in the well have captured Bowloftrix.",
                    "I should tell Pikkupstix what has happened.");
            case GATHERING: {
                List<String> out = new ArrayList<>(Arrays.asList("Pikkupstix wants to summon a giant wolpertinger. He needs:"));
                out.add(line(p, AMULET, "his ancient wolf bone amulet, left with Stikklebrix on White Wolf Mountain"));
                out.add(line(p, HARE_MEAT, "some white hare meat from the pet shop south of his house"));
                out.add(line(p, EMBROIDERED_POUCH, "an embroidered pouch, lost somewhere upstairs in his house"));
                out.add(line(p, RARE_ITEMS, "the rare summoning items he is keeping for me"));
                return out;
            }
            case ENCHANTED: return Arrays.asList("Pikkupstix enchanted the items. I should infuse them at the obelisk",
                    "in the east side of his house.");
            case POUCH_MADE: return Arrays.asList("I made the giant wolpertinger pouch.", "I should show it to Pikkupstix.");
            case POUCH_APPROVED: return Arrays.asList("Pikkupstix approved the pouch. I should take it to Scalectrix", "at the well.");
            case TROLLS_ROUTED: return Arrays.asList("The giant wolpertinger scared the trolls away.", "I should talk to Scalectrix by the well.");
            default: {
                List<String> out = new ArrayList<>(Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>",
                        "I saved Bowloftrix from the trolls in the well with the giant wolpertinger."));
                if (Native950QuestRewards.owed(p, this)) out.add(owedLine(p));
                if ((flags & CHARMS_GIVEN) == 0) out.add("Pikkupstix has the gold charms he promised me.");
                return out;
            }
        }
    }
    private static String line(Player p, int item, String text) { return Native950QuestExchange.owns(p, item) ? "<str>" + text + "</str>" : text; }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Pikkupstix in Taverley."; }

    @Override public int[] completedState() { return new int[]{COMPLETE, CHARMS_GIVEN | Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(2930, 3449, 0); }

    // ================================================================= cache identity
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Wolf Whistle's state variable changed: varbit " + variable() + " " + started() + ".." + completed());
        varbitRow(QUEST_VARBIT, 0, 5); varbitRow(BODY_VARBIT, 6, 6);
        // the completion screen's own reward lines carry the amounts this module pays (wiki Rewards: 276 XP lamp, 275 gold charms)
        if (!(LAMP_XP + " Summoning XP lamp").equals(q.text(7818)) || !(GOLD_CHARMS + " gold charms").equals(q.text(7823)))
            throw new IllegalStateException("Wolf Whistle reward text no longer matches the rewards paid: " + q.text(7818) + " / " + q.text(7823));
        if (INFUSE_ANIMATION != Native950Summoning.ANIMATION)
            throw new IllegalStateException("The quest infusion no longer plays the ordinary obelisk infusion sequence " + Native950Summoning.ANIMATION);
        npc(PIKKUPSTIX, "Pikkupstix", "Talk to"); npc(SCALECTRIX, "Scalectrix", "Talk to"); npc(BOWLOFTRIX, "Bowloftrix", "Talk to");
        npc(PET_SHOP_OWNER, "Pet shop owner", "Talk to"); npc(WOLF_MEAT, "Wolf Meat", null); npc(WOLF_BONES, "Wolf Bones", null);
        for (int[] t : CAVE_TROLLS) {
            npc(t[0], "Mountain troll", null);
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(t[0]);
            // the wiki infobox: max hit 140, accuracy 71, armour 171, speed 4, level 9
            if (param(d, 641) != 1400 || param(d, 29) != 71 || param(d, 2865) != 171 || param(d, 14) != 4 || d.combatLevel != 9)
                throw new IllegalStateException("Mountain troll " + t[0] + " combat params no longer match the wiki");
        }
        NPCDefinitions multi = NPCDefinitions.getNPCDefinitions(BOWLOFTRIX_MULTI);
        if (multi.transformTo == null || multi.varbitId != QUEST_VARBIT || multi.transformTo.length <= COMPLETE || multi.transformTo[COMPLETE] != BOWLOFTRIX)
            throw new IllegalStateException("Multi-NPC 15056 no longer shows Bowloftrix at varbit 12334 = 35");
        for (int v = 0; v < COMPLETE; v++) if (multi.transformTo[v] != -1) throw new IllegalStateException("Multi-NPC 15056 shows a form at " + v);
        object(WELL, "Well", "Enter"); object(BODY_DRAWN, "Stikklebrix's body", "Search"); object(DRAWERS, "Cluttered drawers", "Search");
        object(OBELISK, "Obelisk", "Infuse-pouch"); object(ROPE, "Rope", "Climb");
        String[] clutter = {"Heaped books", "Untidy Shelves", "Cluttered Shelves", "Crowded Shelves", "Discarded books"};
        for (int i = 0; i < CLUTTER.length; i++) object(CLUTTER[i], clutter[i], "Search");
        ObjectDefinitions body = ObjectDefinitions.getObjectDefinitions(BODY);
        if (body.transforms == null || body.configFileId != BODY_VARBIT || body.transforms.length != 3 || body.transforms[0] != -1 || body.transforms[1] != BODY_DRAWN || body.transforms[2] != -1)
            throw new IllegalStateException("Multiloc 67488 no longer draws Stikklebrix's body at varbit 12335 = 1");
        item(AMULET, "Ancient wolf bone amulet"); item(HARE_MEAT, "White hare meat"); item(EMBROIDERED_POUCH, "Embroidered pouch");
        item(RARE_ITEMS, "Rare summoning items"); item(WOLPERTINGER_POUCH, "Giant wolpertinger pouch"); item(LAMP, "Summoning XP lamp"); item(GOLD_CHARM, "Gold charm");
        ItemDefinitions lamp = ItemDefinitions.getItemDefinitions(LAMP);
        if (lamp.getCSOpcode(58, 0) != LAMP_XP * 10 || lamp.getCSOpcode(4242, -1) != Skills.SUMMONING || !Native950QuestLamps.isRewardLamp(LAMP))
            throw new IllegalStateException("Summoning XP lamp 41541 is no longer a 276 Summoning XP reward lamp");
        if (!ItemDefinitions.getItemDefinitions(GOLD_CHARM).isStackable()) throw new IllegalStateException("Gold charms are no longer stackable");
    }
    private static void varbitRow(int id, int low, int high) {
        VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
        if (d.baseVar != QUEST_VARP || d.startBit != low || d.endBit != high) throw new IllegalStateException("Varbit " + id + " moved: " + d.baseVar + " " + d.startBit + "-" + d.endBit);
    }
    private static void npc(int id, String name, String talk) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name)) throw new IllegalStateException("NPC " + id + " is " + d.name + ", expected " + name);
        if (talk != null && (d.menuOptions == null || !talk.equals(d.menuOptions[0]))) throw new IllegalStateException("NPC " + id + " option 1 is not " + talk);
    }
    private static void object(int id, String name, String option) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name) || d.options == null || !option.equals(d.options[0])) throw new IllegalStateException("Object " + id + " is " + d.name + " " + Arrays.toString(d.options));
    }
    private static void item(int id, String name) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("Item " + id + " is " + d.getName() + ", expected " + name);
    }

    // ================================================================= identities
    static boolean pikkupstix(NPC n) { return Native950QuestReach.npcIn(n, PIKKUPSTIX, 0, 2918, 3440, 2940, 3456); }
    static boolean scalectrix(NPC n) { return Native950QuestReach.npcIn(n, SCALECTRIX, 0, 2870, 3420, 2892, 3440); }
    static boolean petShopOwner(NPC n) { return Native950QuestReach.npcIn(n, PET_SHOP_OWNER, 0, 2924, 3426, 2940, 3440); }
    static boolean bowloftrix(NPC n) { return Native950QuestReach.npcIn(n, BOWLOFTRIX, 0, 2914, 3437, 2930, 3453); }
    static boolean at(WorldObject o, int id, WorldTile t) { return o != null && o.getId() == id && o.getX() == t.getX() && o.getY() == t.getY() && o.getPlane() == t.getPlane(); }
    static boolean clutter(WorldObject o) {
        if (o == null || !Native950QuestReach.inside(o, 1, 2918, 3440, 2940, 3456)) return false;
        for (int id : CLUTTER) if (o.getId() == id) return true;
        return false;
    }
    static boolean talkTo(NPC n, int option) { return option == 1 && n != null && "Talk to".equals(n.getNative950MenuOption(option)); }
    static boolean carries(Player p, int id) { return p.getInventory().containsItem(id, 1); }
    static boolean carriesAll(Player p) { for (int id : MATERIALS) if (!carries(p, id)) return false; return true; }
    /**
     * Transcript "Returning to Pikkupstix with all the items": the amulet, meat and pouch carried, and the rare
     * summoning items carried too or still with him (not owned anywhere). His topic then ends with "...".
     */
    static boolean returning(Player p) {
        return carries(p, AMULET) && carries(p, HARE_MEAT) && carries(p, EMBROIDERED_POUCH) && (carries(p, RARE_ITEMS) || !Native950QuestExchange.owns(p, RARE_ITEMS));
    }
    /** The quest's own items 23066-23070 (Destroy is their only backpack option). */
    static boolean questItem(int id) { return id >= AMULET && id <= WOLPERTINGER_POUCH; }
    static boolean spiritWolf(Player p) {
        NPC familiar = Native950Familiars.activeNpc(p);
        return familiar != null && !familiar.hasFinished() && "Spirit wolf".equalsIgnoreCase(NPCDefinitions.getNPCDefinitions(familiar.getId()).getName());
    }
    /** A familiar (native or legacy) or a pet follows the player: "you can only have one follower". */
    static boolean follower(Player p) {
        NPC familiar = Native950Familiars.activeNpc(p);
        return familiar != null && !familiar.hasFinished() || p.getFamiliar() != null || p.getPet() != null;
    }

    // ================================================================= NPC hooks
    @Override public int[] npcIds() { return new int[]{PIKKUPSTIX, SCALECTRIX, BOWLOFTRIX, PET_SHOP_OWNER}; }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || !talkTo(n, option)) return false;
        int s = stage(p), f = flags(p);
        if (!legalRow(s, f)) return false; // a malformed row keeps the NPCs' ordinary transcripts
        if (pikkupstix(n)) return s <= POUCH_APPROVED || s == COMPLETE && ((f & CHARMS_GIVEN) == 0 || Native950QuestRewards.owed(p, this));
        if (scalectrix(n)) return s >= STARTED && s <= TROLLS_ROUTED;
        if (petShopOwner(n)) return s == GATHERING && !Native950QuestExchange.owns(p, HARE_MEAT);
        return false;
    }
    /**
     * Pikkupstix's quest entry in the shared chooser (his transcript's own label per stage: "...quest." at 5 and while
     * gathering, "...quest..." when returning with the items and from 20 on); the others own the whole conversation.
     */
    @Override public String topic(Player p, NPC n) {
        if (!pikkupstix(n)) return null;
        switch (stage(p)) {
            case 0: return "Do you have a quest for me?";
            case STARTED: return "I need to ask you something about the quest.";
            case MET_SCALECTRIX: return "Bowloftrix has been kidnapped by trolls!";
            case GATHERING: return returning(p) ? "I need to ask you something about the quest..." : "I need to ask you something about the quest.";
            default: return "I need to ask you something about the quest...";
        }
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        if (pikkupstix(n)) talk.pikkupstix(p, n);
        else if (scalectrix(n)) talk.scalectrix(p, n);
        else if (petShopOwner(n)) talk.petShopOwner(p, n);
    }
    /**
     * Trivia on the wiki's Scalectrix page: any item used on her gets her one complaint. The quest's own items used on
     * Pikkupstix, the pet shop owner or Bowloftrix get RuneScape's usual "Nothing interesting happens." (pitfall 8:
     * never the router's development refusal); other items on those shared NPCs stay with their other owners.
     */
    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        return p != null && (scalectrix(n) || questItem(itemId) && (pikkupstix(n) || petShopOwner(n) || bowloftrix(n)));
    }
    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (!acceptsItemOnNpc(p, n, itemId)) return;
        if (scalectrix(n)) talk.itemOnScalectrix(p, n);
        else if (Native950QuestReach.nearNpc(p, n)) p.sendMessage(NOTHING);
    }
    static final String NOTHING = "Nothing interesting happens.";
    /** Bowloftrix (15057, standing in the city table) is multi-NPC 15056's child at varbit 12334 = 35 only. */
    @Override public boolean visible(Player viewer, NPC n) {
        if (viewer != null && n != null && n.getId() == BOWLOFTRIX && bowloftrix(n)) return legalRow(stage(viewer), flags(viewer)) && stage(viewer) >= COMPLETE;
        return super.visible(viewer, n);
    }
    @Override public List<Native950QuestSpawns.Spawn> spawns() {
        List<Native950QuestSpawns.Spawn> rows = spawns;
        if (rows != null) return rows;
        if (com.rs.cache.Cache.STORE == null) return Collections.emptyList();
        synchronized (this) { if (spawns == null) spawns = trollRows(); return spawns; }
    }

    // ================================================================= object hooks
    @Override public int[] objectIds() {
        int[] ids = Arrays.copyOf(new int[]{WELL, BODY, DRAWERS, OBELISK, ROPE}, 5 + CLUTTER.length);
        System.arraycopy(CLUTTER, 0, ids, 5, CLUTTER.length);
        return ids;
    }
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || option != 1) return false;
        if (at(o, WELL, WELL_TILE) || at(o, DRAWERS, DRAWERS_TILE) || at(o, ROPE, ROPE_TILE) || clutter(o)) return true;
        if (at(o, BODY, BODY_TILE)) return bodyShown(p);
        return at(o, OBELISK, OBELISK_TILE) && at(p, ENCHANTED) && carriesAll(p); // otherwise the ordinary infusion menu answers
    }
    /** Wiki examine texts of the quest's own scenery ("Well (Taverley)", "Stikklebrix's body"). */
    @Override public String examineObject(Player p, WorldObject o) {
        if (at(o, WELL, WELL_TILE)) return "Looks like this well has been dry for a while, what with all the dusty footprints around the edge.";
        if (at(o, BODY, BODY_TILE) && bodyShown(p)) return "He was just two weeks from retirement...";
        return null;
    }
    @Override public boolean matches(WorldObject o, int clickedId, Player p) { return at(o, BODY, BODY_TILE) && clickedId == BODY_DRAWN && bodyShown(p); }
    /**
     * Pitfall 8: any item used on the quest's own scenery (the well, the rope, Stikklebrix's body, the drawers and
     * clutter upstairs), and the quest's own items used on Pikkupstix's obelisk, answer "Nothing interesting happens."
     * (the transcript has no item use on any of them; the pouch is made with the obelisk's own Infuse-pouch option).
     * Other items on the obelisk stay with the Summoning owners.
     */
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (p == null) return false;
        if (at(o, WELL, WELL_TILE) || at(o, DRAWERS, DRAWERS_TILE) || at(o, ROPE, ROPE_TILE) || clutter(o)) return true;
        if (at(o, BODY, BODY_TILE)) return bodyShown(p);
        return at(o, OBELISK, OBELISK_TILE) && questItem(itemId);
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (acceptsItemOnObject(p, o, itemId) && Native950QuestReach.beside(p, o)) p.sendMessage(NOTHING);
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        if (at(o, WELL, WELL_TILE)) talk.well(p);
        else if (at(o, BODY, BODY_TILE)) talk.searchBody(p, o);
        else if (at(o, DRAWERS, DRAWERS_TILE)) talk.searchDrawers(p, o);
        else if (clutter(o)) talk.message(p, "Despite searching, you cannot find anything.", () -> Native950QuestReach.beside(p, o));
        else if (at(o, OBELISK, OBELISK_TILE)) talk.infuse(p, o);
        else if (at(o, ROPE, ROPE_TILE)) climbOut(p);
    }

    /** After the quest the well leads to the troll cave (wiki reward "Access to the troll cave"). */
    void enterCave(Player p) { if (Native950QuestReach.ready(p)) p.useStairs(-1, new WorldTile(CAVE_ARRIVAL), 0, 1); }
    static void climbOut(Player p) { if (Native950QuestReach.ready(p)) p.useStairs(-1, new WorldTile(WELL_EXIT), 0, 1); }

    // ================================================================= items
    @Override public int[] itemIds() { return new int[]{LAMP, AMULET, HARE_MEAT, EMBROIDERED_POUCH, RARE_ITEMS, WOLPERTINGER_POUCH}; }
    /** Pitfall 8: a quest item used on another backpack item answers "Nothing interesting happens." (Destroy stays with the router). */
    @Override public boolean handlesPair(Player p, int a, int b) { return p != null && (questItem(a) || questItem(b)); }
    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (handlesPair(p, idA, idB)) p.sendMessage(NOTHING);
        return false;
    }

    // ================================================================= lifecycle
    /** Transcript "Upon going upstairs": the player's overhead line while the pouch is still to be found. */
    @Override public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        if (fromPlane != 0 || p.getPlane() != 1 || !Native950QuestReach.inside(p, 1, 2918, 3440, 2940, 3456)) return;
        if (at(p, GATHERING) && !Native950QuestExchange.owns(p, EMBROIDERED_POUCH)) p.setNextForceTalk(new ForceTalk("Okay, that pouch has to be here somewhere..."));
    }
    /** A scene this quest began ends with its conversation (walk-away guard, a replaced dialogue, logout). */
    @Override public void playerTick(Player p) { talk.sceneTick(p); }
    @Override public void onLogin(Player p) {
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }
    @Override public void onLogout(Player p) {
        talk.endScene(p);
        Native950QuestGuide.clearIfOwned(p, QUEST_KEY);
    }
    @Override public void onPlayerDeath(Player p) { talk.endScene(p); }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.npc(SCALECTRIX_TILE, "Find Scalectrix by the dry well west of Taverley.", SCALECTRIX);
            case MET_SCALECTRIX:
                return Native950QuestGuide.Target.npc(PIKKUPSTIX_TILE, "Tell Pikkupstix that trolls took Bowloftrix.", PIKKUPSTIX);
            case GATHERING:
                if (!Native950QuestExchange.owns(p, AMULET) && (f & AMULET_TAKEN) == 0)
                    return Native950QuestGuide.Target.object(BODY_TILE, BODY_DRAWN, "Search Stikklebrix's body on White Wolf Mountain for the amulet.");
                if (!Native950QuestExchange.owns(p, HARE_MEAT))
                    return Native950QuestGuide.Target.npc(PET_SHOP_TILE, "Buy white hare meat from the pet shop south of Pikkupstix.", PET_SHOP_OWNER);
                if (!Native950QuestExchange.owns(p, EMBROIDERED_POUCH))
                    return Native950QuestGuide.Target.object(DRAWERS_TILE, DRAWERS, "Search upstairs for the embroidered pouch.");
                if (!Native950QuestExchange.owns(p, RARE_ITEMS) && (f & RARE_GIVEN) == 0)
                    return Native950QuestGuide.Target.npc(PIKKUPSTIX_TILE, "Collect the rare summoning items from Pikkupstix.", PIKKUPSTIX);
                return Native950QuestGuide.Target.npc(PIKKUPSTIX_TILE, "Hand all four pouch materials to Pikkupstix.", PIKKUPSTIX);
            case ENCHANTED:
                return Native950QuestGuide.Target.object(OBELISK_TILE, OBELISK, "Infuse the giant wolpertinger pouch at the obelisk.");
            case POUCH_MADE:
                return Native950QuestGuide.Target.npc(PIKKUPSTIX_TILE, "Show Pikkupstix the giant wolpertinger pouch.", PIKKUPSTIX);
            case POUCH_APPROVED:
                return Native950QuestGuide.Target.npc(SCALECTRIX_TILE, "Take the pouch to Scalectrix at the well.", SCALECTRIX);
            case TROLLS_ROUTED:
                return Native950QuestGuide.Target.npc(SCALECTRIX_TILE, "Talk to Scalectrix after routing the trolls.", SCALECTRIX);
            default:
                return null;
        }
    }
}
