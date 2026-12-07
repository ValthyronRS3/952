package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/**
 * SKILLS11 magic: the Ancient Magicks combat spells' special effects and area (RuneScape Wiki, <i>Ancient Magicks</i>
 * (Characteristics), <i>Smoke spells</i>, <i>Shadow spells</i>, <i>Blood spells</i>, <i>Ice spells</i>, <i>Ice Rush</i> /
 * <i>Ice Burst</i> / <i>Ice Blitz</i> / <i>Ice Barrage</i>, <i>Blood Barrage</i>, <i>Burst spells</i>, <i>Barrage spells</i>):
 * <ul>
 *   <li>"These spells' special effects have a 100% chance of triggering when using the Magic basic attack, and a 10% chance
 *       on hit when using any other ability (or 20% with Dark Form)."</li>
 *   <li>Smoke: "lower the target's hit chance by 5% for 10 seconds". Shadow: "lower the target's damage dealt by 5% for 10
 *       seconds". Blood: "heal the caster 5% of the damage dealt ... and 3% of damage to secondary targets". Ice: freeze for
 *       2.4 (Rush), 4.8 (Burst), 7.2 (Blitz) and 9.6 (Barrage) seconds; no freeze on a stun-immune target.</li>
 *   <li>Burst and Barrage cast with the basic attack "strike a 3x3 square area surrounding the target"; "Damage to secondary
 *       targets is 35% less". Rush and Blitz hit one target.</li>
 * </ul>
 * Damage, runes and experience are the ordinary magic basic attack's (struct 2877 = 9.6 x level, paid on the kill like
 * every other style). Unlocks: the Zarosian Rush-Barrage rows need Desert Treasure, Exsanguinate / Incite Fear City of
 * Senntisten and the four Auroras The Light Within - enforced once the quest is native (standing rule).
 * <p>Not modelled (listed in the report): the Senntisten and Seren spells' own special effects (they cast as plain
 * damage), and the smoke hit-chance reduction is applied multiplicatively (x0.95).</p>
 * <p>SKILLS11P2 magic: smoke and shadow now live on the shared per-target modifier API (Native950TargetModifiers families
 * {@code ancient-smoke} / {@code ancient-shadow}), and Dark Form (Ancient Curses prayer 21, read through the prayer-active
 * API {@code Prayer.usingPrayer(1, 21)}) doubles the ability chance to 20% ("or 20% with Dark Form").</p>
 */
public final class Native950AncientMagicks {
    private Native950AncientMagicks() { }

    public static final int SMOKE = 1, SHADOW = 3, BLOOD = 4, ICE = 2; // cache element codes (2873) of the four families
    public static final double ABILITY_CHANCE = 0.10D, DARK_FORM_CHANCE = 0.20D, SECONDARY_DAMAGE = 0.65D;
    /** Dark Form, Ancient Curses prayer id 21 (Native950PrayerSlots). */
    static final int DARK_FORM = 21;
    public static final double BLOOD_PRIMARY = 0.05D, BLOOD_SECONDARY = 0.03D, SMOKE_HIT_CHANCE = 0.95D, SHADOW_DAMAGE = 0.95D;
    public static final long DEBUFF_MILLIS = 10_000L;
    /** Freeze of Rush, Burst, Blitz, Barrage in milliseconds (2.4 / 4.8 / 7.2 / 9.6 s). */
    public static final long[] FREEZE_MILLIS = {2400L, 4800L, 7200L, 9600L};

    private static final Object BLOOD_CARRY = new Object();

    /** Rush 0, Burst 1, Blitz 2, Barrage 3; -1 for any other row. */
    public static int tier(Native950Magic.Spell spell) {
        if (spell == null || spell.book != Native950MagicBooks.ANCIENT) return -1;
        String n = spell.name;
        return n.endsWith(" Rush") ? 0 : n.endsWith(" Burst") ? 1 : n.endsWith(" Blitz") ? 2 : n.endsWith(" Barrage") ? 3 : -1;
    }
    /** The sixteen Desert Treasure spells (Smoke/Shadow/Blood/Ice x Rush/Burst/Blitz/Barrage). */
    public static boolean zarosian(Native950Magic.Spell spell) { return tier(spell) >= 0; }
    public static boolean area(Native950Magic.Spell spell) { int t = tier(spell); return t == 1 || t == 3; }

    /** Ancient Magicks, "Skill and quest requirements": the quest each group of combat spells needs. */
    public static String unlockRefusal(Player p, Native950Magic.Spell spell) {
        if (spell == null || spell.book != Native950MagicBooks.ANCIENT) return null;
        if (zarosian(spell)) return Native950HousingPortals.questRefusal(p, "Desert Treasure");
        if (spell.name.endsWith("Aurora")) return Native950HousingPortals.questRefusal(p, "The Light Within");
        return Native950HousingPortals.questRefusal(p, "City of Senntisten");
    }

