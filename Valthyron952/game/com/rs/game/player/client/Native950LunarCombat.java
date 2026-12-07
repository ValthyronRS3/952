package com.rs.game.player.client;

import com.rs.game.ForceTalk;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.utils.Utils;

/**
 * SKILLS11 magic: the two Lunar spells that act on the hits a player takes.
 * <ul>
 *   <li><i>Vengeance</i> (94, 10 earth 4 astral 2 death, 112 XP; cache cooldown 50 ticks): "rebounds 75% of the damage of the
 *       next hit back to their opponent"; "The player will say 'Taste vengeance!'"; "Players may only cast Vengeance once
 *       every 30 seconds"; "Vengeance can hit up to a maximum of 8000 damage"; the user still takes the whole hit; "the
 *       effect will wear off upon log out" (so it is not saved).</li>
 *   <li><i>Disruption Shield</i> (90, 10 body 3 blood 3 astral, 97 XP; cache cooldown 100 ticks): "nullifies the next melee,
 *       magic, ranged, necromancy or soft typeless hit that the player receives"; "a 1 minute cooldown between casts".</li>
 * </ul>
 * Only creature hits reach these hooks (Native950MeleeCombat.scriptedNpcHit); PvP is not native.
 */
public final class Native950LunarCombat {
    private Native950LunarCombat() { }
    static final int SAVE_TAG=260;
    static final String VENGEANCE = "native950.lunar.vengeance", VENGEANCE_READY = "native950.lunar.vengeanceReady";
    static final String SHIELD = "native950.lunar.shield", SHIELD_READY = "native950.lunar.shieldReady";
    private static final String VENGEANCE_UI_DEADLINE="native950.lunar.vengeanceUiDeadline";
    public static final double VENGEANCE_SHARE = 0.75D;
    public static final int VENGEANCE_CAP_LP = 8000;
    public static final long VENGEANCE_COOLDOWN = 30_000L, SHIELD_COOLDOWN = 60_000L;

    public static boolean vengeanceActive(Player p) { return Boolean.TRUE.equals(p.getTemporaryAttributtes().get(VENGEANCE)); }
    public static boolean shieldActive(Player p) { return Boolean.TRUE.equals(p.getTemporaryAttributtes().get(SHIELD)); }

    /** Null when Vengeance may be cast now, otherwise the refusal. */
    static String vengeanceRefusal(Player p) {
        Object ready = p.getTemporaryAttributtes().get(VENGEANCE_READY);
        if (ready instanceof Long && (Long) ready > Utils.currentTimeMillis()) return "You can only cast vengeance spells every 30 seconds.";
        return null;
    }
    static void armVengeance(Player p) {
        p.getTemporaryAttributtes().put(VENGEANCE, Boolean.TRUE);
        p.getTemporaryAttributtes().put(VENGEANCE_READY, Utils.currentTimeMillis() + VENGEANCE_COOLDOWN);
        refresh(p);
    }
    static String shieldRefusal(Player p) {
        Object ready = p.getTemporaryAttributtes().get(SHIELD_READY);
        if (ready instanceof Long && (Long) ready > Utils.currentTimeMillis()) return "You can only cast Disruption Shield once every minute.";
        if (shieldActive(p)) return "You already have a Disruption Shield active.";
        return null;
    }
    static void armShield(Player p) {
        p.getTemporaryAttributtes().put(SHIELD, Boolean.TRUE);
        p.getTemporaryAttributtes().put(SHIELD_READY, Utils.currentTimeMillis() + SHIELD_COOLDOWN);
        Native950BuffBar.disruptionCast(p);
        refresh(p);
    }

