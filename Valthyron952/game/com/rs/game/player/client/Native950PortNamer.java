package com.rs.game.player.client;

import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PortState.Ship;
import com.rs.network.protocol.modern950.Native950Actions;

/**
 * The Ship Name Creator (interface 1072; RS3 wiki "Player-owned port/Interfaces#Ship Name Creator", "Player-owned
 * port/Ship names", fetched 28 Sep 2026), opened from the pencil / "Rename" of a ship in the port's Ships panel
 * (1275, the Minigames tab). Every word list is the client's: prefix enum 1014, first part 1015 (filter categories
 * enum 1016, filter names 1017), second part 1018 (filters 1019 / 1020); client scripts 5493/5494/5524 draw the
 * editor from these variables, which the server owns:
 *
 * <ul>
 *   <li>varp 3374: ship being renamed (1..4); varp 3375: part being edited (1 prefix, 2 first, 3 second);
 *       varp 3376: the word-list filter category; varp 3377: the name being edited (varbits 17030 prefix,
 *       17031 first part, 17032 second part). The saved names are varps 3382/3384/3386/3388 (the ship name
 *       varbits of {@link Native950PortVars}); Save and Revert light up while 3377 differs from the saved name.</li>
 *   <li>Buttons: 2 next ship, 3 previous ship, 4/7/10 edit the prefix/first/second part, 14 randomise the whole name,
 *       15 randomise the part, 18 a word of the list (slot = the word's enum key), 24 the filter dropdown (rows
 *       1477:897, as the production interface's dropdown), 29 Save, 30 Revert, 32 Close.</li>
 * </ul>
 * The wiki: a name can be changed at sea or in port, for every ship slot whether unlocked or not.
 */
public final class Native950PortNamer {
    private Native950PortNamer() { }

    public static final int NAMER = 1072;
    static final int SHIP_VARP = 3374, PART_VARP = 3375, FILTER_VARP = 3376, EDIT_VARP = 3377;
    static final int PREFIX_ENUM = 1014, FIRST_ENUM = 1015, SECOND_ENUM = 1018, FIRST_FILTERS = 1016, FIRST_FILTER_NAMES = 1017,
            SECOND_FILTERS = 1019, SECOND_FILTER_NAMES = 1020;

    private static final Object KEY = new Object();
    static final class Edit { int ship = 1, part = 1, filter = 1, prefix, first, second; boolean dropdown; }
    static Edit edit(Player p) { Object o = p.getTemporaryAttributtes().get(KEY); if (o instanceof Edit) return (Edit) o; Edit e = new Edit(); p.getTemporaryAttributtes().put(KEY, e); return e; }

    /** Opens the creator on ship {@code ship} (1..4). */
    public static void open(Player p, int ship) {
        Edit e = edit(p);
        e.ship = Math.max(1, Math.min(4, ship)); e.part = 1; e.filter = 1; e.dropdown = false;
        load(p, e);
        Native950PortUi.open(p, NAMER);
        publish(p, e);
    }
    static void load(Player p, Edit e) {
        Ship sh = Native950Port.port(p).ships[e.ship - 1];
        e.prefix = sh.namePrefix; e.first = sh.name1; e.second = sh.name2;
    }
    static int word(Edit e) { return e.prefix & 15 | (e.first & 1023) << 4 | (e.second & 2047) << 14; }
    static void publish(Player p, Edit e) {
        Native950PortVars.send(p, SHIP_VARP, e.ship);
        Native950PortVars.send(p, PART_VARP, e.part);
        Native950PortVars.send(p, FILTER_VARP, e.filter);
        Native950PortVars.send(p, EDIT_VARP, word(e));
    }
    static int size(int enumId) { RS3ClientScriptMap m = RS3ClientScriptMap.getMap(enumId); return m == null ? 0 : m.getSize(); }
    static int random(int enumId) { int n = size(enumId); return n <= 1 ? 0 : 1 + Native950Port.random.nextInt(n - 1); }

    /** Buttons of 1072 (and its filter dropdown rows 1477:897). */
    public static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        Edit e = edit(p);
        if (a.interfaceId() == 1477 && a.componentId() == 897) {
            if (!e.dropdown) return false;
            e.dropdown = false;
            p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.interfaceEvents(1477, 897, 0, 1023, 0));
            int names = e.part == 2 ? FIRST_FILTER_NAMES : e.part == 3 ? SECOND_FILTER_NAMES : -1;
            if (names > 0 && a.slot() >= 0 && a.slot() < size(names)) e.filter = a.slot();
            publish(p, e); return true;
        }
        if (a.interfaceId() != NAMER) return false;
        switch (a.componentId()) {
            case 2: e.ship = e.ship % 4 + 1; load(p, e); break;
            case 3: e.ship = (e.ship + 2) % 4 + 1; load(p, e); break;
            case 4: e.part = 1; break;
            case 7: e.part = 2; break;
            case 10: e.part = 3; break;
            case 14: e.prefix = random(PREFIX_ENUM) % 16; e.first = random(FIRST_ENUM); e.second = random(SECOND_ENUM); break;
            case 15:
                if (e.part == 1) e.prefix = random(PREFIX_ENUM) % 16; else if (e.part == 2) e.first = random(FIRST_ENUM); else e.second = random(SECOND_ENUM);
                break;
            case 18: {
                int w = a.slot();
                int list = e.part == 1 ? PREFIX_ENUM : e.part == 2 ? FIRST_ENUM : SECOND_ENUM;
                if (w < 0 || w >= size(list)) break;
                if (e.part == 1) e.prefix = w & 15; else if (e.part == 2) e.first = w & 1023; else e.second = w & 2047;
                break;
            }
            case 24: {
                int names = e.part == 2 ? FIRST_FILTER_NAMES : e.part == 3 ? SECOND_FILTER_NAMES : -1;
                if (names > 0) { e.dropdown = true; p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.interfaceEvents(1477, 897, 0, Math.max(0, size(names) - 1), 2)); }
                break;
            }
            case 29: {
                Native950PortState s = Native950Port.port(p);
                Ship sh = s.ships[e.ship - 1];
                sh.namePrefix = e.prefix; sh.name1 = e.first; sh.name2 = e.second;
                Native950Port.save(p);
                p.sendMessage("Your ship will now be known as " + Native950PortUi.shipName(s, e.ship - 1) + ".");
                Native950PortUi.refreshVars(p);
                break;
            }
            case 30: load(p, e); break;
            case 32: Native950PortUi.close(p); return true;
            default: return true;
        }
        publish(p, e);
        return true;
    }
    static void bindEvents(Player p) {
        for (int c : new int[]{2, 3, 4, 7, 10, 14, 15, 24, 29, 30, 32}) Native950PortUi.events(p, NAMER, c, -1, -1, 2);
        Native950PortUi.events(p, NAMER, 18, 0, 2047, 2);
    }
}
