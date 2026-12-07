package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.utils.Utils;
import java.util.ArrayList;
import java.util.List;

/**
 * SKILLS11P2 magic: spells cast on another player from the Magic HUD (client opcode 102, derived in pass 2), plus Heal
 * Group. RuneScape Wiki pages read 29 Sep 2026:
 * <ul>
 *   <li><i>Heal Other</i> (92; 3 astral 3 law 1 blood; 101 XP; cooldown 17 ticks shared with Heal Group): "transfers up to
 *       75% of the caster's current life points to the targeted player as long as the caster has at least 11% of their
 *       health. The targeted player must have Accept Aid to Lunar spells enabled".</li>
 *   <li><i>Heal Group</i> (95; 4 astral 3 law 2 blood; 124 XP): "distributes up to 75% of the caster's current life points
 *       among injured players that are standing within one square from the casting player ... Players must have Accept Aid
 *       enabled".</li>
 *   <li><i>Cure Other</i> (68; 10 earth 1 astral; 65 XP): "cures the targeted player of poison. The targeted player must
 *       have Accept Aid".</li>
 *   <li><i>Vengeance Other</i> (93; 10 earth 3 astral 3 death; 108 XP): the target rebounds 75% of the next hit (max 8000);
 *       "The player this spell is cast on receives the message 'You have the power of vengeance!'"; accept aid on;
 *       "Vengeance spells may only be cast every 30 seconds by the same caster".</li>
 *   <li><i>Stat Spy</i> (75; 5 body 2 cosmic 2 astral; 76 XP; Dream Mentor): shows the target's life points, skills and
 *       boosted levels; "The target of the spell receives a message that their stats are being spied upon along with the
 *       name of the caster". The retail panel is not bound: the levels go to chat (APPROX presentation).</li>
 *   <li><i>Tele-other Lumbridge / Falador / Camelot</i> (74 / 82 / 90; 84 / 92 / 100 XP): "teleports the target player, who
 *       must have Accept Aid on"; "Even if the player declines the request, the experience is obtained and the runes are
 *       used". The arrival tiles are the structs' 2941 tiles.</li>
 *   <li><i>Teleport Block</i>: "can only be cast on another player in the PvP area" - player-versus-player combat is not
 *       native on this server, so it is refused with that reason.</li>
 * </ul>
 * Every value except the XP overrides below comes from the cache struct (level 2807, runes 2898-2912, XP 2891).
 */
public final class Native950LunarOthers {
    private Native950LunarOthers() { }

    public static final double HEAL_SHARE = 0.75D, HEAL_MINIMUM = 0.11D;
    /** Heal Other / Heal Group shared cooldown: cache 2796 = 17 ticks (wiki infobox cooldown 17). */
    public static final int HEAL_COOLDOWN_TICKS = 17;
    static final String HEAL_READY = "native950.lunar.healReady", TELE_OFFER = "native950.lunar.teleOtherOffer";

    static boolean cast(Player p, Native950Magic.Spell spell, Player target) {
        switch (spell.struct) {
            case Native950LunarSpells.HEAL_OTHER: return healOther(p, spell, target);
            case Native950LunarSpells.CURE_OTHER: return cureOther(p, spell, target);
            case Native950LunarSpells.VENGEANCE_OTHER: return vengeanceOther(p, spell, target);
            case Native950LunarSpells.STAT_SPY: return statSpy(p, spell, target);
            case Native950SpellTargets.TELE_OTHER_LUMBRIDGE: case Native950SpellTargets.TELE_OTHER_FALADOR:
            case Native950SpellTargets.TELE_OTHER_CAMELOT: return teleOther(p, spell, target);
            case Native950SpellTargets.TELEPORT_BLOCK:
                p.sendMessage("Teleport Block can only be cast on another player in a PvP area."); return false;
            default: p.sendMessage("You cannot cast " + spell.name + " on another player."); return false;
        }
    }

