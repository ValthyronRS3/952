package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.Magic;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
/**
 * War's Retreat boss portals (west 114762 / east 114763): Attune, Reattune, Enter.
 * Also owns Fateful portal travel (cache form is Ivar) via {@link #enterKey(Player, String)}.
 *
 * <p>Destinations prefer each boss module's {@link Native950BossHooks#portalDestination(String)};
 * bosses without a module use wiki Object-map / object-pins outside tiles in {@link #FALLBACK}.
 * Unattuned Enter is refused. First attune is free; reattune costs 100000 coins, or 50000 with
 * 100 kills of the chosen boss. East portal requires the 100-kill unlock.
 */
public final class Native950WarsPortals {
    public static final int WEST = 114762, EAST = 114763, UNATTUNED = 114765;
    /** Cache Fateful portal 114764 is the Ivar form on this build. */
    public static final String FATEFUL_KEY = "ivar";
    /** Transform index -> boss key for forms that exist on this cache (wiki / proven transforms). */
    private static final Map<Integer, String> INDEX_TO_KEY = new LinkedHashMap<Integer, String>();
    private static final Map<String, Integer> KEY_TO_INDEX = new LinkedHashMap<String, Integer>();
    /** Outside tiles for bosses with no module {@code portalDestination} yet (wiki Object map / pins). */
    private static final Map<String, WorldTile> FALLBACK = new LinkedHashMap<String, WorldTile>();
    private static final Map<String, String> DISPLAY = new LinkedHashMap<String, String>();
    static {
        map(5, "giant-mole");
        map(6, "barrows-brothers");
        map(7, "dagannoth-kings");
        map(8, "corporeal-beast");
        map(9, "king-black-dragon");
        map(10, "queen-black-dragon");
        map(11, "kalphite-queen");
        map(12, "kalphite-king");
        map(13, "commander-zilyana");
        map(14, "general-graardor");
        map(15, "kree-arra");
        map(16, "kril-tsutsaroth");
        map(17, "nex");
        map(18, "legiones");
        map(19, "araxxor");
        map(20, "vorago");
        map(21, "gregorovic");
        map(22, "helwyr");
        map(23, "twin-furies");
        map(24, "vindicta-gorvek");
        map(25, "telos");
        map(26, "the-magister");
        map(27, "solak");
        map(28, "temple-of-aminishi");
        map(29, "dragonkin-laboratory");
        map(30, "the-shadow-reef");
        map(31, "liberation-of-mazcab");
        map(32, "tztok-jad");
        map(33, "har-aken");
        map(34, "raksha");
        map(35, "rex-matriarchs");
        map(36, "kerapac");
        map(37, "arch-glacor");
        map(38, "croesus");
        map(39, "tzkal-zuk");
        map(40, "zamorak");
        map(41, "rasial");
        map(42, "zemouregal-vorkath");
        map(43, "sanctum-of-rebirth");
        map(44, "gate-of-elidinis");
        map(45, "amascut");
        map(46, "flesh-hatcher-mhekarnahz");
        map(47, "ivar");
        map(48, "silverquill");
        // Outside tiles: object-pins-950.tsv / wiki Object map, one step clear of the entrance object.
        fallback("liberation-of-mazcab", 4314, 781, 0, "Liberation of Mazcab"); // World window 97808 @ 4314,780
        fallback("rex-matriarchs", 4027, 4260, 0, "Rex Matriarchs"); // Cave entrance 119683 @ 4027,4261
        fallback("croesus", 1918, 1245, 0, "Croesus"); // Gateway 121693 @ 1918,1246
        fallback("tzkal-zuk", 4785, 5130, 0, "TzKal-Zuk"); // Fight Cauldron scenery 80727 @ 4785,5131
        fallback("sanctum-of-rebirth", 1009, 9631, 0, "Sanctum of Rebirth"); // same plaza as Kezalam EXIT
        fallback("gate-of-elidinis", 1014, 9631, 0, "The Gate of Elidinis"); // Gate scenery 130974 @ 1014,9632
        // Bone pile 136533 wiki/object-pins map28 @ 4348,3427; Havenhythe frame (-704,-1792) -> 3644,1635.
        // Grave is south of the pile. Ivar stands inside the enclosure (3644,1646).
        fallback("ivar", 3644, 1634, 0, "Ivar, King of Bones");
        fallback("silverquill", 3423, 7874, 0, "Silverquill, the Dreadhog"); // Cave exit 136480 @ 3423,7875
        fallback("ghrazi-blood-knights", 4780, 3401, 0, "The Ghrazi Blood Knights"); // Crimson Gate wiki @ 4780,3402
    }

