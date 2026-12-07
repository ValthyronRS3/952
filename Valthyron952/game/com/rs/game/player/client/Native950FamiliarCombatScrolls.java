package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * SKILLS11P2 summoning: the combat scrolls of the familiars that received a verified combat profile this pass
 * (familiar-combat-950.tsv rows marked SKILLS11P2). Every figure is the scroll page's own text (29 Sep 2026 fetch):
 * "Casting the special move gives X experience and costs Y special move points" (cost/XP stay in the scroll table) and the
 * effect sentence quoted per row below. A maximum of {@code -1} means the page prints no number, so the familiar's own cache
 * damage is used (its infobox "max_*" figure, which the Bull Rush pages confirmed equals the special's cap).
 * <p>
 * Not built (listed per row in summoning-specials-wiki-950.tsv): stat drains on the target (Evil Flames, Petrifying Gaze,
 * Abyssal Drain, Dissolve, Rending, Doomsphere, Toad Bark, Crushing Claw, Rise From the Ashes) wait for Magic's per-target
 * modifier API built in parallel this pass; PvP-only parts (Mantis Strike prayer drain, Inferno disarm, Ebon Thunder
 * adrenaline) have no target here; Rise From the Ashes cast on ashes needs a ground-item target (Magic owns that route).
 */
public final class Native950FamiliarCombatScrolls {
    private Native950FamiliarCombatScrolls() { }

    public enum Effect { NONE, HEAL_HALF, PRAYER, POISON, POISON_HALF, STUN_CHANCE, TRIPLE, BOIL, EXPLODE, ACORN, ASHES }

    /** One combat scroll. {@code maxLp} -1 = the familiar's cache damage; style 0 melee, 1 ranged, 2 magic, -1 familiar's own. */
    public static final class Spec {
        public final int scroll, maxLp, style, hits, extraTargets, radius, stunTicks, bindTicks;
        public final Effect effect; public final String page;
        Spec(int scroll, int maxLp, int style, int hits, int extraTargets, int radius, int stunTicks, int bindTicks, Effect effect, String page) {
            this.scroll = scroll; this.maxLp = maxLp; this.style = style; this.hits = hits; this.extraTargets = extraTargets; this.radius = radius;
            this.stunTicks = stunTicks; this.bindTicks = bindTicks; this.effect = effect; this.page = page;
        }
    }

    static final Map<Integer, Spec> SPECS = specs();
    private static void put(Map<Integer, Spec> m, Spec s) { m.put(s.scroll, s); }
    private static Map<Integer, Spec> specs() {
        Map<Integer, Spec> m = new LinkedHashMap<>();
        // [[Thorny Snail scroll (Slime Spray)]]: "attacks the target, dealing magic damage for up to 80 life points."
        put(m, new Spec(12459, 80, 2, 1, 0, 0, 0, 0, Effect.NONE, "Thorny Snail scroll (Slime Spray)"));
        // [[Spirit Tz-Kih scroll (Fireball Assault)]]: "launches a fireball that deals magic damage to up to 5 nearby targets."
        // APPROX (wiki silent on the radius): the other 4 targets are within 1 tile of the primary target.
        put(m, new Spec(12839, -1, 2, 1, 4, 1, 0, 0, Effect.NONE, "Spirit Tz-Kih scroll (Fireball Assault)"));
        // [[Spirit Kalphite scroll (Sandstorm)]]: "launches a sandstorm that deals magic damage to up to 5 targets." (radius APPROX 1)
        put(m, new Spec(12446, -1, 2, 1, 4, 1, 0, 0, Effect.NONE, "Spirit Kalphite scroll (Sandstorm)"));
        // [[Giant Chinchompa scroll (Explode)]]: "detonates the familiar, destroying itself and damaging up to 9 other targets."
        // APPROX: the page says only "a higher max hit than the chinchompa's normal attacks" - the cache damage is used; radius 1.
        put(m, new Spec(12834, -1, 2, 1, 8, 1, 0, 0, Effect.EXPLODE, "Giant Chinchompa scroll (Explode)"));
        // [[Vampyre Bat scroll (Vampyre Touch)]]: "bites the target, dealing damage and healing the player for 50% of the damage dealt."
        put(m, new Spec(12447, -1, 0, 1, 0, 0, 0, 0, Effect.HEAL_HALF, "Vampyre Bat scroll (Vampyre Touch)"));
        // [[Evil Turnip scroll (Evil Flames)]]: "draining their Ranged level and dealing magic damage." (drain not built)
        put(m, new Spec(12448, -1, 2, 1, 0, 0, 0, 0, Effect.NONE, "Evil Turnip scroll (Evil Flames)"));
        // [[Spirit Cockatrice scroll (Petrifying Gaze)]]: "the cockatrice variant deals up to 100 life points" (drains not built)
        put(m, new Spec(12458, 100, 2, 1, 0, 0, 0, 0, Effect.NONE, "Spirit Cockatrice scroll (Petrifying Gaze)"));
        // [[Abyssal Parasite scroll (Abyssal Drain)]]: "draining their Magic level and dealing magic damage. It also restores the
        // player's prayer points by up to 50."
        put(m, new Spec(12454, -1, 2, 1, 0, 0, 0, 0, Effect.PRAYER, "Abyssal Parasite scroll (Abyssal Drain)"));
        // [[Spirit Jelly scroll (Dissolve)]]: "draining their Attack level and dealing up to 720 magic damage."
        put(m, new Spec(12453, 720, 2, 1, 0, 0, 0, 0, Effect.NONE, "Spirit Jelly scroll (Dissolve)"));
        // [[Spirit Kyatt scroll (Ambush)]]: "slashes the target, dealing up to 300% damage of a regular attack."
        put(m, new Spec(12836, -1, 0, 1, 0, 0, 0, 0, Effect.TRIPLE, "Spirit Kyatt scroll (Ambush)"));
        // [[Spirit Larupia scroll (Rending)]]: "draining their Strength level and dealing magic damage."
        put(m, new Spec(12840, -1, 2, 1, 0, 0, 0, 0, Effect.NONE, "Spirit Larupia scroll (Rending)"));
        // [[Spirit Graahk scroll (Goad)]]: "strikes the target twice, dealing melee damage."
        put(m, new Spec(12835, -1, 0, 2, 0, 0, 0, 0, Effect.NONE, "Spirit Graahk scroll (Goad)"));
        // [[Karamthulu Overlord scroll (Doomsphere)]]: "draining their Magic level and dealing up to 763 magic damage."
        put(m, new Spec(12455, 763, 2, 1, 0, 0, 0, 0, Effect.NONE, "Karamthulu Overlord scroll (Doomsphere)"));
        // [[Smoke Devil scroll (Dust Cloud)]]: "deals up to 791 magic damage to up to 6 nearby targets." (radius APPROX 1)
        put(m, new Spec(12468, 791, 2, 1, 5, 1, 0, 0, Effect.NONE, "Smoke Devil scroll (Dust Cloud)"));
        // [[Stranger Plant scroll (Poisonous Blast)]]: "dealing up to 1,036 magic damage, with a 50% chance to poison"; update
        // history: "now poisons for up to 200 damage".
        put(m, new Spec(12467, 1036, 2, 1, 0, 0, 0, 0, Effect.POISON_HALF, "Stranger Plant scroll (Poisonous Blast)"));
        // [[Barker Toad scroll (Toad Bark)]]: "as if loaded with a cannonball, draining their Defence level and dealing ranged damage."
        put(m, new Spec(12452, -1, 1, 1, 0, 0, 0, 0, Effect.NONE, "Barker Toad scroll (Toad Bark)"));
        // [[Arctic Bear scroll (Arctic Blast)]]: "stunning them and dealing up to 921 magic damage." APPROX (duration unpublished): 3 ticks.
        put(m, new Spec(12451, 921, 2, 1, 0, 0, 3, 0, Effect.NONE, "Arctic Bear scroll (Arctic Blast)"));
        // [[Phoenix scroll (Rise From the Ashes)]]: "blasts them with a smoke cloud, dealing magic damage ... This drops ashes on
        // the player's location." (the ~50% stat drain for 6 seconds is not built). Both the phoenix and reborn phoenix scrolls.
        put(m, new Spec(14622, -1, 2, 1, 0, 0, 0, 0, Effect.ASHES, "Phoenix scroll (Rise From the Ashes)"));
        put(m, new Spec(34834, -1, 2, 1, 0, 0, 0, 0, Effect.ASHES, "Phoenix scroll (Rise From the Ashes)"));
        // [[Granite Lobster scroll (Crushing Claw)]]: "draining their Defence level and dealing up to 964 magic damage."
        put(m, new Spec(12449, 964, 2, 1, 0, 0, 0, 0, Effect.NONE, "Granite Lobster scroll (Crushing Claw)"));
        // [[Praying Mantis scroll (Mantis Strike)]]: "binding them for 3 ticks and dealing magic damage."
        put(m, new Spec(12450, -1, 2, 1, 0, 0, 0, 3, Effect.NONE, "Praying Mantis scroll (Mantis Strike)"));
        // [[Forge Regent scroll (Inferno)]]: "dealing up to 853 magic damage." (the PvP disarm has no target here)
        put(m, new Spec(12841, 853, 2, 1, 0, 0, 0, 0, Effect.NONE, "Forge Regent scroll (Inferno)"));
        // [[Talon Beast scroll (Deadly Claw)]]: "a magic attack at the target that hits 3 times, each hit dealing up to 1,008 damage."
        put(m, new Spec(12831, 1008, 2, 3, 0, 0, 0, 0, Effect.NONE, "Talon Beast scroll (Deadly Claw)"));
        // [[Giant Ent scroll (Acorn Missile)]]: "dealing up to 1,022 magic damage. There is a chance of an acorn being dropped."
        put(m, new Spec(12457, 1022, 2, 1, 0, 0, 0, 0, Effect.ACORN, "Giant Ent scroll (Acorn Missile)"));
        // [[Spirit Dagannoth scroll (Spike Shot)]]: "stunning them for 2 ticks and dealing up to 1,080 magic damage."
        put(m, new Spec(12456, 1080, 2, 1, 0, 0, 2, 0, Effect.NONE, "Spirit Dagannoth scroll (Spike Shot)"));
        // [[Lava Titan scroll (Ebon Thunder)]]: "draining 5% of their adrenaline (if they have over 50% adrenaline) and dealing up
        // to 1,300 magic damage." (creatures have no adrenaline)
        put(m, new Spec(12837, 1300, 2, 1, 0, 0, 0, 0, Effect.NONE, "Lava Titan scroll (Ebon Thunder)"));
        // [[Swamp Titan scroll (Swamp Plague)]]: "poisoning them and dealing up to 1,108 magic damage"; "poisons for up to 200 damage".
        put(m, new Spec(12832, 1108, 2, 1, 0, 0, 0, 0, Effect.POISON, "Swamp Titan scroll (Swamp Plague)"));
        // [[Nihil scroll (Annihilate)]]: "stunning them for 3.6 seconds with a 50%-60% chance and dealing damage." 3.6 s = 6 ticks;
        // APPROX: 55% (the middle of the published range); the familiar's own style.
        put(m, new Spec(31401, -1, -1, 1, 0, 0, 6, 0, Effect.STUN_CHANCE, "Nihil scroll (Annihilate)"));
        // [[Lesser Demon scroll (Ring of Fire)]]: "dealing magic damage to it and up to 6 targets within 4 game squares of the
        // familiar" (pass 1 hit the primary target only). APPROX: the 4 squares are measured from the primary target.
        put(m, new Spec(34146, -1, 2, 1, 6, 4, 0, 0, Effect.NONE, "Lesser Demon scroll (Ring of Fire)"));
        // [[Geyser Titan scroll (Boil)]]: "dealing magic damage. If the geyser titan has a higher defence bonus than its target, it
        // can deal up to +50% damage." (armour rating is the defence bonus compared)
        put(m, new Spec(12833, -1, 2, 1, 0, 0, 0, 0, Effect.BOIL, "Geyser Titan scroll (Boil)"));
        return Collections.unmodifiableMap(m);
    }

    /** APPROX (wiki: "50%-60% chance"): Annihilate stuns 55% of the time. */
    static final double ANNIHILATE_STUN_CHANCE = 0.55;
    /** APPROX (wiki: "a 50% chance to poison"; "poisons for up to 200 damage"). Poison starts at 200 LP. */
    static final int POISON_LP = 200;
    /** APPROX (wiki: "There is a chance of an acorn being dropped"): 1 in 4. Acorn = item 5312 (dumps/items.txt "Acorn"). */
    static final int ACORN = 5312, ACORN_ONE_IN = 4;
    /** Ashes = item 592 (dumps/items.txt "Ashes"); they lie at the player's feet for 60 seconds. */
    static final int ASHES = 592;
    /** Abyssal Drain: "restores the player's prayer points by up to 50" - 50 prayer points (engine prayer units). */
    static final int PRAYER_POINTS = 50;

    public static Spec spec(int scroll) { return SPECS.get(scroll); }

    /** Extra targets: the scroll's own cap within its radius of the primary target, using the Ancient-burst/Ricochet helper. */
    static List<NPC> targets(Native950MeleeCombat combat, Player player, NPC target, Spec s) {
        if (s.extraTargets <= 0) return Collections.singletonList(target);
        return combat.chainTargets(player, target, s.extraTargets, s.radius);
    }

    /** Effects after the strikes resolved. {@code dealt} is engine hit points on the primary target. */
    static String after(Native950MeleeCombat combat, Player player, NPC familiar, NPC target, Native950FamiliarCombat.Profile profile, Spec s, int dealt) {
        switch (s.effect) {
            case HEAL_HALF:
                if (dealt > 0) player.heal(Math.max(1, dealt / 2));
                return dealt > 0 ? " You are healed for " + (dealt / 2) * 10 + " life points." : "";
            case PRAYER: {
                int before = player.getPrayer().getPrayerpoints();
                player.getPrayer().restorePrayer(PRAYER_POINTS);
                int gained = player.getPrayer().getPrayerpoints() - before;
                return gained > 0 ? " Your prayer points are restored by " + gained + "." : "";
            }
            case POISON: case POISON_HALF:
                if (dealt > 0 && !target.isDead() && (s.effect == Effect.POISON || combat.familiarRoll() < 0.5)) {
                    Native950FamiliarPoison.poison(player, target, POISON_LP);
                    return " Your opponent is poisoned.";
                }
                return "";
            case STUN_CHANCE:
                if (dealt > 0 && !target.isDead() && combat.familiarRoll() < ANNIHILATE_STUN_CHANCE) {
                    target.addStunDelay(s.stunTicks * 600L, false);
                    return " Your opponent is stunned.";
                }
                return "";
            case EXPLODE:
                Native950Familiars.explode(player, familiar);
                return " Your giant chinchompa explodes!";
            case ACORN:
                if (combat.familiarRoll() * ACORN_ONE_IN < 1) {
                    World.addGroundItem(new Item(ACORN, 1), new WorldTile(target), player, true, 60);
                    return " An acorn falls to the ground.";
                }
                return "";
            case ASHES:
                World.addGroundItem(new Item(ASHES, 1), new WorldTile(player), player, true, 60);
                return "";
            default:
                return "";
        }
    }

    /** Cache damage for a strike: the wiki cap (x10 cache units) or the familiar's own, x3 for Ambush, +50% for a winning Boil. */
    static int cacheDamage(Native950FamiliarCombat.Profile profile, Spec s, int style, NPC target) {
        int base = s.maxLp < 0 ? profile.damage[style] : s.maxLp * 10;
        if (s.effect == Effect.TRIPLE) return base * 3;
        if (s.effect == Effect.BOIL) {
            Native950NpcCombatProfile victim = target.getNative950CombatProfile();
            if (victim != null && profile.armour > victim.cacheArmour) return base * 3 / 2;
        }
        return base;
    }
}