    /**
     * Native950MeleeCombat.applyPlayerStrike hook, after a magic hit on {@code npc} landed for {@code actual} engine HP.
     * {@code unit} is one roll in [0,1) from the encounter's RNG.
     */
    static void afterStrike(Native950MeleeCombat combat, Player player, NPC npc, int actual, boolean ability, double unit) {
        Native950Magic.Spell spell = Native950Magic.selected(player);
        afterHit(combat,player,npc,spell,actual,!ability,true,unit);
        if(!ability&&combat!=null&&area(spell)){
            Native950AbilityLoadout loadout=combat.abilityLoadout(player,npc);
            if(loadout!=null){
                Native950OffensiveAbilities.Strike snapshot=new Native950OffensiveAbilities.Strike(Native950AbilityBook.byRow(6,258),0,-1,null,
                        loadout.base,loadout.chance,loadout.prayer,Native950OffensiveAbilities.basicCritChance(player,loadout.style,npc),loadout.critLevel,loadout);
                snapshot.ringCriticalChance=Native950CombatRings.criticalChance(player,npc);
                snapshot.originalPrimary=npc;
                afterBasicStrike(combat,player,npc,snapshot,actual);
            }
        }
    }

    /** One admitted direct impact. A null snapshot excludes unrelated passives and damage-over-time.
     * Primary identifies the cast's main target, not whether this is the channel's first hit. */
    static void afterHit(Native950MeleeCombat combat,Player player,NPC npc,Native950Magic.Spell spell,
            int actual,boolean basic,boolean primary,double unit){
        if(player==null||npc==null||spell==null||actual<=0)return;
        if(basic&&primary){Native950MagicBooks.spellCast(player,spell);Native950LeaguesDesert.iceBarrage(player,spell);}
        Native950SerenSpells.afterStrike(player,spell,actual,!basic,unit);
        if(zarosian(spell)&&(basic||unit<abilityChance(player)))apply(player,npc,spell,actual,primary,basic);
    }

    /** Burst/Barrage area belongs to the accepted basic once, never to a proc or channel callback. */
    static void afterBasicStrike(Native950MeleeCombat combat,Player player,NPC npc,
            Native950OffensiveAbilities.Strike snapshot,int actual){
        if(combat==null||player==null||npc==null||snapshot==null||snapshot.loadout==null||!area(snapshot.loadout.spell))return;
        Native950Magic.Spell spell=snapshot.loadout.spell;
        Native950MeleeCombat.Rolls rolls=combat.rolls;
        for (NPC other : combat.chainTargets(player, npc, 8, 1)) {
            if (other == npc) continue;
            // The35% reduction applies to this target's own roll, before target mitigation.
            // The primary's actual HP loss can be capped by overkill or a boss mechanic.
            double chance=snapshot.hitChance(combat,player,other);
            double critChance=snapshot.critChance-snapshot.ringCriticalChance+Native950CombatRings.criticalChance(player,other);
            double extra=Native950RangedMagicAbilityExpansion.criticalDamageBonus(player,Native950CombatStyles.MAGIC)
                    +Native950Hexes.criticalDamageBonus(other,Native950CombatStyles.MAGIC)+Native950CombatRings.criticalDamage(player,other);
            if(snapshot.loadout.surgingStorm)extra+=Native950RangedMagicWeaponSpecials.criticalDamageRoll(true,rolls.unit());
            Native950EclipsedSoul.takeCriticals();
            int splash=Native950OffensiveAbilities.hit(snapshot.base*snapshot.basicDamageMultiplier,chance,rolls.unit(),rolls.unit(),critChance,
                    snapshot.strength,90+snapshot.basicWindowBonus,110+snapshot.basicWindowBonus,SECONDARY_DAMAGE,snapshot.prayer,rolls.round(),extra,snapshot.loadout.precise);
            boolean critical=Native950EclipsedSoul.takeCriticals()>0;
            int sequence=snapshot.loadout.twoHanded&&spell.altAnimation>=0?spell.altAnimation:spell.animation;
            Native950AbilityPresentation.Visual visual=Native950MagicBasicPresentation.resolve(spell,sequence);
            if(visual.impact>0)Native950CombatGraphics.queue(other,visual.impact,0,Native950Projectiles.IMPACT_HEIGHT);
            int dealt = combat.abilityHit(player,other,splash,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.MAGIC,snapshot.ability,critical,null,false);
            if (dealt > 0) afterHit(combat,player,other,spell,dealt,true,false,0);
            if(critical&&dealt>0)Native950AbilityExpansion.critical(player,Native950CombatStyles.MAGIC,1);
        }
    }

