package com.rs.game.player.content;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.TimeUnit;

import com.google.common.collect.ImmutableBiMap;
import com.rs.Settings;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.Hit;
import com.rs.game.Hit.HitLook;
import com.rs.game.activites.clanwars.FfaZone;
import com.rs.game.activites.dnd.eviltree.EvilTree;
import com.rs.game.activites.dungeon_architect.DungeonArchitectController;
import com.rs.game.item.Item;
import com.rs.game.npc.familiar.Familiar;
import com.rs.game.player.BuffDebuffTimersManager.Timer;
import com.rs.game.player.FarmingManager;
import com.rs.game.player.PerkManager.DonationPerk;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950PotionBuffs;
import com.rs.game.player.client.Native950PotionEffects;
import com.rs.game.player.actions.herblore.Herblore;
import com.rs.game.player.actions.invention.InventionConstants.Perks;
import com.rs.game.player.actions.invention.InventionData.Perk;
import com.rs.game.player.content.petperks.PetPerk;
import com.rs.game.player.content.petperks.PetPerkUtils;
import com.rs.game.player.controllers.CrucibleController;
import com.rs.game.player.controllers.DungeonController;
import com.rs.game.player.controllers.Dungeoneering;
import com.rs.game.player.controllers.Wilderness;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.utils.Colors;
import com.rs.utils.InputIntegerEvent;
import com.rs.utils.Logger;
import com.rs.utils.Utils;

public final class Pots {

    public static final int VIAL = 229;
    public static final int POTION_FLASK = 23191;

    /** Apply an already-paid dose from a housing cauldron; the caller owns custody and canDrink gates. */
    public static void applyStoredDose(Player player, Pot pot) {
        pot.effect.extra(player);
        for (int skillId : pot.effect.affectedSkills)
            player.getSkills().set(skillId, pot.effect.getAffectedSkill(player, skillId,
                    player.getSkills().getLevel(skillId), player.getSkills().getLevelForXp(skillId)));
    }

    public static Pot getPot(int id) {
        for (Pot pot : Pot.values())
            for (int potionId : pot.id) {
                if (id == potionId)
                    return pot;
            }
        return null;
    }

    public static int getDoses(Pot pot, Item item) {
        for (int i = pot.id.length - 1; i >= 0; i--) {
            if (pot.id[i] == item.getId())
                return pot.id.length - i;
        }
        return 0;
    }

    public static boolean sameType(Pot pot, Pot pot2) {
        return pot != null && pot2 != null && pot.getEffect() == pot2.getEffect();
    }

    public static void main(String[] args) throws Exception {
        Cache.init();
        for (Pot pot : Pot.values()) {
            if (pot.isFlask() && pot.toPotion() == null)
                Logger.getGlobal().info("has flask null ->" + pot.name());
        }
    }

    public static boolean emptyPot(Player player, Item item, int slot) {
        Pot pot = getPot(item.getId());
        if (item.getId() != 17492) {
            if (pot == null || pot.isFlask())
                return false;
        }
        if (player.getControlerManager().getControler() instanceof DungeonController)
            item.setId(17490);
        else
            item.setId(VIAL);
        player.getInventory().refresh(slot);
        player.sendMessage("You empty the vial.", true);
        return true;
    }

    public static boolean pot(Player player, Item item, int slot) {
        Pot pot = getPot(item.getId());
        if (pot == null)
            return false;
        if (player.getPotDelay() > Utils.currentTimeMillis())
            return true;
        if (!player.getControlerManager().canPot(pot))
            return true;
        if (!pot.effect.canDrink(player))
            return true;
        player.addPotDelay(Native950PotionEffects.DRINK_DELAY_MILLIS);
        pot.effect.extra(player);
        int dosesLeft = getDoses(pot, item) - 1;
        // Retail returns the empty vial when the last dose is drunk: the RS3 wiki's Vial page
        // says a player can "drink all the doses of the potion to obtain an empty vial".
        // This server destroyed it instead (the "smash the vial" message below), which is an
        // inherited non-retail deviation of the same kind the fourth pass corrected in Cooking
        // and Mining. Only the vial-returning potion case is changed here; flasks and every
        // other container keep their existing behaviour, which is not wiki-verified.
        if (dosesLeft == 0 && pot.isPotion()) {
            player.getInventory().getItems().set(slot, new Item(VIAL, 1));
            player.getInventory().refresh(slot);
        }
        else if (dosesLeft == 0)
            player.getInventory().deleteItem(slot, item);
        else {
            player.getInventory().getItems().set(slot, new Item(dosesLeft > 0 ? pot.getIdForDoses(dosesLeft) : pot.isPotion() ? VIAL : getReplacedId(pot), 1));
            player.getInventory().refresh(slot);
        }
        for (int skillId : pot.effect.affectedSkills)
            player.getSkills().set(skillId, pot.effect.getAffectedSkill(player, skillId, player.getSkills().getLevel(skillId), player.getSkills().getLevelForXp(skillId)));
        if (!player.isCantDoDefenceEmote())
            player.setNextAnimationForce(new Animation(player.isShadow() ? 28499 : player.isUnderCombat() ? 18003 : 18000));
        player.getPackets().sendSound(4580, 0, 1);
        if (pot.isFlask() || pot.isPotion()) {
            player.sendMessage(pot.effect.drinkMessage != null ? pot.effect.drinkMessage : "You drink some of your " + item.getDefinitions().getName().toLowerCase().replace(" (1)", "").replace(" (2)", "").replace(" (3)", "").replace(" (4)", "").replace(" (5)", "").replace(" (6)", "") + ".", true);
            player.sendMessage(dosesLeft == 0 ? (pot.isPotion() ? "You finish the last of your potion and are left with an empty vial." : "You finish the last of your potion and smash the " + (pot.isFlask() ? "flask" : "vial") + " on the ground.") : "You have " + dosesLeft + " dose" + (dosesLeft > 1 ? "s" : "") + " remaining.", true);
        }
        return true;
    }

    @SuppressWarnings("incomplete-switch")
    private static int getReplacedId(Pot pot) {
        switch (pot) {
            case JUG:
                return 1935;
            case BEER:
                return 1919;
        }
        return 0;
    }

    public static void resetBuffs(Player player) {
        player.setOverloadDelay(0);
        player.setSupremeOverloadDelay(0);
        player.setPrayerRenewalDelay(0);
        player.setPolDelay(0);
        player.setLastBonfire(0);
        // Was getLevel(Skills.HITPOINTS * 10): skill index 30 on a 29-stat model. Skills.getLevel
        // answers 1 for any index outside 0..SKILL_COUNT-1 rather than throwing, so resetBuffs
        // silently set the player to ONE life point. The intent is the maximum life points.
        player.setHitpoints(player.getMaxHitpoints());
        player.getEquipment().refreshConfigs(false);
        player.refreshHitPoints();
        player.setAggressiveDelay(0);
        player.setWeakWeaponPoison(Utils.currentTimeMillis());
        player.setMediumWeaponPoison(Utils.currentTimeMillis());
        player.setStrongWeaponPoison(Utils.currentTimeMillis());
        player.getBuffDebuffTimersManager().removeTimer(Timer.OVERLOADED);
        player.getBuffDebuffTimersManager().removeTimer(Timer.SUPREME_OVERLOAD_POTION_ACTIVE);
        player.getBuffDebuffTimersManager().removeTimer(Timer.AGGRESSION_POTION_ACTIVE);
        player.getBuffDebuffTimersManager().removeTimer(Timer.PRAYER_RENEW_ACTIVE);
        player.getBuffDebuffTimersManager().removeTimer(Timer.BONFIRE_BOOST_ACTIVE);
    }

    /** Expiry of any overload tier: boosts removed, no healing (the 500-point heal was pre-EoC). */
    public static void resetOverLoadEffect(Player player) {
        Native950PotionEffects.endOverload(player);
        player.getBuffDebuffTimersManager().removeTimer(Timer.OVERLOADED);
        player.getPackets().sendGameMessage(Native950PotionEffects.OVERLOAD_EXPIRED);
    }

    /** Legacy supreme-overload field; native supreme doses run on the tiered overload timer instead. */
    public static void resetSupremeOverLoadEffect(Player player) {
        Native950PotionEffects.endOverload(player);
        player.setSupremeOverloadDelay(0);
        player.getBuffDebuffTimersManager().removeTimer(Timer.SUPREME_OVERLOAD_POTION_ACTIVE);
        player.getPackets().sendGameMessage(Native950PotionEffects.OVERLOAD_EXPIRED);
    }

    public static void applySupremeOverLoadEffect(Player player) {
        applyOverLoadEffect(player);
    }

