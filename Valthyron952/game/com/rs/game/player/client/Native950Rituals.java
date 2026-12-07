package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.*;

/**
 * The Um ritual site: glyph drawing, light placement, focus objects, the channelled ritual and
 * the Well of Souls counter.
 *
 * <p><b>Surface.</b> Retail drives rituals from a dedicated interface and from per-player glyph
 * and light-source spot creatures; neither is bound on this server (audit C-2). Everything below
 * therefore runs through the pedestal's own four cache options - the multi-object 127375 at
 * (1038,1776,1) shows 127319 "Place focus / Repair all / Check durability all / Clear site" - and
 * the platform 127314 at (1038,1770,1), which shows 127315 "Start ritual" and 127316 "Quit
 * ritual". Glyph and light slots are saved server-side state rather than scene creatures.</p>
 *
 * <p><b>Mechanics (wiki: Rituals).</b> Site tier 1 holds 5 glyphs and 4 lights, tier 2 (level 60)
 * 7 and 6, tier 3 (level 90) 11 and 10. Starting a ritual degrades every component the ritual
 * uses by one durability; components the ritual does not use never degrade. 10 % of the ritual's
 * experience is divided evenly over its progress ticks, each instalment floored to 0.1, and the
 * remaining 90 % is paid on completion. One progress tick is two game ticks. Quitting, or walking
 * away, keeps the degradation and loses the focus. Multiply glyphs raise the output, Speed glyphs
 * shorten the ritual to a floor of half its length.</p>
 */
public final class Native950Rituals {
    /** Site capacity by tier (Rituals#Ritual sites). */
    public static final int[] GLYPH_SPOTS = {0, 5, 7, 11}, LIGHT_SPOTS = {0, 4, 6, 10};
    /** One progress tick is two game ticks (Rituals#Ritual ticks). */
    public static final int GAME_TICKS_PER_PROGRESS = 2;
    /** The Well of Souls holds eighteen bits of souls. */
    public static final int MAX_SOULS = 262143;
    /** Speed glyphs cannot take more than half of a ritual's duration. */
    public static final double MAX_SPEED_REDUCTION = 0.50D;

    private static final Object KEY = new Object();
    private static Object store;
    private static List<Ritual> rituals;

    private Native950Rituals() { }

    // ------------------------------------------------------------------ ritual table

    /** One (ritual, focus) row of {@code resources/native950/necromancy-rituals-950.tsv}. */
    public static final class Ritual {
        public final String name;
        public final int level, tier, pedestal, focusItem, focusAmount, outputItem, outputAmount,
                souls, ectoplasm, gameTicks;
        public final double xp;
        /** Glyph name to the number of active copies the ritual needs. */
        public final Map<String, Integer> glyphs;
        /** SKILLS11 necromancy: the output never multiplies (optional TSV column 14 "fixed"). */
        public boolean fixedOutput;
        Ritual(String name, int level, int tier, int pedestal, int focusItem, int focusAmount,
                int outputItem, int outputAmount, int souls, int ectoplasm, double xp, int gameTicks,
                Map<String, Integer> glyphs) {
            this.name = name; this.level = level; this.tier = tier; this.pedestal = pedestal;
            this.focusItem = focusItem; this.focusAmount = focusAmount; this.outputItem = outputItem;
            this.outputAmount = outputAmount; this.souls = souls; this.ectoplasm = ectoplasm;
            this.xp = xp; this.gameTicks = gameTicks;
            this.glyphs = Collections.unmodifiableMap(new LinkedHashMap<String, Integer>(glyphs));
        }
        public int progressTicks() { return gameTicks / GAME_TICKS_PER_PROGRESS; }
        public int lights() { return LIGHT_SPOTS[tier]; }
        @Override public String toString() { return name + " (" + focusName() + ")"; }
        public String focusName() {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(focusItem);
            return d == null ? Integer.toString(focusItem) : d.getName();
        }
    }

