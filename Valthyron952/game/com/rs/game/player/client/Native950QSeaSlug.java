package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.ForceTalk;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * Sea Slug (catalogue key 94, definition 121): RS3 wiki <a href="https://runescape.wiki/w/Sea_Slug">Sea Slug</a>,
 * <a href="https://runescape.wiki/w/Sea_Slug/Quick_guide">Sea Slug/Quick guide</a> and
 * <a href="https://runescape.wiki/w/Transcript:Sea_Slug">Transcript:Sea Slug</a>, read 3 Oct 2026.
 *
 * <p><b>Stages</b> are varp 2700's own values (started 1, completed 12). The cache pins three of them: the Witchaven
 * rowboat 18323 is the leaky form below 3 and the repaired one from 3, the platform's badly repaired wall 18251 is
 * kickable below 9 and broken from 9, and Kennith stands on the platform (697) up to 10 and at home (4865) with Kent
 * (4869) from 11. The values between follow the quest's own order: 2 Holgart asked for swamp paste, 4 Kennith found,
 * 5 Kent found, 6 Bailey's torch, 7 past the fishermen with a lit torch, 8 Kennith refuses to leave, 10 Kennith ready.
 * No flags: every sub-step is the stage or an item the player holds.</p>
 *
 * <p><b>World</b>: Caroline (696), Holgart (700) and Bailey (695) already stand in the live tables; Kent (701) stands on
 * his island. This module places what is missing: Holgart on the platform (699, the Slug Menace multi 4871 at varbit
 * 0) and on the island (698), Kennith on the platform and at home, Kent at home, the eleven possessed fishermen
 * (multis 702-704 at varbit 9199 = 0) and the 25 sea slugs (multi 1006). The RS3 wiki publishes no pins for these; the
 * tiles are the community spawn list that also matches the Old School wiki's fishermen pins (report: NPC placement).</p>
 */
final class Native950QSeaSlug extends Native950QuestBase {
    static final int KEY = 94, DEFINITION = 121, VARP = 2700;
    static final int STARTED = 1, ASKED_FOR_PASTE = 2, BOAT_FIXED = 3, FOUND_KENNITH = 4, FOUND_KENT = 5, TORCH_GIVEN = 6,
            PAST_FISHERMEN = 7, KENNITH_SCARED = 8, WALL_KICKED = 9, KENNITH_READY = 10, RESCUED = 11, COMPLETE = 12;

    static final int BAILEY = 695, CAROLINE = 696, KENNITH_PLATFORM_MULTI = 697, HOLGART_ISLAND = 698, HOLGART_PLATFORM = 699,
            HOLGART = 700, KENT = 701, FISHERMAN_MULTI_1 = 702, FISHERMAN_MULTI_2 = 703, FISHERMAN_MULTI_3 = 704, SEA_SLUG_MULTI = 1006,
            KENNITH = 4864, KENNITH_HOME_MULTI = 4865, KENT_HOME_MULTI = 4869, HOLGART_PLATFORM_MULTI = 4871,
            SEA_SLUG = 13731, FISHERMAN_1 = 13732, FISHERMAN_2 = 13733, FISHERMAN_3 = 13734;
    static final int OYSTER_PEARLS = 413, TINDERBOX = 590, LIT_TORCH = 594, UNLIT_TORCH = 596, DAMP_STICKS = 1467, DRY_STICKS = 1468,
            BROKEN_GLASS = 1469, SWAMP_PASTE = 1941;
    static final int WALL = 18251, BADLY_REPAIRED_WALL = 18381, BROKEN_WALL = 18380, ROWBOAT = 18323, LEAKY_ROWBOAT = 18187,
            FIXED_ROWBOAT = 18186, LADDER_UP = 18324, LADDER_DOWN = 18325, CRANE = 18327;
    /** Varbits of later quests that drive the platform's multis (9199 the fishermen and slugs, 12630 Holgart/Jeb): 0 here. */
    static final int PLATFORM_VARBIT = 9199, SLUG_MENACE_VARBIT = 12630;