    private static boolean aid(Player p, Player target) {
        return aid(p,target,Native950DropSocialSettings.LUNAR);
    }
    private static boolean aid(Player p,Player target,int kind){
        if (Native950DropSocialSettings.accepts(target,p,kind)) return true;
        p.sendMessage(target.getDisplayName() + " is not accepting aid."); // APPROX (wiki silent): refusal text
        return false;
    }
    static double xp(Native950Magic.Spell spell) { return Native950LunarSpells.xp(spell); }
    private static void effects(Player p, Native950Magic.Spell spell, Player target) {
        p.setNextFaceEntity(target);
        if (spell.animation >= 0) p.setNextAnimation(new Animation(spell.animation));
        if (spell.graphic >= 0 && Native950PlayerEffects.isVerifiedGraphic(spell.graphic)) target.setNextGraphics(new Graphics(spell.graphic));
    }
    private static boolean done(Player p, Native950Magic.Spell spell) {
        p.getSkills().addXp(Skills.MAGIC, xp(spell));
        Native950MagicBooks.spellCast(p, spell);
        return true;
    }

    // ------------------------------------------------------------------ Heal Other / Heal Group

    /** Life points the caster may give now (75% of current, 0 below 11% of maximum). Engine units (1 = 10 LP). */
    static int healBudget(Player p) {
        if (p.getHitpoints() < Math.ceil(p.getMaxHitpoints() * HEAL_MINIMUM)) return 0;
        return (int) Math.floor(p.getHitpoints() * HEAL_SHARE);
    }
    private static String healRefusal(Player p) {
        Object ready = p.getTemporaryAttributtes().get(HEAL_READY);
        if (ready instanceof Long && (Long) ready > Utils.currentTimeMillis()) return "You can only cast Heal Other or Heal Group every 10 seconds."; // APPROX (wiki silent): text
        if (healBudget(p) <= 0) return "You do not have enough life points to heal anyone."; // APPROX (wiki silent): text
        return null;
    }
    static boolean healOther(Player p, Native950Magic.Spell spell, Player target) {
        if (!aid(p, target)) return false;
        String refusal = healRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        int missing = target.getMaxHitpoints() - target.getHitpoints();
        if (missing <= 0) { p.sendMessage(target.getDisplayName() + " does not need healing."); return false; } // APPROX (wiki silent)
        if (!Native950LunarSpells.pay(p, spell, new Item[0], new Item[0])) return false;
        int given = Math.min(healBudget(p), missing);
        transfer(p, target, given);
        effects(p, spell, target);
        return done(p, spell);
    }
    /** Heal Group: 75% of the caster's life points split evenly between the injured, accepting players within one square. */
    static boolean healGroup(Player p, Native950Magic.Spell spell) {
        String refusal = healRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        List<Player> injured = new ArrayList<Player>();
        for (Player other : Native950LunarSpells.nearby(p))
            if (other != p && Native950DropSocialSettings.accepts(other,p,Native950DropSocialSettings.LUNAR) && other.getHitpoints() < other.getMaxHitpoints()) injured.add(other);
        if (injured.isEmpty()) { p.sendMessage("There is nobody nearby who needs healing."); return false; } // APPROX (wiki silent)
        if (!Native950LunarSpells.pay(p, spell, new Item[0], new Item[0])) return false;
        int share = healBudget(p) / injured.size();
        for (Player other : injured) transfer(p, other, Math.min(share, other.getMaxHitpoints() - other.getHitpoints()));
        if (spell.animation >= 0) p.setNextAnimation(new Animation(spell.animation));
        return done(p, spell);
    }
    private static void transfer(Player p, Player target, int amount) {
        if (amount <= 0) return;
        Native950Onslaught.cancel(p);Native950Onslaught.cancel(target);
        p.setHitpoints(p.getHitpoints() - amount); p.refreshHitPoints();
        target.heal(amount, 0, 0, false); target.refreshHitPoints();
        p.getTemporaryAttributtes().put(HEAL_READY, Utils.currentTimeMillis() + HEAL_COOLDOWN_TICKS * 600L);
    }

    // ------------------------------------------------------------------ Cure Other / Vengeance Other

