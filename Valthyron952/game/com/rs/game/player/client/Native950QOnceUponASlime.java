package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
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
 * Once Upon a Slime (catalogue key 301, definition 455, varbit 45846 / varp 9163 bits 0-7).
 * RS3 wiki Quick guide and Transcript:Once_Upon_a_Slime, read 1 Nov 2026. Free, 1 quest point. No prerequisites.
 */
final class Native950QOnceUponASlime extends Native950QuestBase {
    static final int KEY = 301, DEFINITION = 455, QUEST_VARBIT = 45846, BASE_VARP = 9163;
    static final int STARTED = 5, COMPLETE = 75;

    static final int GIANT = 1 << 0, TOO_BIG = 1 << 1, EVA = 1 << 2, SHRUNK = 1 << 3;
    static final int HAT_GIVEN = 1 << 4, POKED = 1 << 5, HAS_BUCKET = 1 << 6, PURPLE = 1 << 7;
    static final int SLIMED = 1 << 8, OVERRIDE = 1 << 9;
    static final int FLAG_ALLOW = GIANT | TOO_BIG | EVA | SHRUNK | HAT_GIVEN | POKED | HAS_BUCKET | PURPLE | SLIMED | OVERRIDE;
    static final int DONE_FLAGS = TOO_BIG | EVA | SHRUNK | HAT_GIVEN | POKED | HAS_BUCKET | PURPLE | SLIMED;

    static final int PETER = 26799, KING = 26802, QUEEN = 26806, THESSALIA = 548, EVA_NPC = 26809;
    static final int GIANT_HAT = 49260, TOP_HAT = 49258, PINK_GOOP = 49261, PURPLE_BUCKET = 49257;
    static final int BUCKET = 1925, COOKING_LAMP = 49264, GLOOP_PET = 49255, KING_HAT_OVERRIDE = 49259;
    static final int MACHINE = 114795, CAULDRON = 2024;