    /** Cache-proven portal forms (114762.transforms), including base multilocs. */
    private static final int[] PORTAL_FORMS = {
            WEST, EAST, UNATTUNED,
            114766, 114767, 114768, 114769, 114770, 114771, 114772, 114773, 114774, 114775, 114776, 114777,
            114778, 114779, 114780, 114781, 114782, 114783, 114784, 114785, 114786, 114787, 114788, 114789,
            114790, 114791, 114792, 114793, 114794, 118585, 119701, 121019, 121370, 121771, 122070, 124362,
            127138, 128529, 130662, 130973, 133777, 134750, 136560, 136561
    };

    private Native950WarsPortals() {}

    private static void map(int index, String key) {
        INDEX_TO_KEY.put(index, key);
        KEY_TO_INDEX.put(key, index);
    }

    private static void fallback(String key, int x, int y, int plane, String name) {
        FALLBACK.put(key, new WorldTile(x, y, plane));
        DISPLAY.put(key, name);
    }

    /**
     * Arrival tile for a portal key: boss-module destination when present, else a wiki-proven outside tile.
     * Sanctum of Rebirth uses Kezalam's plaza when that module is loaded.
     */
    public static WorldTile destination(String key) {
        if (key == null) return null;
        if ("sanctum-of-rebirth".equals(key)) {
            WorldTile sanctum = Native950BossHooks.portalDestination("kezalam");
            if (sanctum != null) return sanctum;
        }
        WorldTile module = Native950BossHooks.portalDestination(key);
        if (module != null) return module;
        WorldTile outside = FALLBACK.get(key);
        return outside == null ? null : new WorldTile(outside);
    }

    static boolean isPortal(int id) {
        for (int form : PORTAL_FORMS) if (form == id) return true;
        return false;
    }

    static boolean isPortalBase(int id) { return id == WEST || id == EAST; }

    /** West boss portal is the western multiloc (3290,10154); east is (3298,10154). */
    static boolean isWest(WorldObject o) {
        return o != null && (isPortalBase(o.getId()) || isPortal(o.getId())) && o.getX() <= 3294;
    }

    static boolean isEast(WorldObject o) {
        return o != null && (isPortalBase(o.getId()) || isPortal(o.getId())) && o.getX() >= 3295;
    }

    /**
     * Multiloc resolve: the map stores 114762/114763; the client clicks the drawn child (114765 Attune,
     * 114766 Giant Mole, ...) selected by the player's portal varbit.
     */
    public static boolean matches(WorldObject base, int clickedId, Player p) {
        if (base == null || p == null || !p.isNative950() || !isPortalBase(base.getId())) return false;
        if (base.getPlane() != 0 || base.getY() < 10150 || base.getY() > 10158) return false;
        if (base.getX() < 3288 || base.getX() > 3302) return false;
        int form = formId(p, base);
        return form >= 0 && form == clickedId;
    }

    /** Drawn child for this player's west/east attunement index. */
    static int formId(Player p, WorldObject base) {
        if (base == null || !isPortalBase(base.getId())) return -1;
        ObjectDefinitions def = ObjectDefinitions.getObjectDefinitions(base.getId());
        if (def == null || def.transforms == null || def.transforms.length == 0) return -1;
        int index = selectedIndex(p, isEast(base));
        if (index < 0) index = 0;
        if (index >= def.transforms.length) index = def.transforms.length - 1;
        return def.transforms[index];
    }

    static int selectedIndex(Player p, boolean east) {
        Native950WarsRetreatState s = Native950WarsRetreatState.of(p);
        return east ? s.eastIndex : s.westIndex;
    }

    static String keyForIndex(int index) {
        return index <= 0 ? null : INDEX_TO_KEY.get(index);
    }

    static Integer indexForKey(String key) { return key == null ? null : KEY_TO_INDEX.get(key); }

    static String displayName(String key) {
        if (key == null) return "Unattuned";
        Native950BossKey identity = Native950BossKey.of(key);
        if (identity != null) return identity.name;
        String named = DISPLAY.get(key);
        return named != null ? named : key;
    }

    /** True when this option on a boss portal is ours (labels come from the drawn child, not the null base). */
    public static boolean accepts(Player p, WorldObject o, int option) {
        if (p == null || o == null || option < 1 || option > 5) return false;
        if (!isPortalBase(o.getId()) && !isPortal(o.getId())) return false;
        if (!isWest(o) && !isEast(o)) return false;
        String label = label(p, o, option);
        return "Enter".equalsIgnoreCase(label) || "Attune".equalsIgnoreCase(label) || "Reattune".equalsIgnoreCase(label)
                || "Tune".equalsIgnoreCase(label) || "Retune".equalsIgnoreCase(label);
    }