    static boolean cureOther(Player p, Native950Magic.Spell spell, Player target) {
        if (!aid(p, target)) return false;
        if (!target.getPoison().isPoisoned()) { p.sendMessage(target.getDisplayName() + " is not poisoned."); return false; } // APPROX (wiki silent)
        if (!Native950LunarSpells.pay(p, spell, new Item[0], new Item[0])) return false;
        target.getPoison().reset();
        effects(p, spell, target);
        return done(p, spell);
    }
    static boolean vengeanceOther(Player p, Native950Magic.Spell spell, Player target) {
        if (!aid(p, target)) return false;
        String refusal = Native950LunarCombat.vengeanceRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        if (!Native950LunarSpells.pay(p, spell, new Item[0], new Item[0])) return false;
        target.getTemporaryAttributtes().put(Native950LunarCombat.VENGEANCE, Boolean.TRUE);
        p.getTemporaryAttributtes().put(Native950LunarCombat.VENGEANCE_READY, Utils.currentTimeMillis() + Native950LunarCombat.VENGEANCE_COOLDOWN);
        Native950LunarCombat.refresh(target);Native950LunarCombat.refresh(p);
        target.sendMessage("You have the power of vengeance!");
        effects(p, spell, target);
        return done(p, spell);
    }

    // ------------------------------------------------------------------ Stat Spy

    static boolean statSpy(Player p, Native950Magic.Spell spell, Player target) {
        String gate = Native950HousingPortals.questRefusal(p, "Dream Mentor");
        if (gate != null) { p.sendMessage(gate); return false; }
        if (!Native950LunarSpells.pay(p, spell, new Item[0], new Item[0])) return false;
        effects(p, spell, target);
        p.sendMessage("Stat Spy: " + target.getDisplayName() + " - life points " + target.getHitpoints() * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP
                + "/" + target.getMaxHitpoints() * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP + ".");
        StringBuilder line = new StringBuilder();
        for (int skill = 0; skill < Skills.SKILL_NAME.length; skill++) {
            if (line.length() > 0) line.append(", ");
            line.append(Skills.SKILL_NAME[skill]).append(' ').append(target.getSkills().getLevel(skill)).append('/').append(target.getSkills().getLevelForXp(skill));
            if (line.length() > 200) { p.sendMessage(line.toString()); line.setLength(0); }
        }
        if (line.length() > 0) p.sendMessage(line.toString());
        target.sendMessage(p.getDisplayName() + " is spying on your stats."); // APPROX (wiki paraphrase): "their stats are being spied upon along with the name of the caster"
        return done(p, spell);
    }

    // ------------------------------------------------------------------ Tele-other

    static boolean teleOther(Player p, final Native950Magic.Spell spell, final Player target) {
        if (!aid(p, target,Native950DropSocialSettings.TELE_OTHER)) return false;
        if (spell.x < 0 || spell.y < 0) { p.sendMessage("That teleport is not available."); return false; }
        if (!Native950LunarSpells.pay(p, spell, new Item[0], new Item[0])) return false;
        effects(p, spell, target);
        done(p, spell); // "Even if the player declines the request, the experience is obtained and the runes are used."
        final String caster = p.getDisplayName();
        final String place = spell.name.substring(spell.name.lastIndexOf(' ') + 1);
        target.getTemporaryAttributtes().put(TELE_OFFER, spell);
        if (target.getNative950Dialogues() == null) return true; // no native session to ask (headless fixture); the offer stays pending
        target.getDialogueManager().startDialogue(new Dialogue() {
            @Override public void start() {
                // APPROX (wiki silent): the retail request panel's wording; presented as a native options dialogue.
                sendOptionsDialogue(caster + " wishes to teleport you to " + place + ".", "Accept", "Decline");
            }
            @Override public void run(int face, int component) {
                int choice = Native950MagicBooks.optionIndex(face, component);
                if (choice < 0) return;
                end();
                if (choice == 0) acceptTeleOther(player); else player.getTemporaryAttributtes().remove(TELE_OFFER);
            }
            @Override public void finish() { }
        });
        return true;
    }

