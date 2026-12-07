package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.Magic;
import com.rs.utils.Utils;
import java.util.ArrayList;
import java.util.List;

/**
 * The standard spellbook's law-rune teleports.
 *
 * <p>Every destination, level, rune bill and experience value is the cache's: the spell struct
 * carries the arrival tile packed in param 2941 ({@code plane &lt;&lt; 28 | x &lt;&lt; 14 | y}) and the
 * experience in 2891, and {@link Native950Magic#verifyCacheBindings()} re-reads both. The
 * animation pair 8939/8941 with graphics 1576/1577 is the standard-book teleport the 910 engine
 * used and is unchanged in the 950 cache; the wiki's "fastest possible cast speed is once per 1.8
 * seconds" is the three-tick departure below.</p>
 *
 * <p>Quest and unlock gates are <b>not</b> modelled: the native save has no quest state, so the
 * spells that retail locks behind Plague City, Watchtower, Eadgar's Ruse, Recipe for Disaster or
 * a player-owned house are offered ungated and say so in their chooser row. Tele-other and House
 * Teleport are excluded outright - the first needs another player with Accept Aid, the second a
 * house. This is stated in reports/magic.md.</p>
 */
public final class Native950MagicTeleports {
    /** Standard-book teleport effects: rise animation/graphic, then the landing pair. */
    public static final int RISE_ANIMATION = 8939, LAND_ANIMATION = 8941, RISE_GRAPHIC = 1576, LAND_GRAPHIC = 1577;
    /** Ticks between the cast and the arrival (RuneScape Wiki: one teleport per 1.8 seconds). */
    public static final int DEPARTURE_TICKS = 3;
    /** SKILLS11 magic: Ancient and Lunar teleport cast sequences and graphics (910 engine Magic.java). */
    public static final int ANCIENT_ANIMATION = 1979, ANCIENT_GRAPHIC = 1681, LUNAR_ANIMATION = 9606, LUNAR_GRAPHIC = 1685;
    /** Ape Atoll Teleport also consumes one banana (Ape Atoll Teleport). */
    static final int APE_ATOLL = 14781, BANANA = 1963;
    /** Spells this surface never offers: they need a second player or a player-owned house. */
    private static final int[] EXCLUDED = {14788, 14794, 14799, 14760};
    /** Teleports retail locks behind a quest or area unlock; offered, but labelled. */
    private static final int[] QUEST_GATED = {14768, 14773, 14778, 28493, 14781};

    private Native950MagicTeleports() { }

    public static List<Native950Magic.Spell> available(Player player) {
        List<Native950Magic.Spell> result = new ArrayList<Native950Magic.Spell>();
        int level = player.getSkills().getLevel(Skills.MAGIC);
        if (Native950MagicBooks.active(player) != Native950MagicBooks.STANDARD) return result; // SKILLS11 magic: standard book only
        for (Native950Magic.Spell spell : Native950Magic.teleports()) {
            if (excluded(spell.struct) || level < spell.level) continue;
            result.add(spell);
        }
        return result;
    }

    static boolean excluded(int struct) {
        for (int id : EXCLUDED) if (id == struct) return true;
        return false;
    }
    static boolean questGated(int struct) {
        for (int id : QUEST_GATED) if (id == struct) return true;
        return false;
    }

    /** The extra backpack items a teleport needs beyond its runes. */
    static Item[] extras(Native950Magic.Spell spell) {
        return spell.struct == APE_ATOLL ? new Item[] {new Item(BANANA, 1)} : new Item[0];
    }

