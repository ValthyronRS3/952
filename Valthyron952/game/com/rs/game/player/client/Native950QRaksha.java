package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Raksha, the Shadow Colossus (quest), catalogue key 304, definition 467.
 * Wiki: https://runescape.wiki/w/Raksha,_the_Shadow_Colossus_(quest) (16 October 2026).
 *
 * <p>Varbit 48704 is both the quest state and the surface door's multiloc. The cache transform is Unlock
 * (118553) for values 0-40 and Enter (118554) at 41, which is also the fallback the client uses past the end.
 * Started is 5. Each siphon adds 7, so five siphons land on 40 (100%). Unlocking the door writes 41.
 * Completion writes 100, which the client shows as Enter. There are no quest points and no items.
 */
final class Native950QRaksha extends Native950QuestBase {
    static final int KEY = 304, DEFINITION = 467, VARBIT = 48704;
    static final int LANIAKEA = 26558, POOL = 27357, ZAROS = 27358, KEEPER = 27349;
    static final int DOOR = 118552, DOOR_UNLOCK = 118553, DOOR_ENTER = 118554;
    static final int STARTED = 5, OPEN = 41, COMPLETE = 100, SIPHON_DAMAGE = 200;
    static final String DOORWAY = "The doorway at the top of the ruins.";
    /**
     * The cache does not pin these homes. The wiki purple-stain patch west of the door is solid
     * ({@code FLOORDECO_BLOCKSWALK}); quest spawn refuses those tiles, so the three pools stand on
     * free floor immediately east of the door instead. Zaros is east of the stairway; the Keeper is in the antechamber.
     */
    static final WorldTile[] POOL_TILES = {new WorldTile(5631, 2127, 0), new WorldTile(5634, 2131, 0), new WorldTile(5635, 2132, 0)};
    static final WorldTile ZAROS_TILE = new WorldTile(5716, 2847, 1), KEEPER_TILE = new WorldTile(5732, 2847, 1);
    private static final WorldTile DOOR_TILE = new WorldTile(5630, 2127, 0), INSIDE = new WorldTile(5703, 2847, 1);