    /** Option text from the form the player currently sees (base multilocs publish null options). */
    static String label(Player p, WorldObject o, int option) {
        if (o == null || option < 1 || option > 5) return null;
        int form = isPortalBase(o.getId()) ? formId(p, o) : o.getId();
        if (form < 0) form = o.getId();
        ObjectDefinitions def = ObjectDefinitions.getObjectDefinitions(form);
        if (def == null || def.options == null || option > def.options.length) return null;
        String direct = def.options[option - 1];
        if (direct != null && !direct.isEmpty()) return direct;
        // Unattuned Boss portal: [null, Attune, ...] - some left-clicks arrive as option 1 for the first real action.
        if (option == 1) {
            for (String opt : def.options) if (opt != null && !opt.isEmpty()) return opt;
        }
        return null;
    }

    public static void use(Player p, WorldObject o, int option) {
        if (!accepts(p, o, option)) return;
        String text = label(p, o, option);
        boolean east = isEast(o);
        if (east && !Native950WarsRetreat.unlocked(p, Native950WarsRetreat.UNLOCK_EAST_PORTAL)) {
            p.sendMessage("You need 100 boss kills to use the eastern portal.");
            return;
        }
        if ("Enter".equalsIgnoreCase(text)) {
            enter(p, east);
            return;
        }
        if ("Attune".equalsIgnoreCase(text) || "Reattune".equalsIgnoreCase(text)
                || "Tune".equalsIgnoreCase(text) || "Retune".equalsIgnoreCase(text)) {
            choose(p, east);
        }
    }

    static void choose(Player p, boolean east) {
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (menu == null) return;
        final Native950WarsRetreatState expected = Native950WarsRetreatState.of(p);
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        for (Map.Entry<Integer, String> row : INDEX_TO_KEY.entrySet()) {
            final int index = row.getKey();
            final String key = row.getValue();
            if (destination(key) == null) continue;
            if (Native950BossKillCount.kills(p, key) < 1) continue;
            int fee = attuneFee(p, east, index, key);
            String title = displayName(key) + (fee <= 0 ? " - free" : " - " + fee + " coins");
            choices.add(new Native950ProductionMenu.Choice(title, () -> {
                if (!samePortals(expected, Native950WarsRetreatState.of(p))) return;
                attune(p, east, index, key);
            }));
        }
        if (choices.isEmpty()) {
            p.sendMessage("Defeat a boss at least once before attuning a portal to it.");
            return;
        }
        menu.openChoices(east ? "Attune eastern portal" : "Attune western portal", choices);
    }

    static boolean samePortals(Native950WarsRetreatState a, Native950WarsRetreatState b) {
        return a != null && b != null && a.westIndex == b.westIndex && a.eastIndex == b.eastIndex;
    }

    static int attuneFee(Player p, boolean east, int index, String key) {
        int current = selectedIndex(p, east);
        if (current == Native950WarsRetreatState.PORTAL_UNSET || current == index) return 0;
        int kills = Native950BossKillCount.kills(p, key);
        return kills >= 100 ? 50000 : 100000;
    }

    static boolean attune(Player p, boolean east, int index, String key) {
        if (p == null || key == null || index <= 0) return false;
        if (destination(key) == null) {
            p.sendMessage("That destination is not available.");
            return false;
        }
        if (Native950BossKillCount.kills(p, key) < 1) {
            p.sendMessage("You need at least one kill of that boss to attune the portal.");
            return false;
        }
        if (east && !Native950WarsRetreat.unlocked(p, Native950WarsRetreat.UNLOCK_EAST_PORTAL)) {
            p.sendMessage("You need 100 boss kills to use the eastern portal.");
            return false;
        }
        int fee = attuneFee(p, east, index, key);
        long money = p.getMoneyPouchValue();
        if (fee > 0 && money < fee) {
            p.sendMessage("You need " + fee + " coins to reattune the portal.");
            return false;
        }
        Native950WarsRetreatState s = Native950WarsRetreatState.of(p);
        if (east) s.eastIndex = index; else s.westIndex = index;
        s.commit(p);
        if (fee > 0) p.setMoneyPouchValue(money - fee);
        Native950WarsRetreat.publish(p);
        p.sendMessage("Your portal is now attuned to " + displayName(key) + ".");
        return true;
    }

