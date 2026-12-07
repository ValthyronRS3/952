package com.rs.game.player.client;

import com.rs.game.player.Player;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.function.LongSupplier;

/**
 * The Arc's saved progress (big8 arc pass), feature-state tag {@link #TAG} (65, from the arc range 65-69).
 *
 * <p>What the RS3 wiki says a player carries between sessions in the Arc:
 * <ul>
 *   <li><b>Chimes</b> and <b>taijitu</b> - both "automatically added into the currency pouch and cannot be taken
 *       out" (wiki <i>Chimes</i>, <i>Taijitu</i>); here the pouch balance is this record, and the backpack items
 *       (37753, 37758) are turned into balance by their cache option "Convert".</li>
 *   <li>The <b>daily trade cap</b>: "Initially, a maximum of 20,000 chimes can be earned per day through trade"
 *       (+5,000 per Waiko Reward Shop tier), and Rosie's 5 free supplies "every day".</li>
 *   <li><b>Uncharted isle supplies</b> (currency pouch too; cap 200 before upgrades).</li>
 *   <li>The <b>Waiko Reward Shop</b> unlocks and upgrade tiers, the <b>current contract</b> and the day's contract
 *       count, and small <b>Arc journal</b> discovery bitmasks (islands visited, birds spotted).</li>
 * </ul>
 * Days roll over at 00:00 UTC (the RuneScape daily reset). An absent tag (every save made before this pass) is a
 * fresh, empty record; an unreadable one is treated the same and never throws into the save path.
 */
final class Native950ArcState {
    static final int TAG = 65, VERSION = 1;
    /** Milliseconds-since-epoch source; acceptances replace it to step across daily resets. */
    static volatile LongSupplier clock = System::currentTimeMillis;

    // ---- upgrade/unlock bits (Waiko Reward Shop) ----
    static final int UNLOCK_GRILL = 1, UNLOCK_CAMPFIRE = 2, UNLOCK_DEPOSIT_BOX = 4, UNLOCK_GURU = 8, UNLOCK_JOURNAL_TELETABS = 16;
    /** PASS 2 Waiko Reward Shop unlocks (same saved int): the three Divination animation overrides, the crystal tool siphon
     *  blueprint, the bonecrusher upgrade, the spirit dragon pet and the three port armour overrides. */
    static final int UNLOCK_ANC_DIV_1 = 32, UNLOCK_ANC_DIV_2 = 64, UNLOCK_ANC_CONVERSION = 128, UNLOCK_CRYSTAL_SIPHON = 256,
            UNLOCK_BONECRUSHER = 512, UNLOCK_SPIRIT_DRAGON = 1024, UNLOCK_GU_RONIN = 2048, UNLOCK_DEATH_LOTUS = 4096, UNLOCK_SEASINGER = 8192;

    long chimes;
    int taijitu;
    int supplies;
    /** UTC epoch day of the counters below. */
    int day;
    int tradedToday;
    boolean freeSuppliesTaken;
    int contractsToday;
    /** Tiers bought: chime cap 0-2, supplies cap 0-4, contracts/day 0-4, supply cost 0-5, commodity price 0-2. */
    int chimeCapTier, suppliesCapTier, contractTier, supplyCostTier, commodityTier;
    int unlocks;
    /** Active contract, or giver 0 for none. */
    int contractGiver, contractKind, contractTarget, contractRequired, contractProgress, contractChimes;
    double contractXp;
    int contractSkill;
    /** Arc journal bits: islands visited (Native950ArcIslands ordinal), birds spotted (index into the bird list). */
    int islandsVisited, birdsSpotted;
    /** Contract preferences: Sojobo's "uncharted only" toggle and his combat-skill choice. */
    boolean unchartedOnly;
    int combatSkill;
    /** The claimed uncharted isle (0 = none): its generation seed and voyage size, rebuilt for 3 supplies. */
    long claimSeed;
    int claimKind;
    /** Tortle portals charged on The Islands That Once Were Turtles: 0 none, 1 fort/middle, 2 + west pair, 3 + Waiko (varbit 33874). */
    int portalTier;
    /** Kami caught: bits 0-15 one per kind (bakami 23430.., orokami 23438..), bit 16/17 Sensei Seaworth's reward choice. */
    int kamiCaught;
    /** Rosie's unclaimed free supplies ("5 free supplies each day ... Rosie can hold up to 50"), and the day last credited. */
    int freeSuppliesPending, freeSuppliesDay;
    /** Berry planter: bits 0-4 spot A, 5-9 spot B (0 empty, else berry index + 1); plant times in epoch minutes; berries grown (bit 16 = Ani's reward). */
    int berrySlots; long berryPlantedA, berryPlantedB; int berriesFound;
    /** PASS 2: the player's own Arc store shelves ("any item that was sold to the shop by the player will be kept
     *  permanently"): key {@code container * 65536 + item}, value the amount. */
    final java.util.Map<Integer, Integer> shopStock = new java.util.TreeMap<>();
    /** PASS 2: Arc teletabs stored in the journal ("up to 1000 stored by using the teletab on the Arc journal"), by
     *  {@link Native950ArcTravel.Island} ordinal 0-6; contract contacts kept in the journal (up to 25). */
    final int[] storedTabs = new int[7];
    int contractContacts;
    /** PASS 2: castaways met (bit per castaway 0-9), bottles revealed (bit 16+), mushrooms discovered (bit per kind). */
    int castaways, mushroomsFound;
    /** PASS 2: the claimed isle's islet ({@link Native950ArcUncharted.Shape} ordinal; every pass-1 claim reads 0, the
     *  turtle islet), whether its chest has been opened, the day's kept stocks of its nodes (node key -> left, for
     *  {@link #claimStockDay}) and its customisations {loc, local x, local y, rotation} (the planted flag first). */
    int claimShape; boolean claimChestOpened; int claimStockDay;
    final java.util.Map<Integer, Integer> claimStock = new java.util.TreeMap<>();
    final java.util.List<int[]> decor = new java.util.ArrayList<>();