    /** Blood Barrage explicitly permits each Combust hit to roll its healing effect.
     * Use the burn's accepted spell; unrelated burns, poison and passive hits stay excluded. */
    static void afterCombust(Player player,NPC target,Native950OffensiveAbilities.Strike snapshot,int actual,double unit){
        Native950Magic.Spell spell=snapshot==null||snapshot.loadout==null?null:snapshot.loadout.spell;
        if(player!=null&&target!=null&&snapshot!=null&&actual>0&&snapshot.ability.book==6&&snapshot.ability.row==5&&zarosian(spell)&&spell.element==BLOOD&&unit<abilityChance(player))
            heal(player,actual,target==snapshot.originalPrimary?BLOOD_PRIMARY:BLOOD_SECONDARY);
    }

    /** "a 10% chance on hit when using any other ability (or 20% with Dark Form)". */
    public static double abilityChance(Player player) {
        return player != null && player.getPrayer() != null && player.getPrayer().usingPrayer(1, DARK_FORM) ? DARK_FORM_CHANCE : ABILITY_CHANCE;
    }

    /** One target's effect of one cast. */
    static void apply(Player player, NPC npc, Native950Magic.Spell spell, int dealt, boolean primary) {
        apply(player,npc,spell,dealt,primary,false);
    }
    private static void apply(Player player,NPC npc,Native950Magic.Spell spell,int dealt,boolean primary,boolean basic) {
        switch (spell.element) {
            case SMOKE: Native950TargetModifiers.apply(npc, Native950TargetModifiers.ANCIENT_SMOKE, "smoke", Native950TargetModifiers.Stat.HIT_CHANCE, SMOKE_HIT_CHANCE, DEBUFF_MILLIS); break;
            case SHADOW: Native950TargetModifiers.apply(npc, Native950TargetModifiers.ANCIENT_SHADOW, "shadow", Native950TargetModifiers.Stat.DAMAGE_DEALT, SHADOW_DAMAGE, DEBUFF_MILLIS); break;
            case ICE:
                // Ice spell freezes do not work on stun-immune creatures. The shared bind
                // seam also respects freeze immunity, no-refresh and encounter callbacks.
                Runnable freezeReceipt=Native950AchievementDesertCombat.freezing(player,npc,spell,basic);
                if(!npc.isStunImmune()&&Native950BossCombat.applyStatus(player,npc,Native950BossFight.StatusKind.BIND,(int)(FREEZE_MILLIS[tier(spell)]/600))&&freezeReceipt!=null)freezeReceipt.run();
                break;
            case BLOOD: heal(player, dealt, primary ? BLOOD_PRIMARY : BLOOD_SECONDARY); break;
            default:
        }
    }

    /** Blood spells: a share of the damage in life points, carried below one engine unit so small hits still heal. */
    static void heal(Player player, int dealt, double share) {
        if (dealt <= 0 || player.isDead()) return;
        if(player.getHitpoints()>=player.getMaxHitpoints()){player.getTemporaryAttributtes().remove(BLOOD_CARRY);return;}
        Object carried = player.getTemporaryAttributtes().get(BLOOD_CARRY);
        double lp = dealt * (double) Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP * share + (carried instanceof Double ? (Double) carried : 0D);
        int engine = (int) Math.floor(lp / Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP);
        player.getTemporaryAttributtes().put(BLOOD_CARRY, lp - engine * (double) Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP);
        if (engine <= 0 || player.getHitpoints() >= player.getMaxHitpoints()) return;
        player.heal(engine, 0, 0, false);
        if(player.getHitpoints()>=player.getMaxHitpoints())player.getTemporaryAttributtes().remove(BLOOD_CARRY);
        player.addHitBars(); player.refreshHitPoints();
    }

    public static boolean smoked(NPC npc) { return Native950TargetModifiers.active(npc, Native950TargetModifiers.ANCIENT_SMOKE); }
    public static boolean shadowed(NPC npc) { return Native950TargetModifiers.active(npc, Native950TargetModifiers.ANCIENT_SHADOW); }

    /**
     * Native950MeleeCombat hook (pass-1 line kept): a creature's hit chance after every per-target modifier - smoke spells,
     * Confuse / Stagger (SKILLS11P2: Native950TargetModifiers).
     */
    static double npcHitChance(NPC npc, double chance) { return Native950TargetModifiers.hitChance(npc, chance); }
    /** Native950MeleeCombat hook (pass-1 line kept): a creature's damage after shadow spells and Weaken / Enfeeble. */
    static int npcDamage(NPC npc, int damage) { return Native950TargetModifiers.damageDealt(npc, damage); }
}
