package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.HeadIcon;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950PlayerMasks;

/**
 * The overhead prayer and skull icons of a native player, as the derived 950 head-icon block
 * (mask 0x800) carries them.
 *
 * <p>Source of the icon set: the 910 {@code GlobalPlayerUpdater.getIcons()} already builds
 * exactly this list - the skull first when the player has one, then the prayer icon from
 * {@code Prayer.getPrayerHeadIcon()} - and writes it into an eight-slot blob. This class reuses
 * that list unchanged and puts each entry in the slot it already occupied, so nothing about which
 * prayer shows which icon is invented here.
 *
 * <p>Cache evidence for the sprite groups (probe {@code tools/prayer/PrayerIconProbe.java
 * icons}/{@code iconmap 440}): 450 of this cache's NPC definitions carry an opcode-102 head-icon
 * record, and they use sprite group 440 for 428 of them (highest file 28) and group 439 for eight
 * - the same two groups the 910 code names. Both are SHA-256 pinned in
 * {@code resources/native950/prayers-r2-950.properties}.
 *
 * <p>Which file is which prayer: the file ids group 440 is actually used with in this cache are
 * 0,1,2,6,11,12,13,14 and 19..28, and 3,4,5,7,8,9,10 and 15..18 are used by no creature at all.
 * The 910 index table assigns precisely the unused ids to the prayers no creature has (3
 * Retribution, 4 Smite, 5 Redemption, 7..10 the Protect-from-Summoning combinations, 15..18 the
 * Deflect-Summoning combinations) and the used ids to the ones creatures do have (0/1/2 Protect
 * from Melee/Ranged/Magic, 12/13/14 Deflect Melee/Magic/Ranged). Files 0, 1 and 2 are directly
 * corroborated by two creatures that exist as consecutive melee/ranged/magic variants and take
 * files 0/1/2 in that order: Sigmund 1733/1734/1735 and H.A.M. agent Walton 2469/2470/2471. The
 * second Sigmund triple 3717/3718/3719 does NOT corroborate them - in this cache it takes files
 * 0/1/1, so it is not counted here.
 *
 * <p>Deliberately NOT claimed: an icon for Protect from Necromancy or Deflect Necromancy. The
 * 910 table has no entry for them, and although the cache does use files 6 and 22..24 that this
 * table never emits, nothing here identifies which of those is the Necromancy overhead.
 * {@code Prayer.getPrayerHeadIcon()} returns -1 for a player using only those, so no icon is
 * sent rather than a guessed one.
 *
 * <p>SKILLS11P2 prayer re-check (29 Sep 2026, cache 2721, {@code PrayerIconProbe iconmap 440}): every file 0..28 of group
 * 440 that any creature uses belongs to a pre-2023 NPC (6 and 22..24 are the Runebound behemoth's and Kalphite Queen's
 * combined-style icons; 25..28 Ezekial, Forgotten warrior, Ded Meet), and no NPC definition of this cache uses any other
 * head-icon group but 439/440. The catalogue structs of Protect from Necromancy (48369) and Deflect Necromancy (48372)
 * carry no head-icon param either (their 735/736 are the prayer-book sprites). So the Necromancy overheads are not in
 * group 440 and no cache record names their sprite: they stay unsent (NOT DONE - no cache evidence).
 */
public final class Native950PrayerIcons {

    /** The prayer/curse overhead sheet and the skull sheet, both as the 910 code names them. */
    public static final int PRAYER_SPRITES = 440, SKULL_SPRITES = 439;
    /** Files 0..28 exist in this cache's group 440; the 910 table never emits above 19. */
    public static final int MAX_PRAYER_FILE = 28;

    private Native950PrayerIcons() { }

    /**
     * The icon set to offer for {@code player}, or null when the head-icon block must not be
     * used for this character (not a native player, or the pins do not verify against this cache).
     * An empty set is returned for a player with no icons, which is how a previously sent icon is
     * cleared.
     */
    public static Native950PlayerMasks.HeadIcons of(Player player) {
        if (player == null || !player.isNative950()) return null;
        if (!verifyCacheBindings()) return null;
        Native950PlayerMasks.HeadIcons icons = Native950PlayerMasks.HeadIcons.empty();
        HeadIcon[] worn;
        try { worn = player.getAppearence().getIcons(); }
        catch (RuntimeException unavailable) { return null; }
        if (worn == null) return icons;
        for (int slot = 0; slot < worn.length && slot < Native950PlayerMasks.HeadIcons.SLOTS; slot++) {
            HeadIcon icon = worn[slot];
            if (icon == null) continue;
            int group = icon.getSpriteId(), file = icon.getFileId();
            // Only the two groups the cache confirms, and only a file that exists in group 440.
            if (group != PRAYER_SPRITES && group != SKULL_SPRITES) continue;
            if (file < 0 || (group == PRAYER_SPRITES && file > MAX_PRAYER_FILE)) continue;
            if (group == SKULL_SPRITES && file > 255) continue;
            icons = icons.with(slot, group, file);
        }
        return icons;
    }

    private static Object verifiedStore;
    private static boolean verified;
    private static String problem = "not verified";

    /** Why {@link #verifyCacheBindings()} last refused. */
    public static synchronized String problem() { return problem; }

    /**
     * Both sprite groups must still be the pinned files, and group 440 must still be an existing
     * single-file sprite archive. A cache that replaced the sheet refuses the block instead of
     * pointing the client at a different set of pictures.
     */
    public static synchronized boolean verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return verified;
        verifiedStore = Cache.STORE; verified = false;
        try {
            if (Cache.STORE == null || !Cache.isFlatReadOnly()) { problem = "no paired read-only cache"; return false; }
            if (!Native950PrayerPins.verify()) { problem = Native950PrayerPins.problem(); return false; }
            for (int group : new int[] {PRAYER_SPRITES, SKULL_SPRITES}) {
                byte[] raw = Cache.STORE.getIndexes()[8].getFile(group, 0);
                if (raw == null || raw.length < 1) { problem = "sprite group " + group + " is absent"; return false; }
            }
            problem = null;
            verified = true;
        } catch (Exception unavailable) {
            problem = "head-icon bindings did not verify: " + unavailable;
        }
        return verified;
    }
}
