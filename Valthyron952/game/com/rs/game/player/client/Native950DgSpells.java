package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.Utils;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Daemonheim spellbook and gatestones (RuneScape Wiki, <i>Dungeoneering#Spellbook</i>, <i>Dungeoneering#Gatestones</i>,
 * <i>Dungeon Home Teleport</i>, <i>Create Gatestone</i>, <i>Gatestone Teleport</i>, <i>Group gatestone</i>, <i>Group Gatestone
 * Teleport</i>, <i>Group gatestone portal</i>, <i>Gatestone 2</i>).
 *
 * <p>Cache: the six spells are rows 158-161/167/168 of the magic book enum 6740, structs 14876-14879/20279/20280 with
 * spellbook param 2871 = 4 (Daemonheim). The client's list filler (script 8426) shows book 4 while client var 1725 is at
 * least 11, which is what a floor sets on entry and clears on leaving. Levels and rune counts (2807, 2910 cosmic,
 * 2911 law) are read back from the structs at load.</p>
 * <ul>
 * <li>Dungeon Home Teleport: to the starting room, free, the home-teleport timeline; interrupted by combat.</li>
 * <li>Create Gatestone (Magic 32, 3 cosmic): a gatestone in the pack; "You have a gatestone in your pack. Making another
 *     would be pointless."; creating one while another is dropped destroys the dropped one. A dropped gatestone is seen
 *     only by the player who placed it.</li>
 * <li>Gatestone Teleport (32, no runes): to the dropped gatestone, which shatters.</li>
 * <li>Group Gatestone Teleport (42 since Dungeoneering Remastered, 3 law): to the dropped group gatestone or next to
 *     the player carrying it; without one (low complexity) to the party leader.</li>
 * <li>The party leader starts a high-complexity floor holding the group gatestone; the start room's group gatestone
 *     portal (cache objects 53124/53125/53126/7528/55606 in the high start-room templates) teleports there for free.</li>
 * <li>Gatestone 2 (Magic 90) is unlocked by the elite Daemonheim tasks ({@link #eliteTasks}).</li>
 * <li>Death drops carried gatestones where the player died; leaving destroys personal gatestones and drops the group
 *     gatestone for the rest of the party.</li>
 * </ul>
 * World thread only.
 */
final class Native950DgSpells {
    private Native950DgSpells() { }
    static final int BOOK = 4, BOOK_VARC = 1725, DUNGEON_BOOK = 11;
    static final int HOME = 14876, CREATE = 14877, TELEPORT = 14878, GROUP = 14879, CREATE_2 = 20279, TELEPORT_2 = 20280;
    static final int[] ROWS = {158, 159, 160, 161, 167, 168};
    static final int[] STRUCTS = {HOME, CREATE, TELEPORT, GROUP, CREATE_2, TELEPORT_2};
    static final String[] NAMES = {"Dungeon Home Teleport", "Create Gatestone", "Gatestone Teleport", "Group Gatestone Teleport",
            "Create Gatestone 2", "Gatestone 2 Teleport"};
    static final int GATESTONE = 17489, GATESTONE_2 = 29468, GROUP_GATESTONE = 18829;
    /** Group gatestone portal per map theme (frozen, abandoned, furnished, occult, warped). */
    static final int[] PORTAL = {53124, 53125, 53126, 7528, 55606};
    /** Surface rune ids; Native950DgBinds.costIds maps them to bound, then Daemonheim, then surface runes. */
    static final int COSMIC = 564, LAW = 563;
    /** Old High Level Alchemy without a staff (Create Gatestone trivia); gatestone and portal teleports (910 engine). */
    static final int CREATE_ANIM = 713, CREATE_GFX = 113, STONE_UP = 13288, STONE_DOWN = 13285, STONE_UP_GFX = 2516,
            STONE_DOWN_GFX = 2517, PORTAL_UP = 14279, PORTAL_GFX = 2518;
    /** Home-teleport timeline (Native950LodestoneTeleport / HomeTeleport). */
    static final int HOME_UP = 16385, HOME_DOWN = 16386, HOME_LAND = 16393, HOME_GFX = 3017, HOME_GFX_DOWN = 3018;
    static final int[] LEVEL = new int[STRUCTS.length];
    static final int[] COSMICS = new int[STRUCTS.length], LAWS = new int[STRUCTS.length];
    private static Object verified;

    /** Per-floor gatestone state. */
    static final class State {
        final Map<Player, FloorItem> stone = new IdentityHashMap<Player, FloorItem>(), stone2 = new IdentityHashMap<Player, FloorItem>();
        FloorItem group;
    }

    // ------------------------------------------------------------------ cache
    static synchronized void verify() {
        if (verified == Cache.STORE && verified != null) return;
        RS3ClientScriptMap book = RS3ClientScriptMap.getMap(6740);
        for (int i = 0; i < STRUCTS.length; i++) {
            if (book == null || book.getIntValue(ROWS[i]) != STRUCTS[i]) throw new IllegalStateException("Daemonheim spell row moved: " + NAMES[i]);
            RS3GeneralRequirementMap s = RS3GeneralRequirementMap.getMap(STRUCTS[i]);
            if (s == null || s.getValues() == null || !NAMES[i].equals(s.getValues().get(2794L)) || !Integer.valueOf(BOOK).equals(s.getValues().get(2871L)))
                throw new IllegalStateException("Daemonheim spell identity changed: " + NAMES[i]);
            LEVEL[i] = intParam(s, 2807); COSMICS[i] = intParam(s, 2910); LAWS[i] = intParam(s, 2911);
        }
        if (LEVEL[1] != 32 || COSMICS[1] != 3 || LEVEL[3] != 42 || LAWS[3] != 3 || LEVEL[4] != 90)
            throw new IllegalStateException("Daemonheim spell levels/runes changed");
        String[][] items = {{"" + GATESTONE, "Gatestone"}, {"" + GATESTONE_2, "Gatestone 2"}, {"" + GROUP_GATESTONE, "Group gatestone"}};
        for (String[] it : items) {
            com.rs.cache.loaders.ItemDefinitions d = Native950CacheItems.definition(Integer.parseInt(it[0]));
            if (d == null || !it[1].equals(d.name)) throw new IllegalStateException("Gatestone identity changed: " + it[0]);
        }
        for (int id : PORTAL) {
            com.rs.cache.loaders.ObjectDefinitions d = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id);
            if (d == null || !"Group gatestone portal".equals(d.name)) throw new IllegalStateException("Group gatestone portal identity changed: " + id);
        }
        for (int anim : new int[]{CREATE_ANIM, STONE_UP, STONE_DOWN, PORTAL_UP, HOME_UP, HOME_DOWN, HOME_LAND})
            if (Cache.STORE.getIndexes()[20].getFile(anim >>> 7, anim & 127) == null) throw new IllegalStateException("Missing teleport sequence " + anim);
        for (int gfx : new int[]{CREATE_GFX, STONE_UP_GFX, STONE_DOWN_GFX, PORTAL_GFX, HOME_GFX, HOME_GFX_DOWN})
            if (!Native950PlayerEffects.isVerifiedGraphic(gfx)) throw new IllegalStateException("Unverified teleport graphic " + gfx);
        verified = Cache.STORE;
    }
    private static int intParam(RS3GeneralRequirementMap s, long key) { Object v = s.getValues().get(key); return v instanceof Integer ? (Integer) v : 0; }

    static boolean handles(int struct) { for (int s : STRUCTS) if (s == struct) return true; return false; }
    private static int index(int struct) { for (int i = 0; i < STRUCTS.length; i++) if (STRUCTS[i] == struct) return i; return -1; }
    static boolean isGatestone(int id) { return id == GATESTONE || id == GATESTONE_2 || id == GROUP_GATESTONE; }
    static boolean isPortal(int id) { for (int p : PORTAL) if (p == id) return true; return false; }

    /** Elite Daemonheim tasks unlock Gatestone 2. The Daemonheim task set is not tracked natively yet (see the report). */
    static boolean eliteTasks(Player p) { return Native950DgTasks.eliteComplete(p); }

    // ------------------------------------------------------------------ the spellbook on the client
    /** Floor entry shows the Daemonheim spellbook (client var 1725 >= 11), leaving restores the player's own book. */
    static void showBook(Player p, boolean dungeon) {
        if (p == null || p.getRealChannel() == null) return;
        p.getRealChannel().write(Native950Packets.varc(BOOK_VARC, dungeon ? DUNGEON_BOOK : 0));
        // re-run the magic surfaces' list filler so an open book redraws with the other spellbook
        for (int[] r : Native950PowersUi.SURFACES)
            if ((r[0] == 5 || r[0] == 33 || r[0] == 34 || r[0] == 35 || r[0] == 36) && Native950PowersUi.mounted(p, r[1]))
                p.getRealChannel().write(Native950Packets.runClientScript(8422, r[5], r[6], r[7], r[8]));
    }

    // ------------------------------------------------------------------ casting
    /** Native950PowersUi hook: a click on one of the six Daemonheim spell rows. */
    static void cast(Player p, int struct) {
        verify();
        int i = index(struct);
        if (i < 0) return;
        Native950DgFloor f = Native950DgFloor.of(p);
        if (f == null || !(f.contains(p) || Native950BDungeoneeringFloorBosses.owns(p))) { p.sendMessage("You can only cast " + NAMES[i] + " inside a dungeon."); return; }
        if (p.getSkills().getLevel(Skills.MAGIC) < LEVEL[i]) { p.sendMessage("You need a Magic level of " + LEVEL[i] + " to cast " + NAMES[i] + "."); return; }
        if ((struct == CREATE_2 || struct == TELEPORT_2) && !eliteTasks(p)) { p.sendMessage("Unlocked from the Elite Daemonheim Area Task Set."); return; }
        if (p.isDead() || p.isLocked() || p.getNextWorldTile() != null) return;
        switch (struct) {
            case HOME: home(p, f); return;
            case CREATE: create(p, f, false); return;
            case CREATE_2: create(p, f, true); return;
            case TELEPORT: stoneTeleport(p, f, false); return;
            case TELEPORT_2: stoneTeleport(p, f, true); return;
            case GROUP: groupTeleport(p, f, false); return;
            default:
        }
    }

    /** Bill of one Daemonheim spell (bound, then Daemonheim, then surface runes), or null when the pack cannot pay. */
    static Item[] runes(Player p, int i) {
        List<Item> bill = new ArrayList<Item>();
        if (!allocate(p, COSMIC, COSMICS[i], bill) || !allocate(p, LAW, LAWS[i], bill)) return null;
        return bill.toArray(new Item[0]);
    }
    private static boolean allocate(Player p, int rune, int wanted, List<Item> bill) {
        for (int id : Native950DgBinds.costIds(p, rune)) {
            if (wanted <= 0) break;
            int held = p.getInventory().items.getNumberOf(id);
            int take = Math.min(wanted, held);
            if (take > 0) { bill.add(new Item(id, take)); wanted -= take; }
        }
        return wanted <= 0;
    }

    private static void create(Player p, Native950DgFloor f, boolean second) {
        int item = second ? GATESTONE_2 : GATESTONE, i = second ? 4 : 1;
        if (p.getInventory().containsItem(item, 1)) { p.sendMessage("You have a gatestone in your pack. Making another would be pointless."); return; }
        Item[] bill = runes(p, i);
        if (bill == null) { p.sendMessage("You do not have the runes to cast " + NAMES[i] + ": 3 cosmic runes."); return; }
        if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need a free backpack slot for the gatestone."); return; }
        if (!Native950Skilling.exchange(p, bill, new Item[]{new Item(item)})) { p.sendMessage("You no longer have the runes for " + NAMES[i] + "."); return; }
        // "Creating a gatestone while one is currently dropped destroys the dropped gatestone."
        Map<Player, FloorItem> placed = second ? f.spells.stone2 : f.spells.stone;
        FloorItem old = placed.remove(p);
        if (old != null) removeGround(old);
        p.setNextAnimation(new Animation(CREATE_ANIM));
        p.setNextGraphics(new Graphics(CREATE_GFX));
        if (second) p.getSkills().addXp(Skills.MAGIC, 0.1); // Create Gatestone 2 infobox: 0.1 (Create Gatestone: 0)
    }

    /** Native950Interactions Drop hook: gatestones are placed on the floor instead of the ordinary drop. */
    static boolean handlesDrop(Player p, int itemId) { return isGatestone(itemId) && Native950DgFloor.of(p) != null; }
    static void drop(Player p, int slot, int itemId) {
        Native950DgFloor f = Native950DgFloor.of(p);
        if (f == null || slot < 0 || slot >= 28) return;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId || p.isDead() || p.isLocked() || p.getNextWorldTile() != null) return;
        if (!f.contains(p)) { p.sendMessage("You cannot place a gatestone here."); return; }
        WorldTile at = new WorldTile(p);
        p.getInventory().items.set(slot, null); p.getInventory().refresh();
        place(p, f, itemId, at);
        p.resetWalkSteps(); p.setRouteEvent(null);
        if (itemId != GROUP_GATESTONE) p.sendMessage("You place the gatestone. You can teleport back to it at any time.");
    }
    /** A personal gatestone is seen only by its owner; the group gatestone by the whole party. */
    private static void place(Player p, Native950DgFloor f, int itemId, WorldTile at) {
        FloorItem item = itemId == GROUP_GATESTONE ? World.addGroundItem(new Item(itemId), at, null, false, -1, 2, -1, false)
                : World.addGroundItem(new Item(itemId), at, p, true, -1, 2, -1, false);
        if (item == null) return;
        item.markNative950();
        if (itemId == GROUP_GATESTONE) { if (f.spells.group != null) removeGround(f.spells.group); f.spells.group = item; }
        else {
            FloorItem old = (itemId == GATESTONE ? f.spells.stone : f.spells.stone2).put(p, item);
            if (old != null && old != item) removeGround(old);
        }
    }
    static void removeGround(FloorItem item) {
        if (item == null) return;
        World.getRegion(item.getTile().getRegionId()).getGroundItemsSafe().removeIf(x -> x == item);
    }
    private static boolean onGround(FloorItem item) {
        return item != null && World.getRegion(item.getTile().getRegionId()).getGroundItemsSafe().stream().anyMatch(x -> x == item);
    }

    private static void stoneTeleport(Player p, Native950DgFloor f, boolean second) {
        Map<Player, FloorItem> placed = second ? f.spells.stone2 : f.spells.stone;
        FloorItem stone = placed.get(p);
        if (stone == null || !onGround(stone)) { placed.remove(p); p.sendMessage("You currently do not have an active gatestone."); return; }
        if (!f.contains(stone.getTile())) { p.sendMessage("You cannot teleport there."); return; }
        if (luminescent(p, f)) { p.sendMessage("A powerful force prevents you from teleporting."); return; }
        placed.remove(p);
        removeGround(stone); // "Players may only teleport once per stone, as the gatestone shatters"
        start(p, f, new WorldTile(stone.getTile()), STONE_UP, STONE_UP_GFX, STONE_DOWN, STONE_DOWN_GFX, 3);
    }

    /** Where the group gatestone is: on the floor, next to its carrier, or (none: low complexity) the leader. */
    static WorldTile groupTarget(Native950DgFloor f) {
        if (f.spells.group != null && onGround(f.spells.group)) return new WorldTile(f.spells.group.getTile());
        for (Player m : f.members) if (m.getInventory().containsItem(GROUP_GATESTONE, 1) && f.contains(m)) return new WorldTile(m);
        Player leader = f.members.isEmpty() ? null : Native950DgParty.members(f.members.get(0)).get(0);
        if (leader != null && f.member(leader) && f.contains(leader)) return new WorldTile(leader);
        return f.members.isEmpty() || !f.contains(f.members.get(0)) ? null : new WorldTile(f.members.get(0));
    }

    private static void groupTeleport(Player p, Native950DgFloor f, boolean portal) {
        WorldTile target = groupTarget(f);
        if (target == null) { p.sendMessage(portal ? "The portal is inactive." : "There is no group gatestone to teleport to."); return; }
        if (!portal) {
            if (luminescent(p, f)) { p.sendMessage("A powerful force prevents you from teleporting."); return; }
            Item[] bill = runes(p, 3);
            if (bill == null) { p.sendMessage("You do not have the runes to cast Group Gatestone Teleport: 3 law runes."); return; }
            if (!Native950Skilling.exchange(p, bill, new Item[0])) { p.sendMessage("You no longer have the runes for Group Gatestone Teleport."); return; }
            start(p, f, target, STONE_UP, STONE_UP_GFX, STONE_DOWN, STONE_DOWN_GFX, 3);
        } else start(p, f, target, PORTAL_UP, PORTAL_GFX, STONE_DOWN, STONE_DOWN_GFX, 1);
    }

    /** Luminescent icefiend's room forbids gatestone teleports (Gatestone Teleport trivia). */
    private static boolean luminescent(Player p, Native950DgFloor f) {
        return Native950BDungeoneeringFloorBosses.owns(p) && f.bossRoom != null && f.bossRoom.name != null && f.bossRoom.name.toLowerCase().contains("luminescent icefiend");
    }

    private static void home(Player p, Native950DgFloor f) {
        String refusal = combatRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); return; }
        p.resetWalkSteps(); p.setRouteEvent(null);
        p.getActionManager().setAction(new HomeJourney(f));
    }
    private static String combatRefusal(Player p) {
        long now = Utils.currentTimeMillis();
        if (p.getAttackedByDelay() + 10000 > now || p.getAttackingDelay() + 10000 > now)
            return "You cannot home teleport until 10 seconds after the end of combat.";
        return null;
    }

    /** Portal "Enter": the start room's group gatestone portal. */
    static void portal(Player p, Native950DgFloor f) {
        verify();
        if (p.isDead() || p.isLocked() || p.getNextWorldTile() != null) return;
        groupTeleport(p, f, true);
    }

    /** Short teleport inside the floor (boss chamber included): rise, {@code ticks}, arrive. */
    private static void start(final Player p, final Native950DgFloor f, final WorldTile to, int up, int upGfx, final int down, final int downGfx, final int ticks) {
        if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
        p.resetWalkSteps(); p.setRouteEvent(null);
        p.setNextAnimation(new Animation(up));
        p.setNextGraphics(new Graphics(upGfx));
        p.lock(ticks + 1);
        final long lock = p.getLockDelay();
        com.rs.game.tasks.WorldTasksManager.schedule(new com.rs.game.tasks.WorldTask() {
            @Override public void run() {
                stop();
                if (p.hasFinished() || p.isDead() || f.ended || Native950DgFloor.of(p) != f) { if (p.getLockDelay() == lock) p.unlock(); return; }
                f.teleportWithin(p, to);
                p.setNextAnimation(new Animation(down));
                p.setNextGraphics(new Graphics(downGfx));
                if (p.getLockDelay() == lock) p.unlock();
            }
        }, ticks);
    }

    /** Dungeon Home Teleport: the home-teleport timeline (depart, 18 ticks, arrive, land), interrupted by combat. */
    static final class HomeJourney extends Action {
        private final Native950DgFloor f;
        private int tick;
        private long lock;
        HomeJourney(Native950DgFloor f) { this.f = f; }
        @Override public boolean start(Player p) { return combatRefusal(p) == null && Native950DgFloor.of(p) == f; }
        @Override public boolean process(Player p) {
            if (p.isDead() || p.hasFinished() || f.ended || Native950DgFloor.of(p) != f) return false;
            if (tick < 18 && combatRefusal(p) != null) { p.sendMessage("Your teleport is interrupted by combat."); return false; }
            return true;
        }
        @Override public int processWithDelay(Player p) {
            int t = tick++;
            if (t == 0) { p.setNextAnimation(new Animation(HOME_UP)); p.setNextGraphics(new Graphics(HOME_GFX)); }
            else if (t == 18) {
                if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
                p.lock(8); lock = p.getLockDelay();
                f.teleportWithin(p, f.startTile());
            } else if (t == 19) { p.setNextGraphics(new Graphics(HOME_GFX_DOWN)); p.setNextAnimation(new Animation(HOME_DOWN)); }
            else if (t == 24) { p.setNextAnimation(new Animation(HOME_LAND)); if (lock != 0 && p.getLockDelay() == lock) p.unlock(); return -1; }
            return 0;
        }
        @Override public void stop(Player p) {
            if (tick < 19) p.setNextAnimation(new Animation(-1));
            if (lock != 0 && p.getLockDelay() == lock) p.unlock();
        }
    }

    // ------------------------------------------------------------------ floor lifecycle
    /** High complexity: "The party leader will receive a group gatestone at the start". */
    static void floorStarted(Native950DgFloor f, Player leader) {
        verify();
        for (Player m : f.members) { showBook(m, true); Native950DgFletching.knife(m,true); Native950DgCrafting.needle(m,true); Native950DgSmithing.publishHammer(m,true); }
        if (!f.high || leader == null || !f.member(leader)) return;
        if (!Native950Skilling.giveItem(leader, GROUP_GATESTONE, 1)) place(leader, f, GROUP_GATESTONE, f.startTile());
    }

    /** Dungeoneering#Death: "All items are retained except for carried gatestones, which are dropped at the site of death." */
    static void onDeath(Player p, Native950DgFloor f) {
        if (f == null || !f.contains(p)) return;
        WorldTile at = new WorldTile(p);
        for (int id : new int[]{GATESTONE, GATESTONE_2, GROUP_GATESTONE}) {
            if (!p.getInventory().containsItem(id, 1)) continue;
            p.getInventory().deleteItem(id, 1);
            place(p, f, id, at);
            p.sendMessage(id == GROUP_GATESTONE ? "Your group gatestone drops to the floor as you die." : "Your gatestone drops to the floor as you die.");
        }
    }

    /** Leaving the floor: personal gatestones are destroyed, a carried group gatestone stays with the party. */
    static void leave(Player p, Native950DgFloor f) {
        showBook(p, false);
        Native950DgFletching.knife(p,false);
        Native950DgCrafting.needle(p,false);
        Native950DgSmithing.publishHammer(p,false);
        Native950DgPotions.leave(p);
        if (f == null) return;
        removeGround(f.spells.stone.remove(p));
        removeGround(f.spells.stone2.remove(p));
        boolean others = false;
        for (Player m : f.members) if (m != p) others = true;
        for (int slot = 0; slot < 28; slot++) {
            Item held = p.getInventory().getItem(slot);
            if (held == null || !isGatestone(held.getId())) continue;
            p.getInventory().items.set(slot, null);
            if (held.getId() == GROUP_GATESTONE && others && !f.ended) place(p, f, GROUP_GATESTONE, f.contains(p) ? new WorldTile(p) : f.startTile());
        }
        p.getInventory().refresh();
    }

    static void end(Native950DgFloor f) {
        for (FloorItem i : f.spells.stone.values()) removeGround(i);
        for (FloorItem i : f.spells.stone2.values()) removeGround(i);
        removeGround(f.spells.group);
        f.spells.stone.clear(); f.spells.stone2.clear(); f.spells.group = null;
    }

    /** Groups for acceptance programs. */
    static FloorItem placed(Native950DgFloor f, Player p, boolean second) { return (second ? f.spells.stone2 : f.spells.stone).get(p); }
    static WorldObject portalObject(Native950DgFloor f) {
        Native950DgLayout.Room s = f.layout.start();
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
            WorldObject o = World.getObjectWithType(f.tile(s, x, y), 10);
            if (o != null && isPortal(o.getId())) return o;
        }
        return null;
    }
}
