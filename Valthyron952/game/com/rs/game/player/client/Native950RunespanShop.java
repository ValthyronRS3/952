package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import java.util.ArrayList;
import java.util.List;

/**
 * The two Runespan point shops on the roof of the Wizards' Tower (RS3 wiki "Wizard Finix's Runecrafting Shop", "Wizard
 * Rinsit's Runecrafting Shop", "Hungry hood", "Runespan portal", "Focused Siphoning"), sold through the chatbox: the
 * client's reward-shop interface is not bound on the native route.
 *
 * Finix (15417, "Shop"): wicked hood 175; wicked robe top 15,000 (80); wicked legs 7,500 (55); wicked cape 2,500 (30);
 * lesser runic staff 5,000 (30 RC, 30 Magic); runic staff 12,500 (60, 50); greater runic staff 25,000 (90, 75); massive
 * pouch 1,000 (90) - sold as the unused, stackable 24204.
 * Rinsit (24149, "Shop", "Direct portal"): portal redirection 1,000 (66, once); master runecrafter hat/robe/skirt/boots
 * 4,000 each; hungry hood 20,000 (105 Runecrafting, "temporary skill boosts do not work"; bought once, and "If lost, it
 * can be reclaimed for free by talking to Wizard Rinsit"); Focused Siphoning 20,000 (once, +7.5% siphon chance).
 * Level requirements are checked against real levels.
 *
 * Esteem ranks use the cumulative point prices and discount previous purchases. Deferred: wicked re-colours, the altar teleport tablets, unstable essence and the runesphere / yellow
 * wizard teleports (none of them has a native use yet).
 */
public final class Native950RunespanShop {
    public static final int HUNGRY_HOOD = 58460, MASSIVE_POUCH = 24204, MASSIVE_POUCH_USED = 24205;

    private Native950RunespanShop() { }

    enum Offer {
        WICKED_HOOD(true, "Wicked hood", 22332, 175, 0, 0, 0),
        WICKED_ROBE_TOP(true, "Wicked robe top", 24206, 15000, 80, 0, 0),
        WICKED_LEGS(true, "Wicked legs", 24208, 7500, 55, 0, 0),
        WICKED_CAPE(true, "Wicked cape", 24210, 2500, 30, 0, 0),
        LESSER_RUNIC_STAFF(true, "Lesser runic staff", 24197, 5000, 30, 30, 0),
        RUNIC_STAFF(true, "Runic staff", 24198, 12500, 60, 50, 0),
        GREATER_RUNIC_STAFF(true, "Greater runic staff", 24201, 25000, 90, 75, 0),
        MASSIVE_POUCH(true, "Massive pouch", Native950RunespanShop.MASSIVE_POUCH, 1000, 90, 0, 0),
        PORTAL_REDIRECTION(false, "Portal redirection", -1, 1000, 66, 0, Native950RunespanPoints.PORTAL_REDIRECT),
        MASTER_HAT(false, "Master runecrafter hat", 21517, 4000, 0, 0, 0),
        MASTER_ROBE(false, "Master runecrafter robe", 21516, 4000, 0, 0, 0),
        MASTER_SKIRT(false, "Master runecrafter skirt", 21518, 4000, 0, 0, 0),
        MASTER_BOOTS(false, "Master runecrafter boots", 21519, 4000, 0, 0, 0),
        HUNGRY_HOOD(false, "Hungry hood", Native950RunespanShop.HUNGRY_HOOD, 20000, 105, 0, Native950RunespanPoints.HUNGRY_HOOD),
        FOCUSED_SIPHONING(false, "Focused Siphoning", -1, 20000, 0, 0, Native950RunespanPoints.FOCUSED_SIPHONING),
        ESTEEM_10(1),ESTEEM_9(2),ESTEEM_8(3),ESTEEM_7(4),ESTEEM_6(5),
        ESTEEM_5(6),ESTEEM_4(7),ESTEEM_3(8),ESTEEM_2(9),ESTEEM_1(10);
        final boolean finix; final String name; final int item, cost, runecrafting, magic, flag, esteem;
        Offer(boolean finix, String name, int item, int cost, int runecrafting, int magic, int flag) {
            this.esteem=0;
            this.finix = finix; this.name = name; this.item = item; this.cost = cost; this.runecrafting = runecrafting; this.magic = magic; this.flag = flag;
        }
        Offer(int esteem){this.esteem=esteem;finix=true;name="Esteem rank "+(11-esteem);item=-1;cost=runecrafting=magic=flag=0;}
        String label(Player p){return esteem==0?label():name+(Native950RunespanPoints.esteem(p)>=esteem?" - owned":" - "+String.format("%,d",Native950RunespanPoints.esteemCost(p,esteem))+" pts");}
        String label() {
            StringBuilder s = new StringBuilder(name).append(" - ").append(String.format("%,d", cost)).append(" pts");
            if (runecrafting > 0) s.append(", ").append(runecrafting).append(" RC");
            if (magic > 0) s.append(", ").append(magic).append(" Mag");
            return s.toString();
        }
    }

