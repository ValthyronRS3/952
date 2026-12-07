package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PofRequests.Request;
import com.rs.game.player.client.Native950PofState.Animal;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The Farming Guild at Manor Farm ([[Farming reputation]], [[Farming requests]]): reputation earned from Farming actions and
 * requests, its seven ranks and their rewards, the three daily / three-day / weekly requests and their requesters, the Manor
 * Farm reputation HUD and the requests screen.
 *
 * <p>Client contract (cache, 28 Sep 2026): reputation is varp 9019 in tenths (faction 6 = struct 6820: rank thresholds enum
 * 15779 {0, 40000, 100000, 250000, 750000, 2250000, 11000000, 25000000} = 0 .. 2,500,000 reputation, names enum 15780);
 * the HUD is interface 598 in the "HUD Overlays" slot (enum 7716 key 1005 -> 1477:639, wrapper 638) whose rank text and bar
 * redraw on varp 9019 (scripts 3581/3580); 598:11 "Open Reputation Overview" opens 612 (drawn by script 3585 from varp 9019),
 * 598:20 "Farming Requests" opens 632, filled by IF_SETTEXT and script 3597 (requester chatheads, completion state from
 * varbits 45417/45418/45419 = the RuneDate of the last easy/medium/hard hand-in, compared with the client's own date as script
 * 3598 does; hard requests say "Unlocked when you reach the 'Practiced Farmer' rank" below rank 2). Requesters are the
 * "Farmer in need" NPCs 26746 (easy, 2644,3348), 26747 (medium, 2651,3345), 26748 (hard, 2649,3350) [Help, -, Hand in ...]
 * (wiki map pins); Mami Rimba's multi-NPC 26744 (varbit 45359) stands at the bloodwood tree patch (2663,3362) from Master
 * Farmer.
 *
 * <p>Save: feature tag 71 (BIG8 pof range 70-74), bounded, validated alone by Native950FeatureState.
 */
public final class Native950PofGuild {
    private Native950PofGuild() { }

    public static final int TAG = 71, VERSION = 1, MAX_BYTES = 64;
    public static final int VARP_REPUTATION = 9019, MAX_TENTHS = 25_000_000;
    static final int[] DONE_VARBITS = {45417, 45418, 45419};
    static final int MAMI_VARBIT = 45359, MAMI_NPC = 26744;
    public static final int[] REQUESTERS = {26746, 26747, 26748};
    static final int[][] REQUESTER_TILES = {{2644, 3348}, {2651, 3345}, {2649, 3350}};
    static final int[] MAMI_TILE = {2664, 3362};
    /** Rank thresholds in tenths (enum 15779) and names (enum 15780); the cache is read, these are the fallbacks. */
    static final int[] RANK_TENTHS = {0, 40000, 100000, 250000, 750000, 2250000, 11000000, 25000000};
    static final String[] RANK_NAMES = {"Beginner Farmer", "Apprentice Farmer", "Practiced Farmer", "Competent Farmer", "Expert Farmer",
            "Master Farmer", "Senior Master Farmer", "Grandmaster Farmer"};
    public static final int APPRENTICE = 1, PRACTICED = 2, COMPETENT = 3, EXPERT = 4, MASTER = 5, SENIOR = 6, GRANDMASTER = 7;
    static final int BOON_SMALL = 48713, BOON_MEDIUM = 48714, BOON_LARGE = 48715, BRASSICA_PRIMER = 48950;
    /** [[Farming reputation]]: small 1,000, medium 5,000 reputation; the large boon's amount is unpublished (10,000 here). */
    static final int[] BOON_REPUTATION = {1000, 5000, 10000};
    static final long PRIMER_MILLIS = 15 * 60_000L;

    public static final int HUD = 598, UNLOCKS = 612, REQUESTS = 632, ROOT = 1477, HUD_ATTACH = 639, HUD_WRAP = 637, CENTRAL = 736, CENTRAL_WRAP = 733;
    static final int C_HUD_OVERVIEW = 11, C_HUD_REQUESTS = 20, SCRIPT_REQUESTS = 3597;

