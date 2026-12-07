package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

/**
 * Granny Potterington's Farmers' Market ([[Farmers' Market]]): farm upgrades, animals, kits and potions for beans.
 * Prices, stock limits and unlock requirements are the wiki's StoreLine rows. Beans are taken from the farm's bean
 * pouch first, then from beans in the backpack. Rows this server cannot honour have no purchase entry and remain disabled on their native cards
 * (master farmer fragments, the
 * seedicide collector upgrade, the title deeds, status icons).
 */
public final class Native950PofMarket {
    private Native950PofMarket() { }

    public static final class Entry {
        public final String label; public final int price;
        final BiFunction<Player, Native950PofState, String> lock;
        /** Pure state plan; inventory outputs are declared separately. */
        final BiPredicate<Player, Native950PofState> give;
        final int output;
        Entry(String label, int price, BiFunction<Player, Native950PofState, String> lock, BiPredicate<Player, Native950PofState> give) {
            this(label,price,lock,give,-1);
        }
        Entry(String label,int price,BiFunction<Player,Native950PofState,String> lock,BiPredicate<Player,Native950PofState> give,int output){
            this.label=label;this.price=price;this.lock=lock;this.give=give;this.output=output;
        }
        /** Why the row cannot be bought now, or null. */
        public String locked(Player p, Native950PofState s) { return lock.apply(p, s); }
    }

    static int farming(Player p) { return p.getSkills().getLevelForXp(Skills.FARMING); }
    private static String level(Player p, int level) { return farming(p) < level ? "You need level " + level + " Farming to buy this." : null; }
    private static String unique(boolean owned) { return owned ? "You already own this." : null; }
    private static String first(String... reasons) { for (String r : reasons) if (r != null) return r; return null; }
    private static boolean unlock(Native950PofState s, int bit) { s.unlocks |= bit; return true; }
    private static String tutorialDone(Native950PofState s) { return s.tutorial < Native950PofTutorial.DONE ? "Finish Granny's introduction to the farm first." : null; }

    private static Entry deed(int size, int which, int price) {
        String[] names = {"", "Small", "Medium", "Large"};
        int level = Native950PofData.DEED_LEVEL[size][which];
        return new Entry(names[size] + " pen deed " + (which == 0 ? "I" : "II"), price,
                (p, s) -> first(s.deeds[size] > which ? "You already own this deed." : null, s.deeds[size] < which ? "You need the first " + names[size].toLowerCase() + " pen deed before this one." : null,
                        level(p, level), size == 1 && which == 0 ? null : tutorialDone(s)),
                (p, s) -> { s.deeds[size] = which + 1; return true; });
    }

