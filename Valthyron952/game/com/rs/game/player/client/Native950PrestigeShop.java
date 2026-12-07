package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.Player;
import com.rs.game.player.content.PrismaticStars;
import com.rs.game.player.content.SkillingPets;

import java.util.ArrayList;
import java.util.List;

/**
 * Prestige point shop: a large option-selector window that prints real prestige-point costs.
 * The ordinary 1265 shop always draws coin icons / GE prices for currencies the client does not know.
 */
public final class Native950PrestigeShop {
    /** Larger than the default teleport selector so more of the catalogue is readable. */
    static final int WIDTH = 640, HEIGHT = 420;
    static final int PET_COST = 250;

    static final class Offer {
        final String name; final int item; final int cost;
        Offer(String name, int item, int cost) { this.name = name; this.item = item; this.cost = cost; }
        String label() { return name + " - " + cost + " prestige point" + (cost == 1 ? "" : "s"); }
    }

    static final Offer[] LAMPS = {
            new Offer("Small XP lamp", 23713, 8),
            new Offer("Medium XP lamp", 23714, 15),
            new Offer("Large XP lamp", 23715, 28),
            new Offer("Huge XP lamp", 23716, 45),
            new Offer("Small prismatic lamp", 28904, 20),
            new Offer("Medium prismatic lamp", 28905, 35),
            new Offer("Large prismatic lamp", 28906, 55),
            new Offer("Huge prismatic lamp", 28907, 85),
    };

    static final Offer[] STARS = {
            new Offer("Small prismatic fallen star", PrismaticStars.SELECTABLE_XP_STARS[0], 25),
            new Offer("Medium prismatic fallen star", PrismaticStars.SELECTABLE_XP_STARS[1], 40),
            new Offer("Large prismatic fallen star", PrismaticStars.SELECTABLE_XP_STARS[2], 65),
            new Offer("Huge prismatic fallen star", PrismaticStars.SELECTABLE_XP_STARS[3], 95),
    };

    private Native950PrestigeShop() { }

    static String balanceLine(Player p) {
        return "You have " + Native950Prestige.points(p) + " prestige point"
                + (Native950Prestige.points(p) == 1 ? "" : "s") + ".";
    }

    static String needLine(Player p, int cost) {
        return "You need " + cost + " prestige point" + (cost == 1 ? "" : "s")
                + " for that. " + balanceLine(p);
    }

    /** Opens the prestige shop root (lamps / stars / pets). */
    public static void open(Player p) {
        if (p == null) return;
        List<Native950OptionSelector.Row> rows = new ArrayList<>();
        rows.add(Native950OptionSelector.Row.of("XP lamps", () -> openOffers(p, "XP lamps", LAMPS)));
        rows.add(Native950OptionSelector.Row.of("Prismatic stars", () -> openOffers(p, "Prismatic stars", STARS)));
        rows.add(Native950OptionSelector.Row.of("Skilling pets (" + PET_COST + " prestige points each)",
                () -> openPets(p)));
        rows.add(Native950OptionSelector.Row.of("Close", null));
        if (!Native950OptionSelector.open(p, "Prestige Shop - " + balanceLine(p), rows,
                Native950OptionSelector.stationary(p), WIDTH, HEIGHT))
            p.sendMessage("The prestige shop could not open right now. Try again in a moment.");
    }

    static void openOffers(Player p, String title, Offer[] stock) {
        int balance = Native950Prestige.points(p);
        List<Native950OptionSelector.Row> rows = new ArrayList<>();
        for (Offer o : stock) {
            final Offer buy = o;
            if (balance < o.cost)
                rows.add(Native950OptionSelector.Row.disabled(o.label(), needLine(p, o.cost)));
            else
                rows.add(Native950OptionSelector.Row.of(o.label(), () -> purchase(p, buy, title, stock)));
        }
        rows.add(Native950OptionSelector.Row.of("Back", () -> open(p)));
        if (!Native950OptionSelector.open(p, title + " - " + balanceLine(p), rows,
                Native950OptionSelector.stationary(p), WIDTH, HEIGHT))
            p.sendMessage("The prestige shop could not open right now. Try again in a moment.");
    }

    static void openPets(Player p) {
        int balance = Native950Prestige.points(p);
        List<Native950OptionSelector.Row> rows = new ArrayList<>();
        for (SkillingPets.PetData pet : SkillingPets.PetData.values()) {
            final SkillingPets.PetData choice = pet;
            String name = itemName(pet.getPet().getId());
            String label = name + " - " + PET_COST + " prestige points";
            if (p.hasItem(pet.getPet()))
                rows.add(Native950OptionSelector.Row.disabled(label, "You already own that skilling pet."));
            else if (balance < PET_COST)
                rows.add(Native950OptionSelector.Row.disabled(label, needLine(p, PET_COST)));
            else
                rows.add(Native950OptionSelector.Row.of(label, () -> purchasePet(p, choice)));
        }
        rows.add(Native950OptionSelector.Row.of("Back", () -> open(p)));
        if (!Native950OptionSelector.open(p, "Skilling pets - " + balanceLine(p), rows,
                Native950OptionSelector.stationary(p), WIDTH, HEIGHT))
            p.sendMessage("The prestige shop could not open right now. Try again in a moment.");
    }

    static void purchase(Player p, Offer offer, String title, Offer[] stock) {
        if (offer == null || offer.cost < 1 || offer.item < 1) return;
        if (Native950Prestige.points(p) < offer.cost) {
            p.sendMessage(needLine(p, offer.cost));
            openOffers(p, title, stock);
            return;
        }
        if (!Native950Skilling.giveItem(p, offer.item, 1) && !p.getInventory().addItem(offer.item, 1)) {
            p.sendMessage("Make room in your backpack first.");
            openOffers(p, title, stock);
            return;
        }
        if (!Native950Prestige.spend(p, offer.cost)) {
            p.sendMessage("Purchase failed. " + balanceLine(p));
            openOffers(p, title, stock);
            return;
        }
        p.sendMessage("Bought " + offer.name + " for " + offer.cost + " prestige points. "
                + balanceLine(p));
        openOffers(p, title, stock);
    }

    static void purchasePet(Player p, SkillingPets.PetData pet) {
        if (pet == null) return;
        int id = pet.getPet().getId();
        if (p.hasItem(pet.getPet())) {
            p.sendMessage("You already own that skilling pet.");
            openPets(p);
            return;
        }
        if (Native950Prestige.points(p) < PET_COST) {
            p.sendMessage(needLine(p, PET_COST));
            openPets(p);
            return;
        }
        if (!Native950Skilling.giveItem(p, id, 1) && !p.getInventory().addItem(id, 1)) {
            p.sendMessage("Make room in your backpack first.");
            openPets(p);
            return;
        }
        if (!Native950Prestige.spend(p, PET_COST)) {
            p.sendMessage("Purchase failed. " + balanceLine(p));
            openPets(p);
            return;
        }
        p.sendMessage("Bought " + itemName(id) + " for " + PET_COST + " prestige points. " + balanceLine(p));
        openPets(p);
    }

    static String itemName(int id) {
        ItemDefinitions def = ItemDefinitions.getItemDefinitions(id);
        return def != null && def.getName() != null ? def.getName() : ("item " + id);
    }
}
