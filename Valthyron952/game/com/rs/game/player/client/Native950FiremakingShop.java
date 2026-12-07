package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.utils.data.parsers.misc.pojos.ShopPojo;

/**
 * Ignatius Vulcan and Ignatius's Hot Deals (RS3 wiki, 16 Oct 2026).
 *
 * <p>He stands at the wiki map pin north-east of the Sorcerer's Tower (2719, 3431) and wanders.
 * Trade opens the shop: tinderbox 60,000 at 1 (buys at 1), unlit torch 10 at 4 (buys at 1),
 * bronze hatchet 10 at 840 (buys at 25), and the three capes at the prices client script 2720
 * prints, which are the wiki's 99,000 and 120,000. A Firemaking cape or trimmed cape is sold
 * with the Firemaking hood for that one price ("buy one get one free"); the master cape is the
 * cape alone. Those three rows are not bought back. The cape rows are restocked to the same
 * count after every purchase, which is this shop window's stand-in for the wiki's infinite stock.
 *
 * <p>Talk-to uses his transcript. With a ring of charos (a) or (a)(i) worn, the cape and hood
 * are 92,000. The retro appearance toggle is not built, same as the other cape sellers.
 */
public final class Native950FiremakingShop {
    private Native950FiremakingShop() { }

    static final int NPC_ID = 4946;
    static final int X = 2719, Y = 3431, PLANE = 0;
    static final int REGION = ((X >> 6) << 8) + (Y >> 6);
    static final int TINDERBOX = 590, TORCH = 596, HATCHET = 1351;
    static final int CAPE = 9804, CAPE_T = 9805, HOOD = 9806, MASTER = 31289, COINS = 995;
    static final int PRICE = 99000, CHAROS_PRICE = 92000, MASTER_PRICE = 120000;
    static final int RING_OF_CHAROS_A = 6465, RING_OF_CHAROS_AI = 15016;
    /** Wiki stock is infinite. The window shows a count, so the row is put back to this after each sale. */
    static final int INFINITE = 1000000000;
    static final String NAME = "Ignatius's Hot Deals";
    static final String HOOD_SPACE = "Unfortunately all skillcapes are only available with a free hood, it's part of a skill promotion deal; buy one get one free, you know. So, you'll need to free up some backpack space before I can sell you one.";

    private static ShopViewer shop;

