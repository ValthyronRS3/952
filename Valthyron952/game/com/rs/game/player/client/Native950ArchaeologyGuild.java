package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * BIG8 Archaeology: [[Qualifications]] (Acting Guildmaster Reiniger) and the [[Archaeology Guild Shop]] (Ezreal),
 * RS3 wiki fetched 27 Sep 2026.
 *
 * <p>The tutorial supplies Intern qualification. Higher ranks require the Wiki checklist and an actual
 * Reiniger ceremony. Legacy saved ranks 2..5 remain qualified; the old default rank1 is not tutorial proof.</p>
 *
 * <p>Shop: stock and prices per the wiki's five qualification tabs. Chronotes are paid from the backpack (the 950
 * currency pouch does not hold chronotes natively). Permanent unlocks are recorded in feature tag 80.</p>
 */
public final class Native950ArchaeologyGuild {
    public static final int REINIGER = 26931, EZREAL = 26937;
    public static final String[] RANKS = {"Unqualified", "Intern", "Assistant", "Associate", "Professor", "Guildmaster"};
    // index by target rank (2..5): level, excavated, restored, collections, research hours, mysteries
    static final int[][] REQUIREMENTS = {null, null,
            {40, 25, 25, 1, 0, 1}, {70, 250, 250, 5, 24, 10}, {90, 500, 500, 20, 72, 15}, {99, 1000, 1000, 25, 168, 20}};
    /** BIG8P2: Mystery Solver is enforced now that 27 of the 52 mysteries can be solved (Native950ArchaeologyMysteries). */
    static final boolean MYSTERIES_PORTED = true;

    private Native950ArchaeologyGuild() { }

    public static boolean handles(NPC npc, int option) {
        if (npc == null || Cache.STORE == null || option < 1 || option > 5) return false;
        String label;
        try { label = npc.getNative950MenuOption(option); } catch (RuntimeException unavailable) { return false; }
        if (npc.getId() == REINIGER) return "Check qualifications".equals(label);
        if (npc.getId() == EZREAL) return "Shop".equals(label);
        return false;
    }
    public static void interact(Player p, NPC npc, int option, Native950ProductionMenu menu) {
        if (npc.getId() == REINIGER) qualifications(p, npc, menu);
        else if (npc.getId() == EZREAL) Native950ArchaeologyGuildShop.open(p,npc);
    }

