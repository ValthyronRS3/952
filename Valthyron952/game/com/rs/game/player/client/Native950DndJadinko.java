package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * BIG8P2 "dnd": Jadinko hunting (RS3 wiki "Jadinko hunting", "Jadinkos", "Marasamaw plant",
 * "Template:Marasamaw Plant Table/Anachronia" and ".../Herblore Habitat", "Papa Mambo", "Witchdoctor camo outfit";
 * fetched 28 Sep 2026), with the native jadinko catching it needs.
 *
 * <p><b>Catching</b>: the port's Hunter trap engine gains a MARASAMAW trap kind (item 19965 [Lay] -&gt; plant 56806
 * [Pick, Investigate], wilted 113932 [Rebuild, Pick], a shaking [Check] form per jadinko) and thirteen creature rows
 * ({@code hunter-creatures-950.tsv}): the ten regular jadinkos the Anachronia spawn table already places, at the
 * Anachronia levels and XP (Common 80/200 ... Draconic 90/554), and the three god jadinkos (81, 453 XP). Cannibal,
 * aquatic, camouflaged and draconic jadinkos "require a dose of Juju hunter potion applied to a vine blossom nearby.
 * Each dose lasts 10 minutes and affects every vine blossom on Anachronia" - the red/green vine blossoms (113942/113943,
 * "Add potion") take a dose of juju hunter potion (20023-20026) and switch that world timer on.
 *
 * <p><b>The D&amp;D</b> (weekly, Wednesday reset): catching one of each of the ten regular jadinkos in a week lets Papa
 * Mambo (3122, Herblore Habitat) reward 2L^2 - 4L + 200 XP in Farming, Hunter or Herblore (L = that skill's level) and a
 * witchdoctor robe or legs (random); one of each god jadinko as well adds half that XP and the witchdoctor mask if the
 * player owns none. Unclaimed rewards are lost at the reset. Tracker: varbits 16101-16113 (one per jadinko, script
 * 7362), 16096 (regular reward state) and 16127 (god reward state; scripts 7362/7363).
 *
 * <p>Common Herblore Habitat attraction now follows the owner's healthy planted vine flower through
 * Native950HerbloreHabitat, with the Habitat level70 and ordinary/protean routes. Other Habitat species,
 * habitat-building combinations and the god reward's30-minute XP boost remain unported. The older global
 * ordinary rows still allow the three tracking jadinkos to count on Anachronia; Wiki specifies protean
 * catches there (or a noose wand in Habitat). Protean traps themselves are now implemented.
 */
final class Native950DndJadinko implements Native950BossModule {
    static final String KEY = "dnd:jadinko", DND = "jadinko";
    static final int PAPA_MAMBO = 3122, ROBES = 20044, LEGS = 20045, MASK = 20046;
    static final int[] JUJU_HUNTER = {20023, 20024, 20025, 20026, 20043}, VINE_BLOSSOMS = {113942, 113943};
    static final WorldTile MAMBO_TILE = new WorldTile(2950, 2936, 0);
    static final int JUJU_TICKS = 1000;
    /** Regular jadinkos in bit order, with their tracker varbits (script 7362). */
    static final String[] REGULAR = {"Common", "Shadow", "Igneous", "Cannibal", "Aquatic", "Amphibious", "Carrion", "Diseased", "Camouflaged", "Draconic"};
    static final int[] REGULAR_VARBITS = {16101, 16108, 16110, 16106, 16102, 16103, 16105, 16109, 16104, 16107};
    static final String[] GOD = {"Guthix", "Saradomin", "Zamorak"};
    static final int[] GOD_VARBITS = {16111, 16112, 16113};
    static final String[] JUJU_NEEDED = {"Cannibal jadinko", "Aquatic jadinko", "Camouflaged jadinko", "Draconic jadinko"};
    static final int REGULAR_STATE = 16096, GOD_STATE = 16127;

    NPC mambo;
    long tick;
    static long jujuUntil = -1;
    static long worldTick;

    static Native950DndJadinko live() { return Native950BSysDistractions.activity(Native950DndJadinko.class); }

    static {
        for (int i = 0; i < REGULAR.length; i++) { final int bit = i; Native950DndTrackerVars.register(REGULAR_VARBITS[i], 3120, p -> (regular(p) >> bit & 1)); }
        for (int i = 0; i < GOD.length; i++) { final int bit = i; Native950DndTrackerVars.register(GOD_VARBITS[i], 3120, p -> (god(p) >> bit & 1)); }
        Native950DndTrackerVars.register(REGULAR_STATE, 3119, Native950DndJadinko::regularState);
        Native950DndTrackerVars.register(GOD_STATE, 3121, Native950DndJadinko::godState);
    }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(PAPA_MAMBO, "Papa Mambo");
        Native950Dnd.requireItem(ROBES, "Witchdoctor robes"); Native950Dnd.requireItem(LEGS, "Witchdoctor legs"); Native950Dnd.requireItem(MASK, "Witchdoctor mask");
        Native950Dnd.requireObject(113942, "Red vine blossom"); Native950Dnd.requireObject(113943, "Green vine blossom");
        for (int id : new int[]{20023, 20024, 20025, 20026}) if (!Native950Dnd.itemName(id).startsWith("Juju hunter potion")) throw new IllegalStateException("juju hunter potion " + id);
        if (com.rs.cache.Cache.STORE == null) return;
        int[][] expect = {{16101, 3120}, {16102, 3120}, {16103, 3120}, {16104, 3120}, {16105, 3120}, {16106, 3120}, {16107, 3120}, {16108, 3120}, {16109, 3120}, {16110, 3120},
                {16111, 3120}, {16112, 3120}, {16113, 3120}, {REGULAR_STATE, 3119}, {GOD_STATE, 3121}};
        for (int[] e : expect) if (com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(e[0]).baseVar != e[1]) throw new IllegalStateException("jadinko varbit " + e[0] + " moved");
    }

    public int[] npcIds() { return new int[]{PAPA_MAMBO,13109,13110,13111,13112,13113,13114,13115,13116,13117,13118}; }
    public String examineNpc(Player p,NPC n){return n!=null&&Native950HerbloreHabitat.parent(n.getId())&&Native950HerbloreHabitat.visible(p,n)?"A strange plant beast.":null;}
    public void playerTick(Player p){Native950HabitatFeatures.project(p);Native950HerbloreHabitat.tick(p);}
    public void onLogout(Player p){Native950HerbloreHabitat.onLogout(p);}
    public int[] objectIds() { return new int[]{113942,113943,56803}; }
    public boolean matches(WorldObject o,int clicked,Player p){return Native950HabitatFeatures.matches(o,clicked,p);}

    public void worldTick() {
        tick++; worldTick = tick; Native950HerbloreHabitat.sweep();
        if (mambo == null || mambo.hasFinished()) {
            boolean present = false;
            for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == PAPA_MAMBO && n.withinDistance(MAMBO_TILE, 12)) { mambo = n; present = true; break; }
            if (!present) mambo = Native950DndHerbyWerby.spawnAt(PAPA_MAMBO, MAMBO_TILE, 0);
        }
    }
    public void worldCleared() { mambo = null; Native950HerbloreHabitat.reset(); }

    // ------------------------------------------------------------------ catching hooks (Native950HunterTraps)

    /** Juju-dependent jadinkos only spring a marasamaw plant while the vine blossoms are potioned. */
    static boolean catchable(Native950HunterCreatures.Row row) {
        if (row == null) return true;
        for (String n : JUJU_NEEDED) if (n.equalsIgnoreCase(row.name)) return jujuActive();
        return true;
    }
    static boolean jujuActive() { return jujuUntil >= 0 && worldTick < jujuUntil; }

    /** A jadinko came out of a marasamaw plant: the week's collection. */
    static void caught(Player p, String name) {
        if (p == null || name == null) return;
        String kind = name.replace(" jadinko", "");
        Native950AchievementEvents.jadinko(p,kind);
        for (int i = 0; i < REGULAR.length; i++) if (REGULAR[i].equalsIgnoreCase(kind)) { mark(p, "jadinko.regular", i); break; }
        for (int i = 0; i < GOD.length; i++) if (GOD[i].equalsIgnoreCase(kind)) { mark(p, "jadinko.god", i); break; }
        if (regularComplete(p) && Native950Dnd.get(p, "jadinko.told", Long.MIN_VALUE) != week()) {
            Native950Dnd.put(p, "jadinko.told", week());
            p.sendMessage("<col=00ff00>Papa Mambo would like a word: you have caught one of each jadinko this week.</col>");
        }
        Native950DndTrackerVars.refresh(p);
    }

    static long week() { return Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, Native950Dnd.now()); }
    static int bits(Player p, String key) { return Native950Dnd.get(p, key + ".week", Long.MIN_VALUE) == week() ? (int) Native950Dnd.get(p, key) : 0; }
    static void mark(Player p, String key, int bit) {
        int now = bits(p, key) | (1 << bit);
        Native950Dnd.put(p, key + ".week", week()); Native950Dnd.put(p, key, now);
    }
    static int regular(Player p) { return bits(p, "jadinko.regular"); }
    static int god(Player p) { return bits(p, "jadinko.god"); }
    static boolean regularComplete(Player p) { return regular(p) == (1 << REGULAR.length) - 1; }
    static boolean godComplete(Player p) { return god(p) == (1 << GOD.length) - 1; }
    static boolean claimed(Player p, String what) { return Native950Dnd.get(p, "jadinko." + what, Long.MIN_VALUE) == week(); }
    /** 16096: 0 still catching, 1 all caught and unclaimed, 3 claimed (script 7362's three messages). */
    static int regularState(Player p) { return !regularComplete(p) ? 0 : claimed(p, "claimedRegular") ? 3 : 1; }
    /** 16127: 0 still catching, 1 caught and unclaimed, 4 claimed. */
    static int godState(Player p) { return !godComplete(p) ? 0 : claimed(p, "claimedGod") ? 4 : 1; }

    static double rewardXp(int level) { return 2.0 * level * level - 4.0 * level + 200.0; }

    // ------------------------------------------------------------------ Papa Mambo

    public boolean handlesNpc(Player p, NPC n, int option) { return n != null && n.getId() == PAPA_MAMBO && option == 1; }

    public void interactNpc(Player p, NPC n, int option) {
        List<Step> talk;
        if (regularComplete(p) && !claimed(p, "claimedRegular")) {
            talk = steps(say(PAPA_MAMBO, "Ah! You've caught every kind of jadinko this week. Papa Mambo keeps his promises - what have you learned?"),
                    Native950Dnd.chooseSkill("Choose your experience", new int[]{Skills.FARMING, Skills.HUNTER, Skills.HERBLORE}, skill -> claimRegular(p, skill)));
        } else if (regularComplete(p) && godComplete(p) && !claimed(p, "claimedGod")) {
            talk = steps(say(PAPA_MAMBO, "And the god jadinkos too! The spirits are pleased. Choose again, friend."),
                    Native950Dnd.chooseSkill("Choose your experience", new int[]{Skills.FARMING, Skills.HUNTER, Skills.HERBLORE}, skill -> claimGod(p, skill)));
        } else {
            talk = Native950HabitatFeatures.introduction(p,n);
        }
        Native950Dnd.talk(p, n, talk);
    }

    boolean claimRegular(Player p, int skill) {
        if (!regularComplete(p) || claimed(p, "claimedRegular")) return false;
        int piece = Native950BossRandom.live().chance(0.5D) ? ROBES : LEGS;
        Native950Dnd.put(p, "jadinko.claimedRegular", week());
        Native950Dnd.use(p, DND, Native950Dnd.Period.WEEKLY);
        double got = p.getSkills().addNative950RewardXp(skill, rewardXp(p.getSkills().getLevelForXp(skill)));
        Native950Dnd.give(p, piece, 1);
        p.sendMessage(String.format(java.util.Locale.ROOT, "Papa Mambo teaches you %,.1f %s XP and hands you a piece of witchdoctor camouflage.", got, Native950Dnd.skillName(skill)));
        Native950DndTrackerVars.refresh(p);
        return true;
    }

    boolean claimGod(Player p, int skill) {
        if (!regularComplete(p) || !claimed(p, "claimedRegular") || !godComplete(p) || claimed(p, "claimedGod")) return false;
        Native950Dnd.put(p, "jadinko.claimedGod", week());
        double got = p.getSkills().addNative950RewardXp(skill, rewardXp(p.getSkills().getLevelForXp(skill)) / 2.0);
        if (!owns(p, MASK)) Native950Dnd.give(p, MASK, 1);
        p.sendMessage(String.format(java.util.Locale.ROOT, "Papa Mambo teaches you another %,.1f %s XP.", got, Native950Dnd.skillName(skill)));
        Native950DndTrackerVars.refresh(p);
        return true;
    }

    static boolean owns(Player p, int id) {
        if (Native950Dnd.carried(p, id) > 0) return true;
        if (p.getEquipment() != null) for (com.rs.game.item.Item it : p.getEquipment().getItems().getItems()) if (it != null && it.getId() == id) return true;
        return p.getBank() != null && p.getBank().getItem(id) != null;
    }

    // ------------------------------------------------------------------ juju on the vine blossoms

    public boolean acceptsObject(Player p, WorldObject o, int option) { return o != null && option == 1 && (isBlossom(o.getId())||Native950HabitatFeatures.actual(o)); }
    public void useObject(Player p, WorldObject o, int option) { if(Native950HabitatFeatures.actual(o))Native950HabitatFeatures.open(p,o);else addPotion(p, o, -1, -1); }
    public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { return o != null && isBlossom(o.getId()) && isJuju(itemId); }
    public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) { addPotion(p, o, slot, itemId); }

    static boolean isBlossom(int id) { for (int b : VINE_BLOSSOMS) if (b == id) return true; return false; }
    static boolean isJuju(int id) {
        if (id == 20043) return true; // Existing tutorial potion compatibility.
        Native950HerbloreDoses.Chain c = Native950HerbloreDoses.chain(id);
        return c != null && ("Juju hunter".equals(c.family) || "Juju hunter flask".equals(c.family));
    }

    /** One exact dose affects every Anachronia vine blossom for ten minutes. */
    boolean addPotion(Player p, WorldObject blossom, int selected, int selectedId) {
        if (!potionReady(p, blossom)) return false;
        if (selected < 0) {
            for (int slot = 0; slot < 28; slot++) {
                com.rs.game.item.Item item = p.getInventory().getItem(slot);
                if (item != null && isJuju(item.getId()) && Native950QuestExchange.ordinary(item)) {
                    selected = slot; selectedId = item.getId(); break;
                }
            }
        }
        if (selected < 0 || selected >= 28 || !isJuju(selectedId)) {
            p.sendMessage("You need a juju hunter potion to add to the vine blossom."); return false;
        }
        Native950HerbloreDoses.Chain chain = Native950HerbloreDoses.chain(selectedId);
        int next = selectedId == 20043 ? 20024 : Native950HerbloreDoses.doses(selectedId) > 1
                ? chain.at(Native950HerbloreDoses.doses(selectedId) - 1) : chain.empty;
        com.rs.game.item.Item[] result = next == 0 ? new com.rs.game.item.Item[0]
                : new com.rs.game.item.Item[]{new com.rs.game.item.Item(next)};
        final Object action = p.getActionManager().getAction();
        return Native950QuestExchange.exchangeSlot(p, selected, selectedId, result, () -> jujuUntil,
                () -> potionReady(p, blossom) && p.getActionManager().getAction() == action, () -> {
                    jujuUntil = tick + JUJU_TICKS;
                    p.setNextAnimation(new Animation(2288));
                    p.sendMessage("You pour a dose of juju hunter potion onto the vine blossom. The jadinkos of Anachronia stir.");
                });
    }
    private boolean potionReady(Player p, WorldObject blossom) {
        return Native950QuestExchange.ready(p) && Native950RunecraftingBow.free(p)
                && blossom != null && isBlossom(blossom.getId()) && Native950Woodcutting.current(blossom)
                && Native950Woodcutting.inReach(p, blossom);
    }

    /** A weekly reset token for Jadinko hunting: the week's collection starts again. */
    static void tokenReset(Player p) {
        Native950Dnd.put(p, "jadinko.regular", 0); Native950Dnd.put(p, "jadinko.god", 0);
        Native950Dnd.put(p, "jadinko.claimedRegular", 0); Native950Dnd.put(p, "jadinko.claimedGod", 0);
        Native950DndTrackerVars.refresh(p);
    }

    public String describe(Player p) { return "Jadinko hunting: regular " + Integer.toBinaryString(regular(p)) + " god " + Integer.toBinaryString(god(p)) + (jujuActive() ? " (juju)" : ""); }
}
