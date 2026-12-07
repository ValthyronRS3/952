package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

/**
 * Native ordinary Prayer offerings. The fourth pass moved the catalogue, base experience and the
 * altar list out of the 910 Burying/AshScattering enums and into the cache-verified tables
 * Native950PrayerRemains and Native950PrayerAltars, so every value is the 950 item param 238
 * (base XP x10) the wiki publishes. The 910 enums stay untouched for 910 clients.
 */
public final class Native950Prayer {
    private static final Properties PINS = loadPins();
    private static final Item[] NOTHING = new Item[0];
    /** Powder of burials: 350% of the base experience on bury, bones only (wiki "Powder of burials"). */
    public static final int POWDER_OF_BURIALS = 52805;
    public static final double POWDER_MULTIPLIER = 3.5, POWDER_SCATTER_XP = 0.5;
    public static final long POWDER_DURATION_MILLIS = 1800000L;
    /** Cremation: 2.5x Prayer and 2x Firemaking of the bury base, about 4 ticks per bone (wiki "Cremation"). */
    public static final double CREMATION_PRAYER = 2.5, CREMATION_FIREMAKING = 2.0;
    public static final int CREMATION_TICKS = 4, CREMATION_LOW = 200, CREMATION_HIGH = 512;

    private Native950Prayer() { }

    // ---------------------------------------------------------------- catalogue

    /** Only the ordinary offering operation is exposed; Craft/Grind/Light on the same ids are not ported. */
    public static Native950ItemCatalog.Entry itemEntry(int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return null;
        Native950ItemCatalog.Entry remains = Native950PrayerRemains.entry(id);
        if (remains != null) return remains;
        if (id == POWDER_OF_BURIALS) return Native950PrayerAssets.entry(id, "Scatter");
        return Native950PrayerRemains.carriedEntry(id);
    }

    public static boolean offer(Player player, int slot, int itemId, int option) {
        return offer(player, slot, itemId, option, itemEntry(itemId));
    }