    public static List<Native950ProductionMenu.Choice> choices(final Player player) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        for (final Native950Magic.Spell spell : available(player)) {
            String note = questGated(spell.struct) ? " [quest unlock not modelled]" : "";
            choices.add(new Native950ProductionMenu.Choice(spell.name + " (level " + spell.level + ", "
                    + spell.castExperience() + " XP)" + note,
                    (Runnable) () -> start(player, spell)));
        }
        return choices;
    }

    /** Casts one teleport, or explains why it cannot happen. Never consumes before the departure. */
    public static boolean start(Player player, Native950Magic.Spell spell) {
        if (spell == null || !spell.teleport() || excluded(spell.struct)) {
            message(player, "That teleport is not available."); return false;
        }
        String refusal = refusal(player);
        if (refusal != null) { message(player, refusal); return false; }
        String cost = Native950Magic.costRefusal(player, spell);
        if (Native950ArchaeologyRelicEffects.abyssalLink(player)) cost = null; // BIG8P2 archaeology: Abyssal Link relic (no runes)
        if (cost != null) { message(player, cost); return false; }
        for (Item extra : extras(spell))
            if (!player.getInventory().containsItem(extra.getId(), extra.getAmount())) {
                message(player, "You need " + extra.getAmount() + " x "
                        + Native950CacheItems.definition(extra.getId()).getName() + " to cast " + spell.name + ".");
                return false;
            }
        WorldTile arrival = new WorldTile(spell.x, spell.y, spell.plane);
        World.getRegion(arrival.getRegionId(), true);
        if (!World.isFloorFree(arrival.getPlane(), arrival.getX(), arrival.getY())) {
            message(player, "Something is blocking that arrival point."); return false;
        }
        player.resetWalkSteps(); player.setRouteEvent(null);
        return player.getActionManager().setAction(new Journey(spell, arrival));
    }

    /** Combat, movement and lock refusals; the same boundary the lodestone network uses. */
    public static String refusal(Player player) {
        if (player == null || !player.isNative950() || !player.isActive() || player.hasFinished() || player.isDead())
            return "You cannot teleport right now.";
        if (Native950AgilitySerenity.onPost(player)) return "You cannot teleport while on a serenity post.";
        String hefin = Native950AgilityHefin.teleportRefusal(player); if (hefin != null) return hefin; // SKILLS15 agility: "teleportation is not allowed" on the Hefin Agility Course
        if (player.isLocked() || player.isNative950ForceMovementActive() || player.getNextForceMovement() != null
                || player.getNextWorldTile() != null || player.hasTeleported()
                || Boolean.TRUE.equals(player.getTemporaryAttributtes().get("teleporting")))
            return "Finish your current movement before teleporting.";
        long now = Utils.currentTimeMillis();
        if (player.getAttackedBy() != null || player.getAttackedByDelay() + 10000 > now
                || player.getAttackingDelay() + 10000 > now)
            return "You cannot teleport until 10 seconds after the end of combat.";
        String boss = Native950BossHooks.teleportRefusal(player, null); if (boss != null) return boss; // BOSSES C0 H31
        return null;
    }

    /** One trip: rise, three ticks, arrive. The runes are paid at the departure, never before. */
    static final class Journey extends Action {
        private final Native950Magic.Spell spell;
        private final WorldTile arrival;
        private int stage;
        private long ownedLock;
        private Native950AchievementCamelot.Cast camelot;
        private java.util.List<Player> group = java.util.Collections.emptyList(); // SKILLS11P2 magic: Tele-group passengers
        Journey(Native950Magic.Spell spell, WorldTile arrival) { this.spell = spell; this.arrival = arrival; }
        @Override public boolean start(Player player) {
            if (refusal(player) != null) return false;
            camelot=Native950AchievementCamelot.starting(player,this,spell,arrival);
            if(spell.struct==14763&&camelot==null)return false;
            if (!player.getControlerManager().processMagicTeleport(arrival)||camelot!=null&&!camelot.current(false)) return false;
            if (player.getNative950Combat() != null) player.getNative950Combat().stop(player);
            // SKILLS11 magic: Ancient (1979 / 1681) and Lunar (9606 / 1685) teleports have their own cast (910 engine ids).
            player.setNextAnimation(new Animation(spell.book == 1 ? ANCIENT_ANIMATION : spell.book == 2 ? LUNAR_ANIMATION : RISE_ANIMATION));
            int rise = spell.book == 1 ? ANCIENT_GRAPHIC : spell.book == 2 ? LUNAR_GRAPHIC : RISE_GRAPHIC;
            if (spell.book == 0 || Native950PlayerEffects.isVerifiedGraphic(rise)) player.setNextGraphics(new Graphics(rise));
            player.lock(DEPARTURE_TICKS + 2);
            ownedLock = player.getLockDelay();
            group = Native950LunarOthers.teleGroupPassengers(player, spell); // SKILLS11P2 magic: 3x3, Accept Aid
            setActionDelay(player, 0);
            return true;
        }
        @Override public boolean process(Player player) {
            return !player.isDead() && player.isActive() && !player.hasFinished() && (camelot==null||stage>=2||camelot.current(true));
        }
        @Override public int processWithDelay(Player player) {
            if (stage++ == 0) return DEPARTURE_TICKS - 1;
            if (stage == 2) {
                Item[] runes = Native950Magic.cost(player, spell);
                if (Native950ArchaeologyRelicEffects.abyssalLink(player)) runes = new Item[0]; // BIG8P2 archaeology: Abyssal Link relic
                Item[] extras = extras(spell);
                Item[] consumed = new Item[(runes == null ? 0 : runes.length) + extras.length];
                if (runes == null || !World.isFloorFree(arrival.getPlane(), arrival.getX(), arrival.getY())
                        || camelot==null&&!player.getControlerManager().processMagicTeleport(arrival)) {
                    message(player, "Your teleport fizzles out."); return -1;
                }
                System.arraycopy(runes, 0, consumed, 0, runes.length);
                System.arraycopy(extras, 0, consumed, runes.length, extras.length);
                if (camelot!=null?!camelot.pay(consumed):consumed.length > 0 && !Native950Skilling.exchange(player, consumed, new Item[0])) {
                    message(player, "You no longer have the runes for " + spell.name + "."); return -1;
                }
                Native950Ingenuity.consume(player);
                for (Item paid : consumed) if (paid != null && paid.getId() == 563 && paid.getAmount() > 0)
                    Native950LeaguesGlobal.lawTeleport(player);
                player.setNextWorldTile(new WorldTile(arrival));
                if (spell.struct == 14831) Native950LeaguesGlobal.moonclan(player);
                if(camelot!=null)camelot.departed(player.getNextWorldTile());
                Native950AchievementMagic.teleported(player, spell.struct);
                Native950LunarOthers.teleGroupArrive(player, group, arrival); // SKILLS11P2 magic: Tele-group takes the accepting players
                Native950MagicBooks.spellCast(player, spell); // SKILLS11 magic: a cast ends a Spellbook Swap
                player.getControlerManager().magicTeleported(Magic.MAGIC_TELEPORT);
                player.setNextFaceWorldTile(arrival.transform(0, -1, 0));
                player.setNextAnimation(new Animation(spell.book == 0 ? LAND_ANIMATION : -1));
                if (spell.book == 0) player.setNextGraphics(new Graphics(LAND_GRAPHIC));
                double experience = spell.book == 0 ? spell.castExperience() : Native950LunarSpells.xp(spell); // SKILLS11 magic: wiki XP overrides
                if (experience > 0 && !Native950ArchaeologyRelicEffects.abyssalLink(player)) player.getSkills().addXp(Skills.MAGIC, experience); // BIG8P2 archaeology: Abyssal Link gives no Magic XP
                return 1;
            }
            unlock(player);
            return -1;
        }
        @Override public void stop(Player player) {
            player.setNextAnimation(new Animation(-1));
            Native950PlayerEffects.queueClear(player);
            unlock(player);
        }
        private void unlock(Player player) {
            if (ownedLock != 0 && player.getLockDelay() == ownedLock) player.unlock();
            ownedLock = 0;
        }
    }

    private static void message(Player player, String message) {
        if (player != null) player.getPackets().sendGameMessage(message);
    }
}