    static final WorldTile CAROLINE_TILE = t(2716, 3302, 0), HOLGART_TILE = t(2720, 3306, 0), BAILEY_TILE = t(2765, 3276, 0),
            KENT_TILE = t(2793, 3321, 0), HOLGART_PLATFORM_TILE = t(2782, 3276, 0), HOLGART_ISLAND_TILE = t(2799, 3320, 0),
            KENNITH_TILE = t(2766, 3288, 1), KENNITH_HOME_TILE = t(2711, 3283, 0), KENT_HOME_TILE = t(2710, 3283, 1);
    /** Where Holgart's boat lands: the platform's south side, Witchaven's pier by Holgart, the island's beach. */
    static final WorldTile PLATFORM_LANDING = t(2782, 3273, 0), WITCHAVEN_LANDING = t(2721, 3304, 0), ISLAND_LANDING = t(2800, 3320, 0);
    /** The wiki's item spawns (Damp sticks, Broken glass): placed for everyone by Native950WorldSpawns (data/items/worldSpawns.json). */
    static final WorldTile DAMP_STICKS_TILE = t(2784, 3289, 0), GLASS_TILE_1 = t(2766, 3277, 0), GLASS_TILE_2 = t(2766, 3289, 0);
    static final int[] WALL_TILE = {2768, 3289, 1}, LADDER_TILE = {2784, 3286, 0}, CRANE_TILE = {2770, 3287, 1};

