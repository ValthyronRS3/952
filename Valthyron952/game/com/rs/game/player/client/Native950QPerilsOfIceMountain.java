package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Perils of Ice Mountain (catalogue key 136, definition 328, varbit 11095: started 10, completed 150). RS3 wiki
 * Quick guide and Transcript, read 29 Oct 2026.
 */
final class Native950QPerilsOfIceMountain extends Native950QuestBase {
    static final int KEY = 136, DEFINITION = 328, QUEST_VARBIT = 11095;
    static final int STARTED = 10, CRATE = 20, LETTER = 30, ROSES = 40, GNOME = 50, CATCH = 60, ORACLE_STAGE = 70,
            REBUILD = 80, CONFRONT = 90, NURMOF_STAGE = 100, BORDISS_STAGE = 110, PLANS = 120, COMPLETE = 150;

    static final int COMPOSTED = 1, BUSH_SHIFT = 4, BUSH_MASK = 0x70, KEY_STOLEN = 8, ICE_SHIFT = 1, ICE_MASK = 0xe;

    static final int WRECKED_TENT_VARBIT = 11101, ORACLE_TENT_VARBIT = 11103, POWER_VISUAL_CONFIG = 4684;

    static final int LAKKI = 7722, DRORKAR = 7723, BORDISS = 7724, ALTHRIC = 2588, ARBLENAP = 7725, ORACLE = 746, NURMOF = 594, BABY_ICEFIEND = 7713;

    static final int CRATE_ITEM = 13228, LETTER_ITEM = 13229, NET = 13230, BABY_ITEM = 13231, TENT = 13232, PLANS_ITEM = 13233,
            DWARVEN_KEY = 13234, KNOWLEDGE = 41216, COMPOST = 6032, SUPERCOMPOST = 6034, PLANK = 960, PLANK_OAK = 8778, PLANK_TEAK = 8780, PLANK_MAHOG = 8782, HAMMER = 2347;

    static final int[] BUSH_IDS = {31024, 31025, 31022, 31023, 31018, 31020, 31021, 31019};
    static final WorldTile[] BUSH_TILES = {
            new WorldTile(2977, 3417, 0), new WorldTile(2979, 3414, 0), new WorldTile(2982, 3420, 0), new WorldTile(2984, 3417, 0),
            new WorldTile(2986, 3427, 0), new WorldTile(2987, 3422, 0), new WorldTile(2990, 3422, 0), new WorldTile(2991, 3426, 0)};

    static final int DYING_ROSES = 30804, HEALTHY_ROSES = 30806, CHEST = 30963;
    static final WorldTile ROSES_TILE = new WorldTile(3046, 3506, 0), CHEST_TILE = new WorldTile(3032, 9849, 0),
            WRECKED_TENT_MULTI = new WorldTile(3024, 3500, 0), TENT_SITE_MULTI = new WorldTile(3014, 3503, 0),
            LAKKI_TILE = new WorldTile(2995, 3445, 0), DRORKAR_TILE = new WorldTile(2996, 3450, 0),
            BORDISS_TILE = new WorldTile(3049, 3505, 0), ALTHRIC_TILE = new WorldTile(3047, 3503, 0),
            ARBLENAP_TILE = new WorldTile(3008, 3502, 0), ORACLE_TILE = new WorldTile(3013, 3501, 0), NURMOF_TILE = new WorldTile(2996, 9844, 0);

    static final int WRECKED_TENT = 31014, TENT_REMAINS = 31015, TENT_STANDING = 31016, WRECKED_MULTI = 31031, TENT_MULTI = 31032;