    int berry(int slot) { return ((berrySlots >> (slot * 5)) & 31) - 1; }
    long plantedAt(int slot) { return slot == 0 ? berryPlantedA : berryPlantedB; }
    void setBerry(int slot, int berry, long at) {
        berrySlots = (berrySlots & ~(31 << (slot * 5))) | ((berry + 1) << (slot * 5));
        if (slot == 0) berryPlantedA = at; else berryPlantedB = at;
    }

    static int today() { return (int) Math.floorDiv(clock.getAsLong(), 86_400_000L); }

    /** The player's record, with the daily counters reset if the UTC day has changed since they were written. */
    static Native950ArcState get(Player p) {
        Native950ArcState s = decode(p == null ? null : Native950FeatureState.stored(p).get(TAG));
        int now = today();
        if (s.day != now) { s.day = now; s.tradedToday = 0; s.freeSuppliesTaken = false; s.contractsToday = 0; }
        // Rosie credits 5 free supplies a day and holds at most 50 (a first visit counts as one day).
        if (s.freeSuppliesDay < now) {
            long days = s.freeSuppliesDay == 0 ? 1 : (long) now - s.freeSuppliesDay;
            s.freeSuppliesPending = (int) Math.min(50, s.freeSuppliesPending + 5 * days);
            s.freeSuppliesDay = now;
        }
        return s;
    }

    void save(Player p) { Native950FeatureState.put(p, TAG, encode()); Native950ArcVars.publish(p, false); }

    // ---- derived limits (wiki "Waiko Reward Shop") ----
    /** Chimes earnable through trade per day: 20,000 + 5,000 per tier (max 30,000). */
    int dailyCap() { return 20_000 + 5_000 * chimeCapTier; }
    /** Supplies the pouch holds: 200, +200 per tier (1,000 at tier 4). */
    int suppliesCap() { return 200 + 200 * suppliesCapTier; }
    /** Contracts per day: 3 + 1 per tier (max 7). */
    int contractsPerDay() { return 3 + contractTier; }
    /** Rosie's price per supply: 25 chimes, 3 less per tier (10 at tier 5). */
    int supplyPrice() { return 25 - 3 * supplyCostTier; }
    boolean unlocked(int bit) { return (unlocks & bit) != 0; }

