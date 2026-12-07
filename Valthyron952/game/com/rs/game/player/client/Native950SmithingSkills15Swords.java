package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Packets;

import java.util.*;

/**
 * SKILLS15 Smithing: ceremonial swords, the Artisans' Workshop D&amp;D (RS3 wiki "Ceremonial sword", "Transcript:Lige
 * Tonweight", "Transcript:Egil", "Artisans' Workshop", fetched 4 Oct 2026).
 *
 * <p><b>Order.</b> "Whenever the player finishes smithing any item in the workshop (including burial equipment), there is a
 * chance for Lige Tonweight to appear" - the chance "scales with the progress required for the item"; +10% with Ceremonial
 * Sword Orders. Lige (NPC 8936) says "I have an order for a ceremonial sword Player!" with the game message "Lige has some
 * ceremonial sword plans for you!"; talking to him gives one design (20559 bronze, 20560-20564 iron..rune) or, with a full
 * backpack, "I'm holding onto some plans for you, ..." and he tries again after the next item. "Players can only own one
 * design at a time."
 *
 * <p><b>Smithing.</b> Clicking an anvil in the workshop with a design opens interface 1074 (cache "Ceremonial Sword"): the plan
 * (63: cells 69-75 top, 76-82 bottom; numbers 67/120-126 and 127-134), the sword (49: cells 83-89 / 90-96; numbers 135-142 /
 * 143-150), cooldown text 15, hit types 58-61 (Hard/Medium/Soft/Careful labels 53-56) and the sixteen hammer positions 68,
 * 97-103 (top edge) and 104-111 (bottom edge). Wiki table: Hard 0-5 (typical 3), Medium 0-3 (2), Soft 0-2 (1), Careful always
 * 1 and costs 2 cooldown; "A dent larger than 8 for the tip of the sword or 6 for the rest of the sword shatters the sword"
 * unless a Sword Polishing Kit is carried (consumed). The cells are drawn with the cache's own dent sprites, one 7x7 set
 * (left depth x right depth) and one 7x9 tip set per metal (bronze 4710, iron 4822, steel 4934, mithril 5046, adamant 5158,
 * rune 5270; blade base + 7*left + right, tip base 49 + 9*left + tip), set through client script 1093 (if_setgraphic
 * wrapper: comp, graphic). The state lives on the design item (charges + instance UUID, saved/banked like the unfinished
 * smithing item).
 *
 * <p><b>Rating.</b> Egil's "Can you rate my sword?" removes the plans and awards XP "prorated based on performance", +20% for
 * a perfect sword, +1% per Ceremonial Swordsmith tier, +20% with the Brooch of the Gods, one-time 5,000 XP (90%+) and 15,000 XP
 * (100%) rewards (tag 325), respect like any workshop XP, a blacksmith's outfit piece 1/100 (1/25 perfect) and, for a perfect
 * iron..rune sword, Lige's offer of the main-hand or off-hand sword.
 *
 * <p>APPROX (wiki silent, all listed in the report): the order chance (one design per 50,000 progress on average), the
 * plan shapes and cooldowns of patterns I-V (cooldowns within the wiki's 22-39), the XP formula (20 x Smithing level x
 * (1 + 0.1 x (pattern - 1)), bronze half), the typical-hit chance (50% at level 1 rising to 100% at 99) and the scoring
 * penalties beyond the published table.
 */
public final class Native950SmithingSkills15Swords {
    private Native950SmithingSkills15Swords() { }

