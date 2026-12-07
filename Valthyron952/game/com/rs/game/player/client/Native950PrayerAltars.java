package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every ordinary 950 altar that recharges Prayer points or accepts offerings, plus the four
 * multi-loc scene parents whose child the client actually draws. Rows come from
 * resources/native950/prayer-altars-950.tsv; the options, size and identity of each id are
 * re-checked against the pinned cache definition before an altar is admitted.
 */
public final class Native950PrayerAltars {

    public static final class Altar {
        public final int id, prayOption, offerOption, sizeX, sizeY, offerPercent, flatPoints, pointPercent;
        public final boolean wildernessTier, summoning;
        public final String name;
        /** SKILLS11P2 prayer: optional 13th column. ashOption splits ashes onto their own option (the fort chapel's
         * "Offer Ashes"), swapOption is a prayer-book swap, chapelTier is the Fort Forinthry chapel tier (0 elsewhere). */
        public final int ashOption, swapOption, chapelTier;
        Altar(String[] f) {
            id = Integer.parseInt(f[1]); prayOption = Integer.parseInt(f[2]); offerOption = Integer.parseInt(f[3]);
            sizeX = Integer.parseInt(f[4]); sizeY = Integer.parseInt(f[5]); offerPercent = Integer.parseInt(f[6]);
            flatPoints = Integer.parseInt(f[7]); pointPercent = Integer.parseInt(f[8]);
            wildernessTier = "1".equals(f[9]); summoning = "1".equals(f[10]); name = f[11];
            int ash = 0, swap = 0, chapel = 0;
            if (f.length > 12) for (String pair : f[12].split(";")) {
                String[] kv = pair.split("=");
                if (kv.length != 2) throw new IllegalArgumentException("Invalid Prayer altar extra " + pair);
                int v = Integer.parseInt(kv[1]);
                if (kv[0].equals("ashes")) ash = v; else if (kv[0].equals("swap")) swap = v; else if (kv[0].equals("chapel")) chapel = v;
                else throw new IllegalArgumentException("Unknown Prayer altar extra " + kv[0]);
            }
            ashOption = ash; swapOption = swap; chapelTier = chapel;
            if (ash < 0 || ash > 5 || swap < 0 || swap > 5 || chapel < 0 || chapel > 3 || (ash > 0 && offerOption == 0))
                throw new IllegalArgumentException("Invalid Prayer altar extra on " + id);
            if (id < 1 || prayOption < 0 || prayOption > 5 || offerOption < 0 || offerOption > 5
                    || sizeX < 1 || sizeX > 8 || sizeY < 1 || sizeY > 8 || offerPercent < 0 || offerPercent > 400
                    || flatPoints < 0 || flatPoints > 100 || pointPercent < 100 || pointPercent > 200 || name.isEmpty())
                throw new IllegalArgumentException("Invalid Prayer altar row " + id);
        }
    }

    private static final Map<Integer, Altar> ALTARS = new LinkedHashMap<>();
    /** Scene parent id -> the child loc the client renders and clicks. */
    private static final Map<Integer, int[]> PARENTS = new LinkedHashMap<>();

    /** SKILLS11P2 prayer: a multi-loc parent with several altar children, picked by the varbit value (or fort tier). */
    public static final class Multi {
        public final int id, varbit; public final int[] children; public final String fortSite, name;
        Multi(String[] f) {
            id = Integer.parseInt(f[1]); varbit = Integer.parseInt(f[2]);
            String[] c = f[3].split(","); children = new int[c.length];
            for (int i = 0; i < c.length; i++) children[i] = c[i].equals("-") ? -1 : Integer.parseInt(c[i]);
            fortSite = f[4].equals("-") ? null : f[4]; name = f[5];
            if (id < 1 || varbit < 0 || children.length < 2) throw new IllegalArgumentException("Invalid Prayer altar multi " + id);
        }
    }
    private static final Map<Integer, Multi> MULTIS = new LinkedHashMap<>();
    static {
        for (String[] f : Native950PrayerAssets.rows("prayer-altars-950.tsv")) {
            if (f[0].equals("altar")) { Altar altar = new Altar(f); ALTARS.put(altar.id, altar); }
            else if (f[0].equals("parent")) PARENTS.put(Integer.parseInt(f[1]),
                    new int[]{Integer.parseInt(f[2]), Integer.parseInt(f[3])});
            else if (f[0].equals("multi")) { Multi multi = new Multi(f); MULTIS.put(multi.id, multi); }
            else throw new IllegalStateException("Unknown Prayer altar row type " + f[0]);
        }
        for (int[] link : PARENTS.values())
            if (!ALTARS.containsKey(link[0])) throw new IllegalStateException("Multi-loc parent without an altar child");
        for (Multi multi : MULTIS.values()) for (int child : multi.children)
            if (child >= 0 && !ALTARS.containsKey(child)) throw new IllegalStateException("Multi-loc parent child without an altar row " + child);
    }

    private Native950PrayerAltars() { }