    static boolean handles(NPC npc, int option) {
        if (npc == null) return false;
        if (npc.getId() == Native950Runespan.FINIX_ROOF) return option == 1 || option == 3;
        if (npc.getId() == Native950Runespan.RINSIT) return option == 1 || option == 3 || option == 4;
        return false;
    }

    static List<Offer> offers(boolean finix) {
        List<Offer> out = new ArrayList<>();
        for (Offer o : Offer.values()) if (o.finix == finix && (o.item < 0 || Native950RunespanAssets.verified("item", o.item))) out.add(o);
        return out;
    }

    /** True when the player holds the item anywhere: backpack, worn or bank. */
    static boolean owns(Player p, int item) {
        if (p.getInventory().containsItem(item, 1) || p.getEquipment().getItems().containsOne(new Item(item, 1))) return true;
        try { return p.getBank() != null && p.getBank().containsItem(item, 1); } catch (RuntimeException unavailable) { return false; }
    }

    /** Buys one offer; returns the message the wizard gives. Points and goods move together or not at all. */
    static String buy(Player p, Offer offer) {
        if (p == null || offer == null) return "I can't sell you that.";
        if(offer.esteem>0){
            if(Native950RunespanPoints.esteem(p)>=offer.esteem)return "You already own this or a higher esteem rank.";
            int cost=Native950RunespanPoints.esteemCost(p,offer.esteem);
            if(!Native950RunespanPoints.buyEsteem(p,offer.esteem))return "You need "+String.format("%,d",cost)+" Runespan points for that.";
            return "You buy "+offer.name.toLowerCase()+" for "+String.format("%,d",cost)+" Runespan points.";
        }
        if (offer.runecrafting > 0 && p.getSkills().getLevelForXp(Skills.RUNECRAFTING) < offer.runecrafting)
            return "You need a Runecrafting level of " + offer.runecrafting + " to buy the " + offer.name.toLowerCase() + ".";
        if (offer.magic > 0 && p.getSkills().getLevelForXp(Skills.MAGIC) < offer.magic)
            return "You need a Magic level of " + offer.magic + " to buy the " + offer.name.toLowerCase() + ".";
        if (offer.flag != 0 && Native950RunespanPoints.has(p, offer.flag)) {
            if (offer == Offer.HUNGRY_HOOD) return owns(p, HUNGRY_HOOD) ? "You already have a hungry hood." : "You've already bought a hungry hood; talk to me and I'll give you another.";
            return "You have already bought " + offer.name.toLowerCase() + ".";
        }
        if (Native950RunespanPoints.points(p) < offer.cost) return "You need " + String.format("%,d", offer.cost) + " Runespan points for that.";
        if (offer.item >= 0 && !Native950Skilling.hasSpace(p, offer.item, 1)) return "You don't have enough inventory space.";
        if (!Native950RunespanPoints.spend(p, offer.cost)) return "You need " + String.format("%,d", offer.cost) + " Runespan points for that.";
        if (offer.item >= 0 && !Native950Skilling.giveItem(p, offer.item, 1)) { Native950RunespanPoints.add(p, offer.cost); return "You don't have enough inventory space."; }
        if (offer == Offer.MASSIVE_POUCH) Native950LeaguesDraynor.pouch(p);
        if (offer.flag != 0) Native950RunespanPoints.set(p, offer.flag, true);
        if (offer == Offer.PORTAL_REDIRECTION) Native950Runespan.sendPortalVarbit(p);
        return "You buy the " + offer.name.toLowerCase() + " for " + String.format("%,d", offer.cost) + " Runespan points. You have "
                + String.format("%,d", Native950RunespanPoints.points(p)) + " left.";
    }