    Native950QRaksha() { super(KEY, DEFINITION, "Raksha, the Shadow Colossus"); }

    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0 || stage == OPEN) return flags == 0;
        if (stage == COMPLETE) return flags == 0 || flags == Native950QuestRewards.DELIVERED;
        if (!siphonStage(stage)) return false;
        int last = flags & 3, used = (flags >> 2) & 7;
        return (flags & ~0x1f) == 0 && last <= 3 && used <= 7;
    }

    @Override public int[] npcIds() { return new int[]{LANIAKEA, POOL, ZAROS, KEEPER}; }
    @Override public int[] objectIds() { return new int[]{DOOR, DOOR_UNLOCK, DOOR_ENTER}; }

    @Override public List<Native950QuestSpawns.Spawn> spawns() {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        for (WorldTile tile : POOL_TILES)
            rows.add(Native950QuestSpawns.at(POOL, tile.getX(), tile.getY(), tile.getPlane(), 0, 0, null).shownTo((p, n) -> p != null && stage(p) < OPEN));
        rows.add(Native950QuestSpawns.at(ZAROS, ZAROS_TILE.getX(), ZAROS_TILE.getY(), ZAROS_TILE.getPlane(), 0, 0, null).shownTo((p, n) -> p != null && stage(p) == OPEN));
        rows.add(Native950QuestSpawns.at(KEEPER, KEEPER_TILE.getX(), KEEPER_TILE.getY(), KEEPER_TILE.getPlane(), 0, 0, null).shownTo((p, n) -> p != null && stage(p) >= OPEN));
        return rows;
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null) return false;
        String label = n.getNative950MenuOption(option);
        if (n.getId() == LANIAKEA) return stage(p) < COMPLETE && "Talk to".equalsIgnoreCase(label);
        if (n.getId() == POOL) return "Siphon".equalsIgnoreCase(label);
        if (n.getId() == ZAROS) return stage(p) == OPEN && "Talk to".equalsIgnoreCase(label);
        return n.getId() == KEEPER && stage(p) >= OPEN && "Talk to".equalsIgnoreCase(label);
    }

    @Override public String topic(Player p, NPC n) {
        return n != null && n.getId() == LANIAKEA && stage(p) < COMPLETE ? DOORWAY : null;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        if (n.getId() == POOL) { siphon(p, n); return; }
        Native950QRakshaDialogue.open(this, p, n);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        return p != null && option == 1 && stage(p) < COMPLETE && door(o);
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        int stage = stage(p);
        if (stage == 0) { thought(p, "Laniakea has always been interested in these ruins."); return; }
        if (stage == OPEN) { p.setNextWorldTile(INSIDE); return; }
        if (stage != 40) { thought(p, "I'll need to siphon more shadow anima if I want to get this door open."); return; }
        set(p, OPEN, 0);
        p.sendMessage("The siphoned shadow anima causes the door to unlock.");
        p.setNextWorldTile(INSIDE);
        Native950QuestPresentation.unlockMusic(p, "Orthen Oubliette");
        Native950QRakshaDialogue.inside(p);
    }

    /** Unlocking the Anachronia league region completes this quest. */
    static void completeForLeague(Player p) {
        Object quest = Native950QuestRegistry.implementation(KEY);
        if (!(quest instanceof Native950QRaksha) || p == null) return;
        Native950QRaksha q = (Native950QRaksha) quest;
        if (q.status(p) == 2 || (q.stage(p) != 0 && !q.valid(p))) return;
        q.set(p, COMPLETE, Native950QuestRewards.DELIVERED);
        Native950QuestRegistry.complete(p, KEY);
    }

    private void siphon(Player p, NPC n) {
        int pool = poolOf(n);
        if (pool == 0) return;
        int stage = stage(p);
        if (stage == 0) { thought(p, "What's going on here? Maybe Laniakea knows something?"); return; }
        if (stage >= OPEN) { p.sendMessage("You have no reason to siphon any more shadow anima at this time."); return; }
        if (stage == 40) { thought(p, "I don't think I can take anymore, but I imagine I've got enough to get that door open."); return; }
        if (!siphonStage(stage)) return;
        if ((flags(p) & 3) == pool) { p.sendMessage("You have just recently siphoned from this pool."); return; }
        int done = (stage - STARTED) / 7;
        int used = ((flags(p) >> 2) & 7) | (1 << (pool - 1));
        if (done + 1 == 5 && used != 7) { p.sendMessage("Each pool needs to be siphoned at least once."); return; }
        int next = STARTED + (done + 1) * 7;
        set(p, next, next == 40 ? 0 : pool | (used << 2));
        p.sendMessage("Shadow anima siphoned: " + ((done + 1) * 20) + "%");
        p.applyHit(new Hit(p, SIPHON_DAMAGE, Hit.HitLook.REGULAR_DAMAGE));
        if (next == 40) thought(p, "I don't think I can take anymore, but I imagine I've got enough to get that door open.");
    }

    boolean finish(Player p, NPC n) {
        if (p == null || stage(p) != OPEN || n == null || (n.getId() != ZAROS && n.getId() != KEEPER) || !Native950QuestReach.nearNpc(p, n)) return false;
        set(p, COMPLETE, Native950QuestRewards.DELIVERED);
        p.getDialogueManager().finishDialogue();
        Native950QuestRegistry.complete(p, KEY);
        return true;
    }

    private static boolean siphonStage(int stage) {
        return stage == 5 || stage == 12 || stage == 19 || stage == 26 || stage == 33 || stage == 40;
    }

    private static int poolOf(NPC n) {
        WorldTile home = n.getRespawnTile();
        if (home == null) return 0;
        for (int i = 0; i < POOL_TILES.length; i++)
            if (home.getX() == POOL_TILES[i].getX() && home.getY() == POOL_TILES[i].getY() && home.getPlane() == POOL_TILES[i].getPlane()) return i + 1;
        return 0;
    }

    private static boolean door(WorldObject o) {
        if (o == null) return false;
        int id = o.getId();
        return (id == DOOR || id == DOOR_UNLOCK || id == DOOR_ENTER)
                && o.getX() == DOOR_TILE.getX() && o.getY() == DOOR_TILE.getY() && o.getPlane() == DOOR_TILE.getPlane();
    }

    private static void thought(Player p, String line) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QuestScript.steps(Native950QuestScript.me(line)), () -> Native950QuestReach.ready(p)));
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = definition();
        if (stage >= COMPLETE) return java.util.Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", q.text(7823));
        if (stage == OPEN) return java.util.Arrays.asList("Talk to Zaros inside the oubliette.");
        if (stage == 40) return java.util.Arrays.asList("Unlock the door at the top of the ruins.");
        if (stage > 0) return java.util.Arrays.asList("Siphon shadow anima from the pools around the ruins.");
        return java.util.Arrays.asList(q.text(7814));
    }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != VARBIT || started() != STARTED || completed() != COMPLETE || q.points != 0 || q.miniquest()
                || !q.skills.isEmpty() || !"Access to Raksha, the Shadow Colossus boss encounter".equals(q.text(7823)))
            throw new IllegalStateException("Raksha quest cache definition changed");
        npc(LANIAKEA, "Laniakea", "Talk to");
        npc(POOL, "Shadow anima pool", "Siphon");
        npc(ZAROS, "Zaros", "Talk to");
        npc(KEEPER, "The Keeper", "Talk to");
        ObjectDefinitions door = ObjectDefinitions.getObjectDefinitions(DOOR);
        if (door.configFileId != VARBIT || door.transforms == null || door.transforms.length != 42
                || door.transforms[0] != DOOR_UNLOCK || door.transforms[41] != DOOR_ENTER)
            throw new IllegalStateException("Raksha door multiloc changed");
    }

    private static void npc(int id, String name, String option) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d == null || !name.equals(d.name) || d.menuOptions == null || !option.equals(d.menuOptions[0]))
            throw new IllegalStateException("Raksha quest NPC " + id + " changed");
    }
}