    static boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        return npcId == NPC_ID && x == X && y == Y && plane == PLANE;
    }

    public static int populateRegion(int regionId) {
        if (regionId != REGION || Cache.STORE == null || !Cache.isFlatReadOnly()) return 0;
        for (NPC existing : World.getNPCs()) {
            if (existing != null && existing.getId() == NPC_ID) {
                WorldTile home = existing.getRespawnTile();
                if (home != null && home.getX() == X && home.getY() == Y && home.getPlane() == PLANE) return 0;
            }
        }
        NPC npc = NPC.createNative950Diagnostic(NPC_ID, new WorldTile(X, Y, PLANE));
        if (!Native950AuthoredSources.placeAuthored(npc, null, 5, "firemaking")) return 0;
        System.out.println("[Valthyron952] region " + regionId + ": Ignatius Vulcan placed");
        return 1;
    }

    static boolean handles(NPC npc, int option) {
        if (npc == null || npc.getId() != NPC_ID || option < 1 || option > 5) return false;
        String label = npc.getNative950MenuOption(option);
        return "Talk to".equalsIgnoreCase(label) || "Trade".equalsIgnoreCase(label);
    }

    static void interact(Player player, NPC npc, int option) {
        if (!near(player, npc)) return;
        if ("Trade".equalsIgnoreCase(npc.getNative950MenuOption(option))) open(player, npc);
        else player.getDialogueManager().startDialogue(new Talk(npc));
    }

    /** The hood sold with a cape row of this shop, or -1. */
    static int bundledHood(ShopViewer viewer, int itemId) {
        return viewer != null && viewer == shop && (itemId == CAPE || itemId == CAPE_T) ? HOOD : -1;
    }

    /** Cape rows stay at their opening count: the wiki lists them as infinite. */
    static boolean keepsStock(ShopViewer viewer, int itemId) {
        return viewer != null && viewer == shop && (itemId == CAPE || itemId == CAPE_T || itemId == MASTER);
    }

    static void open(Player player, NPC npc) {
        if (!near(player, npc)) return;
        player.stopAll(true, true);
        ShopViewer viewer = shop();
        viewer.addPlayer(player);
        if (Native950ShopUi.viewing(player) == viewer) {
            Native950ShopTransactions.bindMerchant(player, npc);
            Native950FaceLock.lock(player, npc);
        }
    }

    private static ShopViewer shop() {
        if (shop != null) return shop;
        // ShopPojo's stock fields are final. Gson is how the other stores fill them.
        String json = "{\"name\":\"" + NAME + "\",\"currency\":\"GP\",\"npcIds\":[" + NPC_ID + "],"
                + "\"isGeneralStore\":false,\"isSellingBlocked\":false,\"items\":["
                + row(TINDERBOX, 60000, 1, false) + ","
                + row(TORCH, 10, 4, false) + ","
                + row(HATCHET, 10, 840, false) + ","
                + row(CAPE, INFINITE, PRICE, true) + ","
                + row(CAPE_T, INFINITE, PRICE, true) + ","
                + row(MASTER, INFINITE, MASTER_PRICE, true)
                + "]}";
        shop = new ShopViewer(new com.google.gson.Gson().fromJson(json, ShopPojo.class));
        return shop;
    }

    private static String row(int id, int amount, int price, boolean noBuyback) {
        return "{\"id\":" + id + ",\"amount\":" + amount + ",\"price\":" + price + ",\"noBuyback\":" + noBuyback + "}";
    }

    private static boolean near(Player player, NPC npc) {
        return player != null && player.isNative950() && npc != null && World.containsNPC(npc)
                && !npc.hasFinished() && !npc.isDead() && !npc.isCantInteract()
                && player.getPlane() == npc.getPlane() && player.withinDistance(npc, 2)
                && Native950NpcReach.canInteract(player, npc);
    }

    static int price(Player player) {
        Item ring = player == null || player.getEquipment() == null ? null : player.getEquipment().getItem(Equipment.SLOT_RING);
        return ring != null && (ring.getId() == RING_OF_CHAROS_A || ring.getId() == RING_OF_CHAROS_AI) ? CHAROS_PRICE : PRICE;
    }

    static boolean qualifiesMaster(Player player) {
        com.rs.cache.loaders.ItemDefinitions definition = Native950CacheItems.definition(MASTER);
        return definition != null && Native950EquipmentActions.missingRequirementsFromXp(
                Native950EquipmentTypes.requirements(definition), player.getSkills()::getXp) == null;
    }

    static int capeFor(Player player) {
        int nineties = 0;
        for (int skill = 0; skill < Skills.SKILL_NAME.length; skill++)
            if (player.getSkills().getLevelForXp(skill) >= 99) nineties++;
        return nineties > 1 ? CAPE_T : CAPE;
    }

    /** Cape and hood for the charos or full price. False when the level, the coins or the space is short. */
    static boolean buyCape(Player player) {
        if (player.getSkills().getLevelForXp(Skills.FIREMAKING) < 99) {
            player.sendMessage("You need level 99 Firemaking to buy the Firemaking cape.");
            return false;
        }
        int price = price(player);
        int cape = capeFor(player);
        if (!pay(player, price, new Item(cape, 1), new Item(HOOD, 1))) {
            if (coins(player) < price) player.sendMessage("You need " + String.format("%,d", price) + " coins to buy the Firemaking cape.");
            else player.sendMessage(HOOD_SPACE);
            return false;
        }
        player.sendMessage("Ignatius Vulcan hands you the " + Native950Production.name(cape) + " and hood.");
        return true;
    }

    static boolean buyMaster(Player player) {
        if (!qualifiesMaster(player)) {
            player.sendMessage("You need level 120 Firemaking to buy the Firemaking master cape.");
            return false;
        }
        if (!pay(player, MASTER_PRICE, new Item(MASTER, 1))) {
            if (coins(player) < MASTER_PRICE) player.sendMessage("You do not have enough money to purchase this cape.");
            else player.sendMessage("You need a free backpack space for the cape.");
            return false;
        }
        player.sendMessage("Ignatius Vulcan hands you the Firemaking master cape.");
        return true;
    }

    private static long coins(Player player) {
        return (long) player.getInventory().getAmountOf(COINS) + player.getMoneyPouchValue();
    }

    /** Backpack coins first, then the money pouch, the same split the shop window uses. */
    private static boolean pay(Player player, int price, Item... goods) {
        int held = player.getInventory().getAmountOf(COINS);
        long pouch = player.getMoneyPouchValue();
        if (held < 0 || pouch < 0 || (long) held + pouch < price) return false;
        int fromPack = (int) Math.min(held, price);
        long fromPouch = price - fromPack;
        if (fromPouch > 0) player.setMoneyPouchValue(pouch - fromPouch);
        boolean paid = fromPack > 0
                ? Native950Skilling.exchange(player, new Item[] {new Item(COINS, fromPack)}, goods)
                : Native950Skilling.giveItems(player, goods);
        if (!paid && fromPouch > 0) player.setMoneyPouchValue(pouch);
        return paid;
    }

    /** His transcript, plus the master-cape offer the wiki adds at virtual level 120. */
    private static final class Talk extends Dialogue {
        private final NPC npc;
        private boolean trade;

        Talk(NPC npc) { this.npc = npc; }

        @Override public void start() { stage = 0; run(0, 0); }

        @Override public void run(int interfaceId, int componentId) {
            if (stage == 0) {
                sendNPCDialogue(npc.getId(), 9827, "Can I help you at all?");
                stage = 1;
            } else if (stage == 1) {
                boolean mastered = player.getSkills().getLevelForXp(Skills.FIREMAKING) >= 99;
                if (!mastered) sendOptionsDialogue("Select an Option", "Who are you?", "Do you have anything for trade?", "What is that cape you're wearing?", "No, thanks.");
                else if (qualifiesMaster(player)) sendOptionsDialogue("Select an Option", "Can I buy a Skillcape of Firemaking?", "I've mastered this skill. Is there anything else?", "No, thanks.");
                else sendOptionsDialogue("Select an Option", "Can I buy a Skillcape of Firemaking?", "No, thanks.");
                stage = 2;
            } else if (stage == 2) {
                boolean mastered = player.getSkills().getLevelForXp(Skills.FIREMAKING) >= 99;
                if (!mastered) {
                    if (componentId == OPTION_1) { sendPlayerDialogue(9827, "Who are you?"); stage = 10; }
                    else if (componentId == OPTION_2) { sendPlayerDialogue(9827, "Do you have anything for trade?"); stage = 20; }
                    else if (componentId == OPTION_3) { sendPlayerDialogue(9827, "What is that cape you're wearing?"); stage = 30; }
                    else if (componentId == OPTION_4) { sendPlayerDialogue(9827, "No, thanks."); stage = 40; }
                    else end();
                } else if (qualifiesMaster(player)) {
                    if (componentId == OPTION_1) { sendPlayerDialogue(9827, "Can I buy a Skillcape of Firemaking?"); stage = 50; }
                    else if (componentId == OPTION_2) { sendPlayerDialogue(9827, "I've mastered this skill. Is there anything else?"); stage = 70; }
                    else if (componentId == OPTION_3) { sendPlayerDialogue(9827, "No, thanks."); stage = 40; }
                    else end();
                } else if (componentId == OPTION_1) { sendPlayerDialogue(9827, "Can I buy a Skillcape of Firemaking?"); stage = 50; }
                else if (componentId == OPTION_2) { sendPlayerDialogue(9827, "No, thanks."); stage = 40; }
                else end();
            } else if (stage == 10) {
                sendNPCDialogue(npc.getId(), 9827, "My name is Ignatius Vulcan. Once I was - like you - an adventurer, but that was before I realised the beauty and power of flame! Just look at this...");
                stage = 11;
            } else if (stage == 11) {
                sendPlayerDialogue(9827, "Yeeouch!");
                stage = 12;
            } else if (stage == 12) {
                sendNPCDialogue(npc.getId(), 9827, "Stare into the flame and witness the purity and power of fire! As my attraction to flame grew, so did my skills at firelighting. I began to neglect my combat skills, my Mining skills and my questing. Who needs such mundane skills");
                stage = 13;
            } else if (stage == 13) {
                sendNPCDialogue(npc.getId(), 9827, "when one can harness the power of fire? After years of practice I am now the acknowledged Master of Flame! Everything must be purified by fire!");
                stage = 14;
            } else if (stage == 14) {
                sendPlayerDialogue(9827, "Okaaaay! Err, I'll be going now. Umm, get better soon.");
                stage = 99;
            } else if (stage == 20) {
                trade = true;
                end();
            } else if (stage == 30) {
                sendNPCDialogue(npc.getId(), 9827, "This is a Skillcape of Firemaking. I was given it in recognition of my skill as the greatest firemaker in the lands! I AM the Master of Flame!");
                stage = 31;
            } else if (stage == 31) {
                sendPlayerDialogue(9827, "Hmm, I'll be going now. Keep a sharp look out for those men with their white jackets!");
                stage = 99;
            } else if (stage == 40) {
                sendNPCDialogue(npc.getId(), 9827, "Okay, keep the fire burning.");
                stage = 99;
            } else if (stage == 50) {
                if (price(player) == CHAROS_PRICE) {
                    sendNPCDialogue(npc.getId(), 9827, "I don't do this for anyone, but I've got a special offer today! Normally I require 99,000 coins for this prestigious item, but for you it's half price. Only 92,000 coins!");
                    stage = 51;
                } else { stage = 51; run(interfaceId, componentId); }
            } else if (stage == 51) {
                int price = price(player);
                sendOptionsDialogue("Choose an option:", price == CHAROS_PRICE ? "92,000 coins? That's much too expensive." : "99,000 coins? That's much too expensive.", "I think I have the money right here, actually.");
                stage = 52;
            } else if (stage == 52) {
                if (componentId == OPTION_1) { sendPlayerDialogue(9827, "I know where to find you if I change my mind."); stage = 99; }
                else if (componentId == OPTION_2) { stage = 53; run(interfaceId, componentId); }
                else end();
            } else if (stage == 53) {
                if (coins(player) < price(player)) { sendPlayerDialogue(9827, "But unfortunately, I was mistaken."); stage = 54; }
                else { buyCape(player); end(); }
            } else if (stage == 54) {
                sendNPCDialogue(npc.getId(), 9827, "Well, come back and see me when you do.");
                stage = 99;
            } else if (stage == 70) {
                sendNPCDialogue(npc.getId(), 9827, "There is something...though I have kept it a secret for a very long time. It is something that can only be worn by a true master.");
                stage = 71;
            } else if (stage == 71) {
                sendNPCDialogue(npc.getId(), 9827, "You...really have mastered it. What an honour! It would be my pleasure to sell you a Firemaking master cape.");
                stage = 72;
            } else if (stage == 72) {
                sendOptionsDialogue("Buy Firemaking master cape for 120,000 coins?", "Yes.", "No.");
                stage = 73;
            } else if (stage == 73) {
                if (componentId == OPTION_1) { buyMaster(player); end(); }
                else if (componentId == OPTION_2) { sendPlayerDialogue(9827, "No, thanks."); stage = 40; }
                else end();
            } else end();
        }

        @Override public void finish() {
            if (trade) open(player, npc);
        }
    }
}