    public static List<Entry> upgrades() {
        List<Entry> out = new ArrayList<>();
        out.add(deed(1, 1, 100));
        out.add(deed(2, 0, 150));
        out.add(deed(3, 0, 250));
        out.add(new Entry("Bank chest", 300, (p, s) -> unique(s.has(Native950PofState.U_BANK_CHEST)), (p, s) -> unlock(s, Native950PofState.U_BANK_CHEST)));
        out.add(deed(2, 1, 500));
        out.add(deed(3, 1, 1000));
        out.add(new Entry("Farm totem", 200, (p, s) -> s.totemsOwned >= 10 ? "You may only own a maximum of ten farm totems." : null,
                (p, s) -> { s.totemsOwned++; return true; }, Native950PofData.FARM_TOTEM));
        out.add(new Entry("Noted produce", 3000, (p, s) -> unique(s.has(Native950PofState.U_NOTED)), (p, s) -> unlock(s, Native950PofState.U_NOTED)));
        out.add(new Entry("Seasonaliser wheel", 5000, (p, s) -> first(unique(s.has(Native950PofState.U_SEASONALISER)),
                s.deeds[2] == 0 ? "You must own the deeds to at least one medium pen before you can buy this." : null), (p, s) -> unlock(s, Native950PofState.U_SEASONALISER)));
        out.add(new Entry("Multiple trait boost (small)", 6000, (p, s) -> unique(s.has(Native950PofState.U_MULTI_SMALL)), (p, s) -> unlock(s, Native950PofState.U_MULTI_SMALL)));
        out.add(new Entry("Multiple trait boost (medium)", 9000, (p, s) -> unique(s.has(Native950PofState.U_MULTI_MEDIUM)), (p, s) -> unlock(s, Native950PofState.U_MULTI_MEDIUM)));
        out.add(new Entry("Multiple trait boost (large)", 12000, (p, s) -> unique(s.has(Native950PofState.U_MULTI_LARGE)), (p, s) -> unlock(s, Native950PofState.U_MULTI_LARGE)));
        out.add(new Entry("Animals can now breed in small pens", 1000, (p, s) -> unique(s.has(Native950PofState.U_BREED_SMALL)), (p, s) -> unlock(s, Native950PofState.U_BREED_SMALL)));
        out.add(new Entry("Animals can now breed in medium pens", 3000, (p, s) -> unique(s.has(Native950PofState.U_BREED_MEDIUM)), (p, s) -> unlock(s, Native950PofState.U_BREED_MEDIUM)));
        out.add(new Entry("Animals can now breed in large pens", 7000, (p, s) -> unique(s.has(Native950PofState.U_BREED_LARGE)), (p, s) -> unlock(s, Native950PofState.U_BREED_LARGE)));
        out.add(new Entry("Storm barn deeds", 5000, (p, s) -> unique(s.has(Native950PofState.U_BARN)), (p, s) -> unlock(s, Native950PofState.U_BARN)));
        out.add(new Entry("Storm barn extension 1 (+15 spaces)", 20000, (p, s) -> first(unique(s.has(Native950PofState.U_BARN_1)), !s.has(Native950PofState.U_BARN) ? "You need the storm barn deeds first." : null),
                (p, s) -> unlock(s, Native950PofState.U_BARN_1)));
        out.add(new Entry("Storm barn extension 2 (+30 spaces)", 60000, (p, s) -> first(unique(s.has(Native950PofState.U_BARN_2)), !s.has(Native950PofState.U_BARN_1) ? "You need the first storm barn extension first." : null),
                (p, s) -> unlock(s, Native950PofState.U_BARN_2)));
        return out;
    }

    private static Entry animal(String label, int price, int size, int level, int itemId) {
        return new Entry(label, price, (p, s) -> first(level(p, level), s.deeds[size] == 0 ? "You need a " + (size == 1 ? "small" : size == 2 ? "medium" : "large") + " pen deed to buy this." : null, tutorialDone(s)),
                (p, s) -> true, itemId);
    }
    private static Entry kit(String label, int price, int size, int limit, int itemId) {
        return new Entry(label, price, (p, s) -> first(s.deeds[size] == 0 ? "You need a relevant pen deed to buy this item." : null, s.kitsBought[size] >= limit ? "You have bought all the kits you can." : null),
                (p, s) -> { s.kitsBought[size]++; return true; }, itemId);
    }

    public static List<Entry> animals() {
        List<Entry> out = new ArrayList<>();
        out.add(animal("Chicken egg", 25, 1, 28, Native950PofData.CHICKEN_EGG_UNCHECKED));
        out.add(animal("Sheep (ewe)", 30, 2, 35, 43619));
        out.add(animal("Sheep (ram)", 30, 2, 35, 43637));
        out.add(animal("Cow (cow)", 100, 3, 49, 43690));
        out.add(animal("Cow (bull)", 100, 3, 49, 43702));
        out.add(kit("Small animal pen kit", 500, 1, 2, 44152));
        out.add(kit("Medium animal pen kit", 1500, 2, 2, 44153));
        out.add(kit("Large animal pen kit", 2500, 3, 3, 44154));
        out.add(new Entry("Name Re-roller", 50, (p, s) -> null, (p, s) -> true, 44044));
        out.add(new Entry("Trait Re-roller", 300, (p, s) -> null, (p, s) -> true, 44043));
        out.add(new Entry("Supreme growth potion (sundry)", 1000, (p, s) -> null, (p, s) -> true, 44027));
        out.add(new Entry("Supreme growth potion (leafy)", 1000, (p, s) -> null, (p, s) -> true, 44026));
        out.add(new Entry("Supreme growth potion (bushy)", 1200, (p, s) -> null, (p, s) -> true, 44025));
        out.add(new Entry("Supreme growth potion (fruity)", 2400, (p, s) -> null, (p, s) -> true, 44024));
        out.add(new Entry("Supreme growth potion (woody)", 4000, (p, s) -> null, (p, s) -> true, 44023));
        out.add(new Entry("Harvest potion", 1000, (p, s) -> null, (p, s) -> true, 48974));
        return out;
    }