    public static List<Altar> rows() { return Collections.unmodifiableList(new ArrayList<>(ALTARS.values())); }
    public static Altar table(int id) { return ALTARS.get(id); }
    public static java.util.Set<Integer> parentIds() {
        java.util.Set<Integer> ids = new java.util.LinkedHashSet<>(PARENTS.keySet()); ids.addAll(MULTIS.keySet());
        return Collections.unmodifiableSet(ids);
    }
    public static Multi multi(int id) { return MULTIS.get(id); }
    static boolean isParent(int id) { return PARENTS.containsKey(id) || MULTIS.containsKey(id); }

    /**
     * The child this multi-loc parent currently shows. The 950 client picks transforms[varbit]; the
     * native server never sets these four varbits, so an unset (0) value resolves the default child.
     */
    static int child(Player player, WorldObject object) {
        if (MULTIS.containsKey(object.getId())) return multiChild(player, object, MULTIS.get(object.getId()));
        int[] link = PARENTS.get(object.getId());
        if (link == null) return -1;
        ObjectDefinitions parent = object.getDefinitions();
        if (!parent.loaded || parent.transforms == null || parent.transforms.length < 1
                || parent.configFileId != link[1] || !Native950PrayerAssets.pin("varbit", link[1])
                || !Native950PrayerAssets.pin("object", object.getId())) return -1;
        int value = 0;
        try { value = player == null ? 0 : player.getVarsManager().getBitValue(link[1]); }
        catch (RuntimeException unavailable) { value = 0; }
        if (value < 0 || value >= parent.transforms.length - 1) value = 0;
        return parent.transforms[value] == link[0] ? link[0] : -1;
    }

    /**
     * SKILLS11P2 prayer: the child of a several-children parent. The client draws transforms[value]; a fort-linked parent
     * (the Fort Forinthry chapel altar) takes its value from the player's saved fort state: 0 unbuilt (planks, refused),
     * tier 1/2 as is, and at tier 3 the decor value 3-9 the varbit carries (Saradomin 3 when unset).
     */
    static int multiChild(Player player, WorldObject object, Multi multi) {
        ObjectDefinitions parent = object.getDefinitions();
        if (!parent.loaded || parent.transforms == null || parent.transforms.length != multi.children.length + 1
                || parent.configFileId != multi.varbit || !Native950PrayerAssets.pin("varbit", multi.varbit)
                || !Native950PrayerAssets.pin("object", object.getId())) return -1;
        int value;
        if (multi.fortSite != null) {
            if (player == null) return -1;
            int tier = fortTier(player, multi.fortSite);
            if (tier < 3) value = tier;
            else {
                int decor = varbit(player, multi.varbit);
                value = decor >= 3 && decor < multi.children.length ? decor : 3;
            }
        } else {
            value = varbit(player, multi.varbit);
            if (value < 0 || value >= multi.children.length) value = 0;
        }
        int child = multi.children[value];
        return child >= 0 && parent.transforms[value] == child ? child : -1;
    }

    /** The fort building tier (Construction's saved state, read-only). */
    static int fortTier(Player player, String site) {
        try { return Math.max(0, Math.min(3, Native950ConstructionFort.state(player).tier(site))); }
        catch (RuntimeException unavailable) { return 0; }
    }

    private static int varbit(Player player, int varbit) {
        try { return player == null ? 0 : player.getVarsManager().getBitValue(varbit); }
        catch (RuntimeException unavailable) { return 0; }
    }

    /** The resolved altar behind a clicked scene object, or null when this is not an ordinary altar. */
    public static Altar altar(Player player, WorldObject object) {
        if (object == null || (object.getType() != 10 && object.getType() != 11)) return null;
        int id = isParent(object.getId()) ? child(player, object) : object.getId();
        if (id < 0) return null;
        Altar altar = ALTARS.get(id);
        if (altar == null || !Native950PrayerAssets.pin("object", id)
                || !Native950PrayerAssets.pin("sequence", 896) || !Native950PrayerAssets.pin("sequence", 645)) return null;
        ObjectDefinitions definition = ObjectDefinitions.getObjectDefinitions(id);
        if (!definition.loaded || definition.transforms != null
                || definition.sizeX != altar.sizeX || definition.sizeY != altar.sizeY
                || definition.options == null) return null;
        // The cache spells the recharge option "Pray at", "Pray" or (Altar of nature) "Pray-at".
        if (!hasOption(definition, altar.prayOption, "Pray at", "Pray", "Pray-at")) return null;
        if (altar.offerOption > 0 && !hasOption(definition, altar.offerOption, "Offer", "Offer Bones")) return null;
        // SKILLS11P2 prayer: the fort chapel children spell "Offer Bones" / "Offer Ashes" / "Swap Prayers".
        if (altar.ashOption > 0 && !hasOption(definition, altar.ashOption, "Offer Ashes")) return null;
        if (altar.swapOption > 0 && !hasOption(definition, altar.swapOption, "Swap Prayers")) return null;
        return altar;
    }

