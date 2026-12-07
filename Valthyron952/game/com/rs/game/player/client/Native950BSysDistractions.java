package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * BIG8 "dnd": the single boss-framework system row ({@code sys:distractions}, table id 190) that carries every
 * Distraction and Diversion into the server. The boss hooks already route NPC/object/item options, buttons, ticks and
 * the login/logout lifecycle of system modules, so each D&D is a plain {@link Native950BossModule} listed in
 * {@link #ACTIVITIES} and this row fans every hook out to them (first claimant wins for claims). A throwing activity is
 * isolated individually during lifecycle fan-out, so later activities and their UI still advance.
 */
final class Native950BSysDistractions implements Native950BossModule {
    static final String KEY = "sys:distractions";
    /** Every D&D activity, in claim order. */
    final List<Native950BossModule> activities;

    Native950BSysDistractions() { this(defaults()); }
    Native950BSysDistractions(List<Native950BossModule> activities) { this.activities = Collections.unmodifiableList(new ArrayList<>(activities)); }

    static List<Native950BossModule> defaults() {
        return Arrays.asList(
                new Native950DndShootingStar(),
                new Native950DndEvilTree(),
                new Native950DndPenguins(),
                new Native950DndTearsOfGuthix(),
                new Native950DndGodStatues(),
                new Native950DndBigChinchompa(),
                new Native950DndGiantOyster(),
                new Native950DndFamiliarisation(),
                new Native950DndGoblinRaids(),
                new Native950DndTrollInvasion(),
                new Native950DndTrollRepair(),
                new Native950DndRunesphere(),
                new Native950DndAgoroth(),
                new Native950DndCircus(),
                new Native950DndPit(),
                new Native950DndSkeletalHorror(),
                new Native950DndChampions(),
                new Native950DndRushOfBlood(),
                new Native950DndWisps(),
                new Native950DndSupplyRun(),
                new Native950DndHerbyWerby(),
                new Native950DndEffigy(),
                new Native950DndJadinko(),
                new Native950HerbloreFlashFactory(), // SKILLS11P2 herblore: Flash Powder Factory (botanist's outfit source)
                new Native950DndGuthixianCache(), // BIG8P2 dnd: former D&D, still live (Divination)
                new Native950DndTracker(),
                new Native950DndTrackerVars());
    }

    static Native950BSysDistractions live() {
        Native950BossModule m = Native950BossRegistry.module(KEY);
        return m instanceof Native950BSysDistractions ? (Native950BSysDistractions) m : null;
    }

    @SuppressWarnings("unchecked")
    static <T> T activity(Class<T> type) {
        Native950BSysDistractions sys = live();
        if (sys != null) for (Native950BossModule m : sys.activities) if (type.isInstance(m)) return (T) m;
        return null;
    }

    public String key() { return KEY; }
    public void verifyCacheBindings() { for (Native950BossModule m : activities) m.verifyCacheBindings(); }

    private int[] union(java.util.function.Function<Native950BossModule, int[]> ids) {
        Set<Integer> all = new LinkedHashSet<>();
        for (Native950BossModule m : activities) { int[] own = ids.apply(m); if (own != null) for (int id : own) all.add(id); }
        int[] out = new int[all.size()]; int i = 0; for (int id : all) out[i++] = id; return out;
    }
    public int[] npcIds() { return union(Native950BossModule::npcIds); }
    public int[] objectIds() { return union(Native950BossModule::objectIds); }
    public int[] itemIds() { return union(Native950BossModule::itemIds); }

    // ---- NPCs
    private Native950BossModule npcOwner(Player p, NPC n, int option) { for (Native950BossModule m : activities) if (m.handlesNpc(p, n, option)) return m; return null; }
    public boolean handlesNpc(Player p, NPC n, int option) { return npcOwner(p, n, option) != null; }
    public void interactNpc(Player p, NPC n, int option) { Native950BossModule m = npcOwner(p, n, option); if (m != null) m.interactNpc(p, n, option); }
    private Native950BossModule itemOnNpcOwner(Player p, NPC n, int item) { for (Native950BossModule m : activities) if (m.acceptsItemOnNpc(p, n, item)) return m; return null; }
    public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { return itemOnNpcOwner(p, n, itemId) != null; }
    public void useItemOnNpc(Player p, NPC n, int slot, int itemId) { Native950BossModule m = itemOnNpcOwner(p, n, itemId); if (m != null) m.useItemOnNpc(p, n, slot, itemId); }
    public boolean visible(Player viewer, NPC n) { for (int i = 0, s = activities.size(); i < s; i++) if (!activities.get(i).visible(viewer, n)) return false; return true; }
    public String examineNpc(Player p, NPC n) { for (Native950BossModule m : activities) { String t = m.examineNpc(p, n); if (t != null) return t; } return null; }
    public String attackRefusal(Player p, NPC n) { for (Native950BossModule m : activities) { String t = m.attackRefusal(p, n); if (t != null) return t; } return null; }
    public void onNpcDeath(Player credited, NPC n) { each("onNpcDeath", m -> m.onNpcDeath(credited, n)); }

    // ---- objects
    private Native950BossModule objectOwner(Player p, WorldObject o, int option) { for (Native950BossModule m : activities) if (m.acceptsObject(p, o, option)) return m; return null; }
    public boolean acceptsObject(Player p, WorldObject o, int option) { return objectOwner(p, o, option) != null; }
    public void useObject(Player p, WorldObject o, int option) { Native950BossModule m = objectOwner(p, o, option); if (m != null) m.useObject(p, o, option); }
    public WorldTile approach(Player p, WorldObject o, int option) { Native950BossModule m = objectOwner(p, o, option); return m == null ? null : m.approach(p, o, option); }
    public boolean matches(WorldObject o, int clickedId, Player p) { for (int i = 0, s = activities.size(); i < s; i++) if (activities.get(i).matches(o, clickedId, p)) return true; return false; }
    public String examineObject(Player p, WorldObject o) { for (Native950BossModule m : activities) { String t = m.examineObject(p, o); if (t != null) return t; } return null; }
    private Native950BossModule itemOnObjectOwner(Player p, WorldObject o, int item) { for (Native950BossModule m : activities) if (m.acceptsItemOnObject(p, o, item)) return m; return null; }
    public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { return itemOnObjectOwner(p, o, itemId) != null; }
    public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) { Native950BossModule m = itemOnObjectOwner(p, o, itemId); if (m != null) m.useItemOnObject(p, o, slot, itemId); }

    // ---- items and interfaces
    private Native950BossModule itemOwner(Player p, int id, String option) { for (Native950BossModule m : activities) if (m.handlesItem(p, id, option)) return m; return null; }
    public boolean handlesItem(Player p, int id, String option) { return itemOwner(p, id, option) != null; }
    public void useInventory(Player p, int slot, int id, String option) { Native950BossModule m = itemOwner(p, id, option); if (m != null) m.useInventory(p, slot, id, option); }
    private Native950BossModule pairOwner(Player p, int a, int b) { for (Native950BossModule m : activities) if (m.handlesPair(p, a, b)) return m; return null; }
    public boolean handlesPair(Player p, int a, int b) { return pairOwner(p, a, b) != null; }
    public boolean combine(Player p, int slotA, int idA, int slotB, int idB) { Native950BossModule m = pairOwner(p, idA, idB); return m != null && m.combine(p, slotA, idA, slotB, idB); }
    public boolean handleButton(Player p, Native950Actions.InterfaceAction action) { for (Native950BossModule m : activities) if (m.handleButton(p, action)) return true; return false; }
    public boolean text(Player p, Native950Actions.StringDialogueAction action) { for (Native950BossModule m : activities) if (m.text(p, action)) return true; return false; }

    // ---- lifecycle
    private void each(String hook, java.util.function.Consumer<Native950BossModule> call) {
        for (Native950BossModule m : activities) Native950BossHooks.run(m, hook, () -> call.accept(m));
    }
    public void afterMovement(Player p, int fromX, int fromY, int fromPlane) { each("afterMovement", m -> m.afterMovement(p, fromX, fromY, fromPlane)); }
    public void onLogin(Player p) { each("onLogin", m -> m.onLogin(p)); }
    public void onLogout(Player p) { each("onLogout", m -> m.onLogout(p)); }
    public void onPlayerDeath(Player p) { each("onPlayerDeath", m -> m.onPlayerDeath(p)); }
    public void playerTick(Player p) { each("playerTick", m -> m.playerTick(p)); }
    public String safeDeath(Player p) { for (Native950BossModule m : activities) { String t = m.safeDeath(p); if (t != null) return t; } return null; }
    public WorldTile respawnTile(Player p) { for (Native950BossModule m : activities) { WorldTile t = m.respawnTile(p); if (t != null) return t; } return null; }
    public String teleportRefusal(Player p, WorldTile destination) { for (Native950BossModule m : activities) { String t = m.teleportRefusal(p, destination); if (t != null) return t; } return null; }

    // ---- world
    public int populateRegion(int region) { int n = 0; for (Native950BossModule m : activities) n += Math.max(0, m.populateRegion(region)); return n; }
    public void worldTick() { each("worldTick", Native950BossModule::worldTick); }
    public void worldCleared() { each("worldCleared", Native950BossModule::worldCleared); }
    public String describe(Player p) { StringBuilder b = new StringBuilder(); for (Native950BossModule m : activities) { String d = m.describe(p); if (d != null && !d.isEmpty()) b.append(b.length() == 0 ? "" : "; ").append(d); } return b.toString(); }
}
