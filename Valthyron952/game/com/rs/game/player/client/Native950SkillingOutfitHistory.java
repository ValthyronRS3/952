package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.nio.ByteBuffer;

/**
 * Records the wiki's "worn at least once" requirement for inherited gathering outfit bonuses.
 * The optional character-save field is independent of inventory custody. Old saves start empty;
 * malformed/future data grants no benefits and is preserved rather than overwritten.
 */
public final class Native950SkillingOutfitHistory {
    public static final int TAG = 180;
    private static final int VERSION = 1;
    private static final long MASK = (1L << 49) - 1;
    private static final long COOKING_MITTS = 1L << 48;
    /** Same-role variants share a bit; only actual equipment can unlock one. */
    private static final int[][] ITEMS = {
        {24423,24427},{24424,24428},{24425,24429},{24426,24430},
        {10941},{10939,10945},{10940},{10933},
        {20789,20792},{20791},{20790},{20787},{20788},
        {11756,42485},{11757,42486},{11758,42487},{19757,42488},
        {31347,34926},{31346},{31345},{31344},{31343},
        {29865,32279},{29866},{29867},{29869},{29868},
        {38821},{38820},{38819},{38818},{38817},
        {21446},{21447},{21448},{21449},{21450},{36890},
        {21482,21534},{21480,21532},{21481,21533},{21483,21535},
        {25195,32280},{25196},{25197},{25198},{25199}
    };
    private static final String[] NAMES = {
        "Fishing hat","Fishing jacket","Fishing waders","Fishing boots",
        "Lumberjack hat","Lumberjack top","Lumberjack legs","Lumberjack boots",
        "Golden mining helmet","Golden mining top","Golden mining trousers","Golden mining gloves","Golden mining boots",
        "Varrock armour 1","Varrock armour 2","Varrock armour 3","Varrock armour 4",
        "Farmer's hat","Farmer's jacket","Farmer's legwear","Farmer's cuffs","Farmer's boots",
        "Diviner's headwear","Diviner's robe","Diviner's legwear","Diviner's handwear","Diviner's footwear",
        "Hunter's headwear","Hunter's chestpiece","Hunter's legwear","Hunter's gloves","Hunter's boots",
        "Constructor's hat","Constructor's garb","Constructor's trousers","Constructor's gloves","Constructor's boots","Nimble boots",
        "Black ibis mask","Black ibis body","Black ibis legs","Black ibis boots",
        "Blacksmith's helmet","Blacksmith's top","Blacksmith's apron","Blacksmith's boots","Blacksmith's gloves"
    };
    private Native950SkillingOutfitHistory() { }

    static int role(int id) {
        for (int role = 0; role < ITEMS.length; role++) for (int item : ITEMS[role]) if (item == id) return role;
        return -1;
    }
    private static boolean named(int id, int role) {
        try {
            ItemDefinitions def = ItemDefinitions.getItemDefinitions(id);
            String expected = id == 34926 ? "Modified farmer's hat" : id == 32279 ? "Modified diviner's headwear" : id == 32280 ? "Modified blacksmith's helmet" : NAMES[role];
            return def != null && expected.equals(def.getName());
        } catch (RuntimeException unavailable) { return false; }
    }
    public static boolean validSaved(byte[] data) {
        if (data == null || data.length != 10 || data[0] != VERSION) return false;
        long mask = ByteBuffer.wrap(data,1,8).getLong();
        int peak = data[9] & 255;
        return (mask & ~MASK) == 0 && peak <= 6 && peak != 5;
    }
    static byte[] encode(long mask, int peak) {
        byte[] data = ByteBuffer.allocate(10).put((byte)VERSION).putLong(mask).put((byte)peak).array();
        if (!validSaved(data)) throw new IllegalArgumentException("Invalid skilling outfit history");
        return data;
    }
    static long mask(byte[] data) { return validSaved(data) ? ByteBuffer.wrap(data,1,8).getLong() : 0L; }
    private static byte[] saved(Player p) { return p == null ? null : Native950FeatureState.stored(p).get(TAG); }

