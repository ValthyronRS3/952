package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.World;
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
import java.util.function.BiPredicate;

/**
 * Heartstealer (catalogue key 309, definition 468, varbit 48946 / varp 9757 bits 0-7).
 * RS3 wiki Quick guide and Transcript:Heartstealer, read 1 Nov 2026. Free, 1 quest point. No prerequisites.
 */
final class Native950QHeartstealer extends Native950QuestBase {
    static final int KEY = 309, DEFINITION = 468, QUEST_VARBIT = 48946, BASE_VARP = 9757;
    static final int STARTED = 15, COMPLETE = 90;

    static final int MASKS = 1 << 0, BOMBS = 1 << 1, PLANS = 1 << 2, EASY = 1 << 3;
    static final int BOMB_SHIFT = 4, BOMB_MASK = 0xF << BOMB_SHIFT;
    static final int HEIST = 1 << 8, ENTERED = 1 << 9;
    static final int TOK_BAR = 1 << 10, TOK_PICK = 1 << 11, TOK_DANCE = 1 << 12, TOK_MORD = 1 << 13;
    static final int CHEESE = 1 << 14, DISTRACT = 1 << 15;
    static final int LEV_N = 1 << 16, LEV_E = 1 << 17, LEV_W = 1 << 18;
    static final int CASE = 1 << 19, RUBY = 1 << 20, LAMP_CLAIMED = 1 << 21;
    static final int FLAG_ALLOW = MASKS | BOMBS | PLANS | EASY | BOMB_MASK | HEIST | ENTERED
            | TOK_BAR | TOK_PICK | TOK_DANCE | TOK_MORD | CHEESE | DISTRACT
            | LEV_N | LEV_E | LEV_W | CASE | RUBY | LAMP_CLAIMED;

    static final int CAELYN = 27018, ANNETTE = 27020, THESSALIA = 548, CURATOR = 646;
    static final int CAELYN_GALA = 27533, MASKED = 27537, DWARF = 27544, MORDAUT = 27546;
    static final int BARTENDER = 27549, ATTENDEE = 27550;

    static final int MASKS_ITEM = 51259, SCARLET_MASK = 51260, SCARLET_MASK_BANK = 51261;
    static final int PAPER = 51262, PLANS_ITEM = 51263, BOMBS_UNFIN = 51264, BOMBS_ITEM = 51265, LAMP = 51268;

    static final int WORKBENCH = 119243, PARTS = 119244, FISH = 119245, POWDER = 119246;
    static final int WORKBENCH_A = 119247, PARTS_A = 119248, FISH_A = 119249, POWDER_A = 119250;
    static final int DISPLAY_OPEN = 119270, DISPLAY_TAKE = 119271, DISPLAY_EMPTY = 119272;
    static final int LEVER_N = 119283, LEVER_E = 119284, LEVER_W = 119285;
    static final int HIDE = 119297, CHEESE_CRATE = 119273, GALA_STAIRS_DOWN = 24428, GALA_STAIRS_UP = 24358;

    static final WorldTile CAELYN_TILE = t(3091, 3509, 1), WORKBENCH_TILE = t(3091, 3507, 1);
    static final WorldTile PARTS_TILE = t(3090, 3507, 1), FISH_TILE = t(3094, 3513, 1), POWDER_TILE = t(3094, 3507, 1);
    static final WorldTile THESSALIA_TILE = t(3204, 3417, 0), CURATOR_TILE = t(3257, 3447, 0);
    static final WorldTile MUSEUM_OUTSIDE = t(3255, 3445, 0);
    static final WorldTile GALA_HUB = t(3800, 9100, 0), GALA_UPPER = t(3800, 9100, 1);
    static final WorldTile BASEMENT_HUB = t(3795, 9095, 0);
    static final WorldTile DISPLAY_TILE = t(3795, 9097, 0);