    public static synchronized List<Ritual> rituals() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        if (store == Cache.STORE && rituals != null) return rituals;
        List<Ritual> list = new ArrayList<Ritual>();
        try (InputStream in = Native950Rituals.class
                .getResourceAsStream("/native950/necromancy-rituals-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing 950 Necromancy ritual table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            for (String line; (line = reader.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] cell = line.split("\t");
                if (cell.length < 13) throw new IllegalStateException("Malformed ritual row: " + line);
                int level = Integer.parseInt(cell[1]), tier = Integer.parseInt(cell[2]),
                        pedestal = Integer.parseInt(cell[3]), focus = Integer.parseInt(cell[4]),
                        focusAmount = Integer.parseInt(cell[5]), output = Integer.parseInt(cell[6]),
                        outputAmount = Integer.parseInt(cell[7]), souls = Integer.parseInt(cell[8]),
                        ectoplasm = Integer.parseInt(cell[9]), ticks = Integer.parseInt(cell[11]);
                double xp = Double.parseDouble(cell[10]);
                if (level < 1 || level > 120 || tier < 1 || tier > 3 || focusAmount < 1 || souls < 0
                        || ectoplasm < 0 || xp < 0 || ticks < 2 || ticks % GAME_TICKS_PER_PROGRESS != 0
                        || (output == 0 ? outputAmount != 0 : outputAmount < 1))
                    throw new IllegalStateException("Invalid ritual row: " + line);
                if (!Native950NecromancyAssets.object(pedestal) || !Native950NecromancyAssets.item(focus)
                        || (output != 0 && !Native950NecromancyAssets.item(output)))
                    throw new IllegalStateException("Unpinned ritual identity: " + line);
                if (souls == 0 && output == 0) throw new IllegalStateException("Ritual produces nothing: " + line);
                Map<String, Integer> glyphs = new LinkedHashMap<String, Integer>();
                int total = 0;
                for (String entry : cell[12].split(",")) {
                    int colon = entry.lastIndexOf(':');
                    if (colon < 1) throw new IllegalStateException("Malformed glyph requirement: " + line);
                    String glyph = entry.substring(0, colon).trim();
                    int count = Integer.parseInt(entry.substring(colon + 1).trim());
                    Native950NecromancyAssets.Component component = Native950NecromancyAssets.component(glyph);
                    if (component == null || component.light || count < 1)
                        throw new IllegalStateException("Unknown glyph in ritual row: " + entry);
                    glyphs.put(glyph, count);
                    total += count;
                }
                if (total > GLYPH_SPOTS[tier])
                    throw new IllegalStateException("Ritual needs more glyph spots than its tier has: " + line);
                Ritual row = new Ritual(cell[0], level, tier, pedestal, focus, focusAmount, output,
                        outputAmount, souls, ectoplasm, xp, ticks, glyphs);
                if (cell.length > 13) {
                    if (!"fixed".equals(cell[13].trim())) throw new IllegalStateException("Unknown ritual flag: " + line);
                    row.fixedOutput = true;
                }
                list.add(row);
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        store = Cache.STORE;
        rituals = Collections.unmodifiableList(list);
        return rituals;
    }

    public static void verifyCacheBindings() {
        int rows = rituals().size();
        // 50 = one row per (ritual, focus), which is also the number of pedestal transforms the
        // cache holds for each ritual (127320..127368 and 128807); SKILLS11 necromancy adds the three
        // repeatable Miscellaneous rituals on 127375's transforms 52843, 52844 and 131617.
        if (rows != 53) throw new IllegalStateException("Unexpected 950 ritual row count: " + rows);
        for (int object : new int[]{Native950Necromancy.PEDESTAL_MULTI, Native950Necromancy.PEDESTAL_BASE,
                Native950Necromancy.PLATFORM_MULTI, Native950Necromancy.PLATFORM_START,
                Native950Necromancy.PLATFORM_ACTIVE, Native950Necromancy.WELL_OF_SOULS,
                Native950Necromancy.RITUAL_CHEST, Native950Necromancy.FOCUS_STORAGE})
            if (!Native950NecromancyAssets.object(object))
                throw new IllegalStateException("Unpinned ritual-site object " + object);
        // Empty pedestal 127319: [Place focus, -, Repair all, Check durability all, Clear site].
        // With a focus (127320..127368, 128807): [Replace focus, Remove focus, Repair all, ...].
        if (!Native950Necromancy.hasOption(Native950Necromancy.PEDESTAL_BASE, 1, "Place focus")
                || !Native950Necromancy.hasOption(Native950Necromancy.PEDESTAL_BASE, 3, "Repair all")
                || !Native950Necromancy.hasOption(Native950Necromancy.PEDESTAL_BASE, 4, "Check durability all")
                || !Native950Necromancy.hasOption(Native950Necromancy.PEDESTAL_BASE, 5, "Clear site")
                || !Native950Necromancy.hasOption(Native950Necromancy.PEDESTAL_FIRST, 2, "Remove focus")
                || !Native950Necromancy.hasOption(Native950Necromancy.PLATFORM_START, 1, "Start ritual")
                || !Native950Necromancy.hasOption(Native950Necromancy.PLATFORM_ACTIVE, 2, "Quit ritual"))
            throw new IllegalStateException("Ritual-site object options changed in this cache");
    }

    // ------------------------------------------------------------------ per-player state

    /** Saved and live ritual-site state. Bounded; every field is validated on restore. */
    public static final class State {
        public final int[] glyph = new int[GLYPH_SPOTS[3]], glyphDurability = new int[GLYPH_SPOTS[3]];
        public final int[] light = new int[LIGHT_SPOTS[3]], lightDurability = new int[LIGHT_SPOTS[3]];
        public int focusItem, focusAmount, souls, craftedTiers;
        int achievementDisturbances; // Per running ritual; a new ritual resets this, a pause does not.
        public boolean starterKit;
        Ritual active; int remainingProgress, totalProgress; double paid, total, outputBonus;
        // SKILLS11 necromancy: the ritual the focus was placed for, pause/quit state and the
        // disturbance inputs captured when the ritual starts.
        Ritual chosen; WorldTile anchor;
        boolean paused, quitting, collapsing;
        int elapsed; double attraction, protection;
        final Set<Integer> opportunities = new HashSet<Integer>();
        int impGlyph; // SKILLS11P2 necromancy: the imp soul in a box glyph applied to the running ritual (0 = none)
        State() { Arrays.fill(glyph, -1); Arrays.fill(light, -1); }
    }
    static State state(Player player) {
        Object found = player.getTemporaryAttributtes().get(KEY);
        if (found instanceof State) return (State) found;
        State made = new State();
        player.getTemporaryAttributtes().put(KEY, made);
        return made;
    }
    /** The site tier this player's Necromancy level unlocks (Rituals#Ritual sites). */
    public static int siteTier(Player player) {
        int level = player.getSkills().getLevelForXp(Skills.NECROMANCY);
        return Native950NecromancyUngael.siteTier(player, level >= 90 ? 3 : level >= 60 ? 2 : 1); // SKILLS11P2 necromancy: Ungael is fully open
    }
    public static int souls(Player player) { return state(player).souls; }
    /** NECROFEATURES: souls given to the Well of Souls outside a ritual (Austin's ghost impling jar). */
    static int addSouls(Player player, int amount) { State s = state(player); int before = s.souls; s.souls = Math.min(MAX_SOULS, s.souls + Math.max(0, amount)); return s.souls - before; }
    public static boolean channelling(Player player) { return state(player).active != null; }
    /** SKILLS11P2 necromancy: the imp glyph bound to the running ritual (0 = none). */
    static int impGlyph(Player player) { return state(player).impGlyph; }

    private static int activeCount(State state, String name, boolean light) {
        int[] slots = light ? state.light : state.glyph;
        int[] durability = light ? state.lightDurability : state.glyphDurability;
        List<Native950NecromancyAssets.Component> components = Native950NecromancyAssets.components();
        int count = 0;
        for (int slot = 0; slot < slots.length; slot++) {
            if (slots[slot] < 0 || slots[slot] >= components.size() || durability[slot] <= 0) continue;
            if (name == null || components.get(slots[slot]).name.equalsIgnoreCase(name)) count++;
        }
        return count;
    }

    // ------------------------------------------------------------------ pedestal

    /**
     * Pedestal options, in the cache's own order: 1 place/replace focus, 2 remove focus,
     * 3 repair all, 4 check durability all, 5 clear site.
     */
    public static boolean pedestal(Player player, WorldObject pedestal, int option, Native950ProductionMenu menu) {
        State state = state(player);
        if (state.active != null) { player.sendMessage("You cannot change the site while a ritual is running."); return true; }
        switch (option) {
            case 1: menu.openChoices("Ritual site", siteChoices(player, menu)); return true;
            case 2: removeFocus(player); return true;
            case 3:
                if(Native950GameSettings.enabled(player,48015))confirmSiteChange(player,menu,"Repair all ritual components?",()->repairAll(player));
                else repairAll(player);return true;
            case 4: durability(player); return true;
            case 5:
                if(Native950GameSettings.enabled(player,48016))confirmSiteChange(player,menu,"Clear the ritual site and lose its focus?",()->clearSite(player));
                else clearSite(player);return true;
            default: return false;
        }
    }

    private static void confirmSiteChange(Player player,Native950ProductionMenu menu,String title,Runnable action) {
        final int[] expected=snapshot(player);final WorldTile tile=new WorldTile(player);
        menu.openChoices(title,Arrays.asList(new Native950ProductionMenu.Choice("Yes",()->{
            if(!player.isDead()&&!player.hasFinished()&&player.withinDistance(tile,1)
                    &&state(player).active==null&&Arrays.equals(expected,snapshot(player)))action.run();
        }),new Native950ProductionMenu.Choice("No",()->{})));
    }

    /** Takes an unused focus back off the pedestal, into the backpack. */
    public static boolean removeFocus(Player player) {
        State state = state(player);
        if (state.focusItem == 0) { player.sendMessage("There is no focus on the pedestal."); return false; }
        if (!Native950Skilling.hasSpace(player, state.focusItem, state.focusAmount)) {
            player.sendMessage("Make room in your backpack before taking the focus back.");
            return false;
        }
        if (!Native950Skilling.giveItem(player, state.focusItem, state.focusAmount)) return false;
        player.sendMessage("You take " + state.focusAmount + " x "
                + ItemDefinitions.getItemDefinitions(state.focusItem).getName() + " back off the pedestal.");
        abandonFocus(state);
        return true;
    }

    static List<Native950ProductionMenu.Choice> siteChoices(final Player player, final Native950ProductionMenu menu) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        list.add(new Native950ProductionMenu.Choice("Draw a glyph", new Runnable() {
            public void run() { menu.openChoices("Draw a glyph", componentChoices(player, false)); }
        }));
        list.add(new Native950ProductionMenu.Choice("Place a light source", new Runnable() {
            public void run() { menu.openChoices("Place a light source", componentChoices(player, true)); }
        }));
        list.add(new Native950ProductionMenu.Choice("Place a focus", new Runnable() {
            public void run() { menu.openChoices("Place a focus", ritualChoices(player)); }
        }));
        return list;
    }