    private static boolean hasOption(ObjectDefinitions definition, int option, String... accepted) {
        if (option < 1 || definition.options.length < option) return false;
        String name = definition.options[option - 1];
        for (String candidate : accepted) if (candidate.equalsIgnoreCase(name)) return true;
        return false;
    }

    /** The option name the client sent, resolved through a multi-loc parent when needed. */
    public static String option(Player player, WorldObject object, int option) {
        Altar altar = altar(player, object);
        if (altar == null || option < 1 || option > 5) return null;
        int id = isParent(object.getId()) ? altar.id : object.getId();
        String[] options = ObjectDefinitions.getObjectDefinitions(id).options;
        return options == null || options.length < option ? null : options[option - 1];
    }

    /** The client clicks the rendered child id while the scene still holds the parent loc. */
    public static boolean matches(WorldObject base, int clickedId, Player player) {
        if (base == null || !isParent(base.getId())) return false;
        return child(player, base) == clickedId;
    }

    public static boolean isRechargeOption(Player player, WorldObject object, int option) {
        Altar altar = altar(player, object);
        return altar != null && altar.prayOption == option;
    }

    public static boolean isOfferOption(Player player, WorldObject object, int option) {
        Altar altar = altar(player, object);
        return altar != null && altar.offerOption > 0 && (altar.offerOption == option || altar.ashOption == option);
    }

    /** SKILLS11P2 prayer: the fort chapel's "Offer Ashes" option (bones and ashes are offered from separate options). */
    public static boolean isAshOption(Player player, WorldObject object, int option) {
        Altar altar = altar(player, object);
        return altar != null && altar.ashOption > 0 && altar.ashOption == option;
    }

    /** SKILLS11P2 prayer: the fort chapel's tier-3 "Swap Prayers" option. */
    public static boolean isSwapOption(Player player, WorldObject object, int option) {
        Altar altar = altar(player, object);
        return altar != null && altar.swapOption > 0 && altar.swapOption == option;
    }

    /** SKILLS11P2 prayer: without a player, a several-children parent accepts remains when any child offers. */
    static boolean anyOfferingChild(WorldObject object) {
        Multi multi = object == null ? null : MULTIS.get(object.getId());
        if (multi == null) return false;
        for (int child : multi.children) if (child >= 0 && ALTARS.get(child).offerOption > 0) return true;
        return false;
    }

    /**
     * Offered experience percentage. Ordinary altars are 150%; the Wilderness Chaos Temple adds
     * 50% per completed Wilderness achievement tier (wiki), and no achievement system exists here,
     * so the saved local tier (default 0, set with ;;nxt wildtier) drives that addition.
     */
    public static int offerPercent(Player player, Altar altar) {
        if (altar == null || altar.offerPercent <= 0) return 0;
        int percent = altar.offerPercent;
        if (altar.wildernessTier) percent += 50 * Native950PrayerState.wildernessTier(player);
        return percent;
    }

    /** Restored Prayer points: level x 10, plus the Monastery's flat bonus or Zaros's 15%. */
    public static int maximumPoints(Player player, Altar altar) {
        int level = player.getSkills().getLevelForXp(com.rs.game.player.Skills.PRAYER);
        int points = level * 10 * altar.pointPercent / 100;
        return points + altar.flatPoints;
    }

    static void verifyCacheBindings() {
        for (Altar altar : ALTARS.values())
            if (!Native950PrayerAssets.pin("object", altar.id))
                throw new IllegalStateException("Changed 950 Prayer altar " + altar.id);
        for (Map.Entry<Integer, int[]> parent : PARENTS.entrySet()) {
            if (!Native950PrayerAssets.pin("object", parent.getKey())
                    || !Native950PrayerAssets.pin("varbit", parent.getValue()[1]))
                throw new IllegalStateException("Changed 950 Prayer altar parent " + parent.getKey());
            ObjectDefinitions definition = ObjectDefinitions.getObjectDefinitions(parent.getKey());
            if (!definition.loaded || definition.transforms == null || definition.transforms.length < 1
                    || definition.transforms[0] != parent.getValue()[0] || definition.configFileId != parent.getValue()[1])
                throw new IllegalStateException("Changed 950 Prayer altar multi-loc " + parent.getKey());
        }
        for (Multi multi : MULTIS.values()) {
            if (!Native950PrayerAssets.pin("object", multi.id) || !Native950PrayerAssets.pin("varbit", multi.varbit))
                throw new IllegalStateException("Changed 950 Prayer altar parent " + multi.id);
            ObjectDefinitions definition = ObjectDefinitions.getObjectDefinitions(multi.id);
            if (!definition.loaded || definition.transforms == null || definition.transforms.length != multi.children.length + 1
                    || definition.configFileId != multi.varbit)
                throw new IllegalStateException("Changed 950 Prayer altar multi-loc " + multi.id);
            for (int i = 0; i < multi.children.length; i++)
                if (multi.children[i] >= 0 && definition.transforms[i] != multi.children[i])
                    throw new IllegalStateException("Changed 950 Prayer altar multi-loc child " + multi.id + "[" + i + "]");
        }
    }
}