    // -------------------------------------------------------------- qualifications
    public static int rank(Player p) { return Native950ArchaeologyTutorial.qualifiedRank(p); }
    /** Unmet requirement lines for the next rank; empty when the player may advance. */
    public static List<String> missing(Player p, int target) {
        List<String> out = new ArrayList<>();
        if (target < 2 || target > 5) return out;
        int[] r = REQUIREMENTS[target];
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        if (rank(p) < target - 1) out.add("Qualification - " + RANKS[target - 1]);
        if (p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY) < r[0]) out.add("Archaeology level " + r[0]);
        if (s.excavated < r[1]) out.add("Excavate damaged artefacts (" + s.excavated + "/" + r[1] + ")");
        if (s.restored < r[2]) out.add("Restore damaged artefacts (" + s.restored + "/" + r[2] + ")");
        int unique = Native950ArchaeologyCollections.uniqueCompleted(p);
        if (unique < r[3]) out.add("Complete unique collections (" + unique + "/" + r[3] + ")");
        int hours = s.researchMinutes / 60;
        if (r[4] > 0 && hours < r[4]) out.add("Research team field studies (" + hours + "/" + r[4] + " hours)");
        int solved = Native950ArchaeologyMysteries.solvedCount(p);
        if (MYSTERIES_PORTED && r[5] > 0 && solved < r[5]) out.add("Solve mysteries (" + solved + "/" + r[5] + ")");
        return out;
    }
    static void qualifications(Player p, Native950ProductionMenu menu) { qualifications(p,null,menu); }
    static void qualifications(Player p, NPC npc, Native950ProductionMenu menu) {
        Native950ArchaeologyTutorial.Venue claim=npc==null?null:new Native950ArchaeologyTutorial.Venue(p,npc,null);
        if(claim!=null&&!claim.current(p))return;
        int rank = rank(p);
        if(rank==0){Native950ArchaeologyTutorial.guide(p);return;}
        p.sendMessage("Your Archaeology qualification: " + RANKS[rank] + ".");
        if (unclaimedReward(p) > 0 && claimReward(p)) return; // BIG8P2: the ceremony supplies from Reiniger
        if (rank >= Native950ArchaeologyState.GUILDMASTER) { p.sendMessage("You hold the highest qualification of the Archaeology Guild."); return; }
        List<String> missing = missing(p, rank + 1);
        if (missing.isEmpty()) {
            if (menu != null) menu.openChoices("Qualification - " + RANKS[rank + 1], Collections.singletonList(
                    new Native950ProductionMenu.Choice("Attend the " + RANKS[rank + 1] + " qualification ceremony", () -> {if(claim==null||claim.current(p))advance(p);})));
            else advance(p);
            return;
        }
        p.sendMessage("For Qualification - " + RANKS[rank + 1] + " you still need:");
        for (String line : missing) p.sendMessage(" - " + line);
    }
    /** BIG8P2: [[Qualification - Intern]]..Guildmaster - "a material manual, a hi-spec monocle, and a tarpaulin sheet"
     * (Intern) and N of each plus N cups of archaeologist's tea (Assistant 2 ... Guildmaster 5) "may be claimed from Acting
     * Guildmaster Reiniger". Claimed ranks are tag 80 flag bits 24-28. */
    public static final int FLAG_CLAIMED = 24;
    public static int unclaimedReward(Player p) {
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        for (int r = Native950ArchaeologyState.INTERN; r <= rank(p); r++) if ((s.flags & (1 << (FLAG_CLAIMED + r - 1))) == 0) return r;
        return 0;
    }
    public static boolean claimReward(Player p) {
        int r = unclaimedReward(p);
        if (r <= 0) return false;
        int n = r == Native950ArchaeologyState.INTERN ? 1 : r;
        java.util.List<Item> give = new java.util.ArrayList<>();
        give.add(new Item(MANUAL, n)); give.add(new Item(MONOCLE, n)); give.add(new Item(TARPAULIN, n));
        if (r > Native950ArchaeologyState.INTERN) give.add(new Item(TEA, n));
        Item[] out = give.toArray(new Item[0]);
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p); s.flags |= 1 << (FLAG_CLAIMED + r - 1);
        Native950FeatureState before=Native950FeatureState.stored(p),after;
        try{after=before.with(80,Native950ArchaeologyState.encodeProgress(s));}catch(IllegalArgumentException full){return false;}
        final Native950FeatureState saved=after;
        if(!Native950QuestExchange.exchange(p,new Item[0],out,()->unclaimedReward(p),()->Native950FeatureState.stored(p)==before&&unclaimedReward(p)==r,()->saved.commit(p)))return false;
        p.sendMessage("Reiniger hands you the " + RANKS[r] + " supplies: " + n + " material manual" + (n > 1 ? "s" : "") + ", hi-spec monocle" + (n > 1 ? "s" : "")
                + ", tarpaulin sheet" + (n > 1 ? "s" : "") + (r > Native950ArchaeologyState.INTERN ? " and cup" + (n > 1 ? "s" : "") + " of archaeologist's tea" : "") + ".");
        return true;
    }
    /** BIG8P2: title structs 29565-29568 "the Archaeology Assistant/Associate/Professor/Guildmaster" ("You can unlock this
     * title by earning the ... Archaeology qualification", struct param 4751), owned from that qualification on. */
    public static final int TITLE_FIRST = 29565;
    public static boolean isTitle(int struct) { return struct >= TITLE_FIRST - 1 && struct < TITLE_FIRST + 4; }
    public static boolean ownsTitle(Player p, int struct) { return p != null && isTitle(struct) && rank(p) >= struct - 29563; }
    public static boolean advance(Player p) {
        int rank = rank(p);
        if (rank < 1 || rank >= Native950ArchaeologyState.GUILDMASTER || !missing(p, rank + 1).isEmpty()) return false;
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        s.qualification = rank + 1;
        Native950FeatureState before=Native950FeatureState.stored(p),after;
        try{after=before.with(80,Native950ArchaeologyState.encodeProgress(s));}catch(IllegalArgumentException full){return false;}
        final Native950FeatureState saved=after;
        if(!Native950QuestExchange.exchange(p,new Item[0],new Item[0],()->rank(p),()->Native950FeatureState.stored(p)==before&&rank(p)==rank&&missing(p,rank+1).isEmpty(),()->saved.commit(p)))return false;
        p.sendMessage("<col=00ff00>Congratulations! You are now an Archaeology Guild " + RANKS[rank + 1] + ".</col>");
        if (rank + 1 == Native950ArchaeologyState.GUILDMASTER) p.sendMessage("The relic power interface gains a fourth loadout.");
        Native950ArchaeologyCertificateUi.show(p, rank + 1); // BIG8P2: Certificate of Qualification 664
        Native950ArchaeologyResearchUi.sync(p);             // team size / researcher tiers read the rank varbit
        return true;
    }

    // ----------------------------------------------------------------- shop
    public static final int SOIL_BOX = 49538, MANUAL = 49946, MONOCLE = 49947, TARPAULIN = 49948, TEA = 49949, TELEPORT = 49935,
            TINCTURE_NOTED = 50804;
    static final int[] OUTFIT = {49936, 49937, 49938, 49939, 49940}, MASTER_OUTFIT = {49941, 49942, 49943, 49944, 49945};
    static final int[] CERTIFICATES = {0, 63011, 63013, 63015, 63017, 63019};
    /** Permanent unlocks: kind, target tier, chronotes, qualification. Wiki Archaeology Guild Shop tabs. */
    static final int SOIL = 0, STORAGE = 1, MATTOCK = 2, WORKBENCH = 3, LOADOUT = 4, SCREENER = 5;
    static final int[][] UNLOCKS = {
            {SOIL, 1, 3500, 2}, {STORAGE, 1, 7000, 2}, {MATTOCK, 1, 8000, 2},
            {SOIL, 2, 18000, 3}, {STORAGE, 2, 25000, 3}, {WORKBENCH, 1, 25000, 3}, {MATTOCK, 2, 30000, 3}, {SCREENER, 1, 50000, 3},
            {SOIL, 3, 48000, 4}, {STORAGE, 3, 60000, 4}, {WORKBENCH, 2, 60000, 4}, {MATTOCK, 3, 75000, 4}, {LOADOUT, 1, 80000, 4},
            {WORKBENCH, 3, 100000, 5}, {MATTOCK, 4, 150000, 5}};
    static final String[] UNLOCK_NAMES = {"Soil box upgrade", "Material storage upgrade", "Mattock precision upgrade", "Workbench storage upgrade",
            "Additional relic loadout", "Auto-screener v1.080 blueprint"};
    public static final int[] SOIL_CAPACITY = {50, 100, 250, 500}, STORAGE_CAPACITY = {30, 35, 40, 45};

    static List<Native950ProductionMenu.Choice> shop(Player p) {
        List<Native950ProductionMenu.Choice> out = new ArrayList<>();
        int rank = rank(p);
        if (!owns(p, SOIL_BOX)) out.add(new Native950ProductionMenu.Choice("Archaeological soil box (free)", () -> buy(p, SOIL_BOX, 1, 0, 1, true)));
        stock(p, out, MANUAL, 2000, 1); stock(p, out, MONOCLE, 2000, 1); stock(p, out, TARPAULIN, 1500, 1); stock(p, out, TEA, 2000, 1);
        stock(p, out, TELEPORT, 250, 1); stock(p, out, TINCTURE_NOTED, 100, 1);
        int[] certPrice = {0, 1000, 2500, 5000, 10000, 25000};
        for (int r = 1; r <= Math.min(rank, 5); r++) unique(p, out, CERTIFICATES[r], certPrice[r], r);
        if (rank >= Native950ArchaeologyState.ASSOCIATE) for (int id : OUTFIT) unique(p, out, id, 10000, 3);
        if (rank >= Native950ArchaeologyState.GUILDMASTER) { for (int id : MASTER_OUTFIT) unique(p, out, id, 50000, 5); unique(p, out, 49951, 250000, 5); }
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        for (int[] u : UNLOCKS) {
            if (u[3] > rank || tier(s, u[0]) != u[1] - 1) continue;
            final int[] row = u;
            out.add(new Native950ProductionMenu.Choice(UNLOCK_NAMES[u[0]] + " " + u[1] + " (" + u[2] + " chronotes)", () -> unlock(p, row)));
        }
        return out;
    }
    private static void stock(Player p, List<Native950ProductionMenu.Choice> out, int id, int price, int rank) {
        if (rank(p) < rank || Native950CacheItems.definition(id) == null) return;
        out.add(new Native950ProductionMenu.Choice(Native950Production.name(id) + " (" + price + " chronotes)", n -> buy(p, id, n, price, rank, false)));
    }
    private static void unique(Player p, List<Native950ProductionMenu.Choice> out, int id, int price, int rank) {
        if (Native950CacheItems.definition(id) == null || owns(p, id)) return;
        out.add(new Native950ProductionMenu.Choice(Native950Production.name(id) + " (" + price + " chronotes)", () -> buy(p, id, 1, price, rank, true)));
    }
    static boolean owns(Player p, int id) {
        return p.getInventory().containsItem(id, 1) || p.getBank().containsItem(id, 1) || p.getEquipment().getItems().containsOne(new Item(id, 1));
    }
    public static boolean buy(Player p, int id, int amount, int price, int rank, boolean unique) {
        if (p == null || amount < 1 || amount > 10000 || rank(p) < rank) return false;
        if (unique) { if (owns(p, id)) { p.sendMessage("You already own that."); return false; } amount = 1; }
        long cost = (long) price * amount;
        if (cost > Integer.MAX_VALUE) return false;
        Item[] pay = cost > 0 ? new Item[]{new Item(Native950ArchaeologyCollections.CHRONOTES, (int) cost)} : new Item[0];
        Item[] got = {new Item(id, amount)};
        boolean ok = pay.length == 0 ? Native950Skilling.canGiveItems(p, got) && Native950Skilling.giveItems(p, got) // BIG8P2: exchange() refuses an empty input (the free soil box)
                : Native950Skilling.canExchange(p, pay, got) && Native950Skilling.exchange(p, pay, got);
        if (!ok) {
            p.sendMessage("You need " + cost + " chronotes in your backpack or currency pouch and room for the item.");
            return false;
        }
        p.sendMessage("You buy " + (amount > 1 ? amount + " x " : "") + Native950Production.name(id) + ".");
        Native950AchievementArchaeologyShop.publish(p);
        return true;
    }
    static int tier(Native950ArchaeologyState.Progress s, int kind) {
        switch (kind) {
            case SOIL: return s.soilTier; case STORAGE: return s.storageTier; case MATTOCK: return s.mattockTier;
            case WORKBENCH: return s.workbenchTier; case LOADOUT: return s.extraLoadout; default: return s.autoScreener;
        }
    }
    public static boolean unlock(Player p, int[] u) {
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        if (u[3] > s.qualification || tier(s, u[0]) != u[1] - 1) return false;
        Item[] pay = {new Item(Native950ArchaeologyCollections.CHRONOTES, u[2])};
        if (!Native950Skilling.canExchange(p, pay, new Item[0]) || !Native950Skilling.exchange(p, pay, new Item[0])) {
            p.sendMessage("You need " + u[2] + " chronotes in your backpack or currency pouch."); return false;
        }
        switch (u[0]) {
            case SOIL: s.soilTier = u[1]; break; case STORAGE: s.storageTier = u[1]; break; case MATTOCK: s.mattockTier = u[1]; break;
            case WORKBENCH: s.workbenchTier = u[1]; break; case LOADOUT: s.extraLoadout = 1; break; default: s.autoScreener = 1;
        }
        if (u[0] == SCREENER) Native950ArchaeologyDevices.discoverBlueprint(p); // BIG8P2: the device's Invention blueprint
        Native950ArchaeologyState.store(p, s);
        p.sendMessage("You unlock the " + UNLOCK_NAMES[u[0]].toLowerCase(Locale.ROOT) + (u[0] <= MATTOCK ? " (tier " + u[1] + ")" : "") + ".");
        return true;
    }
    /** Material types held (tutorial imperial iron / purpleheart wood in saved slots 0-1 do not count). */
    public static int typesStored(int[] stock) { int n = 0; for (int i = 2; i < stock.length; i++) if (stock[i] > 0) n++; return n; }
    /** True when depositing into saved slot {@code slot} would add a new type beyond the purchased capacity. */
    public static boolean capacityFull(Player p, int[] stock, int slot) {
        if (slot >= 0 && (slot < 2 || stock[slot] > 0)) return false;
        return typesStored(stock) >= storageCapacity(p);
    }
    public static int soilCapacity(Player p) { return SOIL_CAPACITY[Native950ArchaeologyState.progress(p).soilTier]; }
    public static int storageCapacity(Player p) { return STORAGE_CAPACITY[Native950ArchaeologyState.progress(p).storageTier]; }
    /** Mattock precision upgrade: +2 base precision per tier bought (wiki shop, calculator {@code precision + upgrade}). */
    public static int precisionBonus(Player p) { return 2 * Native950ArchaeologyState.progress(p).mattockTier; }
}
