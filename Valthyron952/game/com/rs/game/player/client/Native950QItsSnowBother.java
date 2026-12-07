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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * It's Snow Bother (catalogue key 347, definition 508, varbit 54817 / varp 11569 bits 0-7).
 * RS3 wiki Quick guide and Transcript:It's_Snow_Bother, read 1 Nov 2026. Free seasonal, 0 quest points. No prerequisites.
 */
final class Native950QItsSnowBother extends Native950QuestBase {
    static final int KEY = 347, DEFINITION = 508, QUEST_VARBIT = 54817, BASE_VARP = 11569;
    static final int STARTED = 5, COMPLETE = 100;

    static final int CITY_SHIFT = 3, CITY_MASK = 7;
    static final int CITY_FAL = 0, CITY_LUM = 1, CITY_VAR = 2;
    static final int BENCH = 1 << 9, REQUEST = 1 << 10;
    static final int DELIVER_SHIFT = 11, DELIVER_MASK = 0xFFFF << DELIVER_SHIFT;

    static final int SANTA = 30774, SNOW_IMP = 30772;
    static final int REP_FAL = 30776, REP_VAR = 30777, REP_LUM = 30778;

    static final int LAMP_JOY = 56253, LAMP_WONDER = 56254, LAMP_LAUGHTER = 56255, SACK = 56256;
    static final int HELPER_TOP = 56184, HELPER_LEGS = 56185, HELPER_SHOES = 56186, HELPER_GLOVES = 56187;

    static final int SPIRIT_MAP = 128792, BENCH_OBJ = 128793, SLEIGH_SEARCH = 128799;
    static final int REQUEST_OBJ = 128801, DECORATIONS = 128951, SNOW_PILE = 66496;

    /** Land of Snow Christmas Village hub (wiki / harvest-950 pins). */
    static final WorldTile SANTA_TILE = t(5207, 9777, 0), MAP_TILE = t(5215, 9774, 0);
    static final WorldTile BENCH_TILE = t(5254, 9779, 0), REQUEST_TILE = t(5214, 9775, 0);
    static final WorldTile SNOW_IMP_TILE = t(5212, 9777, 0);
    static final WorldTile REP_FAL_TILE = t(5218, 9775, 0), REP_LUM_TILE = t(5215, 9775, 0), REP_VAR_TILE = t(5216, 9777, 0);

    static final WorldTile[] SLEIGH_TILE = {t(2965, 3381, 0), t(3235, 3215, 0), t(3212, 3433, 0)};
    static final WorldTile[] DECO_TILE = {t(2957, 3373, 0), t(3232, 3218, 0), t(3218, 3435, 0)};
    static final WorldTile[][] SNOW_TILE = {
            {t(2997, 3373, 0), t(2982, 3370, 0), t(2946, 3368, 0), t(2965, 3339, 0), t(2951, 3387, 0)},
            {t(3244, 3206, 0), t(3230, 3203, 0), t(3213, 3216, 0), t(3208, 3215, 0), t(3227, 3218, 0)},
            {t(3229, 3438, 0), t(3202, 3424, 0), t(3202, 3433, 0), t(3226, 3415, 0), t(3212, 3460, 0)}
    };

    static final int RECIPIENT_COUNT = 9;
    static final Recipient[] RECIPIENTS = {
            new Recipient(0, 519, t(3230, 3203, 0), "Bob"),
            new Recipient(1, 7935, t(3222, 3218, 0), "Hans"),
            new Recipient(2, 284, t(2959, 3439, 0), "Doric"),
            new Recipient(3, 2661, t(3212, 3493, 0), "Reldo"),
            new Recipient(4, 2253, t(3088, 3255, 0), "Wise Old Man"),
            new Recipient(5, 8201, t(3082, 3298, 0), "Wendy"),
            new Recipient(6, 608, t(2959, 3336, 0), "Sir Amik Varze"),
            new Recipient(7, 6522, t(3164, 3475, 0), "Brugsen Bursen"),
            new Recipient(8, 2414, t(3285, 3198, 0), "Ernie")
    };