    static final int[] BOMB_SEQ = {POWDER, PARTS, WORKBENCH, FISH, POWDER, PARTS, WORKBENCH, FISH, POWDER, PARTS};
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(SCARLET_MASK_BANK, 1));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<>();
        BiPredicate<Player, NPC> caelynHome = (v, n) -> {
            Native950QHeartstealer q = module();
            if (q == null || !q.valid(v)) return false;
            int s = q.stage(v);
            return s == 0 || s == STARTED || (s >= COMPLETE && !q.flag(v, LAMP_CLAIMED));
        };
        BiPredicate<Player, NPC> annetteHome = (v, n) -> {
            Native950QHeartstealer q = module();
            return q != null && q.valid(v) && q.stage(v) == 0;
        };
        BiPredicate<Player, NPC> caelynGala = (v, n) -> {
            Native950QHeartstealer q = module();
            return q != null && q.valid(v) && q.stage(v) == STARTED && q.prepDone(v) && !q.flag(v, ENTERED);
        };
        BiPredicate<Player, NPC> galaCast = (v, n) -> {
            Native950QHeartstealer q = module();
            return q != null && q.valid(v) && q.stage(v) == STARTED && q.flag(v, ENTERED) && !q.flag(v, RUBY);
        };
        rows.add(Native950QuestSpawns.at(CAELYN, CAELYN_TILE.getX(), CAELYN_TILE.getY(), 1).shownTo(caelynHome));
        rows.add(Native950QuestSpawns.at(ANNETTE, CAELYN_TILE.getX() + 1, CAELYN_TILE.getY(), 1).shownTo(annetteHome));
        rows.add(Native950QuestSpawns.at(CAELYN_GALA, MUSEUM_OUTSIDE.getX(), MUSEUM_OUTSIDE.getY(), 0).shownTo(caelynGala));
        rows.add(Native950QuestSpawns.at(DWARF, GALA_UPPER.getX(), GALA_UPPER.getY(), 1).shownTo(galaCast));
        rows.add(Native950QuestSpawns.at(BARTENDER, GALA_HUB.getX() - 3, GALA_HUB.getY() - 2, 0).shownTo(galaCast));
        rows.add(Native950QuestSpawns.at(ATTENDEE, 3788, 9088, 0).shownTo(galaCast));
        rows.add(Native950QuestSpawns.at(MASKED, 3788, 9092, 0).shownTo(galaCast));
        rows.add(Native950QuestSpawns.at(MORDAUT, 3788, 9096, 0).shownTo(galaCast));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QHeartstealerTalk talk = new Native950QHeartstealerTalk(this);
    final Native950QHeartstealerWorld world = new Native950QHeartstealerWorld(this);

    Native950QHeartstealer() { super(KEY, DEFINITION, "Heartstealer"); }

    static Native950QHeartstealer module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QHeartstealer ? (Native950QHeartstealer) m : null;
    }

    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }

    static int bombProg(int f) { return (f & BOMB_MASK) >>> BOMB_SHIFT; }
    static int withBombProg(int f, int n) { return (f & ~BOMB_MASK) | ((n & 0xF) << BOMB_SHIFT); }

    boolean flag(Player p, int mask) { return valid(p) && (questFlags(p) & mask) != 0; }

    boolean setFlags(Player p, int next) {
        if (!valid(p) || !legalRow(stage(p), next)) return false;
        set(p, stage(p), next);
        refreshGuide(p);
        return true;
    }

    void addFlag(Player p, int bit) {
        if (!valid(p) || flag(p, bit)) return;
        setFlags(p, questFlags(p) | bit);
    }

    boolean prepDone(Player p) { return flag(p, MASKS) && flag(p, BOMBS) && flag(p, PLANS); }
    boolean tokensDone(Player p) {
        return flag(p, TOK_BAR) && flag(p, TOK_PICK) && flag(p, TOK_DANCE) && flag(p, TOK_MORD);
    }
    boolean leversDone(Player p) { return flag(p, LEV_N) && flag(p, LEV_E) && flag(p, LEV_W); }

    static boolean opt(NPC n, int option, String label) {
        if (n == null) return false;
        String got = n.getNative950MenuOption(option);
        return got != null && got.equalsIgnoreCase(label);
    }

    static boolean talkTo(NPC n, int option) { return opt(n, option, "Talk to"); }

    static boolean backpack(Player p, int id) {
        if (p == null) return false;
        for (Item i : p.getInventory().getItems().getItems())
            if (i != null && i.getId() == id && i.getAmount() > 0) return true;
        return false;
    }

    boolean wearingScarlet(Player p) {
        if (backpack(p, SCARLET_MASK)) return true;
        for (Item i : p.getEquipment().getItems().getItems())
            if (i != null && i.getId() == SCARLET_MASK) return true;
        return false;
    }

    static boolean caelynHome(NPC n) {
        return n != null && (n.getId() == CAELYN || n.getId() == CAELYN + 1) && n.getPlane() == 1
                && n.withinDistance(CAELYN_TILE, 10);
    }

    static boolean annetteHome(NPC n) {
        return n != null && (n.getId() == ANNETTE || n.getId() == ANNETTE + 1) && n.getPlane() == 1
                && n.withinDistance(CAELYN_TILE, 10);
    }

    static boolean caelynGala(NPC n) {
        return n != null && n.getId() >= CAELYN_GALA && n.getId() <= CAELYN_GALA + 2 && n.getPlane() == 0
                && n.withinDistance(MUSEUM_OUTSIDE, 12);
    }

    static boolean thessalia(NPC n) {
        return n != null && n.getId() == THESSALIA && n.getPlane() == 0 && n.withinDistance(THESSALIA_TILE, 12);
    }

    static boolean curator(NPC n) {
        return n != null && n.getId() == CURATOR && n.getPlane() == 0 && n.withinDistance(CURATOR_TILE, 12);
    }

    static boolean dwarf(NPC n) {
        return n != null && n.getId() == DWARF && n.withinDistance(GALA_UPPER, 12);
    }

    static boolean inGalaInstance(NPC n) {
        return n != null && n.getPlane() == 0 && n.withinDistance(GALA_HUB, 20);
    }

    static boolean bartender(NPC n) {
        return n != null && n.getId() == BARTENDER && inGalaInstance(n);
    }

    static boolean attendee(NPC n) {
        return n != null && n.getId() >= ATTENDEE && n.getId() <= ATTENDEE + 5 && inGalaInstance(n);
    }

    static boolean masked(NPC n) {
        return n != null && n.getId() == MASKED && inGalaInstance(n);
    }

    static boolean mordaut(NPC n) {
        return n != null && n.getId() == MORDAUT && inGalaInstance(n);
    }

    @Override protected boolean legal(int stage, int flags) {
        if ((flags & ~FLAG_ALLOW & ~Native950QuestRewards.DELIVERED) != 0) return false;
        if (bombProg(flags) > 10) return false;
        if (stage == 0) return flags == 0;
        if (stage == STARTED) return true;
        if (stage == COMPLETE) return (flags & ~FLAG_ALLOW & ~Native950QuestRewards.DELIVERED) == 0;
        return false;
    }

    @Override public int[] completedState() {
        return new int[]{COMPLETE, FLAG_ALLOW | Native950QuestRewards.DELIVERED};
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Collections.singletonList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<>();
        if (!prepDone(p)) {
            lines.add(strike(flag(p, MASKS), "Buy masquerade masks from Thessalia in Varrock."));
            lines.add(strike(flag(p, BOMBS), "Make smoke bombs in Caelyn's workshop."));
            lines.add(strike(flag(p, PLANS), "Sketch and steal the museum gala plans."));
            lines.add("Return to Caelyn when all three tasks are done.");
            return lines;
        }
        if (!flag(p, ENTERED)) {
            lines.add("Meet Caelyn outside the Varrock Museum wearing your scarlet mask.");
            return lines;
        }
        if (!flag(p, DISTRACT)) {
            lines.add("Infiltrate the gala and collect four tokens for the drunken dwarf.");
            return lines;
        }
        if (!flag(p, RUBY)) {
            lines.add("Pull the basement levers and steal the Heart of Gielinor from the display case.");
            return lines;
        }
        lines.add("Talk to Caelyn to finish the quest.");
        return lines;
    }

    private static String strike(boolean done, String text) {
        return done ? "<str>" + text + "</str>" : text;
    }

    @Override protected String owedLine(Player p) {
        return "Make room in your backpack, then collect your reward from Caelyn.";
    }

    @Override public WorldTile devTile() { return new WorldTile(CAELYN_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }
    @Override public int populateRegion(int region) { return Native950QHeartstealerWorld.ensure(region) + Native950QuestSpawns.ensure(this, region); }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Heartstealer state var changed");
        if (q.members || q.points != 1 || q.pointRequirement != 0 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("Heartstealer requirements changed");
        if (!"Talk to Caelyn on the first floor of the house north of Edgeville bank.".equals(q.text(7814)))
            throw new IllegalStateException("Heartstealer start text changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 7)
            throw new IllegalStateException("Varbit 48946 layout changed");
        npc(CAELYN, "Caelyn Kadaan", "Talk to");
        npc(ANNETTE, "Annette Kadaan", "Talk to");
        npc(THESSALIA, "Thessalia", "Talk to");
        npc(CURATOR, "Curator Haig Halen", "Pickpocket", 3);
        npc(DWARF, "Drunken Dwarf", "Talk to");
        npc(BARTENDER, "Bartender", "Talk to");
        npc(ATTENDEE, "Attendee", "Pickpocket", 3);
        npc(MASKED, "Masked woman", "Talk to");
        npc(MORDAUT, "Mr Mordaut", "Talk to");
        pinItem(MASKS_ITEM, "Masquerade masks");
        pinItem(SCARLET_MASK, "Scarlet Thief's mask");
        pinItem(SCARLET_MASK_BANK, "Scarlet Thief's mask");
        pinItem(PAPER, "Paper and crayons");
        pinItem(PLANS_ITEM, "Crudely drawn gala plans");
        pinItem(BOMBS_ITEM, "Smoke bombs");
        pinItem(LAMP, "Thieving XP lamp");
        ItemDefinitions lamp = ItemDefinitions.getItemDefinitions(LAMP);
        if (lamp.getCSOpcode(58) != 25000 || lamp.getCSOpcode(4242) != Skills.THIEVING)
            throw new IllegalStateException("Thieving XP lamp params changed");
        pinObject(WORKBENCH_A, "Workbench", "Bash with hammer");
        pinObject(PARTS_A, "Crate of parts", "Adjust mechanisms");
        pinObject(FISH_A, "Barrel of fish", "Add putrid odour");
        pinObject(POWDER_A, "Barrel of powder", "Stuff with powder");
        pinObject(DISPLAY_TAKE, "Display Case", "Take");
        pinObject(LEVER_N, "Lever", "Pull");
        pinObject(CHEESE_CRATE, "Crate", "Search");
    }

    private static void npc(int id, String name, String opt) { npc(id, name, opt, 1); }

    private static void npc(int id, String name, String opt, int slot) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("NPC " + id + " name: " + d.getName());
        boolean found = false;
        if (d.menuOptions != null && slot >= 1 && slot <= d.menuOptions.length)
            if (opt.equals(d.menuOptions[slot - 1])) found = true;
        if (!found) throw new IllegalStateException("NPC " + id + " missing " + opt);
    }

    private static void pinItem(int id, String name) {
        if (!name.equalsIgnoreCase(ItemDefinitions.getItemDefinitions(id).getName()))
            throw new IllegalStateException("Item " + id + " name changed");
    }

    private static void pinObject(int id, String name, String opt) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name)) throw new IllegalStateException("Object " + id + " name: " + d.name);
        boolean found = false;
        if (d.options != null) for (String o : d.options) if (opt.equals(o)) found = true;
        if (!found) throw new IllegalStateException("Object " + id + " missing " + opt);
    }

    @Override public int[] npcIds() {
        return new int[]{CAELYN, CAELYN + 1, ANNETTE, ANNETTE + 1, THESSALIA, CURATOR,
                CAELYN_GALA, CAELYN_GALA + 1, CAELYN_GALA + 2, MASKED, DWARF, MORDAUT, BARTENDER,
                ATTENDEE, ATTENDEE + 1, ATTENDEE + 2, ATTENDEE + 3, ATTENDEE + 4, ATTENDEE + 5};
    }

    @Override public int[] itemIds() {
        return new int[]{MASKS_ITEM, SCARLET_MASK, SCARLET_MASK_BANK, PAPER, PLANS_ITEM, BOMBS_UNFIN, BOMBS_ITEM, LAMP};
    }

    @Override public int[] objectIds() {
        return new int[]{WORKBENCH, PARTS, FISH, POWDER, WORKBENCH_A, PARTS_A, FISH_A, POWDER_A,
                DISPLAY_OPEN, DISPLAY_TAKE, DISPLAY_EMPTY, LEVER_N, LEVER_E, LEVER_W, HIDE, CHEESE_CRATE,
                GALA_STAIRS_DOWN, GALA_STAIRS_UP};
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null) return false;
        if (option == 3 && curator(n) && opt(n, 3, "Pickpocket"))
            return stage(p) == STARTED && flag(p, PAPER) && !flag(p, PLANS);
        if (!talkTo(n, option)) return false;
        if (caelynHome(n)) return stage(p) == 0 || stage(p) == STARTED || stage(p) >= COMPLETE;
        if (annetteHome(n)) return stage(p) == 0 || (stage(p) == STARTED && flag(p, RUBY));
        if (thessalia(n)) return stage(p) == STARTED && !flag(p, MASKS);
        if (caelynGala(n)) return stage(p) == STARTED && prepDone(p);
        if (dwarf(n)) return stage(p) == STARTED && flag(p, ENTERED);
        if (attendee(n)) return stage(p) == STARTED && flag(p, ENTERED);
        if (bartender(n) || masked(n) || mordaut(n)) return stage(p) == STARTED && flag(p, ENTERED);
        return false;
    }

    @Override public String topic(Player p, NPC n) {
        if (caelynHome(n)) {
            if (stage(p) == STARTED) return null;
            if (stage(p) >= COMPLETE && !flag(p, LAMP_CLAIMED)) return "Do you have a reward for me?";
            return "Can you tell me about the Heartstealer job?";
        }
        if (annetteHome(n) && stage(p) == 0) return "Can you tell me about the Heartstealer job?";
        if (annetteHome(n) && stage(p) == STARTED && flag(p, RUBY)) return "I've got the Heart of Gielinor.";
        if (thessalia(n) && stage(p) == STARTED && !flag(p, MASKS)) return null;
        if (caelynGala(n) && stage(p) == STARTED && prepDone(p) && !flag(p, ENTERED)) return null;
        if (dwarf(n) && stage(p) == STARTED && flag(p, ENTERED) && tokensDone(p) && !flag(p, DISTRACT)) return null;
        if (masked(n) && stage(p) == STARTED && flag(p, ENTERED) && !flag(p, TOK_DANCE)) return null;
        if (mordaut(n) && stage(p) == STARTED && flag(p, ENTERED) && flag(p, CHEESE) && !flag(p, TOK_MORD)) return null;
        if (attendee(n) && stage(p) == STARTED && flag(p, ENTERED) && flag(p, TOK_BAR) && !flag(p, TOK_PICK))
            return "Steal a dance token.";
        return null;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        if (option == 3 && curator(n)) { talk.pickCurator(p, n); return; }
        Native950FaceLock.lock(p, n);
        if (caelynHome(n)) talk.caelyn(p, n);
        else if (annetteHome(n)) talk.annette(p, n);
        else if (thessalia(n)) talk.thessalia(p, n);
        else if (caelynGala(n)) talk.caelynGala(p, n);
        else if (dwarf(n)) talk.dwarf(p, n);
        else if (bartender(n)) talk.bartender(p, n);
        else if (attendee(n)) {
            if (flag(p, TOK_BAR) && !flag(p, TOK_PICK)) talk.pickAttendee(p, n);
            else p.sendMessage("You cannot get anything useful from this guest yet.");
        }
        else if (masked(n)) talk.masked(p, n);
        else if (mordaut(n)) talk.mordaut(p, n);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        return world.acceptsObject(p, o, option);
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        if (!Native950QuestReach.beside(p, o) && !instanceNear(p, o)) return;
        verifyCacheBindings();
        world.useObject(p, o, option);
    }

    private static boolean instanceNear(Player p, WorldObject o) {
        if (o == null || p == null) return false;
        int id = o.getId();
        if (id != LEVER_N && id != LEVER_E && id != LEVER_W && id != DISPLAY_OPEN && id != DISPLAY_TAKE && id != HIDE
                && id != CHEESE_CRATE && id != GALA_STAIRS_UP && id != GALA_STAIRS_DOWN) return false;
        return p.getPlane() == o.getPlane() && p.withinDistance(o, 5);
    }

    boolean giveMasks(Player p) {
        if (!at(p, STARTED) || flag(p, MASKS)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(MASKS_ITEM, 1)}, () -> word(p),
                () -> at(p, STARTED) && !flag(p, MASKS) && p.getInventory().getFreeSlots() > 0,
                () -> addFlag(p, MASKS));
    }

    boolean handMasks(Player p) {
        if (!at(p, STARTED) || !flag(p, MASKS) || flag(p, PLANS)) return false;
        if (!backpack(p, MASKS_ITEM) && !Native950QuestExchange.owns(p, MASKS_ITEM)) return false;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(MASKS_ITEM, 1)}, new Item[0], () -> word(p),
                () -> at(p, STARTED) && flag(p, MASKS), () -> { });
    }

    boolean givePaper(Player p) {
        if (!at(p, STARTED) || flag(p, PLANS) || Native950QuestExchange.owns(p, PAPER)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(PAPER, 1)}, () -> word(p),
                () -> at(p, STARTED) && !flag(p, PLANS) && p.getInventory().getFreeSlots() > 0, () -> { });
    }

    boolean givePlans(Player p) {
        if (!at(p, STARTED) || flag(p, PLANS) || !Native950QuestExchange.owns(p, PLANS_ITEM)) return false;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(PAPER, 1), new Item(PLANS_ITEM, 1)}, new Item[0],
                () -> word(p), () -> at(p, STARTED) && !flag(p, PLANS), () -> addFlag(p, PLANS));
    }

    boolean giveScarletMask(Player p) {
        if (!at(p, STARTED) || !prepDone(p) || flag(p, HEIST)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SCARLET_MASK, 1)}, () -> word(p),
                () -> at(p, STARTED) && prepDone(p) && p.getInventory().getFreeSlots() > 0,
                () -> addFlag(p, HEIST));
    }

    boolean stealPlans(Player p) {
        if (!at(p, STARTED) || flag(p, PLANS) || !Native950QuestExchange.owns(p, PAPER)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(PLANS_ITEM, 1)}, () -> word(p),
                () -> at(p, STARTED) && !flag(p, PLANS) && p.getInventory().getFreeSlots() > 0, () -> { });
    }

    boolean finishBombs(Player p) {
        if (!at(p, STARTED) || flag(p, BOMBS)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(BOMBS_ITEM, 1)}, () -> word(p),
                () -> at(p, STARTED) && !flag(p, BOMBS) && p.getInventory().getFreeSlots() > 0,
                () -> addFlag(p, BOMBS));
    }

    void bombStep(Player p, int kind) {
        if (!at(p, STARTED) || flag(p, BOMBS)) return;
        int prog = bombProg(questFlags(p));
        if (prog >= BOMB_SEQ.length) return;
        if (BOMB_SEQ[prog] != kind) {
            p.sendMessage("The mixture explodes in a puff of smoke! Caelyn sighs - start again.");
            setFlags(p, withBombProg(questFlags(p), 0));
            return;
        }
        int next = prog + 1;
        setFlags(p, withBombProg(questFlags(p), next));
        p.sendMessage("You work on the smoke bombs (" + next + "/" + BOMB_SEQ.length + ").");
        if (next >= BOMB_SEQ.length) {
            if (!finishBombs(p)) p.sendMessage("You need backpack space for the smoke bombs.");
            else p.sendMessage("You finish the smoke bombs.");
        }
    }

    void enterGala(Player p) {
        if (!at(p, STARTED) || !flag(p, HEIST) || flag(p, ENTERED) || !wearingScarlet(p)) return;
        addFlag(p, ENTERED);
        p.setNextWorldTile(GALA_HUB);
        Native950QuestHooks.populateRegion(GALA_HUB.getRegionId());
        spawnGalaCast(p);
        p.sendMessage("You slip into the museum gala.");
        refreshGuide(p);
    }

    /** Gala hub tiles are often blocked for static spawns; place cast beside the player on entry. */
    private void spawnGalaCast(Player p) {
        WorldTile hub = new WorldTile(p.getX(), p.getY(), p.getPlane());
        placeGalaNpc(p, BARTENDER, hub.getX() - 1, hub.getY());
        placeGalaNpc(p, ATTENDEE, hub.getX() + 1, hub.getY());
        placeGalaNpc(p, MASKED, hub.getX(), hub.getY() + 1);
        placeGalaNpc(p, MORDAUT, hub.getX(), hub.getY() - 1);
    }

    void placeGalaNpcPublic(Player viewer, int id, int x, int y) {
        placeGalaNpc(viewer, id, x, y);
    }

    private static void placeGalaNpc(Player viewer, int id, int x, int y) {
        int plane = viewer.getPlane();
        for (int r = 0; r <= 15; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    if (r > 0 && Math.abs(dx) != r && Math.abs(dy) != r) continue;
                    int tx = x + dx, ty = y + dy;
                    if (!World.isFloorFree(plane, tx, ty, 1)) continue;
                    WorldTile t = new WorldTile(tx, ty, plane);
                    boolean taken = false;
                    for (NPC n : World.getNPCs()) {
                        if (n == null || n.getPlane() != plane) continue;
                        if (n.getX() == tx && n.getY() == ty) { taken = true; break; }
                    }
                    if (taken) continue;
                    NPC n = NPC.createNative950Diagnostic(id, t);
                    Native950World.getInstance().addAuthoredNpc(n, null, 0);
                    return;
                }
            }
        }
    }

    void distractBasement(Player p) {
        if (!at(p, STARTED) || !tokensDone(p) || flag(p, DISTRACT)) return;
        addFlag(p, DISTRACT);
        p.setNextWorldTile(BASEMENT_HUB);
        p.sendMessage("The drunken dwarf staggers away; you slip toward the basement.");
        refreshGuide(p);
    }

    void finish(Player p) {
        if (!at(p, STARTED) || !flag(p, RUBY)) return;
        Native950QuestGuide.clear(p);
        Native950QuestRewards.complete(p, this, STARTED, questFlags(p) & ~Native950QuestRewards.DELIVERED, REWARD,
                () -> at(p, STARTED) && flag(p, RUBY));
    }

    void announceComplete(Player p) {
        if (p == null || stage(p) < COMPLETE) return;
        p.getDialogueManager().finishDialogue();
        Native950QuestRegistry.complete(p, KEY);
    }

    boolean claimLamp(Player p) {
        if (stage(p) < COMPLETE || flag(p, LAMP_CLAIMED)) return false;
        if (!p.isDonator()) {
            p.sendMessage("Only members may claim Caelyn's Thieving lamp.");
            return false;
        }
        if (p.getSkills().getLevel(Skills.THIEVING) < 20) {
            p.sendMessage("You need 20 Thieving to use Caelyn's lamp.");
            return false;
        }
        if (p.getInventory().getFreeSlots() < 1) {
            p.sendMessage("You need a free backpack space for the Thieving XP lamp.");
            return false;
        }
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(LAMP, 1)}, () -> word(p),
                () -> stage(p) >= COMPLETE && !flag(p, LAMP_CLAIMED),
                () -> addFlag(p, LAMP_CLAIMED));
    }

    @Override public void onLogin(Player p) {
        if (!valid(p)) return;
        if (stage(p) == STARTED) refreshGuide(p);
    }

    void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        if (stage(p) != STARTED) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, KEY, this::guideTarget);
    }

    Native950QuestGuide.Target guideTarget(Player p) {
        if (flag(p, RUBY))
            return Native950QuestGuide.Target.npc(CAELYN_TILE, "Talk to Caelyn to finish Heartstealer.", CAELYN)
                    .area(new WorldTile(3088, 3506, 1), 6, 6);
        if (flag(p, DISTRACT)) {
            if (!leversDone(p))
                return Native950QuestGuide.Target.object(BASEMENT_HUB, LEVER_N,
                        "Pull the three levers in the basement.").area(BASEMENT_HUB, 8, 8);
            if (!flag(p, RUBY))
                return Native950QuestGuide.Target.object(DISPLAY_TILE, DISPLAY_TAKE,
                        "Take the Heart of Gielinor from the display case.").area(BASEMENT_HUB, 8, 8);
        }
        if (flag(p, ENTERED) && !flag(p, DISTRACT)) {
            if (!tokensDone(p))
                return Native950QuestGuide.Target.npc(GALA_UPPER, "Collect four gala tokens for the drunken dwarf.", DWARF)
                        .area(GALA_HUB, 12, 12);
            return Native950QuestGuide.Target.npc(GALA_UPPER, "Talk to the drunken dwarf with all four tokens.", DWARF)
                    .area(GALA_UPPER, 6, 6);
        }
        if (prepDone(p) && !flag(p, ENTERED))
            return Native950QuestGuide.Target.npc(MUSEUM_OUTSIDE, "Meet Caelyn outside the Varrock Museum in your scarlet mask.", CAELYN_GALA)
                    .area(new WorldTile(3252, 3442, 0), 8, 8);
        if (!flag(p, MASKS))
            return Native950QuestGuide.Target.npc(THESSALIA_TILE, "Buy masquerade masks for Caelyn from Thessalia.", THESSALIA)
                    .area(new WorldTile(3201, 3414, 0), 8, 8);
        if (!flag(p, BOMBS))
            return Native950QuestGuide.Target.object(WORKBENCH_TILE, WORKBENCH,
                    "Make smoke bombs in Caelyn's workshop upstairs.").area(new WorldTile(3088, 3504, 1), 8, 8);
        if (!flag(p, PLANS)) {
            if (!Native950QuestExchange.owns(p, PAPER))
                return Native950QuestGuide.Target.npc(CAELYN_TILE, "Ask Caelyn for paper to sketch the gala plans.", CAELYN)
                        .area(new WorldTile(3088, 3506, 1), 6, 6);
            if (!Native950QuestExchange.owns(p, PLANS_ITEM))
                return Native950QuestGuide.Target.npc(CURATOR_TILE, "Pickpocket the museum curator for the gala plans.", CURATOR)
                        .area(new WorldTile(3254, 3444, 0), 8, 8);
            return Native950QuestGuide.Target.npc(CAELYN_TILE, "Return the gala plans to Caelyn.", CAELYN)
                    .area(new WorldTile(3088, 3506, 1), 6, 6);
        }
        return Native950QuestGuide.Target.npc(CAELYN_TILE, "Talk to Caelyn in Edgeville.", CAELYN)
                .area(new WorldTile(3088, 3506, 1), 6, 6);
    }
}