    static Random random = new Random();

    // ------------------------------------------------------------------ state (tag 71)

    public static final class State {
        public int tenths;
        /** RuneDate of the last hand-in per difficulty (0 = never). */
        public final int[] done = new int[3];
        public final int[] completed = new int[3];
        /** Brassica primer active until (epoch ms). */
        public long primerUntil;
        public int rank() { return rankOf(tenths); }
        public byte[] encode() {
            try {
                ByteArrayOutputStream b = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(b);
                out.writeByte(VERSION); out.writeInt(tenths);
                for (int d : done) out.writeShort(d);
                for (int c : completed) out.writeInt(c);
                out.writeLong(primerUntil);
                out.close(); return b.toByteArray();
            } catch (IOException impossible) { throw new AssertionError(impossible); }
        }
        public static State decode(byte[] bytes) throws IOException {
            if (bytes.length > MAX_BYTES) throw new IOException("Guild state too large");
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
            if (in.readUnsignedByte() != VERSION) throw new IOException("Unknown guild state version");
            State s = new State();
            s.tenths = in.readInt(); if (s.tenths < 0 || s.tenths > MAX_TENTHS) throw new IOException("Invalid reputation");
            for (int i = 0; i < 3; i++) s.done[i] = in.readUnsignedShort();
            for (int i = 0; i < 3; i++) { s.completed[i] = in.readInt(); if (s.completed[i] < 0) throw new IOException("Invalid request count"); }
            s.primerUntil = in.readLong(); if (s.primerUntil < 0) throw new IOException("Invalid primer");
            if (in.available() != 0) throw new IOException("Trailing guild data");
            return s;
        }
    }
    private static final Object KEY = new Object();
    public static State of(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof State) return (State) o;
        State s;
        byte[] bytes = Native950FeatureState.stored(p).get(TAG);
        try { s = bytes == null ? new State() : State.decode(bytes); } catch (IOException | RuntimeException corrupt) { s = new State(); }
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }
    public static void save(Player p, State s) { p.getTemporaryAttributtes().put(KEY, s); Native950FeatureState.put(p, TAG, s.encode()); }
    public static void forget(Player p) { p.getTemporaryAttributtes().remove(KEY); }
    public static boolean validSaved(byte[] bytes) { try { State.decode(bytes); return true; } catch (IOException | RuntimeException corrupt) { return false; } }

    // ------------------------------------------------------------------ reputation and ranks

    static int[] thresholds() {
        RS3ClientScriptMap m = RS3ClientScriptMap.getMap(15779);
        if (m == null || m.getSize() != 8) return RANK_TENTHS;
        int[] out = new int[8];
        for (int i = 0; i < 8; i++) out[i] = m.getIntValue(i);
        return out;
    }
    public static int rankOf(int tenths) {
        int[] t = thresholds(); int rank = 0;
        for (int i = 0; i < t.length; i++) if (tenths >= t[i]) rank = i;
        return rank;
    }
    public static String rankName(int rank) { return RANK_NAMES[Math.max(0, Math.min(7, rank))]; }
    public static int rank(Player p) { return of(p).rank(); }

    /** Adds reputation (whole points, may be fractional) and announces a new rank. */
    public static void addReputation(Player p, double reputation) {
        if (p == null || reputation <= 0) return;
        State s = of(p);
        int before = s.rank();
        reputation *= Native950PofPerks.reputationFactor(p); // Rep-tile (pavosaurus rex perk)
        reputation *= Native950LeagueRelics.reputationMultiplier(p); // Equilibrium Tier 2: +400% reputation
        s.tenths = (int) Math.min(MAX_TENTHS, s.tenths + Math.round(reputation * 10));
        save(p, s);
        int after = s.rank();
        if (after > before) {
            p.sendMessage("<col=00a000>Congratulations! You are now a " + rankName(after) + " of the Farming Guild.</col>");
            if (after >= MASTER && before < MASTER) p.sendMessage("Mami Rimba has arrived at the bloodwood tree patch behind the manor.");
        }
        publish(p, s);
    }

    /**
     * [[Farming reputation]] from a Farming XP award ({@code Native950Farming.award}: family of the patch, kind 0 plant / 1
     * check-or-harvest / 2 other, the base XP and the patch's crop when it is still there): 0.1 per XP for planting fruit
     * trees, calquats, trees, allotments, herbs, flowers, bushes, hops, mushrooms, cave nightshade, evil turnips and cacti,
     * checking bushes and cacti, picking allotments, herbs, flowers, hops, mushrooms and cacti; 0.1 per 2 XP for planting elder
     * and spirit trees, checking fruit trees, calquats, trees, elder and spirit trees and picking bushes and fruit trees (and
     * calquats, "You now gain Farming Reputation from harvesting calquat fruits" - its rate is not published; the fruit-tree rate
     * is used). Raking, compost, special patches (money, crystal, vines) and other XP give none. Also the Brassica primer's
     * +10% check/harvest XP for 15 minutes.
     */
    public static void farming(Player p, int family, int kind, double base, Native950Farming.Crop crop, int compost) {
        if (p == null || base <= 0 || family < 0 || kind == 2) return;
        double rate = 0;
        final int A = Native950FarmingPatches.ALLOTMENT, T = Native950FarmingPatches.TREE, HO = Native950FarmingPatches.HOPS, F = Native950FarmingPatches.FLOWER,
                FT = Native950FarmingPatches.FRUIT_TREE, B = Native950FarmingPatches.BUSH, HE = Native950FarmingPatches.HERB, M = Native950FarmingPatches.MUSHROOM,
                N = Native950FarmingPatches.NIGHTSHADE, C = Native950FarmingPatches.CACTUS, CQ = Native950FarmingPatches.CALQUAT, S = Native950FarmingPatches.SPIRIT,
                E = Native950FarmingPatches.ELDER, ET = Native950FarmingPatches.EVIL_TURNIP;
        if (kind == 0) {
            if (family == FT || family == CQ || family == T || family == A || family == HE || family == F || family == B || family == HO || family == M
                    || family == N || family == ET || family == C) rate = 0.1;
            else if (family == E || family == S) rate = 0.05;
        } else {
            boolean check = crop != null && crop.checkXp > 0 && Math.abs(base - crop.checkXp) < 1e-9;
            if (check) {
                if (family == B || family == C) rate = 0.1;
                else if (family == FT || family == CQ || family == T || family == E || family == S) rate = 0.05;
            } else {
                if (family == A || family == HE || family == F || family == HO || family == M || family == C) rate = 0.1;
                else if (family == B || family == FT || family == CQ) rate = 0.05;
            }
            State s = of(p);
            if (s.primerUntil > Native950Pof.now()) p.getSkills().addXp(com.rs.game.player.Skills.FARMING, base * 0.10);
            Native950PofPerks.patch(p, check, family, crop, compost); // Nigel's Gift, Dragon Ultra Combo, Uncapped Potential
            if (!check && family == F) limpwurt(p, base, crop);
        }
        if (rate > 0) addReputation(p, base * rate);
    }
    /** Practiced Farmer: "Limpwurt root yield is doubled" - each limpwurt pick (120 XP for its 3 roots, the only flower with that
     *  harvest XP) gives its roots again. The plot is already emptied when the award arrives, so a null crop is recognised by XP. */
    static final int LIMPWURT_SEED = 5100, LIMPWURT_ROOT = 225;
    static void limpwurt(Player p, double base, Native950Farming.Crop crop) {
        if (of(p).rank() < PRACTICED) return;
        Native950Farming.Crop limp = Native950Farming.crop(LIMPWURT_SEED);
        if (limp == null || limp.harvestXp <= 0) return;
        if (crop != null && crop.seed != LIMPWURT_SEED) return;
        double picks = base / limp.harvestXp;
        if (picks < 1 || Math.abs(picks - Math.round(picks)) > 1e-9) return;
        int roots = (int) Math.round(picks) * Math.max(1, limp.yieldPerPick);
        Item extra = new Item(LIMPWURT_ROOT, roots);
        int note = ItemDefinitions.getItemDefinitions(LIMPWURT_ROOT).getCertId();
        if (roots > 1 && note > 0 && ItemDefinitions.getItemDefinitions(note).isNoted()) extra = new Item(note, roots);
        if (!Native950Skilling.giveItems(p, new Item[]{extra})) World.addGroundItem(extra, new WorldTile(p), p, true, 180);
        p.sendMessage("Your standing with the Farming Guild doubles your limpwurt roots.");
    }

    /** Checking (gathering from) a player-owned farm animal: 0.1 reputation per 2 XP (curing gives none). */
    public static void animal(Player p, double xp) { addReputation(p, xp * 0.05); }

    // ------------------------------------------------------------------ rank rewards used by the farm

    /** Buyers of this size (1 small, 2 medium, 3 large) buy twice as many from Expert / Master / Senior Master Farmer. */
    public static int quotaMultiplier(int rank, int size) {
        int need = size == 1 ? EXPERT : size == 2 ? MASTER : SENIOR;
        return rank >= need ? 2 : 1;
    }
    /** Extra sale percentage: shiny +10% from Competent Farmer, every animal +10% at Grandmaster Farmer. */
    public static int salePercent(int rank, boolean shiny) { return (rank >= COMPETENT && shiny ? 10 : 0) + (rank >= GRANDMASTER ? 10 : 0); }
    /** Senior Master Farmer: "5% increased chance of a shiny animal being born". */
    public static double shinyFactor(int rank) { return rank >= SENIOR ? 1.05 : 1.0; }
    /** Expert Farmer: "Animals have less risk of becoming diseased" (amount unpublished: halved here). */
    public static double diseaseFactor(int rank) { return rank >= EXPERT ? 0.5 : 1.0; }
    /** Apprentice Farmer: "Increased chance to get unchecked animals" (amount unpublished: +10% here). */
    public static double uncheckedFactor(int rank) { return rank >= APPRENTICE ? 1.1 : 1.0; }

    // ------------------------------------------------------------------ client variables, HUD

    static void send(Player p, Native950Packets.Packet packet) { if (p != null && p.getRealChannel() != null) p.getRealChannel().write(packet); }

    /** Reputation varp 9019, the request completion varbits and Mami Rimba's varbit. */
    static void publish(Player p, State s) {
        Native950AchievementFarm.guild(p);
        send(p, Native950Packets.varp(VARP_REPUTATION, s.tenths));
        for (int i = 0; i < 3; i++) setBit(p, DONE_VARBITS[i], s.done[i]);
        setBit(p, MAMI_VARBIT, s.rank() >= MASTER ? 1 : 0);
    }
    static void setBit(Player p, int varbit, int value) {
        com.rs.cache.loaders.VarBitDefinitions d = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(varbit);
        if (p.getVarsManager().updateVarBit(varbit, value, false, false)) p.getVarsManager().forceSendVar(d.baseVar, p.getVarsManager().getValue(d.baseVar));
    }

    private static final Object HUD_KEY = new Object();
    static boolean hudShown(Player p) { return Boolean.TRUE.equals(p.getTemporaryAttributtes().get(HUD_KEY)); }

    /** Farm refresh hook: the HUD while at Manor Farm after the tutorial, gone elsewhere. */
    public static void tick(Player p, Native950PofState farm) {
        boolean want = p != null && Native950Pof.atManor(p) && farm != null && farm.tutorial >= Native950PofTutorial.DONE;
        if (want && !hudShown(p)) {
            p.getTemporaryAttributtes().put(HUD_KEY, Boolean.TRUE);
            send(p, Native950Packets.openSub(ROOT, HUD_ATTACH, HUD, true));
            p.getInterfaceManager().registerNativeOpen(HUD, ROOT, HUD_ATTACH);
            send(p, Native950Packets.hideInterface(ROOT, HUD_WRAP, false));
            send(p, Native950Packets.interfaceEvents(HUD, C_HUD_OVERVIEW, -1, -1, 2));
            send(p, Native950Packets.interfaceEvents(HUD, C_HUD_REQUESTS, -1, -1, 2));
            publish(p, of(p));
            hudTexts(p);
        } else if (!want) leave(p);
    }
    /** Leaving Manor Farm (or its refresh no longer running): the HUD goes. */
    public static void leave(Player p) {
        if (p == null || !hudShown(p)) return;
        p.getTemporaryAttributtes().remove(HUD_KEY);
        if (p.getInterfaceManager().getInterfaceParentId(HUD) == (ROOT << 16 | HUD_ATTACH)) {
            send(p, Native950Packets.closeSub(ROOT, HUD_ATTACH));
            p.getInterfaceManager().unregisterNativeOpen(HUD);
            send(p, Native950Packets.hideInterface(ROOT, HUD_WRAP, true));
        }
    }
    /** The HUD's request summaries (598:34/43/52). */
    static void hudTexts(Player p) {
        int today = Native950PofRequests.runeDate(Native950Pof.now());
        int[] comps = {34, 43, 52};
        State s = of(p);
        for (int d = 0; d < 3; d++) {
            Request r = Native950PofRequests.request(d, today);
            boolean done = s.done[d] >= r.date && s.done[d] > 0;
            send(p, Native950Packets.interfaceText(HUD, comps[d], done ? "Completed" : r.npc));
        }
    }

    // ------------------------------------------------------------------ screens

    private static final Object SCREEN_KEY = new Object();
    /** When a guild screen was opened (a close request within 0.8 s is the open settling, as the other native screens treat it). */
    static final Object SCREEN_TIME = new Object();

    /** 598:11 opens the unlocks overview (612), 598:20 the requests (632); either screen's close request closes it. */
    public static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        int face = a.interfaceId();
        if (face == HUD) {
            if (a.componentId() == C_HUD_OVERVIEW) openCentral(p, UNLOCKS);
            else if (a.componentId() == C_HUD_REQUESTS) openRequests(p);
            return true;
        }
        return face == UNLOCKS || face == REQUESTS;
    }
    static void openCentral(Player p, int face) {
        Object open = p.getTemporaryAttributtes().get(SCREEN_KEY);
        if (open instanceof Integer && (Integer) open != face) closeScreen(p);
        p.getTemporaryAttributtes().put(SCREEN_KEY, face);
        p.getTemporaryAttributtes().put(SCREEN_TIME, System.nanoTime());
        publish(p, of(p));
        send(p, Native950Packets.openSub(ROOT, CENTRAL, face, false));
        p.getInterfaceManager().registerNativeOpen(face, ROOT, CENTRAL);
        send(p, Native950Packets.hideInterface(ROOT, CENTRAL_WRAP, false));
    }
    public static boolean closeModal(Player p) {
        Object open = p.getTemporaryAttributtes().get(SCREEN_KEY);
        if (!(open instanceof Integer)) return false;
        Object at = p.getTemporaryAttributtes().get(SCREEN_TIME);
        if (at instanceof Long && System.nanoTime() - (Long) at < 800_000_000L
                && p.getInterfaceManager().getInterfaceParentId((Integer) open) == (ROOT << 16 | CENTRAL)) return true;
        closeScreen(p); return true;
    }
    static void closeScreen(Player p) {
        Object open = p.getTemporaryAttributtes().remove(SCREEN_KEY);
        if (!(open instanceof Integer)) return;
        int face = (Integer) open;
        if (p.getInterfaceManager().getInterfaceParentId(face) == (ROOT << 16 | CENTRAL)) {
            send(p, Native950Packets.closeSub(ROOT, CENTRAL));
            p.getInterfaceManager().unregisterNativeOpen(face);
            send(p, Native950Packets.hideInterface(ROOT, CENTRAL_WRAP, true));
        }
    }

    /** The requests screen (632): per difficulty the requester, reward, time left, items and animals; script 3597 draws the
     *  requester heads and the completed / not-completed state from varbits 45417-45419. */
    public static void openRequests(Player p) {
        openCentral(p, REQUESTS);
        long now = Native950Pof.now();
        int today = Native950PofRequests.runeDate(now);
        // name, timer, reward, item 1, item 2, animals per difficulty
        int[][] comps = {{14, 16, 19, 23, 26, 34}, {41, 42, 46, 50, 53, 58}, {65, 66, 70, 74, 77, 81}};
        int[] heads = new int[3];
        for (int d = 0; d < 3; d++) {
            Request r = Native950PofRequests.request(d, today);
            heads[d] = r.head;
            send(p, Native950Packets.interfaceText(REQUESTS, comps[d][0], r.npc));
            send(p, Native950Packets.interfaceText(REQUESTS, comps[d][1], Native950PofRequests.remainingText(d, now)));
            send(p, Native950Packets.interfaceText(REQUESTS, comps[d][2], rewardText(r)));
            send(p, Native950Packets.interfaceText(REQUESTS, comps[d][3], r.item1Name + " x " + r.item1Amount));
            send(p, Native950Packets.hideInterface(REQUESTS, comps[d][4], r.item2 < 0));
            if (r.item2 >= 0) send(p, Native950Packets.interfaceText(REQUESTS, comps[d][4], r.item2Name + " x " + r.item2Amount));
            send(p, Native950Packets.interfaceText(REQUESTS, comps[d][5], r.animalText()));
        }
        send(p, Native950Packets.runClientScript(SCRIPT_REQUESTS, heads[0], heads[1], heads[2]));
    }
    static String rewardText(Request r) { return r.rewardName() + " x " + r.rewardAmount; }

    // ------------------------------------------------------------------ requesters

    public static int requester(NPC n) { if (n == null) return -1; for (int d = 0; d < 3; d++) if (REQUESTERS[d] == n.getId()) return d; return -1; }
    public static boolean handlesNpc(NPC n, int option) { return requester(n) >= 0 && (option == 1 || option == 3) || n != null && n.getId() == MAMI_NPC && option == 1; }

    public static void interactNpc(Player p, NPC n, int option) {
        if (n.getId() == MAMI_NPC) {
            Native950PofDialogue.open(p, Native950PofDialogue.npcPage(26745, "Ah, this tree... This is a very special tree, my friend. This is a bloodwood tree; a tree born of violence and death, that feeds on the dark residue of departed souls."));
            return;
        }
        int d = requester(n);
        Native950PofState farm = Native950Pof.farm(p);
        if (farm.tutorial < Native950PofTutorial.DONE) { p.sendMessage("You need to finish Granny Potterington's farm tutorial before helping the farmers here."); return; }
        Request r = Native950PofRequests.request(d, Native950PofRequests.runeDate(Native950Pof.now()));
        State s = of(p);
        if (s.done[d] >= r.date && s.done[d] > 0) {
            Native950PofDialogue.open(p, Native950PofDialogue.npcPage(REQUESTERS[d], r.npc + ": Thanks again for your help! Come back when I need something else - in "
                    + Native950PofRequests.remainingText(d, Native950Pof.now()) + "."));
            return;
        }
        if (d == Native950PofRequests.HARD && s.rank() < PRACTICED) {
            Native950PofDialogue.open(p, Native950PofDialogue.npcPage(REQUESTERS[d], r.npc + ": I only trust a Practiced Farmer with this one. Come back when the Farming Guild ranks you higher."));
            return;
        }
        if (option == 3) { handIn(p, farm, s, r); return; }
        Native950PofDialogue.open(p, Native950PofDialogue.npcPage(REQUESTERS[d], r.npc + ": Could you help me out? I need " + r.item1Amount + " x " + r.item1Name.toLowerCase()
                + (r.item2 >= 0 ? ", " + r.item2Amount + " x " + r.item2Name.toLowerCase() : "") + " and a checked animal: " + r.animalText().toLowerCase() + ".",
                "I'll give you " + rewardText(r) + " for your trouble. Hand them in to me when you have them."));
    }

    /** Hand-in ([[Farming requests]]): the items (noted accepted) and one non-favourite checked animal the request takes. */
    static void handIn(Player p, Native950PofState farm, State s, Request r) {
        int animalSlot = -1;
        for (int slot = 0; slot < 28 && animalSlot < 0; slot++) {
            Animal a = Native950PofItems.animal(p.getInventory().getItem(slot));
            if (a != null && !a.favourite && r.accepts(a.breedDef())) animalSlot = slot;
        }
        List<Item> take = new ArrayList<>();
        String missing = null;
        if (!has(p, r.item1, r.item1Amount, take)) missing = r.item1Amount + " x " + r.item1Name.toLowerCase();
        else if (r.item2 >= 0 && !has(p, r.item2, r.item2Amount, take)) missing = r.item2Amount + " x " + r.item2Name.toLowerCase();
        else if (animalSlot < 0) missing = "a checked animal (" + r.animalText().toLowerCase() + "; favourites are never handed over)";
        if (missing != null) { p.sendMessage("You still need to bring " + missing + "."); return; }
        Item animal = p.getInventory().getItem(animalSlot);
        if (!Native950Pof.takeSlot(p, animalSlot, animal)) return;
        if (!Native950Skilling.exchange(p, take.toArray(new Item[0]), new Item[0])) { Native950Pof.giveAnimal(p, animal); p.sendMessage("You cannot hand that in right now."); return; }
        List<Item> reward = rewards(r);
        int primers = r.difficulty == Native950PofRequests.EASY ? (random.nextInt(5) == 0 ? 1 : 0) : r.difficulty == Native950PofRequests.MEDIUM ? 1 : 3;
        if (primers > 0) reward.add(new Item(BRASSICA_PRIMER, primers));
        if (!Native950Skilling.giveItems(p, reward.toArray(new Item[0])))
            for (Item it : reward) World.addGroundItem(it, new WorldTile(p), p, true, 180);
        s.done[r.difficulty] = r.date; s.completed[r.difficulty]++;
        save(p, s);
        p.sendMessage("You complete " + r.npc + "'s " + Native950PofRequests.DIFFICULTY[r.difficulty] + " request.");
        addReputation(p, Native950PofRequests.REPUTATION[r.difficulty]);
        publish(p, s);
        if (hudShown(p)) hudTexts(p);
    }
    /** Backpack (plain and noted) plus stored currency; the shared exchange charges the planned amounts. */
    static boolean has(Player p, int item, int amount, List<Item> take) {
        long plain = Native950CurrencyPouch.available(p,item); int note = ItemDefinitions.getItemDefinitions(item).getCertId();
        boolean notable = note > 0 && ItemDefinitions.getItemDefinitions(note).isNoted();
        int noted = notable ? p.getInventory().getNumberOf(note) : 0;
        if (plain + noted < amount) return false;
        int fromPlain = (int)Math.min(plain, amount);
        if (fromPlain > 0) take.add(new Item(item, fromPlain));
        if (amount - fromPlain > 0) take.add(new Item(note, amount - fromPlain));
        return true;
    }

    /** The requester's reward ([[Farming requests#Requesters and rewards]] and the requester pages' notes). */
    static List<Item> rewards(Request r) {
        List<Item> out = new ArrayList<>();
        switch (r.npc) {
            case "Ifaba": out.add(random.nextInt(50) == 0 ? new Item(random.nextBoolean() ? 48942 : 48945, 1) : new Item(1963, 1)); break;
            case "Void Knight": out.add(new Item(new int[]{12165, 12164, 12167, 12166}[random.nextInt(4)], 15)); break;
            case "Rhazien": {
                int[] pieces = {6128, 6129, 6130, 6151, 6145, 6131, 6133, 6135, 6149, 6143, 6137, 6139, 6141, 6153, 6147};
                out.add(new Item(pieces[random.nextInt(pieces.length)], 1)); break;
            }
            case "Mami Rimba": out.add(new Item(41630 + random.nextInt(4), 25)); break;
            case "Strange Old Man": {
                if (random.nextInt(20) != 0) { out.add(new Item(30004, 5)); break; }
                int[] barrows = {4708, 4712, 4714, 4710, 4716, 4718, 4720, 4722, 4724, 4726, 4728, 4730, 4732, 4734, 4736, 4738, 4745, 4747, 4749, 4751,
                        4753, 4755, 4757, 4759, 21736, 21744, 21752, 21760};
                out.add(new Item(barrows[random.nextInt(barrows.length)], 1)); break;
            }
            case "Sir Amik Varze": {
                int[] white = {6589, 6619, 6615, 6591, 6623, 6629, 6599, 6621, 6633, 6607, 6601, 6603, 6587, 25948, 6617, 6625, 6627, 6611, 6605, 6631, 6609, 6613};
                int id = white[random.nextInt(white.length)], note = ItemDefinitions.getItemDefinitions(id).getCertId();
                out.add(new Item(note > 0 && ItemDefinitions.getItemDefinitions(note).isNoted() ? note : id, 15)); break;
            }
            default: {
                int id = r.rewardItem;
                ItemDefinitions def = ItemDefinitions.getItemDefinitions(id);
                if (r.rewardAmount > 1 && !def.isStackable() && def.getCertId() > 0 && ItemDefinitions.getItemDefinitions(def.getCertId()).isNoted()) id = def.getCertId();
                out.add(new Item(id, r.rewardAmount));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ items

    public static boolean handlesItem(int itemId, String option) {
        return ("Open".equals(option) && itemId >= BOON_SMALL && itemId <= BOON_LARGE) || ("Consume".equals(option) && itemId == BRASSICA_PRIMER);
    }
    public static void item(Player p, int slot, int itemId) {
        if (!Native950Skilling.exchangeSlot(p, slot, itemId, 1, new Item[0])) return;
        if (itemId == BRASSICA_PRIMER) {
            State s = of(p); s.primerUntil = Native950Pof.now() + PRIMER_MILLIS; save(p, s);
            p.sendMessage("You consume the brassica primer. Checking and harvesting Farming patches gives 10% more experience for 15 minutes.");
            return;
        }
        int rep = BOON_REPUTATION[itemId - BOON_SMALL];
        p.sendMessage("You open the boon and gain " + String.format("%,d", rep) + " Farming reputation.");
        addReputation(p, rep);
    }

    // ------------------------------------------------------------------ spawns

    /** The three requesters and Mami Rimba's multi-NPC at Manor Farm (idempotent). */
    public static synchronized void populateRegion(int region) {
        for (int d = 0; d < 3; d++) spawn(region, REQUESTERS[d], REQUESTER_TILES[d][0], REQUESTER_TILES[d][1]);
        spawn(region, MAMI_NPC, MAMI_TILE[0], MAMI_TILE[1]);
    }
    private static void spawn(int region, int id, int x, int y) {
        WorldTile tile = new WorldTile(x, y, 0);
        if (tile.getRegionId() != region) return;
        for (NPC existing : World.getNPCs()) if (existing != null && existing.getId() == id && existing.matches(tile)) return;
        NPC npc = NPC.createNative950(id, tile, NPCDefinitions.getNPCDefinitions(id).size);
        World.addNative950Npc(npc);
        try { World.updateEntityRegion(npc); } catch (RuntimeException failure) { World.removeNative950Npc(npc); throw failure; }
        Native950PofActors.register(npc);
    }

    /** Cache self-check for the bindings this class assumes. */
    public static void verify() {
        int[] t = thresholds();
        for (int i = 0; i < 8; i++) if (t[i] != RANK_TENTHS[i]) throw new IllegalStateException("Farming reputation threshold " + i + " moved: " + t[i]);
        RS3ClientScriptMap names = RS3ClientScriptMap.getMap(15780);
        for (int i = 0; i < 8; i++) if (names == null || !RANK_NAMES[i].equals(names.getStringValue(i))) throw new IllegalStateException("Farming rank name " + i);
        String[] labels = {"Farmer in need (easy)", "Farmer in need (medium)", "Farmer in need (hard)"};
        for (int d = 0; d < 3; d++) if (!labels[d].equals(NPCDefinitions.getNPCDefinitions(REQUESTERS[d]).name)) throw new IllegalStateException("Requester " + REQUESTERS[d]);
        for (int v : DONE_VARBITS) if (com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(v).endBit - com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(v).startBit != 15)
            throw new IllegalStateException("Request varbit " + v);
    }
}
