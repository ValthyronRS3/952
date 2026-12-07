package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;

/**
 * Poltergeist (RuneScape Wiki, <i>Dungeoneering/Puzzles#Poltergeist</i>): "Read the inscription on the sarcophagus. The
 * inscription will give you a clue that will tell you which of the herbs in the available patch to pick (corianger,
 * explosemary, parslay, cardamaim, papreaper, or slaughtercress). If you pick the wrong herb, you will take damage. After
 * picking the correct herb (requires a Herblore level, not Farming), consecrate them (requires a Prayer level), put them in
 * the censers, and then light them (requires a Firemaking level). Then open the sarcophagus (requires a Thieving level)."
 * Template column 52 on every theme: herb patch (2,14), censers (6,9) (9,9) (6,6) (9,6) (base / +4 herbed "Light" / +8 lit),
 * sarcophagus (7,7) (open +4); the poltergeist (11245) walks the square (5,5)-(10,10). Four herbs grow in the patch.
 */
final class Native950DgPuzzlePoltergeist extends Native950DgPuzzle {
    static final int POLTERGEIST = 11245, CONSECRATED = 19659, EMPTY_PATCH = 50038, TINDERBOX = 17678, SURFACE_TINDERBOX = 590;
    static final int[] HERBS = {19653, 19654, 19655, 19656, 19657, 19658};
    static final String[] HERB_NAMES = {"corianger", "explosemary", "parslay", "cardamaim", "papreaper", "slaughtercress"};
    static final int[] PATCH = {54074, 54075, 54076, 54076, 54076};
    static final int[] CENSER = {54094, 54095, 54096, 54097, 39847}, CENSER_HERB = {54098, 54099, 54100, 54101, 39850}, CENSER_LIT = {54102, 54103, 54104, 54105, 39851};
    static final int[] SARCOPHAGUS = {54078, 54079, 54080, 54081, 39526}, SARCOPHAGUS_OPEN = {54082, 54083, 54084, 54085, 39840};
    static final int[][] CORNERS = {{5, 5}, {5, 10}, {10, 10}, {10, 5}};
    static {
        for (int h : HERBS) Native950DgPuzzles.ITEMS.add(h);
        Native950DgPuzzles.ITEMS.add(CONSECRATED);
    }
    static int[] objectIds() {
        java.util.Set<Integer> s = new java.util.LinkedHashSet<Integer>();
        for (int[] a : new int[][]{PATCH, CENSER, CENSER_HERB, SARCOPHAGUS}) for (int id : a) s.add(id);
        int[] out = new int[s.size()]; int n = 0; for (int id : s) out[n++] = id; return out;
    }

    int herb, herbsLeft = 4, lit, corner;
    /** The template's art set: occult rooms with three or four doors carry the furnished censers and sarcophagus. */
    int art;
    NPC ghost;

    Native950DgPuzzlePoltergeist(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    @Override void open() {
        art = theme;
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
            WorldObject s = World.getObjectWithType(f.tile(rs.room, x, y), 10);
            for (int i = 0; i < SARCOPHAGUS.length; i++) if (s != null && s.getId() == SARCOPHAGUS[i]) art = i;
        }
        herb = random().nextInt(HERBS.length);
        ghost = spawnNpc(POLTERGEIST, 5, 5);
    }
    @Override boolean claimsObject(WorldObject o, int option) {
        int id = o.getId();
        return option == 1 && (id == PATCH[theme] || id == CENSER[art] || id == CENSER_HERB[art]) || (option == 1 || option == 2) && id == SARCOPHAGUS[art];
    }
    @Override boolean claimsItemOnObject(WorldObject o, int itemId) { return itemId == CONSECRATED && o.getId() == CENSER[art]; }
    @Override boolean claimsItem(Player p, int itemId, String option) { return "Consecrate".equalsIgnoreCase(option) && index(itemId) >= 0; }
    private static int index(int itemId) { for (int i = 0; i < HERBS.length; i++) if (HERBS[i] == itemId) return i; return -1; }

