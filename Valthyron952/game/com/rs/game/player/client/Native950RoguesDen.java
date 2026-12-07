package com.rs.game.player.client;

import com.google.gson.Gson;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.utils.data.parsers.misc.pojos.ShopPojo;

/**
 * Rogues' Den lobby under the Pick and Lute (RS3 wiki "Rogues' Den", "Martin Thwait's Lost and Found",
 * "Emerald Benedict"). The 950 map places the wall safes, everlasting fires and Brian O'Richard's
 * Flash Powder Factory entrance, but omits Martin Thwait and Emerald Benedict. This class authors
 * those two NPCs when the den region loads, routes Martin's Trade into his Lost and Found stock, and
 * leaves Emerald's Bank / Collect / Load Last Preset to {@link Native950Bankers}.
 *
 * <p>Shop access (wiki Martin Thwait / Lost and Found): level 50 Thieving and 50 Agility, or level 99
 * Thieving. Stock matches the Lost and Found page (rope through adamant claws, stethoscope, thieving
 * cape rows). Search Floor after a safe failure is wiki trivia that "does not seem to do anything"
 * post-EoC; wall-safe damage already lives in {@link Native950ThievingSafes}.</p>
 */
public final class Native950RoguesDen {
    private Native950RoguesDen() { }

    static final int MARTIN = 2270, EMERALD = 14707;
    /** Wiki shop map / den lobby: Martin near the safes, Emerald by the south-west fire. */
    static final WorldTile MARTIN_TILE = new WorldTile(3040, 4964, 0);
    static final WorldTile EMERALD_TILE = new WorldTile(3030, 4958, 0);
    static final int REGION = MARTIN_TILE.getRegionId();

    static final int ROPE = 954, LOCKPICK = 1523, CHISEL = 1755, KNIFE = 946, STETHOSCOPE = 5560;
    static final int CAPE = 9777, CAPE_T = 9778, HOOD = 9779, MASTER = 31279;
    static final int INFINITE = 1000000000;
    static final String SHOP_NAME = "Martin Thwait's Lost and Found";
    static final String GATE =
            "You need level 50 Thieving and Agility, or level 99 Thieving, to trade with Martin Thwait.";

    private static ShopViewer shop;