    static final int LIGE = 8936, FACE = 1074;
    static final int BRONZE_DESIGN = 20559, FIRST_SWORD = 20533, FIRST_OFFHAND = 35024;
    /** FeatureState tag 325 (SKILLS15 smithing range 325-329): version 1 + flags (bit0 owed design, bit1 90% bonus, bit2 100% bonus). */
    static final int TAG = 325, OWED = 1, BONUS_90 = 2, BONUS_100 = 4;
    static final int HARD = 0, MEDIUM = 1, SOFT = 2, CAREFUL = 3;
    /** Hit types: {min, max, typical, cooldown} (wiki "Making the sword" table). */
    static final int[][] HITS = {{0, 5, 3, 1}, {0, 3, 2, 1}, {0, 2, 1, 1}, {1, 1, 1, 2}};
    /** Positions 0-6 are blade boundaries, 7 the point; 0-7 top edge, 8-15 bottom edge. */
    static boolean tip(int position) { return (position & 7) == 7; }
    static int limit(int position) { return tip(position) ? 8 : 6; }
    /**
     * APPROX (wiki silent: "The cooldown number starts at between 22 and 39, apparently depending on the sword design"): the
     * five pattern shapes (16 target dents, top edge then bottom edge) and their cooldowns. Bronze uses pattern I.
     */
    static final int[][] PATTERNS = {
            {0, 1, 1, 2, 2, 3, 3, 5, 0, 1, 1, 2, 2, 3, 3, 5},
            {1, 0, 2, 1, 3, 2, 4, 6, 1, 0, 2, 1, 3, 2, 4, 6},
            {2, 2, 1, 1, 2, 3, 4, 7, 0, 1, 2, 3, 3, 2, 1, 4},
            {0, 2, 4, 2, 0, 2, 4, 6, 3, 3, 2, 2, 1, 1, 2, 6},
            {1, 3, 2, 4, 3, 5, 4, 8, 1, 3, 2, 4, 3, 5, 4, 8}};
    static final int[] COOLDOWNS = {24, 28, 31, 34, 39};
    static final String[] METALS = {"Bronze", "Iron", "Steel", "Mithril", "Adamant", "Rune"};
    static final String[] ROMAN = {"I", "II", "III", "IV", "V"};
    static final int[] SPRITE_SETS = {4710, 4822, 4934, 5046, 5158, 5270};
    static final int[] PLAN_TOP = {69, 70, 71, 72, 73, 74, 75}, PLAN_BOTTOM = {76, 77, 78, 79, 80, 81, 82};
    static final int[] SWORD_TOP = {83, 84, 85, 86, 87, 88, 89}, SWORD_BOTTOM = {90, 91, 92, 93, 94, 95, 96};
    static final int[] PLAN_NUMBERS = {67, 120, 121, 122, 123, 124, 125, 126, 127, 128, 129, 130, 131, 132, 133, 134};
    static final int[] SWORD_NUMBERS = {135, 136, 137, 138, 139, 140, 141, 142, 143, 144, 145, 146, 147, 148, 149, 150};
    static final int[] POSITIONS = {68, 97, 98, 99, 100, 101, 102, 103, 104, 105, 106, 107, 108, 109, 110, 111};
    static final int[] TYPE_BUTTONS = {58, 59, 60, 61}, TYPE_LABELS = {53, 54, 55, 56};
    static final int COOLDOWN_TEXT = 15, CLOSE = 154;
    static final int WHITE = 16777215, SELECTED = 16750848;
    static java.util.Random random = new java.util.Random();

    // ------------------------------------------------------------------ design item state
    private static final int MARKER = 0x40000000;
    private static final long LSB_MARKER = 0x6L << 60, LSB_MASK = 0xFL << 60;
    static boolean design(int id) { return id >= BRONZE_DESIGN && id <= BRONZE_DESIGN + 5; }
    static int metal(int id) { return id - BRONZE_DESIGN; }
    static final class Plan {
        final Item item; int pattern, cooldown; boolean shattered; final int[] dents = new int[16];
        Plan(Item item) { this.item = item; }
        int metal() { return Native950SmithingSkills15Swords.metal(item.getId()); }
        int[] target() { return PATTERNS[pattern]; }
        boolean perfect() { return Arrays.equals(dents, target()); }
    }
    static boolean marked(Item item) {
        if (item == null || !design(item.getId()) || item.getAmount() != 1 || (item.getCharges() & MARKER) == 0) return false;
        Object k = item.getAttributes() == null ? null : item.getAttributes().get(Key.ITEM_UUID);
        return k instanceof UUID && (((UUID) k).getLeastSignificantBits() & LSB_MASK) == LSB_MARKER;
    }
    /** Fresh plans: pattern I-V (bronze: I) at its full cooldown, nothing hammered. */
    static Item create(int metal, int pattern) {
        Item item = new Item(BRONZE_DESIGN + metal, 1);
        Plan plan = new Plan(item); plan.pattern = metal == 0 ? 0 : pattern; plan.cooldown = COOLDOWNS[plan.pattern];
        write(plan, random.nextLong() | 1L);
        return item;
    }
    static Plan read(Item item) {
        if (!marked(item)) return null;
        Plan plan = new Plan(item); long lsb = ((UUID) item.getAttributes().get(Key.ITEM_UUID)).getLeastSignificantBits();
        int c = item.getCharges(); plan.pattern = Math.min(4, c & 7); plan.cooldown = c >>> 3 & 63; plan.shattered = (c >>> 9 & 1) != 0;
        for (int i = 0; i < 16; i++) plan.dents[i] = (int) (lsb >>> (3 * i) & 7) + (tip(i) ? (int) (lsb >>> (48 + (i >> 3)) & 1) * 8 : 0);
        return plan;
    }
    static void write(Plan plan, long msb) {
        long lsb = LSB_MARKER;
        for (int i = 0; i < 16; i++) { int d = Math.max(0, Math.min(tip(i) ? 15 : 7, plan.dents[i])); lsb |= (long) (d & 7) << (3 * i); if (tip(i) && d >= 8) lsb |= 1L << (48 + (i >> 3)); }
        plan.item.setCharges(0); // Item.setCharges refuses a value whose sum with the old one overflows (both carry the marker)
        plan.item.setCharges(MARKER | plan.pattern | plan.cooldown << 3 | (plan.shattered ? 1 << 9 : 0));
        Map<Key, Object> attributes = plan.item.getAttributes();
        Object old = attributes == null ? null : attributes.get(Key.ITEM_UUID);
        long identity = old instanceof UUID ? ((UUID) old).getMostSignificantBits() : msb;
        plan.item.getAttributes().put(Key.ITEM_UUID, new UUID(identity, lsb));
    }
    static int slot(Player p) { for (int i = 0; i < 28; i++) { Item it = p.getInventory().getItem(i); if (it != null && design(it.getId())) return i; } return -1; }
    static Plan carried(Player p) { int s = slot(p); return s < 0 ? null : read(p.getInventory().getItem(s)); }
    static boolean owns(Player p) {
        if (slot(p) >= 0) return true;
        for (int id = BRONZE_DESIGN; id <= BRONZE_DESIGN + 5; id++) if (p.getBank() != null && p.getBank().getItem(id) != null) return true;
        return (flags(p) & OWED) != 0;
    }