    @Override void object(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == SARCOPHAGUS[art]) {
            if (option == 1) { p.sendMessage("The inscription reads: 'Here lies Leif, posthumously honoured with the discovery of " + HERB_NAMES[herb] + ".'"); return; }
            if (solved) { p.sendMessage("The sarcophagus is already open."); return; }
            if (lit < 4) { p.sendMessage("The poltergeist will not let you open the sarcophagus while its censers are unlit."); return; }
            String need = need(p, Skills.THIEVING, "open the sarcophagus");
            if (need != null) { p.sendMessage(need); return; }
            xp(p, Skills.THIEVING);
            p.setNextAnimation(new Animation(833));
            replace(o, SARCOPHAGUS_OPEN[art]);
            p.sendMessage("You successfully open the sarcophagus.");
            solve();
        } else if (id == CENSER[art]) {
            if (!p.getInventory().containsItem(CONSECRATED, 1)) { p.sendMessage("You need a consecrated herb to do this."); return; }
            addHerb(p, o);
        } else if (id == CENSER_HERB[art]) {
            if (!hasTool(p, TINDERBOX, SURFACE_TINDERBOX)) { p.sendMessage("You need a tinderbox in order to light a censer."); return; }
            String need = need(p, Skills.FIREMAKING, "light this");
            if (need != null) { p.sendMessage(need); return; }
            xp(p, Skills.FIREMAKING);
            p.lock(1);
            replace(o, CENSER_LIT[art]);
            if (++lit == 4 && ghost != null) { removeNpc(ghost); ghost = null; message("The poltergeist fades away as the last censer fills the room with holy smoke."); }
        } else if (id == PATCH[theme]) {
            if (herbsLeft <= 0) { p.sendMessage("The patch has no herbs left."); return; }
            String need = need(p, Skills.HERBLORE, "harvest these herbs");
            if (need != null) { p.sendMessage(need); return; }
            choose(p, o, 0);
        }
    }
    @Override void itemOnObject(Player p, WorldObject o, int slot, int itemId) { addHerb(p, o); }
    private void addHerb(Player p, WorldObject o) {
        if (!p.getInventory().containsItem(CONSECRATED, 1)) return;
        p.lock(1);
        p.getInventory().deleteItem(CONSECRATED, 1);
        replace(o, CENSER_HERB[art]);
        p.sendMessage("You pile the herbs into the censer.");
    }
    @Override void item(Player p, int slot, int itemId, String option) {
        if (p.getInventory().getItem(slot) == null || p.getInventory().getItem(slot).getId() != itemId) return;
        String need = need(p, Skills.PRAYER, "consecrate the herbs");
        if (need != null) { p.sendMessage(need); return; }
        xp(p, Skills.PRAYER);
        p.lock(2);
        p.getInventory().items.set(slot, new com.rs.game.item.Item(CONSECRATED));
        p.getInventory().refresh();
        p.sendMessage("You consecrate the herbs.");
    }

    /** The patch's two pages of three herbs (the original PoltergeistFarmD choices). */
    private void choose(final Player p, final WorldObject patch, final int page) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            @Override public void start() {
                sendOptionsDialogue("Select an Option", "Pick " + HERB_NAMES[page * 3] + ".", "Pick " + HERB_NAMES[page * 3 + 1] + ".",
                        "Pick " + HERB_NAMES[page * 3 + 2] + ".", "More herbs.");
            }
            @Override public void run(int face, int button) {
                end();
                int row = button == OPTION_1 ? 0 : button == OPTION_2 ? 1 : button == OPTION_3 ? 2 : button == OPTION_4 ? 3 : -1;
                if (row < 0 || !inRoom(p)) return;
                if (row == 3) { choose(p, patch, 1 - page); return; }
                take(p, patch, page * 3 + row);
            }
            @Override public void finish() { }
        });
    }
    void take(Player p, WorldObject patch, int index) {
        if (herbsLeft <= 0) return;
        if (index != herb) { p.sendMessage("That is not the herb named on the sarcophagus, and it stings you."); hurt(p, 0.3); return; }
        if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need a free backpack slot for the herb."); return; }
        p.getInventory().addItem(HERBS[index], 1);
        p.lock(1);
        p.sendMessage("With great care, you pick a clump of the herb.");
        xp(p, Skills.HERBLORE);
        if (--herbsLeft == 0) replace(patch, EMPTY_PATCH);
    }

    @Override void tick() {
        if (ghost == null || ghost.hasFinished() || !ghost.getWalkSteps().isEmpty()) return;
        corner = (corner + 1) % CORNERS.length;
        com.rs.game.WorldTile t = tile(CORNERS[corner][0], CORNERS[corner][1]);
        ghost.addWalkSteps(t.getX(), t.getY(), 25, false);
    }
}
