package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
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
 * Gunnar's Ground (catalogue key 17, definition 341): RS3 wiki <a href="https://runescape.wiki/w/Gunnar%27s_Ground">Gunnar's Ground</a>,
 * its Quick guide, <a href="https://runescape.wiki/w/Transcript:Gunnar%27s_Ground">Transcript:Gunnar's Ground</a>, Transcript:Dororan,
 * Transcript:Gudrun, Transcript:Kjell, Transcript:Gunnar's Ground (item), the NPC/item pages and the achievement
 * "Gunning for Jewellery", read 3 Oct 2026.
 *
 * <p><b>Stages</b> are values of varbit 9188 (varp 2111 bits 0-7): the cache fixes started 5 and completed 100; the only
 * things it drives are the six Barbarian Village signposts (multilocs 69645/69691/69697/69702/69711/69824: "Barbarian
 * Village" below 100, "Gunnarsgrunn" at 100). Intermediate values are monotonic inside [5, 100], one per Quick-guide step:
 * <pre>
 *   5  love poem from Dororan (take it to Jeffery)      40  Gudrun: ask the mystery man (talk to Dororan)
 *  10  ring from Jeffery (take it to Dororan)           45  writing the poem: word 1 ('stray')
 *  15  told what to engrave (Engrave the ring)          46  word 2 ('threat')
 *  20  ring engraved (show it to Dororan)               47  word 3 ('swept to war')
 *  25  take the ring to Gudrun                          50  poem finished (give it to Gudrun)
 *  30  Gudrun has the ring (talk to Gunthor)            55  Gudrun has the poem (the recital)
 *  35  Gunthor refused (back to Gudrun)                 60  recital done; Dororan and Gudrun together in the village
 * 100  complete
 * </pre>
 * <b>The sibling varbits on varp 2111 are the cache's own switches</b> (dossier morph table), published from the stage in
 * {@link #extraVars}: 9191 hides the gate Dororan (multi-NPC 1168 -> 1175 at 0) and 9192 the village Gudrun (2864 -> 2865
 * at 0) from stage 60; 9196/9197 show the pair standing together in the village (2646 -> Dororan 2647, 2866 -> Gudrun
 * 2867) at stage 60 only; 9193/9194 show them in the Leptoc manor (2648 -> Dororan 2651, 2869 -> Gudrun 2870) at 100;
 * 9190 switches the settled village (Kjell 2872 -> guard 2873 / bard 2874, Chieftain Gunthor 2876 -> 2877 / 2878 and
 * the village's nameless props 5640-5685) from stage 60, when Gunthor declares "Here we settle!". Varbit 9195 (3 bits)
 * is the post-quest jewellery state the cache achievement 2163 "Gunning for Jewellery" reads (target 2 = ruby
 * bracelet, 4 = dragonstone necklace, 6 = onyx amulet; 1/3/5 = that piece declined, the transcript's "After declining"
 * states). Varbit 9189 (Jeffery's multi-NPC 637) is not published: nothing on the wiki says what its value 1 means, and
 * the Edgeville table places the concrete Jeffery 3323 for everyone.
 *
 * <p>The live world's city tables place the CONCRETE children (gate Dororan 1175, Gudrun 2865, Kjell 2873, Gunthor 2877
 * in the barbarian table, the manor Dororan 2651 in the Varrock table), so the client cannot morph them: {@link #visible}
 * reproduces the multi-NPC tables per viewer, and {@link #spawns} places the children nobody stands (2647, 2867, 2870,
 * 2874, 2878) on the spawn-file tiles of their multi-NPC parents, shown per viewer the same way.
 *
 * <p><b>Flags</b>: only at 100 - bits 0-3 the swanky boots Dororan has handed back (0-11 of the "12 free pairs" with the
 * quest's own pair), bits 4-6 the jewellery state mirrored to varbit 9195. The reward (300 Crafting XP, the antique lamp,
 * swanky boots) is the framework's give-or-pend reward (DELIVERED).
 */
final class Native950QGunnarsGround extends Native950QuestBase {
    static final int QUEST_KEY = 17, DEFINITION = 341;
    static final String NAME = "Gunnar's Ground";
    static final int STARTED = 5, RING = 10, ENGRAVE = 15, ENGRAVED = 20, DELIVER = 25, FATHER = 30, REFUSED = 35, ASK_DORORAN = 40,
            POEM_1 = 45, POEM_2 = 46, POEM_3 = 47, POEM = 50, RECITAL = 55, SETTLED = 60, COMPLETE = 100;
    static final int[] STAGES = {0, STARTED, RING, ENGRAVE, ENGRAVED, DELIVER, FATHER, REFUSED, ASK_DORORAN, POEM_1, POEM_2, POEM_3, POEM, RECITAL, SETTLED, COMPLETE};
    /** Flags at {@link #COMPLETE}. */
    static final int BOOTS_MASK = 15, MAX_FREE_BOOTS = 11, JEWEL_SHIFT = 4, JEWEL_MASK = 7 << JEWEL_SHIFT, COMPLETE_FLAGS = BOOTS_MASK | JEWEL_MASK;
    /** Jewellery state (varbit 9195). */
    static final int BRACELET_DECLINED = 1, BRACELET_DONE = 2, NECKLACE_DECLINED = 3, NECKLACE_DONE = 4, AMULET_DECLINED = 5, AMULET_DONE = 6;
    static final int QUEST_VARBIT = 9188, QUEST_VARP = 2111, JEFFERY_VARBIT = 9189, SETTLED_VARBIT = 9190, GATE_DORORAN_VARBIT = 9191,
            VILLAGE_GUDRUN_VARBIT = 9192, MANOR_DORORAN_VARBIT = 9193, MANOR_GUDRUN_VARBIT = 9194, JEWEL_VARBIT = 9195,
            PAIR_DORORAN_VARBIT = 9196, PAIR_GUDRUN_VARBIT = 9197;

    // ---- NPCs (dumps/npcs.txt names; pinned) ----
    static final int DORORAN = 1175, DORORAN_PAIR = 2647, DORORAN_MANOR = 2651, GUDRUN = 2865, GUDRUN_PAIR = 2867, GUDRUN_MANOR = 2870,
            JEFFERY = 3323, KJELL = 2873, KJELL_BARD = 2874, GUNTHOR = 2877, GUNTHOR_SETTLED = 2878, HAAKON = 3090;
    static final int DORORAN_MULTI = 1168, DORORAN_PAIR_MULTI = 2646, DORORAN_MANOR_MULTI = 2648, GUDRUN_MULTI = 2864, GUDRUN_PAIR_MULTI = 2866,
            GUDRUN_MANOR_MULTI = 2869, JEFFERY_MULTI = 637, JEFFERY_OTHER = 6298, KJELL_MULTI = 2872, GUNTHOR_MULTI = 2876;
    // ---- items ----
    static final int RING_FROM_JEFFERY = 19770, ENGRAVED_RING = 19771, POEM_ITEM = 19772, POEM_COPY = 19773, LOVE_POEM = 19774, LAMP = 19775,
            SWANKY_BOOTS = 19776, CHISEL = 1755, GOLD_RING = 1635, RUBY_RING = 1641, RUBY_BRACELET = 11085, DRAGONSTONE_NECKLACE = 1664, ONYX_AMULET = 6579;
    static final double ENGRAVE_XP = 125, REWARD_XP = 300, LAMP_XP = 200;
    static final int LAMP_MINIMUM = 5;
    // ---- objects (pinned; verified in verifyMore, the client morphs them itself) ----
    static final int[] SIGNPOSTS = {69645, 69691, 69697, 69702, 69711, 69824};
    static final int SETTLED_PROP = 5640, SETTLED_TORCH = 5643, SETTLED_BENCH = 5683;
    // ---- tiles ----
    static final WorldTile DORORAN_TILE = new WorldTile(3098, 3422, 0), GUDRUN_TILE = new WorldTile(3081, 3415, 0), KJELL_TILE = new WorldTile(3079, 3414, 0),
            GUNTHOR_TILE = new WorldTile(3078, 3444, 0), HAAKON_TILE = new WorldTile(3081, 3444, 0), JEFFERY_TILE = new WorldTile(3108, 3500, 0),
            PAIR_DORORAN_TILE = new WorldTile(3083, 3417, 0), PAIR_GUDRUN_TILE = new WorldTile(3082, 3417, 0),
            MANOR_DORORAN_TILE = new WorldTile(3159, 3434, 0), MANOR_GUDRUN_TILE = new WorldTile(3162, 3434, 0);

    /** The completion reward (wiki Rewards; transcript "receives Antique lamp and swanky boots"). */
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(SWANKY_BOOTS, 1), new Item(LAMP, 1)).xp(Skills.CRAFTING, REWARD_XP);

    /**
     * The children no table stands, on the spawn-file tiles of their multi-NPC parents (data/npcs/spawns.json 2646 at
     * 3083,3417; 2866 at 3082,3417; 2872 at 3079,3414; 2876 at 3078,3444) and Gudrun's wiki pin in the manor (version 2,
     * 3162,3434), each shown only to the viewers whose varbit draws it.
     */
    private static final List<Native950QuestSpawns.Spawn> SPAWNS = Collections.unmodifiableList(Arrays.asList(
            Native950QuestSpawns.at(DORORAN_PAIR, PAIR_DORORAN_TILE.getX(), PAIR_DORORAN_TILE.getY(), 0).shownTo((v, n) -> pairShown(v)),
            Native950QuestSpawns.at(GUDRUN_PAIR, PAIR_GUDRUN_TILE.getX(), PAIR_GUDRUN_TILE.getY(), 0).shownTo((v, n) -> pairShown(v)),
            Native950QuestSpawns.at(GUDRUN_MANOR, MANOR_GUDRUN_TILE.getX(), MANOR_GUDRUN_TILE.getY(), 0).shownTo((v, n) -> manorShown(v)),
            Native950QuestSpawns.at(KJELL_BARD, KJELL_TILE.getX(), KJELL_TILE.getY(), 0).shownTo((v, n) -> settledShown(v)),
            Native950QuestSpawns.at(GUNTHOR_SETTLED, GUNTHOR_TILE.getX(), GUNTHOR_TILE.getY(), 0).shownTo((v, n) -> settledShown(v))));

    private final Native950QGunnarsGroundDialogue talk = new Native950QGunnarsGroundDialogue(this);

    Native950QGunnarsGround() { super(QUEST_KEY, DEFINITION, NAME); }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        if (stage == COMPLETE) return (flags & ~COMPLETE_FLAGS) == 0 && (flags & BOOTS_MASK) <= MAX_FREE_BOOTS && jewel(flags) <= AMULET_DONE;
        if (flags != 0) return false;
        for (int s : STAGES) if (s == stage) return true;
        return false;
    }
    static int jewel(int flags) { return (flags & JEWEL_MASK) >>> JEWEL_SHIFT; }
    static int bootsGiven(int flags) { return flags & BOOTS_MASK; }

    /** The stage the client is shown (a malformed row is shown as the started value, so every switch follows it). */
    private static int shown(Player p) {
        Object m = Native950QuestRegistry.implementation(QUEST_KEY);
        return m instanceof Native950QGunnarsGround ? ((Native950QGunnarsGround) m).publishedStage(p) : 0;
    }
    static boolean pairShown(Player v) { return v != null && shown(v) == SETTLED; }
    static boolean manorShown(Player v) { return v != null && shown(v) >= COMPLETE; }
    static boolean settledShown(Player v) { return v != null && shown(v) >= SETTLED; }

    @Override protected void extraVars(Player p) {
        int s = publishedStage(p);
        boolean settled = s >= SETTLED, complete = s >= COMPLETE;
        writeBit(p, SETTLED_VARBIT, settled ? 1 : 0);
        writeBit(p, GATE_DORORAN_VARBIT, settled ? 1 : 0);
        writeBit(p, VILLAGE_GUDRUN_VARBIT, settled ? 1 : 0);
        writeBit(p, PAIR_DORORAN_VARBIT, s == SETTLED ? 1 : 0);
        writeBit(p, PAIR_GUDRUN_VARBIT, s == SETTLED ? 1 : 0);
        writeBit(p, MANOR_DORORAN_VARBIT, complete ? 1 : 0);
        writeBit(p, MANOR_GUDRUN_VARBIT, complete ? 1 : 0);
        writeBit(p, JEWEL_VARBIT, complete && legalRow(stage(p), flags(p)) ? jewel(questFlags(p)) : 0);
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        switch (stage) {
            case 0: return Arrays.asList("I can start this quest by speaking to Dororan, who is sitting", "outside the east gate of the Barbarian Village.",
                    "I will need level 5 Crafting.");
            case STARTED: return Arrays.asList("Dororan, a dwarf poet, is in love with Gudrun, a barbarian.", "He gave me a love poem to trade with Jeffery in Edgeville",
                    "for a gold ring.");
            case RING: return Arrays.asList("Jeffery traded me a gold ring for Dororan's love poem.", "I should take the ring back to Dororan.");
            case ENGRAVE: return Arrays.asList("Dororan wants me to engrave the ring with:", "'Gudrun the Fair, Gudrun the Fiery.'", "I need a chisel to engrave it.");
            case ENGRAVED: return Arrays.asList("I have engraved the ring. I should show it to Dororan.");
            case DELIVER: return Arrays.asList("Dororan wants me to take the engraved ring to Gudrun,", "inside the Barbarian Village. I must not tell her he is a dwarf.");
            case FATHER: return Arrays.asList("Gudrun loved the ring, but her father, Chieftain Gunthor,", "would never let an outerlander court her.",
                    "I should talk to him in the longhall.");
            case REFUSED: return Arrays.asList("Gunthor says the village is a camp of war and refused.", "I should tell Gudrun what he said.");
            case ASK_DORORAN: return Arrays.asList("Gudrun thinks her mystery man may have some ideas.", "I should speak to Dororan.");
            case POEM_1: case POEM_2: case POEM_3: return Arrays.asList("Dororan is writing a poem to convince the chieftain.", "He needs my help to find the right words.");
            case POEM: return Arrays.asList("Dororan has finished his poem, 'Gunnar's Ground'.", "I should give it to Gudrun so she can recite it to her father.");
            case RECITAL: return Arrays.asList("Gudrun has the poem. I should talk to her about the recital.");
            case SETTLED: return Arrays.asList("Gunthor loved the poem: the barbarians have settled.", "Gudrun and Dororan are together in the village.",
                    "I should talk to them.");
            default: {
                List<String> out = new ArrayList<>(Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", "I brought peace to the barbarians of Gunnarsgrunn,",
                        "and helped a dwarf find love."));
                if (Native950QuestRewards.owed(p, this)) out.add(owedLine(p));
                else out.add("Dororan may have more Crafting tasks for me in his new house.");
                return out;
            }
        }
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Dororan or Gudrun in their new house."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(3099, 3422, 0); }

    // ================================================================= cache identity
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Gunnar's Ground's state variable changed: varbit " + variable() + " " + started() + ".." + completed());
        if (q.points != 5) throw new IllegalStateException("Gunnar's Ground no longer gives 5 quest points: " + q.points);
        if (q.skills.size() != 1 || q.skills.get(0)[0] != Skills.CRAFTING || q.skills.get(0)[1] != 5)
            throw new IllegalStateException("Gunnar's Ground's skill requirement changed");
        if (!"300 Crafting XP<br>Antique lamp".equals(q.text(7818)) || !"Swanky boots<br>Talk to Dororan for more Crafting tasks".equals(q.text(7823)))
            throw new IllegalStateException("Gunnar's Ground reward text changed: " + q.text(7818) + " / " + q.text(7823));
        varbitRow(QUEST_VARBIT, 0, 7); varbitRow(JEFFERY_VARBIT, 8, 9); varbitRow(SETTLED_VARBIT, 10, 10); varbitRow(GATE_DORORAN_VARBIT, 11, 11);
        varbitRow(VILLAGE_GUDRUN_VARBIT, 12, 12); varbitRow(MANOR_DORORAN_VARBIT, 13, 13); varbitRow(MANOR_GUDRUN_VARBIT, 14, 14);
        varbitRow(JEWEL_VARBIT, 15, 17); varbitRow(PAIR_DORORAN_VARBIT, 18, 18); varbitRow(PAIR_GUDRUN_VARBIT, 19, 19);
        npc(DORORAN, "Dororan", "Talk to"); npc(DORORAN_PAIR, "Dororan", "Talk to"); npc(DORORAN_MANOR, "Dororan", "Talk to");
        npc(GUDRUN, "Gudrun", "Talk to"); npc(GUDRUN_PAIR, "Gudrun", "Talk to"); npc(GUDRUN_MANOR, "Gudrun", "Talk to");
        npc(JEFFERY, "Jeffery", "Talk to"); npc(JEFFERY_OTHER, "Jeffery", "Talk to"); npc(KJELL, "Kjell", "Talk to"); npc(KJELL_BARD, "Kjell", "Talk to");
        npc(GUNTHOR, "Chieftain Gunthor", "Talk to"); npc(GUNTHOR_SETTLED, "Chieftain Gunthor", "Talk to"); npc(HAAKON, "Haakon the Champion", "Talk to");
        morph(DORORAN_MULTI, GATE_DORORAN_VARBIT, DORORAN, -1); morph(GUDRUN_MULTI, VILLAGE_GUDRUN_VARBIT, GUDRUN, -1);
        morph(DORORAN_PAIR_MULTI, PAIR_DORORAN_VARBIT, -1, DORORAN_PAIR, -1); morph(GUDRUN_PAIR_MULTI, PAIR_GUDRUN_VARBIT, -1, GUDRUN_PAIR, -1);
        morph(DORORAN_MANOR_MULTI, MANOR_DORORAN_VARBIT, -1, DORORAN_MANOR, -1); morph(GUDRUN_MANOR_MULTI, MANOR_GUDRUN_VARBIT, -1, GUDRUN_MANOR, -1);
        morph(KJELL_MULTI, SETTLED_VARBIT, KJELL, KJELL_BARD, -1); morph(GUNTHOR_MULTI, SETTLED_VARBIT, GUNTHOR, GUNTHOR_SETTLED, -1);
        morph(JEFFERY_MULTI, JEFFERY_VARBIT, JEFFERY_OTHER, JEFFERY, JEFFERY_OTHER, -1);
        item(RING_FROM_JEFFERY, "Ring from Jeffery", "Engrave"); item(ENGRAVED_RING, "Dororan's engraved ring", null); item(POEM_ITEM, "Gunnar's Ground", "Read");
        item(POEM_COPY, "Gunnar's Ground", "Read"); item(LOVE_POEM, "Love poem", null); item(LAMP, "Antique lamp", "Rub"); item(SWANKY_BOOTS, "Swanky boots", null);
        item(CHISEL, "Chisel", null); item(GOLD_RING, "Gold ring", null); item(RUBY_RING, "Ruby ring", null); item(RUBY_BRACELET, "Ruby bracelet", null);
        item(DRAGONSTONE_NECKLACE, "Dragonstone necklace", null); item(ONYX_AMULET, "Onyx amulet", null);
        ItemDefinitions lamp = ItemDefinitions.getItemDefinitions(LAMP);
        // wiki "Antique lamp (Gunnar's Ground)": 200 XP in a skill of choice at level 5 or above; the cache: param 58 = XP x 10, 124 = minimum level
        if (lamp.getCSOpcode(58, 0) != LAMP_XP * 10 || lamp.getCSOpcode(124, 0) != LAMP_MINIMUM || lamp.getCSOpcode(4242, -1) != -1 || Native950QuestLamps.isRewardLamp(LAMP))
            throw new IllegalStateException("Antique lamp 19775 is no longer a 200 XP any-skill lamp at level 5");
        if (!"Wear".equals(ItemDefinitions.getItemDefinitions(SWANKY_BOOTS).inventoryOptions[1])) throw new IllegalStateException("Swanky boots are no longer worn");
        // the six signposts read "Gunnarsgrunn" only at the completed value
        String[] before = {"Barbarian Village, Draynor", "Barbarian Village", "Barbarian Village", "Barbarian Village, Falador", "Barbarian Village", "Barbarian Village"};
        String[] after = {"Gunnarsgrunn, Draynor", "Gunnarsgrunn", "Gunnarsgrunn", "Gunnarsgrunn, Falador", "Gunnarsgrunn", "Gunnarsgrunn"};
        for (int i = 0; i < SIGNPOSTS.length; i++) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(SIGNPOSTS[i]);
            if (d.configFileId != QUEST_VARBIT || d.transforms == null || d.transforms.length != 102) throw new IllegalStateException("Signpost " + SIGNPOSTS[i] + " moved off varbit 9188");
            for (int v = 0; v <= 100; v++) {
                String name = ObjectDefinitions.getObjectDefinitions(d.transforms[v]).name;
                if (!(v == COMPLETE ? after[i] : before[i]).equals(name)) throw new IllegalStateException("Signpost " + SIGNPOSTS[i] + " at " + v + " is " + name);
            }
        }
        for (int id : new int[]{SETTLED_PROP, SETTLED_TORCH, SETTLED_BENCH})
            if (ObjectDefinitions.getObjectDefinitions(id).configFileId != SETTLED_VARBIT) throw new IllegalStateException("Village prop " + id + " moved off varbit 9190");
    }
    private static void varbitRow(int id, int low, int high) {
        VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
        if (d.baseVar != QUEST_VARP || d.startBit != low || d.endBit != high) throw new IllegalStateException("Varbit " + id + " moved: " + d.baseVar + " " + d.startBit + "-" + d.endBit);
    }
    private static void npc(int id, String name, String talk) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name) || d.transformTo != null) throw new IllegalStateException("NPC " + id + " is " + d.name + ", expected " + name);
        if (talk != null && (d.menuOptions == null || !talk.equals(d.menuOptions[0]))) throw new IllegalStateException("NPC " + id + " option 1 is not " + talk);
    }
    private static void morph(int id, int varbit, int... forms) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d.varbitId != varbit || !Arrays.equals(d.transformTo, forms)) throw new IllegalStateException("Multi-NPC " + id + " changed: " + d.varbitId + " " + Arrays.toString(d.transformTo));
    }
    private static void item(int id, String name, String first) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("Item " + id + " is " + d.getName() + ", expected " + name);
        if (first != null && (d.inventoryOptions == null || !first.equals(d.inventoryOptions[0]))) throw new IllegalStateException("Item " + id + " option 1 is not " + first);
    }

    // ================================================================= identities (the standing NPCs, by id and home box)
    static boolean gateDororan(NPC n) { return Native950QuestReach.npcIn(n, DORORAN, 0, 3090, 3414, 3106, 3430); }
    static boolean pairDororan(NPC n) { return Native950QuestReach.npcIn(n, DORORAN_PAIR, 0, 3070, 3400, 3100, 3460); }
    static boolean manorDororan(NPC n) { return Native950QuestReach.npcIn(n, DORORAN_MANOR, 0, 3150, 3425, 3170, 3445); }
    static boolean villageGudrun(NPC n) { return Native950QuestReach.npcIn(n, GUDRUN, 0, 3070, 3400, 3100, 3460); }
    static boolean pairGudrun(NPC n) { return Native950QuestReach.npcIn(n, GUDRUN_PAIR, 0, 3070, 3400, 3100, 3460); }
    static boolean manorGudrun(NPC n) { return Native950QuestReach.npcIn(n, GUDRUN_MANOR, 0, 3150, 3425, 3170, 3445); }
    static boolean jeffery(NPC n) { return Native950QuestReach.npcIn(n, JEFFERY, 0, 3100, 3492, 3116, 3508); }
    static boolean guardKjell(NPC n) { return Native950QuestReach.npcIn(n, KJELL, 0, 3070, 3400, 3100, 3460); }
    static boolean bardKjell(NPC n) { return Native950QuestReach.npcIn(n, KJELL_BARD, 0, 3070, 3400, 3100, 3460); }
    static boolean chieftain(NPC n) { return Native950QuestReach.npcIn(n, GUNTHOR, 0, 3070, 3400, 3100, 3460); }
    static boolean settledChieftain(NPC n) { return Native950QuestReach.npcIn(n, GUNTHOR_SETTLED, 0, 3070, 3400, 3100, 3460); }
    static boolean talkTo(NPC n, int option) { return n != null && "Talk to".equals(n.getNative950MenuOption(option)); }
    static boolean carries(Player p, int id) { return p.getInventory().containsItem(id, 1); }
    static boolean owns(Player p, int id) { return Native950QuestExchange.owns(p, id); }
    /** The quest's own items 19770-19774 (no use on anything but the ring's chisel). */
    static boolean questItem(int id) { return id >= RING_FROM_JEFFERY && id <= LOVE_POEM; }
    static boolean hasChisel(Player p) { return carries(p, CHISEL) || Native950Toolbelt.has(p, CHISEL); }

    // ================================================================= NPC hooks
    @Override public int[] npcIds() { return new int[]{DORORAN, DORORAN_PAIR, DORORAN_MANOR, GUDRUN, GUDRUN_PAIR, GUDRUN_MANOR, JEFFERY, KJELL, KJELL_BARD, GUNTHOR, GUNTHOR_SETTLED}; }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    /** The standing children are hidden per viewer exactly as their multi-NPC parents' varbits would hide them. */
    @Override public boolean visible(Player viewer, NPC n) {
        if (viewer == null || n == null) return true;
        switch (n.getId()) {
            case DORORAN: return !gateDororan(n) || !settledShown(viewer);
            case GUDRUN: return !villageGudrun(n) || !settledShown(viewer);
            case KJELL: return !guardKjell(n) || !settledShown(viewer);
            case GUNTHOR: return !chieftain(n) || !settledShown(viewer);
            case DORORAN_MANOR: return !manorDororan(n) || manorShown(viewer);
            default: return super.visible(viewer, n);
        }
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || !talkTo(n, option) || !visible(p, n)) return false;
        int s = stage(p);
        if (!legalRow(s, flags(p))) return gateDororan(n) || manorDororan(n) || pairDororan(n) || pairGudrun(n) || manorGudrun(n) || bardKjell(n); // the module's own NPCs explain
        if (gateDororan(n)) return s < SETTLED;
        if (pairDororan(n) || pairGudrun(n)) return s == SETTLED;
        if (manorDororan(n) || manorGudrun(n)) return s == COMPLETE;
        if (villageGudrun(n)) return s >= DELIVER && s <= RECITAL;
        if (chieftain(n)) return s == FATHER || s == REFUSED;
        if (jeffery(n)) return s >= STARTED && s < SETTLED;
        if (bardKjell(n)) return s >= SETTLED;
        return false;
    }
    /** Jeffery keeps his own conversation (the furnace): the quest is a topic in the shared chooser, with his transcript's labels. */
    @Override public String topic(Player p, NPC n) {
        if (!jeffery(n)) return null;
        return stage(p) == STARTED ? "I'm here about a gold ring." : "Who was that love poem for?";
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        if (!valid(p)) { talk.malformed(p, n); return; }
        if (gateDororan(n)) talk.dororan(p, n);
        else if (pairDororan(n) || pairGudrun(n)) talk.reunion(p, n);
        else if (manorDororan(n)) talk.manorDororan(p, n);
        else if (manorGudrun(n)) talk.manorGudrun(p, n);
        else if (villageGudrun(n)) talk.gudrun(p, n);
        else if (chieftain(n)) talk.gunthor(p, n);
        else if (jeffery(n)) talk.jeffery(p, n);
        else if (bardKjell(n)) talk.kjell(p, n);
    }
    @Override public String examineNpc(Player p, NPC n) {
        if (pairDororan(n)) return "A dwarf at peace.";
        if (pairGudrun(n) || manorGudrun(n)) return "The chieftain's daughter.";
        if (bardKjell(n)) return "A barbarian guitarist.";
        if (settledChieftain(n)) return "A heavily built barbarian with an air of power and authority.";
        return null;
    }
    /** Pitfall 8: the quest's own items used on its people answer "Nothing interesting happens." (the transcript hands them over by talking). */
    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        return p != null && questItem(itemId) && (gateDororan(n) || pairDororan(n) || manorDororan(n) || villageGudrun(n) || pairGudrun(n) || manorGudrun(n)
                || jeffery(n) || chieftain(n));
    }
    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (acceptsItemOnNpc(p, n, itemId) && Native950QuestReach.nearNpc(p, n)) p.sendMessage(NOTHING);
    }
    static final String NOTHING = "Nothing interesting happens.";

    // ================================================================= items
    @Override public int[] itemIds() { return new int[]{RING_FROM_JEFFERY, ENGRAVED_RING, POEM_ITEM, POEM_COPY, LOVE_POEM, LAMP}; }
    @Override public boolean handlesItem(Player p, int id, String option) {
        return p != null && (id == RING_FROM_JEFFERY && "Engrave".equalsIgnoreCase(option) || (id == POEM_ITEM || id == POEM_COPY) && "Read".equalsIgnoreCase(option)
                || id == LAMP && "Rub".equalsIgnoreCase(option));
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option) || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        if (id == RING_FROM_JEFFERY) engrave(p, slot);
        else if (id == LAMP) Native950QGunnarsGroundLamp.rub(this, p, slot);
        else talk.readPoem(p, slot, id);
    }
    /** Item on item: the chisel on the ring engraves it (wiki: the reverse order is refused with its own line); any other use of a quest item does nothing. */
    @Override public boolean handlesPair(Player p, int a, int b) { return p != null && (questItem(a) || questItem(b)); }
    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (!handlesPair(p, idA, idB) || !Native950QuestReach.ready(p)) return false;
        verifyCacheBindings();
        if (idA == CHISEL && idB == RING_FROM_JEFFERY) return engrave(p, slotB);
        if (idA == RING_FROM_JEFFERY && idB == CHISEL) { p.sendMessage("You can't engrave a chisel with a ring. Maybe you should engrave the ring with the chisel."); return false; }
        p.sendMessage(NOTHING);
        return false;
    }

    /**
     * Transcript "Engraving the ring": the ring from Jeffery in {@code slot} becomes Dororan's engraved ring (wiki: 125
     * Crafting XP), once Dororan has said what to engrave (stage 15; before that "Nothing interesting happens.", wiki
     * Ring from Jeffery trivia). A chisel in the backpack or on the tool belt (Quick guide: "tool belt chisel works").
     */
    boolean engrave(Player p, int slot) {
        if (!at(p, ENGRAVE)) { p.sendMessage(NOTHING); return false; }
        if (!hasChisel(p)) { p.sendMessage("You need a chisel to engrave the ring."); return false; }
        if (!legalRow(ENGRAVED, 0)) return false;
        boolean done = Native950QuestExchange.exchangeSlot(p, slot, RING_FROM_JEFFERY, new Item[]{new Item(ENGRAVED_RING, 1)}, () -> word(p),
                () -> at(p, ENGRAVE) && hasChisel(p), () -> { set(p, ENGRAVED, 0); p.getSkills().addNative950RewardXp(Skills.CRAFTING, ENGRAVE_XP); });
        if (done) talk.engraved(p);
        return done;
    }

    // ================================================================= lifecycle
    /** The recital scene ends with its conversation (walk-away guard, a replaced dialogue, logout, death); the camera is given back. */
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
        int s = stage(p);
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.npc(JEFFERY_TILE, "Trade Dororan's love poem to Jeffery for a gold ring.", JEFFERY);
            case RING:
                return Native950QuestGuide.Target.npc(DORORAN_TILE, "Take the gold ring to Dororan.", DORORAN);
            case ENGRAVE:
                return hasChisel(p)
                        ? Native950QuestGuide.Target.tile(DORORAN_TILE, "Engrave the ring: 'Gudrun the Fair, Gudrun the Fiery.'")
                        : Native950QuestGuide.Target.npc(DORORAN_TILE, "Get a chisel, then engrave the ring for Dororan.", DORORAN);
            case ENGRAVED:
                return Native950QuestGuide.Target.npc(DORORAN_TILE, "Show Dororan the engraved ring.", DORORAN);
            case DELIVER:
                return Native950QuestGuide.Target.npc(GUDRUN_TILE, "Give Gudrun the engraved ring (don't mention Dororan is a dwarf).", GUDRUN);
            case FATHER:
                return Native950QuestGuide.Target.npc(GUNTHOR_TILE, "Talk to Chieftain Gunthor in the longhall.", GUNTHOR);
            case REFUSED:
                return Native950QuestGuide.Target.npc(GUDRUN_TILE, "Tell Gudrun what Gunthor said.", GUDRUN);
            case ASK_DORORAN: case POEM_1: case POEM_2: case POEM_3:
                return Native950QuestGuide.Target.npc(DORORAN_TILE, "Help Dororan finish his poem for Gunthor.", DORORAN);
            case POEM:
                return Native950QuestGuide.Target.npc(GUDRUN_TILE, "Give Gudrun the finished Gunnar's Ground poem.", GUDRUN);
            case RECITAL:
                return Native950QuestGuide.Target.npc(GUDRUN_TILE, "Talk to Gudrun about reciting the poem to Gunthor.", GUDRUN);
            case SETTLED:
                if (Native950QuestRewards.owed(p, this))
                    return Native950QuestGuide.Target.npc(PAIR_DORORAN_TILE,
                            "Collect your reward from Dororan and Gudrun.", DORORAN_PAIR, GUDRUN_PAIR);
                return Native950QuestGuide.Target.npc(PAIR_DORORAN_TILE, "Talk to Dororan and Gudrun in the village.", DORORAN_PAIR, GUDRUN_PAIR);
            default:
                return null;
        }
    }

    /** The completion from stage 60 (transcript: the reward needs two free backpack spaces, checked by the conversation first). */
    boolean finish(Player p, NPC n) {
        return Native950QuestRewards.complete(p, this, SETTLED, 0, REWARD, () -> (pairDororan(n) || pairGudrun(n)) && Native950QuestReach.nearNpc(p, n));
    }
    boolean claim(Player p, NPC n) {
        return Native950QuestRewards.claim(p, this, REWARD, () -> (manorDororan(n) || manorGudrun(n)) && Native950QuestReach.nearNpc(p, n));
    }
}