    // ------------------------------------------------------------------ tag 325
    static int flags(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        return raw != null && validSaved(raw) ? raw[1] & 7 : 0;
    }
    static void setFlags(Player p, int flags) {
        flags &= 7;
        Native950FeatureState.put(p, TAG, flags == 0 ? null : new byte[]{1, (byte) flags});
    }
    public static boolean validSaved(byte[] raw) { return raw != null && raw.length == 2 && raw[0] == 1 && (raw[1] & ~7) == 0 && raw[1] != 0; }

    // ------------------------------------------------------------------ the order (Lige)
    /** APPROX: one design per 50,000 progress on average; Ceremonial Sword Orders "10% higher chance". */
    static final double PROGRESS_PER_DESIGN = 50_000.0;
    static double chance(Player p, Native950SmithingAssets.Row row) {
        double c = Math.min(1.0, row.progress / PROGRESS_PER_DESIGN);
        if (Native950SmithingWorkshop.unlocked(p, Native950SmithingWorkshop.SWORD_ORDERS)) c *= 1.1;
        return Math.min(1.0, c);
    }
    private static final Map<Player, NPC> LIGES = new WeakHashMap<>();
    /** Completion hook: maybe an order, or a held order Lige tries to hand over again. */
    static void completed(Player p, Native950SmithingAssets.Row row) {
        if (p == null || row == null || !Native950SmithingWorkshop.inWorkshop(p) || !p.isNative950()) return;
        boolean owed = (flags(p) & OWED) != 0;
        if (!owed) {
            if (owns(p) || random.nextDouble() >= chance(p, row)) return;
            setFlags(p, flags(p) | OWED);
        }
        appear(p);
    }
    static NPC appear(Player p) {
        NPC old = LIGES.get(p);
        if (old != null && !old.hasFinished()) return old;
        WorldTile tile = null;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}})
            if (World.isFloorFree(p.getPlane(), p.getX() + d[0], p.getY() + d[1], 1)) { tile = new WorldTile(p.getX() + d[0], p.getY() + d[1], p.getPlane()); break; }
        if (tile == null) return null;
        final NPC lige = NPC.createNative950Diagnostic(LIGE, tile);
        try { World.addNative950Npc(lige); World.updateEntityRegion(lige); Native950World.getInstance().nativeNpcs().add(lige); }
        catch (RuntimeException failure) { despawn(lige); return null; }
        LIGES.put(p, lige);
        lige.setNextForceTalk(new com.rs.game.ForceTalk("I have an order for a ceremonial sword " + p.getDisplayName() + "!"));
        lige.setNextFaceEntity(p);
        p.sendMessage("Lige has some ceremonial sword plans for you!");
        // APPROX (wiki: Lige "will wait for the player to speak to him ... before disappearing shortly afterwards"): one minute.
        WorldTasksManager.schedule(new WorldTask() { @Override public void run() { if (LIGES.get(p) == lige) LIGES.remove(p); despawn(lige); } }, 100);
        return lige;
    }
    static void despawn(NPC n) {
        if (n == null) return;
        Native950World.getInstance().nativeNpcs().remove(n);
        if (!n.hasFinished()) World.removeNative950Npc(n);
    }
    static NPC lige(Player p) { return LIGES.get(p); }
    /** Talking to Lige (Transcript:Lige Tonweight). */
    static void talkLige(Player p, NPC npc) {
        Native950SmithingSkills15Talk.Script s = new Native950SmithingSkills15Talk.Script();
        boolean owed = (flags(p) & OWED) != 0;
        if (!owed) s.message("Lige has nothing for you right now.").end(); // APPROX (wiki silent)
        else s.jump(pl -> pl.getInventory().getFreeSlots() > 0 ? "give" : "full");
        s.anchor("give").action(Native950SmithingSkills15Swords::give).npc("I've got some ceremonial sword plans here for you.").action(pl -> { if (LIGES.get(pl) == npc) LIGES.remove(pl); despawn(npc); }).end();
        s.anchor("full").npc("I'm holding onto some plans for you, but you don't have any space in your backpack. Get some room and I'll give them to you.").end();
        p.getDialogueManager().startDialogue(new Native950SmithingSkills15Talk(npc, LIGE, s));
    }
    /** "The design received is random": bronze (special) or iron..rune, pattern I-V. */
    static boolean give(Player p) {
        if ((flags(p) & OWED) == 0 || p.getInventory().getFreeSlots() < 1) return false;
        int metal = random.nextInt(6), pattern = metal == 0 ? 0 : random.nextInt(5), id = BRONZE_DESIGN + metal;
        if (!Native950Skilling.giveItem(p, id, 1)) return false;
        int s = -1; for (int i = 0; i < 28 && s < 0; i++) { Item it = p.getInventory().getItem(i); if (it != null && it.getId() == id && !marked(it)) s = i; }
        if (s < 0) return false;
        Plan fresh = new Plan(p.getInventory().getItem(s)); fresh.pattern = pattern; fresh.cooldown = COOLDOWNS[pattern];
        write(fresh, random.nextLong() | 1L); p.getInventory().refresh(s);
        setFlags(p, flags(p) & ~OWED);
        return true;
    }

    // ------------------------------------------------------------------ interface 1074
    private static final Object VIEW = new Object();
    static final class View { int type = HARD; final WorldTile at; final WorldObject anvil; View(WorldTile at, WorldObject anvil) { this.at = at; this.anvil = anvil; } }
    static View view(Player p) { Object v = p.getTemporaryAttributtes().get(VIEW); return v instanceof View ? (View) v : null; }
    private static void send(Player p, Native950Packets.Packet packet) { if (p.getRealChannel() != null && p.getRealChannel().isActive()) p.getRealChannel().write(packet); }
    /** Anvil click in the workshop while carrying plans: opens the ceremonial sword interface. */
    static boolean anvil(Player p, WorldObject o) {
        if (p == null || o == null || !Native950SmithingWorkshop.inWorkshop(p) || Native950Smithing.stationKind(o) != Native950SmithingAssets.ANVIL) return false;
        Plan plan = carried(p);
        if (plan == null) return false;
        if (plan.shattered || plan.cooldown <= 0 || plan.perfect()) { p.sendMessage("Your sword can no longer be worked. Speak to Egil to have it rated."); return true; } // APPROX text
        open(p, o);
        return true;
    }
    static void open(Player p, WorldObject anvil) {
        if (p.getRealChannel() == null) return;
        Native950InventionScreens.openCentral(p, FACE, 512, 334);
        View v = new View(new WorldTile(p), anvil == null ? null : new WorldObject(anvil)); p.getTemporaryAttributtes().put(VIEW, v);
        for (int c : TYPE_BUTTONS) send(p, Native950Packets.interfaceEvents(FACE, c, -1, -1, 2));
        for (int c : POSITIONS) send(p, Native950Packets.interfaceEvents(FACE, c, -1, -1, 2));
        send(p, Native950Packets.interfaceEvents(FACE, CLOSE, -1, -1, 2));
        draw(p, carried(p), v);
    }
    static int sprite(int metal, int left, int right, boolean tipCell) {
        int base = SPRITE_SETS[Math.max(0, Math.min(5, metal))];
        return tipCell ? base + 49 + 9 * Math.min(6, left) + Math.min(8, right) : base + 7 * Math.min(6, left) + Math.min(6, right);
    }
    static void edge(Player p, int metal, int[] dents, int offset, int[] cells) {
        for (int c = 0; c < 7; c++) {
            boolean tipCell = c == 6;
            int graphic = sprite(metal, dents[offset + c], dents[offset + c + 1], tipCell);
            send(p, Native950Packets.runClientScript(1093, FACE << 16 | cells[c], graphic));
        }
    }
    static void draw(Player p, Plan plan, View v) {
        if (plan == null || v == null) return;
        int[] t = plan.target();
        edge(p, plan.metal(), t, 0, PLAN_TOP); edge(p, plan.metal(), t, 8, PLAN_BOTTOM);
        edge(p, plan.metal(), plan.dents, 0, SWORD_TOP); edge(p, plan.metal(), plan.dents, 8, SWORD_BOTTOM);
        for (int i = 0; i < 16; i++) {
            send(p, Native950Packets.interfaceText(FACE, PLAN_NUMBERS[i], Integer.toString(t[i])));
            send(p, Native950Packets.interfaceText(FACE, SWORD_NUMBERS[i], Integer.toString(plan.dents[i])));
        }
        send(p, Native950Packets.interfaceText(FACE, COOLDOWN_TEXT, String.format(Locale.ROOT, "%02d", Math.max(0, plan.cooldown))));
        for (int i = 0; i < 4; i++) send(p, Native950Packets.runClientScript(45, FACE << 16 | TYPE_LABELS[i], i == v.type ? SELECTED : WHITE));
    }
    static void close(Player p) {
        if (p.getTemporaryAttributtes().remove(VIEW) != null) Native950InventionScreens.closeCentral(p, FACE);
    }
    /** Interface clicks (routed through Native950SmithingSkills15Ui.handle). */
    static boolean handle(Player p, com.rs.network.protocol.modern950.Native950Actions.InterfaceAction a) {
        View v = view(p);
        if (v == null || a.interfaceId() != FACE) return false;
        if (!v.at.matches(p)) { close(p); return true; }
        int c = a.componentId();
        if (c == CLOSE) { close(p); return true; }
        for (int i = 0; i < 4; i++) if (c == TYPE_BUTTONS[i]) { v.type = i; draw(p, carried(p), v); return true; }
        for (int i = 0; i < 16; i++) if (c == POSITIONS[i]) { hit(p, v, i); return true; }
        return true;
    }
    /** The dent one hit makes: typical with a level-scaled chance, otherwise anywhere in the type's range. */
    static int dent(int type, int smithing, java.util.Random rng) {
        int[] h = HITS[type];
        if (h[0] == h[1]) return h[0];
        double typical = 0.5 + 0.5 * Math.max(0, Math.min(98, smithing - 1)) / 98.0; // APPROX (wiki: "increases with Smithing level")
        if (rng.nextDouble() < typical) return h[2];
        return h[0] + rng.nextInt(h[1] - h[0] + 1);
    }
    static void hit(Player p, View v, int position) {
        Plan plan = carried(p);
        if (plan == null || plan.shattered || plan.cooldown <= 0) { close(p); return; }
        if (plan.perfect()) { p.sendMessage("This sword is now perfect and requires no more work."); close(p); return; }
        int d = dent(v.type, p.getSkills().getLevel(Skills.SMITHING), random);
        plan.cooldown = Math.max(0, plan.cooldown - HITS[v.type][3]);
        plan.dents[position] += d;
        p.setNextAnimation(new com.rs.game.Animation(22143));
        if (plan.dents[position] > limit(position)) {
            if (Native950Skilling.exchange(p, new Item[]{new Item(Native950SmithingWorkshop.SWORD_POLISHING_KIT, 1)}, new Item[0])) {
                plan.dents[position] = limit(position);
                p.sendMessage("Your sword polishing kit stops the sword from shattering."); // APPROX text
            } else {
                plan.shattered = true;
                p.sendMessage("The sword shatters!"); // APPROX text (wiki: "the sword will shatter")
            }
        }
        write(plan, 0);
        p.getInventory().refresh(slot(p));
        draw(p, plan, v);
        if (plan.perfect()) {
            p.sendMessage("This sword is now perfect and requires no more work.");
            close(p);
        } else if (plan.shattered || plan.cooldown <= 0) {
            if (!plan.shattered) p.sendMessage("Your sword has cooled down. Speak to Egil to have it rated."); // APPROX text
            close(p);
        }
    }

    // ------------------------------------------------------------------ scoring (Egil)
    /**
     * Performance after the wiki's penalty table ("Scoring"): underhit by 1 with n locations 1,1,2,2,4,4,6 (7+); overhit by 1
     * 2,2,4,4,4,4,10; underhit by 2: 2,4,8,12; overhit by 2 with 2 locations: 8. APPROX beyond the table: larger counts keep the
     * last step's per-location cost and larger magnitudes scale linearly with the magnitude. Tip positions count double ("parts
     * closer to the tip of the sword appear to be weighted more heavily").
     */
    static final int[] UNDER1 = {0, 1, 1, 2, 2, 4, 4, 6}, OVER1 = {0, 2, 2, 4, 4, 4, 4, 10}, UNDER2 = {0, 2, 4, 8, 12};
    static int penalty(int[] table, int n) { if (n <= 0) return 0; if (n < table.length) return table[n]; return table[table.length - 1] + (n - table.length + 1) * (table[table.length - 1] / (table.length - 1) + 1); }
    static int performance(Plan plan) {
        if (plan == null || plan.shattered) return 0;
        int[] t = plan.target();
        Map<Integer, Integer> under = new HashMap<>(), over = new HashMap<>();
        for (int i = 0; i < 16; i++) {
            int e = plan.dents[i] - t[i], w = tip(i) ? 2 : 1;
            if (e < 0) under.merge(-e, w, Integer::sum); else if (e > 0) over.merge(e, w, Integer::sum);
        }
        int total = 0;
        for (Map.Entry<Integer, Integer> e : under.entrySet()) total += e.getKey() == 1 ? penalty(UNDER1, e.getValue()) : e.getKey() == 2 ? penalty(UNDER2, e.getValue()) : penalty(UNDER2, e.getValue()) * e.getKey() / 2;
        for (Map.Entry<Integer, Integer> e : over.entrySet()) total += e.getKey() == 1 ? penalty(OVER1, e.getValue()) : penalty(OVER1, e.getValue()) * e.getKey() * 2;
        return Math.max(0, 100 - total);
    }
    /** APPROX base experience of a sword (wiki silent; "balanced to be generous for the player's level"). */
    static double baseXp(Plan plan, int smithing) {
        double xp = 20.0 * smithing * (1 + 0.1 * plan.pattern);
        return plan.metal() == 0 ? xp / 2 : xp;
    }
    /** Egil's "Can you rate my sword?": returns the awarded percentage, or -1 when there was no plan. */
    static int rate(Player p) {
        int s = slot(p); Plan plan = s < 0 ? null : read(p.getInventory().getItem(s));
        if (plan == null) return -1;
        int perf = performance(plan); boolean perfect = !plan.shattered && plan.perfect();
        if (!removeSlot(p, s, plan.item.getId())) return -1;
        double xp = baseXp(plan, p.getSkills().getLevelForXp(Skills.SMITHING)) * perf / 100.0;
        if (perfect) xp *= 1.2; // "A 20% experience bonus is awarded for perfect score."
        xp *= 1 + 0.01 * Native950SmithingWorkshop.swordsmithTiers(p); // Ceremonial Swordsmith I-V: +1% each
        if (Native950SmithingBoosts.equipped(p, Native950SmithingWorkshop.BROOCH_OF_THE_GODS, "Brooch of the Gods")) xp *= 1.2; // training page: "+20% experience from smithing ceremonial swords"
        if (Native950LeagueRelics.superheated(p)) {
            xp *= 5;
            int bar = Native950LeagueRelics.ceremonialBar(plan.metal());
            if (bar > 0 && Native950MetalBank.credit(p, bar, 50))
                p.sendMessage("<col=00ff00>Superheated returns 50 " + Native950Production.name(bar).toLowerCase(java.util.Locale.ROOT) + " to your metal bank.</col>");
        }
        int f = flags(p); double bonus = 0;
        if (perfect && (f & BONUS_100) == 0) { bonus = 15_000; f |= BONUS_100; }
        else if (perf >= 90 && (f & BONUS_90) == 0) { bonus = 5_000; f |= BONUS_90; }
        setFlags(p, f);
        if (perf == 0) p.sendMessage("Your sword is awarded 0% of its potential experience.");
        else if (perfect) p.sendMessage("For producing a perfect sword, you are awarded 120% of the normal experience. Excellent work!");
        else if (perf >= 88) p.sendMessage("Your sword is awarded " + perf + "% of its potential experience. Reasonable work.");
        else p.sendMessage("Your sword is awarded " + perf + "% of its potential experience.");
        if (xp + bonus > 0) {
            Native950ProductionGloves.award(p, Skills.SMITHING, Native950SmithingBoosts.experience(p, xp + bonus));
            Native950SmithingWorkshop.addRespect(p, xp + bonus);
        }
        // Blacksmith's outfit piece: 1/100, 1/25 for a perfect sword (Dev Blog drop rates), only unowned pieces.
        List<Integer> missing = Native950SmithingWorkshop.missingOutfit(p);
        if (perf > 0 && !missing.isEmpty() && random.nextInt(perfect ? 25 : 100) == 0) {
            int piece = missing.get(random.nextInt(missing.size()));
            if (Native950Skilling.giveItem(p, piece, 1)) p.sendMessage("<col=00ff00>As an extra reward for completing this sword, you're also awarded with a piece of the Blacksmith's outfit.</col>");
        }
        if (random.nextInt(1000) < 500) Native950SmithingWorkshop.burstOne(p); // "a high chance a burst pipe may appear immediately after completing a sword order" (APPROX 50%)
        if (perfect && plan.metal() > 0) offerSword(p, plan);
        Native950LeaguesGlobal.ceremonialSword(p);
        return perf;
    }
    /** Removes the exact stateful item in {@code slot} (the plans carry per-instance state, so a plain id exchange refuses them). */
    static boolean removeSlot(Player p, int slot, int id) {
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null || !c.ownsInventory(p)) return false;
        try { Native950Containers.EquipmentChange change = c.prepareItemExchange(new int[]{slot}, new int[]{id}, new int[]{1}, new Item[0]);
            return change != null && change.result.moved > 0 && change.commit().moved > 0; }
        catch (IllegalArgumentException | IllegalStateException refused) { return false; }
    }
    static int swordId(Plan plan, boolean offhand) { return (offhand ? FIRST_OFFHAND : FIRST_SWORD) + 5 * (plan.metal() - 1) + plan.pattern; }
    /** Transcript:Lige Tonweight "Upon completion of a ceremonial sword". */
    static void offerSword(Player p, Plan plan) {
        NPC lige = appearForSword(p);
        Native950SmithingSkills15Talk.Script s = new Native950SmithingSkills15Talk.Script();
        s.npc("Would you like to have that sword you made?")
                .options("Select an Option", "Yes please.", "main", "Can I have an off-hand version instead?", "off", "No thanks.", "no");
        s.anchor("main").jump(pl -> Native950Skilling.giveItem(pl, swordId(plan, false), 1) ? "given" : null);
        s.anchor("off").jump(pl -> Native950Skilling.giveItem(pl, swordId(plan, true), 1) ? "given" : null);
        s.anchor("given").npc("There you go, treat it well.").action(pl -> despawn(LIGES.remove(pl))).end();
        s.anchor("no").player("No, thanks.").npc("Very well, I guess I'll give this to my son.").action(pl -> despawn(LIGES.remove(pl))).end();
        p.getDialogueManager().startDialogue(new Native950SmithingSkills15Talk(lige, LIGE, s));
    }
    private static NPC appearForSword(Player p) {
        NPC n = LIGES.get(p);
        if (n != null && !n.hasFinished()) return n;
        int f = flags(p); setFlags(p, f | OWED); n = appear(p); setFlags(p, f); // reuse the spawn; the owed flag is not changed
        return n;
    }
    static boolean ligeNpc(NPC n) { return n != null && n.getId() == LIGE; }
    static String metalName(int id) { try { return ItemDefinitions.getItemDefinitions(id).getName(); } catch (RuntimeException e) { return METALS[metal(id)] + " sword design"; } }

    // ------------------------------------------------------------------ Egil (Transcript:Egil)
    static final int DWARF_CANNON = 52169, GOLD_CANNON = 52171, ROYALE_CANNON = 52172;
    static boolean egilNpc(NPC n) { return n != null && n.getId() == Native950SmithingWorkshop.EGIL; }
    static void talkEgil(Player p, NPC npc) {
        Native950SmithingSkills15Talk.Script s = new Native950SmithingSkills15Talk.Script();
        boolean plans = slot(p) >= 0;
        s.npc("Welcome to the Artisans' Workshop. We've got normal smithing in the front, and burial smithing in the back!")
                .npc("Also, I... my cousin will occasionally stop by and hand you some ceremonial sword plans to complete for extra experience.");
        // The transcript's first page lists five topics plus [More...]; with "Can you rate my sword?" that is one too many for
        // the five-row option page, so "Can I change my cannon?" opens the [More...] page while plans are carried (APPROX layout).
        if (plans) s.anchor("menu").options("What would you like to say?", "What's a ceremonial sword?", "sword", "Can you show me how to make a ceremonial sword?", "show",
                "Can you rate my sword?", "rate", "Who are you?", "who", "[More...]", "more");
        else s.anchor("menu").options("What would you like to say?", "What's a ceremonial sword?", "sword", "Can you show me how to make a ceremonial sword?", "show",
                "Who are you?", "who", "Can I change my cannon?", "cannon", "[More...]", "more");
        s.anchor("sword").player("What's a ceremonial sword?")
                .npc("A ceremonial sword distinguishes the wielder from his peers. They are items of beauty and craftsmanship that are favoured by officers and the very rich.")
                .player("I'm guessing they're expensive?")
                .npc("Quite so. We use only the purest metal to get the most malleable and perfect swords. Each blade requires a lot of ore, which we smelt into a pure, dense metal. But if we give you some plans, we'll supply all the materials so you'll be able to freely smith your ceremonial sword!")
                .go("menu");
        // LIMIT: retail plays an instanced tutorial; its text boxes are shown as message pages.
        s.anchor("show").player("Can you show me how to make a ceremonial sword?")
                .message("You need to hammer the sword into the design above.")
                .message("Choose points along the sword, hammering away as it cools. Once the sword is cool, you will no longer be able to work the sword.")
                .message("There are different strengths of 'hit'.")
                .message("A hard hit can make a dent of 0-5cm on your sword.")
                .message("A medium hit can make a dent of 0-3cm on your sword.")
                .message("A soft hit can make a dent of 0-2cm on your sword.")
                .message("A careful hit will always make a dent of 1cm on your sword, but will take twice the time and will cool your sword quicker.")
                .message("Be careful: if you make a dent of more than 6cm on the breadth of the blade, or 8cm on the point, the sword will shatter.")
                .npc("Once your sword is as close to the plans as possible, or it has cooled down, speak to me.")
                .npc("I'll reward you with extra experience based on how closely you kept to the design.").end();
        s.anchor("rate").player("Can you rate my sword?").action(Native950SmithingSkills15Swords::rate).end();
        s.anchor("who").player("Who are you?")
                .npc("I am Egil, ceremonial sword specialist and, apparently, one of the workshop's more senior artisans.")
                .player("Apparently?")
                .npc("I don't hold much stock in titles. They garnish the ego, but are rather impractical.").go("menu");
        if (plans) s.anchor("more").options("What would you like to say:", "Can I change my cannon?", "cannon", "Luminite Injector?", "lum", "Are there any rewards?", "rewards", "Goodbye.", "bye", "[More...]", "menu");
        else s.anchor("more").options("What would you like to say:", "Luminite Injector?", "lum", "Are there any rewards?", "rewards", "Goodbye.", "bye", "[More...]", "menu");
        s.anchor("lum").player("What is a luminite injector?")
                .npc("If you activate it anywhere in the workshop, it'll overload the pipes within the workshop, causing you and everyone else to generate more progress while smithing!")
                .player("That sounds dangerous. How long does it last?")
                .npc("Ah, the workshop can take it! She might burst a pipe every now and then, though. They each last for 5 minutes, but you can queue several up to work at once.")
                .jump(pl -> Native950SmithingWorkshop.injectorActive() ? "lum-active" : "menu");
        long ms = Native950SmithingWorkshop.injectorRemainingMs();
        s.anchor("lum-active").npc("In fact, there is one active right now! It'll expire in " + (ms / 60000) + " minutes and " + (ms / 1000 % 60) + " seconds.").go("menu");
        s.anchor("rewards").player("Are there any rewards?").action(pl -> Native950SmithingWorkshopUi.open(pl, npc)).end();
        s.anchor("bye").player("Goodbye.").end();
        final boolean any = Native950SmithingWorkshop.unlocked(p, Native950SmithingWorkshop.GOLDEN_CANNON);
        s.anchor("cannon").player("Can I change my cannon?").jump(pl -> any ? "cannon-menu" : "no-cannon");
        s.anchor("no-cannon").npc("I'm afraid you don't have any cannon upgrades unlocked. You can unlock golden and royale cannon upgrades here at my store, or different upgrades through other methods you may uncover on your travels.").go("menu");
        if (Native950SmithingWorkshop.unlocked(p, Native950SmithingWorkshop.ROYALE_CANNON))
            s.anchor("cannon-menu").options("Choose an option:", "Dwarf multicannon.", "to-dwarf", "Gold multicannon.", "to-gold", "Royale multicannon.", "to-royale");
        else s.anchor("cannon-menu").options("Choose an option:", "Dwarf multicannon.", "to-dwarf", "Gold multicannon.", "to-gold");
        s.anchor("to-dwarf").jump(pl -> convert(pl, DWARF_CANNON) ? "converted" : "need-dwarf");
        s.anchor("to-gold").jump(pl -> convert(pl, GOLD_CANNON) ? "converted" : "need-gold");
        s.anchor("to-royale").jump(pl -> convert(pl, ROYALE_CANNON) ? "converted" : "need-royale");
        s.anchor("need-dwarf").action(pl -> pl.sendMessage("You need to bring a golden, royale, or siege engine multicannon to exchange for a normal dwarf multicannon.")).go("waste");
        s.anchor("need-gold").action(pl -> pl.sendMessage("You need to bring a normal, royale, or siege engine multicannon to exchange for a golden dwarf multicannon.")).go("waste");
        s.anchor("need-royale").action(pl -> pl.sendMessage("You need to bring a normal, golden, or siege engine multicannon to exchange for a royale dwarf multicannon.")).go("waste");
        s.anchor("waste").npc("Don't waste my time, we're not giving you multicannons for free! You'll need to bring in a multicannon and I'll convert it.").go("menu");
        s.anchor("converted").npc("There you go.").end(); // APPROX (Transcript:Egil: "Transcript missing")
        p.getDialogueManager().startDialogue(new Native950SmithingSkills15Talk(npc, Native950SmithingWorkshop.EGIL, s));
    }
    /** Egil exchanges any other carried multicannon for {@code wanted} (the store unlock gates the golden and royale forms). */
    static boolean convert(Player p, int wanted) {
        if (wanted == GOLD_CANNON && !Native950SmithingWorkshop.unlocked(p, Native950SmithingWorkshop.GOLDEN_CANNON)) return false;
        if (wanted == ROYALE_CANNON && !Native950SmithingWorkshop.unlocked(p, Native950SmithingWorkshop.ROYALE_CANNON)) return false;
        for (int from : new int[]{DWARF_CANNON, GOLD_CANNON, ROYALE_CANNON})
            if (from != wanted && p.getInventory().containsItem(from, 1)) return Native950Skilling.exchange(p, new Item[]{new Item(from, 1)}, new Item[]{new Item(wanted, 1)});
        return false;
    }
}