    byte[] encode() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(VERSION);
            out.writeLong(chimes); out.writeInt(taijitu); out.writeInt(supplies);
            out.writeInt(day); out.writeInt(tradedToday); out.writeBoolean(freeSuppliesTaken); out.writeByte(contractsToday);
            out.writeByte(chimeCapTier); out.writeByte(suppliesCapTier); out.writeByte(contractTier); out.writeByte(supplyCostTier); out.writeByte(commodityTier);
            out.writeInt(unlocks);
            out.writeByte(contractGiver); out.writeByte(contractKind); out.writeInt(contractTarget); out.writeShort(contractRequired);
            out.writeShort(contractProgress); out.writeInt(contractChimes); out.writeDouble(contractXp); out.writeByte(contractSkill);
            out.writeInt(islandsVisited); out.writeInt(birdsSpotted); out.writeBoolean(unchartedOnly); out.writeByte(combatSkill);
            // Trailing fields added after the first layout: readers of the first layout stop before them.
            out.writeLong(claimSeed); out.writeByte(claimKind);
            out.writeByte(portalTier);
            out.writeInt(kamiCaught); out.writeByte(freeSuppliesPending); out.writeInt(freeSuppliesDay);
            out.writeInt(berrySlots); out.writeLong(berryPlantedA); out.writeLong(berryPlantedB); out.writeInt(berriesFound);
            // PASS 2 trailing fields.
            out.writeShort(Math.min(shopStock.size(), 1024));
            int written = 0;
            for (java.util.Map.Entry<Integer, Integer> e : shopStock.entrySet()) { if (written++ >= 1024) break; out.writeInt(e.getKey()); out.writeInt(e.getValue()); }
            for (int t : storedTabs) out.writeShort(Math.max(0, Math.min(1000, t)));
            out.writeByte(Math.max(0, Math.min(25, contractContacts)));
            out.writeInt(castaways); out.writeInt(mushroomsFound);
            out.writeByte(Math.max(0, Math.min(2, claimShape))); out.writeBoolean(claimChestOpened); out.writeInt(claimStockDay);
            out.writeShort(Math.min(claimStock.size(), 256));
            written = 0;
            for (java.util.Map.Entry<Integer, Integer> e : claimStock.entrySet()) { if (written++ >= 256) break; out.writeInt(e.getKey()); out.writeShort(Math.max(0, Math.min(1000, e.getValue()))); }
            out.writeByte(Math.min(decor.size(), 32));
            written = 0;
            for (int[] d : decor) { if (written++ >= 32) break; out.writeInt(d[0]); out.writeByte(d[1]); out.writeByte(d[2]); out.writeByte(d[3]); }
            out.flush();
            return bytes.toByteArray();
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
    }

    static Native950ArcState decode(byte[] raw) {
        Native950ArcState s = new Native950ArcState();
        if (raw == null || raw.length == 0 || raw[0] != VERSION) return s;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw))) {
            in.readByte();
            s.chimes = Math.max(0, in.readLong()); s.taijitu = Math.max(0, in.readInt()); s.supplies = Math.max(0, in.readInt());
            s.day = in.readInt(); s.tradedToday = Math.max(0, in.readInt()); s.freeSuppliesTaken = in.readBoolean(); s.contractsToday = in.readUnsignedByte();
            s.chimeCapTier = clamp(in.readUnsignedByte(), 2); s.suppliesCapTier = clamp(in.readUnsignedByte(), 4);
            s.contractTier = clamp(in.readUnsignedByte(), 4); s.supplyCostTier = clamp(in.readUnsignedByte(), 5); s.commodityTier = clamp(in.readUnsignedByte(), 2);
            s.unlocks = in.readInt();
            s.contractGiver = in.readUnsignedByte(); s.contractKind = in.readUnsignedByte(); s.contractTarget = in.readInt();
            s.contractRequired = in.readUnsignedShort(); s.contractProgress = in.readUnsignedShort(); s.contractChimes = in.readInt();
            s.contractXp = in.readDouble(); s.contractSkill = in.readUnsignedByte();
            s.islandsVisited = in.readInt(); s.birdsSpotted = in.readInt(); s.unchartedOnly = in.readBoolean(); s.combatSkill = in.readUnsignedByte();
            if (Double.isNaN(s.contractXp) || s.contractXp < 0) s.contractXp = 0;
            if (in.available() >= 9) { s.claimSeed = in.readLong(); s.claimKind = clamp(in.readUnsignedByte(), 2); }
            if (in.available() >= 1) s.portalTier = clamp(in.readUnsignedByte(), 3);
            if (in.available() >= 9) { s.kamiCaught = in.readInt(); s.freeSuppliesPending = clamp(in.readUnsignedByte(), 50); s.freeSuppliesDay = in.readInt(); }
            if (in.available() >= 24) { s.berrySlots = in.readInt() & 0x3FF; s.berryPlantedA = in.readLong(); s.berryPlantedB = in.readLong(); s.berriesFound = in.readInt(); }
            if (in.available() >= 2) {
                int n = in.readUnsignedShort();
                for (int i = 0; i < n && in.available() >= 8; i++) { int key = in.readInt(), amount = in.readInt(); if (amount > 0) s.shopStock.put(key, amount); }
            }
            if (in.available() >= 23) {
                for (int i = 0; i < 7; i++) s.storedTabs[i] = clamp(in.readUnsignedShort(), 1000);
                s.contractContacts = clamp(in.readUnsignedByte(), 25);
                s.castaways = in.readInt(); s.mushroomsFound = in.readInt();
            }
            if (in.available() >= 6) {
                s.claimShape = clamp(in.readUnsignedByte(), 2); s.claimChestOpened = in.readBoolean(); s.claimStockDay = in.readInt();

            }
            if (in.available() >= 2) {
                int n = in.readUnsignedShort();
                for (int i = 0; i < n && in.available() >= 6; i++) { int key = in.readInt(), left = clamp(in.readUnsignedShort(), 1000); s.claimStock.put(key, left); }
            }
            if (in.available() >= 1) {
                int n = in.readUnsignedByte();
                for (int i = 0; i < n && in.available() >= 7; i++) s.decor.add(new int[]{in.readInt(), in.readUnsignedByte() & 63, in.readUnsignedByte() & 63, in.readUnsignedByte() & 3});
            }



        } catch (IOException truncated) {
            return new Native950ArcState();
        }
        return s;
    }

    private static int clamp(int v, int max) { return v < 0 ? 0 : v > max ? max : v; }
}