    /** Misc rewards ([[Farmers' Market#Misc rewards]]) this server can honour: herbicide / seedicide (native drop cleaners),
     *  Trevor after Ever So Clever, and the Anachronia Dinosaur Farm teleport (the wiki's Extinction requirement is coded
     *  in {@link #EXTINCTION_GATE} and off until the quest is native). */
    static boolean EXTINCTION_GATE = false;
    public static List<Entry> misc() {
        List<Entry> out = new ArrayList<>();
        out.add(new Entry("Herbicide", 10000, (p, s) -> first(p.getSkills().getLevelForXp(Skills.HERBLORE) < 21 || p.getSkills().getLevelForXp(Skills.DUNGEONEERING) < 21
                ? "You need level 21 Herblore and Dungeoneering to buy this item." : null, owns(p, Native950DropCleaners.HERBICIDE)),
                (p, s) -> true, Native950DropCleaners.HERBICIDE));
        out.add(new Entry(Native950Herbicide.UPGRADE_NAME, Native950Herbicide.COST, (p, s) -> Native950Herbicide.upgradeRefusal(p), (p, s) -> false));
        out.add(new Entry("Seedicide", 10000, (p, s) -> owns(p, Native950DropCleaners.SEEDICIDE), (p, s) -> true, Native950DropCleaners.SEEDICIDE));
        out.add(new Entry("Trevor the magical zygomite", 10000, (p, s) -> first(!s.has(Native950PofState.U_EVER_SO_CLEVER)
                ? "You need to gain the 'Ever So Clever' achievement before you can buy this pet." : null, owns(p, TREVOR)), (p, s) -> true, TREVOR));
        out.add(new Entry("Anachronia Dinosaur Farm teleport", 100, (p, s) -> EXTINCTION_GATE ? "You must complete the 'Extinction' quest before you can buy this." : null,
                (p, s) -> true, DINO_FARM_TELEPORT));
        out.add(new Entry(Native950FarmingBlueprint.NAME, Native950FarmingBlueprint.COST, (p, s) -> Native950FarmingBlueprint.refusal(p,s), (p, s) -> false));
        return out;
    }
    static Entry planter(int id){
        if(id<63131||id>63134)throw new IllegalArgumentException("Unknown farm planter plan");
        return new Entry(Native950Production.name(id),10000,(p,s)->first(tutorialDone(s),Native950FarmingGarden.planOwned(p,id)?"You already own or have learned those furniture plans.":null),(p,s)->true,id);
    }
    static final int TREVOR = 44041, DINO_FARM_TELEPORT = 53071;
    private static String owns(Player p, int item) { return p.getInventory().containsItem(item, 1) || p.getBank().getItem(item) != null ? "You already own one." : null; }

    static Entry hire(String label, int price, int hand) {
        return new Entry(label, price, (p, s) -> first(tutorialDone(s), Native950PofFarmhands.hired(s, hand) ? "You have already hired " + Native950PofFarmhands.NAMES[hand] + "." : null),
                (p, s) -> { s.farmhands |= 1 << hand; return true; });
    }

    /** Tutorial stock: the first small pen deed with its materials, and a doe and a buck. */
    public static List<Entry> tutorial() {
        List<Entry> out = new ArrayList<>();
        out.add(new Entry("Small pen deed I (+materials)", 100, (p, s) -> first(s.deeds[1] > 0 ? "You already own this deed." : null, level(p, 17)),
                (p, s) -> { s.deeds[1] = 1; return true; }, 43961));
        out.add(new Entry("Rabbit (doe)", 10, (p, s) -> first(level(p, 17), s.deeds[1] == 0 ? "You need a small pen deed to buy this rabbit." : null), (p, s) -> true, 43958));
        out.add(new Entry("Rabbit (buck)", 10, (p, s) -> first(level(p, 17), s.deeds[1] == 0 ? "You need a small pen deed to buy this rabbit." : null), (p, s) -> true, 43959));
        return out;
    }

    /** Buys one row, preserving the existing market API. */
    public static String buy(Player p,Native950PofState s,Entry e){return buy(p,s,e,1,()->true);}
    static String buy(Player p,Native950PofState s,Entry e,int count,java.util.function.BooleanSupplier live){
        return Native950PofMarketPurchase.buy(p,s,e,count,live);
    }
}