    static List<Native950ProductionMenu.Choice> componentChoices(final Player player, final boolean light) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        for (final Native950NecromancyAssets.Component component : Native950NecromancyAssets.components()) {
            if (component.light != light) continue;
            list.add(new Native950ProductionMenu.Choice(component.name + " (level " + component.level + ")",
                    new Runnable() { public void run() { place(player, component); } }));
        }
        return list;
    }

    /** Draws a glyph or places a light source into a free spot: level, materials, then experience. */
    public static boolean place(Player player, Native950NecromancyAssets.Component component) {
        if (player == null || !player.isNative950() || component == null) return false;
        State state = state(player);
        if (state.active != null) { player.sendMessage("You cannot change the site while a ritual is running."); return false; }
        // SKILLS11P2 necromancy (pass-1 fix): "Glyphs are boostable" (Glyphs; Zorgoth's ring: Speed III "can be achieved at
        // lower levels using extreme necromancy or other boosts") - the draw checks the current, boostable level.
        if (player.getSkills().getLevel(Skills.NECROMANCY) < component.level) {
            player.sendMessage("You need Necromancy level " + component.level + " to use " + component.name + ".");
            return false;
        }
        int tier = siteTier(player);
        int[] slots = component.light ? state.light : state.glyph;
        int capacity = component.light ? LIGHT_SPOTS[tier] : GLYPH_SPOTS[tier];
        int free = -1;
        for (int slot = 0; slot < capacity; slot++) if (slots[slot] < 0) { free = slot; break; }
        if (free < 0) {
            player.sendMessage("Every " + (component.light ? "light source" : "glyph")
                    + " spot your ritual site has is already filled.");
            return false;
        }
        boolean freeInk = Native950LeagueRelics.crystalGrace(player)
                && (component.light ? Native950LeagueRelics.effect(player, 61590) : Native950LeagueRelics.effect(player, 61589));
        if (!freeInk && !Native950Skilling.exchange(player, component.inks, new Item[0])) {
            player.sendMessage("You need " + cost(component) + " to make " + component.name + ".");
            return false;
        }
        int index = Native950NecromancyAssets.components().indexOf(component);
        slots[free] = index;
        int durable = Native950NecromancyUngael.durability(player, component); // SKILLS11P2 necromancy: Ungael +20%
        (component.light ? state.lightDurability : state.glyphDurability)[free] = durable;
        player.getSkills().addXp(Skills.NECROMANCY, component.xp);
        player.sendMessage((component.light ? "You place a " : "You draw a ") + component.name.toLowerCase(Locale.ROOT)
                + " with " + durable + " durability.");
        return true;
    }

    static String cost(Native950NecromancyAssets.Component component) {
        StringBuilder text = new StringBuilder();
        for (Item item : component.inks) {
            if (text.length() > 0) text.append(", ");
            text.append(item.getAmount()).append(" x ")
                .append(ItemDefinitions.getItemDefinitions(item.getId()).getName());
        }
        return text.toString();
    }

    /**
     * Restores every partly used component, one at a time, for the same materials it was drawn
     * with ("they can be repaired using the same amount of materials used to draw them", Glyphs).
     * Repair redraws the component through its own cache production record, so it pays the same
     * experience as drawing it; the wiki does not state this explicitly (reports/necromancy.md).
     */
    public static int repairAll(Player player) {
        State state = state(player);
        Ritual selected = selected(player);
        List<Native950NecromancyAssets.Component> components = Native950NecromancyAssets.components();
        int repaired = 0;
        for (int pass = 0; pass < 2; pass++) {
            int[] slots = pass == 0 ? state.glyph : state.light;
            int[] durability = pass == 0 ? state.glyphDurability : state.lightDurability;
            for (int slot = 0; slot < slots.length; slot++) {
                if (slots[slot] < 0 || slots[slot] >= components.size()) continue;
                Native950NecromancyAssets.Component component = components.get(slots[slot]);
                int full = Native950NecromancyUngael.durability(player, component); // SKILLS11P2 necromancy: Ungael +20%
                if (durability[slot] >= full) continue;
                if(Native950GameSettings.enabled(player,48020)&&durability[slot]>0)continue;
                if(Native950GameSettings.enabled(player,48019)&&selected!=null
                        &&!component.light&&component.effect==null&&!selected.glyphs.containsKey(component.name))continue;
                if (player.getSkills().getLevel(Skills.NECROMANCY) < component.level) { // SKILLS11P2 necromancy: glyphs are boostable
                    player.sendMessage("You need Necromancy level " + component.level + " to repair "
                            + component.name + ".");
                    continue;
                }
                if (!Native950Skilling.exchange(player, component.inks, new Item[0])) {
                    player.sendMessage("Repairing " + component.name + " needs " + cost(component) + ".");
                    continue;
                }
                durability[slot] = full;
                player.getSkills().addXp(Skills.NECROMANCY, component.xp);
                repaired++;
            }
        }
        player.sendMessage(repaired == 0 ? "Nothing at your ritual site needs repairing."
                : "You repair " + repaired + " ritual component(s).");
        return repaired;
    }

    public static void durability(Player player) {
        State state = state(player);
        List<Native950NecromancyAssets.Component> components = Native950NecromancyAssets.components();
        int tier = siteTier(player);
        player.sendMessage("Ritual site tier " + tier + ": " + GLYPH_SPOTS[tier] + " glyph and "
                + LIGHT_SPOTS[tier] + " light spots.");
        boolean any = false;
        for (int pass = 0; pass < 2; pass++) {
            int[] slots = pass == 0 ? state.glyph : state.light;
            int[] durability = pass == 0 ? state.glyphDurability : state.lightDurability;
            for (int slot = 0; slot < slots.length; slot++) {
                if (slots[slot] < 0 || slots[slot] >= components.size()) continue;
                Native950NecromancyAssets.Component component = components.get(slots[slot]);
                player.sendMessage(component.name + ": " + durability[slot] + "/" + component.durability
                        + (durability[slot] <= 0 ? " (depleted)" : ""));
                any = true;
            }
        }
        if (!any) player.sendMessage("Your ritual site is empty.");
        if (state.focusItem != 0)
            player.sendMessage("Focus: " + state.focusAmount + " x "
                    + ItemDefinitions.getItemDefinitions(state.focusItem).getName());
        player.sendMessage("Well of Souls: " + state.souls + " soul(s).");
    }

    /** Clears every component and the focus; the focus is lost, exactly as in retail. */
    public static void clearSite(Player player) {
        State state = state(player);
        Arrays.fill(state.glyph, -1); Arrays.fill(state.glyphDurability, 0);
        Arrays.fill(state.light, -1); Arrays.fill(state.lightDurability, 0);
        state.focusItem = 0; state.focusAmount = 0; state.chosen = null;
        player.sendMessage("You clear your ritual site. Any focus left on the pedestal is lost.");
    }

    // ------------------------------------------------------------------ focus and start

    static List<Native950ProductionMenu.Choice> ritualChoices(final Player player) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        for (final Ritual ritual : rituals()) {
            if (player.getSkills().getLevelForXp(Skills.NECROMANCY) < ritual.level) continue;
            if (siteTier(player) < ritual.tier) continue;
            list.add(new Native950ProductionMenu.Choice(ritual.name + ": " + ritual.focusName()
                    + " (level " + ritual.level + ")",
                    new Runnable() { public void run() { placeFocus(player, ritual); } }));
        }
        return list;
    }

    /** Consumes the focus and records the ritual the platform will run. */
    public static boolean placeFocus(Player player, Ritual ritual) {
        if (player == null || !player.isNative950() || ritual == null) return false;
        State state = state(player);
        if (state.active != null) { player.sendMessage("A ritual is already running."); return false; }
        String refusal = refusal(player, ritual);
        if (refusal != null) { player.sendMessage(refusal); return false; }
        if (state.focusItem != 0) { player.sendMessage("There is already a focus on the pedestal."); return false; }
        String site = Native950NecromancyUngael.focusRefusal(player, ritual); // SKILLS11P2 necromancy: no communion at Ungael
        if (site != null) { player.sendMessage(site); return false; }
        // SKILLS11 necromancy: "Players must have the input items in their backpack or put in the
        // focus storage in order to be used in a ritual" (Rituals#Focus objects).
        if (!Native950Skilling.exchange(player, new Item[]{new Item(ritual.focusItem, ritual.focusAmount)}, new Item[0])
                && !Native950NecromancyStorage.consumeFocus(player, ritual.focusItem, ritual.focusAmount)) {
            player.sendMessage("You need " + ritual.focusAmount + " x " + ritual.focusName() + " for that ritual.");
            return false;
        }
        state.focusItem = ritual.focusItem; state.focusAmount = ritual.focusAmount; state.chosen = ritual;
        player.sendMessage("You place " + ritual.focusAmount + " x " + ritual.focusName()
                + " on the pedestal. Start the ritual from the platform.");
        return true;
    }

    /** Why this ritual cannot run right now, or null. */
    public static String refusal(Player player, Ritual ritual) {
        String ungael = Native950NecromancyUngael.atUngael(player) ? Native950NecromancyUngael.accessRefusal(player) : null; // SKILLS11P2 necromancy
        if (ungael != null) return ungael;
        if (player.getSkills().getLevelForXp(Skills.NECROMANCY) < ritual.level)
            return "You need Necromancy level " + ritual.level + " to perform " + ritual.name + ".";
        if (siteTier(player) < ritual.tier)
            return ritual.name + " needs a tier " + ritual.tier + " ritual site (Necromancy "
                    + (ritual.tier == 2 ? 60 : 90) + ").";
        State state = state(player);
        for (Map.Entry<String, Integer> entry : ritual.glyphs.entrySet())
            if (activeCount(state, entry.getKey(), false) < entry.getValue())
                return ritual.name + " needs " + entry.getValue() + " active " + entry.getKey() + " glyph(s).";
        if (activeCount(state, null, true) < ritual.lights())
            return ritual.name + " needs " + ritual.lights() + " active light source(s).";
        return null;
    }

    /** Platform options: 1 start the ritual, 2 quit it. */
    public static boolean platform(Player player, WorldObject platform, int option) {
        State state = state(player);
        if (option == 2) {
            if (state.active == null) { player.sendMessage("No ritual is running."); return true; }
            state.quitting = true;
            if (state.paused) abandon(player, state, "You quit the ritual. The focus is lost and the components stay used.");
            else player.getActionManager().forceStop();
            return true;
        }
        if (option != 1) return false;
        if (state.active != null && state.paused) return resume(player, platform);
        if (state.active != null) { player.sendMessage("That ritual is already running."); return true; }
        Ritual ritual = selected(player);
        if (ritual == null) {
            player.sendMessage("Place a focus on the pedestal before starting a ritual.");
            return true;
        }
        String refusal = refusal(player, ritual);
        if (refusal != null) { player.sendMessage(refusal); return true; }
        return start(player, platform, ritual);
    }

    /** The ritual the pedestal's focus selects: the one whose requirements this site meets. */
    public static Ritual selected(Player player) {
        State state = state(player);
        if (state.focusItem == 0) return null;
        if (state.chosen != null && state.chosen.focusItem == state.focusItem && state.chosen.focusAmount == state.focusAmount)
            return state.chosen;
        Ritual fallback = null;
        for (Ritual ritual : rituals()) {
            if (ritual.focusItem != state.focusItem || ritual.focusAmount != state.focusAmount) continue;
            if (fallback == null) fallback = ritual;
            if (refusal(player, ritual) == null) return ritual;
        }
        return fallback;
    }

    static boolean start(final Player player, WorldObject platform, final Ritual ritual) {
        final State state = state(player);
        // The alteration glyphs this ritual is about to use are read BEFORE the degradation, so a
        // glyph on its last point of durability still alters the ritual it is spent on.
        double reduction = speedReduction(player, state);
        double bonus = outputBonus(player, state);
        // The wiki's own table: a 10 % Speed boost turns 33/39/58/70/83 progress ticks into
        // 29/35/52/63/74, which is floor(ticks x (1 - reduction)), not a rounded value.
        int progress = Math.max(1, (int) Math.floor(ritual.progressTicks() * (1.0D - reduction)));
        // SKILLS11 necromancy: soul attraction and Protection are read at the same moment.
        double attraction = soulAttraction(player, state);
        double protection = effect(player, state, "disturbance");
        final WorldTile anchor = new WorldTile(platform);
        player.setNextFaceWorldTile(platform);
        // Nothing is spent until the channel is actually running: a refused action must not cost
        // the focus or a point of durability.
        if (!player.getActionManager().setAction(new Channel(anchor, ritual))) return false;
        Native950AchievementNecromancy.started(player,state);
        // Starting degrades every component this ritual uses, and only those (Rituals) - unless a token of the lost
        // is consumed (SKILLS11P2 necromancy: Token of the lost). The imp soul's glyph is bound to this ritual.
        if (!Native950NecromancyRitualExtras.consumeToken(player))
            degrade(state, ritual, Native950NecromancyRitualExtras.protectedLightSpots(player)); // SKILLS11P2 necromancy: pumpkin masks
        state.impGlyph = Native950NecromancyRitualExtras.consumeImp(player);
        state.outputBonus = bonus;
        state.active = ritual;
        state.totalProgress = progress;
        state.remainingProgress = progress;
        state.total = ritual.xp * Native950NecromancyRitualGear.outfitMultiplier(player) // SKILLS11 necromancy: ritualist's outfit
                * Native950NecromancyUngael.experienceFactor(player); // SKILLS11P2 necromancy: Ungael 20% less
        state.paid = 0.0D;
        state.anchor = anchor;
        state.paused = state.quitting = state.collapsing = false;
        state.elapsed = 0;
        state.attraction = attraction;
        state.protection = protection;
        state.opportunities.clear();
        state.opportunities.addAll(Native950NecromancyDisturbances.opportunities(ritual.progressTicks(), progress));
        player.sendMessage("You begin the " + ritual.name.toLowerCase(Locale.ROOT) + " ritual.");
        return true;
    }

    /**
     * SKILLS11 necromancy: soul attraction in percent - the base (APPROX, see
     * Native950NecromancyDisturbances.BASE_ATTRACTION) plus every active alteration glyph's attraction
     * (Glyphs: Multiply 20/40/60, Attraction 50/100/150, Protection 20/40/60, Speed 30/60/90), times 1.2
     * with an alteration necklace, plus 80 for a worn Ring of Kayazu ("an additive +80% soul attraction").
     */
    public static double soulAttraction(Player player, State state) {
        double total = Native950NecromancyDisturbances.BASE_ATTRACTION + effect(player, state, "attraction");
        if (Native950NecromancyDisturbances.wearing(player, Native950NecromancyDisturbances.RING_OF_KAYAZU)) total += 80.0D;
        return total;
    }
    public static double soulAttraction(Player player) { return soulAttraction(player, state(player)); }

    /** Continues a paused ritual from the platform. */
    static boolean resume(Player player, WorldObject platform) {
        State state = state(player);
        Ritual ritual = state.active;
        if (ritual == null || !state.paused) return false;
        WorldTile anchor = state.anchor != null ? state.anchor : new WorldTile(platform);
        player.setNextFaceWorldTile(platform);
        state.paused = false;
        if (!player.getActionManager().setAction(new Channel(anchor, ritual))) { state.paused = true; return false; }
        Native950NecromancyDisturbances.stopSiphoning(player);
        player.sendMessage("You continue the ritual.");
        return true;
    }

    /**
     * Pauses a running ritual without ending it (Rituals: "Interacting with a disturbance will pause
     * the ritual. Players will have to interact with the platform again to resume.").
     */
    public static void pause(Player player) {
        State state = state(player);
        if (state.active == null || state.paused) return;
        state.paused = true;
        player.getActionManager().forceStop();
        state.paused = true;
    }
    public static boolean paused(Player player) { return state(player).paused; }

    static void abandon(Player player, State state, String message) {
        state.active = null;
        state.impGlyph = 0;
        state.paused = state.quitting = state.collapsing = false;
        state.remainingProgress = 0;
        abandonFocus(state);
        Native950NecromancyDisturbances.clear(player);
        if (message != null) player.sendMessage(message);
    }

    static void degrade(State state, Ritual ritual) { degrade(state, ritual, 0); }
    /** SKILLS11P2 necromancy: {@code protectedLights} light source spots (in spot-tier order) do not degrade (pumpkin masks). */
    static void degrade(State state, Ritual ritual, int protectedLights) {
        List<Native950NecromancyAssets.Component> components = Native950NecromancyAssets.components();
        Map<String, Integer> needed = new LinkedHashMap<String, Integer>(ritual.glyphs);
        for (int slot = 0; slot < state.glyph.length; slot++) {
            int index = state.glyph[slot];
            if (index < 0 || index >= components.size() || state.glyphDurability[slot] <= 0) continue;
            String name = components.get(index).name;
            Integer want = needed.get(name);
            if (want == null || want <= 0) continue;
            needed.put(name, want - 1);
            state.glyphDurability[slot]--;
        }
        int lights = ritual.lights();
        for (int slot = 0; slot < state.light.length && lights > 0; slot++) {
            if (state.light[slot] < 0 || state.lightDurability[slot] <= 0) continue;
            if (slot >= protectedLights) state.lightDurability[slot]--;
            lights--;
        }
    }

    /** Total Speed-glyph reduction, capped at half the duration (Rituals#Alteration glyphs). */
    static double speedReduction(State state) {
        return Math.min(MAX_SPEED_REDUCTION, effect(state, "duration") / 100.0D);
    }
    /** Total Multiply-glyph output bonus as a fraction of one. */
    static double outputBonus(State state) {
        return effect(state, "output") / 100.0D;
    }
    static double speedReduction(Player player, State state) {
        return Math.min(MAX_SPEED_REDUCTION, effect(player, state, "duration") / 100.0D);
    }
    static double outputBonus(Player player, State state) { return effect(player, state, "output") / 100.0D; }
    /** SKILLS11 necromancy: the alteration necklace 56412 "will multiply the effect of all alteration glyphs by 120%" (Rituals). */
    static double effect(Player player, State state, String key) {
        double total = effect(state, key) + Native950NecromancyCape.effect(player, key); // SKILLS11P2 necromancy: the cape's attuned alteration glyph
        if (state.impGlyph != 0) total += Native950NecromancyRitualExtras.effect(state.impGlyph, key); // SKILLS11P2 necromancy: imp soul in a box
        else if (state.active == null && player != null) {
            Native950NecromancyAssets.Component imp = Native950NecromancyRitualExtras.pendingImp(player);
            if (imp != null) total += Native950NecromancyRitualExtras.effect(imp.record, key);
        }
        Item neck = player == null ? null : player.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_AMULET);
        return neck != null && neck.getId() == ALTERATION_NECKLACE ? total * 1.2D : total;
    }
    public static final int ALTERATION_NECKLACE = 56412;
    private static double effect(State state, String key) {
        List<Native950NecromancyAssets.Component> components = Native950NecromancyAssets.components();
        double total = 0.0D;
        for (int slot = 0; slot < state.glyph.length; slot++) {
            int index = state.glyph[slot];
            if (index < 0 || index >= components.size() || state.glyphDurability[slot] <= 0) continue;
            String effect = components.get(index).effect;
            if (effect == null) continue;
            for (String part : effect.split(",")) {
                part = part.trim();
                if (!part.startsWith(key)) continue;
                total += Math.abs(Integer.parseInt(part.substring(key.length()).replace("+", "")));
            }
        }
        return total;
    }

    static void abandonFocus(State state) { state.focusItem = 0; state.focusAmount = 0; }

    /** The channelled ritual: one progress tick every two game ticks. */
    private static final class Channel extends Action {
        private final WorldTile anchor;
        private final Ritual ritual;
        Channel(WorldTile anchor, Ritual ritual) { this.anchor = anchor; this.ritual = ritual; }
        @Override public boolean start(Player player) { setActionDelay(player, GAME_TICKS_PER_PROGRESS); return true; }
        @Override public boolean process(Player player) {
            State state = state(player);
            if (state.active != ritual) return false;
            if (player.getPlane() != anchor.getPlane() || !player.withinDistance(anchor, 12)) {
                state.collapsing = true;
                player.sendMessage("You move too far from the platform and the ritual collapses.");
                return false;
            }
            return true;
        }
        @Override public int processWithDelay(Player player) {
            if (!process(player)) return -1;
            State state = state(player);
            if (state.remainingProgress > 1) {
                state.remainingProgress--;
                double instalment = Math.floor(state.total * 0.10D / state.totalProgress * 10.0D) / 10.0D;
                if (instalment > 0) {
                    state.paid += instalment;
                    player.getSkills().addXp(Skills.NECROMANCY, instalment);
                }
                // SKILLS11 necromancy: a disturbance opportunity on the wiki's progress ticks.
                state.elapsed = state.totalProgress - state.remainingProgress;
                if (state.opportunities.contains(state.elapsed))
                    Native950NecromancyDisturbances.roll(player, ritual.tier, state.attraction, state.protection);
                return GAME_TICKS_PER_PROGRESS;
            }
            state.remainingProgress = 0;
            complete(player, state, ritual);
            return -1;
        }
        @Override public void stop(Player player) {
            State state = state(player);
            if (state.active != ritual || state.remainingProgress <= 0) return;
            // SKILLS11 necromancy: only "Quit ritual" or leaving the ritual area ends a ritual
            // (Rituals#Performing the ritual); any other interruption pauses it until the platform
            // is used again.
            if (state.quitting || state.collapsing) {
                abandon(player, state, state.quitting
                        ? "You abandon the ritual. The focus is lost and the components stay used." : null);
                return;
            }
            if (!state.paused) player.sendMessage("Your ritual is paused. Use the platform to continue it.");
            state.paused = true;
        }
    }

    static void complete(Player player, State state, Ritual ritual) {
        // SKILLS11P2 necromancy: the captured total (Ungael pays 80%), not max(xp, total) which restored the Um value.
        double remainder = Math.max(0.0D, (state.total > 0.0D ? state.total : ritual.xp) - state.paid);
        state.active = null;
        state.impGlyph = 0;
        state.paused = state.quitting = state.collapsing = false;
        abandonFocus(state);
        Native950NecromancyDisturbances.clear(player); // Rituals: disturbances disappear upon ritual completion.
        player.getSkills().addXp(Skills.NECROMANCY, remainder);
        // The Multiply bonus was captured when the ritual started, before its own glyphs degraded.
        double bonus = 1.0D + state.outputBonus;
        state.outputBonus = 0.0D;
        if (ritual.souls > 0) {
            int gained = (int) Math.floor(ritual.souls * bonus) * Native950LeagueRelics.ritualSoulMultiplier(player);
            state.souls = Math.min(MAX_SOULS, state.souls + gained);
            player.sendMessage("The ritual binds " + gained + " soul(s) into the Well of Souls.");
        }
        if (ritual.outputItem != 0) {
            double grimoire = Native950NecromancyRitualGear.necroplasm(ritual.outputItem)
                    ? Native950NecromancyRitualGear.necroplasmBonus(player) : 0.0D; // SKILLS11 necromancy: Underworld Grimoire 2-4
            int amount = ritual.fixedOutput ? ritual.outputAmount : (int) Math.floor(ritual.outputAmount * (bonus + grimoire));
            if (amount > 0) deliver(player, ritual.outputItem, amount);
        }
        if (ritual.ectoplasm > 0) deliver(player, 55336, (int) Math.floor(ritual.ectoplasm * bonus));
        player.sendMessage("You complete the " + ritual.name.toLowerCase(Locale.ROOT) + " ritual.");
        Native950AchievementNecromancy.completed(player,ritual);
        // SKILLS11 necromancy: the modified ritualist's mask keeps the focus 5 % of the time.
        if (Native950NecromancyRitualGear.modifiedMask(player) && Native950NecromancyDisturbances.random.nextDouble() < 0.05D) {
            Native950NecromancyStorage.deliver(player, ritual.focusItem, ritual.focusAmount);
            player.sendMessage("Your modified ritualist's mask preserves the focus.");
        }
        // SKILLS11 necromancy: the next focus goes onto the pedestal when the player still has one
        // (Rituals update history, 14 August 2023), and a deathshead moth may appear (Deathshead moth).
        if (refusal(player, ritual) == null && (Native950Skilling.canExchange(player, new Item[]{new Item(ritual.focusItem, ritual.focusAmount)}, new Item[0])
                || Native950NecromancyStorage.storageAmount(player, ritual.focusItem) >= ritual.focusAmount))
            placeFocus(player, ritual);
        if (!Native950NecromancyUngael.atUngael(player)) Native950NecromancyMoth.afterRitual(player); // SKILLS11P2: no moths at Ungael
        Native950NecromancyRitualExtras.afterRitual(player, ritual); // SKILLS11P2 necromancy: unfinished business
        Native950NecromancyUngael.afterRitual(player); // SKILLS11P2 necromancy: Zorgoth's ring
    }

    /**
     * Ritual output. Retail fills the ritual chest first; the chest is an interface this server
     * does not bind, so outputs go to the backpack and overflow to the ground, which is retail's
     * own overflow order (reports/necromancy.md).
     */
    static void deliver(Player player, int itemId, int amount) {
        if (amount < 1 || !Native950NecromancyAssets.item(itemId)) return;
        // SKILLS11 necromancy: "Output items are placed in the ritual chest" (Rituals), then the
        // backpack, then the ground (Ritual chest).
        Native950NecromancyStorage.deliver(player, itemId, amount);
    }

    // ------------------------------------------------------------------ well, chest, starter kit

    /** "Manage" opens the conjure menu; "Inspect" reports the soul count. */
    public static boolean well(Player player, int option, Native950ProductionMenu menu) {
        State state = state(player);
        player.sendMessage("The Well of Souls holds " + state.souls + " soul(s) of a possible " + MAX_SOULS + ".");
        if (option != 1) {
            player.sendMessage("Available talent points: " + Native950NecromancyAbilityExpansion.availablePoints(player) + ".");
            menu.openChoices("Learn Necromancy talents", Native950NecromancyAbilityExpansion.talentChoices(player));
            return true;
        }
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>(Native950NecromancyAbilityExpansion.talentChoices(player));
        choices.addAll(Native950Conjures.choices(player));
        menu.openChoices("Well of Souls (" + Native950NecromancyAbilityExpansion.availablePoints(player) + " talent points)", choices);
        return true;
    }

    /** SKILLS11 necromancy: the ritual chest's 24 saved slots (Native950NecromancyStorage). */
    public static boolean chest(Player player, Native950ProductionMenu menu) {
        return Native950NecromancyStorage.openChest(player, menu);
    }

    /**
     * Sostratus sells the tier-10 Death Skull set in retail after the quest Necromancy!. No quest
     * engine is ported, so he hands the starter kit over once per character instead (audit C-4).
     */
    public static boolean starterKit(Player player) {
        State state = state(player);
        String gate = Native950QNecromancy.kitRefusal(player); // QUESTS10 necromancy: the free gear follows Necromancy! (veterans keep it)
        if (gate != null) { player.sendMessage(gate); return true; }
        if (state.starterKit) {
            player.sendMessage("Sostratus: you already have your first set. Upgrade it at Kili's soul forge.");
            return true;
        }
        Item[] kit = {new Item(55502, 1), new Item(55503, 1), new Item(55341, 1), new Item(55342, 1),
                new Item(55343, 1), new Item(55344, 1), new Item(55345, 1)};
        boolean robes = Native950QNecromancy.robesOnly(player); // QUESTS10 necromancy: the quest handed over the guard and lantern
        if (robes) kit = Arrays.copyOfRange(kit, 2, kit.length);
        for (Item item : kit) if (!Native950NecromancyAssets.item(item.getId())) return false;
        if (!Native950Skilling.canGiveItems(player, kit)) {
            player.sendMessage(robes ? "You need at least 5 free spaces in your Backpack." : "Sostratus: make seven free backpack slots and speak to me again."); // QUESTS10 necromancy: Transcript:Sostratus
            return true;
        }
        if (!Native950Skilling.giveItems(player, kit)) return true;
        state.starterKit = true;
        player.sendMessage(robes ? "Sostratus gives you some necromancer robes." : "Sostratus hands you a tier 10 death guard, skull lantern and Deathwarden robes."); // QUESTS10 necromancy
        return true;
    }

    // ------------------------------------------------------------------ tick and persistence

    public static void tick(Player player) {
        State state = state(player);
        // SKILLS11 necromancy: an interrupted ritual pauses; leaving the ritual area ends it
        // ("leaving the area always quits the ritual without warning", Rituals).
        if (state.active != null && !state.paused && !player.getActionManager().hasSkillWorking()) state.paused = true;
        if (state.active != null && state.paused && state.anchor != null
                && (player.getPlane() != state.anchor.getPlane() || !player.withinDistance(state.anchor, 12)))
            abandon(player, state, "You leave the ritual site and the ritual collapses.");
        Native950NecromancyDisturbances.tick(player);
        Native950NecromancyMoth.tick(player);
    }

    /** Logging out quits the ritual (Rituals: "including changing servers"). */
    public static void onLogout(Player player) {
        State state = state(player);
        if (state.active != null) abandon(player, state, null);
        Native950NecromancyDisturbances.onLogout(player);
    }

    /**
     * Save snapshot, laid out as {@code souls, craftedTiers, flags, focusItem, focusAmount,
     * 11 glyph slots, 11 glyph durabilities, 10 light slots, 10 light durabilities}.
     */
    public static int[] snapshot(Player player) {
        State state = state(player);
        int[] out = new int[5 + GLYPH_SPOTS[3] * 2 + LIGHT_SPOTS[3] * 2];
        out[0] = state.souls; out[1] = state.craftedTiers; out[2] = state.starterKit ? 1 : 0;
        out[3] = state.focusItem; out[4] = state.focusAmount;
        int at = 5;
        for (int value : state.glyph) out[at++] = value;
        for (int value : state.glyphDurability) out[at++] = value;
        for (int value : state.light) out[at++] = value;
        for (int value : state.lightDurability) out[at++] = value;
        return out;
    }
    /** A fresh, empty site: no souls, no components, no focus. */
    public static int[] emptySnapshot() {
        int[] values = new int[5 + GLYPH_SPOTS[3] * 2 + LIGHT_SPOTS[3] * 2];
        for (int at = 5; at < 5 + GLYPH_SPOTS[3]; at++) values[at] = -1;
        for (int at = 5 + GLYPH_SPOTS[3] * 2; at < 5 + GLYPH_SPOTS[3] * 2 + LIGHT_SPOTS[3]; at++) values[at] = -1;
        return values;
    }
    public static int[] validateSnapshot(int[] values) {
        int expected = 5 + GLYPH_SPOTS[3] * 2 + LIGHT_SPOTS[3] * 2;
        if (values == null || values.length != expected) throw new IllegalArgumentException("Invalid saved ritual site");
        if (values[0] < 0 || values[0] > MAX_SOULS) throw new IllegalArgumentException("Invalid saved soul count");
        if (values[1] < 0 || values[1] > 0x3ffff) throw new IllegalArgumentException("Invalid saved crafted tiers");
        if (values[2] < 0 || values[2] > 1) throw new IllegalArgumentException("Invalid saved starter-kit flag");
        if (values[3] < 0 || values[3] > 65534 || values[4] < 0 || values[4] > 100000
                || (values[3] == 0) != (values[4] == 0)) throw new IllegalArgumentException("Invalid saved ritual focus");
        for (int at = 5; at < values.length; at++)
            if (values[at] < -1 || values[at] > 63) throw new IllegalArgumentException("Invalid saved ritual component");
        return values.clone();
    }
    public static void restore(Player player, int[] values) {
        validateSnapshot(values);
        State state = state(player);
        state.souls = values[0]; state.craftedTiers = values[1]; state.starterKit = values[2] == 1;
        state.focusItem = values[3]; state.focusAmount = values[4];
        int at = 5;
        for (int slot = 0; slot < state.glyph.length; slot++) state.glyph[slot] = values[at++];
        for (int slot = 0; slot < state.glyphDurability.length; slot++) state.glyphDurability[slot] = Math.max(0, values[at++]);
        for (int slot = 0; slot < state.light.length; slot++) state.light[slot] = values[at++];
        for (int slot = 0; slot < state.lightDurability.length; slot++) state.lightDurability[slot] = Math.max(0, values[at++]);
    }
}
