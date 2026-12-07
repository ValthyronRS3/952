package com.rs.game.player.client;

import com.rs.cache.Cache;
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
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.*;

/**
 * Necromancy (skill 28): the Soul forge, unensouled bar smelting, ghostly ink and ritual candle
 * crafting, and the City of Um population that supplies them.
 *
 * <p>Everything here runs on the existing surfaces - the production Make-X menu, the forge
 * screen, NPC dialogues and the {@link Native950Interactions} router - and on the original
 * {@code ActionManager}, {@code Native950Skilling} transactions and {@code Skills.addXp}.
 * Rituals live in {@link Native950Rituals}; conjures in {@link Native950Conjures}.</p>
 *
 * <p>Wiki: Necromancy; Soul forge; Death guard; Skull lantern; Deathwarden robe armour;
 * Deathdealer robe armour; Lesser unensouled bar; Regular ghostly ink; Regular ritual candle;
 * Soul Supplies; Kili. Cache evidence per value: reports/necromancy.md.</p>
 */
public final class Native950Necromancy {
    /** City of Um scenery, all pinned in necromancy-fourthpass-950.properties. */
    public static final int SOUL_FORGE = 127311, SOUL_FURNACE = 127312, SOUL_ANVIL = 127313;
    /** Ritual-site scenery: the pedestal and platform are multi-objects driven by varbits. */
    public static final int PEDESTAL_MULTI = 127375, PEDESTAL_BASE = 127319;
    public static final int PLATFORM_MULTI = 127314, PLATFORM_START = 127315, PLATFORM_ACTIVE = 127316;
    public static final int PEDESTAL_FIRST = 127320, PEDESTAL_LAST = 127368, PEDESTAL_ECTOPLASM = 128807;
    public static final int WELL_OF_SOULS = 127273, RITUAL_CHEST = 127317, FOCUS_STORAGE = 127318;
    /** Um landmarks used by the {@code ;;nxt} routes. */
    public static final WorldTile RITUAL_SITE = new WorldTile(1038, 1773, 1);
    public static final WorldTile UM_SMITHY = new WorldTile(1146, 1808, 1);

    private static Object store;
    private static List<Spawn> spawns;
    private static final List<NPC> population = new ArrayList<NPC>();

    private Native950Necromancy() { }

