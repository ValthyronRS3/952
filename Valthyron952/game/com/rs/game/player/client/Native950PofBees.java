package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * The Manor Farm apiary ([[Beehive (player-owned farm)]], Template:Honeycomb details): seven hives, each holding up to 27
 * of every flower type (never retrievable) and up to 27 honeycombs. One honeycomb is produced about every hour while
 * flowers remain; its kind is decided on collection, weighted by the flowers stored. Collecting (Check) and Take honey
 * need insect repellent in the backpack or on the tool belt, otherwise the bees sting for 20 life points; Take honey
 * gives an ordinary honeycomb every time. Each flower has its own Farming level and gives XP per honeycomb (16 February
 * 2026 rebalance values). "Take from" with an empty bucket gives a bucket of wax.
 */
public final class Native950PofBees {
    private Native950PofBees() { }

    public static final int FIRST_HIVE = 112269, HIVES = 7, CAPACITY = 27;
    /** {flower item, level, xp x10, honeycomb}. */
    public static final int[][] FLOWERS = {
            {6010, 17, 90, 43945}, {231, 21, 150, 43953}, {6014, 25, 225, 43949}, {6012, 30, 340, 43951}, {1793, 35, 370, 43947},
            {52807, 45, 540, 52834}, {52808, 50, 640, 52835}, {52809, 55, 770, 52836}, {52810, 75, 1560, 52837}, {52811, 80, 2000, 52838}};
    static final int HONEYCOMB = 12156, BUCKET_OF_WAX = 30;

    /** Per-player hive contents (saved inside the farm state). */
    public static final class Hive {
        public final int[] flowers = new int[FLOWERS.length];
        public int ready;
        public long since;
        void write(DataOutputStream out) throws IOException { for (int f : flowers) out.writeByte(f); out.writeByte(ready); out.writeLong(since); }
        static Hive read(DataInputStream in) throws IOException {
            Hive h = new Hive();
            for (int i = 0; i < h.flowers.length; i++) { h.flowers[i] = in.readUnsignedByte(); if (h.flowers[i] > CAPACITY) throw new IOException("Overfull hive"); }
            h.ready = in.readUnsignedByte(); h.since = in.readLong();
            if (h.ready > CAPACITY || h.since < 0) throw new IOException("Invalid hive");
            return h;
        }
        int flowers() { int n = 0; for (int f : flowers) n += f; return n; }
        /** One honeycomb per full hour while there are flowers left to make it from. */
        void advance(long now) {
            if (since <= 0 || flowers() <= ready) { since = now; return; }
            while (now - since >= Native950PofFarm.HOUR && ready < CAPACITY && ready < flowers()) { ready++; since += Native950PofFarm.HOUR; }
            if (ready >= CAPACITY || ready >= flowers()) since = now;
        }
    }

    public static int hive(WorldObject o) { int h = o == null ? -1 : o.getId() - FIRST_HIVE; return h >= 0 && h < HIVES && o.getPlane() == 0 ? h : -1; }
    static int flowerIndex(int item) {
        int base = item;
        try { com.rs.cache.loaders.ItemDefinitions d = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(item); if (d != null && d.isNoted()) base = d.getCertId(); } catch (RuntimeException none) { }
        for (int i = 0; i < FLOWERS.length; i++) if (FLOWERS[i][0] == base) return i;
        return -1;
    }
    static boolean repellent(Player p) { return p.getInventory().containsItem(Native950Pof.INSECT_REPELLENT, 1) || Native950Toolbelt.has(p, Native950Pof.INSECT_REPELLENT); }
    static void sting(Player p) {
        p.sendMessage("The bees sting you! You need insect repellent to take from the hive.");
        p.applyHit(new com.rs.game.Hit(p, 20, com.rs.game.Hit.HitLook.REGULAR_DAMAGE));
    }

    static void use(Player p, Native950PofState s, int h, int option) {
        Hive hive = s.hives[h];
        hive.advance(Native950Pof.now());
        if (option == 1) {
            if (hive.ready > 0) collect(p, hive);
            else add(p, hive, -1);
        } else if (option == 2) {
            if (!repellent(p)) { sting(p); return; }
            if (Native950Skilling.giveItems(p, new Item[]{new Item(HONEYCOMB, 1)})) p.sendMessage("You take a honeycomb from the hive.");
            else p.sendMessage("You need a free backpack space for the honeycomb.");
        } else if (option == 3) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < FLOWERS.length; i++) if (hive.flowers[i] > 0) {
                if (b.length() > 0) b.append(", ");
                b.append(hive.flowers[i]).append(" ").append(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(FLOWERS[i][0]).getName().toLowerCase());
            }
            p.sendMessage(b.length() == 0 ? "This hive has no flowers stored." : "Stored flowers: " + b + ". Honeycombs ready: " + hive.ready + ".");
        } else {
            if (!repellent(p)) { sting(p); return; }
            if (Native950Skilling.exchange(p, new Item[]{new Item(Native950Pof.BUCKET, 1)}, new Item[]{new Item(BUCKET_OF_WAX, 1)})) p.sendMessage("You fill a bucket with wax.");
            else p.sendMessage("You need an empty bucket to take wax from the hive.");
        }
    }

    /** Deposits flowers (all fitting ones, or one item type) up to 27 of each, at the flower's Farming level. */
    static void add(Player p, Hive hive, int onlyItem) {
        int added = 0; String refused = null;
        for (int slot = 0; slot < 28; slot++) {
            Item it = p.getInventory().getItem(slot);
            if (it == null || onlyItem >= 0 && it.getId() != onlyItem) continue;
            int f = flowerIndex(it.getId());
            if (f < 0) continue;
            if (p.getSkills().getLevelForXp(Skills.FARMING) < FLOWERS[f][1]) { refused = "You need a Farming level of " + FLOWERS[f][1] + " to put those flowers in a hive."; continue; }
            int take = Math.min(it.getAmount(), CAPACITY - hive.flowers[f]);
            if (take <= 0) { refused = "This hive already holds 27 of those flowers."; continue; }
            if (!Native950Skilling.exchangeSlot(p, slot, it.getId(), take, new Item[0])) continue;
            hive.flowers[f] += take; added += take;
        }
        if (hive.since <= 0) hive.since = Native950Pof.now();
        if (added > 0) p.sendMessage("You place " + added + (added == 1 ? " flower" : " flowers") + " in the hive. The bees will make one honeycomb about every hour.");
        else p.sendMessage(refused != null ? refused : "There's no honey to collect yet. Use flowers on the hive to make special honeycombs.");
    }

    static void collect(Player p, Hive hive) {
        if (!repellent(p)) { sting(p); return; }
        int got = 0; double xp = 0;
        while (hive.ready > 0 && hive.flowers() > 0) {
            int roll = Native950Pof.random.nextInt(hive.flowers()), f = 0;
            while (roll >= hive.flowers[f]) { roll -= hive.flowers[f]; f++; }
            if (!Native950Skilling.giveItems(p, new Item[]{new Item(FLOWERS[f][3], 1)})) break;
            hive.flowers[f]--; hive.ready--; got++;
            xp += FLOWERS[f][2] / 10.0;
        }
        if (hive.flowers() == 0) hive.ready = 0;
        if (xp > 0) Native950Farming.award(p, -1, xp, Native950Farming.XP_GATHER, 17);
        p.sendMessage(got == 0 ? "You need more backpack space for the honeycombs." : "You collect " + got + (got == 1 ? " honeycomb" : " honeycombs") + " from the hive.");
    }
}
