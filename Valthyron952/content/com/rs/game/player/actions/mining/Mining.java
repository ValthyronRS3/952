package com.rs.game.player.actions.mining;

import com.rs.game.player.client.Native950GatheringDwarvenTools;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.activites.halloween.ClueScrollDistributor;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.PerkManager.DonationPerk;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950Geodes;
import com.rs.game.player.client.Native950ItemCatalog;
import com.rs.game.player.client.Native950Mining;
import com.rs.game.player.client.Native950MiningData;
import com.rs.game.player.client.Native950OreBox;
import com.rs.game.player.client.Native950Rockertunities;
import com.rs.game.player.client.Native950Skilling;
import com.rs.game.player.actions.hunter.TrapAction;
import com.rs.game.player.actions.mining.defs.RockDefinitions;
import com.rs.game.player.content.petperks.PetPerkHandler;
import com.rs.game.player.content.items.OreBox;
import com.rs.game.player.content.skillingcontracts.impl.MiningContractList;
import com.rs.utils.Colors;
import com.rs.utils.Utils;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class Mining extends MiningBase {

    private static final int SWING_DELAY = 4;
    private static final int SEDIMENTARY_GEODE = 44816;
    private static final int IGNEOUS_GEODE = 44817;
    private static final int METAMORPHIC_GEODE = 44818;
    private static final String MINING_PROGRESS_KEY = "mining_rock_progress";
    private static final int DWARVEN_ARMY_AXE = 21340;
    /** First committed ore type this swing; juju rolls only after every yield has finished. */
    private int nativeJujuSpirit = -1;
    private final com.rs.game.player.client.Native950AchievementMining.Streak nativeStreak = new com.rs.game.player.client.Native950AchievementMining.Streak();

    private static final class MiningProgress {
        private final int objectId;
        private final int objectType;
        private final int objectRotation;
        private final int x;
        private final int y;
        private final int plane;
        private final RockDefinitions definitions;
        private final String rockKey;
        private final int oreProgress;
        private final int oresLeft;

        private MiningProgress(WorldObject rock, RockDefinitions definitions, String rockKey, int oreProgress, int oresLeft) {
            this.objectId = rock.getId();
            this.objectType = rock.getType();
            this.objectRotation = rock.getRotation();
            this.x = rock.getX();
            this.y = rock.getY();
            this.plane = rock.getPlane();
            this.definitions = definitions;
            this.rockKey = rockKey;
            this.oreProgress = oreProgress;
            this.oresLeft = oresLeft;
        }

        private boolean matches(WorldObject rock, RockDefinitions definitions) {
            return objectId == rock.getId()
                    && objectType == rock.getType()
                    && objectRotation == rock.getRotation()
                    && x == rock.getX()
                    && y == rock.getY()
                    && plane == rock.getPlane()
                    && this.definitions == definitions;
        }

        // RS3 keeps mining progress "provided they resume mining the same type of rock", which is what makes
        // rockertunities worth taking; native players therefore match on the rock family, not the object identity.
        private boolean matchesKey(String key) {
            return key != null && key.equals(rockKey);
        }
    }

    private final WorldObject rock;
    private final RockDefinitions definitions;
    /** Fourth-pass rock row; non-null only for native 950 players, and the source of every native number. */
    private final Native950MiningData.Rock row;

    private int stamina = 100;
    private int oreProgress;
    private boolean usedDeplateAurora;
    private int nativeAnimationDelay;
    private int nativeStaminaCapacity;
    private Native950Mining.PickaxeDef nativePickaxe;
    private boolean warnedPenetration;

    public Mining(WorldObject rock, RockDefinitions definitions) {
        this.rock = rock;
        this.definitions = definitions;
        this.row = null;
    }

    /** Native 950 entry point: every level, durability, hardness, multiplier and threshold comes from the row. */
    public Mining(WorldObject rock, Native950MiningData.Rock row) {
        this.rock = rock;
        this.row = row;
        this.definitions = Native950Mining.legacy(row);
    }

    private boolean checkAll(Player player) {
        if (player.isNative950()) return checkNative(player);
        player.closeInterfaces();
        if (!hasUsablePickaxe(player)) {
            player.getPackets().sendObjectMessage(1, 15263739, rock,
                    "You need a pickaxe to mine the " + rock.getDefinitions().name + ".");
            return false;
        }
        if (!setMiningTool(player)) {
            player.getPackets().sendPlayerMessage(1, 15263739, player,
                    "You don't have the required level to use this pickaxe.", true);
            return false;
        }
        if (!hasMiningLevel(player))
            return false;
        if (!hasRoomForMinedResource(player)) {
            player.sendMessage("Inventory full. To make more room, sell, drop or bank something.");
            player.getPackets().sendPlayerMessage(1, 15263739, player,
                    "Inventory full. To make more room, sell, drop or bank something.", true);
            return false;
        }
        return true;
    }

    private boolean hasRoomForMinedResource(Player player) {
        if (player.getInventory().hasFreeSlots())
            return true;
        if (definitions == RockDefinitions.GEM_ROCK || definitions == RockDefinitions.Donor_Ore)
            return false;
        int oreId = definitions.getOreId();
        return oreId != -1 && OreBox.canStore(player, oreId, 1);
    }

    private boolean checkRock() {
        return World.containsObjectWithId(rock, rock.getId());
    }

    private boolean restoreOreProgress(Player player) {
        Object saved = player.getTemporaryAttributtes().get(MINING_PROGRESS_KEY);
        if (saved instanceof MiningProgress) {
            MiningProgress progress = (MiningProgress) saved;
            if (row != null ? progress.matchesKey(row.key) : progress.matches(rock, definitions)) {
                oreProgress = Math.max(0, Math.min(progress.oreProgress, getRockDurability() - 1));
                player.oresLeft = Math.max(0, progress.oresLeft);
                return true;
            }
        }
        clearOreProgress(player);
        return false;
    }

    private void saveOreProgress(Player player) {
        if (oreProgress <= 0 && (!canDeplete() || player.oresLeft <= 0)) {
            clearOreProgress(player);
            return;
        }
        player.getTemporaryAttributtes().put(MINING_PROGRESS_KEY,
                new MiningProgress(rock, definitions, row == null ? null : row.key, oreProgress, player.oresLeft));
    }

    private void clearOreProgress(Player player) {
        player.getTemporaryAttributtes().remove(MINING_PROGRESS_KEY);
    }

    private int getMiningDelay(Player player) {
        return TrapAction.getSkillChompa(player) != -1 ? 3 : SWING_DELAY;
    }

    private boolean hasMiningLevel(Player player) {
        int required = row != null ? row.level : definitions.getLevel();
        if (required > player.getSkills().getLevel(Skills.MINING)) {
            player.sendMessage("You need a Mining level of " + required + " to mine this rock.");
            return false;
        }
        return true;
    }

    private double masterMinerperk(Player player) {
        return player.getPerkManager().hasPerkActive(DonationPerk.MASTER_MINER) ? 1.25 : 1.0;
    }

    private double miningSuit(Player player) {
        double xpBoost = 1.0;
        if (player.getEquipment().getHatId() == 20789)
            xpBoost *= 1.01;
        if (player.getEquipment().getChestId() == 20791)
            xpBoost *= 1.01;
        if (player.getEquipment().getLegsId() == 20790)
            xpBoost *= 1.01;
        if (player.getEquipment().getBootsId() == 20788)
            xpBoost *= 1.01;
        if (player.getEquipment().getHatId() == 20789 && player.getEquipment().getChestId() == 20791
                && player.getEquipment().getLegsId() == 20790 && player.getEquipment().getBootsId() == 20788)
            xpBoost *= 1.01;
        if (hasGolemOutfit(player))
            xpBoost *= 1.07;
        return xpBoost;
    }

    private boolean hasGolemOutfit(Player player) {
        if (player.getEquipment().getHatId() == 31575 && player.getEquipment().getChestId() == 31576
                && player.getEquipment().getLegsId() == 31577 && player.getEquipment().getGlovesId() == 31578
                && player.getEquipment().getBootsId() == 31579)
            return true;
        if (player.getEquipment().getHatId() == 31580 && player.getEquipment().getChestId() == 31581
                && player.getEquipment().getLegsId() == 31582 && player.getEquipment().getGlovesId() == 31583
                && player.getEquipment().getBootsId() == 31584)
            return true;
        if (player.getEquipment().getHatId() == 31585 && player.getEquipment().getChestId() == 31586
                && player.getEquipment().getLegsId() == 31587 && player.getEquipment().getGlovesId() == 31588
                && player.getEquipment().getBootsId() == 31589)
            return true;
        return player.getEquipment().getHatId() == 31590 && player.getEquipment().getChestId() == 31591
                && player.getEquipment().getLegsId() == 31592 && player.getEquipment().getGlovesId() == 31593
                && player.getEquipment().getBootsId() == 31594;
    }

    private boolean hasUsablePickaxe(Player player) {
        if (TrapAction.getSkillChompa(player) != -1)
            return true;
        if (getAugmentedMiningTool(player) != null)
            return true;
        return getBestPickaxeId(player) != -1;
    }

    private boolean setMiningTool(Player player) {
        int skillChompa = TrapAction.getSkillChompa(player);
        if (skillChompa != -1) {
            int requiredLevel = skillChompa == 40995 ? 71 : 31 + (10 * (skillChompa - 31595));
            if (player.getSkills().getLevel(Skills.MINING) >= requiredLevel) {
                emoteId = 23793;
                pickaxeTime = requiredLevel;
                return true;
            }
            player.sendMessage("You need a Mining level of " + requiredLevel + " to use this skillchompa.");
            return false;
        }

        Item augmentedTool = getAugmentedMiningTool(player);
        if (augmentedTool != null) {
            String name = augmentedTool.getName().toLowerCase();
            if (name.contains("earth and song")) {
                emoteId = 32618;
                pickaxeTime = 90;
            } else if (name.contains("crystal")) {
                emoteId = 28305;
                pickaxeTime = 70;
            } else {
                emoteId = 28304;
                pickaxeTime = 60;
            }
            return true;
        }

        int pickaxeId = getBestPickaxeId(player);
        if (pickaxeId == -1)
            return false;
        emoteId = getPickaxeAnimation(pickaxeId);
        pickaxeTime = getPickaxeTier(pickaxeId);
        return true;
    }

    private Item getAugmentedMiningTool(Player player) {
        Item weapon = player.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if (weapon == null || weapon.getInventionData() == null)
            return null;
        String name = weapon.getName().toLowerCase();
        if (name.contains("pickaxe") || name.contains("earth and song"))
            return weapon;
        return null;
    }

    private Item getInventionMiningTool(Player player) {
        Item weapon = getAugmentedMiningTool(player);
        return weapon != null ? weapon : null;
    }

    private int getBestPickaxeId(Player player) {
        int[] ids = {
                44834, 45642, 45154, 29522, 32646, 46372, 20786, 15259, 13661, 29662, 29654, 20785, 1275,
                20783, 1271, 20784, 1273, 20782, 1269, 20781, 1267, 20780, 1265
        };
        int level = player.getSkills().getLevel(Skills.MINING);
        for (int id : ids) {
            if (level < getPickaxeRequiredLevel(id))
                continue;
            if (player.getEquipment().getWeaponId() == id
                    || player.getInventory().containsItem(id, 1)
                    || player.getToolBelt().contains(id))
                return id;
        }
        return -1;
    }

    private int getPickaxeRequiredLevel(int itemId) {
        switch (itemId) {
            case 44834:
            case 45642:
                return 90;
            case 45154:
            case 29522:
                return 80;
            case 32646:
            case 46372:
                return 70;
            case 20786:
            case 15259:
                return 60;
            case 13661:
            case 29662:
            case 29654:
            case 20785:
            case 1275:
                return 50;
            case 20783:
            case 1271:
                return 40;
            case 20784:
            case 1273:
                return 30;
            case 20782:
            case 1269:
                return 20;
            case 20781:
            case 1267:
                return 10;
            default:
                return 1;
        }
    }

    private int getPickaxeTier(int itemId) {
        switch (itemId) {
            case 44834:
            case 45642:
                return 90;
            case 45154:
            case 29522:
                return 80;
            case 32646:
            case 46372:
                return 70;
            case 20786:
            case 15259:
                return 60;
            case 13661:
            case 29662:
            case 29654:
            case 20785:
            case 1275:
                return 50;
            case 20783:
            case 1271:
                return 40;
            case 20784:
            case 1273:
                return 30;
            case 20782:
            case 1269:
                return 20;
            case 20781:
            case 1267:
                return 10;
            default:
                return 1;
        }
    }

    private int getPickaxeAnimation(int itemId) {
        switch (itemId) {
            case 44834:
                return 32618;
            case 45642:
                return 32611;
            case 45154:
                return 32606;
            case 46372:
                return 32603;
            case 29522:
            case 32646:
                return 25062;
            case 20786:
            case 15259:
                return 12190;
            case 13661:
                return 10222;
            case 29662:
            case 29654:
            case 20785:
            case 1275:
                return 32566;
            case 20783:
            case 1271:
                return 32562;
            case 20784:
            case 1273:
                return 32558;
            case 20782:
            case 1269:
                return 32552;
            case 20781:
            case 1267:
                return 32548;
            default:
                return 32540;
        }
    }

    private int rollMiningDamage(Player player) {
        int miningLevel = player.getSkills().getLevel(Skills.MINING);
        int strengthLevel = player.getSkills().getLevel(Skills.STRENGTH);
        int tier = Math.max(1, pickaxeTime);
        int minDamage = Math.max(2, tier / 2);
        int maxDamage = Math.max(minDamage + 1, tier + (tier / 2));
        int damage = ThreadLocalRandom.current().nextInt(minDamage, maxDamage + 1);

        damage += Math.max(0, miningLevel - definitions.getLevel()) / 4;
        damage += Math.max(0, strengthLevel) / 20;

        int hardness = getRockHardness();
        if (hardness > 0 && tier < hardness) {
            damage = Math.max(1, (int) Math.round(damage * Math.max(0.10, tier / (double) hardness)));
        }

        if (!player.isNative950()) {
            if (stamina == 100) damage = (int) Math.round(damage * 1.25);
            else if (stamina > 0) damage = (int) Math.round(damage * 1.125);
        }

        damage = (int) Math.round(damage * player.getAuraManager().getMiningAccurayMultiplier());
        if (player.getPerkManager().hasPerkActive(DonationPerk.MASTER_MINER))
            damage = (int) Math.round(damage * 1.10);
        if (hasGolemOutfit(player))
            damage = (int) Math.round(damage * 1.07);

        if (ThreadLocalRandom.current().nextDouble() < getCriticalChance(player)) {
            damage += getCriticalSwingBonus(miningLevel);
            if (!player.isNative950())
                player.applyHit(new Hit(player, 0, Hit.HitLook.MINING_CRITCAL_SWING));
            player.sendMessage("<col=f2490c>Critical swing!");
        }
        if (player.isNative950())
            damage = (int) Math.floor(damage * Native950Mining.staminaMultiplier(miningLevel, stamina, nativeStaminaCapacity));
        // 2019 RS3 caps a single swing at 100% of the rock's durability; any
        // carried progress comes from the previous partial ore, not one huge hit.
        return Math.max(1, Math.min(damage, getRockDurability()));
    }

    /**
     * RS3 Mining#Damage: {@code Mining + floor(Strength/10) + roll(pickMin..pickMax) + crit + min(pen - hardness, 0)},
     * multiplied by the stamina factor and capped at 100 % of the rock's durability. A rockertunity replaces the
     * random roll with the rounded-down average and multiplies the whole swing.
     */
    /** SKILLS15 mining: test seam for the native critical-swing roll (the acceptance pins it; live it is uniform). */
    public static java.util.function.DoubleSupplier nativeCriticalRoll = () -> ThreadLocalRandom.current().nextDouble();

    private int nativeSwingDamage(Player player, int rockertunity) {
        int miningLevel = player.getSkills().getLevel(Skills.MINING);
        int strengthLevel = player.getSkills().getLevel(Skills.STRENGTH);
        int min = nativePickaxe.minDamage, max = nativePickaxe.maxDamage;
        int roll = rockertunity > 0 ? (min + max) / 2
                : ThreadLocalRandom.current().nextInt(min, max + 1);
        int penalty = Math.min(nativePickaxe.penetration - getRockHardness(), 0);
        if (penalty < 0 && !warnedPenetration) {
            warnedPenetration = true;
            player.sendMessage("<col=eb2f2f>Your pickaxe is a lower level than this mining node, so you are getting reduced rates.");
        }
        // Ring of Whispers: "+3 Mining damage per swing".
        int damage = miningLevel + Math.max(0, strengthLevel) / 10 + roll + penalty
                + com.rs.game.player.client.Native950MiningBoosts.swingDamage(player);
        boolean criticalSwing = nativeCriticalRoll.getAsDouble() < getCriticalChance(player);
        if (criticalSwing) {
            damage += getCriticalSwingBonus(miningLevel) + com.rs.game.player.client.Native950MiningBoosts.criticalDamage(player);
            // SKILLS15 mining: retail shows hitmark 243 "Critical swing!" on the miner (wiki Mining#Critical swing: "A popup
            // occurs whenever a critical swing is hit"), not a chat line; the Mining hitsplats setting can hide it.
            com.rs.game.player.client.Native950MiningHitsplats.critical(player);
            com.rs.game.player.client.Native950InventionAccumulators.event(player, Skills.MINING); // BIG8P2 invention: mining accumulator
        }
        damage = Math.max(1, damage);
        if (rockertunity > 0) damage *= rockertunity;
        if (com.rs.game.player.client.Native950LeagueRelics.survivalist(player) && (criticalSwing || rockertunity > 0)) damage *= 2;
        if (row.staminaDrain)
            damage = (int) Math.floor(damage * Native950Mining.staminaMultiplier(miningLevel, stamina, nativeStaminaCapacity));
        damage = Math.max(1, Math.min(damage, getRockDurability()));
        Native950Mining.lastSwingDamage = damage;
        return damage;
    }

    private double getCriticalChance(Player player) {
        if (row != null) return row.criticalChance(player.getSkills().getLevel(Skills.MINING))
                + com.rs.game.player.client.Native950MiningBoosts.criticalChance(player); // magic golem outfit, Tagga's corehammer
        if (!isCoreRock())
            return 0.10;
        int level = player.getSkills().getLevel(Skills.MINING);
        if (level >= definitions.getLevel() + 8)
            return 0.20;
        if (level >= definitions.getLevel() + 3)
            return 0.15;
        return 0.10;
    }

    private int getCriticalSwingBonus(int level) {
        if (level >= 105) return 105;
        if (level >= 99) return 100;
        if (level >= 87) return 95;
        if (level >= 84) return 90;
        if (level >= 79) return 85;
        if (level >= 74) return 80;
        if (level >= 65) return 75;
        if (level >= 61) return 70;
        if (level >= 59) return 65;
        if (level >= 52) return 60;
        if (level >= 44) return 55;
        if (level >= 43) return 50;
        if (level >= 34) return 45;
        if (level >= 32) return 40;
        if (level >= 24) return 35;
        if (level >= 22) return 30;
        if (level >= 17) return 25;
        if (level >= 11) return 20;
        if (level >= 9) return 15;
        if (level >= 3) return 10;
        return 5;
    }

    private int getRockDurability() {
        if (row != null) return row.durability;
        switch (definitions) {
            case Copper_Ore:
            case Tin_Ore:
            case CLAY:
            case SOFT_CLAY:
                return 40;
            case Iron_Ore:
                return 120;
            case Coal_Ore:
                return 140;
            case Mithril_Ore:
                return 240;
            case Adamant_Ore:
            case LUMINITE_ORE:
                return 380;
            case Runite_Ore:
                return 600;
            case ORICHALCITE_ORE:
            case DRAKOLITH_ORE:
                return 1000;
            case NECRITE_ORE:
            case PHASMATITE_ORE:
                return 1300;
            case BANE_ORE:
                return 1700;
            case LIGHT_ORE:
            case DARK_ORE:
                return 2000;
            case LRC_Coal_Ore:
                return 500;
            case LRC_Gold_Ore:
                return 750;
            case GEM_ROCK:
                return 80;
            case SEREN_STONE:
                return 1500;
            default:
                return Math.max(80, definitions.getOreBaseTime() * 8);
        }
    }

    private int getRockHardness() {
        if (row != null) return row.hardness;
        switch (definitions) {
            case Iron_Ore:
                return 5;
            case Coal_Ore:
                return 15;
            case Mithril_Ore:
                return 30;
            case Adamant_Ore:
            case LUMINITE_ORE:
                return 50;
            case Runite_Ore:
                return 75;
            case ORICHALCITE_ORE:
            case DRAKOLITH_ORE:
                return 105;
            case NECRITE_ORE:
            case PHASMATITE_ORE:
                return 140;
            case BANE_ORE:
                return 180;
            case LIGHT_ORE:
            case DARK_ORE:
                return 225;
            default:
                return 0;
        }
    }

    private double getRockXpMultiplier() {
        if (row != null) return row.xpMultiplier;
        switch (definitions) {
            case Copper_Ore:
            case Tin_Ore:
                return 0.66;
            case Iron_Ore:
                return 0.68;
            case Coal_Ore:
                return 0.70;
            case Mithril_Ore:
                return 0.72;
            case Adamant_Ore:
            case LUMINITE_ORE:
                return 0.74;
            case Runite_Ore:
                return 0.76;
            case ORICHALCITE_ORE:
            case DRAKOLITH_ORE:
                return 0.78;
            case NECRITE_ORE:
            case PHASMATITE_ORE:
                return 0.80;
            case BANE_ORE:
                return 0.82;
            case LIGHT_ORE:
            case DARK_ORE:
                return 0.84;
            default:
                return Math.max(0.25, definitions.getXp() / Math.max(100.0, getRockDurability()));
        }
    }

    private boolean isCoreRock() {
        if (row != null) return row.core;
        switch (definitions) {
            case Copper_Ore:
            case Tin_Ore:
            case Iron_Ore:
            case Coal_Ore:
            case Mithril_Ore:
            case Adamant_Ore:
            case LUMINITE_ORE:
            case Runite_Ore:
            case ORICHALCITE_ORE:
            case DRAKOLITH_ORE:
            case NECRITE_ORE:
            case PHASMATITE_ORE:
            case BANE_ORE:
            case LIGHT_ORE:
            case DARK_ORE:
                return true;
            default:
                return false;
        }
    }

    private boolean canDeplete() {
        // "Mining rocks do not deplete" (Mining#Rocks) since the 2019 rework; the depletion path stays for the
        // original 910 routes only.
        if (row != null) return false;
        return !isCoreRock()
                && definitions != RockDefinitions.Donor_Ore
                && definitions != RockDefinitions.SEREN_STONE
                && definitions.getEmptyId() != -1;
    }

    private int getOreBaseQuantity() {
        if (row != null) return row.quantity;
        if (definitions == RockDefinitions.LRC_Coal_Ore || definitions == RockDefinitions.LRC_Gold_Ore)
            return 5;
        return 1;
    }

    private int getDoubleOreChance(Player player) {
        if (row != null) return row.doubleOrePercent(player.getSkills().getLevel(Skills.MINING));
        if (!isCoreRock())
            return 0;
        int overLevel = player.getSkills().getLevel(Skills.MINING) - definitions.getLevel();
        if ((definitions == RockDefinitions.BANE_ORE && overLevel >= 6)
                || ((definitions == RockDefinitions.LIGHT_ORE || definitions == RockDefinitions.DARK_ORE) && overLevel >= 8))
            return 10;
        if (overLevel >= 2)
            return 5;
        return 0;
    }

    private int getStoneSpiritId() {
        switch (definitions) {
            case Copper_Ore:
                return 44799;
            case Tin_Ore:
                return 44800;
            case Iron_Ore:
                return 44801;
            case Coal_Ore:
            case LRC_Coal_Ore:
                return 44804;
            case Mithril_Ore:
                return 44805;
            case LUMINITE_ORE:
                return 44806;
            case Adamant_Ore:
                return 44807;
            case Runite_Ore:
                return 44808;
            case ORICHALCITE_ORE:
                return 44809;
            case DRAKOLITH_ORE:
                return 44810;
            case NECRITE_ORE:
                return 44811;
            case PHASMATITE_ORE:
                return 44812;
            case BANE_ORE:
                return 44813;
            case LIGHT_ORE:
                return 44814;
            case DARK_ORE:
                return 44815;
            case Silver_Ore:
                return 44802;
            case Gold_Ore:
            case LRC_Gold_Ore:
                return 44803;
            default:
                return -1;
        }
    }

    private void rollGeode(Player player) {
        if (!isCoreRock())
            return;
        int chance = 5;
        if (player.getSkills().getLevel(Skills.MINING) >= definitions.getLevel() + 8)
            chance = 15;
        else if (player.getSkills().getLevel(Skills.MINING) >= definitions.getLevel() + 3)
            chance = 10;
        if (ThreadLocalRandom.current().nextInt(100) >= chance)
            return;
        int geode = getGeodeId();
        if (ThreadLocalRandom.current().nextInt(100) == 0)
            geode = METAMORPHIC_GEODE;
        player.getInventory().addItemDrop(geode, 1);
        player.sendMessage("<col=f2490c>You find " + Utils.getAorAn(ItemDefinitions.getItemDefinitions(geode).getName().toLowerCase()) + ".");
    }

    private int getGeodeId() {
        switch (definitions) {
            case ORICHALCITE_ORE:
            case DRAKOLITH_ORE:
            case NECRITE_ORE:
            case PHASMATITE_ORE:
            case BANE_ORE:
            case LIGHT_ORE:
            case DARK_ORE:
                return IGNEOUS_GEODE;
            default:
                return SEDIMENTARY_GEODE;
        }
    }

    private void addOre(Player player, double xpForProc) {
        if (definitions == RockDefinitions.Donor_Ore) {
            addDonorOre(player, xpForProc);
            return;
        }
        if (definitions == RockDefinitions.GEM_ROCK) {
            addGem(player, xpForProc);
            return;
        }
        if (definitions.getOreId() == -1)
            return;

        int oreId = getOreId();
        int amount = getOreBaseQuantity();
        int doubleOreChance = getDoubleOreChance(player);
        if (doubleOreChance > 0 && ThreadLocalRandom.current().nextInt(100) < doubleOreChance)
            amount++;

        int stoneSpirit = getStoneSpiritId();
        if (stoneSpirit != -1 && player.getInventory().containsItem(stoneSpirit, 1)) {
            player.getInventory().deleteItem(stoneSpirit, 1);
            amount += getOreBaseQuantity();
            player.sendMessage("<col=f2490c>Your stone spirit grants you extra ore.");
            if (player.isNative950() && com.rs.game.player.client.Native950HerbloreJuju.perfectMining(player)) stamina = nativeStaminaCapacity > 0 ? nativeStaminaCapacity : 100; // SKILLS11P2 herblore: perfect juju mining refills stamina
        }
        if (player.isNative950()) com.rs.game.player.client.Native950HerbloreJuju.mined(player, stoneSpirit); // SKILLS11 herblore: juju mining stone spirit (10%)

        if (player.isNative950()) {
            com.rs.game.player.client.Native950LeagueRelics.Yield gathered = com.rs.game.player.client.Native950LeagueRelics.yield(player, Skills.MINING, oreId, amount);
            oreId = gathered.id;
            amount = gathered.amount;
            if (gathered.banked) {
                for (int i = 0; i < amount; i++) player.addOresMined();
                MiningContractList.listen(player, definitions, amount);
                player.sendMessage("The ore is sent to your bank.", true);
                return;
            }
        }
        Item ore = new Item(oreId, amount);
        Item weapon = getInventionMiningTool(player);
        if (player.getInventionManager().procGathering(weapon, ore, Skills.MINING, xpForProc)) {
            int remaining = OreBox.store(player, oreId, amount);
            if (remaining > 0)
                player.getInventory().addItemDrop(new Item(oreId, remaining));
        }
        for (int i = 0; i < amount; i++)
            player.addOresMined();
        MiningContractList.listen(player, definitions, amount);
        player.sendMessage("You mine " + (amount > 1 ? amount + " " : "some ")
                + ore.getName().toLowerCase() + "; ores mined: " + Colors.PBLUE
                + Utils.getFormattedNumber(player.getOresMined()) + "</col>.", true);
        ClueScrollDistributor.givePlayerClueScrollIfProbable(player, ClueScrollDistributor.SKILLING_PERCENT);
        PetPerkHandler.handleExtraArms(player, new Item(oreId, 1));
    }

    private int getOreId() {
        int oreId = definitions.getOreId();
        if (definitions == RockDefinitions.Granite_Ore)
            return oreId + (Utils.getRandom(2) * 2);
        if (definitions == RockDefinitions.Sandstone_Ore)
            return oreId + (Utils.getRandom(3) * 2);
        return oreId;
    }

    private void addDonorOre(Player player, double xpForProc) {
        int[] ores = { 438, 436, 440, 453, 444, 447, 449, 451, 44830 };
        int oreId = ores[ThreadLocalRandom.current().nextInt(ores.length)];
        Item ore = new Item(oreId, 1);
        Item weapon = getInventionMiningTool(player);
        if (player.getInventionManager().procGathering(weapon, ore, Skills.MINING, xpForProc)) {
            int remaining = OreBox.store(player, oreId, 1);
            if (remaining > 0)
                player.getInventory().addItemDrop(ore);
        }
        player.addOresMined();
        RockDefinitions def = RockDefinitions.get(oreId);
        if (def != null)
            MiningContractList.listen(player, def, 1);
        player.sendMessage("You mine some " + ore.getName().toLowerCase() + "; ores mined: "
                + Colors.RED + Utils.getFormattedNumber(player.getOresMined()) + "</col>.", true);
        PetPerkHandler.handleExtraArms(player, ore);
    }

    private void addGem(Player player, double xpForProc) {
        int gemId;
        if ((rock.getId() == 112998 || rock.getId() == 112999) && ThreadLocalRandom.current().nextInt(2500) == 0) {
            gemId = 6571;
        } else {
            int[] gems = { 1625, 1627, 1629, 1623, 1621, 1619, 1617, 1631 };
            gemId = gems[ThreadLocalRandom.current().nextInt(gems.length)];
        }
        Item gem = new Item(gemId, 1);
        Item weapon = getInventionMiningTool(player);
        if (player.getInventionManager().procGathering(weapon, gem, Skills.MINING, xpForProc))
            player.getInventory().addItem(gem);
        player.addOresMined();
        player.sendMessage("You mine " + Utils.getAorAn(gem.getName().toLowerCase()) + "; ores mined: "
                + Colors.RED + Utils.getFormattedNumber(player.getOresMined()) + "</col>.", true);
    }

    private boolean handleDepletion(Player player) {
        if (!canDeplete())
            return false;
        if (!usedDeplateAurora && (1 + Math.random()) < player.getAuraManager().getChanceNotDepleteMN_WC()) {
            usedDeplateAurora = true;
            return false;
        }
        if (--player.oresLeft > 0)
            return false;
        player.oresLeft = 0;
        World.spawnTemporaryObjectWithReplacement(
                new WorldObject(definitions.getEmptyId(), rock.getType(), rock.getRotation(), rock.getX(), rock.getY(), rock.getPlane()),
                rock, definitions.getRespawnDelay());
        player.setNextAnimation(new Animation(-1));
        return true;
    }

    private void processSwing(Player player) {
        int skillChompa = TrapAction.getSkillChompa(player);
        if (skillChompa != -1)
            player.getEquipment().removeAmmo(skillChompa, -1);
        int damage = rollMiningDamage(player);
        oreProgress += damage;
        stamina = Math.max(0, stamina - 10);
        World.sendGraphics(null, new Graphics(stamina == 100 ? 7169 : 7168), rock);

        double xp = damage * getRockXpMultiplier() * 0.4 * miningSuit(player) * masterMinerperk(player);
        Item weapon = getInventionMiningTool(player);
        player.getInventionManager().processSkillXp(Skills.MINING, xp, weapon);
        player.getSkills().addXp(Skills.MINING, xp);
        rollGeode(player);

        int percent = Math.min(100, (int) Math.round((oreProgress * 100.0) / getRockDurability()));
        player.getPackets().sendPlayerMessage(1, 15263739,
                "<col=f2490c>Stamina: " + stamina + "%<br><col=0867af>Ore: " + percent + "%", false);
    }

    @Override
    public boolean process(Player player) {
        if (player.isNative950()) {
            if (!checkNative(player)) return false;
            nativeStreak.tick(player,row.staminaDrain);
            if (--nativeAnimationDelay <= 0) {
                player.setNextAnimation(new Animation(emoteId));
                nativeAnimationDelay = Native950Mining.animationDelay(emoteId);
            }
            return true;
        }
        setAnimationAndGFX(player);
        player.faceObject(rock);
        return checkRock() && checkAll(player);
    }

    @Override
    public int processWithDelay(Player player) {
        if (player.isNative950()) return processNativeWithDelay(player);
        if (!hasRoomForMinedResource(player)) {
            player.setNextAnimation(new Animation(-1));
            player.sendMessage("Inventory full. To make more room, sell, drop or bank something.");
            return -1;
        }

        processSwing(player);
        int durability = getRockDurability();
        while (oreProgress >= durability) {
            oreProgress -= durability;
            addOre(player, Math.max(1.0, durability * getRockXpMultiplier() * 0.4));
            int skillChompa = TrapAction.getSkillChompa(player);
            if (skillChompa != -1)
                World.sendGraphics(null, new Graphics(3037), new WorldTile(rock));
            if (handleDepletion(player))
                return -1;
            if (!hasRoomForMinedResource(player)) {
                player.setNextAnimation(new Animation(-1));
                player.sendMessage("Inventory full. To make more room, sell, drop or bank something.");
                saveOreProgress(player);
                return -1;
            }
        }
        saveOreProgress(player);
        return getMiningDelay(player);
    }

    @Override
    public boolean start(Player player) {
        if (!checkAll(player))
            return false;
        stamina = 100;
        boolean restoredProgress = restoreOreProgress(player);
        if (player.isNative950()) {
            // Stamina is refilled completely on every click (Mining#Stamina).
            nativeStaminaCapacity = Native950Mining.staminaCapacity(player.getSkills().getLevel(Skills.MINING), player.getSkills().getLevel(Skills.AGILITY));
            stamina = nativeStaminaCapacity;
            nativeStreak.refill(player,row.staminaDrain);
            Native950Rockertunities.mining(player, row);
            if (row.noOutput) oreProgress = com.rs.game.player.client.Native950MiningLavaFlow.storedProgress(player); // SKILLS15 mining: the nymph bar survives logout/world hops
            player.setNextFaceWorldTile(rock);
            player.setNextAnimation(new Animation(emoteId));
            nativeAnimationDelay = Native950Mining.animationDelay(emoteId);
            nativeGauges(player);
            player.sendMessage("You swing your pickaxe at the rock.", true);
            setActionDelay(player, getMiningDelay(player));
            return true;
        }
        int skillChompa = TrapAction.getSkillChompa(player);
        player.sendMessage(
                skillChompa != -1 ? "You throw a skillchompa at the rock." : "You swing your pickaxe at the rock.",
                true);
        if (!restoredProgress) {
            int oreLife = definitions.getOreLife();
            player.oresLeft = oreLife > 0 ? (oreLife == 1 ? 1 : Utils.inclusive(1, oreLife)) : player.getInventory().getFreeSlots();
        }
        setActionDelay(player, getMiningDelay(player));
        return true;
    }

    @Override
    public void stop(Player player) {
        if (player.isNative950()) {
            nativeStreak.reset();
            player.setNextAnimation(new Animation(-1));
            Native950Mining.clearProgress(player);
            if (Native950Mining.current(rock))
                saveOreProgress(player);
            else
                clearOreProgress(player);
            setActionDelay(player, 3);
            return;
        }
        if (checkRock())
            saveOreProgress(player);
        else
            clearOreProgress(player);
        super.stop(player);
    }

    /** Same action lifecycle, ordinary yield and RS3 damage formula for native 950 players. */
    private boolean checkNative(Player player) {
        if (row == null || Native950Mining.rock(rock) != row || !Native950Mining.current(rock)
                || player.isDead() || player.hasFinished() || player.isLocked()
                || !Native950Mining.inReach(player, rock)) return false;
        if (!hasMiningLevel(player)) return false;
        if (!com.rs.game.player.client.Native950MiningSandstone.canMine(player,rock)) return false;
        String questRefusal = com.rs.game.player.client.Native950MiningSkills15.refusal(player, row); // SKILLS15 mining: one quest predicate per new rock
        if (questRefusal != null) { player.sendMessage(questRefusal); return false; }
        Native950Mining.PickaxeDef pickaxe = Native950Mining.bestPickaxe(player);
        if (pickaxe == null) {
            player.sendMessage("You need a pickaxe you have the Mining level to use.");
            return false;
        }
        if (!nativeOutputsAvailable()) {
            player.sendMessage("That rock is not available for mining yet.");
            return false;
        }
        if (!nativeHasRoom(player)) {
            player.sendMessage("Inventory full. To make more room, sell, drop or bank something.");
            return false;
        }
        nativePickaxe = pickaxe;
        emoteId = Native950GatheringDwarvenTools.claim(player,Native950GatheringDwarvenTools.RAMHAMMER)!=null
                ? Native950GatheringDwarvenTools.animation(Native950GatheringDwarvenTools.RAMHAMMER):Native950Mining.animation(pickaxe);
        pickaxeTime = pickaxe.tier;
        return emoteId >= 0;
    }

    /** A repeated Mine on the same live rock replenishes stamina without postponing the next swing. */
    public boolean nativeReclickMatches(Player player, WorldObject target) {
        return player.isNative950() && target==rock && row!=null && player.getActionManager().getAction()==this
                && player.isActive() && !player.hasFinished() && player.getNextWorldTile()==null
                && player.getRealChannel()!=null && player.getRealChannel().isActive()
                && !player.hasWalkSteps() && player.getNextWalkDirection()==-1 && !player.hasTeleported()
                && player.getDialogueManager().getDialogue()==null && !player.getInterfaceManager().containsScreenInter()
                && checkNative(player);
    }
    public boolean nativeRefill(Player player, WorldObject target) {
        if(!nativeReclickMatches(player,target))return false;
        nativeStaminaCapacity=Native950Mining.staminaCapacity(player.getSkills().getLevel(Skills.MINING),player.getSkills().getLevel(Skills.AGILITY));
        stamina=nativeStaminaCapacity; nativeStreak.refill(player,row.staminaDrain); nativeGauges(player); return true;
    }

    /** Every item this rock can yield must be a verified, pinned 950 identity before the action may run. */
    private boolean nativeOutputsAvailable() {
        if (row.noOutput) return true; // SKILLS15 mining: Lava Flow Mine crust yields no item
        if (row.essence)
            return Native950Mining.itemEntry(1436) != null && Native950Mining.itemEntry(7936) != null;
        if (row.gemKey != null) {
            java.util.List<Native950MiningData.Drop> gems = Native950MiningData.gems(row.gemKey);
            if (gems.isEmpty()) return false;
            for (Native950MiningData.Drop gem : gems)
                if (Native950Mining.itemEntry(gem.itemId) == null) return false;
            return true;
        }
        return Native950Mining.itemEntry(row.outputItem) != null;
    }

    /** The output the player would receive right now; gem rocks roll their weighted, level-gated table. */
    private int nativeOutputId(Player player) {
        int level = player.getSkills().getLevel(Skills.MINING);
        if (row.essence) return level >= 30 ? 7936 : 1436;
        if (row.gemKey != null) {
            Native950MiningData.Drop gem = Native950MiningData.roll(
                    Native950MiningData.gems(row.gemKey), level, ThreadLocalRandom.current());
            return gem == null ? -1 : gem.itemId;
        }
        return row.outputItem;
    }

    /** A deterministic representative output, used for the "is there room" checks only. */
    private int nativeSampleOutput(Player player) {
        int level = player.getSkills().getLevel(Skills.MINING);
        if (row.essence) return level >= 30 ? 7936 : 1436;
        if (row.gemKey != null) {
            for (Native950MiningData.Drop gem : Native950MiningData.gems(row.gemKey))
                if (level >= gem.unlockLevel) return gem.itemId;
            return -1;
        }
        return row.outputItem;
    }

    private boolean nativeHasRoom(Player player) {
        Native950GatheringDwarvenTools.Claim ram=Native950GatheringDwarvenTools.claim(player,Native950GatheringDwarvenTools.RAMHAMMER);
        if(ram!=null&&ram.mode==Native950GatheringDwarvenTools.XP)return ram.canReceive(new Item[0]);
        if (row.noOutput) return true; // SKILLS15 mining: crust needs no backpack room
        int id = nativeSampleOutput(player);
        if (id < 0) return false;
        return com.rs.game.player.client.Native950MiningSpirits.canReceive(player,id);
    }

    private void nativeGauges(Player player) {
        Native950Mining.progress(player, Native950Mining.staminaPercent(stamina, nativeStaminaCapacity),
                oreProgress, getRockDurability(), row.staminaDrain);
    }

    private int processNativeWithDelay(Player player) {
        if (!checkNative(player)) return -1;
        Item usedTool=com.rs.game.player.client.Native950InventionTools.selected(player,nativePickaxe.itemId);
        Native950GatheringDwarvenTools.Claim ram=Native950GatheringDwarvenTools.claim(player,Native950GatheringDwarvenTools.RAMHAMMER);
        if(ram!=null){
            if(usedTool!=null&&!com.rs.game.player.client.Native950ChargePack.powered(player,usedTool))return -1;
            if(!ram.commit(new Item[0]))return -1;
        }
        if(!com.rs.game.player.client.Native950InventionTools.use(player,nativePickaxe.itemId,usedTool))return -1;
        int capacity = Native950Mining.staminaCapacity(player.getSkills().getLevel(Skills.MINING), player.getSkills().getLevel(Skills.AGILITY));
        if (capacity != nativeStaminaCapacity) {
            // Keep stamina already spent while admitting a new milestone or a visible skill boost.
            stamina = Math.max(0, Math.min(capacity, stamina + capacity - nativeStaminaCapacity));
            nativeStaminaCapacity = capacity;
        }
        int rockertunity = Native950Rockertunities.consume(player, rock, row);
        boolean fullStamina = nativeStaminaCapacity > 0 && stamina >= nativeStaminaCapacity;
        int damage = com.rs.game.player.client.Native950InventionToolPerks.miningDamage(player, nativeSwingDamage(player, rockertunity), row.core); // BIG8 invention: Careless/Explosive
        com.rs.game.player.client.Native950AchievementEvents.miningSwing(player, damage,ram!=null);
        // SKILLS15 mining: swing sparks by this swing's stamina band (green full, white partial, none empty), world-visible.
        double band = row.staminaDrain ? Native950Mining.staminaMultiplier(player.getSkills().getLevel(Skills.MINING), stamina, nativeStaminaCapacity) : 1.0;
        com.rs.game.player.client.Native950MiningEffects.swing(rock, band >= 1.0, band < 0.5);
        boolean furnace = com.rs.game.player.client.Native950InventionToolPerks.miningFurnace(player); // BIG8 invention: Furnace (no progress, double XP)
        if (!furnace&&(ram==null||ram.mode==Native950GatheringDwarvenTools.RESOURCE))
            oreProgress += damage*(ram==null?1:2);
        // Seren stones do not drain stamina (Mining update history, 2020).
        if (row.staminaDrain) {
            if (com.rs.game.player.client.Native950LeagueRelics.endlessHarvest(player)) stamina = nativeStaminaCapacity > 0 ? nativeStaminaCapacity : 100;
            else stamina = Math.max(0, stamina - com.rs.game.player.client.Native950InventionToolPerks.staminaCost(player, 10));
        }
        if (rockertunity > 0 && com.rs.game.player.client.Native950LeagueRelics.survivalist(player) && definitions.getOreId() != -1)
            addOre(player, 0);

        // Base XP only: the account rate lives in Skills.addXp and outfit/perk bonuses are not retail Mining.
        double xp = damage * row.xpMultiplier * 0.4;
        // SKILLS15 mining: Lava Flow Mine "Experience gained is proportional to the flow in that segment" (50% flow x1.0 .. 100% x0.5).
        if ("crust".equals(row.key)) xp *= com.rs.game.player.client.Native950MiningLavaFlow.xpFactor(rock);
        if (furnace) xp *= 2;
        // Dwarven army axe: a fixed +3 Mining experience per strike on copper and tin only (Mining boosts table:
        // "+3 experience per strike when mining copper or tin"; Dwarven army axe, "extra Mining experience
        // applies per strike ... the 3 XP is fixed regardless of stamina").
        if (nativePickaxe.itemId == DWARVEN_ARMY_AXE && ("copper".equals(row.key) || "tin".equals(row.key))) xp += 3;
        // Urns take base experience only (Urns: "Only base experience ... counts towards filling an urn").
        if(ram!=null&&ram.mode==Native950GatheringDwarvenTools.RESOURCE)
            com.rs.game.player.client.Native950Urns.startEmpty(player,Skills.MINING,row.level);
        else com.rs.game.player.client.Native950Urns.fill(player, Skills.MINING, row.level, xp*(ram==null?1:2));
        // Golden mining suit: 1% per piece + 1% set (a Varrock armour counts as the top).
        xp *= 1.0 + com.rs.game.player.client.Native950MiningBoosts.experiencePercent(player) / 100.0;
        if(ram==null||ram.mode==Native950GatheringDwarvenTools.XP)com.rs.game.player.client.Native950ProductionGloves.award(player,Skills.MINING, xp*(ram==null?1:2));
        com.rs.game.player.client.Native950InventionTools.award(player,usedTool,Skills.MINING,xp);
        com.rs.game.player.client.Native950SkillingPets.timed(player,Skills.MINING,getMiningDelay(player));
        nativeGauges(player);

        int durability = getRockDurability();
        nativeJujuSpirit = -1;
        try {
            while (oreProgress >= durability) {
                oreProgress -= durability;
                if (!grantNativeYield(player,ram==null)) {
                    oreProgress += durability;
                    player.setNextAnimation(new Animation(-1));
                    player.sendMessage("Inventory full. To make more room, sell, drop or bank something.");
                    saveOreProgress(player);
                    nativeGauges(player);
                    return -1;
                }
                if ("coal".equals(row.key)) com.rs.game.player.client.Native950Kingdom.gathered(player, 453); // NPCSPAWNS3 kingdom: Miscellania coal +1 approval
                if (!nativeHasRoom(player)) {
                    player.setNextAnimation(new Animation(-1));
                    player.sendMessage("Inventory full. To make more room, sell, drop or bank something.");
                    saveOreProgress(player);
                    nativeGauges(player);
                    return -1;
                }
            }
            nativeGauges(player);
            saveOreProgress(player);
            if (row.noOutput) com.rs.game.player.client.Native950MiningLavaFlow.storeProgress(player, oreProgress); // SKILLS15 mining
            if (!com.rs.game.player.client.Native950InventionToolPerks.explosive(player, row.core)) Native950Rockertunities.afterSwing(player, rock, row); // BIG8 invention: Explosive stops rockertunities
            if(player.getActionManager().getAction()==this)nativeStreak.swing(player,row.staminaDrain,fullStamina);
            return Native950Skilling.cadence(getMiningDelay(player));
        } finally {
            com.rs.game.player.client.Native950HerbloreJuju.mined(player,nativeJujuSpirit);
            nativeJujuSpirit = -1;
        }
    }

    /**
     * One completed ore. A matching stone spirit is spent per base ore for
     * one extra ore and no extra experience; geodes roll on the gain. Nothing is consumed unless the ore is delivered.
     */
    private boolean grantNativeYield(Player player,boolean awardExperience) {
        // SKILLS15 mining: a full crust bar summons the Liquid Gold Nymph instead of an ore (Liquid Gold Nymph).
        if (row.noOutput) { com.rs.game.player.client.Native950MiningLavaFlow.progressFilled(player); return true; }
        int level = player.getSkills().getLevel(Skills.MINING);
        int oreId = nativeOutputId(player);
        if (oreId < 0) return false;
        oreId = com.rs.game.player.client.Native950InventionToolPerks.polish(player, Skills.MINING, oreId); // BIG8 invention: Polishing
        // Expansive pouch: a bottomless pouch in the backpack swallows the mined essence (RS3 wiki "Bottomless expansive pouch").
        if (row.essence && com.rs.game.player.client.Native950RunecraftingExpansive.feedBottomless(player)) return true;
        int base = row.quantity + com.rs.game.player.client.Native950MiningSkills15.extraFragments(player, row); // SKILLS15 mining: crystal armour at solid crystals
        int bonus = 0;
        int doubleChance = row.doubleOrePercent(level)
                + com.rs.game.player.client.Native950MiningBoosts.doubleOrePercent(player, row.key); // Varrock armour
        // Mining cape perk: "+5% double core ore chance. Whenever double ore is received, bonus XP equal to the
        // level requirement to mine that rock is awarded" (Mining boosts table; Template:Skill cape perks).
        boolean cape = com.rs.game.player.client.Native950SkillcapeBoost.mining(player);
        if (cape && row.core) doubleChance += 5;
        if (doubleChance > 0 && (cape ? com.rs.game.player.client.Native950SkillcapeBoost.perkRoll(100)
                : ThreadLocalRandom.current().nextInt(100)) < doubleChance) bonus = base;
        bonus += com.rs.game.player.client.Native950InventionToolPerks.honedExtraOre(player); // BIG8 invention: Honed
        bonus += com.rs.game.player.client.Native950DndShootingStar.buffExtraOre(player, base); // BIG8 dnd: Shooting Star buff, 25% extra ore (stacks)
        boolean insigniaBonus=com.rs.game.player.client.Native950MiningSandstone.bonus(player,oreId);
        if (insigniaBonus) bonus++;
        int insigniaYieldThreshold = base + bonus;

        Native950MiningData.OreBoxItem boxItem = Native950MiningData.boxItem(oreId);
        int spiritItem = boxItem == null ? -1 : boxItem.spiritItem;
        com.rs.game.player.client.Native950MiningSpirits.Result yield=com.rs.game.player.client.Native950MiningSpirits.receive(player,oreId,spiritItem,base,bonus);
        if(yield==null)return false;
        int wanted=yield.total,remaining=wanted-yield.banked;
        if(insigniaBonus&&wanted>=insigniaYieldThreshold)com.rs.game.player.client.Native950CollectorsInsignia.spend(player);
        if(yield.spirits>0){
            if(com.rs.game.player.client.Native950HerbloreJuju.perfectMining(player))stamina=nativeStaminaCapacity;
            player.sendMessage("<col=f2490c>Your stone spirit"+(yield.spirits==1?"":"s")+" grant you extra ore.");
        }
        if(nativeJujuSpirit<0)nativeJujuSpirit=spiritItem;
        for (int i = 0; i < wanted; i++) player.addOresMined();
        if (remaining > 0) com.rs.game.player.client.Native950InventionToolPerks.afterGather(player, Skills.MINING, oreId, remaining, 0);
        else com.rs.game.player.client.Native950InventionToolPerks.afterBankedGather(player,Skills.MINING,oreId,wanted,0); // BIG8 invention: Imp Souled/Fortune
        if (awardExperience && cape && bonus > 0 && wanted >= base + bonus) com.rs.game.player.client.Native950ProductionGloves.award(player,Skills.MINING, row.level);
        com.rs.game.player.client.Native950Tutorial.mined(player,oreId);
        com.rs.game.player.client.Native950AchievementEvents.mined(player,oreId,wanted,nativePickaxe.level);
        com.rs.game.player.client.Native950AchievementRegionalActions.mined(player,rock,oreId,wanted);
        com.rs.game.player.client.Native950Prifddinas.mined(player,oreId,wanted);
        com.rs.game.player.client.Native950TutorialIslandLessons.mined(player,oreId);
        // Skilling contracts stay on the original 910 route: a native player has no contract container.
        Native950ItemCatalog.Entry entry = Native950Mining.itemEntry(oreId);
        String name = entry != null ? entry.name : "ore";
        player.sendMessage("You mine " + (wanted > 1 ? wanted + " " : "some ")
                + name.toLowerCase(Locale.ROOT) + (yield.banked > 0 ? "; your sign of the porter stores " + yield.banked : "") + ".", true);

        int geode = Native950Geodes.award(player, row);
        if (geode != -1)
            player.sendMessage("<col=f2490c>You find " + Utils.getAorAn(Native950Mining.itemName(geode)) + ".");
        com.rs.game.player.client.Native950MiningSkills15.secondary(player, row); // SKILLS15 mining: rock pages' sealed clue / deathspore rows
        com.rs.game.player.client.Native950MiningSkills15.afterGather(rock, row); // SKILLS15 mining: moulding guards turn enriched or deplete
        return true;
    }

    public static final PickaxeDefinitions getPickaxeDefinitions(Player player, boolean dungeoneering) {
        PickaxeDefinitions defs = null;
        if (dungeoneering) {
            for (PickaxeDefinitions definitions : PickaxeDefinitions.values()) {
                if (definitions == PickaxeDefinitions.BRONZE)
                    break;
                if (player.getInventory().containsItem(definitions.getPickAxeId(), 1)
                        || player.getDungeoneeringToolbelt().containsTool(definitions.getPickAxeId())
                        || ItemDefinitions.getItemDefinitions(definitions.getPickAxeId()).isBindItem()) {
                    if (player.getSkills().getLevelForXp(Skills.MINING) >= definitions.getLevelRequried())
                        defs = definitions;
                }
            }
        } else {
            for (int i = 11; i < PickaxeDefinitions.values().length; i++) {
                PickaxeDefinitions d = PickaxeDefinitions.values()[i];
                if (player.getInventory().containsItem(d.getPickAxeId(), 1)
                        || player.getToolBelt().contains(d.getPickAxeId())) {
                    if (player.getSkills().getLevelForXp(Skills.MINING) >= d.getLevelRequried())
                        defs = d;
                }
            }
        }
        return defs;
    }
}