    /** Verifies every pinned Necromancy identity and that the decoded tables are complete. */
    public static void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        Native950NecromancyAssets.verifyAll();
        int upgrades = Native950NecromancyAssets.forgeUpgrades().size();
        if (upgrades != 71)
            throw new IllegalStateException("Unexpected 950 Soul-forge upgrade count: " + upgrades);
        if (Native950NecromancyAssets.unensouledBars().size() != 3)
            throw new IllegalStateException("Unexpected 950 unensouled bar count");
        if (Native950NecromancyAssets.inksAndCandles().size() != 5)
            throw new IllegalStateException("Unexpected 950 ghostly ink/candle count");
        if (Native950NecromancyAssets.components().size() != 29)
            throw new IllegalStateException("Unexpected 950 ritual component count");
        Native950Rituals.verifyCacheBindings();
        spawns();
    }

    // ------------------------------------------------------------------ object routing

    /** True when this object option belongs to Necromancy. */
    public static boolean accepts(WorldObject object, int option) {
        if (object == null || option < 1 || option > 5 || Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        int id = object.getId();
        if (id == SOUL_FORGE) return option == 1 && Native950NecromancyAssets.object(id);
        if (isPedestal(id)) return option >= 1 && option <= 5 && Native950NecromancyAssets.object(id);
        if (Native950NecromancyUngael.isPedestal(id)) return option >= 1 && option <= 5; // SKILLS11P2 necromancy: Ungael ritual site
        if (Native950NecromancyUngael.isPlatform(id)) return option >= 1 && option <= 2; // SKILLS11P2 necromancy: Ungael ritual site
        if (isPlatform(id)) return option >= 1 && option <= 2 && Native950NecromancyAssets.object(id);
        if (id == WELL_OF_SOULS) return option >= 1 && option <= 2 && Native950NecromancyAssets.object(id);
        if (id == RITUAL_CHEST) return option == 1 && Native950NecromancyAssets.object(id);
        if (id == FOCUS_STORAGE) return option == 1 && Native950NecromancyAssets.object(id); // SKILLS11 necromancy
        if (Native950NecromancyCave.accepts(id, option)) return true; // SKILLS11 necromancy: troll cave
        return false;
    }
    public static boolean isPedestal(int id) {
        return id == PEDESTAL_MULTI || id == PEDESTAL_BASE || id == PEDESTAL_ECTOPLASM
                || (id >= PEDESTAL_FIRST && id <= PEDESTAL_LAST)
                || id == 52843 || id == 52844 || id == 131617; // SKILLS11 necromancy: lost things, spectral lens
    }
    public static boolean isPlatform(int id) {
        return id == PLATFORM_MULTI || id == PLATFORM_START || id == PLATFORM_ACTIVE;
    }
    /** The Soul forge's own furnace also smelts unensouled bars; so does every ordinary furnace. */
    public static boolean isFurnace(WorldObject object) {
        return object != null && (Native950Smelting.isFurnace(object)
                || (object.getId() == SOUL_FURNACE && Native950NecromancyAssets.object(SOUL_FURNACE)));
    }
    public static boolean inReach(Player player, WorldObject object) {
        return player != null && player.isNative950() && object != null
                && Native950Mining.current(object) && Native950Mining.inReach(player, object);
    }

    /** Dispatches a routed Necromancy object option. Returns false when nothing was opened. */
    public static boolean object(Player player, WorldObject object, int option, Native950ProductionMenu menu) {
        if (!accepts(object, option) || !inReach(player, object)) return false;
        int id = object.getId();
        if (id == SOUL_FORGE) { menu.openChoices("Upgrade equipment", forgeChoices(player, object)); return true; }
        // SKILLS11P2 necromancy: each ritual site keeps its own layout; using one makes it the active site.
        if (Native950NecromancyUngael.isSiteObject(id)) {
            String refusal = Native950NecromancyUngael.accessRefusal(player);
            if (refusal != null) { player.sendMessage(refusal); return true; }
            if (!Native950NecromancyUngael.enter(player, Native950NecromancyUngael.UNGAEL)) return true;
            return Native950NecromancyUngael.isPedestal(id) ? Native950Rituals.pedestal(player, object, option, menu)
                    : Native950Rituals.platform(player, object, option);
        }
        if ((isPedestal(id) || isPlatform(id)) && !Native950NecromancyUngael.enter(player, Native950NecromancyUngael.UM)) return true;
        if (isPedestal(id)) return Native950Rituals.pedestal(player, object, option, menu);
        if (isPlatform(id)) return Native950Rituals.platform(player, object, option);
        if (id == WELL_OF_SOULS) return Native950Rituals.well(player, option, menu);
        if (id == RITUAL_CHEST) return Native950Rituals.chest(player, menu);
        if (id == FOCUS_STORAGE) return Native950NecromancyStorage.openStorage(player, menu);
        if (Native950NecromancyCave.accepts(id, option)) return Native950NecromancyCave.enter(player, object);
        return false;
    }

    // ------------------------------------------------------------------ production menus

    /** Death Skull, Deathwarden and Deathdealer upgrades offered by the Soul forge. */
    public static List<Native950ProductionMenu.Choice> forgeChoices(final Player player, WorldObject forge) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        if (!inReach(player, forge)) return list;
        list.add(Native950NexusCrafting.choice(player,forge));
        final WorldObject captured = new WorldObject(forge);
        for (final Native950Production.Recipe recipe : Native950NecromancyAssets.forgeUpgrades())
            list.add(new Native950ProductionMenu.Choice(recipe.productName() + " ("
                    + Skills.SKILL_NAME[recipe.skill] + " " + recipe.level + ")", recipe,
                    new java.util.function.IntConsumer() {
                        public void accept(int batches) {
                            // SKILLS11P2 necromancy: Kili's tier tasks / Kili Row / The Spirit of War (coded, open while not native).
                            String kili = Native950NecromancyKili.refusal(player, recipe.produced()[0].getId());
                            if (kili != null) { player.sendMessage(kili); return; }
                            start(player, captured, recipe, batches);
                        }
                    }));
        return list;
    }

    /** Unensouled bars, offered wherever the player can smelt. */
    public static List<Native950ProductionMenu.Choice> barChoices(final Player player, WorldObject furnace) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        if (player == null || !player.isNative950() || !isFurnace(furnace) || !inReach(player, furnace)) return list;
        final WorldObject captured = new WorldObject(furnace);
        for (final Native950Production.Recipe recipe : Native950NecromancyAssets.unensouledBars()) {
            final int necromancy = Native950NecromancyAssets.necromancyLevel(recipe);
            list.add(new Native950ProductionMenu.Choice(recipe.productName() + " (Necromancy " + necromancy + ")",
                    recipe, new java.util.function.IntConsumer() {
                        public void accept(int batches) {
                            if (refuseLevel(player, necromancy)) return;
                            start(player, captured, recipe, batches);
                        }
                    }));
        }
        return list;
    }

    /** Ghostly ink and ritual candles; opened from the necroplasm "Craft" backpack option. */
    public static List<Native950ProductionMenu.Choice> craftChoices(final Player player) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        if (player == null || !player.isNative950()) return list;
        for (final Native950Production.Recipe recipe : Native950NecromancyAssets.inksAndCandles())
            list.add(new Native950ProductionMenu.Choice(recipe.productName() + " (level " + recipe.level + ")",
                    recipe, new java.util.function.IntConsumer() {
                        public void accept(int batches) {
                            player.getActionManager().setAction(new Native950ProductionAction(recipe, batches));
                        }
                    }));
        return list;
    }

    /** The necroplasm "Craft" backpack option opens the ink and candle menu. */
    public static boolean backpackCraft(Player player, int itemId, String option) {
        if (player == null || !player.isNative950() || !"Craft".equalsIgnoreCase(option)) return false;
        return itemId == 55599 || itemId == 55600 || itemId == 55601;
    }

    static boolean refuseLevel(Player player, int necromancy) {
        if (necromancy <= 0 || player.getSkills().getLevelForXp(Skills.NECROMANCY) >= necromancy) return false;
        player.sendMessage("You need Necromancy level " + necromancy + " to bind a soul into that bar.");
        return true;
    }

    static boolean start(final Player player, final WorldObject station,
            Native950Production.Recipe recipe, int quantity) {
        if (player == null || recipe == null || quantity < 1 || quantity > 10000) return false;
        player.setNextFaceWorldTile(station);
        return player.getActionManager().setAction(new Native950ProductionAction(recipe, quantity) {
            @Override protected boolean environment(Player acting) { return inReach(acting, station); }
            @Override protected boolean complete(Player acting) {
                boolean made = super.complete(acting);
                if (made) Native950NecromancyCrafted.recordForge(acting, recipe);
                return made;
            }
        });
    }

    // ------------------------------------------------------------------ City of Um population

    /** One authored spawn row: an NPC identity and the tile it stands on. */
    public static final class Spawn {
        public final int npcId, x, y, plane, wander;
        public final String name;
        Spawn(int npcId, int x, int y, int plane, int wander, String name) {
            this.npcId = npcId; this.x = x; this.y = y; this.plane = plane; this.wander = wander; this.name = name;
        }
    }

    /** Spawn rows from {@code resources/native950/necromancy-spawns-950.tsv}, validated. */
    public static synchronized List<Spawn> spawns() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        if (store == Cache.STORE && spawns != null) return spawns;
        List<Spawn> list = new ArrayList<Spawn>();
        try (InputStream in = Native950Necromancy.class
                .getResourceAsStream("/native950/necromancy-spawns-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing 950 Necromancy spawn table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            for (String line; (line = reader.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] cell = line.split("\t");
                if (cell.length < 6) throw new IllegalStateException("Malformed Necromancy spawn row: " + line);
                int npcId = Integer.parseInt(cell[0]), x = Integer.parseInt(cell[1]),
                        y = Integer.parseInt(cell[2]), plane = Integer.parseInt(cell[3]),
                        wander = Integer.parseInt(cell[4]);
                if ((!Native950NecromancyAssets.npc(npcId) && !Lenient952.lenient()) || plane < 0 || plane > 3 || wander < 0 || wander > 8
                        || x < 1 || y < 1 || x > 16383 || y > 16383)
                    throw new IllegalStateException("Invalid Necromancy spawn row: " + line);
                NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(npcId);
                if (definition == null || !cell[5].equals(definition.name)) {
                    if (Lenient952.dropRow("Necromancy", line, definition == null ? null : definition.name)) continue;
                    throw new IllegalStateException("Necromancy spawn name drifted: " + line);
                }
                list.add(new Spawn(npcId, x, y, plane, wander, cell[5]));
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        store = Cache.STORE;
        spawns = Collections.unmodifiableList(list);
        return spawns;
    }

    /**
     * Places the whole City of Um population at once, regardless of which regions are loaded.
     * Every id is {@code UNVERIFIABLE} in the shared id-validity table (it is 950-only content the
     * 910 tables never knew), so each is created through {@code NPC.createNative950Diagnostic} -
     * the same route the familiar framework uses - and handed to
     * {@code Native950World.addAuthoredNpc}, the world's authored-population channel, which
     * records it as authored 950-native content rather than a 910 data row and registers it with
     * the live combat loop through the Necromancy training profiles. World thread only.
     *
     * <p>The live server reaches this content through {@link #populateRegion(int)} instead, which
     * the region drain calls as each map region finishes loading; this whole-map form stays for the
     * acceptance harness, which has no loaded regions to drive it.</p>
     */
    public static int spawnPopulation() {
        int placed = 0;
        for (Spawn spawn : spawns()) if (place(spawn)) placed++;
        return placed;
    }

    /**
     * The live hook: {@code Native950World.drainSpawnRegions} calls this once per region whose map
     * has just finished loading, beside the Archaeology and Invention starter placements, so the
     * City of Um fills in when a character actually reaches it and fills in again after the roster
     * is torn down and the regions are re-announced. It is inside the data-spawn drain, so it obeys
     * the same {@code valthyron952.npcSpawns} switch as every other world population.
     */
    public static int populateRegion(int regionId) {
        if (regionId < 0 || regionId > 65535 || Cache.STORE == null || !Cache.isFlatReadOnly()) return 0;
        int placed = 0;
        for (Spawn spawn : spawns())
            if (((spawn.x >> 6) << 8) + (spawn.y >> 6) == regionId && place(spawn)) placed++;
        if (placed > 0)
            System.out.println("[Valthyron952] region " + regionId + ": " + placed
                    + " authored City of Um creatures placed");
        return placed;
    }

    /**
     * Places one authored spawn through the world's authored-population channel, which records it
     * as authored 950-native content rather than a 910 data row. Already-present rows are skipped,
     * so a second call over the same region is a no-op. World thread only.
     */
    private static boolean place(Spawn spawn) {
        forget();
        if (find(spawn) != null) return false;
        try {
            NPC npc = NPC.createNative950Diagnostic(spawn.npcId, new WorldTile(spawn.x, spawn.y, spawn.plane));
            Native950World.getInstance().addAuthoredNpc(npc, combatProfile(spawn.npcId), spawn.wander);
            population.add(npc);
            return true;
        } catch (RuntimeException unavailable) {
            System.out.println("[Valthyron952] Necromancy spawn refused " + spawn.npcId + ": "
                    + unavailable.getMessage());
            return false;
        }
    }

    /** Drops creatures the world has already removed, so the tracking list cannot grow forever. */
    private static void forget() {
        for (java.util.Iterator<NPC> each = population.iterator(); each.hasNext(); )
            if (each.next().hasFinished()) each.remove();
    }
    /**
     * A Necromancy-owned combat profile for a creature the shared catalogue refuses, read from
     * {@code resources/native950/necromancy-npc-combat-950.tsv}. Every value the cache also
     * stores (attack rate 14, armour 2865, max hit 641/643, accuracy 29/4, affinities 2849..2852,
     * combat class 26, weakness 2848) is re-read here and the wiki row must agree with it, so a
     * changed definition silently loses its profile rather than fighting with the wrong numbers.
     */
    public static synchronized Native950NpcCombatProfile combatProfile(int npcId) {
        Map<Integer, int[]> rows = combatRows();
        int[] row = rows.get(npcId);
        if (row == null || !Native950NecromancyAssets.npc(npcId)) return null;
        NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(npcId);
        if (definition == null || definition.name == null || definition.transformTo != null) return null;
        Integer speed = parameter(definition, 14), armour = parameter(definition, 2865);
        Integer melee = parameter(definition, 641), ranged = parameter(definition, 643);
        Integer accuracy = parameter(definition, 29);
        if (accuracy == null) accuracy = parameter(definition, 4);
        Integer combatClass = parameter(definition, 26), weakness = parameter(definition, 2848);
        int maxHit = melee != null ? melee : ranged != null ? ranged : -1;
        // row = {lifePoints, attack, defence, maxHitLifePoints, speed, armour, deathTicks, respawnTicks}
        if (speed == null || speed != row[4] || armour == null || armour != row[5]
                || maxHit < 0 || maxHit != row[3] * 10) return null;
        int[] affinities = new int[4];
        for (int slot = 0; slot < 4; slot++) {
            Integer value = parameter(definition, 2849 + slot);
            affinities[slot] = value == null ? -1 : value;
        }
        return new Native950NpcCombatProfile(npcId, definition.size, definition.combatLevel, row[0] / 10,
                row[1], row[2], row[3], row[4], row[6], row[7], -1, -1, -1,
                (int) Math.round((accuracy == null ? 0 : accuracy) / 10.0D), (int) Math.round(armour / 10.0D),
                definition.name, true, accuracy != null, true, 0, armour,
                accuracy == null ? 0 : accuracy, combatClass == null ? 0 : combatClass,
                weakness == null ? -1 : weakness, affinities);
    }
    private static Integer parameter(NPCDefinitions definition, int key) {
        Object value = definition.clientScriptData == null ? null : definition.clientScriptData.get(key);
        return value instanceof Integer ? (Integer) value : null;
    }
    private static Map<Integer, int[]> combatRows;
    static synchronized Map<Integer, int[]> combatRows() {
        if (combatRows != null) return combatRows;
        Map<Integer, int[]> rows = new LinkedHashMap<Integer, int[]>();
        try (InputStream in = Native950Necromancy.class
                .getResourceAsStream("/native950/necromancy-npc-combat-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing 950 Necromancy creature table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            for (String line; (line = reader.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] cell = line.split("\t");
                if (cell.length < 10) throw new IllegalStateException("Malformed creature row: " + line);
                int[] row = new int[8];
                for (int at = 0; at < 8; at++) row[at] = Integer.parseInt(cell[at + 2]);
                if (row[0] < 10 || row[0] % 10 != 0 || row[1] < 1 || row[1] > 200 || row[2] < 1 || row[2] > 200
                        || row[3] < 0 || row[4] < 1 || row[4] > 20 || row[5] < 0 || row[6] < 1 || row[7] < 1)
                    throw new IllegalStateException("Invalid creature row: " + line);
                rows.put(Integer.parseInt(cell[0]), row);
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        combatRows = Collections.unmodifiableMap(rows);
        return combatRows;
    }

    private static NPC find(Spawn spawn) {
        for (NPC npc : population)
            if (!npc.hasFinished() && npc.getId() == spawn.npcId && npc.getX() == spawn.x && npc.getY() == spawn.y)
                return npc;
        return null;
    }
    /** Removes every NPC this class placed; used by acceptance fixtures. */
    public static void clearPopulation() {
        for (NPC npc : new ArrayList<NPC>(population)) {
            Native950World.getInstance().removeAuthoredNpc(npc);
            if (!npc.hasFinished()) World.removeNative950Npc(npc);
        }
        population.clear();
    }

    // ------------------------------------------------------------------ NPC dialogues

    public static boolean handlesNpc(NPC npc, int option) {
        if (npc == null || option < 1 || option > 5 || Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        // SKILLS11 necromancy: ritual disturbances and deathshead moths are this skill's own creatures.
        if (Native950NecromancyDisturbances.handles(npc) || Native950NecromancyMoth.handles(npc)) return true;
        if (Native950Selene.handles(npc,option)) return true;
        int id = npc.getId();
        if (id != 30306 && id != 30308 && id != 30314) return false;
        if (!Native950NecromancyAssets.npc(id)) return false;
        String label = npc.getNative950MenuOption(option);
        return "Talk to".equalsIgnoreCase(label) || "Trade".equalsIgnoreCase(label)
                || "Collect free supplies".equalsIgnoreCase(label);
    }

    /** Lupe sells Soul Supplies, Sostratus the starter kit, Kili explains the Soul forge. */
    public static boolean interactNpc(Player player, NPC npc, int option, Native950ProductionMenu menu) {
        if (!handlesNpc(npc, option) || player == null || !player.isNative950()) return false;
        if (Native950NecromancyDisturbances.handles(npc)) return Native950NecromancyDisturbances.interact(player, npc, option, menu);
        if (Native950NecromancyMoth.handles(npc)) return Native950NecromancyMoth.interact(player, npc, option);
        if (Native950Selene.handles(npc,option)) { Native950Selene.open(player,npc); return true; }
        int id = npc.getId();
        // SKILLS11P2 necromancy: Lupe's weekly "Collect free supplies" (wiki: Lupe #Underworld achievement rewards).
        if (id == 30306 && "Collect free supplies".equalsIgnoreCase(npc.getNative950MenuOption(option))) { Native950NecromancyLupe.collect(player); return true; }
        if (id == 30306) { menu.openChoices("Soul Supplies", shopChoices(player)); return true; }
        if (id == 30314) return Native950Rituals.starterKit(player);
        player.sendMessage("Kili: bring me your Death Skull gear and ensouled materials at the soul forge,");
        player.sendMessage("and I will upgrade it. The forge is the anvil beside the furnace.");
        player.sendMessage("Ensoul bars, cloth and thread at the ritual site; smelt unensouled bars at any furnace.");
        return true;
    }

    /** The Soul Supplies stock (wiki: Soul Supplies). Prices are the shop's, paid in coins. */
    public static List<Native950ProductionMenu.Choice> shopChoices(final Player player) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        for (final int[] row : STOCK) {
            if (!Native950NecromancyAssets.item(row[0])) continue;
            final ItemDefinitions definition = ItemDefinitions.getItemDefinitions(row[0]);
            list.add(new Native950ProductionMenu.Choice(definition.getName() + " (" + row[1] + " coins)",
                    new java.util.function.IntConsumer() {
                        public void accept(int amount) { buy(player, row[0], row[1], amount); }
                    }));
        }
        Native950NecromancyLupe.shopChoices(player, list); // SKILLS11P2 necromancy: Grimoire 3 bucket of slime stock
        return list;
    }
    /** itemId, price. Wiki: Soul Supplies. */
    private static final int[][] STOCK = {
            {55634, 3}, {55594, 3}, {55598, 3}, {55336, 10}, {55337, 10},
            {55338, 20}, {55339, 40}, {55340, 80}};

    static void buy(Player player, int itemId, int price, int amount) {
        if (player == null || !player.isNative950() || amount < 1 || amount > 10000) return;
        if (!Native950NecromancyAssets.item(itemId)) return;
        long cost = (long) price * amount;
        if (cost > Integer.MAX_VALUE) { player.sendMessage("That is more than you can carry the coins for."); return; }
        if (!Native950Skilling.exchange(player, new Item[]{new Item(995, (int) cost)},
                new Item[]{new Item(itemId, amount)})) {
            player.sendMessage("You need " + cost + " coins and room in your backpack for that.");
            return;
        }
        Native950AchievementEvents.mark(player,3377,0);
        player.sendMessage("You buy " + amount + " x " + ItemDefinitions.getItemDefinitions(itemId).getName()
                + " for " + cost + " coins.");
    }

    // ------------------------------------------------------------------ per-player tick

    public static void tick(Player player) {
        if (player == null || !player.isNative950()) return;
        registerPending();
        Native950Rituals.tick(player);
        Native950Conjures.tick(player);
    }

    /**
     * Region collision can still be loading when a creature is placed, and the combat loop
     * refuses a fighter whose footprint is not yet clear. Retry until it takes, so a troll that
     * spawned before its region finished loading still becomes attackable.
     */
    static void registerPending() {
        if (population.isEmpty()) return;
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        if (combat == null) return;
        for (NPC npc : population) {
            if (npc.hasFinished() || combat.supports(npc)) continue;
            Native950NpcCombatProfile profile = combatProfile(npc.getId());
            if (profile == null) continue;
            World.getRegion(npc.getRegionId(), true);
            combat.register(npc, profile);
        }
    }
    public static void onLogout(Player player) {
        Native950Conjures.onLogout(player);
        Native950Rituals.onLogout(player); // SKILLS11 necromancy: quit the ritual, clear disturbances
        Native950NecromancyMoth.onLogout(player);
    }

    /** True when the object's definition still carries the option label this code expects. */
    static boolean hasOption(int objectId, int option, String expected) {
        ObjectDefinitions definition = ObjectDefinitions.getObjectDefinitions(objectId);
        if (definition == null || definition.options == null || option < 1 || option > definition.options.length)
            return false;
        return expected.equalsIgnoreCase(definition.options[option - 1]);
    }
}