    /** Native armed icons are untimed. Only Vengeance has an evidenced cooldown bar entry;
     * its existing absolute deadline is repainted once per cast or bar remount. */
    public static void refresh(Player p){
        if(p==null||!p.isNative950()||!Native950BuffBar.mounted(p))return;
        if(vengeanceActive(p))Native950BuffBar.show(p,Native950BuffBar.VENGEANCE,0);
        else Native950BuffBar.clear(p,Native950BuffBar.VENGEANCE);
        if(shieldActive(p))Native950BuffBar.show(p,Native950BuffBar.DISRUPTION_SHIELD,0);
        else Native950BuffBar.clear(p,Native950BuffBar.DISRUPTION_SHIELD);
        Object value=p.getTemporaryAttributtes().get(VENGEANCE_READY);
        long deadline=value instanceof Long?(Long)value:0,left=deadline-Utils.currentTimeMillis();
        if(left<=0){Native950BuffBar.clear(p,Native950BuffBar.VENGEANCE_COOLDOWN);p.getTemporaryAttributtes().remove(VENGEANCE_UI_DEADLINE);return;}
        Object prior=p.getTemporaryAttributtes().get(VENGEANCE_UI_DEADLINE);
        if(!(prior instanceof Long)||(Long)prior!=deadline||Native950BuffBar.shown(p,Native950BuffBar.VENGEANCE_COOLDOWN)<0){
            Native950BuffBar.show(p,Native950BuffBar.VENGEANCE_COOLDOWN,(int)Math.min(50,(left+599)/600));
            p.getTemporaryAttributtes().put(VENGEANCE_UI_DEADLINE,deadline);
        }
    }

    /** Disruption36976134 explicitly survives logout/login; Vengeance37185863 does not.
     * The original cast deadline continues on the same wall clock across a reload, so
     * saving cannot renew an armed shield or reset its one-minute casting interval. */
    static byte[] captureShield(Player p){
        Object deadline=p.getTemporaryAttributtes().get(SHIELD_READY);
        long ready=deadline instanceof Long?Math.max(0,(Long)deadline):0;
        if(ready<=Utils.currentTimeMillis())ready=0;
        boolean armed=shieldActive(p);
        return !armed&&ready==0?null:java.nio.ByteBuffer.allocate(10).put((byte)1).put((byte)(armed?1:0)).putLong(ready).array();
    }
    static boolean validSavedShield(byte[] data){
        return data!=null&&data.length==10&&data[0]==1&&(data[1]==0||data[1]==1)&&java.nio.ByteBuffer.wrap(data,2,8).getLong()>=0;
    }
    static void restoreShield(Player p,byte[] data){
        p.getTemporaryAttributtes().remove(SHIELD);p.getTemporaryAttributtes().remove(SHIELD_READY);
        p.getTemporaryAttributtes().remove(VENGEANCE);
        refresh(p);
        if(!validSavedShield(data))return;
        long ready=java.nio.ByteBuffer.wrap(data,2,8).getLong(),now=Utils.currentTimeMillis();
        if(ready>now+SHIELD_COOLDOWN)return; // impossible future deadline cannot create a permanent lock
        if(data[1]==1)p.getTemporaryAttributtes().put(SHIELD,Boolean.TRUE);
        if(ready>now)p.getTemporaryAttributtes().put(SHIELD_READY,ready);
        refresh(p);
    }

    /** Native950MeleeCombat hook: Disruption Shield absorbs the whole next damaging hit. */
    static int incoming(Player player, NPC npc, int damage) {
        damage = Native950SerenSpells.incoming(player, damage); // SKILLS11P2 magic: Emerald Aurora damage reduction
        return consumeShield(player,damage*10.0)?0:damage;
    }

    /** Disruption36976134 precedes Resonance, Devotion and Enhanced Devoted.
     * Its historical1LP exception is checked before those effects reduce a normal hit to1LP. */
    static boolean consumeShield(Player player,double lifePoints){
        if(lifePoints<=1||player==null||!shieldActive(player))return false;
        player.getTemporaryAttributtes().remove(SHIELD);
        refresh(player);
        player.sendMessage("Your Disruption Shield blocked damage.");
        return true;
    }

    /** Native950MeleeCombat hook: Vengeance rebounds 75% of the hit that landed, at most 8000 life points. */
    static void vengeance(Native950MeleeCombat combat, Player player, NPC npc, int actual) {
        if (actual <= 0 || player == null || npc == null || !vengeanceActive(player) || player.isDead()) return;
        player.getTemporaryAttributtes().remove(VENGEANCE);
        refresh(player);
        player.setNextForceTalk(new ForceTalk("Taste vengeance!"));
        double lp = Math.min(VENGEANCE_CAP_LP, actual * (double) Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP * VENGEANCE_SHARE);
        Native950BossFight fight=combat.fight(npc);
        if(fight==null)combat.reflectDefensive(player,npc,lp);
        else if(!fight.defences().deflectImmune())Native950BossCombat.reflected(fight,player,lp);
    }
}