    /** The wiki's success chart for rubbing dry sticks (Firemaking 30 required, 64/256 at level 1 to 512/256 at 99). */
    static final int RUB_LEVEL = 30, RUB_LOW = 64, RUB_HIGH = 512;
    static final int SLUG_BITE = 30, ROD_SMACK = 40, TRAVEL_TICKS = 6;

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(OYSTER_PEARLS)).xp(Skills.FISHING, 7175);

    private static final int[][] FISHERMEN = {
            {FISHERMAN_1, 2774, 3273, 0}, {FISHERMAN_1, 2775, 3284, 0}, {FISHERMAN_1, 2781, 3290, 1}, {FISHERMAN_1, 2785, 3284, 1},
            {FISHERMAN_2, 2770, 3284, 0}, {FISHERMAN_2, 2794, 3279, 0}, {FISHERMAN_2, 2768, 3285, 1}, {FISHERMAN_2, 2784, 3277, 1},
            {FISHERMAN_3, 2778, 3291, 0}, {FISHERMAN_3, 2773, 3282, 1}, {FISHERMAN_3, 2787, 3280, 1}};
    private static final int[][] SLUGS = {
            {2763, 3284, 0}, {2768, 3274, 0}, {2768, 3288, 0}, {2770, 3277, 0}, {2770, 3290, 0}, {2771, 3279, 0}, {2774, 3291, 0},
            {2778, 3285, 0}, {2781, 3278, 0}, {2781, 3285, 0}, {2783, 3275, 0}, {2784, 3279, 0}, {2785, 3276, 0}, {2785, 3287, 0},
            {2788, 3274, 0}, {2793, 3275, 0}, {2793, 3280, 0},
            {2768, 3282, 1}, {2770, 3282, 1}, {2773, 3291, 1}, {2780, 3283, 1}, {2780, 3290, 1}, {2783, 3286, 1}, {2784, 3279, 1}, {2785, 3282, 1}};
    private final List<Native950QuestSpawns.Spawn> spawns = rows();

    final Native950QSeaSlugTalk talk = new Native950QSeaSlugTalk(this);

    /** Trivial: the spawn rows are plain data, the talk helper holds only this module. */
    Native950QSeaSlug() { super(KEY, DEFINITION, "Sea Slug"); }

    static Native950QSeaSlug module() { return (Native950QSeaSlug) Native950QuestRegistry.implementation(KEY); }
    static WorldTile t(int x, int y, int plane) { return new WorldTile(x, y, plane); }

    // ---- state ---------------------------------------------------------------------------------------------------
    @Override protected boolean legal(int stage, int flags) { return flags == 0 && stage >= 0 && stage <= COMPLETE; }
    /** The value this player's client holds for varp 2700 (a malformed row is published as the started value). */
    int shown(Player p) { return publishedStage(p); }
    boolean between(Player p, int from, int to) { return valid(p) && stage(p) >= from && stage(p) <= to; }

    @Override protected List<String> journal(Player p, int s, int f) {
        if (s == 0) return Arrays.asList("I can start this quest by speaking to Caroline in Witchaven,", "east of Ardougne.", "I will need level 30 Firemaking.");
        if (s == COMPLETE) return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", "I rescued Kennith from the Fishing Platform and found Kent.", "Caroline rewarded me with some oyster pearls.");
        List<String> l = new ArrayList<>();
        l.add("Caroline asked me to find her husband Kent and their son Kennith.");
        if (s == STARTED) l.add("Her friend Holgart can take me to the Fishing Platform.");
        else if (s == ASKED_FOR_PASTE) { l.add("Holgart's boat is full of holes; he needs swamp paste to fix it."); l.add("Swamp paste is swamp tar mixed with flour, heated over a fire."); }
        else if (s == BOAT_FIXED) l.add("Holgart has repaired his boat and can row me to the platform.");
        else if (s == FOUND_KENNITH) { l.add("I found Kennith hiding behind some crates on the platform."); l.add("His father went for help. I should tell Holgart."); }
        else if (s == FOUND_KENT) { l.add("I found Kent stranded on a small island."); l.add("He asked me to get Kennith off the platform."); l.add("Bailey might know how to get past the fishermen."); }
        else if (s == TORCH_GIVEN) { l.add("Bailey told me that the sea slugs are scared of heat."); l.add("I need to light the torch he gave me."); }
        else if (s == PAST_FISHERMEN) l.add("The fishermen are afraid of my lit torch. I should talk to Kennith.");
        else if (s == KENNITH_SCARED) { l.add("Kennith is too scared of the sea slugs to leave."); l.add("I need to find another way to get him out."); }
        else if (s == WALL_KICKED) l.add("I kicked an opening in the badly repaired wall. I should tell Kennith.");
        else if (s == KENNITH_READY) { l.add("Kennith can't get downstairs without help."); l.add("Perhaps the crane outside could lower him."); }
        else if (s == RESCUED) { l.add("I lowered Kennith to Holgart's boat with the crane."); l.add("I should return to Caroline in Witchaven."); }
        return l;
    }

    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Caroline in Witchaven."; }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (variable() != VARP || varbit() || started() != STARTED || completed() != COMPLETE || q.points != 1 || !q.prerequisites.isEmpty())
            throw new IllegalStateException("Sea Slug identity changed");
        if (q.skills.size() != 1 || !Arrays.equals(q.skills.get(0), new int[]{Skills.FIREMAKING, RUB_LEVEL})) throw new IllegalStateException("Sea Slug requirement changed");
        if (!"7,175 Fishing XP".equals(q.text(7818)) || !"Access to the fishing platform<br>Oyster pearls".equals(q.text(7823)))
            throw new IllegalStateException("Sea Slug reward text changed");
        int[] npcs = {BAILEY, CAROLINE, HOLGART_ISLAND, HOLGART_PLATFORM, HOLGART, KENT, KENNITH, SEA_SLUG, FISHERMAN_1, FISHERMAN_2, FISHERMAN_3};
        String[] names = {"Bailey", "Caroline", "Holgart", "Holgart", "Holgart", "Kent", "Kennith", "Sea slug", "Fisherman", "Fisherman", "Fisherman"};
        for (int i = 0; i < npcs.length; i++) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(npcs[i]);
            String expected = npcs[i] == SEA_SLUG ? "Take" : "Talk to";
            if (!names[i].equals(d.getName()) || d.menuOptions == null || !expected.equals(d.menuOptions[0])) throw new IllegalStateException("Sea Slug NPC changed " + npcs[i]);
        }
        npcMorph(KENNITH_PLATFORM_MULTI, -1, VARP, new int[]{KENNITH, KENNITH, KENNITH, KENNITH, KENNITH, KENNITH, KENNITH, KENNITH, KENNITH, KENNITH, KENNITH, -1});
        npcMorph(KENNITH_HOME_MULTI, -1, VARP, new int[]{-1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, KENNITH, KENNITH, -1});
        npcMorph(KENT_HOME_MULTI, -1, VARP, new int[]{-1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, KENT, KENT, -1});
        npcMorph(HOLGART_PLATFORM_MULTI, SLUG_MENACE_VARBIT, -1, new int[]{HOLGART_PLATFORM, 4896, -1});
        npcMorph(FISHERMAN_MULTI_1, PLATFORM_VARBIT, -1, new int[]{FISHERMAN_1, -1});
        npcMorph(FISHERMAN_MULTI_2, PLATFORM_VARBIT, -1, new int[]{FISHERMAN_2, -1});
        npcMorph(FISHERMAN_MULTI_3, PLATFORM_VARBIT, -1, new int[]{FISHERMAN_3, -1});
        npcMorph(SEA_SLUG_MULTI, PLATFORM_VARBIT, -1, new int[]{SEA_SLUG, -1});
        int[] wall = new int[15]; Arrays.fill(wall, 0, 9, BADLY_REPAIRED_WALL); Arrays.fill(wall, 9, 14, BROKEN_WALL); wall[14] = -1;
        locMorph(WALL, wall);
        int[] boat = new int[15]; Arrays.fill(boat, 0, 3, LEAKY_ROWBOAT); Arrays.fill(boat, 3, 14, FIXED_ROWBOAT); boat[14] = -1;
        locMorph(ROWBOAT, boat);
        option(BADLY_REPAIRED_WALL, "Badly repaired wall", "Kick"); option(BROKEN_WALL, "Broken wall", null);
        option(LADDER_UP, "Ladder", "Climb-up"); option(LADDER_DOWN, "Ladder", "Climb-down"); option(CRANE, "Crane", "Rotate");
        option(LEAKY_ROWBOAT, "Rowboat", null); option(FIXED_ROWBOAT, "Rowboat", null);
        int[] items = {OYSTER_PEARLS, TINDERBOX, LIT_TORCH, UNLIT_TORCH, DAMP_STICKS, DRY_STICKS, BROKEN_GLASS, SWAMP_PASTE};
        String[] itemNames = {"Oyster pearls", "Tinderbox", "Lit torch", "Unlit torch", "Damp sticks", "Dry sticks", "Broken glass", "Swamp paste"};
        for (int i = 0; i < items.length; i++) if (!itemNames[i].equals(ItemDefinitions.getItemDefinitions(items[i]).getName())) throw new IllegalStateException("Sea Slug item changed " + items[i]);
        String[] rub = ItemDefinitions.getItemDefinitions(DRY_STICKS).inventoryOptions;
        if (rub == null || !"Rub-together".equals(rub[0])) throw new IllegalStateException("Dry sticks lost Rub-together");
    }
    private static void npcMorph(int id, int varbit, int varp, int[] children) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d.varbitId != varbit || d.varId != varp || !Arrays.equals(d.transformTo, children)) throw new IllegalStateException("Sea Slug multi-NPC changed " + id);
    }
    private static void locMorph(int id, int[] forms) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d.configId != VARP || d.configFileId != -1 || !Arrays.equals(d.transforms, forms)) throw new IllegalStateException("Sea Slug multiloc changed " + id);
    }
    private static void option(int id, String name, String first) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        String op = d.options == null ? null : d.options[0];
        if (!name.equals(d.name) || (first == null ? op != null : !first.equals(op))) throw new IllegalStateException("Sea Slug object changed " + id);
    }

    // ---- ids ------------------------------------------------------------------------------------------------------
    @Override public int[] npcIds() { return new int[]{BAILEY, CAROLINE, HOLGART_ISLAND, HOLGART_PLATFORM, HOLGART, KENT, KENNITH, SEA_SLUG, FISHERMAN_1, FISHERMAN_2, FISHERMAN_3}; }
    @Override public int[] objectIds() { return new int[]{WALL, LADDER_UP, CRANE}; }
    @Override public int[] itemIds() { return new int[]{TINDERBOX, LIT_TORCH, UNLIT_TORCH, DAMP_STICKS, DRY_STICKS, BROKEN_GLASS}; }
    @Override public WorldTile devTile() { return t(2717, 3302, 0); }

    // ---- world ------------------------------------------------------------------------------------------------------
    private List<Native950QuestSpawns.Spawn> rows() {
        List<Native950QuestSpawns.Spawn> out = new ArrayList<>();
        // Kennith (697 at 0-10 on the platform; 4865 at 11-12 at home) and Kent at home (4869 at 11-12): the cache tables.
        out.add(Native950QuestSpawns.at(KENNITH, 2766, 3288, 1).shownTo(shown(0, 10)));
        out.add(Native950QuestSpawns.at(KENNITH, 2711, 3283, 0).shownTo(shown(11, 12)));
        out.add(Native950QuestSpawns.at(KENT, 2710, 3283, 1).shownTo(shown(11, 12)));
        out.add(Native950QuestSpawns.at(HOLGART_PLATFORM, 2782, 3276, 0));
        out.add(Native950QuestSpawns.at(HOLGART_ISLAND, 2799, 3320, 0));
        for (int[] f : FISHERMEN) out.add(Native950QuestSpawns.at(f[0], f[1], f[2], f[3], 0, 0, null));
        for (int[] s : SLUGS) out.add(Native950QuestSpawns.at(SEA_SLUG, s[0], s[1], s[2], 0, 0, null));
        return Collections.unmodifiableList(out);
    }
    /** The multi-NPC rule: drawn while this viewer's varp 2700 value is in [from, to]. */
    private BiPredicate<Player, NPC> shown(int from, int to) {
        return (viewer, n) -> { int v = shown(viewer); return v >= from && v <= to; };
    }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return spawns; }
    static int fishermen() { return FISHERMEN.length; }
    static int slugs() { return SLUGS.length; }

    static boolean onPlatform(WorldTile t) {
        return t != null && t.getPlane() <= 1 && t.getX() >= 2760 && t.getX() <= 2797 && t.getY() >= 3270 && t.getY() <= 3294;
    }
    static boolean platformKennith(NPC n) { return Native950QuestReach.npcIn(n, KENNITH, 1, 2760, 3280, 2770, 3294); }
    static boolean homeKennith(NPC n) { return Native950QuestReach.npcIn(n, KENNITH, 0, 2700, 3270, 2730, 3300); }

    // ---- NPCs -------------------------------------------------------------------------------------------------------
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null || option != 1) return false;
        switch (n.getId()) {
            case SEA_SLUG: case FISHERMAN_1: case FISHERMAN_2: case FISHERMAN_3: return true;           // this module's own NPCs
            case HOLGART_PLATFORM: case HOLGART_ISLAND: return true;                                      // the only way off
            case CAROLINE: return valid(p) && (stage(p) < COMPLETE || Native950QuestRewards.owed(p, this));
            case HOLGART: return between(p, STARTED, COMPLETE);
            case KENNITH: return platformKennith(n) ? between(p, BOAT_FIXED, KENNITH_READY) : homeKennith(n) && between(p, RESCUED, COMPLETE);
            case KENT: return between(p, FOUND_KENNITH, RESCUED);
            case BAILEY: return between(p, BOAT_FIXED, RESCUED);
            default: return false;
        }
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        if (n.getId() == SEA_SLUG) { biteOf(p); return; }
        talk.talk(p, n);
    }

    /** "Taking a sea slug": it bites (30 life points). */
    void biteOf(Player p) {
        p.sendMessage("You pick up the sea slug.");
        p.sendMessage("It sinks its teeth deep into your hand.");
        p.setNextForceTalk(new ForceTalk("Ouch!"));
        p.applyHit(new Hit(p, SLUG_BITE, Hit.HitLook.REGULAR_DAMAGE));
    }

    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        return itemId == LIT_TORCH && n != null && (n.getId() == SEA_SLUG || n.getId() == FISHERMAN_1 || n.getId() == FISHERMAN_2 || n.getId() == FISHERMAN_3);
    }
    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (!acceptsItemOnNpc(p, n, itemId) || !Native950QuestReach.nearNpc(p, n)) return;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != LIT_TORCH) return;
        if (n.getId() == SEA_SLUG) { p.sendMessage("The sea slug curls up into its shell."); p.sendMessage("Nothing interesting happens."); }
        else { p.sendMessage("The fisherman covers his face."); p.sendMessage("He seems afraid of your torch."); }
    }

    // ---- objects -----------------------------------------------------------------------------------------------------
    static boolean obj(WorldObject o, int id, int[] tile) { return o != null && o.getId() == id && o.getX() == tile[0] && o.getY() == tile[1] && o.getPlane() == tile[2]; }
    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        return obj(o, WALL, WALL_TILE) && clickedId == (shown(p) >= WALL_KICKED ? BROKEN_WALL : BADLY_REPAIRED_WALL);
    }
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (option != 1) return false;
        if (obj(o, WALL, WALL_TILE) || obj(o, CRANE, CRANE_TILE)) return true;
        return obj(o, LADDER_UP, LADDER_TILE) && between(p, FOUND_KENT, TORCH_GIVEN);
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        if (obj(o, WALL, WALL_TILE)) kick(p);
        else if (obj(o, CRANE, CRANE_TILE)) rotate(p, o);
        else climb(p, o);
    }

    /** "Climbing up the ladder": the fishermen keep anyone without a lit torch off the upper floor (40 life points). */
    void climb(Player p, WorldObject o) {
        if (!p.getInventory().containsItem(LIT_TORCH, 1)) {
            p.sendMessage("You attempt to climb up the ladder.");
            p.sendMessage("The fishermen approach you...");
            p.sendMessage("...and smack you on the head with a fishing rod!");
            p.setNextForceTalk(new ForceTalk("Ouch!"));
            p.applyHit(new Hit(p, ROD_SMACK, Hit.HitLook.REGULAR_DAMAGE));
            return;
        }
        p.sendMessage("The fishermen seem afraid of your torch.");
        boolean passing = at(p, TORCH_GIVEN);
        String refused = Native950ObjectNavigation.use(p, o, 1);
        if (refused != null) { p.sendMessage(refused); return; }
        if (passing && at(p, TORCH_GIVEN)) set(p, PAST_FISHERMEN, 0);
    }

    /** "Kicking the badly repaired wall": only after Kennith has refused to leave does the rotten panel give way. */
    void kick(Player p) {
        if (!valid(p) || shown(p) >= WALL_KICKED) return;
        if (at(p, KENNITH_SCARED)) {
            set(p, WALL_KICKED, 0);
            p.sendMessage("You kick the loose panel.");
            p.sendMessage("The wood is rotten and crumbles away...");
            p.sendMessage("... leaving an opening big enough for Kennith to climb through.");
            return;
        }
        p.sendMessage("You kick the loose panel...");
        p.sendMessage("... but nothing interesting happens.");
    }

    /** "Rotating the crane": with Kennith ready it lowers him to Holgart's boat (a narrated cutscene). */
    void rotate(Player p, WorldObject o) {
        if (!at(p, KENNITH_READY)) {
            p.sendMessage(between(p, RESCUED, COMPLETE) ? "Maybe I shouldn't be playing with that..." : "You rotate the crane around.");
            return;
        }
        Native950QuestScene.begin(p, 12);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> talk.rescue(p), () -> valid(p) && stage(p) >= KENNITH_READY && Native950QuestReach.inside(p, 1, 2760, 3280, 2797, 3294)));
    }

    // ---- items ---------------------------------------------------------------------------------------------------------
    @Override public boolean handlesPair(Player p, int a, int b) {
        return a == BROKEN_GLASS && b == DAMP_STICKS || a == DAMP_STICKS && b == BROKEN_GLASS
                || onPlatform(p) && (a == TINDERBOX && b == UNLIT_TORCH || a == UNLIT_TORCH && b == TINDERBOX);
    }
    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (!handlesPair(p, idA, idB)) return false;
        if (idA == TINDERBOX || idB == TINDERBOX) { p.sendMessage(DAMP_TINDERBOX); return false; }
        int damp = idA == DAMP_STICKS ? slotA : slotB, glass = idA == BROKEN_GLASS ? slotA : slotB;
        Item tool = p.getInventory().getItem(glass);
        return Native950QuestExchange.exchangeSlot(p, damp, DAMP_STICKS, new Item[]{new Item(DRY_STICKS)}, () -> word(p),
                () -> tool != null && tool.getId() == BROKEN_GLASS && p.getInventory().getItem(glass) == tool, () -> { });
    }
    @Override public boolean handlesItem(Player p, int id, String option) { return id == DRY_STICKS && "Rub-together".equalsIgnoreCase(option); }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option)) return;
        Item sticks = p.getInventory().getItem(slot);
        if (sticks == null || sticks.getId() != DRY_STICKS) return;
        rub(p, slot, sticks);
    }

    static final String DAMP_TINDERBOX = "Your tinderbox is damp from the sea crossing. It won't light here.";

    /**
     * QUESTS10 sea-slug: the backpack "Light" option of an unlit torch ({@link Native950LightSources}) uses a tinderbox, and
     * on the Fishing Platform the wiki's line refuses it. True (message sent) when the light must be refused here.
     */
    static boolean dampTinderbox(Player p, int itemId) {
        if (p == null || itemId != UNLIT_TORCH || !onPlatform(p)) return false;
        p.sendMessage(DAMP_TINDERBOX);
        return true;
    }

    /** "Rubbing together dry sticks": a Firemaking roll (wiki success chart); the sticks are kept, a carried unlit torch is lit. */
    void rub(Player p, int slot, Item sticks) {
        int level = p.getSkills().getLevel(Skills.FIREMAKING);
        if (level < RUB_LEVEL) { p.sendMessage("You rub together the dry sticks but nothing happens. You need a Firemaking level of 30 or above."); return; }
        if (!Native950BossRandom.live().chance(Native950AgilityFailure.chartSuccess(level, RUB_LOW, RUB_HIGH))) {
            p.sendMessage("You rub together the dry sticks and the sticks smoke momentarily then die out.");
            return;
        }
        p.sendMessage("You rub together the dry sticks and the sticks catch alight.");
        int torch = Native950QuestExchange.findOrdinary(p, UNLIT_TORCH);
        boolean lit = torch >= 0 && Native950QuestExchange.exchangeSlot(p, torch, UNLIT_TORCH, new Item[]{new Item(LIT_TORCH)}, () -> word(p),
                () -> p.getInventory().getItem(slot) == sticks, () -> { });
        if (!lit) { p.sendMessage("The sticks smoke momentarily then die out."); return; }
        p.sendMessage("You place the smoulding twigs to your torch.");
        p.sendMessage("Your torch lights.");
    }

    // ---- stage steps used by the conversations ---------------------------------------------------------------------------
    /** Holgart takes the swamp paste: the paste and the stage move together, before the item box is shown. */
    boolean takePaste(Player p, NPC n, int from) {
        return Native950QuestExchange.exchange(p, new Item[]{new Item(SWAMP_PASTE, 1)}, new Item[0], () -> word(p),
                () -> at(p, from) && Native950QuestReach.nearNpc(p, n), () -> set(p, BOAT_FIXED, 0));
    }
    /** "Holgart kneels to fix the boat": his two overhead lines (the rowboat's multiloc shows the repair from stage 3). */
    static void repairBoat(NPC holgart) {
        if (holgart == null) return;
        holgart.setNextForceTalk(new ForceTalk("Right me hearty. Let's get this boat fixed."));
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() { if (!holgart.hasFinished()) holgart.setNextForceTalk(new ForceTalk("Huzzah! We've fixed the leaky old tub.")); stop(); }
        }, 2);
    }
    /** Bailey's torch: into the backpack, or onto the floor when it is full (the transcript's own rule); 5 -> 6 with it. */
    boolean giveTorch(Player p, NPC n) {
        int from = stage(p);
        int next = from == FOUND_KENT ? TORCH_GIVEN : from;
        if (!between(p, FOUND_KENT, KENNITH_READY) || !Native950QuestReach.nearNpc(p, n)) return false;
        if (p.getInventory().getFreeSlots() > 0)
            return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(UNLIT_TORCH)}, () -> word(p),
                    () -> at(p, from) && Native950QuestReach.nearNpc(p, n), () -> { if (next != from) set(p, next, 0); });
        if (Native950QuestGroundItems.spawnPrivate(p, UNLIT_TORCH, 1, new WorldTile(p)) == null) return false;
        if (next != from) set(p, next, 0);
        return true;
    }
    /** Talking to Bailey about the heat counts as stage 6 even when the player already carries a torch. */
    void heard(Player p) { if (at(p, FOUND_KENT)) set(p, TORCH_GIVEN, 0); }
    void advance(Player p, int from, int to) { if (at(p, from)) set(p, to, 0); }
    void complete(Player p, NPC n) {
        Native950QuestRewards.complete(p, this, RESCUED, 0, REWARD, () -> n.getId() == CAROLINE && Native950QuestReach.nearNpc(p, n));
    }
    void claim(Player p, NPC n) { Native950QuestRewards.claim(p, this, REWARD, () -> Native950QuestReach.nearNpc(p, n)); }

    /** Holgart's boat: the conversation ends, the screen "fades" (a short scene), the player lands, then the arrival box. */
    static void travel(Player p, WorldTile to, String arrival) {
        if (p == null || p.getNextWorldTile() != null) return;
        p.getDialogueManager().finishDialogue();
        Native950QuestScene.begin(p, TRAVEL_TICKS);
        p.setNextWorldTile(new WorldTile(to));
        WorldTasksManager.schedule(new WorldTask() {
            private int waited;
            @Override public void run() {
                if (!p.isActive() || p.hasFinished() || ++waited > TRAVEL_TICKS) { Native950QuestScene.end(p); stop(); return; }
                if (p.getNextWorldTile() != null || !p.matches(to)) return;
                Native950QuestScene.end(p);
                stop();
                if (p.getDialogueManager().getDialogue() == null)
                    p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QuestScript.steps(Native950QuestScript.box(arrival), Native950QuestScript.END), () -> p.matches(to)));
            }
        }, 0, 0);
    }

    @Override public String describe(Player p) { return super.describe(p) + ", platform " + onPlatform(p); }
}