    // Tests substitute cache identity only; the real container transaction and Skills commit remain.
    static boolean offer(Player player, int slot, int itemId, int option, Native950ItemCatalog.Entry definition) {
        if (player == null || !player.isNative950() || !player.isActive() || player.hasFinished() || player.isDead()
                || player.isLocked() || player.closeInterfaceLocked || player.isNative950ForceMovementActive()
                || player.getNextForceMovement() != null || player.getNextWorldTile() != null || player.hasTeleported()
                || slot < 0 || slot >= 28 || option != 1 || definition == null || definition.id != itemId) return false;
        if (itemId == POWDER_OF_BURIALS) return scatterPowder(player, slot, itemId, option, definition);
        Native950PrayerRemains.Row row = Native950PrayerRemains.offering(itemId);
        if (row == null || !row.option().equalsIgnoreCase(definition.option(option))) return false;
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId || held.getAmount() < 1 || held.getAttributes() != null
                || held.getCharges() != 0) return false;
        // Commit consumption before XP/effects. Missing containers or a controller veto do nothing.
        // SKILLS11P2 prayer: a modified first age tiara saves 2% of burials/scatters (wiki "First age outfit").
        boolean tiaraSaved = Native950PrayerOutfit.tiaraSaves(player);
        if (!tiaraSaved && !Native950Skilling.exchange(player, new Item[]{new Item(itemId, 1)}, NOTHING)) return false;
        // SKILLS11 prayer: a worn Dragon Rider amulet doubles dragon-bone burials and cancels powder of burials
        // and the auto-sanctifier ("Dragon Rider amulet will take priority", wiki "Dragon Rider amulet").
        boolean rider = !row.ash && Native950PrayerEquipment.dragonRider(player, itemId);
        boolean powdered = !rider && row.powder && Native950PrayerState.powderActive(player);
        stopAndLock(player);
        player.setNextAnimation(new Animation(row.animation()));
        if (row.graphic() >= 0) player.setNextGraphics(new Graphics(row.graphic()));
        player.addBonesOffered();
        Native950AchievementEvents.buried(player,itemId);
        double prayerXp = Native950LeagueRelics.dragonBoneBonusXp(player, itemId, row.experience());
        player.getSkills().addXp(Skills.PRAYER, prayerXp * (rider ? 2.0 : powdered ? POWDER_MULTIPLIER : 1.0)
                * Native950PrayerOutfit.multiplier(player)); // SKILLS11P2 prayer: First age outfit
        if (!rider) Native950InventionSupportDevices.sanctified(player, row.experience(), powdered, 1); // BIG8P2 invention: auto-sanctifier
        if (!row.ash) Native950PrayerEquipment.buried(player, itemId, 1); // SKILLS11 prayer: bone necklaces
        player.getPackets().sendGameMessage("You " + row.option().toLowerCase(Locale.ROOT) + " the "
                + definition.name.toLowerCase(Locale.ROOT) + ".");
        return true;
    }

    /** Scattering one powder adds thirty minutes of tripled-and-a-half bury experience, up to an hour. */
    private static boolean scatterPowder(Player player, int slot, int itemId, int option,
                                         Native950ItemCatalog.Entry definition) {
        if (!"Scatter".equalsIgnoreCase(definition.option(option))) return false;
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId || held.getAmount() < 1 || held.getAttributes() != null
                || held.getCharges() != 0) return false;
        if (!Native950PrayerAssets.pin("sequence", 445)) return false;
        if (!Native950Skilling.exchange(player, new Item[]{new Item(itemId, 1)}, NOTHING)) return false;
        stopAndLock(player);
        player.setNextAnimation(new Animation(445));
        long remaining = Native950PrayerState.addPowder(player, POWDER_DURATION_MILLIS);
        player.getSkills().addXp(Skills.PRAYER, POWDER_SCATTER_XP);
        player.getPackets().sendGameMessage("You scatter the powder of burials. Buried bones give 350% experience for "
                + (remaining / 60000L) + " more minutes.");
        return true;
    }

    private static void stopAndLock(Player player) {
        Native950Firemaking.cancelPending(player);
        player.getActionManager().forceStop(); player.setRouteEvent(null); player.resetWalkSteps();
        player.lock(1);
    }

    // ---------------------------------------------------------------- altars

    /** Kept for the third-pass acceptance route: the three originally bound Saradomin altars. */
    private static final int[] ALTARS = {409, 2640, 24343};

    public static boolean isAltar(WorldObject object) { return Native950PrayerAltars.altar(null, object) != null; }
    public static boolean accepts(WorldObject object, int option) { return accepts(null, object, option); }
    public static boolean accepts(Player player, WorldObject object, int option) {
        return Native950PrayerAltars.isRechargeOption(player, object, option)
                || Native950PrayerAltars.isOfferOption(player, object, option)
                || Native950PrayerChapel.handles(player, object, option); // SKILLS11P2 prayer: fort chapel swap + burners
    }
    public static boolean isRechargeOption(Player player, WorldObject object, int option) {
        return Native950PrayerAltars.isRechargeOption(player, object, option);
    }
    /** The client clicks a multi-loc child id while the scene still holds the parent loc. */
    public static boolean matches(WorldObject base, int clickedId, Player player) {
        return Native950PrayerAltars.matches(base, clickedId, player)
                || Native950PrayerChapel.matches(base, clickedId, player); // SKILLS11P2 prayer: chapel burners
    }

    public static boolean acceptsItem(WorldObject object, int id) {
        Native950PrayerAltars.Altar altar = Native950PrayerAltars.altar(null, object);
        // SKILLS11P2 prayer: a player-resolved parent (the fort chapel) answers for any offering child; startAltar checks the tier.
        if ((altar == null || altar.offerOption <= 0) && !Native950PrayerAltars.anyOfferingChild(object)) return false;
        Native950PrayerRemains.Row row = Native950PrayerRemains.verified(id);
        return row != null && row.altar;
    }

    public static boolean inReach(Player player, WorldObject object) {
        return Native950Production.Recipe.ready(player) && player.getNextWalkDirection() == -1
                && Native950PrayerAltars.altar(player, object) != null
                && Native950Mining.current(object) && Native950Mining.inReach(player, object);
    }

    /** The native Prayer object still owns points and their varbit synchronization. */
    public static boolean recharge(Player player, WorldObject object) {
        if (!inReach(player, object)) return false;
        if (object.getId() == Native950WarsRetreat.ALTAR && !Native950WarsRetreat.unlocked(player, Native950WarsRetreat.UNLOCK_ALTAR)) {
            player.sendMessage("You need 200 boss kills to use the Altar of War.");
            return true;
        }
        Native950PrayerAltars.Altar altar = Native950PrayerAltars.altar(player, object);
        int maximum = Native950PrayerAltars.maximumPoints(player, altar);
        Native950AchievementAltars.prayed(player, object, player.getPrayer().getPrayerpoints() < maximum);
        boolean boosting = altar.flatPoints > 0 || altar.pointPercent > 100;
        // The Altar of War restores Summoning points as well, so full Prayer points alone must not
        // turn a drained familiar away (wiki "Altar of War").
        boolean summoning = altar.summoning && player.getSkills().getLevel(Skills.SUMMONING)
                < player.getSkills().getLevelForXp(Skills.SUMMONING);
        if (player.getPrayer().getPrayerpoints() >= maximum && !boosting && !summoning) {
            player.sendMessage("You already have full Prayer points."); return true;
        }
        player.getActionManager().forceStop();
        player.setNextFaceWorldTile(object);
        player.setNextAnimation(new Animation(645));
        Native950LeaguesGlobal.bandosRemains(player, object);
        player.lock(1);
        if (player.getPrayer().getPrayerpoints() < maximum) {
            int gained = maximum - player.getPrayer().getPrayerpoints();
            player.getPrayer().setPrayerpoints(maximum);
            player.getPrayer().refreshPrayerPoints();
            if (gained >= 50) Native950LeaguesGlobal.restored(player, gained);
        }
        if (summoning) player.getSkills().restoreSummoning();
        player.sendMessage(boosting ? "You boost your prayer points."
                : altar.summoning ? "You recharge your Prayer and Summoning points." : "You recharge your Prayer points.");
        // War's Retreat: Altar of War ability cooldown reset (500 boss kills), without zeroing adrenaline.
        if (object.getId() == Native950WarsRetreat.ALTAR) Native950WarsRetreat.altarCooldownReset(player);
        return true;
    }

    public static List<Native950ProductionMenu.Choice> choices(Player player, WorldObject object) {
        return choices(player, object, 0);
    }

    /** SKILLS11P2 prayer: kind 0 = bones and ashes, 1 = bones only ("Offer Bones"), 2 = ashes only ("Offer Ashes"). */
    public static List<Native950ProductionMenu.Choice> choices(Player player, WorldObject object, int kind) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        if (!inReach(player, object)) return choices;
        Set<Integer> seen = new LinkedHashSet<>();
        for (Item item : player.getInventory().items.getItems()) {
            if (item == null || !seen.add(item.getId()) || !acceptsItem(object, item.getId())) continue;
            Native950PrayerRemains.Row kindRow = Native950PrayerRemains.verified(item.getId());
            if (kind != 0 && (kindRow == null || kindRow.ash != (kind == 2))) continue;
            final int id = item.getId();
            Native950Production.Recipe recipe = altarRecipe(player, object, id);
            if (recipe == null) continue;
            choices.add(new Native950ProductionMenu.Choice(recipe.label, recipe, n -> startAltar(player, object, id, n)));
        }
        // Fort chapel transcript: "You do not have any bones to offer." / "You do not have any ashes to offer."
        if (choices.isEmpty()) player.sendMessage(kind == 1 ? "You do not have any bones to offer." : kind == 2
                ? "You do not have any ashes to offer." : "Bring unnoted bones or demonic ashes to offer at this altar.");
        return choices;
    }

    /** Ordinary 950 altars add 50%; the Wilderness Chaos Temple adds another 50% per achievement tier. */
    static Native950Production.Recipe altarRecipe(Player player, WorldObject object, int itemId) {
        Native950PrayerAltars.Altar altar = Native950PrayerAltars.altar(player, object);
        Native950PrayerRemains.Row row = Native950PrayerRemains.verified(itemId);
        if (altar == null || altar.offerOption <= 0 || row == null || !row.altar) return null;
        int percent = Native950PrayerAltars.offerPercent(player, altar);
        if (percent <= 0 || !Native950PrayerAssets.pin("sequence", 896)) return null;
        // SKILLS11P2 prayer: First age outfit bonus (wiki "First age outfit") on altar offerings.
        return new Native950Production.Recipe("Offer " + Native950PrayerAssets.lower(itemId), Skills.PRAYER, 1,
                row.altarExperience(percent) * Native950PrayerOutfit.multiplier(player), 896, 3, new Item[]{new Item(itemId, 1)}, NOTHING);
    }

    public static boolean startAltar(Player player, WorldObject object, int itemId, int quantity) {
        if (quantity < 1 || quantity > 10000 || !inReach(player, object) || !acceptsItem(object, itemId)) return false;
        final Native950Production.Recipe recipe = altarRecipe(player, object, itemId);
        if (recipe == null) return false;
        final WorldObject target = new WorldObject(object);
        final Native950PrayerAltars.Altar altar = Native950PrayerAltars.altar(player, object);
        player.setNextFaceWorldTile(target);
        return player.getActionManager().setAction(new Native950ProductionAction(recipe, quantity) {
            @Override protected boolean environment(Player p) { return inReach(p, target); }
            /** SKILLS11P2 prayer: a lit fort chapel burner (3/6/10%) or a modified first age tiara (2%) saves the offering. */
            @Override protected boolean complete(Player p) {
                boolean chapel = altar != null && altar.chapelTier > 0;
                boolean saved = Native950PrayerChapel.saves(p, altar) || Native950PrayerOutfit.tiaraSaves(p);
                if (!saved) {
                    if (!super.complete(p)) return false;
                    Native950AchievementAltars.offered(p, target, itemId);
                    if (chapel) p.sendMessage(Native950PrayerChapel.ACCEPTED);
                    return true;
                }
                if (recipe.refusal(p, p.getSkills().getLevel(Skills.PRAYER)) != null) return false;
                p.getSkills().addXp(Skills.PRAYER, recipe.xp);
                Native950SkillingPets.experience(p, Skills.PRAYER, recipe.xp);
                Native950AchievementAltars.offered(p, target, itemId);
                if (chapel) { p.sendMessage(Native950PrayerChapel.ACCEPTED); p.sendMessage(Native950PrayerChapel.SAVED); }
                return true;
            }
            @Override public int processWithDelay(Player p) {
                int delay = super.processWithDelay(p);
                if (delay >= 0) p.addBonesOffered();
                return delay;
            }
        });
    }

    // ---------------------------------------------------------------- cremation

    /**
     * Burning bones on a player-made fire: 250% Prayer and 200% Firemaking of the bury base.
     * Retail unlocks this with a rare ghost drop; this port unlocks it with ;;nxt cremation.
     * Ancient bones and the Colossal bone are barred from bonfires by the wiki and by the table.
     */
    public static boolean cremates(Player player, WorldObject object, int itemId) {
        if (object == null || !Native950Firemaking.isFireObject(object)) return false;
        Native950PrayerRemains.Row row = Native950PrayerRemains.verified(itemId);
        return row != null && !row.ash && !row.dungeon && row.altar && Native950PrayerState.cremationUnlocked(player);
    }

    /** Wiki success chart low 200 / high 512 over 256, so failure stops at Firemaking 19. */
    public static double cremationChance(int firemakingLevel) {
        int level = Math.max(1, Math.min(99, firemakingLevel));
        double raw = (CREMATION_LOW + (CREMATION_HIGH - CREMATION_LOW) * (level - 1) / 98.0) / 256.0;
        return raw > 1.0 ? 1.0 : raw;
    }

    public static Native950Production.Recipe cremationRecipe(int itemId) {
        Native950PrayerRemains.Row row = Native950PrayerRemains.verified(itemId);
        if (row == null || row.ash || !Native950PrayerAssets.pin("sequence", 827)) return null;
        // Prayer experience is committed by the recipe; the Firemaking half is added per completion.
        return new Native950Production.Recipe("Cremate " + Native950PrayerAssets.lower(itemId), Skills.PRAYER, 1,
                row.experience() * CREMATION_PRAYER, 827, CREMATION_TICKS,
                new Item[]{new Item(itemId, 1)}, NOTHING);
    }

    public static boolean startCremation(Player player, WorldObject object, int itemId, int quantity) {
        if (quantity < 1 || quantity > 10000 || !cremates(player, object, itemId)
                || !Native950Production.Recipe.ready(player)) return false;
        final Native950PrayerRemains.Row row = Native950PrayerRemains.verified(itemId);
        final Native950Production.Recipe recipe = cremationRecipe(itemId);
        if (recipe == null) return false;
        final WorldObject target = new WorldObject(object);
        player.setNextFaceWorldTile(target);
        return player.getActionManager().setAction(new Native950ProductionAction(recipe, quantity) {
            @Override protected boolean environment(Player p) {
                return Native950Mining.current(target) && Native950Mining.inReach(p, target)
                        && Native950Firemaking.isFireObject(target);
            }
            @Override public int processWithDelay(Player p) {
                // A failed attempt burns the hand, keeps the bone and grants nothing.
                if (Math.random() >= cremationChance(p.getSkills().getLevel(Skills.FIREMAKING))) {
                    p.setNextAnimation(new Animation(827));
                    p.sendMessage("You burn your hand trying to tend to the fire.");
                    return CREMATION_TICKS;
                }
                int delay = super.processWithDelay(p);
                if (delay >= 0) {
                    p.getSkills().addXp(Skills.FIREMAKING, row.experience() * CREMATION_FIREMAKING);
                    p.addBonesOffered();
                }
                return delay;
            }
        });
    }

    // ---------------------------------------------------------------- verification

    public static void verifyCacheBindings() {
        Native950PrayerAssets.verify();
        Native950PrayerRemains.verifyCacheBindings();
        Native950PrayerAltars.verifyCacheBindings();
        Native950Ectofuntus.verifyCacheBindings();
        // The three third-pass altars keep their own original pin file and behaviour.
        for (int id : ALTARS) if (!pin("object." + id, file(16, id >>> 8, id & 255)))
            throw new IllegalStateException("Changed950 Prayer altar " + id);
        if (!sequence(827) || !sequence(445) || !sequence(896) || !sequence(645))
            throw new IllegalStateException("Changed950 Prayer animation");
    }

    private static boolean sequence(int id) { return pin("sequence." + id, file(20, id >>> 7, id & 127)); }
    private static byte[] file(int index, int group, int file) { return Cache.STORE.getIndexes()[index].getFile(group, file); }
    private static boolean pin(String key, byte[] bytes) {
        if (bytes == null) return false;
        try {
            StringBuilder actual = new StringBuilder();
            for (byte value : MessageDigest.getInstance("SHA-256").digest(bytes)) actual.append(String.format("%02x", value & 255));
            return actual.toString().equals(PINS.getProperty(key));
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
    private static Properties loadPins() {
        Properties result = new Properties();
        try (InputStream input = Native950Prayer.class.getResourceAsStream("/native950/prayer-assets-950.properties")) {
            if (input == null) throw new IllegalStateException("Missing native950 prayer assets");
            result.load(input);
        } catch (java.io.IOException error) { throw new IllegalStateException("Cannot load native950 prayer assets", error); }
        if (!"1".equals(result.getProperty("format")) || !"950".equals(result.getProperty("revision")))
            throw new IllegalStateException("Unexpected native950 prayer asset format");
        return result;
    }
}