    /** "If lost, it can be reclaimed for free by talking to Wizard Rinsit." */
    static boolean canReclaimHood(Player p) { return Native950RunespanPoints.has(p, Native950RunespanPoints.HUNGRY_HOOD) && !owns(p, HUNGRY_HOOD); }
    static String reclaimHood(Player p) {
        if (!canReclaimHood(p)) return "You haven't lost your hungry hood.";
        if (!Native950Skilling.giveItem(p, HUNGRY_HOOD, 1)) return "You don't have enough inventory space.";
        return "Here's your hungry hood back. Try not to lose it again.";
    }

    /** Rinsit's "Direct portal": swaps the mid-level portal between the middle and upper levels. */
    static String directPortal(Player p) {
        if (!Native950RunespanPoints.has(p, Native950RunespanPoints.PORTAL_REDIRECT))
            return "I can redirect the portal to the upper level of the Runespan, but you'll need to buy portal redirection from me first.";
        boolean high = !Native950RunespanPoints.has(p, Native950RunespanPoints.PORTAL_HIGH);
        Native950RunespanPoints.set(p, Native950RunespanPoints.PORTAL_HIGH, high);
        Native950Runespan.sendPortalVarbit(p);
        return high ? "The portal now leads to the upper level of the Runespan." : "The portal now leads to the middle level of the Runespan.";
    }

    static void interact(Player p, NPC npc, int option) {
        boolean finix = npc.getId() == Native950Runespan.FINIX_ROOF;
        if (option == 4) { say(p, npc, directPortal(p)); return; }
        if (option == 3) { p.getDialogueManager().startDialogue(new ShopDialogue(npc, finix)); return; }
        if (!finix && canReclaimHood(p)) {
            p.getDialogueManager().startDialogue(new Dialogue() {
                int stage;
                @Override public void start() { sendOptionsDialogue("Select an Option", "I've lost my hungry hood.", "I'd like to see your shop.", "Nothing, thanks."); }
                @Override public void run(int i, int c) {
                    int choice = (c - OPTION_1) / 5;
                    if (stage == 1 || choice == 2) { end(); return; }
                    if (choice == 1) { end(); player.getDialogueManager().startDialogue(new ShopDialogue(npc, false)); return; }
                    stage = 1; sendNPCDialogue(npc.getId(), NORMAL, reclaimHood(player));
                }
                @Override public void finish() { }
            });
            return;
        }
        say(p, npc, finix ? "The Runespan is a chaotic place with runic energy flying around unbound to anything. Bring me your points and I'll reward you."
                : "I sell rewards for Runespan points, and I can redirect the mid-level portal once you've bought the redirection from me.");
    }

    private static void say(Player p, NPC npc, String text) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            @Override public void start() { sendNPCDialogue(npc.getId(), NORMAL, text); }
            @Override public void run(int i, int c) { end(); }
            @Override public void finish() { }
        });
    }

    static final class ShopDialogue extends Dialogue {
        private final NPC npc; private final boolean finix; private List<Offer> offered; private int stage, page; private Offer selected;
        ShopDialogue(NPC npc, boolean finix) { this.npc = npc; this.finix = finix; }
        @Override public void start() { offered = offers(finix); list(); }
        private void list() {
            if (page >= offered.size()) page = 0;
            int count = Math.min(3, offered.size() - page);
            String[] labels = new String[count + 2];
            for (int i = 0; i < count; i++) labels[i] = offered.get(page + i).label(player);
            labels[count] = "More...";
            labels[count + 1] = "Close (" + String.format("%,d", Native950RunespanPoints.points(player)) + " points)";
            stage = 1;
            sendOptionsDialogue("Runespan points: " + String.format("%,d", Native950RunespanPoints.points(player)), labels);
        }
        @Override public void run(int interfaceId, int componentId) {
            if (stage == 9) { end(); return; }
            if(interfaceId!=1188||componentId<OPTION_1||(componentId-OPTION_1)%5!=0)return;
            int choice = (componentId - OPTION_1) / 5;
            if (stage == 2) {
                if(choice>1)return;
                if (choice != 0) { list(); return; }
                stage = 9; sendNPCDialogue(npc.getId(), NORMAL, buy(player, selected)); return;
            }
            int count = Math.min(3, offered.size() - page);
            if (componentId < OPTION_1 || choice > count + 1 || choice == count + 1) { end(); return; }
            if (choice == count) { page += 3; list(); return; }
            selected = offered.get(page + choice); stage = 2;
            sendOptionsDialogue(selected.label(player), "Buy it.", "Not today.");
        }
        @Override public void finish() { }
    }
}