    /** The pending Tele-other offer of this player, or null. */
    public static Native950Magic.Spell offer(Player target) {
        Object o = target.getTemporaryAttributtes().get(TELE_OFFER);
        return o instanceof Native950Magic.Spell ? (Native950Magic.Spell) o : null;
    }

    /** The target accepted: the ordinary teleport refusals apply, then rise, three ticks, arrive (no runes, no XP). */
    public static boolean acceptTeleOther(Player target) {
        Native950Magic.Spell spell = offer(target);
        target.getTemporaryAttributtes().remove(TELE_OFFER);
        if (spell == null) return false;
        String refusal = Native950MagicTeleports.refusal(target);
        if (refusal != null) { target.sendMessage(refusal); return false; }
        WorldTile arrival = new WorldTile(spell.x, spell.y, spell.plane);
        World.getRegion(arrival.getRegionId(), true);
        target.resetWalkSteps();
        return target.getActionManager().setAction(new Carried(arrival));
    }

    // ------------------------------------------------------------------ Tele-group

    /**
     * Wiki <i>Tele-group Moonclan</i> (and the other Tele-group rows): "teleports the caster along with anyone within a 3x3
     * square area (including standing on the player's square) ... Players must have ... Accept Aid turned on in order to be
     * teleported by this spell. If there is no one in the 3x3 grid with 'accept aid' on then only the caster will be
     * teleported." Captured at the departure; empty for every other spell.
     */
    static List<Player> teleGroupPassengers(Player caster, Native950Magic.Spell spell) {
        List<Player> out = new ArrayList<Player>();
        if (spell == null || spell.book != Native950MagicBooks.LUNAR || !spell.name.startsWith("Tele-group")) return out;
        for (Player other : Native950LunarSpells.nearby(caster,Native950DropSocialSettings.TELE_OTHER))
            if (other != caster && Native950MagicTeleports.refusal(other) == null) out.add(other);
        return out;
    }
    /** The caster arrived: every passenger still beside the departure tile and still able to teleport arrives beside them. */
    static void teleGroupArrive(Player caster, List<Player> group, WorldTile arrival) {
        for (Player other : group) {
            if (other == null || other.hasFinished() || !other.isActive() || !Native950DropSocialSettings.accepts(other,caster,Native950DropSocialSettings.TELE_OTHER) || other.getPlane() != caster.getPlane()
                    || Math.abs(other.getX() - caster.getX()) > 1 || Math.abs(other.getY() - caster.getY()) > 1
                    || other.isLocked() || other.getNextWorldTile() != null || !other.getControlerManager().processMagicTeleport(arrival)) continue;
            other.resetWalkSteps();
            other.setNextWorldTile(new WorldTile(arrival));
            other.setNextAnimation(new Animation(Native950MagicTeleports.LAND_ANIMATION));
        }
    }

    /** One carried trip, the standard teleport's rise/land (Native950MagicTeleports ids). */
    static final class Carried extends Action {
        private final WorldTile arrival;
        private int stage;
        Carried(WorldTile arrival) { this.arrival = arrival; }
        @Override public boolean start(Player player) {
            if (!player.getControlerManager().processMagicTeleport(arrival)) return false;
            player.setNextAnimation(new Animation(Native950MagicTeleports.RISE_ANIMATION));
            player.setNextGraphics(new Graphics(Native950MagicTeleports.RISE_GRAPHIC));
            player.lock(Native950MagicTeleports.DEPARTURE_TICKS + 2);
            setActionDelay(player, 0);
            return true;
        }
        @Override public boolean process(Player player) { return !player.isDead() && player.isActive() && !player.hasFinished(); }
        @Override public int processWithDelay(Player player) {
            if (stage++ == 0) return Native950MagicTeleports.DEPARTURE_TICKS - 1;
            if (stage == 2) {
                player.setNextWorldTile(new WorldTile(arrival));
                player.setNextAnimation(new Animation(Native950MagicTeleports.LAND_ANIMATION));
                player.setNextGraphics(new Graphics(Native950MagicTeleports.LAND_GRAPHIC));
                return 1;
            }
            player.unlock();
            return -1;
        }
        @Override public void stop(Player player) { player.unlock(); }
    }
}