    static boolean enter(Player p, boolean east) {
        int index = selectedIndex(p, east);
        String key = keyForIndex(index);
        if (key == null || index == Native950WarsRetreatState.PORTAL_UNSET) {
            p.sendMessage("The portal is unattuned. Attune it to a boss first.");
            return false;
        }
        return enterKey(p, key);
    }

    /** Fateful portal (114764): this cache's form is Ivar. */
    public static boolean enterFateful(Player p) {
        return enterKey(p, FATEFUL_KEY);
    }

    /** Shared teleport used by attuned west/east portals and the Fateful portal. */
    public static boolean enterKey(Player p, String key) {
        if (p == null || key == null) return false;
        WorldTile preferred = destination(key);
        if (preferred == null) {
            p.sendMessage("That destination is not available.");
            return false;
        }
        String why = Native950MagicTeleports.refusal(p);
        if (why != null) { p.sendMessage(why); return false; }
        WorldTile target = clearArrival(preferred);
        if (target == null) {
            p.sendMessage("The portal arrival is obstructed.");
            return false;
        }
        p.resetWalkSteps();
        p.setRouteEvent(null);
        return p.getActionManager().setAction(new Journey(p, key, target));
    }

    /**
     * Preferred tile, else the first free neighbour within four tiles (same plane).
     * Uses {@link Native950BossAreas#floorFree} so unloaded regions are loaded before the mask check
     * (plain {@link World#isFloorFree} is always false on mask -1).
     */
    static WorldTile clearArrival(WorldTile preferred) {
        if (preferred == null) return null;
        if (Native950BossAreas.floorFree(preferred, 1)) return new WorldTile(preferred);
        for (int r = 1; r <= 4; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    if (dx == 0 && dy == 0) continue;
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                    WorldTile t = new WorldTile(preferred.getX() + dx, preferred.getY() + dy, preferred.getPlane());
                    if (Native950BossAreas.floorFree(t, 1)) return t;
                }
            }
        }
        return null;
    }

    static final class Journey extends Action {
        final Player player;
        final String key;
        final WorldTile target;
        final Object controller, channel;
        WorldTile origin;
        int stage;
        long lock;

        Journey(Player p, String key, WorldTile target) {
            player = p;
            this.key = key;
            this.target = target;
            origin = new WorldTile(p);
            controller = p.getControlerManager().getControler();
            channel = p.getRealChannel();
        }

        /** Live session checks after the journey has started (lock is expected; MagicTeleports.refusal is not). */
        boolean current() {
            return player.isActive() && !player.hasFinished() && !player.isDead()
                    && player.getRealChannel() == channel && player.getRealChannel() != null && player.getRealChannel().isActive()
                    && player.getControlerManager().getControler() == controller
                    && origin.matches(player)
                    && destination(key) != null;
        }

        @Override
        public boolean start(Player p) {
            // Capture the tile after any walk-to-object finished; do not call MagicTeleports.refusal here
            // after lock - that refusal treats the journey's own lock as "Finish your current movement".
            origin = new WorldTile(p);
            if (!current() || Native950MagicTeleports.refusal(p) != null
                    || !p.getControlerManager().processObjectTeleport(target) || !current()) return false;
            if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
            p.setNextAnimation(new Animation(Native950MagicTeleports.RISE_ANIMATION));
            p.setNextGraphics(new Graphics(Native950MagicTeleports.RISE_GRAPHIC));
            p.lock(5);
            lock = p.getLockDelay();
            setActionDelay(p, 0);
            return true;
        }

        @Override
        public boolean process(Player p) {
            return p.isActive() && !p.hasFinished() && !p.isDead();
        }

        @Override
        public int processWithDelay(Player p) {
            if (stage++ == 0) return 2;
            if (stage == 2) {
                if (!current() || p.getLockDelay() != lock || p.getNextWorldTile() != null || p.hasWalkSteps()
                        || !p.getControlerManager().processObjectTeleport(target) || !current()) return -1;
                WorldTile land = clearArrival(target);
                if (land == null) return -1;
                p.setNextWorldTile(land);
                p.getControlerManager().magicTeleported(Magic.OBJECT_TELEPORT);
                p.setNextAnimation(new Animation(Native950MagicTeleports.LAND_ANIMATION));
                p.setNextGraphics(new Graphics(Native950MagicTeleports.LAND_GRAPHIC));
                return 1;
            }
            unlock(p);
            return -1;
        }

        @Override
        public void stop(Player p) {
            p.setNextAnimation(new Animation(-1));
            Native950PlayerEffects.queueClear(p);
            unlock(p);
        }

        void unlock(Player p) {
            if (lock != 0 && p.getLockDelay() == lock) p.unlock();
            lock = 0;
        }
    }
}