    static final int LAMP_XP = 500;
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(KNOWLEDGE, 1));

    static final int[][] ICEFIEND_TILES = {
            {3010, 3492, 0}, {3013, 3495, 0}, {3015, 3490, 0}, {3017, 3497, 0}, {3012, 3498, 0}, {3009, 3494, 0}};

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<>();
        rows.add(Native950QuestSpawns.at(LAKKI, LAKKI_TILE.getX(), LAKKI_TILE.getY(), 0));
        rows.add(Native950QuestSpawns.at(ARBLENAP, ARBLENAP_TILE.getX(), ARBLENAP_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= GNOME && module().stage(v) < COMPLETE));
        for (int[] t : ICEFIEND_TILES)
            rows.add(Native950QuestSpawns.at(BABY_ICEFIEND, t[0], t[1], t[2])
                    .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) == CATCH));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QPerilsOfIceMountainDialogue talk = new Native950QPerilsOfIceMountainDialogue(this);

    Native950QPerilsOfIceMountain() { super(KEY, DEFINITION, "Perils of Ice Mountain"); }

    static Native950QPerilsOfIceMountain module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QPerilsOfIceMountain ? (Native950QPerilsOfIceMountain) m : null;
    }

    static int bushIndex(int flags) { return (flags & BUSH_MASK) >>> BUSH_SHIFT; }
    static int iceDelivered(int flags) { return (flags & ICE_MASK) >>> ICE_SHIFT; }
    static int withIce(int flags, int count) { return (flags & ~ICE_MASK) | ((count & 7) << ICE_SHIFT); }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0 || stage >= COMPLETE) return flags == 0 || (stage >= COMPLETE && (flags & ~Native950QuestRewards.DELIVERED) == 0);
        if (stage == STARTED) return (flags & ~BUSH_MASK) == 0 && bushIndex(flags) >= 0 && bushIndex(flags) < BUSH_IDS.length;
        if (stage == ROSES) return flags == 0 || flags == COMPOSTED;
        if (stage == CATCH) return (flags & ~ICE_MASK) == 0 && iceDelivered(flags) <= 4;
        if (stage >= LETTER && stage <= PLANS) return flags == 0 || flags == KEY_STOLEN;
        return flags == 0;
    }

    @Override public boolean start(Player p) {
        if (!Native950QuestReach.ready(p) || stage(p) != 0 || !valid(p) || !Native950QuestRequirements.met(p, Native950QuestRequirements.definition(KEY))) return false;
        verifyCacheBindings();
        set(p, STARTED, ThreadLocalRandom.current().nextInt(BUSH_IDS.length) << BUSH_SHIFT);
        return true;
    }

    @Override protected void extraVars(Player p) {
        int s = publishedStage(p);
        boolean oraclePhase = s >= ORACLE_STAGE && s < COMPLETE;
        writeBit(p, WRECKED_TENT_VARBIT, oraclePhase && s < REBUILD && !Native950QuestExchange.owns(p, TENT) ? 1 : 0);
        int tent;
        if (s < ORACLE_STAGE) tent = 0;
        else if (s < REBUILD) tent = 1;
        else tent = 2;
        writeBit(p, ORACLE_TENT_VARBIT, tent);
    }

    void onQuestComplete(Player p) {
        if (p != null && p.getPackets() != null) p.getPackets().sendConfigByFile(POWER_VISUAL_CONFIG, COMPLETE);
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814), q.text(7815));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<>();
        switch (stage) {
            case STARTED:
                lines.add("Lakki lost a crate on the road west of Ice Mountain. I should search the bushes along the road.");
                break;
            case CRATE:
                lines.add("I should deliver the crate to Drorkar at the power station by the mine.");
                break;
            case LETTER:
                lines.add("Drorkar wants me to deliver his letter to Brother Bordiss at the Monastery north-east of the power station.");
                if (!hasKey(p)) lines.add("Drorkar might have Brother Bordiss's key (Thieving 5, Pickpocket).");
                break;
            case ROSES:
                lines.add("Brother Althric's red roses are dying in the heat. Compost and water them.");
                break;
            case GNOME:
                lines.add("Professor Arblenap ran off toward Ice Mountain. I should find him.");
                break;
            case CATCH:
                lines.add("Catch four baby icefiends with the icefiend net equipped and give them to Professor Arblenap.");
                lines.add("Delivered: " + iceDelivered(flags) + "/4.");
                break;
            case ORACLE_STAGE:
                lines.add("Talk to the Oracle about her wrecked tent, then take and repair it.");
                break;
            case REBUILD:
                lines.add("Talk to the Oracle about her vision of the future.");
                break;
            case CONFRONT:
                lines.add("Tell Drorkar the power station must shut down.");
                break;
            case NURMOF_STAGE:
                lines.add("Talk to Nurmof in the Dwarven Mine about shutting down the power station.");
                break;
            case BORDISS_STAGE:
                lines.add("Talk to Brother Bordiss about Bordiss's alternative power station plans.");
                if (!hasKey(p)) lines.add("Pickpocket Drorkar for the dwarven key if I still need it.");
                break;
            case PLANS:
                lines.add("Open Bordiss's chest in the Dwarven Mine with the dwarven key and show the plans to Nurmof.");
                break;
            default:
                break;
        }
        return lines;
    }

    @Override protected String owedLine(Player p) { return "Make room in your backpack, then rub the Knowledge of Ice Mountain lamp for your reward."; }

    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(2995, 3445, 0); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    // ================================================================= verify
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Perils state var changed");
        if (q.skills.size() != 4) throw new IllegalStateException("Perils skill requirements changed");
        for (int[] row : q.skills) {
            if ((row[0] != Skills.CONSTRUCTION && row[0] != Skills.FARMING && row[0] != Skills.HUNTER && row[0] != Skills.THIEVING) || row[1] != 5)
                throw new IllegalStateException("Perils skill row changed: " + row[0] + " " + row[1]);
        }
        if (!"500 Farming XP lamp, 500 Hunter XP lamp, 500 Thieving XP lamp and 500 Construction XP lamp".equals(q.text(7818)))
            throw new IllegalStateException("Perils reward text 7818 changed: " + q.text(7818));
        npc(LAKKI, "Lakki the delivery dwarf", "Talk to");
        npc(DRORKAR, "Drorkar", "Talk to");
        npc(DRORKAR, "Drorkar", "Pickpocket", 3);
        npc(BORDISS, "Brother Bordiss", "Talk to");
        npc(ALTHRIC, "Brother Althric", "Talk to");
        npc(ARBLENAP, "Professor Arblenap", "Talk to");
        npc(ORACLE, "Oracle", "Talk to");
        npc(NURMOF, "Nurmof", "Talk to");
        npc(BABY_ICEFIEND, "Baby icefiend", "Catch");
        pinItem(CRATE_ITEM, "Crate", "Look-inside");
        pinItem(LETTER_ITEM, "Letter", "Read");
        pinItem(NET, "Icefiend net", "Wield");
        pinItem(BABY_ITEM, "Baby icefiend", null);
        pinItem(TENT, "Tent", null);
        pinItem(PLANS_ITEM, "Plans", "Read");
        pinItem(DWARVEN_KEY, "Dwarven key", null);
        pinItem(KNOWLEDGE, "Knowledge of Ice Mountain", "Rub");
        pinObject(DYING_ROSES, "Dying roses", "Water");
        pinObject(CHEST, "Chest", "Open");
        pinObject(WRECKED_TENT, "Wrecked tent", "Take");
        pinObject(TENT_REMAINS, "Remains", null);
        ObjectDefinitions wreck = ObjectDefinitions.getObjectDefinitions(WRECKED_MULTI);
        if (wreck.configFileId != WRECKED_TENT_VARBIT || wreck.transforms == null || wreck.transforms.length < 2 || wreck.transforms[1] != WRECKED_TENT)
            throw new IllegalStateException("Wrecked tent multiloc changed");
        ObjectDefinitions tent = ObjectDefinitions.getObjectDefinitions(TENT_MULTI);
        if (tent.configFileId != ORACLE_TENT_VARBIT || tent.transforms == null || tent.transforms.length < 3
                || tent.transforms[0] != 31017 || tent.transforms[1] != TENT_REMAINS || tent.transforms[2] != TENT_STANDING)
            throw new IllegalStateException("Oracle tent multiloc changed");
    }

    private static void npc(int id, String name, String opt) { npc(id, name, opt, 1); }
    private static void npc(int id, String name, String opt, int option) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name) || d.menuOptions == null || !opt.equals(d.menuOptions[option - 1]))
            throw new IllegalStateException("NPC " + id + " changed: " + d.name);
    }
    private static void pinItem(int id, String name, String opt) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("Item " + id + " name");
        // Inventory ops are sparse (e.g. Icefiend net 13230: [null, Wield, null, null, Destroy]).
        if (opt != null && !d.containsOption(opt))
            throw new IllegalStateException("Item " + id + " option missing " + opt + ": " + java.util.Arrays.toString(d.inventoryOptions));
    }
    private static void pinObject(int id, String name, String opt) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name)) throw new IllegalStateException("Object " + id + " name");
        if (opt != null) {
            boolean found = false;
            if (d.options != null) for (String o : d.options) if (opt.equals(o)) { found = true; break; }
            if (!found) throw new IllegalStateException("Object " + id + " option missing " + opt + ": " + java.util.Arrays.toString(d.options));
        }
    }
    // ================================================================= ids
    @Override public int[] npcIds() { return new int[]{LAKKI, DRORKAR, BORDISS, ALTHRIC, ARBLENAP, ORACLE, NURMOF, BABY_ICEFIEND}; }
    @Override public int[] objectIds() {
        int[] o = Arrays.copyOf(BUSH_IDS, BUSH_IDS.length + 8);
        o[BUSH_IDS.length] = DYING_ROSES;
        o[BUSH_IDS.length + 1] = HEALTHY_ROSES;
        o[BUSH_IDS.length + 2] = CHEST;
        o[BUSH_IDS.length + 3] = WRECKED_TENT;
        o[BUSH_IDS.length + 4] = TENT_REMAINS;
        o[BUSH_IDS.length + 5] = TENT_STANDING;
        o[BUSH_IDS.length + 6] = WRECKED_MULTI;
        o[BUSH_IDS.length + 7] = TENT_MULTI;
        return o;
    }
    @Override public int[] itemIds() { return new int[]{CRATE_ITEM, LETTER_ITEM, NET, BABY_ITEM, TENT, PLANS_ITEM, DWARVEN_KEY, KNOWLEDGE}; }

    // ================================================================= helpers
    static boolean lakki(NPC n) { return n != null && n.getId() == LAKKI && n.withinDistance(LAKKI_TILE, 8); }
    static boolean drorkar(NPC n) { return n != null && n.getId() == DRORKAR && n.withinDistance(DRORKAR_TILE, 10); }
    static boolean bordiss(NPC n) { return n != null && n.getId() == BORDISS && n.withinDistance(BORDISS_TILE, 8); }
    static boolean althric(NPC n) { return n != null && n.getId() == ALTHRIC && n.withinDistance(ALTHRIC_TILE, 8); }
    static boolean arblenap(NPC n) { return n != null && n.getId() == ARBLENAP && n.withinDistance(ARBLENAP_TILE, 10); }
    static boolean oracle(NPC n) { return n != null && n.getId() == ORACLE && n.withinDistance(ORACLE_TILE, 8); }
    static boolean nurmof(NPC n) { return n != null && n.getId() == NURMOF && n.withinDistance(NURMOF_TILE, 8); }
    static boolean babyIcefiend(NPC n) { return n != null && n.getId() == BABY_ICEFIEND && n.getPlane() == 0; }

    static boolean hasKey(Player p) { return Native950QuestExchange.owns(p, DWARVEN_KEY); }
    static boolean isPlank(int id) { return id == PLANK || id == PLANK_OAK || id == PLANK_TEAK || id == PLANK_MAHOG; }
    static boolean isNail(int id) {
        String n = ItemDefinitions.getItemDefinitions(id).getName();
        return n != null && n.toLowerCase().contains(" nails");
    }
    static int plankCount(Player p) {
        int c = 0;
        for (int id : new int[]{PLANK, PLANK_OAK, PLANK_TEAK, PLANK_MAHOG}) c += p.getInventory().getNumberOf(id);
        return c;
    }
    static int nailCount(Player p) {
        int c = 0;
        for (Item it : p.getInventory().getItems().getItems()) if (it != null && isNail(it.getId())) c += it.getAmount();
        return c;
    }
    static boolean netWorn(Player p) {
        return p.getEquipment().getWeaponId() == NET || p.getEquipment().getShieldId() == NET;
    }
    static boolean compostItem(int id) { return id == COMPOST || id == SUPERCOMPOST; }

    int bushFor(Player p) { return at(p, STARTED) ? bushIndex(questFlags(p)) : -1; }
    static int bushAt(WorldObject o) {
        if (o == null) return -1;
        for (int i = 0; i < BUSH_IDS.length; i++)
            if (o.getId() == BUSH_IDS[i] && o.getX() == BUSH_TILES[i].getX() && o.getY() == BUSH_TILES[i].getY() && o.getPlane() == 0) return i;
        return -1;
    }
    static boolean roses(WorldObject o) { return o != null && o.getId() == DYING_ROSES && o.matches(ROSES_TILE); }
    static boolean chest(WorldObject o) { return o != null && o.getId() == CHEST && o.matches(CHEST_TILE); }
    /** Base multiloc 31031 at the wrecked-tent pin (client draws Take form 31014 while varbit 11101 = 1). */
    static boolean wreckedTentBase(WorldObject o) {
        return o != null && o.getId() == WRECKED_MULTI && o.matches(WRECKED_TENT_MULTI);
    }
    /** Base multiloc 31032 at the Oracle tent pin (remains form 31015 while varbit 11103 = 1). */
    static boolean tentSiteBase(WorldObject o) {
        return o != null && o.getId() == TENT_MULTI && o.matches(TENT_SITE_MULTI);
    }

    boolean pickpocketWindow(Player p) {
        int s = stage(p);
        return valid(p) && s >= LETTER && s <= PLANS && !Native950QuestExchange.owns(p, DWARVEN_KEY);
    }

    int babyCount(Player p) { return p.getInventory().getNumberOf(BABY_ITEM); }

    // ================================================================= NPC hooks
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null || p == null) return false;
        if (option == 3 && drorkar(n)) return "Pickpocket".equalsIgnoreCase(n.getNative950MenuOption(3)) && pickpocketWindow(p);
        if (option != 1 || !"Talk to".equalsIgnoreCase(n.getNative950MenuOption(1))) {
            if (option == 1 && babyIcefiend(n) && "Catch".equalsIgnoreCase(n.getNative950MenuOption(1))) return at(p, CATCH);
            return false;
        }
        return lakki(n) || drorkar(n) || bordiss(n) || althric(n) || arblenap(n) || oracle(n) || nurmof(n);
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        verifyCacheBindings();
        if (option == 3) { pickpocketStart(p, n); return; }
        if (babyIcefiend(n) && option == 1) { catchBaby(p, n); return; }
        Native950FaceLock.lock(p, n);
        if (lakki(n)) talk.lakki(p, n);
        else if (drorkar(n)) talk.drorkar(p, n);
        else if (bordiss(n)) talk.bordiss(p, n);
        else if (althric(n)) talk.althric(p, n);
        else if (arblenap(n)) talk.arblenap(p, n);
        else if (oracle(n)) talk.oracle(p, n);
        else if (nurmof(n)) talk.nurmof(p, n);
    }

    void pickpocketStart(Player p, NPC n) {
        Native950ThievingTables.Target data = Native950Thieving.target(n, 3);
        if (data == null) { p.sendMessage("Nothing interesting happens."); return; }
        p.getActionManager().setAction(new Lift(this, n, new Native950Thieving.Journey(n, 3, data)));
    }

    static final class Lift extends Action {
        private final Native950QPerilsOfIceMountain quest;
        private final NPC target;
        private final Native950Thieving.Journey journey;
        private int stolenBefore;
        Lift(Native950QPerilsOfIceMountain quest, NPC target, Native950Thieving.Journey journey) {
            this.quest = quest; this.target = target; this.journey = journey;
        }
        @Override public boolean start(Player p) { stolenBefore = p.getTimesStolen(); return journey.start(p); }
        @Override public boolean process(Player p) { return journey.process(p); }
        @Override public int processWithDelay(Player p) {
            int next = journey.finish(p);
            if (p.getTimesStolen() > stolenBefore) { quest.liftKey(p); return -1; }
            return next;
        }
        @Override public void stop(Player p) { journey.stop(p); }
    }

    void liftKey(Player p) {
        if (!pickpocketWindow(p)) return;
        if (Native950QuestExchange.owns(p, DWARVEN_KEY)) { p.sendMessage("You are already holding the key you stole from Drorkar."); return; }
        int from = stage(p), flags = questFlags(p);
        Runnable commit = () -> {
            if (!at(p, from)) return;
            int nf = flags | KEY_STOLEN;
            if (legalRow(from, nf)) set(p, from, nf);
        };
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(DWARVEN_KEY, 1)}, () -> word(p),
                () -> pickpocketWindow(p) && stage(p) == from, commit)) {
            p.sendMessage("You steal a key from Drorkar's pocket.");
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(DWARVEN_KEY, "You steal a key from Drorkar's pocket.")), () -> Native950QuestReach.ready(p)));
        }
    }

    void catchBaby(Player p, NPC n) {
        if (!at(p, CATCH) || !Native950QuestReach.nearNpc(p, n)) return;
        if (!netWorn(p)) { p.sendMessage("You must be wielding the appropriate net to catch these icefiends."); return; }
        if (p.getInventory().getFreeSlots() == 0) {
            p.sendMessage("You have no free space to store the baby icefiend.");
            return;
        }
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(BABY_ITEM, 1)}, () -> word(p),
                () -> at(p, CATCH) && netWorn(p), () -> {})) {
            p.sendMessage("You catch the baby icefiend.");
        }
    }

    // ================================================================= objects
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null) return false;
        if (option == 1 && bushAt(o) >= 0) return at(p, STARTED);
        if (option == 1 && roses(o)) return at(p, ROSES);
        if (option == 2 && roses(o)) return at(p, ROSES) && (questFlags(p) & COMPOSTED) != 0;
        if (option == 1 && wreckedTentBase(o)) return at(p, ORACLE_STAGE) && !Native950QuestExchange.owns(p, TENT);
        if (option == 1 && chest(o)) return at(p, BORDISS_STAGE) || at(p, PLANS);
        return false;
    }

    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        if (wreckedTentBase(o) && clickedId == WRECKED_TENT)
            return at(p, ORACLE_STAGE) && !Native950QuestExchange.owns(p, TENT);
        if (tentSiteBase(o) && (clickedId == TENT_REMAINS || clickedId == TENT_STANDING))
            return at(p, ORACLE_STAGE) || at(p, REBUILD) || stage(p) >= REBUILD;
        return false;
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        int bush = bushAt(o);
        if (bush >= 0 && option == 1) { searchBush(p, bush); return; }
        if (roses(o) && option == 1) { talk.rosesCompostHint(p); return; }
        if (roses(o) && option == 2) { waterRoses(p); return; }
        if (wreckedTentBase(o)) { takeTent(p); return; }
        if (chest(o)) openChest(p);
    }

    void searchBush(Player p, int bush) {
        if (!at(p, STARTED)) return;
        if (bush != bushFor(p)) {
            p.sendMessage("You find nothing of interest in this bush.");
            return;
        }
        if (p.getInventory().getFreeSlots() == 0) {
            p.sendMessage("You can see a crate in this bush but you do not have enough space in your inventory to carry it.");
            return;
        }
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(CRATE_ITEM, 1)}, () -> word(p), () -> at(p, STARTED), () -> set(p, CRATE, 0)))
            p.sendMessage("You find a crate in the bush.");
    }

    void waterRoses(Player p) {
        if (!at(p, ROSES) || (questFlags(p) & COMPOSTED) == 0) return;
        int can = Native950Farming.wateringCan(p);
        if (can == 0) {
            p.sendMessage("You need a watering can holding water.");
            return;
        }
        if (can != Native950Farming.MAGIC_CAN) {
            int next = can == Native950Farming.EMPTY_CAN + 2 ? Native950Farming.EMPTY_CAN : can - 1; // 5333 -> 5331
            if (!Native950QuestExchange.exchange(p, new Item[]{new Item(can, 1)}, new Item[]{new Item(next, 1)},
                    () -> word(p), () -> at(p, ROSES) && (questFlags(p) & COMPOSTED) != 0, () -> {})) return;
        }
        clearRoses();
        talk.roseCutscene(p);
    }

    /** Dying roses appear in the west monastery garden only while the player is on the ROSES stage. */
    void ensureRoses(Player p) {
        if (!at(p, ROSES)) { clearRoses(); return; }
        WorldObject here = World.getObjectWithId(ROSES_TILE, DYING_ROSES);
        if (here != null) return;
        World.spawnObject(new WorldObject(DYING_ROSES, 10, 0, ROSES_TILE.getX(), ROSES_TILE.getY(), ROSES_TILE.getPlane()));
    }
    void clearRoses() {
        WorldObject here = World.getObjectWithId(ROSES_TILE, DYING_ROSES);
        if (here != null) World.removeObject(here);
        WorldObject healthy = World.getObjectWithId(ROSES_TILE, HEALTHY_ROSES);
        if (healthy != null) World.removeObject(healthy);
    }

    void takeTent(Player p) {
        if (!at(p, ORACLE_STAGE)) return;
        if (p.getInventory().getFreeSlots() == 0) {
            p.sendMessage("You must free some inventory space before you pick up the tent.");
            return;
        }
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(TENT, 1)}, () -> word(p), () -> at(p, ORACLE_STAGE), () -> publish(p)))
            p.sendMessage("You pick up the remains of the tent. You could repair it with two wooden planks and two nails.");
    }

    void openChest(Player p) {
        if (!Native950QuestExchange.owns(p, DWARVEN_KEY)) {
            p.sendMessage("The chest is locked fast. The lock is of very high quality and you can't see any way of opening it without the right key.");
            return;
        }
        if (p.getInventory().getFreeSlots() == 0) { p.sendMessage("You do not have enough space in your backpack."); return; }
        if (Native950QuestExchange.exchange(p, new Item[]{new Item(DWARVEN_KEY, 1)}, new Item[]{new Item(PLANS_ITEM, 1)}, () -> word(p),
                () -> Native950QuestExchange.owns(p, DWARVEN_KEY), () -> set(p, PLANS, questFlags(p) & KEY_STOLEN))) {
            p.sendMessage("The key you stole from Drorkar's pocket fits into the lock. You press the hidden catch, like Bordiss told you, and the chest opens.");
            p.sendMessage("Inside the chest you find a bundle of technical diagrams.");
        }
    }

    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (roses(o) && compostItem(itemId)) return at(p, ROSES);
        if (tentSiteBase(o) && itemId == TENT) return at(p, ORACLE_STAGE) && Native950QuestExchange.ordinaryHeld(p, TENT, 1);
        if (tentSiteBase(o) && (isPlank(itemId) || isNail(itemId)))
            return at(p, ORACLE_STAGE) && Native950QuestExchange.ordinaryHeld(p, TENT, 1);
        return false;
    }

    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!acceptsItemOnObject(p, o, itemId) || !Native950QuestReach.ready(p)) return;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return;
        verifyCacheBindings();
        if (roses(o) && compostItem(itemId)) {
            if ((questFlags(p) & COMPOSTED) != 0) return;
            if (Native950QuestExchange.exchangeSlot(p, slot, itemId, new Item[0], () -> word(p), () -> at(p, ROSES), () -> set(p, ROSES, COMPOSTED))) {
                p.sendMessage("You apply the compost to the red roses. Now you need to water them.");
            }
            return;
        }
        if (tentSiteBase(o) && itemId == TENT) { repairTent(p, o); return; }
        if (tentSiteBase(o) && (isPlank(itemId) || isNail(itemId)))
            p.sendMessage("You need to use the wrecked tent on the remains, with two planks and two nails in your backpack.");
    }

    void repairTent(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        if (plankCount(p) < 2 || nailCount(p) < 2) {
            p.sendMessage("To fix the tent you will need two wooden planks and two nails.");
            return;
        }
        if (!Native950QuestExchange.ordinaryHeld(p, TENT, 1)) return;
        Item[] cost = buildRepairCost(p);
        if (cost == null) return;
        if (Native950QuestExchange.exchange(p, cost, new Item[0], () -> word(p),
                () -> (at(p, ORACLE_STAGE) || at(p, REBUILD)) && plankCount(p) >= 2 && nailCount(p) >= 2 && Native950QuestExchange.ordinaryHeld(p, TENT, 1),
                () -> set(p, REBUILD, 0))) {
            p.sendMessage("You fix the tent.");
            talk.tentRepaired(p);
        }
    }

    private static Item[] buildRepairCost(Player p) {
        List<Item> out = new ArrayList<>();
        out.add(new Item(TENT, 1));
        int planks = 2;
        for (int id : new int[]{PLANK, PLANK_OAK, PLANK_TEAK, PLANK_MAHOG}) {
            int have = p.getInventory().getNumberOf(id);
            if (have <= 0) continue;
            int take = Math.min(planks, have);
            out.add(new Item(id, take));
            planks -= take;
            if (planks == 0) break;
        }
        if (planks > 0) return null;
        int nails = 2;
        for (Item it : p.getInventory().getItems().getItems()) {
            if (it == null || !isNail(it.getId())) continue;
            int take = Math.min(nails, it.getAmount());
            out.add(new Item(it.getId(), take));
            nails -= take;
            if (nails == 0) break;
        }
        if (nails > 0) return null;
        return out.toArray(new Item[0]);
    }

    // ================================================================= items
    @Override public boolean handlesItem(Player p, int id, String option) {
        if (id == CRATE_ITEM && "Look-inside".equalsIgnoreCase(option)) return Native950QuestExchange.owns(p, id);
        if (id == LETTER_ITEM && "Read".equalsIgnoreCase(option)) return Native950QuestExchange.owns(p, id);
        if (id == PLANS_ITEM && "Read".equalsIgnoreCase(option)) return Native950QuestExchange.owns(p, id);
        if (id == KNOWLEDGE && "Rub".equalsIgnoreCase(option)) return Native950QuestExchange.owns(p, id);
        return false;
    }

    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option)) return;
        if (id == CRATE_ITEM) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(box(
                    "You look through a crack in the crate. Inside you can see what looks like a large egg of some kind.")), () -> true));
            return;
        }
        if (id == LETTER_ITEM) {
            p.sendMessage("The letter is written in an impenetrable dwarven script. Only a dwarf would be able to decipher it.");
            return;
        }
        if (id == PLANS_ITEM) {
            p.sendMessage("Technical diagrams for a wind-powered generator.");
            return;
        }
        if (id == KNOWLEDGE) rubLamp(p, slot);
    }

    /** Knowledge of Ice Mountain: consume the lamp and grant 500 XP in Construction, Farming, Hunter and Thieving. */
    void rubLamp(Player p, int slot) {
        if (!Native950QuestExchange.owns(p, KNOWLEDGE)) return;
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return; }
        Item held = slot >= 0 && slot < 28 ? p.getInventory().getItem(slot) : null;
        if (held == null || held.getId() != KNOWLEDGE) return;
        boolean ok = Native950QuestExchange.exchangeSlot(p, slot, KNOWLEDGE, new Item[0], () -> word(p),
                () -> !p.isXpLocked() && Native950QuestExchange.owns(p, KNOWLEDGE),
                () -> {
                    for (int skill : new int[]{Skills.CONSTRUCTION, Skills.FARMING, Skills.HUNTER, Skills.THIEVING})
                        p.getSkills().addNative950RewardXp(skill, LAMP_XP);
                });
        if (ok) p.sendMessage("You rub the lamp and gain knowledge of Ice Mountain.");
    }

    @Override public void onLogin(Player p) {
        ensureRoses(p);
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }
    @Override public void playerTick(Player p) {
        talk.sceneTick(p);
        if (at(p, ROSES)) ensureRoses(p);
    }
    @Override public void onLogout(Player p) {
        talk.endScene(p);
        Native950QuestGuide.clearIfOwned(p, KEY);
    }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.object(BUSH_TILES[bushIndex(f)], BUSH_IDS[bushIndex(f)],
                        "Search the bushes along the road for Lakki's crate.");
            case CRATE:
                return Native950QuestGuide.Target.npc(DRORKAR_TILE, "Deliver the crate to Drorkar at the power station.", DRORKAR);
            case LETTER:
                if (!hasKey(p))
                    return Native950QuestGuide.Target.npc(DRORKAR_TILE, "Pickpocket Drorkar for Brother Bordiss's key (Thieving 5).", DRORKAR);
                return Native950QuestGuide.Target.npc(BORDISS_TILE, "Deliver Drorkar's letter to Brother Bordiss.", BORDISS);
            case ROSES:
                return Native950QuestGuide.Target.object(ROSES_TILE, DYING_ROSES, "Compost and water Brother Althric's roses.");
            case GNOME:
                return Native950QuestGuide.Target.npc(ARBLENAP_TILE, "Find Professor Arblenap near Ice Mountain.", ARBLENAP);
            case CATCH:
                if (iceDelivered(f) >= 4)
                    return Native950QuestGuide.Target.npc(ARBLENAP_TILE, "Give the baby icefiends to Professor Arblenap.", ARBLENAP);
                return Native950QuestGuide.Target.npc(new WorldTile(ICEFIEND_TILES[0][0], ICEFIEND_TILES[0][1], 0),
                        "Catch four baby icefiends with the net equipped (" + iceDelivered(f) + "/4).", BABY_ICEFIEND);
            case ORACLE_STAGE:
                return Native950QuestGuide.Target.npc(ORACLE_TILE, "Talk to the Oracle about her wrecked tent.", ORACLE);
            case REBUILD:
                return Native950QuestGuide.Target.npc(ORACLE_TILE, "Talk to the Oracle about her vision.", ORACLE);
            case CONFRONT:
                return Native950QuestGuide.Target.npc(DRORKAR_TILE, "Tell Drorkar the power station must shut down.", DRORKAR);
            case NURMOF_STAGE:
                return Native950QuestGuide.Target.npc(NURMOF_TILE, "Ask Nurmof in the Dwarven Mine about shutting down the station.", NURMOF);
            case BORDISS_STAGE:
                if (!hasKey(p))
                    return Native950QuestGuide.Target.npc(DRORKAR_TILE, "Pickpocket Drorkar for the dwarven key.", DRORKAR);
                return Native950QuestGuide.Target.npc(BORDISS_TILE, "Talk to Brother Bordiss about alternative power plans.", BORDISS);
            case PLANS:
                if (!Native950QuestExchange.owns(p, PLANS_ITEM))
                    return Native950QuestGuide.Target.object(CHEST_TILE, CHEST, "Open Bordiss's chest with the dwarven key.");
                return Native950QuestGuide.Target.npc(NURMOF_TILE, "Show the plans to Nurmof.", NURMOF);
            default:
                return null;
        }
    }
    @Override public void onPlayerDeath(Player p) { talk.endScene(p); }
}