    /** Called by Equipment.refresh and lazily by bonus readers, including login with the outfit equipped. */
    public static void recordWorn(Player p) {
        if (p == null || !p.isNative950() || p.getEquipment() == null) return;
        byte[] old = saved(p);
        if (old != null && !validSaved(old)) return;
        long before = mask(old), current = 0;
        for (Item item : p.getEquipment().getItems().getItems()) {
            if (item == null) continue;
            if(item.getId()==25184&&Native950CookingBoosts.named(25184))current|=COOKING_MITTS;
            int role = role(item.getId());
            if (role >= 0 && named(item.getId(),role)) {
                current |= 1L << role;
                if (item.getId() == 32279) current |= 1L << 47; // Exact modifier ownership, separate from the base XP role.
            }
        }
        int peak = old == null ? 0 : old[9] & 255;
        int golden = Long.bitCount((current >>> 8) & 31);
        // Varrock armour substitutes for the golden top, but never counts twice.
        if ((current & (15 << 13)) != 0 && (current & (1 << 9)) == 0) golden++;
        int now = Math.max(peak,golden + (golden == 5 ? 1 : 0));
        if ((before | current) != before || now != peak)
            Native950FeatureState.put(p,TAG,encode(before | current,now));
    }
    public static boolean wasWorn(Player p, int itemId) {
        int role = role(itemId);
        return role >= 0 && (mask(saved(p)) & (1L << role)) != 0;
    }
    /** Owned base piece, including interchangeable modified copies and the worn record for Diango storage. */
    public static boolean wasOwned(Player p, int itemId) {
        if (p == null) return false;
        if (wasWorn(p,itemId)) return true;
        int role = role(itemId);
        if (role < 0) return false;
        for (int id : ITEMS[role]) {
            if (!named(id,role)) continue;
            if (p.getInventory() != null && p.getInventory().containsItem(id,1)) return true;
            if (p.getBank() != null && p.getBank().containsItem(id,1)) return true;
            if (p.getEquipment() != null) for (Item item : p.getEquipment().getItems().getItems())
                if (item != null && item.getId() == id) return true;
        }
        return false;
    }
    /** Sous chef mitts stay owned in Diango storage; wearing Cooking gauntlets can inherit their XP. */
    public static boolean cookingMittsOwned(Player p) {
        if(p==null||!p.isNative950()||!Native950CookingBoosts.named(25184))return false;
        recordWorn(p);byte[] data=saved(p);
        if((mask(data)&COOKING_MITTS)!=0)return true;
        boolean present=p.getInventory()!=null&&p.getInventory().containsItem(25184,1)
                ||p.getBank()!=null&&p.getBank().containsItem(25184,1);
        if(!present)return false;
        // Old saves establish ownership from a real held/banked item; unknown payloads are never rewritten.
        if(data==null||validSaved(data))Native950FeatureState.put(p,TAG,encode(mask(data)|COOKING_MITTS,data==null?0:data[9]&255));
        return true;
    }
    /** Exact modified Diviner headwear, including a worn record retained when Diango holds it. */
    public static boolean modifiedDivinerOwned(Player p) {
        if (p == null || !named(32279,22)) return false;
        recordWorn(p);
        if ((mask(saved(p)) & (1L << 47)) != 0) return true;
        if (p.getInventory() != null && p.getInventory().containsItem(32279,1)) return true;
        if (p.getBank() != null && p.getBank().containsItem(32279,1)) return true;
        if (p.getEquipment() != null) for (Item item : p.getEquipment().getItems().getItems())
            if (item != null && item.getId() == 32279) return true;
        return false;
    }
    public static int goldenPeak(Player p) {
        byte[] data = saved(p);
        return validSaved(data) ? data[9] & 255 : 0;
    }
    public static int varrockTier(Player p) {
        long mask = mask(saved(p));
        for (int tier = 4; tier >= 1; tier--) if ((mask & (1 << (12 + tier))) != 0) return tier;
        return 0;
    }
}