    static final WorldTile PETER_TILE = t(2956, 3207, 0), KING_TILE = t(2956, 3219, 0);
    static final WorldTile QUEEN_TILE = t(2960, 3199, 0), THESSALIA_TILE = t(3204, 3417, 0);
    static final WorldTile EVA_TILE = t(3253, 3401, 0), MACHINE_TILE = t(3250, 3407, 0);
    static final WorldTile CAULDRON_TILE = t(2967, 3205, 0);

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(COOKING_LAMP, 1), new Item(GLOOP_PET, 1), new Item(BUCKET, 1));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<>();
        BiPredicate<Player, NPC> active = (v, n) -> {
            Native950QOnceUponASlime q = module();
            return q != null && q.valid(v) && q.stage(v) >= STARTED && q.stage(v) < COMPLETE;
        };
        BiPredicate<Player, NPC> peter = (v, n) -> {
            Native950QOnceUponASlime q = module();
            if (q == null || !q.valid(v)) return false;
            int s = q.stage(v);
            return s == 0 || s == STARTED || (s >= COMPLETE && !q.flag(v, OVERRIDE));
        };
        BiPredicate<Player, NPC> eva = (v, n) -> {
            Native950QOnceUponASlime q = module();
            if (q == null || !q.valid(v)) return false;
            if (q.stage(v) >= COMPLETE) return !q.flag(v, OVERRIDE);
            return q.stage(v) == STARTED;
        };
        rows.add(Native950QuestSpawns.at(PETER, PETER_TILE.getX(), PETER_TILE.getY(), 0).shownTo(peter));
        rows.add(Native950QuestSpawns.at(KING, KING_TILE.getX(), KING_TILE.getY(), 0).shownTo(active));
        rows.add(Native950QuestSpawns.at(QUEEN, QUEEN_TILE.getX(), QUEEN_TILE.getY(), 0).shownTo(active));
        rows.add(Native950QuestSpawns.at(EVA_NPC, EVA_TILE.getX(), EVA_TILE.getY(), 0).shownTo(eva));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QOnceUponASlimeTalk talk = new Native950QOnceUponASlimeTalk(this);

    Native950QOnceUponASlime() { super(KEY, DEFINITION, "Once Upon a Slime"); }

    static Native950QOnceUponASlime module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QOnceUponASlime ? (Native950QOnceUponASlime) m : null;
    }

    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }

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

    static boolean peter(NPC n) {
        return n != null && (n.getId() == PETER || n.getId() == PETER + 1) && n.getPlane() == 0
                && n.withinDistance(PETER_TILE, 10);
    }

    static boolean king(NPC n) {
        return n != null && n.getId() >= KING && n.getId() <= KING + 2 && n.getPlane() == 0
                && n.withinDistance(KING_TILE, 10);
    }

    static boolean queen(NPC n) {
        return n != null && n.getId() >= QUEEN && n.getId() <= QUEEN + 2 && n.getPlane() == 0
                && n.withinDistance(QUEEN_TILE, 10);
    }

    static boolean thessalia(NPC n) {
        return n != null && n.getId() == THESSALIA && n.getPlane() == 0 && n.withinDistance(THESSALIA_TILE, 12);
    }

    static boolean eva(NPC n) {
        return n != null && n.getId() == EVA_NPC && n.getPlane() == 0 && n.withinDistance(EVA_TILE, 12);
    }

    static boolean cauldron(WorldObject o) {
        return o != null && o.getId() == CAULDRON && o.getX() == CAULDRON_TILE.getX() && o.getY() == CAULDRON_TILE.getY()
                && o.getPlane() == CAULDRON_TILE.getPlane() && o.getType() == 11 && o.getRotation() == 1;
    }

    @Override protected boolean legal(int stage, int flags) {
        if ((flags & ~FLAG_ALLOW) != 0) return false;
        if (stage == 0) return flags == 0;
        if (stage == STARTED) {
            if (flagSet(flags, SHRUNK) && flagSet(flags, GIANT)) return false;
            return true;
        }
        if (stage == COMPLETE) {
            int extra = flags & ~DONE_FLAGS;
            return extra == 0 || extra == OVERRIDE;
        }
        return false;
    }

    private static boolean flagSet(int flags, int bit) { return (flags & bit) != 0; }

    @Override public int[] completedState() { return new int[]{COMPLETE, DONE_FLAGS | Native950QuestRewards.DELIVERED}; }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Collections.singletonList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<>();
        lines.add(strike(flagSet(flags, GIANT) || flagSet(flags, SHRUNK), "Get a top hat for Peter from Thessalia in Varrock."));
        lines.add(strike(flagSet(flags, SHRUNK), "Return the correctly sized hat to Peter."));
        lines.add(strike(flagSet(flags, HAT_GIVEN), "Help Peter impress the Queen Slime."));
        lines.add(strike(flagSet(flags, POKED), "Poke the Queen Slime for pink goop."));
        lines.add(strike(flagSet(flags, PURPLE), "Fill a bucket with purple goop from Hetty's cauldron."));
        lines.add(strike(flagSet(flags, SLIMED), "Use the purple goop on King Slime."));
        lines.add("Talk to Peter to finish the quest.");
        return lines;
    }

    private static String strike(boolean done, String text) {
        return done ? "<str>" + text + "</str>" : text;
    }

    @Override protected String owedLine(Player p) {
        return "Make room in your backpack, then collect your rewards from Peter.";
    }

    @Override public WorldTile devTile() { return new WorldTile(PETER_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }
    @Override public int populateRegion(int region) { return Native950QuestSpawns.ensure(this, region); }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Once Upon a Slime state var changed");
        if (q.members || q.points != 1 || q.pointRequirement != 0 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("Once Upon a Slime requirements changed");
        if (!"Talk to Peter in Rimmington.".equals(q.text(7814)))
            throw new IllegalStateException("Once Upon a Slime start text changed");
        if (!"2,500 Cooking XP lamp".equals(q.text(7818)) || !"Lil Miss Gloop Pet".equals(q.text(7823)))
            throw new IllegalStateException("Once Upon a Slime reward text changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 7)
            throw new IllegalStateException("Varbit 45846 layout changed");
        npc(PETER, "Peter", "Talk to");
        npc(KING, "King Slime", "Talk to");
        npc(QUEEN, "Queen Slime", "Poke");
        npc(THESSALIA, "Thessalia", "Talk to");
        npc(EVA_NPC, "Eva", "Talk to");
        pinItem(GIANT_HAT, "Giant top hat");
        pinItem(TOP_HAT, "Top hat");
        pinItem(PINK_GOOP, "Pink goop");
        pinItem(PURPLE_BUCKET, "Bucket of purple goop");
        pinItem(COOKING_LAMP, "Cooking XP lamp");
        pinItem(GLOOP_PET, "Lil miss gloop");
        pinItem(KING_HAT_OVERRIDE, "King Slime's Top Hat");
        ItemDefinitions lamp = ItemDefinitions.getItemDefinitions(COOKING_LAMP);
        if (lamp.getCSOpcode(58) != 25000 || lamp.getCSOpcode(4242) != Skills.COOKING)
            throw new IllegalStateException("Cooking XP lamp params changed");
        pinObject(MACHINE, "Shrinking Machine", "Shrink Something");
    }

    private static void npc(int id, String name, String opt) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("NPC " + id + " name: " + d.getName());
        boolean found = false;
        if (d.menuOptions != null) for (String o : d.menuOptions) if (opt.equals(o)) found = true;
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

    @Override public int[] npcIds() { return new int[]{PETER, PETER + 1, KING, KING + 1, KING + 2, QUEEN, QUEEN + 1, QUEEN + 2, THESSALIA, EVA_NPC}; }
    @Override public int[] itemIds() {
        return new int[]{GIANT_HAT, TOP_HAT, PINK_GOOP, PURPLE_BUCKET, BUCKET, COOKING_LAMP, GLOOP_PET, KING_HAT_OVERRIDE};
    }
    @Override public int[] objectIds() { return new int[]{MACHINE, CAULDRON}; }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null) return false;
        if (peter(n) && talkTo(n, option)) return stage(p) == 0 || stage(p) == STARTED || stage(p) >= COMPLETE;
        if (thessalia(n) && talkTo(n, option)) return stage(p) == STARTED;
        if (eva(n) && talkTo(n, option)) return stage(p) == STARTED || stage(p) >= COMPLETE;
        if (queen(n) && (opt(n, 1, "Poke") || talkTo(n, option))) return stage(p) == STARTED && flag(p, HAT_GIVEN) && !flag(p, POKED);
        if (king(n) && talkTo(n, option)) return stage(p) == STARTED;
        return false;
    }

    @Override public String topic(Player p, NPC n) {
        if (peter(n)) {
            if (stage(p) >= COMPLETE) return flag(p, OVERRIDE) ? "How is King Slime?" : "I've finished helping King Slime.";
            if (stage(p) == STARTED && flag(p, SLIMED)) return null;
            if (stage(p) == STARTED && flag(p, GIANT) && !flag(p, TOO_BIG)) return "Thessalia made this top hat for Peter.";
            if (stage(p) == STARTED && flag(p, SHRUNK) && backpack(p, TOP_HAT)) return "I have a top hat for you.";
            if (stage(p) == STARTED && flag(p, HAT_GIVEN) && !flag(p, HAS_BUCKET)) return "What should I do about the Queen?";
            if (stage(p) == STARTED && flag(p, POKED) && !flag(p, PURPLE)) return "I've got pink goop from the Queen.";
            return "Can you help me with King Slime?";
        }
        if (thessalia(n)) {
            if (flag(p, TOO_BIG) && !flag(p, EVA)) return "The hat you made is too big.";
            if (!flag(p, GIANT) && !flag(p, SHRUNK)) return "Ask about a top hat for Peter.";
            return "Ask about a top hat for Peter.";
        }
        if (eva(n) && stage(p) >= COMPLETE && !flag(p, OVERRIDE)) return null;
        if (eva(n) && stage(p) == STARTED && flag(p, TOO_BIG)) return "Peter needs a smaller hat.";
        return null;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        if (peter(n)) talk.peter(p, n);
        else if (thessalia(n)) talk.thessalia(p, n);
        else if (eva(n)) talk.eva(p, n);
        else if (queen(n) && opt(n, 1, "Poke")) talk.pokeQueen(p, n);
        else if (queen(n)) talk.queenTalk(p, n);
        else if (king(n)) talk.king(p, n);
    }

    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        if (!valid(p) || stage(p) != STARTED) return false;
        return king(n) && itemId == PURPLE_BUCKET && flag(p, HAT_GIVEN) && !flag(p, SLIMED);
    }

    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (!acceptsItemOnNpc(p, n, itemId) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        slimeKing(p);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null || stage(p) != STARTED) return false;
        if (o.getId() == MACHINE && o.matches(MACHINE_TILE) && optObject(o, option, "Shrink Something"))
            return flag(p, EVA) && flag(p, GIANT) && !flag(p, SHRUNK);
        return false;
    }

    private static boolean optObject(WorldObject o, int option, String label) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
        if (d.options == null || option < 1 || option > d.options.length) return false;
        String got = d.options[option - 1];
        return got != null && got.equalsIgnoreCase(label);
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        talk.shrinkMachine(p, o);
    }

    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (!valid(p) || o == null || stage(p) != STARTED) return false;
        return cauldron(o) && itemId == BUCKET
                && flag(p, HAS_BUCKET) && !flag(p, PURPLE);
    }

    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!acceptsItemOnObject(p, o, itemId) || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        fillCauldron(p);
    }

    boolean giveGiantHat(Player p) {
        if (!at(p, STARTED) || flag(p, GIANT) || flag(p, SHRUNK)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(GIANT_HAT, 1)}, () -> word(p),
                () -> at(p, STARTED) && !flag(p, GIANT) && p.getInventory().getFreeSlots() > 0,
                () -> addFlag(p, GIANT));
    }

    boolean noteTooBig(Player p) {
        if (!at(p, STARTED) || !flag(p, GIANT) || flag(p, TOO_BIG)) return false;
        return setFlags(p, questFlags(p) | TOO_BIG);
    }

    boolean allowEva(Player p) {
        if (!at(p, STARTED) || flag(p, EVA)) return false;
        addFlag(p, EVA);
        return true;
    }

    boolean shrinkHat(Player p) {
        if (!at(p, STARTED) || !flag(p, GIANT) || flag(p, SHRUNK)) return false;
        int next = (questFlags(p) | SHRUNK) & ~GIANT;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(GIANT_HAT, 1)}, new Item[]{new Item(TOP_HAT, 1)},
                () -> word(p),
                () -> at(p, STARTED) && flag(p, GIANT) && p.getInventory().getFreeSlots() >= 0,
                () -> setFlags(p, next));
    }

    boolean handHat(Player p) {
        if (!at(p, STARTED) || !flag(p, SHRUNK) || flag(p, HAT_GIVEN) || !backpack(p, TOP_HAT)) return false;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(TOP_HAT, 1)}, new Item[0], () -> word(p),
                () -> at(p, STARTED) && backpack(p, TOP_HAT) && !flag(p, HAT_GIVEN),
                () -> addFlag(p, HAT_GIVEN));
    }

    boolean pokeQueen(Player p) {
        if (!at(p, STARTED) || !flag(p, HAT_GIVEN) || flag(p, POKED)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(PINK_GOOP, 1)}, () -> word(p),
                () -> at(p, STARTED) && flag(p, HAT_GIVEN) && p.getInventory().getFreeSlots() > 0,
                () -> addFlag(p, POKED));
    }

    boolean giveEmptyBucket(Player p) {
        if (!at(p, STARTED) || !flag(p, POKED) || flag(p, HAS_BUCKET) || backpack(p, BUCKET)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(BUCKET, 1)}, () -> word(p),
                () -> at(p, STARTED) && flag(p, POKED) && p.getInventory().getFreeSlots() > 0,
                () -> addFlag(p, HAS_BUCKET));
    }

    boolean fillCauldron(Player p) {
        if (!at(p, STARTED) || !flag(p, HAS_BUCKET) || flag(p, PURPLE) || !backpack(p, BUCKET)) return false;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(BUCKET, 1)}, new Item[]{new Item(PURPLE_BUCKET, 1)},
                () -> word(p),
                () -> at(p, STARTED) && backpack(p, BUCKET),
                () -> addFlag(p, PURPLE));
    }

    boolean slimeKing(Player p) {
        if (!at(p, STARTED) || !flag(p, PURPLE) || flag(p, SLIMED) || !backpack(p, PURPLE_BUCKET)) return false;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(PURPLE_BUCKET, 1)}, new Item[0], () -> word(p),
                () -> at(p, STARTED) && backpack(p, PURPLE_BUCKET),
                () -> addFlag(p, SLIMED));
    }

    void finish(Player p) {
        if (!at(p, STARTED) || !flag(p, SLIMED)) return;
        Native950QuestGuide.clear(p);
        Native950QuestRewards.complete(p, this, STARTED, questFlags(p) & ~Native950QuestRewards.DELIVERED, REWARD,
                () -> at(p, STARTED) && flag(p, SLIMED));
    }

    boolean claimOverride(Player p) {
        if (stage(p) < COMPLETE || flag(p, OVERRIDE)) return false;
        if (p.getInventory().getFreeSlots() < 1) {
            p.sendMessage("You need a free backpack space for King Slime's top hat.");
            return false;
        }
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(KING_HAT_OVERRIDE, 1)}, () -> word(p),
                () -> stage(p) >= COMPLETE && !flag(p, OVERRIDE),
                () -> addFlag(p, OVERRIDE));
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
        if (flag(p, SLIMED))
            return Native950QuestGuide.Target.npc(PETER_TILE, "Talk to Peter to finish the quest.", PETER)
                    .area(new WorldTile(2953, 3204, 0), 8, 8);
        if (flag(p, PURPLE))
            return Native950QuestGuide.Target.npc(KING_TILE, "Use the bucket of purple goop on King Slime.", KING)
                    .area(new WorldTile(2953, 3216, 0), 8, 8);
        if (flag(p, HAS_BUCKET))
            return Native950QuestGuide.Target.object(CAULDRON_TILE, CAULDRON,
                    "Use your bucket on Hetty's cauldron in Rimmington.")
                    .area(new WorldTile(2964, 3202, 0), 6, 6);
        if (flag(p, POKED))
            return Native950QuestGuide.Target.npc(PETER_TILE, "Talk to Peter for an empty bucket.", PETER)
                    .area(new WorldTile(2953, 3204, 0), 8, 8);
        if (flag(p, HAT_GIVEN))
            return Native950QuestGuide.Target.npc(QUEEN_TILE, "Poke the Queen Slime for pink goop.", QUEEN)
                    .area(new WorldTile(2957, 3196, 0), 8, 8);
        if (flag(p, SHRUNK) && backpack(p, TOP_HAT))
            return Native950QuestGuide.Target.npc(PETER_TILE, "Give Peter the top hat.", PETER)
                    .area(new WorldTile(2953, 3204, 0), 8, 8);
        if (flag(p, EVA) && flag(p, GIANT))
            return Native950QuestGuide.Target.object(MACHINE_TILE, MACHINE,
                    "Shrink the giant top hat on Eva's shrinking machine (spell SHRINK).")
                    .area(new WorldTile(3247, 3404, 0), 8, 8);
        if (flag(p, TOO_BIG))
            return Native950QuestGuide.Target.npc(EVA_TILE, "Talk to Eva about shrinking the hat.", EVA)
                    .area(new WorldTile(3250, 3398, 0), 8, 8);
        if (flag(p, GIANT))
            return Native950QuestGuide.Target.npc(PETER_TILE, "Show Peter the giant top hat.", PETER)
                    .area(new WorldTile(2953, 3204, 0), 8, 8);
        if (!flag(p, GIANT))
            return Native950QuestGuide.Target.npc(THESSALIA_TILE, "Ask Thessalia for a top hat for Peter.", THESSALIA)
                    .area(new WorldTile(3201, 3414, 0), 8, 8);
        return Native950QuestGuide.Target.npc(PETER_TILE, "Talk to Peter in Rimmington.", PETER)
                .area(new WorldTile(2953, 3204, 0), 8, 8);
    }
}