    /**
     * The 15-second overload reapplication: 15% + 3, 16% + 4 or 17% + 5 of the base level on Attack,
     * Strength, Defence, Ranged, Magic and Necromancy (wiki: Overload, Supreme overload, Elder overload).
     * Legacy 910 restricted areas keep their reduction to super-potion strength (12% + 2).
     */
    public static void applyOverLoadEffect(Player player) {
        if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
            for (int skill : Native950PotionEffects.OVERLOAD_SKILLS)
                player.getSkills().set(skill, Native950PotionEffects.boost(player.getSkills().getLevel(skill), player.getSkills().getLevelForXp(skill), 12, 2));
            return;
        }
        Native950PotionEffects.applyOverload(player);
    }

    public enum Pot {

        ATTACK_POTION(new int[]{2428, 121, 123, 125}, Effects.ATTACK_POTION),

        STRENGTH_POTION(new int[]{113, 115, 117, 119}, Effects.STRENGTH_POTION),

        DEFENCE_POTION(new int[]{2432, 133, 135, 137}, Effects.DEFENCE_POTION),

        RANGING_POTION(new int[]{27504, 27506, 27508, 27510}, Effects.RANGE_POTION),

        MAGIC_POTION(new int[]{27512, 27514, 27516, 27518}, Effects.MAGIC_POTION),

        MAGIC_FLASK(new int[]{27532, 27534, 27536, 27538, 27540, 27542}, Effects.MAGIC_POTION),

        SUPER_MAGIC_POTION(new int[]{3040, 3042, 3044, 3046}, Effects.SUPER_MAGIC_POTION),

        SUPER_MAGIC_FLASK(new int[]{23423, 23425, 23427, 23429, 23431, 23433}, Effects.SUPER_MAGIC_POTION),

        ANTIPOISON_POTION(new int[]{2446, 175, 177, 179}, Effects.ANTIPOISON),

        SUPER_ANTIPOISON_POTION(new int[]{2448, 181, 183, 185}, Effects.SUPER_ANTIPOISON),

        ANTIPOISON_PLUS(new int[]{5943, 5945, 5947, 5949}, Effects.ANTIPOISON_PLUS),

        ANTIPOISON_PLUS_FLASK(new int[]{23579, 23581, 23583, 23585, 23587, 23589}, Effects.ANTIPOISON_PLUS),

        ANTIPOISON_PLUS_PLUS(new int[]{5952, 5954, 5956, 5958}, Effects.ANTIPOISON_PLUS_PLUS),

        ANTIPOISON_PLUS_PLUS_FLASK(new int[]{23591, 23593, 23595, 23597, 23599, 23601}, Effects.ANTIPOISON_PLUS_PLUS),

        PRAYER_POTION(new int[]{2434, 139, 141, 143}, Effects.PRAYER_POTION),

        SUPER_ATT_POTION(new int[]{2436, 145, 147, 149}, Effects.SUPER_ATT_POTION),

        SUPER_STR_POTION(new int[]{2440, 157, 159, 161}, Effects.SUPER_STR_POTION),

        SUPER_DEF_POTION(new int[]{2442, 163, 165, 167}, Effects.SUPER_DEF_POTION),

        ENERGY_POTION(new int[]{3008, 3010, 3012, 3014}, Effects.ENERGY_POTION),

        SUPER_ENERGY(new int[]{3016, 3018, 3020, 3022}, Effects.SUPER_ENERGY),

        EXTREME_ATT_POTION(new int[]{15308, 15309, 15310, 15311}, Effects.EXTREME_ATT_POTION),

        EXTREME_STR_POTION(new int[]{15312, 15313, 15314, 15315}, Effects.EXTREME_STR_POTION),

        EXTREME_DEF_POTION(new int[]{15316, 15317, 15318, 15319}, Effects.EXTREME_DEF_POTION),

        EXTREME_MAGE_POTION(new int[]{15320, 15321, 15322, 15323}, Effects.EXTREME_MAG_POTION),

        EXTREME_RANGE_POTION(new int[]{15324, 15325, 15326, 15327}, Effects.EXTREME_RAN_POTION),

        SUPER_RESTORE_POTION(new int[]{3024, 3026, 3028, 3030}, Effects.SUPER_RESTORE),

        SARADOMIN_BREW(new int[]{6685, 6687, 6689, 6691}, Effects.SARADOMIN_BREW),

        SUPER_SARADOMIN_BREW(new int[]{28191, 28193, 28195, 28197}, Effects.SUPER_SARADOMIN_BREW),

        SUPER_SARADOMIN_BREW_FLASK(new int[]{28227, 28229, 28231, 28233, 28235, 28237}, Effects.SUPER_SARADOMIN_BREW),

        ZAMORAK_BREW(new int[]{2450, 189, 191, 193}, Effects.ZAMORAK_BREW),

        SUPER_ZAMORAK_BREW(new int[]{28199, 28201, 28203, 28205}, Effects.SUPER_ZAMORAK_BREW),

        SUPER_ZAMORAK_BREW_FLASK(new int[]{28215, 28217, 28219, 28221, 28223, 28225}, Effects.SUPER_ZAMORAK_BREW),

        RECOVER_SPECIAL(new int[]{15300, 15301, 15302, 15303}, Effects.RECOVER_SPECIAL),

        SUPER_PRAYER(new int[]{15328, 15329, 15330, 15331}, Effects.SUPER_PRAYER),

        OVERLOAD(new int[]{15332, 15333, 15334, 15335}, Effects.OVERLOAD),

        ANTIFIRE_POTION(new int[]{2452, 2454, 2456, 2458}, Effects.ANTI_FIRE),

        SUPER_ANTIFIRE(new int[]{15304, 15305, 15306, 15307}, Effects.SUPER_ANTI_FIRE),

        SUMMONING_POTION(new int[]{12140, 12142, 12144, 12146}, Effects.SUMMONING_POT),

        SUMMONING_FLASK(new int[]{23621, 23623, 23625, 23627, 23629, 23631}, Effects.SUMMONING_POT),

        SANFEW_SERUM(new int[]{10925, 10927, 10929, 10931}, Effects.SANFEW_SERUM),

        PRAYER_RENEWAL(new int[]{21630, 21632, 21634, 21636}, Effects.PRAYER_RENEWAL),

        PRAYER_RENEWAL_FLASK(new int[]{23609, 23611, 23613, 23615, 23617, 23619}, Effects.PRAYER_RENEWAL),

        ATTACK_FLASK(new int[]{23195, 23197, 23199, 23201, 23203, 23205}, Effects.ATTACK_POTION),

        STRENGTH_FLASK(new int[]{23207, 23209, 23211, 23213, 23215, 23217}, Effects.STRENGTH_POTION),

        RESTORE_POTION(new int[]{2430, 127, 129, 131}, Effects.RESTORE_POTION),

        RESTORE_FLASK(new int[]{23219, 23221, 23223, 23225, 23227, 23229}, Effects.RESTORE_POTION),

        DEFENCE_FLASK(new int[]{23231, 23233, 23235, 23237, 23239, 23241}, Effects.DEFENCE_POTION),

        PRAYER_FLASK(new int[]{23243, 23245, 23247, 23249, 23251, 23253}, Effects.PRAYER_POTION),

        SUPER_ATT_FLASK(new int[]{23255, 23257, 23259, 23261, 23263, 23265}, Effects.SUPER_ATT_POTION),

        FISHING_POTION(new int[]{2438, 151, 153, 155}, Effects.FISHING_POTION),

        FISHING_FLASK(new int[]{23267, 23269, 23271, 23273, 23275, 23277}, Effects.FISHING_POTION),

        SUPER_STR_FLASK(new int[]{23279, 23281, 23283, 23285, 23287, 23289}, Effects.SUPER_STR_POTION),

        SUPER_DEF_FLASK(new int[]{23291, 23293, 23295, 23297, 23299, 23301}, Effects.SUPER_DEF_POTION),

        RANGING_FLASK(new int[]{27520, 27522, 27524, 27526, 27528, 27530}, Effects.RANGE_POTION),

        SUPER_RANGING_FLASK(new int[]{23303, 23305, 23307, 23309, 23311, 23313}, Effects.SUPER_RANGE_POTION),

        SUPER_RANGING_POTION(new int[]{2444, 169, 171, 173}, Effects.SUPER_RANGE_POTION),

        COMBAT_POTION(new int[]{9739, 9741, 9743, 9745,}, Effects.COMBAT_POTION),

        COMBAT_FLASK(new int[]{23447, 23449, 23451, 23453, 23455, 23457}, Effects.COMBAT_POTION),

        ANTIPOISON_FLASK(new int[]{23315, 23317, 23319, 23321, 23323, 23325}, Effects.ANTIPOISON),

        SUPER_ANTIPOISON_FLASK(new int[]{23327, 23329, 23331, 23333, 23335, 23337}, Effects.SUPER_ANTIPOISON),

        SUPER_ANTIFIRE_FLASK(new int[]{23489, 23490, 23491, 23492, 23493, 23494}, Effects.SUPER_ANTI_FIRE),

        SARADOMIN_BREW_FLASK(new int[]{23351, 23353, 23355, 23357, 23359, 23361}, Effects.SARADOMIN_BREW),

        ZAMORAK_BREW_FLASK(new int[]{23339, 23341, 23343, 23345, 23347, 23349}, Effects.ZAMORAK_BREW),

        ANTIFIRE_FLASK(new int[]{23363, 23365, 23367, 23369, 23371, 23373}, Effects.ANTI_FIRE),

        ENERGY_FLASK(new int[]{23375, 23377, 23379, 23381, 23383, 23385}, Effects.ENERGY_POTION),

        SUPER_ENERGY_FLASK(new int[]{23387, 23389, 23391, 23393, 23395, 23397}, Effects.SUPER_ENERGY),

        AGILITY_POTION(new int[]{3032, 3034, 3036, 3038}, Effects.AGILITY_POTION),

        AGILITY_FLASK(new int[]{23411, 23413, 23415, 23417, 23419, 23421}, Effects.AGILITY_POTION),

        SUPER_RESTORE_FLASK(new int[]{23399, 23401, 23403, 23405, 23407, 23409}, Effects.SUPER_RESTORE),

        RECOVER_SPECIAL_FLASK(new int[]{23483, 23484, 23485, 23486, 23487, 23488}, Effects.RECOVER_SPECIAL),

        EXTREME_ATT_FLASK(new int[]{23495, 23496, 23497, 23498, 23499, 23500}, Effects.EXTREME_ATT_POTION),

        EXTREME_STR_FLASK(new int[]{23501, 23502, 23503, 23504, 23505, 23506}, Effects.EXTREME_STR_POTION),

        EXTREME_DEF_FLASK(new int[]{23507, 23508, 23509, 23510, 23511, 23512}, Effects.EXTREME_DEF_POTION),

        EXTREME_MAGE_FLASK(new int[]{23513, 23514, 23515, 23516, 23517, 23518}, Effects.EXTREME_MAG_POTION),

        EXTREME_RANGE_FLASK(new int[]{23519, 23520, 23521, 23522, 23523, 23524}, Effects.EXTREME_RAN_POTION),

        SUPER_PRAYER_FLASK(new int[]{23525, 23526, 23527, 23528, 23529, 23530}, Effects.SUPER_PRAYER),

        OVERLOAD_FLASK(new int[]{23531, 23532, 23533, 23534, 23535, 23536}, Effects.OVERLOAD),

        GRAND_STRENGTH(new int[]{32958, 32956, 32954, 32952, 32950, 32948}, Effects.GRAND_STRENGTH),

        GRAND_RANGING(new int[]{32970, 32968, 32966, 32964, 32962, 32960}, Effects.GRAND_RANGING),

        GRAND_MAGIC(new int[]{32982, 32980, 32978, 32976, 32974, 32972}, Effects.GRAND_MAGE),

        GRAND_ATTACK(new int[]{32994, 32992, 32990, 32988, 32986, 32984}, Effects.GRAND_ATTACK),

        GRAND_DEFENCE(new int[]{33006, 33004, 33002, 33000, 32998, 32996}, Effects.GRAND_DEFENCE),

        SUPER_MELEE(new int[]{33018, 33016, 33014, 33012, 33010, 33008}, Effects.SUPER_MELEE),

        SUPER_WARMASTER(new int[]{33030, 33028, 33026, 33024, 33022, 33020}, Effects.SUPER_WARMASTER),

        SUPER_PRAYER_RENEWAL(new int[]{33186, 33184, 33182, 33180, 33178, 33176}, Effects.SUPER_PRAYER_RENEWAL),

        EXTREME_BRAWLER(new int[]{33066, 33064, 33062, 33060, 33058, 33056}, Effects.EXTREME_BRAWLER),

        EXTREME_BATTLEMAGE(new int[]{33078, 33076, 33074, 33072, 33070, 33068}, Effects.EXTREME_BATTLEMAGE),

        EXTREME_SHARPSHOOTER(new int[]{33090, 33088, 33086, 33084, 33082, 33080}, Effects.EXTREME_SHARPSHOOTER),

        EXTREME_WARMASTER(new int[]{33102, 33100, 33098, 33096, 33094, 33092}, Effects.EXTREME_WARMASTER),

        WYRMFIRE(new int[]{33054, 33052, 33050, 33048, 33046, 33044}, Effects.WYRMFIRE),

        SUPREME_ATTACK(new int[]{33126, 33124, 33122, 33120, 33118, 33116}, Effects.SUPREME_ATTACK),

        SUPREME_DEFENCE(new int[]{33138, 33136, 33134, 33132, 33130, 33128}, Effects.SUPREME_DEFENCE),

        SUPREME_MAGIC(new int[]{33150, 33148, 33146, 33144, 33142, 33140}, Effects.SUPREME_MAGIC),

        SUPREME_RANGING(new int[]{33162, 33160, 33158, 33156, 33154, 33152}, Effects.SUPREME_RANGING),

        SUPREME_STRENGTH(new int[]{33114, 33112, 33110, 33108, 33106, 33104}, Effects.SUPREME_STRENGTH),

        BRIGHTFIRE(new int[]{33174, 33172, 33170, 33168, 33166, 33164}, Effects.BRIGHTFIRE),

        REPLENISHMENT(new int[]{33042, 33040, 33038, 33036, 33034, 33032}, Effects.REPLENISHMENT),

        HOLY_OVERLOAD(new int[]{33246, 33244, 33242, 33240, 33238, 33236}, Effects.HOLY_OVERLOAD),

        SEARING_OVERLOAD(new int[]{33258, 33256, 33254, 33252, 33250, 33248}, Effects.SEARING_OVERLOAD),

        OVERLOAD_SALVE(new int[]{33198, 33196, 33194, 33192, 33190, 33188}, Effects.OVERLOAD_SALVE),

        SUPREME_OVERLOAD(new int[]{33210, 33208, 33206, 33204, 33202, 33200}, Effects.SUPREME_OVERLOAD),

        SUPREME_OVERLOAD_SALVE(new int[]{33222, 33220, 33218, 33216, 33214, 33212}, Effects.SUPREME_OVERLOAD_SALVE),

        AGGRESSION_POTION(new int[]{37971, 37969, 37967, 37965}, Effects.AGGRESSION_POTION),

        AGGRESSION_FLASK(new int[]{37939, 37937, 37935, 37933, 37931, 37929}, Effects.AGGRESSION_POTION),

        BEER(new int[]{1917, 1919}, Effects.BEER),

        JUG(new int[]{1993, 1935}, Effects.WINE),

        DUNGEONEERING_WEAK_NECROMANCY(new int[]{61359,17490},Effects.NECROMANCY_POTION),
        DUNGEONEERING_NECROMANCY(new int[]{61361,17490},Effects.SUPER_NECROMANCY),
        DUNGEONEERING_STRONG_NECROMANCY(new int[]{61363,17490},Effects.EXTREME_NECROMANCY),
        DUNGEONEERING_OVERLOAD(new int[]{61365,17490},Effects.OVERLOAD),
        DUNGEONEERING_WEAK_MAGIC_POTION(new int[]{17556, 17490}, Effects.DUNGEONEERING_WEAK_MAGIC_POTION),

        DUNGEONEERING_WEAK_RANGED_POTION(new int[]{17558, 17490}, Effects.DUNGEONEERING_WEAK_RANGED_POTION),

        DUNGEONEERING_WEAK_MELEE_POTION(new int[]{17560, 17490}, Effects.DUNGEONEERING_WEAK_MELEE_POTION),

        DUNGEONEERING_WEAK_DEFENCE_POTION(new int[]{17562, 17490}, Effects.DUNGEONEERING_WEAK_DEFENCE_POTION),

        DUNGEONEERING_WEAK_STAT_RESTORE_POTION(new int[]{17564, 17490}, Effects.DUNGEONEERING_STAT_RESTORE_POTION),

        DUNGEONEERING_WEAK_CURE_POTION(new int[]{17568, 17490}, Effects.DUNGEONEERING_WEAK_CURE),

        DUNGEONEERING_WEAK_REJUVENATION_POTION(new int[]{17570, 17490}, Effects.DUNGEONEERING_WEAK_REJUVENATION_POTION),

        DUNGEONEERING_WEAK_POISON(new int[]{17572, 17490}, Effects.WEAK_WEAPON_POISON),

        DUNGEONEERING_WEAK_GATHERERS_POTION(new int[]{17574, 17490}, Effects.WEAK_GATHERERS_POTION),

        DUNGEONEERING_WEAK_ARTISANS_POTION(new int[]{17576, 17490}, Effects.WEAK_ARTISANS_POTION),

        DUNGEONEERING_WEAK_NATURALISTS_POTION(new int[]{17578, 17490}, Effects.WEAK_NATURALISTS_POTION),

        DUNGEONEERING_WEAK_SURVIVALISTS_POTION(new int[]{17580, 17490}, Effects.WEAK_SURVIVALISTS_POTION),

        DUNGEONEERING_MAGIC_POTION(new int[]{17582, 17490}, Effects.DUNGEONEERING_MAGIC_POTION),

        DUNGEONEERING_RANGED_POTION(new int[]{17584, 17490}, Effects.DUNGEONEERING_RANGED_POTION),

        DUNGEONEERING_MELEE_POTION(new int[]{17586, 17490}, Effects.DUNGEONEERING_MELEE_POTION),

        DUNGEONEERING_DEFENCE_POTION(new int[]{17588, 17490}, Effects.DUNGEONEERING_DEFENCE_POTION),

        DUNGEONEERING_STAT_RESTORE_POTION(new int[]{17590, 17490}, Effects.DUNGEONEERING_STAT_RESTORE_POTION),

        DUNGEONEERING_CURE_POTION(new int[]{17592, 17490}, Effects.DUNGEONEERING_CURE),

        DUNGEONEERING_REJUVENATION_POTION(new int[]{17594, 17490}, Effects.DUNGEONEERING_REJUVENATION_POTION),

        DUNGEONEERING_POISON(new int[]{17596, 17572, 17490}, Effects.WEAPON_POISON),

        DUNGEONEERING_GATHERERS_POTION(new int[]{17598, 17490}, Effects.GATHERERS_POTION),

        DUNGEONEERING_ARTISANS_POTION(new int[]{17600, 17490}, Effects.ARTISANS_POTION),

        DUNGEONEERING_NATURALISTS_POTION(new int[]{17602, 17490}, Effects.NATURALISTS_POTION),

        DUNGEONEERING_SURVIVALISTS_POTION(new int[]{17604, 17490}, Effects.SURVIVALISTS_POTION),

        DUNGEONEERING_STRONG_MAGIC_POTION(new int[]{17606, 17490}, Effects.STRONG_DUNGEONEERING_MAGIC_POTION),

        DUNGEONEERING_STRONG_RANGED_POTION(new int[]{17608, 17490}, Effects.STRONG_DUNGEONEERING_RANGED_POTION),

        DUNGEONEERING_STRONG_MELEE_POTION(new int[]{17610, 17490}, Effects.STRONG_DUNGEONEERING_MELEE_POTION),

        DUNGEONEERING_STRONG_DEFENCE_POTION(new int[]{17612, 17490}, Effects.STRONG_DUNGEONEERING_DEFENCE_POTION),

        DUNGEONEERING_STRONG_STAT_RESTORE_POTION(new int[]{17614, 17490}, Effects.STRONG_DUNGEONEERING_STAT_RESTORE_POTION),

        DUNGEONEERING_STRONG_CURE_POTION(new int[]{17616, 17490}, Effects.STRONG_DUNGEONEERING_CURE),

        DUNGEONEERING_STRONG_REJUVENATION_POTION(new int[]{17618, 17490}, Effects.STRONG_DUNGEONEERING_REJUVENATION_POTION),

        DUNGEONEERING_STRONG_POISON(new int[]{17620, 17596, 17572, 17490}, Effects.STRONG_WEAPON_POISON),

        DUNGEONEERING_STRONG_GATHERERS_POTION(new int[]{17622, 17490}, Effects.STRONG_GATHERERS_POTION),

        DUNGEONEERING_STRONG_ARTISANS_POTION(new int[]{17624, 17490}, Effects.STRONG_ARTISANS_POTION),

        DUNGEONEERING_STRONG_NATURALISTS_POTION(new int[]{17626, 17490}, Effects.STRONG_NATURALISTS_POTION),
        PERFECT_WOODCUTTING_JUJU(new int[]{32759, 32757, 32755, 32753, Herblore.EMPTY_JUJU_VIAL}, Effects.PERFECT_WOODCUTTING_JUJU),
        PERFECT_FARMING_JUJU(new int[]{32767, 32765, 32763, 32761, Herblore.EMPTY_JUJU_VIAL}, Effects.PERFECT_FARMING_JUJU),
        PERFECT_MINING_JUJU(new int[]{32775, 32773, 32771, 32769, Herblore.EMPTY_JUJU_VIAL}, Effects.PERFECT_MINING_JUJU),
        PERFECT_SMITHING_JUJU(new int[]{32783, 32781, 32779, 32777, Herblore.EMPTY_JUJU_VIAL}, Effects.PERFECT_SMITHING_JUJU),
        PERFECT_AGILITY_JUJU(new int[]{32791, 32789, 32787, 32785, Herblore.EMPTY_JUJU_VIAL}, Effects.PERFECT_AGILITY_JUJU),
        PERFECT_PRAYER_JUJU(new int[]{32799, 32797, 32795, 32793, Herblore.EMPTY_JUJU_VIAL}, Effects.PERFECT_PRAYER_JUJU),
        PERFECT_HERBLORE_JUJU(new int[]{32807, 32805, 32803, 32801, Herblore.EMPTY_JUJU_VIAL}, Effects.PERFECT_HERBLORE_JUJU),
        PERFECT_DUNGEONEERING_JUJU(new int[]{32815, 32813, 32811, 32809, Herblore.EMPTY_JUJU_VIAL}, Effects.PERFECT_DUNGEONEERING_JUJU),
        PERFECT_FISHING_JUJU(new int[]{35741, 35739, 35737, 35735, Herblore.EMPTY_JUJU_VIAL}, Effects.PERFECT_FISHING_JUJU),
        HUNTER_JUJU(new int[]{20023, 20024, 20025, 20026, Herblore.EMPTY_JUJU_VIAL}, Effects.HUNTER_JUJU),
        SCENTLESS_JUJU(new int[]{20027, 20028, 20029, 20030, Herblore.EMPTY_JUJU_VIAL}, Effects.SCENTLESS_JUJU),
        FARMING_JUJU(new int[]{20011, 20012, 20013, 20014, Herblore.EMPTY_JUJU_VIAL}, Effects.FARMING_JUJU),
        COOKING_JUJU(new int[]{20007, 20008, 20009, 20010, Herblore.EMPTY_JUJU_VIAL}, Effects.COOKING_JUJU),
        FISHING_JUJU(new int[]{20019, 20020, 20021, 20022, Herblore.EMPTY_JUJU_VIAL}, Effects.FISHING_JUJU),
        WOODCUTTING_JUJU(new int[]{20015, 20016, 20017, 20018, Herblore.EMPTY_JUJU_VIAL}, Effects.WOODCUTTING_JUJU),
        MINING_JUJU(new int[]{20003, 20004, 20005, 20006, Herblore.EMPTY_JUJU_VIAL}, Effects.MINING_JUJU),
        SARADOMINS_BLESSING_JUJU(new int[]{20031, 20032, 20033, 20034, Herblore.EMPTY_JUJU_VIAL}, Effects.SARADOMINS_BLESSING_JUJU),
        GUTHIXS_GIFT_JUJU(new int[]{20035, 20036, 20037, 20038, Herblore.EMPTY_JUJU_VIAL}, Effects.GUTHIXS_GIFT_JUJU),
        ZAMORAKS_FAVOUR_JUJU(new int[]{20039, 20040, 20041, 20042, Herblore.EMPTY_JUJU_VIAL}, Effects.ZAMORAKS_FAVOUR_JUJU),
        // Actual paired-cache six-dose juju and perfect juju counterparts.
        COOKING_JUJU_FLASK(new int[]{23137, 23138, 23139, 23140, 23141, 23142}, Effects.COOKING_JUJU),
        FARMING_JUJU_FLASK(new int[]{23143, 23144, 23145, 23146, 23147, 23148}, Effects.FARMING_JUJU),
        FISHING_JUJU_FLASK(new int[]{23155, 23156, 23157, 23158, 23159, 23160}, Effects.FISHING_JUJU),
        HUNTER_JUJU_FLASK(new int[]{23161, 23162, 23163, 23164, 23165, 23166}, Effects.HUNTER_JUJU),
        MINING_JUJU_FLASK(new int[]{23131, 23132, 23133, 23134, 23135, 23136}, Effects.MINING_JUJU),
        WOODCUTTING_JUJU_FLASK(new int[]{23149, 23150, 23151, 23152, 23153, 23154}, Effects.WOODCUTTING_JUJU),
        PERFECT_AGILITY_JUJU_FLASK(new int[]{32907, 32905, 32903, 32901, 32899, 32897}, Effects.PERFECT_AGILITY_JUJU),
        PERFECT_DUNGEONEERING_JUJU_FLASK(new int[]{32943, 32941, 32939, 32937, 32935, 32933}, Effects.PERFECT_DUNGEONEERING_JUJU),
        PERFECT_FARMING_JUJU_FLASK(new int[]{32871, 32869, 32867, 32865, 32863, 32861}, Effects.PERFECT_FARMING_JUJU),
        PERFECT_FISHING_JUJU_FLASK(new int[]{35754, 35752, 35750, 35748, 35746, 35744}, Effects.PERFECT_FISHING_JUJU),
        PERFECT_HERBLORE_JUJU_FLASK(new int[]{32931, 32929, 32927, 32925, 32923, 32921}, Effects.PERFECT_HERBLORE_JUJU),
        PERFECT_MINING_JUJU_FLASK(new int[]{32883, 32881, 32879, 32877, 32875, 32873}, Effects.PERFECT_MINING_JUJU),
        PERFECT_PRAYER_JUJU_FLASK(new int[]{32919, 32917, 32915, 32913, 32911, 32909}, Effects.PERFECT_PRAYER_JUJU),
        PERFECT_SMITHING_JUJU_FLASK(new int[]{32895, 32893, 32891, 32889, 32887, 32885}, Effects.PERFECT_SMITHING_JUJU),
        PERFECT_WOODCUTTING_JUJU_FLASK(new int[]{32859, 32857, 32855, 32853, 32851, 32849}, Effects.PERFECT_WOODCUTTING_JUJU),
        // Juju flasks (wiki "Scentless flask" and siblings): six doses of the juju potion in a potion flask that shatters when emptied.
        SCENTLESS_JUJU_FLASK(new int[]{23167, 23168, 23169, 23170, 23171, 23172}, Effects.SCENTLESS_JUJU),
        SARADOMINS_BLESSING_JUJU_FLASK(new int[]{23173, 23174, 23175, 23176, 23177, 23178}, Effects.SARADOMINS_BLESSING_JUJU),
        GUTHIXS_GIFT_JUJU_FLASK(new int[]{23179, 23180, 23181, 23182, 23183, 23184}, Effects.GUTHIXS_GIFT_JUJU),
        ZAMORAKS_FAVOUR_JUJU_FLASK(new int[]{23185, 23186, 23187, 23188, 23189, 23190}, Effects.ZAMORAKS_FAVOUR_JUJU),
        DUNGEONEERING_STRONG_SURVIVALISTS_POTION(new int[]{17628, 17490}, Effects.STRONG_SURVIVALISTS_POTION), NATURES_ESSENCE(new int[]{11433}, Effects.NATURES_ESSENCE), BLOOD_SERUM(new int[]{11509}, Effects.BLOOD_SERUM), SANFEW_SERUM_FLASK(new int[]{23567, 23569, 23571, 23573, 23575, 23577}, Effects.SANFEW_SERUM),
        NECROMANCY_POTION(new int[]{55308, 55310, 55312, 55314}, Effects.NECROMANCY_POTION),
        NECROMANCY_FLASK(new int[]{55263, 55265, 55267, 55269, 55271, 55273}, Effects.NECROMANCY_POTION),
        SUPER_NECROMANCY(new int[]{55316, 55318, 55320, 55322}, Effects.SUPER_NECROMANCY),
        SUPER_NECROMANCY_FLASK(new int[]{55275, 55277, 55279, 55281, 55283, 55285}, Effects.SUPER_NECROMANCY),
        EXTREME_NECROMANCY(new int[]{55324, 55326, 55328, 55330}, Effects.EXTREME_NECROMANCY),
        EXTREME_NECROMANCY_FLASK(new int[]{55287, 55289, 55291, 55293, 55295, 55297}, Effects.EXTREME_NECROMANCY),
        HUNTER_POTION(new int[]{9998, 10000, 10002, 10004}, Effects.HUNTER_POTION),
        HUNTER_FLASK(new int[]{23435, 23437, 23439, 23441, 23443, 23445}, Effects.HUNTER_POTION),
        SUPER_HUNTER(new int[]{44093, 44095, 44097, 44099}, Effects.SUPER_HUNTER),
        SUPER_HUNTER_FLASK(new int[]{43514, 43516, 43518, 43520, 43522, 43524}, Effects.SUPER_HUNTER),
        EXTREME_HUNTER(new int[]{44125, 44127, 44129, 44131}, Effects.EXTREME_HUNTER),
        EXTREME_HUNTER_FLASK(new int[]{43562, 43564, 43566, 43568, 43570, 43572}, Effects.EXTREME_HUNTER),
        CRAFTING_POTION(new int[]{14838, 14840, 14842, 14844}, Effects.CRAFTING_POTION),
        CRAFTING_FLASK(new int[]{23459, 23461, 23463, 23465, 23467, 23469}, Effects.CRAFTING_POTION),
        FLETCHING_POTION(new int[]{14846, 14848, 14850, 14852}, Effects.FLETCHING_POTION),
        FLETCHING_FLASK(new int[]{23471, 23473, 23475, 23477, 23479, 23481}, Effects.FLETCHING_POTION),
        COOKING_POTION(new int[]{48992, 48994, 48996, 48998}, Effects.COOKING_POTION),
        COOKING_FLASK(new int[]{48590, 48592, 48594, 48596, 48598, 48600}, Effects.COOKING_POTION),
        SUPER_COOKING(new int[]{49000, 49002, 49004, 49006}, Effects.SUPER_COOKING),
        SUPER_COOKING_FLASK(new int[]{48602, 48604, 48606, 48608, 48610, 48612}, Effects.SUPER_COOKING),
        MINING_POTION(new int[]{52434, 52436, 52438, 52440}, Effects.MINING_POTION),
        MINING_FLASK(new int[]{52374, 52376, 52378, 52380, 52382, 52384}, Effects.MINING_POTION),
        SUPER_MINING(new int[]{52450, 52452, 52454, 52456}, Effects.SUPER_MINING),
        SUPER_MINING_FLASK(new int[]{52398, 52400, 52402, 52404, 52406, 52408}, Effects.SUPER_MINING),
        WOODCUTTING_POTION(new int[]{52426, 52428, 52430, 52432}, Effects.WOODCUTTING_POTION),
        WOODCUTTING_FLASK(new int[]{52362, 52364, 52366, 52368, 52370, 52372}, Effects.WOODCUTTING_POTION),
        SUPER_WOODCUTTING(new int[]{52442, 52444, 52446, 52448}, Effects.SUPER_WOODCUTTING),
        SUPER_WOODCUTTING_FLASK(new int[]{52386, 52388, 52390, 52392, 52394, 52396}, Effects.SUPER_WOODCUTTING),
        SUPER_FISHING(new int[]{52418, 52420, 52422, 52424}, Effects.SUPER_FISHING),
        SUPER_FISHING_FLASK(new int[]{52350, 52352, 52354, 52356, 52358, 52360}, Effects.SUPER_FISHING),
        DIVINATION_POTION(new int[]{44045, 44047, 44049, 44051}, Effects.DIVINATION_POTION),
        DIVINATION_FLASK(new int[]{43442, 43444, 43446, 43448, 43450, 43452}, Effects.DIVINATION_POTION),
        SUPER_DIVINATION(new int[]{44069, 44071, 44073, 44075}, Effects.SUPER_DIVINATION),
        SUPER_DIVINATION_FLASK(new int[]{43478, 43480, 43482, 43484, 43486, 43488}, Effects.SUPER_DIVINATION),
        EXTREME_DIVINATION(new int[]{44101, 44103, 44105, 44107}, Effects.EXTREME_DIVINATION),
        EXTREME_DIVINATION_FLASK(new int[]{43526, 43528, 43530, 43532, 43534, 43536}, Effects.EXTREME_DIVINATION),
        INVENTION_POTION(new int[]{44061, 44063, 44065, 44067}, Effects.INVENTION_POTION),
        INVENTION_FLASK(new int[]{43466, 43468, 43470, 43472, 43474, 43476}, Effects.INVENTION_POTION),
        SUPER_INVENTION(new int[]{44085, 44087, 44089, 44091}, Effects.SUPER_INVENTION),
        SUPER_INVENTION_FLASK(new int[]{43502, 43504, 43506, 43508, 43510, 43512}, Effects.SUPER_INVENTION),
        EXTREME_INVENTION(new int[]{44117, 44119, 44121, 44123}, Effects.EXTREME_INVENTION),
        EXTREME_INVENTION_FLASK(new int[]{43550, 43552, 43554, 43556, 43558, 43560}, Effects.EXTREME_INVENTION),
        ARCHAEOLOGY_POTION(new int[]{50851, 50853, 50855, 50857}, Effects.ARCHAEOLOGY_POTION),
        ARCHAEOLOGY_FLASK(new int[]{50819, 50821, 50823, 50825, 50827, 50829}, Effects.ARCHAEOLOGY_POTION),
        RUNECRAFTING_POTION(new int[]{44053, 44055, 44057, 44059}, Effects.RUNECRAFTING_POTION),
        RUNECRAFTING_FLASK(new int[]{43454, 43456, 43458, 43460, 43462, 43464}, Effects.RUNECRAFTING_POTION),
        SUPER_RUNECRAFTING(new int[]{44077, 44079, 44081, 44083}, Effects.SUPER_RUNECRAFTING),
        SUPER_RUNECRAFTING_FLASK(new int[]{43490, 43492, 43494, 43496, 43498, 43500}, Effects.SUPER_RUNECRAFTING),
        EXTREME_RUNECRAFTING(new int[]{44109, 44111, 44113, 44115}, Effects.EXTREME_RUNECRAFTING),
        EXTREME_RUNECRAFTING_FLASK(new int[]{43538, 43540, 43542, 43544, 43546, 43548}, Effects.EXTREME_RUNECRAFTING),
        MAGIC_ESSENCE(new int[]{9021, 9022, 9023, 9024}, Effects.MAGIC_ESSENCE),
        MAGIC_ESSENCE_FLASK(new int[]{23633, 23634, 23635, 23636, 23637, 23638}, Effects.MAGIC_ESSENCE),
        EXTENDED_SUPER_ANTIFIRE(new int[]{48213, 48215, 48217, 48219}, Effects.EXTENDED_SUPER_ANTIFIRE),
        EXTENDED_SUPER_ANTIFIRE_FLASK(new int[]{48173, 48175, 48177, 48179, 48181, 48183}, Effects.EXTENDED_SUPER_ANTIFIRE),
        EXTREME_PRAYER(new int[]{48976, 48978, 48980, 48982}, Effects.EXTREME_PRAYER),
        EXTREME_PRAYER_FLASK(new int[]{48650, 48652, 48654, 48656, 48658, 48660}, Effects.EXTREME_PRAYER),
        SUPER_ADRENALINE(new int[]{39212, 39214, 39216, 39218}, Effects.SUPER_ADRENALINE),
        SUPER_ADRENALINE_FLASK(new int[]{39200, 39202, 39204, 39206, 39208, 39210}, Effects.SUPER_ADRENALINE),
        ADRENALINE_RENEWAL(new int[]{49079, 49081, 49083, 49085}, Effects.ADRENALINE_RENEWAL),
        ENHANCED_REPLENISHMENT(new int[]{39230, 39228, 39226, 39224, 39222, 39220}, Effects.ENHANCED_REPLENISHMENT),
        SPIRITUAL_PRAYER(new int[]{49027, 49025, 49023, 49021, 49019, 49017}, Effects.SPIRITUAL_PRAYER),
        GUTHIX_REST(new int[]{4417, 4419, 4421, 4423}, Effects.GUTHIX_REST),
        GUTHIX_REST_FLASK(new int[]{29448, 29450, 29452, 29454, 29456, 29458}, Effects.GUTHIX_REST),
        SUPER_GUTHIX_REST(new int[]{28207, 28209, 28211, 28213}, Effects.SUPER_GUTHIX_REST),
        ELDER_OVERLOAD(new int[]{49039, 49037, 49035, 49033, 49031, 49029}, Effects.ELDER_OVERLOAD),
        ELDER_OVERLOAD_SALVE(new int[]{49052, 49050, 49048, 49046, 49044, 49042}, Effects.ELDER_OVERLOAD_SALVE),
        AGGROVERLOAD(new int[]{48239, 48237, 48235, 48233, 48231, 48229}, Effects.AGGROVERLOAD),
        HOLY_AGGROVERLOAD(new int[]{50877, 50875, 50873, 50871, 50869, 50867}, Effects.HOLY_AGGROVERLOAD),

        // Round 2 (stream potions2): the families the first pass documented as "no native system to
        // attach the effect to". Every ladder is the Herblore dose table's own ladder reversed to the
        // Pot convention (index 0 = the full dose) and every id is SHA-256 pinned.
        STAMINA_POTION(new int[]{48221, 48223, 48225, 48227}, Effects.STAMINA),
        STAMINA_FLASK(new int[]{48185, 48187, 48189, 48191, 48193, 48195}, Effects.STAMINA),
        EXTREME_COOKING_POTION(new int[]{49008, 49010, 49012, 49014}, Effects.EXTREME_COOKING),
        EXTREME_COOKING_FLASK(new int[]{48614, 48616, 48618, 48620, 48622, 48624}, Effects.EXTREME_COOKING),
        SUMMONING_RENEWAL_POTION(new int[]{50843, 50845, 50847, 50849}, Effects.SUMMONING_RENEWAL),
        SUMMONING_RENEWAL_FLASK(new int[]{50807, 50809, 50811, 50813, 50815, 50817}, Effects.SUMMONING_RENEWAL),
        HARVEST_POTION(new int[]{48968, 48970, 48972, 48974}, Effects.HARVEST),
        HARVEST_FLASK(new int[]{48638, 48640, 48642, 48644, 48646, 48648}, Effects.HARVEST),
        CHARMING_POTION(new int[]{48984, 48986, 48988, 48990}, Effects.CHARMING),
        SPIRIT_ATTRACTION_POTION(new int[]{50859, 50861, 50863, 50865}, Effects.SPIRIT_ATTRACTION),
        SPIRIT_ATTRACTION_FLASK(new int[]{50831, 50833, 50835, 50837, 50839, 50841}, Effects.SPIRIT_ATTRACTION),
        LUCK_POTION(new int[]{37963}, Effects.LUCK),
        ENHANCED_LUCK_POTION(new int[]{39820}, Effects.ENHANCED_LUCK),
        PERFECT_PLUS_POTION(new int[]{33234, 33232, 33230, 33228, 33226, 33224}, Effects.PERFECT_PLUS);

        public static final ImmutableBiMap<Pot, Pot> VIAL_TO_FLASK = ImmutableBiMap.<Pot, Pot>builder().put(ATTACK_POTION, ATTACK_FLASK).put(STRENGTH_POTION, STRENGTH_FLASK).put(DEFENCE_POTION, DEFENCE_FLASK).put(RANGING_POTION, RANGING_FLASK).put(MAGIC_POTION, MAGIC_FLASK).put(ANTIPOISON_POTION, ANTIPOISON_FLASK).put(ANTIPOISON_PLUS, ANTIPOISON_PLUS_FLASK).put(ANTIPOISON_PLUS_PLUS, ANTIPOISON_PLUS_PLUS_FLASK).put(PRAYER_POTION, PRAYER_FLASK).put(SUPER_ATT_POTION, SUPER_ATT_FLASK).put(SUPER_STR_POTION, SUPER_STR_FLASK).put(SUPER_DEF_POTION, SUPER_DEF_FLASK).put(SUPER_RANGING_POTION, SUPER_RANGING_FLASK).put(ENERGY_POTION, ENERGY_FLASK).put(SUPER_ENERGY, SUPER_ENERGY_FLASK).put(EXTREME_ATT_POTION, EXTREME_ATT_FLASK).put(EXTREME_STR_POTION, EXTREME_STR_FLASK).put(EXTREME_DEF_POTION, EXTREME_DEF_FLASK).put(EXTREME_MAGE_POTION, EXTREME_MAGE_FLASK).put(EXTREME_RANGE_POTION, EXTREME_RANGE_FLASK).put(SUPER_RESTORE_POTION, SUPER_RESTORE_FLASK).put(SARADOMIN_BREW, SARADOMIN_BREW_FLASK).put(SUPER_SARADOMIN_BREW, SUPER_SARADOMIN_BREW_FLASK).put(ZAMORAK_BREW, ZAMORAK_BREW_FLASK).put(SUPER_ZAMORAK_BREW, SUPER_ZAMORAK_BREW_FLASK).put(RECOVER_SPECIAL, RECOVER_SPECIAL_FLASK).put(SUPER_PRAYER, SUPER_PRAYER_FLASK).put(OVERLOAD, OVERLOAD_FLASK).put(ANTIFIRE_POTION, ANTIFIRE_FLASK).put(SUPER_ANTIFIRE, SUPER_ANTIFIRE_FLASK).put(SUMMONING_POTION, SUMMONING_FLASK).put(SANFEW_SERUM, SANFEW_SERUM_FLASK).put(PRAYER_RENEWAL, PRAYER_RENEWAL_FLASK).put(AGGRESSION_POTION, AGGRESSION_FLASK).put(COMBAT_POTION, COMBAT_FLASK).put(SUPER_ANTIPOISON_POTION, SUPER_ANTIPOISON_FLASK).build();
        public static final ImmutableBiMap<Pot, Pot> FLASK_TO_VIAL = VIAL_TO_FLASK.inverse();

        public int[] id;
        public int[] notedId;
        private final Effects effect;

        private static final HashMap<Pot, Pot> potion_flask = new HashMap<Pot, Pot>();

        static {
            for (Pot pot : Pot.values()) {
                if (pot.getMaxDoses() < 4)
                    continue;
                potion_flask.put(pot, pot.isFlask() ? pot.toPotion() : pot.toFlask());
            }
        }

        Pot(int[] id, Effects effect) {
            this.id = id;
            this.effect = effect;
            if (id != null) {
                notedId = Arrays.stream(id).map(it -> ItemDefinitions.getItemDefinitions(it).certId).toArray();
            }
        }

        public boolean matches(int itemUsed) {
            for (int identifier : id) {
                if (identifier == itemUsed)
                    return true;
            }
            return false;
        }

        public int[] getPotions() {
            return id;
        }

        public boolean isFlask() {
            return getMaxDoses() == 6;
        }

        public Effects getEffect() {
            return effect;
        }

        public boolean isPotion() {
            return getMaxDoses() == 4 || this == LUCK_POTION || this == ENHANCED_LUCK_POTION;
        }

        public int getMaxDoses() {
            return id.length;
        }

        public int getIdForDoses(int doses) {
            return id[getMaxDoses() - doses];
        }

        public int getNotedVialDose(int it) {
            if (isFlask())
                throw new RuntimeException();
            if (it == notedId[0]) {
                return 4;
            } else if (it == notedId[1]) {
                return 3;
            } else if (it == notedId[2]) {
                return 2;
            } else if (it == notedId[3]) {
                return 1;
            }
            throw new RuntimeException();
        }

        public int getVialDose(int it) {
            if (isFlask())
                throw new RuntimeException();
            if (it == id[0]) {
                return 4;
            } else if (it == id[1]) {
                return 3;
            } else if (it == id[2]) {
                return 2;
            } else if (it == id[3]) {
                return 1;
            }
            throw new RuntimeException();
        }

        public int getFlaskDose(int it) {
            if (isPotion())
                throw new RuntimeException();
            if (it == id[0]) {
                return 6;
            } else if (it == id[1]) {
                return 5;
            } else if (it == id[2]) {
                return 4;
            } else if (it == id[3]) {
                return 3;
            } else if (it == id[4]) {
                return 2;
            } else if (it == id[5]) {
                return 1;
            }
            throw new RuntimeException();
        }

        public Pot toFlask() {
            if (isFlask())
                return this;
            if (potion_flask.containsKey(this))
                return potion_flask.get(this);
            for (int i = 0; i < Pot.values().length; i++) {
                Pot pot = Pot.values()[i];
                if (pot == null || !pot.isFlask())
                    continue;
                String checkName = Pot.values()[i].name().toLowerCase().replace("_flask", "");
                String thisName = Pot.values()[ordinal()].name().toLowerCase().replace("_potion", "");
                if (checkName.equals(thisName))
                    return pot;
            }
            return null;
        }

        public Pot toPotion() {
            if (isPotion())
                return this;
            if (potion_flask.containsKey(this))
                return potion_flask.get(this);
            for (int i = 0; i < Pot.values().length; i++) {
                Pot pot = Pot.values()[i];
                if (pot == null || !pot.isPotion())
                    continue;
                String checkName = Pot.values()[i].name().toLowerCase().replace("_potion", "");
                String thisName = Pot.values()[ordinal()].name().toLowerCase().replace("_flask", "");
                if (checkName.equals(thisName))
                    return pot;
            }
            return null;
        }

        public int[] getNotedId() {
            int[] notedIds = new int[id.length];
            for (int i = 0; i < id.length; i++) {
                int notedId = ItemDefinitions.getItemDefinitions(id[i]).getCertId();
                notedIds[i] = notedId == -1 ? id[i] : notedId;
            }
            return notedIds;
        }

        public int[] getId() {
            return id;
        }

    }


    public enum Effects {
        HUNTER_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 0, 10);
            }
        },
        SCENTLESS_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 0, 6);
            }
        },
        FARMING_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 0, 6);
            }
        },
        COOKING_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 0, 10);
            }
        },
        FISHING_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 0, 6);
            }
        },
        WOODCUTTING_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 0, 6);
            }
        },
        MINING_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 0, 6);
            }
        },
        SARADOMINS_BLESSING_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 0, 6);
            }
        },
        GUTHIXS_GIFT_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 0, 6);
            }
        },
        ZAMORAKS_FAVOUR_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 0, 6);
            }
        },
        PERFECT_WOODCUTTING_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 1, 0);
            }
        },
        PERFECT_FARMING_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 1, 0);
            }
        },
        PERFECT_MINING_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 1, 0);
            }
        },
        PERFECT_SMITHING_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 1, 0);
            }
        },
        PERFECT_AGILITY_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 1, 0);
            }
        },
        PERFECT_PRAYER_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 1, 0);
            }
        },
        PERFECT_HERBLORE_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 1, 0);
            }
        },
        PERFECT_DUNGEONEERING_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 4, 0);
            }
        },
        PERFECT_FISHING_JUJU() {
            @Override
            public void extra(Player player) {
                player.jujuPotions.addActive(this, 1, 0);
            }
        },
        NATURES_ESSENCE() {
            @Override
            public boolean canDrink(Player player) {
                if (Settings.TEST_SERVER_MODE) {
                    player.sendMessage(Colors.PINK + "Developer: ET potion stacking restriction bypassed (beta server).");
                    return true;
                }
                if (player.bloodSerumDelay > 0) {
                    player.sendMessage(Colors.RED + "The power of Evil blood serum is too overwhelming...");
                    return false;
                }
                if (player.naturesEssenceDelay > 0) {
                    long secondsLeft = TimeUnit.SECONDS.convert(player.naturesEssenceDelay * 600, TimeUnit.MILLISECONDS);
                    player.sendMessage(Colors.DARK_GREEN + "You are already being affected by this potion (" + secondsLeft + "s left).");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                player.lock();
                player.setNextGraphics(new Graphics(3871));
                WorldTasksManager.schedule(new WorldTask() {
                    @Override
                    public void run() {
                        for (FarmingManager.FarmingSpot spot : player.getFarmingManager().getSpots()) {
                            if (spot == null || spot.productInfo == null || spot.isDead() || spot.isCleared())
                                continue;
                            if (!spot.reachedMaxStage()) {
                                spot.increaseStage();
                            }
                            if (spot.isDiseased()) {
                                spot.setDiseased(false);
                            }
                        }
                        player.unlock();
                        player.sendMessage(Colors.DARK_GREEN + "You feel a sense of tranquility and oneness with nature.");
                        player.naturesEssenceDelay = 200;
                        if (player.getPerkManager().hasPerkActive(DonationPerk.HERBIVORE)) {
                            player.sendFilteredMessage("Nature's essence extended from 2 to 4 minutes, thanks to the " + Colors.RED + "Herbivore</col> perk.");
                            player.naturesEssenceDelay *= 2;
                        }
                    }
                }, 3);
            }
        },
        BLOOD_SERUM() {
            @Override
            public boolean canDrink(Player player) {
                if (Settings.TEST_SERVER_MODE) {
                    player.sendFilteredMessage(Colors.PINK + "Developer: ET potion stacking restriction bypassed (beta server).");
                } else {
                    if (player.naturesEssenceDelay > 0) {
                        player.sendMessage(Colors.DARK_GREEN + "The power of the Nature's essence is too overwhelming...");
                        return false;
                    }
                }
                if (player.bloodSerumDelay > 0) {
                    long secondsLeft = TimeUnit.SECONDS.convert(player.bloodSerumDelay * 600, TimeUnit.MILLISECONDS);
                    player.sendMessage(Colors.RED + "You are already being affected by this potion (" + secondsLeft + "s left).");
                    return false;
                }
                if (!EvilTree.isNearInstanceOrGlobal(player)) {
                    player.sendMessage(Colors.RED + "You can only drink this potion while fighting Evil Trees.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                player.sendMessage(Colors.RED + "You start to feel very strange.");
                player.bloodSerumDelay = 200;
                if (player.getPerkManager().hasPerkActive(DonationPerk.HERBIVORE)) {
                    player.sendFilteredMessage("Evil blood serum extended from 2 to 4 minutes, thanks to the " + Colors.RED + "Herbivore</col> perk.");
                    player.bloodSerumDelay *= 2;
                }
            }
        },
        ATTACK_POTION(Skills.ATTACK) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 8, 1);
            }
        },
        FISHING_POTION(Skills.FISHING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 3);
            }
        },
        ZAMORAK_BREW(Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                if (skillId == Skills.DEFENCE)
                    return Native950PotionEffects.drain(virtualLevel, realLevel, 8, 1);
                return Native950PotionEffects.boost(virtualLevel, realLevel, 8, 1);
            }

            @Override
            public void extra(Player player) {
                // Wiki: removes 12% of the REMAINING life points (cannot kill) and restores 0.8 x Prayer + 20 points.
                int damage = Math.min(player.getHitpoints() - 1, (int) (player.getHitpoints() * 0.12));
                if (damage > 0) {
                    player.setHitpoints(player.getHitpoints() - damage);
                    player.refreshHitPoints();
                }
                player.getPrayer().restorePrayer(Native950PotionEffects.points(player.getSkills().getLevelForXp(Skills.PRAYER), 0.8, 20));
            }

        },

        SUPER_ZAMORAK_BREW(Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.RANGE, Skills.MAGIC, Skills.NECROMANCY) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                if (skillId == Skills.DEFENCE)
                    return Native950PotionEffects.drain(virtualLevel, realLevel, 8, 2);
                return Native950PotionEffects.boost(virtualLevel, realLevel, 12, 2);
            }

            @Override
            public void extra(Player player) {
                // Wiki: removes 20 + 8% of the MAXIMUM life points (2 + 8% on this engine's scale); never lethal here.
                int damage = Math.min(player.getHitpoints() - 1, 2 + (int) (player.getMaxHitpoints() * 0.08));
                if (damage > 0) {
                    player.setHitpoints(player.getHitpoints() - damage);
                    player.refreshHitPoints();
                }
            }

        },

        SANFEW_SERUM(Native950PotionEffects.ALL_SKILLS) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.restore(virtualLevel, realLevel, 25, 8);
            }

            @Override
            public void extra(Player player) {
                player.getPrayer().restorePrayer((int) (Native950PotionEffects.points(player.getSkills().getLevelForXp(Skills.PRAYER), 3.0, 40) * player.getAuraManager().getPrayerPotsRestoreMultiplier()));
                Native950PotionEffects.poisonImmunity(player, 3 * Native950PotionEffects.MINUTE, true);
            }

        },
        SUMMONING_POT(Skills.SUMMONING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int restore = (int) (Math.floor(player.getSkills().getLevelForXp(Skills.SUMMONING) * 0.25) + 7);
                if (virtualLevel + restore > realLevel)
                    return realLevel;
                return virtualLevel + restore;
            }

            @Override
            public void extra(Player player) {
                Familiar familiar = player.getFamiliar();
                if (familiar != null)
                    familiar.restoreSpecialAttack(15);
                com.rs.game.player.client.Native950Familiars.restoreSpecialPoints(player, 15); // SKILLS11P2 summoning: [[Summoning potion]] 15 special move points
            }
        },
        ANTIPOISON() {
            @Override
            public void extra(Player player) {
                Native950PotionEffects.poisonImmunity(player, 3 * Native950PotionEffects.MINUTE, true);
            }
        },
        SUPER_ANTIPOISON() {
            @Override
            public void extra(Player player) {
                Native950PotionEffects.poisonImmunity(player, 6 * Native950PotionEffects.MINUTE, true);
            }
        },

        ANTIPOISON_PLUS() {
            @Override
            public void extra(Player player) {
                Native950PotionEffects.poisonImmunity(player, 9 * Native950PotionEffects.MINUTE, true);
            }
        },

        ANTIPOISON_PLUS_PLUS() {
            @Override
            public void extra(Player player) {
                Native950PotionEffects.poisonImmunity(player, 12 * Native950PotionEffects.MINUTE, true);
            }
        },
        ENERGY_POTION() {
            @Override
            public void extra(Player player) {
                int restoredEnergy = player.getRunEnergy() + 20;
                player.setRunEnergy(restoredEnergy > 100 ? 100 : restoredEnergy);
            }
        },
        SUPER_ENERGY() {
            @Override
            public void extra(Player player) {
                int restoredEnergy = player.getRunEnergy() + 40;
                player.setRunEnergy(restoredEnergy > 100 ? 100 : restoredEnergy);
            }
        },

        AGILITY_POTION(Skills.AGILITY) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 3);
            }
        },

        ANTI_FIRE() {
            @Override
            public void extra(Player player) {
                Native950PotionEffects.antifire(player, 6 * Native950PotionEffects.MINUTE, false);
            }
        },
        SUPER_ANTI_FIRE() {
            @Override
            public void extra(Player player) {
                Native950PotionEffects.antifire(player, 6 * Native950PotionEffects.MINUTE, true);
            }
        },
        STRENGTH_POTION(Skills.STRENGTH) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 8, 1);
            }
        },
        DEFENCE_POTION(Skills.DEFENCE) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 8, 1);
            }
        },
        RANGE_POTION(Skills.RANGE) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 8, 1);
            }
        },

        COMBAT_POTION(Skills.ATTACK, Skills.STRENGTH) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 8, 1);
            }
        },

        SUPER_RANGE_POTION(Skills.RANGE) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 12, 2);
            }
        },
        MAGIC_POTION(Skills.MAGIC) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 8, 1);
            }
        },
        SUPER_MAGIC_POTION(Skills.MAGIC) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 12, 2);
            }
        },
        PRAYER_POTION() {
            @Override
            public void extra(Player player) {
                player.getPrayer().restorePrayer((int) ((int) (Math.floor(player.getSkills().getLevelForXp(Skills.PRAYER) * 2.5) + 70) * player.getAuraManager().getPrayerPotsRestoreMultiplier()));
            }

            @Override
            public boolean canDrink(Player player) {
                Perk profane = player.getInventionManager().hasPerk(Perks.PROFANE);
                if (profane != null) {
                    player.getPackets().sendGameMessage("Your Profane Perk preventes you from drinking prayer potions.");
                    return false;
                }
                return true;
            }

        },
        SUPER_STR_POTION(Skills.STRENGTH) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 12, 2);
            }
        },
        SUPER_DEF_POTION(Skills.DEFENCE) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 12, 2);
            }
        },
        SUPER_ATT_POTION(Skills.ATTACK) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 12, 2);
            }
        },
        EXTREME_STR_POTION(Skills.STRENGTH) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 15, 3);
            }
        },
        EXTREME_DEF_POTION(Skills.DEFENCE) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 15, 3);
            }
        },
        EXTREME_ATT_POTION(Skills.ATTACK) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 15, 3);
            }
        },
        EXTREME_RAN_POTION(Skills.RANGE) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 15, 3);
            }
        },
        EXTREME_MAG_POTION(Skills.MAGIC) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 15, 3);
            }
        },
        RECOVER_SPECIAL() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                String refusal = Native950PotionEffects.adrenalineRefusal(player);
                if (refusal != null) {
                    player.sendMessage(refusal);
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.drinkAdrenaline(player, 25);
            }
        },
        SARADOMIN_BREW("You drink some of the foul liquid.", Skills.ATTACK, Skills.DEFENCE, Skills.STRENGTH, Skills.MAGIC, Skills.RANGE, Skills.NECROMANCY) {
            @Override
            public boolean canDrink(Player player) {
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                if (skillId == Skills.DEFENCE)
                    return Native950PotionEffects.boost(virtualLevel, realLevel, 4, 1);
                return Native950PotionEffects.drain(virtualLevel, realLevel, 4, 1);
            }

            @Override
            public void extra(Player player) {
                // Wiki: heals 1,000 life points and may overheal 1,000 above the maximum (100 on this engine's scale).
                player.heal(100, 100);
            }
        },

        SUPER_SARADOMIN_BREW("You begin to feel heavily refreshed.", Skills.ATTACK, Skills.DEFENCE, Skills.STRENGTH, Skills.MAGIC, Skills.RANGE, Skills.NECROMANCY) {
            @Override
            public boolean canDrink(Player player) {
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                if (skillId == Skills.DEFENCE)
                    return Native950PotionEffects.boost(virtualLevel, realLevel, 6, 1);
                return Native950PotionEffects.drain(virtualLevel, realLevel, 4, 1);
            }

            @Override
            public void extra(Player player) {
                // Wiki: heals 1,300 life points with 1,300 overheal (130 on this engine's scale).
                player.heal(130, 130);
            }
        },

        OVERLOAD() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                // Wiki: 15% + 3 for six minutes, reapplied every 15 seconds; no drink damage since the Evolution of Combat.
                Native950PotionEffects.startOverload(player, Native950PotionEffects.OVERLOAD);
                player.getBuffDebuffTimersManager().addTimer(Timer.OVERLOADED, Native950PotionEffects.EFFECT_TICKS * 600);
            }
        },
        SUPER_PRAYER() {
            @Override
            public void extra(Player player) {
                player.getPrayer().restorePrayer((int) (Native950PotionEffects.points(player.getSkills().getLevelForXp(Skills.PRAYER), 3.5, 70) * player.getAuraManager().getPrayerPotsRestoreMultiplier()));
            }
        },
        PRAYER_RENEWAL() {
            @Override
            public void extra(Player player) {
                Native950PotionEffects.startRenewal(player, false);
                player.getBuffDebuffTimersManager().addTimer(Timer.PRAYER_RENEW_ACTIVE, Native950PotionEffects.EFFECT_TICKS * 600);
            }

            @Override
            public boolean canDrink(Player player) {
                Perk profane = player.getInventionManager().hasPerk(Perks.PROFANE);
                if (profane != null) {
                    player.getPackets().sendGameMessage("Your Profane Perk preventes you from drinking prayer potions.");
                    return false;
                }
                return true;
            }
        },
        SUPER_RESTORE(Native950PotionEffects.ALL_SKILLS) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.restore(virtualLevel, realLevel, 25, 8);
            }

            @Override
            public void extra(Player player) {
                player.getPrayer().restorePrayer((int) (Native950PotionEffects.points(player.getSkills().getLevelForXp(Skills.PRAYER), 2.5, 80) * player.getAuraManager().getPrayerPotsRestoreMultiplier()));
                player.removeHPReduction(7);
            }

        },
        RESTORE_POTION(Native950PotionEffects.RESTORE_SKILLS) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.restore(virtualLevel, realLevel, 30, 10);
            }
        },
        BEER(Skills.ATTACK, Skills.STRENGTH) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                if (skillId == Skills.STRENGTH) {
                    int boost = (int) (realLevel * 0.07);
                    if (virtualLevel > realLevel)
                        return virtualLevel;
                    if (virtualLevel + boost > realLevel)
                        return realLevel;
                    return virtualLevel + boost;
                } else {
                    return (int) (virtualLevel * 0.90);
                }
            }

            @Override
            public void extra(Player player) {
                player.sendMessage("You drink the beer. You feel slightly reinvigorated...", true);
                player.sendMessage("...and slightly dizzy too.", true);
            }
        },

        STRENGTH_BOOST(Skills.STRENGTH) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return (int) (virtualLevel * 1.1);
            }

            @Override
            public void extra(Player player) {
                player.sendMessage("You drink the chocolatey milk..", true);
                player.sendMessage(".. and feel a lot more positive and stronger.", true);
            }
        },

        WINE(Skills.ATTACK) {
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return (int) (virtualLevel * 0.90);
            }

            @Override
            public void extra(Player player) {
                player.sendMessage("You drink the wine. You feel slightly reinvigorated...", true);
                player.sendMessage("...and slightly dizzy too.", true);
                player.heal(70);
            }
        },

        GRAND_STRENGTH(Skills.STRENGTH) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 14, 2);
            }

        },

        GRAND_RANGING(Skills.RANGE) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 14, 2);
            }

        },

        GRAND_MAGE(Skills.MAGIC) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 14, 2);
            }

        },

        GRAND_ATTACK(Skills.ATTACK) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 14, 2);
            }

        },

        GRAND_DEFENCE(Skills.DEFENCE) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 14, 2);
            }

        },

        SUPER_MELEE(Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 12, 2);
            }

        },

        // "Super warmaster's potion": Attack, Strength, Magic, Ranged and Defence - the warmaster
        // series was never updated to boost Necromancy ("Extreme warmaster's potion").
        SUPER_WARMASTER(Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.MAGIC, Skills.RANGE) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 12, 2);
            }

        },

        SUPER_PRAYER_RENEWAL() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                Perk profane = player.getInventionManager().hasPerk(Perks.PROFANE);
                if (profane != null) {
                    player.getPackets().sendGameMessage("Your Profane Perk preventes you from drinking prayer potions.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                player.getPrayer().restorePrayer((int) (Native950PotionEffects.points(player.getSkills().getLevelForXp(Skills.PRAYER), 2.5, 70) * player.getAuraManager().getPrayerPotsRestoreMultiplier()));
                Native950PotionEffects.startRenewal(player, true);
            }

        },

        WYRMFIRE() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.antifire(player, 6 * Native950PotionEffects.MINUTE, true);
            }

        },

        EXTREME_BRAWLER(Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 15, 3);
            }
        },

        EXTREME_BATTLEMAGE(Skills.MAGIC, Skills.DEFENCE) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 15, 3);
            }
        },

        EXTREME_SHARPSHOOTER(Skills.RANGE, Skills.DEFENCE) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 15, 3);
            }
        },

        // "Extreme warmaster's potion": "the five combat skills"; the page states the warmaster's
        // series "was also not updated to boost the Necromancy skill".
        EXTREME_WARMASTER(Skills.ATTACK, Skills.STRENGTH, Skills.RANGE, Skills.MAGIC, Skills.DEFENCE) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 15, 3);
            }
        },

        SUPREME_STRENGTH(Skills.STRENGTH) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 16, 4);
            }
        },

        SUPREME_ATTACK(Skills.ATTACK) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 16, 4);
            }
        },

        SUPREME_DEFENCE(Skills.DEFENCE) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 16, 4);
            }
        },

        SUPREME_RANGING(Skills.RANGE) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 16, 4);
            }
        },

        SUPREME_MAGIC(Skills.MAGIC) {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 16, 4);
            }
        },

        BRIGHTFIRE() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.startRenewal(player, false);
                Native950PotionEffects.antifire(player, 6 * Native950PotionEffects.MINUTE, true);
            }
        },

        REPLENISHMENT(Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.MAGIC, Skills.RANGE, Skills.AGILITY, Skills.COOKING, Skills.CRAFTING, Skills.FARMING, Skills.FIREMAKING, Skills.FISHING, Skills.FLETCHING, Skills.HERBLORE, Skills.MINING, Skills.RUNECRAFTING, Skills.SLAYER, Skills.SMITHING, Skills.THIEVING, Skills.WOODCUTTING, Skills.SUMMONING) {
            @Override
            public boolean canDrink(Player player) {
                boolean restoreOnly = player.getTemporaryAttributtes().get("replenishment") != null;
                if (restoreOnly)
                    return true;
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                String refusal = Native950PotionEffects.adrenalineRefusal(player);
                if (refusal != null) {
                    player.sendMessage(refusal);
                    return false;
                }
                return true;
            }

            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int boost = (int) (realLevel * 0.25) + 8;
                if (virtualLevel > realLevel)
                    return virtualLevel;
                if (virtualLevel + boost > realLevel)
                    return realLevel;
                return virtualLevel + boost;
            }

            @Override
            public void extra(Player player) {
                boolean restoreOnly = player.getTemporaryAttributtes().remove("replenishment") != null;
                if (!restoreOnly)
                    Native950PotionEffects.drinkAdrenaline(player, 25);
                player.getPrayer().restorePrayer((int) (Native950PotionEffects.points(player.getSkills().getLevelForXp(Skills.PRAYER), 2.5, 80) * player.getAuraManager().getPrayerPotsRestoreMultiplier()));
            }
        },

        HOLY_OVERLOAD() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.startOverload(player, Native950PotionEffects.OVERLOAD);
                player.getBuffDebuffTimersManager().addTimer(Timer.OVERLOADED, Native950PotionEffects.EFFECT_TICKS * 600);
                Native950PotionEffects.startRenewal(player, false);
            }
        },

        SEARING_OVERLOAD() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.startOverload(player, Native950PotionEffects.OVERLOAD);
                player.getBuffDebuffTimersManager().addTimer(Timer.OVERLOADED, Native950PotionEffects.EFFECT_TICKS * 600);
                Native950PotionEffects.antifire(player, 6 * Native950PotionEffects.MINUTE, true);
            }

        },

        OVERLOAD_SALVE() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.startOverload(player, Native950PotionEffects.OVERLOAD);
                player.getBuffDebuffTimersManager().addTimer(Timer.OVERLOADED, Native950PotionEffects.EFFECT_TICKS * 600);
                player.getPrayer().restorePrayer((int) (Native950PotionEffects.points(player.getSkills().getLevelForXp(Skills.PRAYER), 2.5, 70) * player.getAuraManager().getPrayerPotsRestoreMultiplier()));
                Native950PotionEffects.startRenewal(player, true);
                Native950PotionEffects.antifire(player, 6 * Native950PotionEffects.MINUTE, true);
                Native950PotionEffects.poisonImmunity(player, 6 * Native950PotionEffects.MINUTE, true); // the super antipoison in the recipe: 6 min
            }

        },

        SUPREME_OVERLOAD() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.startOverload(player, Native950PotionEffects.SUPREME);
                player.getBuffDebuffTimersManager().addTimer(Timer.OVERLOADED, Native950PotionEffects.EFFECT_TICKS * 600);
            }

        },

        SUPREME_OVERLOAD_SALVE() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.startOverload(player, Native950PotionEffects.SUPREME);
                player.getBuffDebuffTimersManager().addTimer(Timer.OVERLOADED, Native950PotionEffects.EFFECT_TICKS * 600);
                player.getPrayer().restorePrayer((int) (Native950PotionEffects.points(player.getSkills().getLevelForXp(Skills.PRAYER), 3.5, 70) * player.getAuraManager().getPrayerPotsRestoreMultiplier()));
                Native950PotionEffects.startRenewal(player, true);
                Native950PotionEffects.antifire(player, 6 * Native950PotionEffects.MINUTE, true);
                Native950PotionEffects.poisonImmunity(player, 6 * Native950PotionEffects.MINUTE, true); // the super antipoison in the recipe: 6 min
            }

        },
        AGGRESSION_POTION() {
            @Override
            public boolean canDrink(Player player) {
                if (player.inPzInstance) {
                    player.sendMessage(Colors.RED + "Aggression potions are less effective in PZ instances.");
                }
                if (player.getAggressiveDelay() > 0) {
                    player.sendMessage("You may only use this potion every six minutes.");
                    return false;
                }

                return true;
            }

            @Override
            public void extra(Player player) {
                player.setAggressiveDelay((player.getPerkManager().hasPerkActive(DonationPerk.HERBIVORE) ? 2 : 1) * 601);
                player.getBuffDebuffTimersManager().addTimer(Timer.AGGRESSION_POTION_ACTIVE, ((player.getPerkManager().hasPerkActive(DonationPerk.HERBIVORE) ? 2 : 1) * 601) * 600);
                if (player.getPerkManager().hasPerkActive(DonationPerk.HERBIVORE))
                    player.sendMessage("Aggression potion extended from 6 minutes to 12, thanks to the " + Colors.RED + "Herbivore</col> perk.", true);
            }
        },
        DUNGEONEERING_WEAK_MAGIC_POTION(Skills.MAGIC) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 2 + (realLevel * 0.07));
            }
        },
        DUNGEONEERING_WEAK_RANGED_POTION(Skills.RANGE) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 2 + (realLevel * 0.07));
            }
        },
        DUNGEONEERING_WEAK_MELEE_POTION(Skills.ATTACK, Skills.STRENGTH) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 2 + (realLevel * 0.07));
            }
        },
        DUNGEONEERING_WEAK_DEFENCE_POTION(Skills.DEFENCE) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 2 + (realLevel * 0.07));
            }
        },
        DUNGEONEERING_WEAK_STAT_RESTORE_POTION(Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.MAGIC, Skills.RANGE, Skills.AGILITY, Skills.COOKING, Skills.CRAFTING, Skills.FARMING, Skills.FIREMAKING, Skills.FISHING, Skills.FLETCHING, Skills.HERBLORE, Skills.MINING, Skills.RUNECRAFTING, Skills.SLAYER, Skills.SMITHING, Skills.THIEVING, Skills.WOODCUTTING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int boost = (int) ((realLevel * 0.12) + 5.2);
                if (virtualLevel > realLevel)
                    return virtualLevel;
                if (virtualLevel + boost > realLevel)
                    return realLevel;
                return virtualLevel + boost;
            }
        },

        DUNGEONEERING_WEAK_CURE() {
            @Override
            public void extra(final Player player) {

                player.addFireImmune((player.getPerkManager().hasPerkActive(DonationPerk.HERBIVORE) ? 2 : 1) * 300000);
                player.addPoisonImmune((player.getPerkManager().hasPerkActive(DonationPerk.HERBIVORE) ? 2 : 1) * 300000);
                player.sendMessage("You are now immune to all kinds of poison & dragonfire.");

                final long current = player.getFireImmune();
                WorldTasksManager.schedule(new WorldTask() {
                    boolean stop = false;

                    @Override
                    public void run() {
                        if (current != player.getFireImmune()) {
                            stop();
                            return;
                        }
                        if (!stop) {
                            player.sendMessage(Colors.RED + "Your cure potion is about to run out...");
                            stop = true;
                        } else {
                            stop();
                            player.sendMessage(Colors.RED + "Your cure potion has run out.");
                        }
                    }
                }, (player.getPerkManager().hasPerkActive(DonationPerk.HERBIVORE) ? 2 : 1) * 500, 100);
            }
        },
        DUNGEONEERING_WEAK_REJUVENATION_POTION(Skills.SUMMONING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int restore = (int) (Math.floor(player.getSkills().getLevelForXp(Skills.SUMMONING) * 0.08) + 4);
                if (virtualLevel + restore > realLevel)
                    return realLevel;
                return virtualLevel + restore;
            }

            @Override
            public void extra(Player player) {
                player.getPrayer().restorePrayer((int) ((int) (player.getSkills().getLevelForXp(Skills.PRAYER) * 0.08 * 10) * player.getAuraManager().getPrayerPotsRestoreMultiplier()) + 40);
            }
        },

        WEAK_WEAPON_POISON() {
            @Override
            public void extra(final Player player) {

                player.addWeakWeaponPoison(60000);
                player.sendMessage("Your attacks are now poisonous.");

                final long current = player.getWeakWeaponPoison();
                WorldTasksManager.schedule(new WorldTask() {
                    boolean stop = false;

                    @Override
                    public void run() {
                        if (current != player.getWeakWeaponPoison()) {
                            stop();
                            return;
                        }
                        if (!stop) {
                            player.sendMessage(Colors.RED + "Your weapon poison is about to run out...");
                            stop = true;
                        } else {
                            stop();
                            player.sendMessage(Colors.RED + "Your weapon poison has run out.");
                        }
                    }
                }, 500, 100);
            }
        },

        WEAK_GATHERERS_POTION(Skills.WOODCUTTING, Skills.MINING, Skills.FISHING, Skills.DIVINATION) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 3 + (realLevel * 0.02));
            }
        },

        WEAK_ARTISANS_POTION(Skills.CRAFTING, Skills.FLETCHING, Skills.SMITHING, Skills.CONSTRUCTION, Skills.FIREMAKING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 3 + (realLevel * 0.02));
            }
        },

        WEAK_NATURALISTS_POTION(Skills.COOKING, Skills.FARMING, Skills.HERBLORE, Skills.RUNECRAFTING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 3 + (realLevel * 0.02));
            }
        },

        WEAK_SURVIVALISTS_POTION(Skills.AGILITY, Skills.HUNTER, Skills.THIEVING, Skills.SLAYER) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 3 + (realLevel * 0.02));
            }
        },

        DUNGEONEERING_MAGIC_POTION(Skills.MAGIC) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 2.5 + (realLevel * 0.11));
            }
        },
        DUNGEONEERING_RANGED_POTION(Skills.RANGE) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 2.5 + (realLevel * 0.11));
            }
        },
        DUNGEONEERING_MELEE_POTION(Skills.ATTACK, Skills.STRENGTH) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 2.5 + (realLevel * 0.11));
            }
        },
        DUNGEONEERING_DEFENCE_POTION(Skills.DEFENCE) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 2.5 + (realLevel * 0.11));
            }
        },
        DUNGEONEERING_STAT_RESTORE_POTION(Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.MAGIC, Skills.RANGE, Skills.AGILITY, Skills.COOKING, Skills.CRAFTING, Skills.FARMING, Skills.FIREMAKING, Skills.FISHING, Skills.FLETCHING, Skills.HERBLORE, Skills.MINING, Skills.RUNECRAFTING, Skills.SLAYER, Skills.SMITHING, Skills.THIEVING, Skills.WOODCUTTING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int boost = (int) ((realLevel * 0.17) + 7);
                if (virtualLevel > realLevel)
                    return virtualLevel;
                if (virtualLevel + boost > realLevel)
                    return realLevel;
                return virtualLevel + boost;
            }
        },

        DUNGEONEERING_CURE() {
            @Override
            public void extra(final Player player) {

                player.addFireImmune((player.getPerkManager().hasPerkActive(DonationPerk.HERBIVORE) ? 2 : 1) * 600000);
                player.addPoisonImmune((player.getPerkManager().hasPerkActive(DonationPerk.HERBIVORE) ? 2 : 1) * 600000);
                player.sendMessage("You are now immune to all kinds of poison & dragonfire.");

                final long current = player.getFireImmune();
                WorldTasksManager.schedule(new WorldTask() {
                    boolean stop = false;

                    @Override
                    public void run() {
                        if (current != player.getFireImmune()) {
                            stop();
                            return;
                        }
                        if (!stop) {
                            player.sendMessage(Colors.RED + "Your cure potion is about to run out...");
                            stop = true;
                        } else {
                            stop();
                            player.sendMessage(Colors.RED + "Your cure potion has run out.");
                        }
                    }
                }, (player.getPerkManager().hasPerkActive(DonationPerk.HERBIVORE) ? 2 : 1) * 500, 100);
            }
        },
        DUNGEONEERING_REJUVENATION_POTION(Skills.SUMMONING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int restore = (int) (Math.floor(player.getSkills().getLevelForXp(Skills.SUMMONING) * 0.15) + 7);
                if (virtualLevel + restore > realLevel)
                    return realLevel;
                return virtualLevel + restore;
            }

            @Override
            public void extra(Player player) {
                player.getPrayer().restorePrayer((int) ((int) (player.getSkills().getLevelForXp(Skills.PRAYER) * 0.15 * 10) * player.getAuraManager().getPrayerPotsRestoreMultiplier()) + 70);
            }
        },

        WEAPON_POISON() {
            @Override
            public void extra(final Player player) {

                player.addMediumWeaponPoison(240000);
                player.sendMessage("Your attacks are now poisonous.");

                final long current = player.getMediumWeaponPoison();
                WorldTasksManager.schedule(new WorldTask() {
                    boolean stop = false;

                    @Override
                    public void run() {
                        if (current != player.getMediumWeaponPoison()) {
                            stop();
                            return;
                        }
                        if (!stop) {
                            player.sendMessage(Colors.RED + "Your weapon poison is about to run out...");
                            stop = true;
                        } else {
                            stop();
                            player.sendMessage(Colors.RED + "Your weapon poison has run out.");
                        }
                    }
                }, 500, 100);
            }
        },

        GATHERERS_POTION(Skills.WOODCUTTING, Skills.MINING, Skills.FISHING, Skills.DIVINATION) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 4 + (realLevel * 0.04));
            }
        },

        ARTISANS_POTION(Skills.CRAFTING, Skills.FLETCHING, Skills.SMITHING, Skills.CONSTRUCTION, Skills.FIREMAKING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 4 + (realLevel * 0.04));
            }
        },

        NATURALISTS_POTION(Skills.COOKING, Skills.FARMING, Skills.HERBLORE, Skills.RUNECRAFTING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 4 + (realLevel * 0.04));
            }
        },

        SURVIVALISTS_POTION(Skills.AGILITY, Skills.HUNTER, Skills.THIEVING, Skills.SLAYER) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 4 + (realLevel * 0.04));
            }
        },

        STRONG_DUNGEONEERING_MAGIC_POTION(Skills.MAGIC) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 3 + (realLevel * 0.15));
            }
        },
        STRONG_DUNGEONEERING_RANGED_POTION(Skills.RANGE) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 3 + (realLevel * 0.15));
            }
        },
        STRONG_DUNGEONEERING_MELEE_POTION(Skills.ATTACK, Skills.STRENGTH) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 3 + (realLevel * 0.15));
            }
        },
        STRONG_DUNGEONEERING_DEFENCE_POTION(Skills.DEFENCE) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 3 + (realLevel * 0.15));
            }
        },
        STRONG_DUNGEONEERING_STAT_RESTORE_POTION(Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.MAGIC, Skills.RANGE, Skills.AGILITY, Skills.COOKING, Skills.CRAFTING, Skills.FARMING, Skills.FIREMAKING, Skills.FISHING, Skills.FLETCHING, Skills.HERBLORE, Skills.MINING, Skills.RUNECRAFTING, Skills.SLAYER, Skills.SMITHING, Skills.THIEVING, Skills.WOODCUTTING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int boost = (int) ((realLevel * 0.24) + 10);
                if (virtualLevel > realLevel)
                    return virtualLevel;
                if (virtualLevel + boost > realLevel)
                    return realLevel;
                return virtualLevel + boost;
            }
        },

        STRONG_DUNGEONEERING_CURE() {
            @Override
            public void extra(final Player player) {

                player.addFireImmune((player.getPerkManager().hasPerkActive(DonationPerk.HERBIVORE) ? 2 : 1) * 1200000);
                player.addPoisonImmune((player.getPerkManager().hasPerkActive(DonationPerk.HERBIVORE) ? 2 : 1) * 1200000);
                player.sendMessage("You are now immune to all kinds of poison & dragonfire.");

                final long current = player.getFireImmune();
                WorldTasksManager.schedule(new WorldTask() {
                    boolean stop = false;

                    @Override
                    public void run() {
                        if (current != player.getFireImmune()) {
                            stop();
                            return;
                        }
                        if (!stop) {
                            player.sendMessage(Colors.RED + "Your cure potion is about to run out...");
                            stop = true;
                        } else {
                            stop();
                            player.sendMessage(Colors.RED + "Your cure potion has run out.");
                        }
                    }
                }, (player.getPerkManager().hasPerkActive(DonationPerk.HERBIVORE) ? 2 : 1) * 500, 100);
            }
        },
        STRONG_DUNGEONEERING_REJUVENATION_POTION(Skills.SUMMONING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int restore = (int) (Math.floor(player.getSkills().getLevelForXp(Skills.SUMMONING) * 0.22) + 10);
                if (virtualLevel + restore > realLevel)
                    return realLevel;
                return virtualLevel + restore;
            }

            @Override
            public void extra(Player player) {
                player.getPrayer().restorePrayer((int) ((int) (player.getSkills().getLevelForXp(Skills.PRAYER) * 0.22 * 10) * player.getAuraManager().getPrayerPotsRestoreMultiplier()) + 100);
            }
        },

        STRONG_WEAPON_POISON() {
            @Override
            public void extra(final Player player) {

                player.addStrongWeaponPoison(600000);
                player.sendMessage("Your attacks are now poisonous.");

                final long current = player.getStrongWeaponPoison();
                WorldTasksManager.schedule(new WorldTask() {
                    boolean stop = false;

                    @Override
                    public void run() {
                        if (current != player.getStrongWeaponPoison()) {
                            stop();
                            return;
                        }
                        if (!stop) {
                            player.sendMessage(Colors.RED + "Your weapon poison is about to run out...");
                            stop = true;
                        } else {
                            stop();
                            player.sendMessage(Colors.RED + "Your weapon poison has run out.");
                        }
                    }
                }, 500, 100);
            }
        },

        STRONG_GATHERERS_POTION(Skills.WOODCUTTING, Skills.MINING, Skills.FISHING, Skills.DIVINATION) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 6 + (realLevel * 0.06));
            }
        },

        STRONG_ARTISANS_POTION(Skills.CRAFTING, Skills.FLETCHING, Skills.SMITHING, Skills.CONSTRUCTION, Skills.FIREMAKING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 6 + (realLevel * 0.06));
            }
        },

        STRONG_NATURALISTS_POTION(Skills.COOKING, Skills.FARMING, Skills.HERBLORE, Skills.RUNECRAFTING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 6 + (realLevel * 0.06));
            }
        },

        STRONG_SURVIVALISTS_POTION(Skills.AGILITY, Skills.HUNTER, Skills.THIEVING, Skills.SLAYER) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                int level = virtualLevel > realLevel ? realLevel : virtualLevel;
                return (int) (level + 6 + (realLevel * 0.06));
            }
        },

        NECROMANCY_POTION(Skills.NECROMANCY) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 8, 1);
            }
        },

        SUPER_NECROMANCY(Skills.NECROMANCY) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 12, 2);
            }
        },

        EXTREME_NECROMANCY(Skills.NECROMANCY) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 15, 3);
            }
        },

        HUNTER_POTION(Skills.HUNTER) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 3);
            }
        },

        SUPER_HUNTER(Skills.HUNTER) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 5);
            }
        },

        EXTREME_HUNTER(Skills.HUNTER) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                // "Extreme hunter": the boost is indexed by total Hunter XP, +1 per 150,000 to +17.
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, Native950PotionEffects.extremeSkillingBoost(player.getSkills().getXp(skillId)));
            }
            @Override
            public void extra(Player player) {
                // "Extreme hunter potion": the boost holds for six minutes, reapplied every
                // 15 seconds, then resets to the base level - not a boost that decays a level a minute.
                Native950PotionBuffs.startTimedBoost(player, Skills.HUNTER);
            }
        },

        CRAFTING_POTION(Skills.CRAFTING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 3);
            }
        },

        FLETCHING_POTION(Skills.FLETCHING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 3);
            }
        },

        ARCHAEOLOGY_POTION(Skills.ARCHAEOLOGY) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 3);
            }
        },

        COOKING_POTION(Skills.COOKING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 3);
            }
        },

        SUPER_COOKING(Skills.COOKING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 5);
            }
        },

        MINING_POTION(Skills.MINING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 3);
            }
        },

        SUPER_MINING(Skills.MINING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 5);
            }
        },

        WOODCUTTING_POTION(Skills.WOODCUTTING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 3);
            }
        },

        SUPER_WOODCUTTING(Skills.WOODCUTTING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 5);
            }
        },

        SUPER_FISHING(Skills.FISHING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 5);
            }
        },

        DIVINATION_POTION(Skills.DIVINATION) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 3);
            }
        },

        SUPER_DIVINATION(Skills.DIVINATION) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 5);
            }
        },

        EXTREME_DIVINATION(Skills.DIVINATION) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                // "Extreme divination": indexed by total Divination XP, +1 per 150,000 to +17.
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, Native950PotionEffects.extremeSkillingBoost(player.getSkills().getXp(skillId)));
            }
            @Override
            public void extra(Player player) {
                // "Extreme divination potion": the boost holds for six minutes, reapplied every
                // 15 seconds, then resets to the base level - not a boost that decays a level a minute.
                Native950PotionBuffs.startTimedBoost(player, Skills.DIVINATION);
            }
        },

        INVENTION_POTION(Skills.INVENTION) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 3);
            }
        },

        SUPER_INVENTION(Skills.INVENTION) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 5);
            }
        },

        EXTREME_INVENTION(Skills.INVENTION) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                // "Extreme invention": indexed by total Invention XP, +1 per 150,000 to +17 (the
                // elite-skill table has the same XP steps, only the level column differs).
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, Native950PotionEffects.extremeSkillingBoost(player.getSkills().getXp(skillId)));
            }
            @Override
            public void extra(Player player) {
                // "Extreme invention potion": the boost holds for six minutes, reapplied every
                // 15 seconds, then resets to the base level - not a boost that decays a level a minute.
                Native950PotionBuffs.startTimedBoost(player, Skills.INVENTION);
            }
        },

        RUNECRAFTING_POTION(Skills.RUNECRAFTING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 3);
            }
        },

        SUPER_RUNECRAFTING(Skills.RUNECRAFTING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, 5);
            }
        },

        EXTREME_RUNECRAFTING(Skills.RUNECRAFTING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                // "Extreme runecrafting": indexed by total Runecrafting XP, +1 per 150,000 to +17.
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, Native950PotionEffects.extremeSkillingBoost(player.getSkills().getXp(skillId)));
            }
            @Override
            public void extra(Player player) {
                // "Extreme runecrafting potion": the boost holds for six minutes, reapplied every
                // 15 seconds, then resets to the base level - not a boost that decays a level a minute.
                Native950PotionBuffs.startTimedBoost(player, Skills.RUNECRAFTING);
            }
        },

        MAGIC_ESSENCE(Skills.MAGIC) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 8, 1);
            }
        },

        EXTENDED_SUPER_ANTIFIRE() {
            @Override
            public void extra(Player player) {
                Native950PotionEffects.antifire(player, 12 * Native950PotionEffects.MINUTE, true);
            }
        },

        EXTREME_PRAYER() {
            @Override
            public boolean canDrink(Player player) {
                Perk profane = player.getInventionManager().hasPerk(Perks.PROFANE);
                if (profane != null) {
                    player.getPackets().sendGameMessage("Your Profane Perk preventes you from drinking prayer potions.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                player.getPrayer().restorePrayer((int) (Native950PotionEffects.points(player.getSkills().getLevelForXp(Skills.PRAYER), 5.0, 70) * player.getAuraManager().getPrayerPotsRestoreMultiplier()));
            }
        },

        SUPER_ADRENALINE() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                String refusal = Native950PotionEffects.adrenalineRefusal(player);
                if (refusal != null) {
                    player.sendMessage(refusal);
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.drinkAdrenaline(player, 30);
            }
        },

        ADRENALINE_RENEWAL() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                String refusal = Native950PotionEffects.adrenalineRefusal(player);
                if (refusal != null) {
                    player.sendMessage(refusal);
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.adrenalineRenewal(player);
            }
        },

        ENHANCED_REPLENISHMENT(Native950PotionEffects.ALL_SKILLS) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.restore(virtualLevel, realLevel, 25, 8);
            }

            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                String refusal = Native950PotionEffects.adrenalineRefusal(player);
                if (refusal != null) {
                    player.sendMessage(refusal);
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.drinkAdrenaline(player, 30);
                player.getPrayer().restorePrayer((int) (Native950PotionEffects.points(player.getSkills().getLevelForXp(Skills.PRAYER), 2.5, 80) * player.getAuraManager().getPrayerPotsRestoreMultiplier()));
            }
        },

        SPIRITUAL_PRAYER(Skills.SUMMONING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.restore(virtualLevel, realLevel, 25, 7);
            }

            @Override
            public boolean canDrink(Player player) {
                Perk profane = player.getInventionManager().hasPerk(Perks.PROFANE);
                if (profane != null) {
                    player.getPackets().sendGameMessage("Your Profane Perk preventes you from drinking prayer potions.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                player.getPrayer().restorePrayer((int) (Native950PotionEffects.points(player.getSkills().getLevelForXp(Skills.PRAYER), 2.5, 70) * player.getAuraManager().getPrayerPotsRestoreMultiplier()));
                Familiar familiar = player.getFamiliar();
                if (familiar != null)
                    familiar.restoreSpecialAttack(15);
            }
        },

        GUTHIX_REST() {
            @Override
            public void extra(Player player) {
                // Wiki: cures poison with about 30 seconds of immunity, heals 500 (50 here) with the same overheal, restores 5% run energy.
                Native950PotionEffects.guthixRestImmunity(player);
                player.heal(50, 50);
                player.setRunEnergy(Math.min(100, player.getRunEnergy() + 5));
            }
        },

        SUPER_GUTHIX_REST() {
            @Override
            public boolean canDrink(Player player) {
                long remaining = Native950PotionEffects.guthixCooldownExpiry(player) - Utils.currentTimeMillis();
                if (remaining > 0) {
                    player.sendMessage("You may only drink a super Guthix rest every 30 seconds (" + ((remaining + 999) / 1000) + "s left).");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.guthixRestImmunity(player);
                player.heal(65, 65);
                Native950PotionEffects.startGuthixCooldown(player, 30_000);
            }
        },

        ELDER_OVERLOAD() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.startOverload(player, Native950PotionEffects.ELDER);
                player.getBuffDebuffTimersManager().addTimer(Timer.OVERLOADED, Native950PotionEffects.EFFECT_TICKS * 600);
            }
        },

        ELDER_OVERLOAD_SALVE() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.startOverload(player, Native950PotionEffects.ELDER);
                player.getBuffDebuffTimersManager().addTimer(Timer.OVERLOADED, Native950PotionEffects.EFFECT_TICKS * 600);
                player.getPrayer().restorePrayer((int) (Native950PotionEffects.points(player.getSkills().getLevelForXp(Skills.PRAYER), 3.5, 70) * player.getAuraManager().getPrayerPotsRestoreMultiplier()));
                Native950PotionEffects.startRenewal(player, true);
                Native950PotionEffects.antifire(player, 6 * Native950PotionEffects.MINUTE, true);
                Native950PotionEffects.poisonImmunity(player, 6 * Native950PotionEffects.MINUTE, true); // the super antipoison in the recipe: 6 min
            }
        },

        AGGROVERLOAD() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.startOverload(player, Native950PotionEffects.OVERLOAD);
                player.getBuffDebuffTimersManager().addTimer(Timer.OVERLOADED, Native950PotionEffects.EFFECT_TICKS * 600);
                player.setAggressiveDelay(Native950PotionEffects.EFFECT_TICKS + 1);
            }
        },

        HOLY_AGGROVERLOAD() {
            @Override
            public boolean canDrink(Player player) {
                if (player.getControlerManager().getControler() instanceof Wilderness || player.getControlerManager().getControler() instanceof CrucibleController || FfaZone.isOverloadChanged(player)) {
                    player.sendMessage("You cannot drink this potion here.");
                    return false;
                }
                return true;
            }

            @Override
            public void extra(Player player) {
                Native950PotionEffects.startOverload(player, Native950PotionEffects.OVERLOAD);
                player.getBuffDebuffTimersManager().addTimer(Timer.OVERLOADED, Native950PotionEffects.EFFECT_TICKS * 600);
                Native950PotionEffects.startRenewal(player, false);
                player.setAggressiveDelay(Native950PotionEffects.EFFECT_TICKS + 1);
            }
        },

        // ---------------------------------------------------------------- round 2 (stream potions2)

        /**
         * "Stamina potion": "temporarily raise the player's Agility level by 6, diminishing by 1
         * level every minute, and provide a 6-minute effect that restores run energy to 100% every
         * three seconds". The Agility boost is an ordinary boost the world restore task decays; the
         * run-energy window is {@link Native950PotionBuffs}.
         */
        STAMINA(Skills.AGILITY) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, Native950PotionBuffs.STAMINA_AGILITY_BOOST);
            }

            @Override
            public void extra(Player player) {
                Native950PotionBuffs.startStamina(player);
            }
        },

        /**
         * "Extreme cooking potion": "boosts Cooking by 1-17 levels for 6 minutes. It is similar to
         * Overload in that the boost is reapplied every 15 seconds ... After the 6 minutes have
         * passed, the boost will reset to the base level." Indexed by total Cooking experience.
         */
        EXTREME_COOKING(Skills.COOKING) {
            @Override
            public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
                return Native950PotionEffects.boost(virtualLevel, realLevel, 0, Native950PotionEffects.extremeSkillingBoost(player.getSkills().getXp(skillId)));
            }

            @Override
            public void extra(Player player) {
                Native950PotionBuffs.startTimedBoost(player, Skills.COOKING);
            }
        },

        /**
         * "Summoning renewal": "replenishes summoning points and special move points over a
         * six-minute period ... At level 99, they restore 545 summoning points and 60 special move
         * points in total." See {@link Native950PotionBuffs#summoningRenewalTotal(int)}.
         */
        SUMMONING_RENEWAL() {
            @Override
            public void extra(Player player) {
                Native950PotionBuffs.startSummoningRenewal(player);
            }
        },

        /**
         * "Harvest potion": "allows players to harvest mutated 'mega' versions of produce on
         * allotment patches for six minutes".
         */
        HARVEST() {
            @Override
            public void extra(Player player) {
                Native950PotionBuffs.startHarvest(player);
            }
        },

        /**
         * "Charming potion": "increases the base number of charms dropped by a monster by 1 for
         * 6 minutes".
         */
        CHARMING() {
            @Override
            public void extra(Player player) {
                Native950PotionBuffs.startCharming(player);
            }
        },

        /**
         * "Spirit attraction potion": "automatically collects various spirits that are typically
         * spawned while skilling for 15 minutes when consumed".
         */
        LUCK() {
            public void extra(Player player) { com.rs.game.player.client.Native950LuckPotions.start(player,2); }
        },
        ENHANCED_LUCK() {
            public void extra(Player player) { com.rs.game.player.client.Native950LuckPotions.start(player,3); }
        },
        SPIRIT_ATTRACTION() {
            @Override
            public void extra(Player player) {
                Native950PotionBuffs.startSpiritAttraction(player);
            }
        },

        /**
         * "Perfect plus potion": "A dose of perfect plus gives the effects of all of the perfect juju
         * potions. One dose lasts 4 hours. Drinking a dose of perfect plus will remove any perfect
         * juju buffs active", and while it is active the perfect juju potions themselves are refused.
         */
        PERFECT_PLUS() {
            @Override
            public void extra(Player player) {
                if (player.jujuPotions == null)
                    return;
                for (Effects perfect : PERFECT_JUJU)
                    player.jujuPotions.addActive(perfect, PERFECT_PLUS_HOURS, 0);
                player.jujuPotions.addActive(this, PERFECT_PLUS_HOURS, 0);
            }
        };

        /** "One dose lasts 4 hours" ("Perfect plus potion"). */
        static final int PERFECT_PLUS_HOURS = 4;

        /** The nine perfect juju potions a dose of perfect plus stands in for. */
        public static final Effects[] PERFECT_JUJU = {PERFECT_WOODCUTTING_JUJU, PERFECT_FARMING_JUJU, PERFECT_MINING_JUJU,
                PERFECT_SMITHING_JUJU, PERFECT_AGILITY_JUJU, PERFECT_PRAYER_JUJU, PERFECT_HERBLORE_JUJU,
                PERFECT_DUNGEONEERING_JUJU, PERFECT_FISHING_JUJU};

        /** "Perfect plus potion" is tracked on the juju manager, so it persists and expires like one. */
        public static boolean perfectPlusActive(Player player) {
            return player.jujuPotions != null && player.jujuPotions.isActive(PERFECT_PLUS);
        }

        /**
         * "while the perfect plus effect is active, perfect juju potions cannot be drunk, instead
         * giving the following chat message: You have the perfect plus potion active, which grants
         * this effect." The standard juju mining and fishing potions are explicitly NOT blocked.
         */
        static boolean refusePerfectJuju(Player player) {
            if (!perfectPlusActive(player))
                return false;
            player.sendMessage("You have the perfect plus potion active, which grants this effect.");
            return true;
        }

        private final int[] affectedSkills;
        private final String drinkMessage;

        Effects(int... affectedSkills) {
            this(null, affectedSkills);
        }

        Effects(String drinkMessage, int... affectedSkills) {
            this.drinkMessage = drinkMessage;
            this.affectedSkills = affectedSkills;
        }

        public int getAffectedSkill(Player player, int skillId, int virtualLevel, int realLevel) {
            return virtualLevel;
        }

        public boolean canDrink(Player player) {
            // "Perfect plus potion": while its effect is active the nine perfect juju potions are
            // refused with the wiki's own message. Name-based dispatch is this family's existing
            // idiom (JujuPotionManager keys its whole table off names ending in JUJU), so the nine
            // constants need no override each. The standard juju mining and fishing potions are
            // explicitly not blocked by the wiki and are not matched here.
            if (name().startsWith("PERFECT_") && name().endsWith("_JUJU"))
                return !refusePerfectJuju(player);
            return true;
        }

        public void extra(Player player) {
            // usualy unused
        }
    }

    public static void sendActivePotionTimers(Player player) {
        Map<String, Long> active = new HashMap<String, Long>();
        if (player.getPoisonImmune() > Utils.currentTimeMillis())
            active.put("poison immunity", player.getPoisonImmune());
        if (player.getFireImmune() > Utils.currentTimeMillis())
            active.put("antifire immunity", player.getFireImmune());
        if (player.getSuperAntiFire() > Utils.currentTimeMillis())
            active.put("antifire immunity", player.getSuperAntiFire());
        if (player.getOverloadDelay() > 0)
            active.put("overload", (player.getOverloadDelay() * 600) + Utils.currentTimeMillis());
        if (player.getPrayerRenewalDelay() > 0)
            active.put("prayer renewal", (player.getPrayerRenewalDelay() * 600) + Utils.currentTimeMillis());
        if (player.getSupremeOverloadDelay() > 0)
            active.put("supreme overload", (player.getSupremeOverloadDelay() * 600) + Utils.currentTimeMillis());
        if (player.getWeakWeaponPoison() > Utils.currentTimeMillis())
            active.put("weak weapon poison", player.getWeakWeaponPoison());
        if (player.getMediumWeaponPoison() > Utils.currentTimeMillis())
            active.put("medium weapon poison", player.getWeakWeaponPoison());
        if (player.getStrongWeaponPoison() > Utils.currentTimeMillis())
            active.put("strong weapon poison", player.getStrongWeaponPoison());
        if (player.getLastBonfire() > 0)
            active.put("bonfire health boost", (player.getLastBonfire() * 600) + Utils.currentTimeMillis());
        if (player.getAggressiveDelay() > 0)
            active.put("aggression", (player.getAggressiveDelay() * 600) + Utils.currentTimeMillis());
        if (player.bloodSerumDelay > 0)
            active.put("evil blood serum", (player.bloodSerumDelay * 600) + Utils.currentTimeMillis());
        if (player.naturesEssenceDelay > 0)
            active.put("nature's essence", (player.naturesEssenceDelay * 600) + Utils.currentTimeMillis());

        if (active.isEmpty()) {
            player.sendMessage("You currently have no active potion effects.");
            return;
        }

        for (Entry<String, Long> effect : active.entrySet()) {
            if (effect == null)
                continue;

            player.sendMessage("Your " + effect.getKey() + (effect.getKey().equals("bonfire health boost") ? "" : " potion effect") + " will last another " + Utils.formatActiveTimer(effect.getValue()) + ".");
        }
    }

    public static boolean shareEffect(final Player player, final Player p2, Item item, boolean boost) {
        final Pot pot = getPot(item.getId());
        if (pot == null)
            return false;
        if (!p2.getControlerManager().canPot(pot))
            return false;
        if (!pot.effect.canDrink(p2))
            return false;
        if (pot.effect.equals(Effects.OVERLOAD) || pot.effect.equals(Effects.PRAYER_RENEWAL))
            return false;
        final String name = item.getDefinitions().getName();
        if (name == null)
            return false;
        if (boost) {// the potion boosts stats
            if (pot.effect.equals(Effects.SANFEW_SERUM) || pot.effect == Effects.ANTIPOISON_PLUS_PLUS || pot.effect.equals(Effects.SUPER_ANTIPOISON) || pot.effect.equals(Effects.ANTIPOISON) || pot.effect.equals(Effects.ANTI_FIRE) || pot.effect.equals(Effects.SUPER_ANTI_FIRE) || pot.effect.equals(Effects.SUPER_ENERGY) || pot.effect.equals(Effects.ENERGY_POTION) || pot.effect.equals(Effects.SUPER_RESTORE) || pot.effect.equals(Effects.RESTORE_POTION) || pot.effect.equals(Effects.RECOVER_SPECIAL) || pot.effect.equals(Effects.PRAYER_POTION) || pot.effect.equals(Effects.SUPER_PRAYER)
                    // boost only pots
                    || pot.effect.equals(Effects.EXTREME_ATT_POTION) || pot.effect.equals(Effects.EXTREME_DEF_POTION) || pot.effect.equals(Effects.EXTREME_MAG_POTION) || pot.effect.equals(Effects.EXTREME_RAN_POTION) || pot.effect.equals(Effects.EXTREME_STR_POTION) || pot.effect.equals(Effects.ZAMORAK_BREW) || pot.effect.equals(Effects.SARADOMIN_BREW) || pot.effect.equals(Effects.SUPER_SARADOMIN_BREW)) {
                return false;
            }
        } else if (!boost) {// the potion restores stats
            if (!(pot.effect.equals(Effects.SANFEW_SERUM) || pot.effect == Effects.ANTIPOISON_PLUS_PLUS || pot.effect.equals(Effects.SUPER_ANTIPOISON) || pot.effect.equals(Effects.ANTIPOISON) || pot.effect.equals(Effects.ANTI_FIRE) || pot.effect.equals(Effects.SUPER_ANTI_FIRE) || pot.effect.equals(Effects.SUPER_ENERGY) || pot.effect.equals(Effects.ENERGY_POTION) || pot.effect.equals(Effects.SUPER_RESTORE) || pot.effect.equals(Effects.RESTORE_POTION) || pot.effect.equals(Effects.RECOVER_SPECIAL) || pot.effect.equals(Effects.PRAYER_POTION) || pot.effect.equals(Effects.SUPER_PRAYER))) {
                return false;
            }
        }
        WorldTasksManager.schedule(new WorldTask() {
            int loop;

            @Override
            public void run() {
                if (loop == 0) {
                    p2.setNextGraphics(new Graphics(734, 0, 80));
                } else if (loop == 1) {
                    for (int skillId : pot.effect.affectedSkills)
                        p2.getSkills().set(skillId, pot.effect.getAffectedSkill(p2, skillId, p2.getSkills().getLevel(skillId), p2.getSkills().getLevelForXp(skillId)));
                    pot.effect.extra(p2);// uses the effect on the other players
                    p2.getPackets().sendGameMessage(player.getDisplayName() + " has just shared the effects of their " + name.toLowerCase().replace(" (1)", "").replace(" (2)", "").replace(" (3)", "").replace(" (4)", "").replace(" (5)", "").replace(" (6)", "") + " with you.");
                    this.stop();// stops the loop
                }
                loop++;

            }
        }, 0, 1);
        return true;
    }

    public static boolean shareEffect(final Player player, Item item, int slot, final int others, final boolean boost) {
        final Pot pot = getPot(item.getId());
        if (pot == null) {
            player.getPackets().sendGameMessage("This item has no effect to share.");
            return false;
        }
        if (player.getPotDelay() > Utils.currentTimeMillis())
            return false;
        if (!player.getControlerManager().canPot(pot))
            return false;
        if (!pot.effect.canDrink(player))
            return false;
        if (pot.effect.equals(Effects.OVERLOAD) || pot.effect.equals(Effects.PRAYER_RENEWAL)) {
            player.getPackets().sendGameMessage("You cannot share the effects of this potion.");
            return false;
        }
        final String name = item.getDefinitions().getName();
        if (name == null)
            return false;
        if (boost) {// the potion boosts stats
            if (pot.effect.equals(Effects.SANFEW_SERUM) || pot.effect == Effects.ANTIPOISON_PLUS_PLUS || pot.effect == Effects.ANTIPOISON_PLUS || pot.effect.equals(Effects.SUPER_ANTIPOISON) || pot.effect.equals(Effects.ANTIPOISON) || pot.effect.equals(Effects.ANTI_FIRE) || pot.effect.equals(Effects.SUPER_ANTI_FIRE) || pot.effect.equals(Effects.SUPER_ENERGY) || pot.effect.equals(Effects.ENERGY_POTION) || pot.effect.equals(Effects.SUPER_RESTORE) || pot.effect.equals(Effects.RESTORE_POTION) || pot.effect.equals(Effects.RECOVER_SPECIAL) || pot.effect.equals(Effects.PRAYER_POTION) || pot.effect.equals(Effects.SUPER_PRAYER)
                    // boost only pots
                    || pot.effect.equals(Effects.EXTREME_ATT_POTION) || pot.effect.equals(Effects.EXTREME_DEF_POTION) || pot.effect.equals(Effects.EXTREME_MAG_POTION) || pot.effect.equals(Effects.EXTREME_RAN_POTION) || pot.effect.equals(Effects.EXTREME_STR_POTION) || pot.effect.equals(Effects.ZAMORAK_BREW) || pot.effect.equals(Effects.SARADOMIN_BREW)) {
                player.getPackets().sendGameMessage("You cannot share this potion's effects with others using this spell.");
                return true;
            }
        } else if (!boost) {// the potion restores stats
            if (!(pot.effect.equals(Effects.SANFEW_SERUM) || pot.effect == Effects.ANTIPOISON_PLUS_PLUS || pot.effect.equals(Effects.SUPER_ANTIPOISON) || pot.effect.equals(Effects.ANTIPOISON) || pot.effect.equals(Effects.ANTI_FIRE) || pot.effect.equals(Effects.SUPER_ANTI_FIRE) || pot.effect.equals(Effects.SUPER_ENERGY) || pot.effect.equals(Effects.ENERGY_POTION) || pot.effect.equals(Effects.SUPER_RESTORE) || pot.effect.equals(Effects.RESTORE_POTION) || pot.effect.equals(Effects.RECOVER_SPECIAL) || pot.effect.equals(Effects.PRAYER_POTION) || pot.effect.equals(Effects.SUPER_PRAYER))) {
                player.getPackets().sendGameMessage("You cannot share this potion's effects with others using this spell.");
                return true;
            }
        }
        player.addPotDelay(Native950PotionEffects.DRINK_DELAY_MILLIS);
        int doses2 = getDoses(pot, item) - 1;
        if (others > 0)
            doses2 -= others;
        int toPot = pot.id.length - doses2;
        if (name.contains("flask") && doses2 <= 0 && toPot >= pot.id.length) {
            player.getInventory().deleteItem(slot, new Item(item.getId(), 1));
        } else
            player.getInventory().getItems().set(slot, new Item(doses2 > 0 && toPot < pot.id.length ? pot.id[toPot] : 229, 1));
        player.getInventory().refresh(slot);
        WorldTasksManager.schedule(new WorldTask() {
            int loop;

            @Override
            public void run() {
                if (loop == 0) {
                    player.lock();
                    player.setLunarDelay(3000);// 3 seconds
                    if (boost)
                        player.getSkills().addXp(Skills.MAGIC, 88);
                    else if (!boost)
                        player.getSkills().addXp(Skills.MAGIC, 84);
                    player.setNextAnimation(new Animation(4413));
                } else if (loop == 1) {
                    for (int skillId : pot.effect.affectedSkills)
                        player.getSkills().set(skillId, pot.effect.getAffectedSkill(player, skillId, player.getSkills().getLevel(skillId), player.getSkills().getLevelForXp(skillId)));
                    player.setNextGraphics(new Graphics(734, 0, 80));
                    pot.effect.extra(player);
                    if (others > 0)
                        player.getPackets().sendGameMessage("You share the effects of your " + name.toLowerCase().replace(" (1)", "").replace(" (2)", "").replace(" (3)", "").replace(" (4)", "").replace(" (5)", "").replace(" (6)", "") + " with " + others + " other" + (others > 1 ? "s" : "") + ".", true);
                    player.unlock();
                    this.stop();
                }
                loop++;

            }
        }, 0, 1);
        return true;
    }

    public static void decantPotsInInv(Player player, int npcId, int toDoses) {
        player.lock();
        CoresManager.getServiceProvider().executeNow(new Runnable() {

            @Override
            public void run() {
                ArrayList<Item> potionsToAdd = new ArrayList<>();
                for (Pot pot : Pot.values()) {
                    if (pot == null || !pot.isPotion())
                        continue;
                    int potDoses = 0;
                    for (int i = pot.getId().length - 1; i >= 0; i--) {
                        int id = pot.getId()[i];
                        if (player.getInventory().containsItem(id, 1)) {
                            potDoses += player.getInventory().getAmountOf(id) * (pot.getId().length - i);
                        }
                        if (player.getInventory().containsItem(ItemDefinitions.getItemDefinitions(id).getCertId(), 1)) {
                            potDoses += player.getInventory().getAmountOf(ItemDefinitions.getItemDefinitions(id).getCertId()) * (pot.getId().length - i);
                        }
                    }
                    boolean hasThisPot = false;
                    for (int potItemId : pot.getId()) {
                        if (player.getInventory().containsItem(potItemId, 1))
                            hasThisPot = true;
                    }
                    for (int potItemId : pot.getNotedId()) {
                        if (player.getInventory().containsItem(potItemId, 1))
                            hasThisPot = true;
                    }
                    if (!hasThisPot)
                        continue;
                    int dosesRemoved = 0;
                    for (int i = 4; i > 0; i--) {
                        while (dosesRemoved <= potDoses && (player.getInventory().containsItem(pot.getIdForDoses(i), 1) || player.getInventory().containsItem(ItemDefinitions.getItemDefinitions(pot.getIdForDoses(i)).getCertId(), 1))) {
                            if (player.getInventory().containsItem(pot.getIdForDoses(i), 1)) {
                                player.getInventory().deleteItem(new Item(pot.getIdForDoses(i), 1));
                                dosesRemoved += i;
                            }
                            if (player.getInventory().containsItem(ItemDefinitions.getItemDefinitions(pot.getIdForDoses(i)).getCertId(), 1)) {
                                player.getInventory().deleteItem(new Item(ItemDefinitions.getItemDefinitions(pot.getIdForDoses(i)).getCertId(), 1));
                                dosesRemoved += i;
                            }
                        }
                    }
                    for (int i = toDoses; i > 0; i--) {
                        int amount = (dosesRemoved / i);
                        if (amount == 0 || dosesRemoved <= 0)
                            continue;
                        int itemId = ItemDefinitions.getItemDefinitions(pot.getIdForDoses(i)).getCertId();
                        if (itemId == -1)
                            itemId = pot.getIdForDoses(i);
                        Item item = new Item(itemId, amount);
                        potionsToAdd.add(item);
                        dosesRemoved = (dosesRemoved % i);
                    }
                }
                for (Item potion : potionsToAdd) {
                    if (potion == null)
                        continue;
                    player.getInventory().addItemDrop(potion.getId(), potion.getAmount());
                }
                Dialogue.closeNoContinueDialogue(player);
                player.getDialogueManager().startDialogue("SimpleNPCMessage", npcId, "..There you go chum!");
                player.unlock();
            }

        });

    }

    public static boolean mixPot(Player player, Item fromItem, Item toItem, int fromSlot, int toSlot) {
        if (fromItem.getId() == VIAL || toItem.getId() == VIAL) {
            Pot pot = getPot(fromItem.getId() == VIAL ? toItem.getId() : fromItem.getId());
            if (pot == null)
                return false;
            int doses = getDoses(pot, fromItem.getId() == VIAL ? toItem : fromItem);
            if (pot.isFlask()) {
                Pot potionPot = pot.toPotion();
                int doses2 = 0;
                doses2 += doses;
                doses = doses2 > potionPot.getMaxDoses() ? doses2 - potionPot.getMaxDoses() : 0;
                doses2 -= doses;
                player.getInventory().getItems().set(fromItem.getId() == VIAL ? toSlot : fromSlot, doses <= 0 ? null : new Item(pot.getIdForDoses(doses), 1));
                player.getInventory().getItems().set(fromItem.getId() == VIAL ? fromSlot : toSlot, new Item(potionPot.getIdForDoses(doses2), 1));
                player.getInventory().refresh(fromSlot);
                player.getInventory().refresh(toSlot);
                player.getPackets().sendGameMessage("You pour from one container into the other" + (doses <= 0 ? " and the glass shatters to pieces." : "."));
                return true;
            }
            if (doses == 1) {
                player.getInventory().switchItem(fromSlot, toSlot);
                player.getPackets().sendGameMessage("You pour from one container into the other.", true);
                return true;
            }
            int vialDoses = doses / 2;// 1
            doses -= vialDoses;// 2
            player.getInventory().getItems().set(fromItem.getId() == VIAL ? toSlot : fromSlot, new Item(pot.getIdForDoses(doses), 1));
            player.getInventory().getItems().set(fromItem.getId() == VIAL ? fromSlot : toSlot, new Item(pot.getIdForDoses(vialDoses), 1));
            player.getInventory().refresh(fromSlot);
            player.getInventory().refresh(toSlot);
            player.getPackets().sendGameMessage("You split the potion between the two vials.", true);
            return true;
        }
        if (fromItem.getId() == POTION_FLASK || toItem.getId() == POTION_FLASK) {
            Pot pot = getPot(fromItem.getId() == POTION_FLASK ? toItem.getId() : fromItem.getId());
            if (pot == null)
                return false;
            if (pot.isFlask()) {
                player.getPackets().sendGameMessage("Nothing interesting happens.");
                return false;
            }
            int dosesCount = 0;
            for (int i = 0; i < player.getInventory().getItems().getSize(); i++) {
                Item item = player.getInventory().getItem(i);
                if (item == null)
                    continue;
                Pot checkPot = getPot(item.getId());
                if (checkPot == null || checkPot.isFlask() || !sameType(pot, checkPot))
                    continue;
                dosesCount += getDoses(checkPot, item);
            }
            if (dosesCount < 6) {
                player.getPackets().sendGameMessage("You don't have enough doses to fill a potion flask.");
                return false;
            }
            while (dosesCount % 6 != 0)
                dosesCount--;
            if (player.getInventory().getAmountOf(POTION_FLASK) < dosesCount / 6)
                dosesCount = player.getInventory().getAmountOf(POTION_FLASK) * 6;
            if (dosesCount >= 12) {
                player.getDialogueManager().startDialogue(new Dialogue() {
                    int dosesCount = 0;

                    @Override
                    public void start() {
                        dosesCount = (int) parameters[0];
                        sendOptionsDialogue(SEND_DEFAULT_OPTIONS_TITLE, "Fill 1", "Fill 5", "Fill X", "Fill All");
                    }

                    @Override
                    public void run(int interfaceId, int componentId) {
                        if (componentId == OPTION_3) {
                            end();
                            player.sendInputInteger("Enter amount:", new InputIntegerEvent() {
                                @Override
                                public void run(Player player) {
                                    int amount = getInteger();
                                    if (amount * 6 > dosesCount)
                                        amount = dosesCount / 6;
                                    if (amount <= 0)
                                        return;
                                    fill(amount);
                                }
                            });
                            return;
                        }
                        end();
                        int amount = componentId == OPTION_1 ? 1 : componentId == OPTION_2 ? 5 : dosesCount / 6;
                        if (amount * 6 > dosesCount)
                            amount = dosesCount / 6;
                        if (amount == 0)
                            return;
                        fill(amount);

                    }

                    public void fill(int amount) {
                        int count = amount;
                        if (count == 1) {
                            fillPotionFlask(player, pot, fromItem.getId() == POTION_FLASK ? fromSlot : toSlot, true);
                            return;
                        }
                        while (count > 0) {
                            forLoop:
                            for (int i = 0; i < player.getInventory().getItems().getSize(); i++) {
                                Item item = player.getInventory().getItem(i);
                                if (item == null || item.getId() != POTION_FLASK)
                                    continue;
                                fillPotionFlask(player, pot, i, false);
                                break forLoop;
                            }
                            count--;
                        }
                        player.getPackets().sendGameMessage("You successfully filled " + amount + " " + ItemDefinitions.getItemDefinitions(pot.toFlask().getIdForDoses(6)).getName() + ".");
                    }

                    @Override
                    public void finish() {
                    }
                }, dosesCount);
                return false;
            }
            fillPotionFlask(player, pot, fromItem.getId() == POTION_FLASK ? fromSlot : toSlot, true);
            return true;
        }
        Pot pot = getPot(fromItem.getId());
        Pot pot2 = getPot(toItem.getId());
        if (pot == null || pot2 == null || !sameType(pot, pot2))
            return false;
        int doses1 = getDoses(pot, fromItem);
        int doses2 = getDoses(pot2, toItem);
        if (doses2 == pot2.getMaxDoses()) {
            player.getPackets().sendGameMessage("Nothing interesting happens.");
            return false;
        }
        doses2 += doses1;
        doses1 = doses2 > pot2.getMaxDoses() ? doses2 - pot2.getMaxDoses() : 0;
        doses2 -= doses1;
        if (doses1 == 0 && pot.isFlask())
            player.getInventory().deleteItem(fromSlot, fromItem);
        else {
            player.getInventory().getItems().set(fromSlot, new Item(doses1 > 0 ? pot.getIdForDoses(doses1) : VIAL, 1));
            player.getInventory().refresh(fromSlot);
        }
        player.getInventory().getItems().set(toSlot, new Item(pot2.getIdForDoses(doses2), 1));
        player.getInventory().refresh(toSlot);
        player.getPackets().sendGameMessage("You pour from one container into the other" + (pot.isFlask() && doses1 == 0 ? " and the glass shatters to pieces." : "."));
        return true;
    }

    public static void fillPotionFlask(Player player, Pot pot, int slotId, boolean sendMessage) {
        int removedDoses = 0;
        for (int i = 0; i < player.getInventory().getItems().getSize(); i++) {
            Item item = player.getInventory().getItem(i);
            if (item == null)
                continue;
            Pot checkPot = getPot(item.getId());
            if (checkPot == null || checkPot.isFlask() || !sameType(pot, checkPot))
                continue;
            int doses = getDoses(checkPot, item);
            int toRemove = removedDoses + doses > 6 ? 6 - removedDoses : doses;
            doses -= toRemove;
            player.getInventory().getItems().set(i, new Item(doses == 0 ? VIAL : checkPot.getIdForDoses(doses), 1));
            player.getInventory().refresh(i);
            removedDoses += toRemove;
        }
        player.getInventory().getItems().set(slotId, new Item(pot.toFlask().getIdForDoses(removedDoses), 1));
        player.getInventory().refresh(slotId);
        if (sendMessage)
            player.getPackets().sendGameMessage("You pour from one container into the other.", true);
    }

}