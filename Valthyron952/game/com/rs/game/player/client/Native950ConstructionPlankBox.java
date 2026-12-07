package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.Player;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * SKILLS11 construction: the plank box (item 51022; RS3 wiki "Plank box"). Holds 25 of each of the eleven plank types,
 * 50 after upgrade 1 and 100 after upgrade 2 (Estate Agents Shop). Fill takes unnoted planks from the backpack; Remove
 * returns them; Inspect lists the contents. Planks in the box are used automatically when repairing contract furniture,
 * after the backpack's own planks ("the planks in their backpack will be used first"). The contents and upgrades live in
 * feature tag 137, not on the item, so destroying and reclaiming the box keeps the planks (wiki).
 */
public final class Native950ConstructionPlankBox {
    private Native950ConstructionPlankBox() { }

    public static final int TAG = 137, VERSION = 1, ITEM = 51022;
    /** Plank, oak, willow, teak, maple, acadia, mahogany, yew, magic, elder, eternal (the wiki's fill-cost table). */
    public static final int[] PLANKS = { 960, 8778, 54860, 8780, 54862, 54864, 8782, 54866, 54868, 54870, 63190 };
    static final int[] CAPACITY = { 25, 50, 100 };

    static final class State {
        int upgrades; final int[] held = new int[PLANKS.length];
        byte[] encode() {
            try {
                ByteArrayOutputStream b = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(b);
                out.writeByte(VERSION); out.writeByte(upgrades); for (int h : held) out.writeShort(h);
                return b.toByteArray();
            } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        }
        static State decode(byte[] data) throws IOException {
            State s = new State();
            if (data == null) return s;
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
            if (in.readUnsignedByte() != VERSION) throw new IOException("plank box version");
            s.upgrades = in.readUnsignedByte();
            if (s.upgrades > 2) throw new IOException("plank box upgrades");
            for (int i = 0; i < PLANKS.length; i++) { s.held[i] = in.readUnsignedShort(); if (s.held[i] > CAPACITY[s.upgrades]) throw new IOException("plank box count"); }
            if (in.available() != 0) throw new IOException("plank box trailing");
            return s;
        }
    }
    public static boolean validSaved(byte[] data) { try { State.decode(data); return true; } catch (IOException | RuntimeException bad) { return false; } }
    private static final Object KEY = new Object();
    static State state(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof State) return (State) o;
        State s;
        try { s = State.decode(Native950FeatureState.stored(p).get(TAG)); } catch (IOException | RuntimeException corrupt) { s = new State(); }
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }
    static void save(Player p, State s) {
        boolean empty = s.upgrades == 0;
        for (int h : s.held) empty &= h == 0;
        Native950FeatureState.put(p, TAG, empty ? null : s.encode());
        publish(p);
    }
    /** CS15393 adds container895 only while item51022 is carried; its fixed layout is in cache2/5/895. */
    private static final int[] DISPLAY_PLANKS = {960, 8778, 8780, 8782, 54860, 54862, 54864, 54866, 54868, 54870, 63190};
    private static Object verified;
    public static void publish(Player p) {
        if (p == null || !p.isNative950() || p.getRealChannel() == null || !p.getRealChannel().isActive()
                || com.rs.cache.Cache.STORE == null || !com.rs.cache.Cache.isFlatReadOnly()) return;
        verify(); State s = state(p); int[] ids = DISPLAY_PLANKS.clone(), amounts = new int[DISPLAY_PLANKS.length];
        for (int i = 0; i < DISPLAY_PLANKS.length; i++) { amounts[i] = s.held[slot(DISPLAY_PLANKS[i])]; if (amounts[i] == 0) ids[i] = -1; }
        p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.inventoryFull(895, false, ids, amounts));
    }
    public static synchronized void verify() {
        if (verified == com.rs.cache.Cache.STORE && verified != null) return;
        if (com.rs.cache.Cache.STORE == null || !com.rs.cache.Cache.isFlatReadOnly()) throw new IllegalStateException("Paired cache required for plank box");
        int[][] files = {{2, 5, 895}, {12, 15393, 0}, {12, 7115, 0}, {19, ITEM >>> 8, ITEM & 255}};
        String[] hashes = {"c93c71e4061c1e089547b51ffd70ca3ddcb20d6bf39b05c99d166d72d8aafb5b", "316fdfe804651208a45aff5c26b68e31bd80f80ffd94aabafb18e0f24837977a",
                "08361419c9735f88c880200f434c331231d265c0e9fc2d1efb94de3ba1320a5f", "430cd81f93b71479e8d3b8fb993623df9ba211df6bfd6710311c458240ac64c7"};
        try {
            for (int i = 0; i < files.length; i++) {
                byte[] raw = com.rs.cache.Cache.STORE.getIndexes()[files[i][0]].getFile(files[i][1], files[i][2]);
                StringBuilder hash = new StringBuilder(); for (byte b : java.security.MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
                if (!hashes[i].equals(hash.toString())) throw new IllegalStateException("Changed plank-box UI binding " + files[i][1]);
            }
            verified = com.rs.cache.Cache.STORE;
        } catch (RuntimeException bad) { throw bad; } catch (Exception bad) { throw new IllegalStateException("Plank box cache", bad); }
    }
    static void forget(Player p) { p.getTemporaryAttributtes().remove(KEY); }

    static int slot(int plank) { for (int i = 0; i < PLANKS.length; i++) if (PLANKS[i] == plank) return i; return -1; }
    public static int capacity(Player p) { return CAPACITY[state(p).upgrades]; }
    public static int upgrades(Player p) { return state(p).upgrades; }
    static void upgrade(Player p, int level) {
        State s = state(p); s.upgrades = Math.max(s.upgrades, level); save(p, s);
        p.sendMessage("Your plank box can now hold " + CAPACITY[s.upgrades] + " of each plank.");
    }

    /** Planks of this type in the box, counted only while the box is in the backpack. */
    public static int held(Player p, int plank) {
        int i = slot(plank);
        return i < 0 || !p.getInventory().containsItem(ITEM, 1) ? 0 : state(p).held[i];
    }
    static void take(Player p, int plank, int amount) {
        State s = state(p); int i = slot(plank);
        if (i < 0 || s.held[i] < amount) throw new IllegalStateException("plank box underflow");
        s.held[i] -= amount; save(p, s);
    }

    /** "Fill": every unnoted plank in the backpack, up to the capacity of each type. */
    public static int fill(Player p) {
        State s = state(p); int cap = CAPACITY[s.upgrades], moved = 0;
        for (int i = 0; i < PLANKS.length; i++) {
            int n = Math.min(cap - s.held[i], p.getInventory().items.getNumberOf(PLANKS[i]));
            if (n <= 0 || !Native950Skilling.consumeItem(p, PLANKS[i], n)) continue;
            s.held[i] += n; moved += n;
        }
        save(p, s);
        p.sendMessage(moved == 0 ? "You have no planks that fit in the box." : "You put " + moved + " plank" + (moved == 1 ? "" : "s") + " into the box.");
        return moved;
    }

    /** "Remove": as many planks as the backpack has room for. */
    public static int empty(Player p) {
        State s = state(p); int moved = 0;
        for (int i = 0; i < PLANKS.length; i++) {
            int n = s.held[i];
            while (n > 0 && !Native950Skilling.hasSpace(p, PLANKS[i], n)) n--;
            if (n <= 0 || !Native950Skilling.giveItem(p, PLANKS[i], n)) continue;
            s.held[i] -= n; moved += n;
        }
        save(p, s);
        p.sendMessage(moved == 0 ? "You have no room to take any planks out." : "You take " + moved + " plank" + (moved == 1 ? "" : "s") + " out of the box.");
        return moved;
    }

    /** "Inspect". */
    public static String inspect(Player p) {
        State s = state(p); List<String> parts = new ArrayList<>();
        for (int i = 0; i < PLANKS.length; i++) if (s.held[i] > 0) parts.add(s.held[i] + " x " + ItemDefinitions.getItemDefinitions(PLANKS[i]).getName());
        String text = parts.isEmpty() ? "The plank box is empty." : "The plank box contains: " + String.join(", ", parts) + ".";
        p.sendMessage(text + " (Capacity " + CAPACITY[s.upgrades] + " of each plank.)");
        return text;
    }

    static boolean handlesItem(int id, String option) {
        return id == ITEM && ("Fill".equalsIgnoreCase(option) || "Remove".equalsIgnoreCase(option) || "Inspect".equalsIgnoreCase(option));
    }
    static void use(Player p, String option) {
        if ("Fill".equalsIgnoreCase(option)) fill(p); else if ("Remove".equalsIgnoreCase(option)) empty(p); else inspect(p);
    }
}
