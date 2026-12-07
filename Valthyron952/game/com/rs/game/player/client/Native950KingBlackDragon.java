package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.Utils;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * BOSSES pass, first native boss: the King Black Dragon (npc 50) and its public lair.
 *
 * <p>Sources, in order of authority: the RS3 wiki (King Black Dragon, King Black Dragon/Strategies,
 * Dragonfire, Transcript:Dragonfire, Bind, Poison, Artefact (King Black Dragon), King Black Dragon's
 * Lair), then the 950 cache (npc 50 params, the boss ability-guide structs 30653-30657, instance struct
 * 30558), then the legacy 910 script as reference only. The research is
 * {@code temp/bosses/dossiers/king-black-dragon.md}; every value below cites its section there.
 *
 * <p>The combat loop ({@link Native950MeleeCombat}) owns targeting, leash, the player's swings, death,
 * loot and kill count exactly as for any creature. This class only replaces the creature's own swing:
 * <ul>
 *   <li>it never walks toward its target and breathes from range (Strategies: "he will not move closer
 *       to you to attack with melee and will instead attack only with his dragonfire attacks");</li>
 *   <li>one attack every 4 ticks (wiki speed 4, cache param 14): in melee reach 1/6 melee, 2/6 regular
 *       fire, 1/6 each of freezing, shocking and poisonous breath; out of reach 2/5 fire and 1/5 each
 *       special (dossier §4.1, APPROXIMATED from legacy - the wiki only says he "will still use dragonfire
 *       more often than melee attacks");</li>
 *   <li>breath animations and graphics from the cache ability guide (§1.3/§4.2), landing two ticks after
 *       the cast (legacy timing);</li>
 *   <li>the KBD dragonfire protection tier reconciled in §4.3, rolled at landing time.</li>
 * </ul>
 */
public final class Native950KingBlackDragon {
    public static final int NPC_ID = 50;

    // Objects (dossier §2.2). The lair artefact's raw placement is plane 1 but the region loads it on plane 0.
    static final int EDGEVILLE_ARTEFACT = 77834, LAVA_MAZE_ARTEFACT = 1816, LAIR_ARTEFACT = 1817;
    /** Lava Maze Dungeon: "Climbing over a small boulder enters a one-square safe area" in front of the artefact. */
    static final int LAVA_MAZE_BOULDER = 101305;
    static final WorldTile BOULDER_CORRIDOR = new WorldTile(3069, 10252, 0);
    static final WorldTile EDGEVILLE_RETURN = new WorldTile(3051, 3520, 0);
    static final WorldTile LAVA_MAZE_RETURN = new WorldTile(3069, 10250, 0);
    /** Instance struct 30558 p3342: the floor tile north of the lair artefact, also the grave tile. */
    static final WorldTile LAIR_ARRIVAL = new WorldTile(2273, 4681, 0);

    static final int MELEE_MAX_LP = 864, BREATH_MAX_LP = 4960;
    /** Wiki accuracy for every style; the cache's melee 1924 (param 29) disagrees and the wiki wins. */
    static final int ACCURACY = 1132, CACHE_MELEE_ACCURACY = 1924;
    static final int BREATH_RANGE = 16, BREATH_DELAY_TICKS = 2;
    /** Bind page: the freezing breath binds for 6.6 seconds. */
    static final long FREEZE_MILLIS = 6600L;
    /** Infobox "poisonous = 100"; Poison: "strikes every 10 seconds" (17 ticks). */
    static final int POISON_START_LP = 100, POISON_INTERVAL_TICKS = 17, POISON_DECAY_LP = 10;
    static final int SHOCK_DRAIN = 2;
    static final double WILDERNESS_BONUS = 1.10D;

    static final String BONUS_KEY = "native950.kbd.wildernessBonus", RETURN_KEY = "native950.kbd.return";

    static final int[] MELEE_ANIMATIONS = {17781, 17782};

    /** Guide structs 30654-30657: NPC sequence, launch spot on the dragon, projectile, impact spot on the player. */
    enum Breath {
        FIRE(17786, 3441, 3442, 3443, false),
        FREEZING(17783, 3438, 3439, 3440, true),
        SHOCKING(17784, 3432, 3433, 3434, true),
        POISONOUS(17785, 3435, 3436, 3437, true);
        final int animation, launch, projectile, impact;
        final boolean special;
        Breath(int animation, int launch, int projectile, int impact, boolean special) {
            this.animation = animation; this.launch = launch; this.projectile = projectile; this.impact = impact; this.special = special;
        }
    }

    private static final class Pending {
        final long at; final NPC npc; final Player player; final Breath breath;
        Pending(long at, NPC npc, Player player, Breath breath) { this.at = at; this.npc = npc; this.player = player; this.breath = breath; }
    }
    private static final class Poisoning { int lifePoints; long next; final NPC source;
        Poisoning(int lifePoints, long next, NPC source) { this.lifePoints = lifePoints; this.next = next; this.source = source; } }

    private final List<Pending> pending = new ArrayList<>();
    private final Map<Player, Poisoning> poisoned = new IdentityHashMap<>();

    public static boolean handles(NPC npc) { return npc != null && npc.getId() == NPC_ID; }

    /**
     * The presentation half of the KBD's combat row, used only when no 910 combat definition is loaded (headless
     * tools that skip the legacy parsers); the live server inherits the same values from combatDefs.json row 50.
     * These are the three sequences the 950 catalogue binds for this render set (npc-combat-animations-950.properties: 17782 attack, 17779 block,
     * 17780 death, all render-442 compatible) with the legacy death delay (3) and respawn (15 ticks, 9 s;
     * the wiki publishes no public-lair respawn time - dossier section 2.4). Every number is the native row's.
     */
    static NPCCombatDefinition presentation(int npcId) {
        return npcId != NPC_ID ? null : new NPCCombatDefinition(4500, 17782, 17779, 17780, 4, 3, 15, 864, "MELEE", -1, -1, "AGGRESSIVE");
    }

    static boolean inLair(WorldTile t) {
        return t != null && t.getPlane() == 0 && t.getX() >= 2240 && t.getX() <= 2303 && t.getY() >= 4672 && t.getY() <= 4735;
    }

    // ------------------------------------------------------------------ the creature's swing

    /** One KBD attack, chosen and started on the attack tick. Melee lands now; a breath lands later. */
    void swing(Native950MeleeCombat combat, NPC npc, Player player, boolean meleeReach, long tick, Native950MeleeCombat.Rolls rolls) {
        npc.setNextFaceEntity(player);
        double pick = rolls.unit();
        Breath breath;
        if (meleeReach) {
            int slot = Math.min(5, (int) (pick * 6));
            if (slot == 0) { melee(combat, npc, player, rolls); return; }
            breath = slot <= 2 ? Breath.FIRE : slot == 3 ? Breath.POISONOUS : slot == 4 ? Breath.FREEZING : Breath.SHOCKING;
        } else {
            int slot = Math.min(4, (int) (pick * 5));
            breath = slot <= 1 ? Breath.FIRE : slot == 2 ? Breath.POISONOUS : slot == 3 ? Breath.FREEZING : Breath.SHOCKING;
        }
        npc.setNextAnimation(new Animation(breath.animation));
        npc.setNextGraphics(new Graphics(breath.launch, 0, 100));
        Native950Projectiles.emit(npc, player, breath.projectile);
        pending.add(new Pending(tick + BREATH_DELAY_TICKS, npc, player, breath));
    }

    private void melee(Native950MeleeCombat combat, NPC npc, Player player, Native950MeleeCombat.Rolls rolls) {
        npc.setNextAnimation(new Animation(MELEE_ANIMATIONS[rolls.unit() < 0.5 ? 0 : 1]));
        int damage = 0;
        if (rolls.hits(chance(player, npc, combat, Native950CombatStyles.MELEE)))
            damage = Native950CombatUnits.engine(rolls.damage(MELEE_MAX_LP), rolls.round());
        combat.scriptedNpcHit(npc, player, damage, Native950CombatStyles.MELEE, true, Hit.HitLook.MELEE_DAMAGE, true,true);
    }

    /**
     * RS3 hit chance with the wiki accuracy: the profile's accuracy after the player's drains, moved from the
     * cache's melee figure onto the wiki's 1132. Dragonfire rolls against the player's armour like a magic
     * attack ("Dragonfire now uses the player's armour, regardless of style").
     */
    static double chance(Player player, NPC npc, Native950MeleeCombat combat, int type) {
        Native950NpcCombatProfile profile = npc.getNative950CombatProfile();
        int accuracy = ACCURACY;
        if (profile != null) accuracy = Math.max(0, Native950CombatUnits.npcAccuracy(npc, profile)
                - (profile.damageType == Native950CombatStyles.MELEE ? CACHE_MELEE_ACCURACY - ACCURACY : 0));
        double[] armour = Native950CombatUnits.wornArmour(player);
        double worn = armour[0] + armour[1] + armour[2] + armour[3];
        int rating = Native950CombatPrayer.armourRating(player,worn);
        return Native950CombatUnits.hitChance(Native950CombatUnits.playerAffinity(armour, type), accuracy, rating);
    }

    // ------------------------------------------------------------------ landing (after movement, every tick)

    /** Lands due breaths and poison. Works on snapshots: a lethal hit reaches {@link #forget} mid-loop. */
    void land(Native950MeleeCombat combat, long tick, Native950MeleeCombat.Rolls rolls) {
        List<Pending> due = new ArrayList<>();
        for (Iterator<Pending> it = pending.iterator(); it.hasNext(); ) {
            Pending hit = it.next();
            if (tick >= hit.at) { due.add(hit); it.remove(); }
        }
        for (Pending hit : due) {
            Player p = hit.player;
            if (p.isDead() || p.hasFinished() || hit.npc.isDead() || hit.npc.hasFinished() || p.getPlane() != hit.npc.getPlane()
                    || !inLair(p) || Native950MeleeCombat.distanceToFootprint(p, hit.npc, hit.npc.getSize()) > BREATH_RANGE) continue;
            breathLands(combat, hit.npc, p, hit.breath, rolls);
        }
        for (Player p : new ArrayList<>(poisoned.keySet())) {
            Poisoning poison = poisoned.get(p);
            if (poison == null) continue;
            if (p.isDead() || p.hasFinished() || poison.lifePoints <= 0 || !inLair(p)
                    || p.getPoisonImmune() > Utils.currentTimeMillis()) { poisoned.remove(p); continue; }
            if (tick < poison.next) continue;
            poison.next = tick + POISON_INTERVAL_TICKS;
            int engine = Native950CombatUnits.engine(poison.lifePoints, rolls.round());
            poison.lifePoints -= POISON_DECAY_LP;
            if (combat.scriptedNpcHit(poison.source, p, engine, Native950CombatStyles.MAGIC, false, Hit.HitLook.POISON_DAMAGE, false) < 0)
                poisoned.remove(p);
        }
    }

    private void breathLands(Native950MeleeCombat combat, NPC npc, Player p, Breath breath, Native950MeleeCombat.Rolls rolls) {
        Protection protection = protection(p, breath);
        boolean accurate = rolls.hits(chance(p, npc, combat, Native950CombatStyles.MAGIC));
        int damage = 0;
        if (accurate && protection.maxLifePoints > 0)
            damage = Native950CombatUnits.engine(rolls.damage(protection.maxLifePoints), rolls.round());
        damage = Native950Fortitude.reduce(p, damage);
        p.setNextGraphics(new Graphics(breath.impact, 0, breath == Breath.SHOCKING ? 25 : 50));
        p.sendMessage(protection.message);
        if (combat.scriptedNpcHit(npc, p, damage, Native950CombatStyles.MAGIC, false, Hit.HitLook.MAGIC_DAMAGE, true) < 0 || p.isDead()) return;
        // The effects land with the breath whatever the protection (Strategies lists them under "can still hit up to 1000").
        if (!accurate) return;
        switch (breath) {
            case FREEZING:
                if (p.getFreezeDelay() < Utils.currentTimeMillis() && !p.isFreezeImmune()) {
                    p.addFreezeDelay(FREEZE_MILLIS, true);
                    p.sendMessage("You've been frozen!");
                }
                break;
            case SHOCKING: shock(p); break;
            case POISONOUS: poison(p, npc, combat.currentTick()); break;
            default: break;
        }
    }

    /**
     * Strategies: the shocking breath "lowers all stats by 2, except Constitution, Prayer, Invention,
     * Archaeology and Necromancy, and drains Summoning points". The Summoning drain amount is unpublished;
     * the same 2 is used (APPROXIMATED).
     */
    static void shock(Player p) {
        for (int skill = 0; skill < Skills.SKILL_COUNT; skill++) {
            if (skill == Skills.HITPOINTS || skill == Skills.PRAYER || skill == Skills.INVENTION
                    || skill == Skills.ARCHAEOLOGY || skill == Skills.NECROMANCY) continue;
            int now = p.getSkills().getLevel(skill);
            int floor = skill == Skills.SUMMONING ? 0 : 1;
            if (now > floor) p.getSkills().set(skill, Math.max(floor, now - SHOCK_DRAIN));
        }
    }

    /** Infobox "poisonous = 100": starts at 100 LP. An active antipoison prevents it (Poison, "Anti-poison Active"). */
    private void poison(Player p, NPC npc, long tick) {
        if (p.getPoisonImmune() > Utils.currentTimeMillis()) return;
        Poisoning current = poisoned.get(p);
        if (current != null && current.lifePoints >= POISON_START_LP) return;
        if (current == null) p.sendMessage("You have been poisoned!");
        poisoned.put(p, new Poisoning(POISON_START_LP, tick + POISON_INTERVAL_TICKS, npc));
    }

    void forget(Player p) { poisoned.remove(p); pending.removeIf(h -> h.player == p); }

    // ------------------------------------------------------------------ dragonfire protection (dossier §4.3)

    static final class Protection {
        final int maxLifePoints; final String message;
        Protection(int maxLifePoints, String message) { this.maxLifePoints = maxLifePoints; this.message = message; }
    }

    /**
     * The KBD tier. Super antifire (or antifire with a shield) nullifies the regular breath but lets the
     * special breaths through at "around 400"; a shield or Protect/Deflect Magic caps every breath at 1,000
     * and the two "do not stack"; antifire alone gives "slight" protection (the generic 0-900); nothing
     * takes up to 4,960. Messages: Transcript:Dragonfire and the Dragonfire page.
     */
    static Protection protection(Player p, Breath breath) {
        long now = Utils.currentTimeMillis();
        boolean superAntifire = p.getSuperAntiFire() > now, antifire = p.getFireImmune() > now;
        boolean shield = dragonfireShield(p);
        boolean prayer = p.getPrayer() != null && p.getPrayer().isMageProtecting();
        boolean curse = prayer && p.getPrayer().isAncientCurses();
        if (superAntifire || antifire && shield) {
            if (!breath.special) return new Protection(0, shield && !superAntifire
                    ? "Your potion and shield fully protect you from the heat of the dragon's breath."
                    : "Your potion fully protects you from the heat of the dragon's breath.");
            return new Protection(400, "You manage to resist some of the dragon fire.");
        }
        if (shield) return new Protection(1000, "You manage to resist some of the dragon fire.");
        if (prayer) return new Protection(1000, curse ? "Your deflect curse resists some of the dragon fire."
                : "Your prayers resist some of the dragon fire.");
        if (antifire) return new Protection(900, "Your potion slightly protects you from the heat of the dragon's breath.");
        return new Protection(BREATH_MAX_LP, "You're horribly burnt by the dragon fire!");
    }

    /** Dragonfire §Protection shield family: anti-dragon shields (incl. mole and Dungeoneering), the dragonfire shield/ward/deflector line and the dragon bane square shield. */
    static boolean dragonfireShield(Player p) {
        Item worn = p.getEquipment().getItem(Equipment.SLOT_SHIELD);
        if (worn == null) return false;
        ItemDefinitions def = ItemDefinitions.getItemDefinitions(worn.getId());
        return def != null && dragonfireShieldName(def.getName());
    }

    static boolean dragonfireShieldName(String name) {
        if (name == null) return false;
        String n = name.toLowerCase(java.util.Locale.ROOT);
        if (n.startsWith("replica") || n.startsWith("broken")) return false;
        return n.contains("anti-dragon shield") || n.contains("dragonfire shield") || n.contains("dragonfire ward")
                || n.contains("dragonfire deflector") || n.contains("dragonfire shroud") || n.contains("dragon bane square shield");
    }

    // ------------------------------------------------------------------ Wilderness access bonus (§4.6)

    /** "+10% damage against the KBD for entering via the Wilderness"; it resets on leaving the lair. */
    static int outgoing(Player p, NPC target, int damage) {
        if (damage <= 0 || !handles(target) || !Boolean.TRUE.equals(p.getTemporaryAttributtes().get(BONUS_KEY))) return damage;
        if (!inLair(p)) { p.getTemporaryAttributtes().remove(BONUS_KEY); return damage; }
        return (int) Math.floor(damage * WILDERNESS_BONUS);
    }

    // ------------------------------------------------------------------ artefacts (§2.2)

    public static boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || !p.isNative950() || o == null || option < 1 || option > 5) return false;
        switch (o.getId()) {
            case EDGEVILLE_ARTEFACT: return o.getX() == 3051 && o.getY() == 3521;
            case LAVA_MAZE_ARTEFACT: return o.getX() == 3069 && o.getY() == 10249;
            case LAIR_ARTEFACT: return option == 1 && o.getX() == 2273 && o.getY() == 4680;
            case LAVA_MAZE_BOULDER: return option == 1 && o.getX() == 3069 && o.getY() == 10251;
            default: return false;
        }
    }

    /** @return a refusal message, or null once the player has been moved */
    public static String useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return "That object action is not available yet";
        if (o.getId() == LAVA_MAZE_BOULDER) {
            // Either side of the boulder: the spider corridor to the north, the artefact's safe square to the south.
            p.setNextWorldTile(new WorldTile(p.getY() >= BOULDER_CORRIDOR.getY() ? LAVA_MAZE_RETURN : BOULDER_CORRIDOR));
            return null;
        }
        if (o.getId() == LAIR_ARTEFACT) {
            Object back = p.getTemporaryAttributtes().remove(RETURN_KEY);
            p.getTemporaryAttributtes().remove(BONUS_KEY);
            p.setNextWorldTile(new WorldTile(back instanceof WorldTile ? (WorldTile) back : EDGEVILLE_RETURN));
            return null;
        }
        if (option >= 3) return "Private King Black Dragon encounters are not available yet; use the public encounter.";
        // Patch 3 Aug 2020: "Players can no longer enter the King Black Dragon boss encounter while having the teleport block debuff active".
        if (p.getTeleBlockDelay() > Utils.currentTimeMillis()) return "You cannot enter the lair while you are teleport blocked.";
        boolean wilderness = o.getId() == LAVA_MAZE_ARTEFACT;
        p.getTemporaryAttributtes().put(RETURN_KEY, wilderness ? LAVA_MAZE_RETURN : EDGEVILLE_RETURN);
        if (wilderness) p.getTemporaryAttributtes().put(BONUS_KEY, Boolean.TRUE);
        else p.getTemporaryAttributtes().remove(BONUS_KEY);
        p.setNextWorldTile(new WorldTile(LAIR_ARRIVAL));
        if (wilderness) p.sendMessage("You have been awarded a 10% damage bonus against the KBD for entering via the Wilderness. "
                + "This effect will reset when you exit the area.");
        return null;
    }
}
