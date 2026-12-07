package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/**
 * SKILLS11P2 magic: the Magic cape perk (Template:Skill cape perks, read 29 Sep 2026): "provides the ability to change the
 * spellbook at banks, which is the same feature as an unlimited book switcher". RuneScape Wiki <i>Magic cape</i>:
 * {@code options_equipped = Normal spellbook, Ancient spellbook, Lunar spellbook, Boost, Emote}; "You can now activate your
 * Magic skillcape perk in any bank area" (6 March 2017); "The error message that you must be in a bank to switch
 * spellbooks is prioritised over the quest requirements".
 * <p>Cache: the three worn labels are item params 529/530/531 on Magic cape 9762, Magic cape (t) 9763 and Magic master
 * cape 31273 (tools/MagicCapeProbe.java); client script 3290 maps params 528..531 to worn ops 2..5 (Native950SkillcapeBoost
 * javadoc), so the labels sit on worn ops 3, 4 and 5 of 1462:31. {@link #wornOps} arms those bits; the labels are read
 * from the cache, never assumed. "In a bank" is Native950BankHealing.inBank (a bank booth, chest or banker in reach).</p>
 */
public final class Native950MagicCape {
    private Native950MagicCape() { }

    static final int[] PARAMS = {529, 530, 531};
    static final String[] LABELS = {"Normal spellbook", "Ancient spellbook", "Lunar spellbook"};
    static final int[] BOOKS = {Native950MagicBooks.STANDARD, Native950MagicBooks.ANCIENT, Native950MagicBooks.LUNAR};

    private static int label(int itemId, String option) {
        if (option == null) return -1;
        for (int i = 0; i < LABELS.length; i++) if (LABELS[i].equals(option) && LABELS[i].equals(param(itemId, PARAMS[i]))) return i;
        return -1;
    }
    private static Object param(int itemId, int param) {
        try {
            ItemDefinitions d = Native950CacheItems.definition(itemId);
            return d == null || d.clientScriptData == null ? null : d.clientScriptData.get(param);
        } catch (RuntimeException unreadable) { return null; }
    }

    /** SKILLS11P2 hook (Native950SkillcapeBoost.wornEvents): the extra worn-op bits (ops 3-5) of a worn Magic cape. */
    public static int wornOps(Item cape) {
        if (cape == null) return 0;
        int bits = 0;
        for (int i = 0; i < PARAMS.length; i++) if (LABELS[i].equals(param(cape.getId(), PARAMS[i]))) bits |= 1 << (PARAMS[i] - 528 + 2);
        return bits;
    }

    /** SKILLS11P2 hook (Native950Interactions worn-equipment options). */
    public static boolean handlesWorn(int itemId, String option) { return label(itemId, option) >= 0; }

    public static void worn(Player p, int itemId, String option) {
        int i = label(itemId, option);
        Item worn = p.getEquipment().getItem(Equipment.SLOT_CAPE);
        if (i < 0 || worn == null || worn.getId() != itemId) return;
        if (!Native950BankHealing.inBank(p)) { p.sendMessage("You must be in a bank to switch spellbooks."); return; } // APPROX (wiki paraphrase)
        int book = BOOKS[i];
        String gate = Native950MagicBooks.unlockRefusal(p, book);
        if (gate != null) { p.sendMessage(gate); return; }
        if (Native950MagicBooks.book(p) == book && !Native950MagicBooks.swapped(p)) { p.sendMessage("You are already using that spellbook."); return; } // APPROX (wiki silent)
        Native950MagicBooks.setBook(p, book);
        p.sendMessage("You switch to the " + Native950MagicBooks.bookName(book) + " spellbook."); // APPROX (wiki silent)
    }
}