    static final String ATTR_DELIVER_SLOT = "native950-isb-deliver-slot";
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP_JOY, 1), new Item(LAMP_WONDER, 1), new Item(LAMP_LAUGHTER, 1));

    static final class Recipient {
        final int slot, npcId;
        final WorldTile tile;
        final String label;
        Recipient(int slot, int npcId, WorldTile tile, String label) {
            this.slot = slot; this.npcId = npcId; this.tile = tile; this.label = label;
        }
    }

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<>();
        BiPredicate<Player, NPC> santa = (v, n) -> {
            Native950QItsSnowBother q = module();
            if (q == null || !q.valid(v)) return false;
            // Christmas toggle: hub Santa while the season is live; mid-quest still if season ends early.
            if (Native950ChristmasEvents.isActive())
                return q.stage(v) == 0 || q.stage(v) == STARTED || q.stage(v) >= COMPLETE;
            return q.stage(v) == STARTED;
        };
        BiPredicate<Player, NPC> village = (v, n) -> {
            Native950QItsSnowBother q = module();
            return q != null && q.valid(v) && q.stage(v) == STARTED;
        };
        rows.add(Native950QuestSpawns.at(SANTA, SANTA_TILE.getX(), SANTA_TILE.getY(), 0).shownTo(santa));
        rows.add(Native950QuestSpawns.at(SNOW_IMP, SNOW_IMP_TILE.getX(), SNOW_IMP_TILE.getY(), 0).shownTo(village));
        rows.add(Native950QuestSpawns.at(REP_FAL, REP_FAL_TILE.getX(), REP_FAL_TILE.getY(), 0).shownTo(village));
        rows.add(Native950QuestSpawns.at(REP_LUM, REP_LUM_TILE.getX(), REP_LUM_TILE.getY(), 0).shownTo(village));
        rows.add(Native950QuestSpawns.at(REP_VAR, REP_VAR_TILE.getX(), REP_VAR_TILE.getY(), 0).shownTo(village));
        BiPredicate<Player, NPC> deliver = (v, n) -> {
            Native950QItsSnowBother q = module();
            return q != null && q.valid(v) && q.stage(v) == STARTED && q.flag(v, REQUEST);
        };
        for (Recipient r : RECIPIENTS)
            rows.add(Native950QuestSpawns.at(r.npcId, r.tile.getX(), r.tile.getY(), 0).shownTo(deliver));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QItsSnowBotherTalk talk = new Native950QItsSnowBotherTalk(this);
    final Native950QItsSnowBotherWorld world = new Native950QItsSnowBotherWorld(this);

    Native950QItsSnowBother() { super(KEY, DEFINITION, "It's Snow Bother"); }

    static Native950QItsSnowBother module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QItsSnowBother ? (Native950QItsSnowBother) m : null;
    }

    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }

    static int cityState(int flags, int city) { return (flags >> city * CITY_SHIFT) & CITY_MASK; }

    static int withCity(int flags, int city, int state) {
        int shift = city * CITY_SHIFT;
        return (flags & ~(CITY_MASK << shift)) | ((state & CITY_MASK) << shift);
    }

    static int snowCount(int flags, int city) {
        int s = cityState(flags, city);
        if (s <= 1) return 0;
        if (s >= 7) return 5;
        return s - 1;
    }

    static boolean cityDone(int flags, int city) { return cityState(flags, city) == 7; }

    static boolean allCitiesDone(int flags) {
        return cityDone(flags, CITY_FAL) && cityDone(flags, CITY_LUM) && cityDone(flags, CITY_VAR);
    }

    static int deliveredMask(int flags) { return (flags >> DELIVER_SHIFT) & 0xFFFF; }

    static int deliverCount(int flags) { return Integer.bitCount(deliveredMask(flags)); }

    static boolean delivered(int flags, int slot) { return (deliveredMask(flags) & (1 << slot)) != 0; }

    static int withDeliver(int flags, int slot) { return flags | (1 << (DELIVER_SHIFT + slot)); }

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

    static int selectedSlot(Player p) {
        Object o = p.getTemporaryAttributtes().get(ATTR_DELIVER_SLOT);
        return o instanceof Integer ? (Integer) o : -1;
    }

    static void setSelectedSlot(Player p, int slot) {
        p.getTemporaryAttributtes().put(ATTR_DELIVER_SLOT, slot);
    }

    static boolean santa(NPC n) {
        if (n == null || n.getPlane() != 0 || !n.withinDistance(SANTA_TILE, 16)) return false;
        if (n.getId() == SANTA) return true;
        // Live southern-village Santa may use a seasonal morph id; resolve name from cache (never NPC.getDefinitions).
        return "Santa Claus".equalsIgnoreCase(npcName(n.getId()));
    }

    static boolean snowImp(NPC n) {
        if (n == null) return false;
        if (n.getId() == SNOW_IMP) return true;
        return "Head snow imp".equalsIgnoreCase(npcName(n.getId())) && n.withinDistance(SANTA_TILE, 24);
    }

    private static String npcName(int id) {
        try {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            return d == null ? null : d.getName();
        } catch (RuntimeException e) {
            return null;
        }
    }

    static boolean repFal(NPC n) {
        return n != null && n.getId() == REP_FAL && n.withinDistance(MAP_TILE, 12);
    }

    static boolean repLum(NPC n) {
        return n != null && n.getId() == REP_LUM && n.withinDistance(MAP_TILE, 12);
    }

    static boolean repVar(NPC n) {
        return n != null && n.getId() == REP_VAR && n.withinDistance(MAP_TILE, 12);
    }

    static int recipientAt(NPC n) {
        if (n == null) return -1;
        for (Recipient r : RECIPIENTS) {
            if (n.getId() == r.npcId && n.getPlane() == r.tile.getPlane() && n.withinDistance(r.tile, 8))
                return r.slot;
        }
        return -1;
    }

    static int cityAt(WorldTile tile) {
        if (tile == null) return -1;
        for (int c = 0; c < 3; c++)
            if (tile.matches(SLEIGH_TILE[c])) return c;
        for (int c = 0; c < 3; c++)
            for (WorldTile s : SNOW_TILE[c])
                if (tile.matches(s)) return c;
        for (int c = 0; c < 3; c++)
            if (tile.matches(DECO_TILE[c])) return c;
        return -1;
    }

    @Override protected boolean legal(int stage, int flags) {
        if ((flags & ~allowedMask()) != 0) return false;
        for (int c = 0; c < 3; c++) {
            int s = cityState(flags, c);
            if (s < 0 || s > 7) return false;
        }
        if (stage == 0) return flags == 0;
        if (stage == STARTED) return true;
        if (stage == COMPLETE) return (flags & ~allowedMask() & ~Native950QuestRewards.DELIVERED) == 0;
        return false;
    }

    private static int allowedMask() {
        return (CITY_MASK | (CITY_MASK << 3) | (CITY_MASK << 6)) | BENCH | REQUEST | DELIVER_MASK | Native950QuestRewards.DELIVERED;
    }

    @Override public int[] completedState() {
        int cities = withCity(withCity(withCity(0, CITY_FAL, 7), CITY_LUM, 7), CITY_VAR, 7);
        return new int[]{COMPLETE, cities | BENCH | REQUEST | DELIVER_MASK | Native950QuestRewards.DELIVERED};
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Collections.singletonList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<>();
        if (!flag(p, BENCH)) {
            lines.add("Talk to the Head snow imp and investigate the Christmas spirit map in the village.");
            return lines;
        }
        if (!allCitiesDone(flags)) {
            lines.add(strike(cityDone(flags, CITY_FAL), "Restore Christmas spirit in Falador."));
            lines.add(strike(cityDone(flags, CITY_LUM), "Restore Christmas spirit in Lumbridge."));
            lines.add(strike(cityDone(flags, CITY_VAR), "Restore Christmas spirit in Varrock."));
            return lines;
        }
        if (!flag(p, REQUEST)) {
            lines.add("Investigate the Christmas spirit map and take Santa's request.");
            return lines;
        }
        lines.add("Deliver presents to five people (" + deliverCount(flags) + "/5).");
        lines.add("Return to Santa when the Head snow imp sends you back.");
        return lines;
    }

    private static String strike(boolean done, String text) {
        return done ? "<str>" + text + "</str>" : text;
    }

    @Override protected String owedLine(Player p) {
        return "Make room in your backpack, then collect your lamps from Santa.";
    }

    @Override public WorldTile devTile() { return new WorldTile(SANTA_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }
    @Override public int populateRegion(int region) {
        return Native950QItsSnowBotherWorld.ensure(region) + Native950QuestSpawns.ensure(this, region);
    }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("It's Snow Bother state var changed");
        if (q.members || q.points != 0 || q.pointRequirement != 0 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("It's Snow Bother requirements changed");
        if (!"Talk to Santa near his grotto in the Land of Snow's Christmas Village.".equals(q.text(7814)))
            throw new IllegalStateException("It's Snow Bother start text changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 7)
            throw new IllegalStateException("Varbit 54817 layout changed");
        npc(SANTA, "Santa Claus", "Talk to");
        npc(SNOW_IMP, "Head snow imp", "Talk to");
        npc(REP_FAL, "Falador representative", "Talk to");
        npc(REP_VAR, "Varrock representative", "Talk to");
        npc(REP_LUM, "Lumbridge representative", "Talk to");
        npc(519, "Bob", "Talk to");
        npc(7935, "Hans", "Talk to");
        npc(284, "Doric", "Talk to");
        npc(2661, "Reldo", "Talk to");
        npc(2253, "Wise Old Man", "Talk to");
        npc(8201, "Wendy", "Talk to");
        npc(608, "Sir Amik Varze", "Talk to");
        npc(6522, "Brugsen Bursen", "Talk to");
        npc(2414, "Ernie", "Talk to");
        pinItem(LAMP_JOY, "Lamp of joy");
        pinItem(LAMP_WONDER, "Lamp of wonder");
        pinItem(LAMP_LAUGHTER, "Lamp of laughter");
        pinItem(SACK, "Santa's sack");
        pinItem(HELPER_TOP, "Santa's little helper top");
        ItemDefinitions joy = ItemDefinitions.getItemDefinitions(LAMP_JOY);
        if (joy.getCSOpcode(58) != 50000) throw new IllegalStateException("Lamp of joy p58 changed");
        pinObject(SPIRIT_MAP, "Christmas spirit map", "Investigate");
        pinObject(BENCH_OBJ, "Decoration bench", "Create");
        pinObject(SLEIGH_SEARCH, "Sleigh", "Search");
        pinObject(REQUEST_OBJ, "Santa's request", "Take");
        pinObject(DECORATIONS, "Missing Christmas decorations", "Add");
        pinObject(SNOW_PILE, "Snow pile", "Search");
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

    @Override public int[] npcIds() {
        int[] extra = new int[RECIPIENTS.length];
        for (int i = 0; i < RECIPIENTS.length; i++) extra[i] = RECIPIENTS[i].npcId;
        int[] base = {SANTA, SNOW_IMP, REP_FAL, REP_VAR, REP_LUM};
        int[] out = new int[base.length + extra.length];
        System.arraycopy(base, 0, out, 0, base.length);
        System.arraycopy(extra, 0, out, base.length, extra.length);
        return out;
    }

    @Override public int[] itemIds() {
        return new int[]{LAMP_JOY, LAMP_WONDER, LAMP_LAUGHTER, SACK, HELPER_TOP, HELPER_LEGS, HELPER_SHOES, HELPER_GLOVES};
    }

    @Override public int[] objectIds() {
        return new int[]{SPIRIT_MAP, BENCH_OBJ, SLEIGH_SEARCH, REQUEST_OBJ, DECORATIONS, SNOW_PILE};
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null || !talkTo(n, option)) return false;
        if (santa(n)) return stage(p) == 0 || stage(p) == STARTED || stage(p) >= COMPLETE;
        if (snowImp(n)) return stage(p) == STARTED;
        if (repFal(n) || repLum(n) || repVar(n)) return stage(p) == STARTED && !flag(p, BENCH);
        int slot = recipientAt(n);
        if (slot >= 0) return stage(p) == STARTED && flag(p, REQUEST) && backpack(p, SACK);
        return false;
    }

    @Override public String topic(Player p, NPC n) {
        if (santa(n)) {
            if (stage(p) >= COMPLETE) return "I've finished delivering the presents.";
            if (stage(p) == STARTED && deliverCount(questFlags(p)) >= 5) return "I've finished delivering the presents.";
            if (stage(p) == 0) return "Can you tell me about It's Snow Bother?";
        }
        if (recipientAt(n) >= 0 && stage(p) == STARTED && flag(p, REQUEST) && backpack(p, SACK))
            return "I have a present for you from Santa.";
        return null;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        if (santa(n)) talk.santa(p, n);
        else if (snowImp(n)) talk.snowImp(p, n);
        else if (repFal(n) || repLum(n) || repVar(n)) talk.representative(p, n);
        else {
            int slot = recipientAt(n);
            if (slot >= 0) talk.deliver(p, n, slot);
        }
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        return valid(p) && id == SACK && stage(p) == STARTED && flag(p, REQUEST) && "Check".equalsIgnoreCase(option);
    }

    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option) || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        talk.checkSack(p);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        return world.acceptsObject(p, o, option);
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        if (!Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        world.useObject(p, o, option);
    }

    void begin(Player p) {
        if (!at(p, STARTED)) return;
        p.sendMessage("The Head snow imp scurries after you.");
        refreshGuide(p);
    }

    boolean giveSack(Player p) {
        if (!at(p, STARTED) || !allCitiesDone(questFlags(p)) || flag(p, REQUEST)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SACK, 1)}, () -> word(p),
                () -> at(p, STARTED) && allCitiesDone(questFlags(p)) && p.getInventory().getFreeSlots() > 0,
                () -> addFlag(p, REQUEST));
    }

    boolean deliverPresent(Player p, int slot) {
        if (!at(p, STARTED) || !flag(p, REQUEST) || !backpack(p, SACK)) return false;
        if (slot < 0 || slot >= RECIPIENT_COUNT || delivered(questFlags(p), slot)) return false;
        if (deliverCount(questFlags(p)) >= 5) return false;
        if (p.getInventory().getFreeSlots() < 1) {
            p.sendMessage("You need a free backpack space to hand over the present.");
            return false;
        }
        int next = withDeliver(questFlags(p), slot);
        return Native950QuestExchange.exchange(p, new Item[0], new Item[0], () -> word(p),
                () -> at(p, STARTED) && flag(p, REQUEST) && !delivered(questFlags(p), slot),
                () -> setFlags(p, next));
    }

    void finish(Player p) {
        if (!at(p, STARTED) || deliverCount(questFlags(p)) < 5) return;
        Native950QuestGuide.clear(p);
        Native950QuestRewards.complete(p, this, STARTED, questFlags(p) & ~Native950QuestRewards.DELIVERED, REWARD,
                () -> at(p, STARTED) && deliverCount(questFlags(p)) >= 5);
        if (stage(p) >= COMPLETE) {
            Native950ChristmasActions.addSpirit(p, 2000);
            p.sendMessage("Santa's little helper outfit pieces are waiting at Diango if you want them.");
        }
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
        int f = questFlags(p);
        if (deliverCount(f) >= 5)
            return Native950QuestGuide.Target.npc(SANTA_TILE, "Talk to Santa to finish It's Snow Bother.", SANTA)
                    .area(SANTA_TILE, 8, 8);
        if (flag(p, REQUEST)) {
            int slot = selectedSlot(p);
            if (slot >= 0 && !delivered(f, slot))
                return Native950QuestGuide.Target.npc(RECIPIENTS[slot].tile,
                        "Deliver a present to " + RECIPIENTS[slot].label + ".", RECIPIENTS[slot].npcId)
                        .area(RECIPIENTS[slot].tile, 8, 8);
            return Native950QuestGuide.Target.tile(new WorldTile(p.getX(), p.getY(), p.getPlane()),
                    "Check Santa's sack in your backpack to choose who to visit next.");
        }
        if (allCitiesDone(f))
            return Native950QuestGuide.Target.object(MAP_TILE, SPIRIT_MAP,
                    "Investigate the Christmas spirit map, then take Santa's request.").area(MAP_TILE, 6, 6);
        if (!flag(p, BENCH))
            return Native950QuestGuide.Target.object(MAP_TILE, SPIRIT_MAP,
                    "Investigate the Christmas spirit map or talk to a city representative.").area(MAP_TILE, 8, 8);
        for (int c = 0; c < 3; c++) {
            if (cityDone(f, c)) continue;
            int st = cityState(f, c);
            if (st < 1)
                return Native950QuestGuide.Target.object(SLEIGH_TILE[c], SLEIGH_SEARCH,
                        "Search the sleigh in " + cityName(c) + ".").area(SLEIGH_TILE[c], 10, 10);
            if (snowCount(f, c) < 5) {
                WorldTile pile = SNOW_TILE[c][snowCount(f, c)];
                return Native950QuestGuide.Target.object(pile, SNOW_PILE,
                        "Search snow piles in " + cityName(c) + " (" + snowCount(f, c) + "/5).").area(pile, 12, 12);
            }
            return Native950QuestGuide.Target.object(DECO_TILE[c], DECORATIONS,
                    "Add decorations in " + cityName(c) + ".").area(DECO_TILE[c], 8, 8);
        }
        return Native950QuestGuide.Target.npc(SANTA_TILE, "Talk to the Head snow imp.", SNOW_IMP).area(SANTA_TILE, 10, 10);
    }

    private static String cityName(int c) {
        return c == CITY_FAL ? "Falador" : c == CITY_LUM ? "Lumbridge" : "Varrock";
    }
}