    static boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        return (npcId == MARTIN && x == MARTIN_TILE.getX() && y == MARTIN_TILE.getY() && plane == MARTIN_TILE.getPlane())
                || (npcId == EMERALD && x == EMERALD_TILE.getX() && y == EMERALD_TILE.getY() && plane == EMERALD_TILE.getPlane());
    }

    public static int populateRegion(int regionId) {
        if (regionId != REGION || Cache.STORE == null || !Cache.isFlatReadOnly()) return 0;
        int added = 0;
        added += place(MARTIN, MARTIN_TILE, 2);
        added += place(EMERALD, EMERALD_TILE, 5);
        return added;
    }

    private static int place(int id, WorldTile tile, int wander) {
        for (NPC existing : World.getNPCs()) {
            if (existing == null || existing.getId() != id) continue;
            WorldTile home = existing.getRespawnTile();
            if (home != null && home.matches(tile)) return 0;
        }
        NPC npc = NPC.createNative950Diagnostic(id, tile);
        if (!Native950AuthoredSources.placeAuthored(npc, null, wander, "roguesDen")) return 0;
        System.out.println("[Valthyron952] region " + REGION + ": " + npc.getName() + " placed");
        return 1;
    }

    static boolean handles(NPC npc, int option) {
        if (npc == null || npc.getId() != MARTIN || option < 1 || option > 5) return false;
        String label = npc.getNative950MenuOption(option);
        return "Trade".equalsIgnoreCase(label) || "Talk to".equalsIgnoreCase(label);
    }

    static void interact(Player player, NPC npc, int option) {
        if (!near(player, npc) || npc.getId() != MARTIN) return;
        String label = npc.getNative950MenuOption(option);
        if ("Trade".equalsIgnoreCase(label)) open(player, npc);
        else player.sendMessage("Martin Thwait nods. Use Trade to browse his Lost and Found.");
    }

    static void open(Player player, NPC npc) {
        if (!near(player, npc)) return;
        if (!mayTrade(player)) {
            player.sendMessage(GATE);
            return;
        }
        player.stopAll(true, true);
        ShopViewer viewer = shop();
        viewer.addPlayer(player);
        if (Native950ShopUi.viewing(player) == viewer) {
            Native950ShopTransactions.bindMerchant(player, npc);
            Native950FaceLock.lock(player, npc);
        }
    }

    /** Wiki: 50 Thieving and 50 Agility, or 99 Thieving alone. */
    static boolean mayTrade(Player player) {
        if (player == null || player.getSkills() == null) return false;
        int thieving = player.getSkills().getLevelForXp(Skills.THIEVING);
        if (thieving >= 99) return true;
        return thieving >= 50 && player.getSkills().getLevelForXp(Skills.AGILITY) >= 50;
    }

    /** Cape / hood bundle for Thieving cape rows, mirroring Ignatius. */
    static int bundledHood(ShopViewer viewer, int itemId) {
        return viewer != null && viewer == shop && (itemId == CAPE || itemId == CAPE_T) ? HOOD : -1;
    }

    static boolean keepsStock(ShopViewer viewer, int itemId) {
        return viewer != null && viewer == shop && (itemId == CAPE || itemId == CAPE_T || itemId == MASTER);
    }

    private static ShopViewer shop() {
        if (shop != null) return shop;
        StringBuilder items = new StringBuilder();
        append(items, ROPE, 10, 18, false);
        append(items, LOCKPICK, 10, 20, false);
        append(items, CHISEL, 10, 14, false);
        append(items, KNIFE, 10, 25, false);
        append(items, STETHOSCOPE, 10, 10, true);
        // Knives (main + off-hand) up to adamant - wiki Lost and Found / Dec 2017 patch.
        int[][] knives = {
                {864, 25897, 40}, {863, 25896, 60}, {865, 25898, 90},
                {869, 25902, 19}, {866, 25899, 160}, {867, 25900, 150}};
        for (int[] k : knives) {
            append(items, k[0], 100, k[2], false);
            append(items, k[1], 100, k[2], false);
        }
        int[][] claws = {
                {3095, 25933, 1680, 100}, {3096, 25935, 2510, 10}, {3097, 25937, 3340, 10},
                {3098, 25939, 180, 10}, {3099, 25941, 5010, 10}, {3100, 25943, 6680, 10}};
        for (int[] c : claws) {
            append(items, c[0], c[3], c[2], false);
            append(items, c[1], c[3], c[2], false);
        }
        append(items, CAPE, INFINITE, 99000, true);
        append(items, CAPE_T, INFINITE, 99000, true);
        append(items, MASTER, INFINITE, 120000, true);
        String json = "{\"name\":\"" + SHOP_NAME + "\",\"currency\":\"GP\",\"npcIds\":[" + MARTIN + "],"
                + "\"isGeneralStore\":false,\"isSellingBlocked\":false,\"items\":[" + items + "]}";
        shop = new ShopViewer(new Gson().fromJson(json, ShopPojo.class));
        return shop;
    }

    private static void append(StringBuilder items, int id, int amount, int price, boolean noBuyback) {
        if (items.length() > 0) items.append(',');
        items.append("{\"id\":").append(id).append(",\"amount\":").append(amount)
                .append(",\"price\":").append(price).append(",\"noBuyback\":").append(noBuyback).append('}');
    }

    private static boolean near(Player player, NPC npc) {
        return player != null && player.isNative950() && npc != null && World.containsNPC(npc)
                && !npc.hasFinished() && !npc.isDead() && !npc.isCantInteract()
                && player.getPlane() == npc.getPlane() && player.withinDistance(npc, 2)
                && Native950NpcReach.canInteract(player, npc);
    }
}
