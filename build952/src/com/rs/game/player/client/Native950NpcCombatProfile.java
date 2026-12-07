package com.rs.game.player.client;

/** Immutable resolved basic combat metadata. HP and maxHit retain Valthyron engine units. */
public final class Native950NpcCombatProfile {
    public final int npcId, size, combatLevel, hp, attackLevel, defenceLevel;
    public final int maxHit, attackSpeed, deathTicks, respawnTicks;
    public final int attackAnim, blockAnim, deathAnim, meleeAttackBonus, meleeDefenceBonus;

    public final String name;
    public final boolean cacheAttackSpeed, cacheAttackBonus, cacheDefenceBonus;
    public final int deathAnimationTicks;
    /**
     * The creature's <b>reach class</b>: melee=0 (one tile), ranged=1 and magic=2 (seven tiles,
     * the authored engine's ordinary NPCCombat reach). Specials require encounter scripts.
     * This is the authored row's style; {@link #damageType} carries the combat triangle.
     */
    public final int attackStyle, attackRange;
    /**
     * The combat-triangle <b>damage type</b> of this creature's basic attack: melee=0, ranged=1,
     * magic=2. It decides the hit splat, which protection prayer and deflect curse apply, which of
     * the creature's own levels it attacks with and which of the cache's three max-hit stores
     * (param 641/643/965) its maximum comes from.
     *
     * <p>It is separate from {@link #attackStyle} on purpose. The RS3 wiki's
     * {@code primary_attack_style} is a damage type, not a reach: giant spiders and scorpions deal
     * Ranged-typed damage and ghosts deal Magic-typed damage while all of them still walk up and
     * bite. {@link Native950CombatRowCorrections} promotes this field only when the cache's own
     * combat class (param 26) types the creature the same way; the reach stays what the authored
     * row shipped, because nothing on this revision publishes a per-creature reach. It equals
     * {@link #attackStyle} for every creature with no corroborated promotion.</p>
     */
    public final int damageType;
    /**
     * Which of the cache's three max-hit stores {@link #maxHit} came from - 641 melee, 643 ranged,
     * 965 magic - or 0 when the maximum is the authored figure or a declared life-point row. A
     * creature whose damage type was promoted but whose cache carries no store for that type keeps
     * the corroborated melee figure, and says so here rather than claiming the typed store.
     */
    public final int maxHitParam;
    public final boolean aggressive;
    /** Raw cache armour rating (param 2865); it equals the wiki "armour" figure one for one. */
    public final int cacheArmour;
    /** Raw cache accuracy (param 29), the wiki "accuracy" figure. */
    public final int cacheAccuracy;
    /** Combat class (param 26): 1 melee, 2 ranged, 3 magic, 17 necromancy, 0 when absent. */
    public final int combatClass;
    /** Specific weakness (param 2848): 5 stab, 6 slash, 7 crush and the elemental/ranged codes. */
    public final int weaknessType;
    /** Affinities 2849..2852 in role order (weakness, weak class, neutral, strong class); -1 = default. */
    private final int[] affinities;
    /**
     * Unit declaration for {@link #maxHit}. True: the value is an exact engine-HP maximum taken
     * from the cache's own max-hit store (param 641/643/965, life points x10) or a declared
     * life-point row ({@link Native950CombatDataRows}), and the combat loop rolls 0..maxHit
     * directly. False: the value is a legacy authored old-HP figure and keeps the classic
     * {@code maxHit/10} roll scaled back by ten. The catalogue declares this per source; magnitude
     * never decides a unit.
     */
    public final boolean exactMaxHit;
    /**
     * npccombat (round 6): the creature's maximum hit in <b>life points</b> as the source states it
     * exactly - the RS3 wiki infobox line of a native row ({@link Native950NativeCombatRows}), or a
     * cache max-hit store (param 641/643/965 = life points x10) the catalogue already trusted - or
     * {@code -1} when no source gives it (a legacy authored row on the old-HP roll). Unlike
     * {@link #maxHit} it is not quantised to the engine's 10-life-point unit: a Lumbridge Man is 8.
     */
    private final int maxHitLifePoints;

    Native950NpcCombatProfile(int npcId, int size, int combatLevel, int hp,
            int attackLevel, int defenceLevel, int maxHit, int attackSpeed,
            int deathTicks, int respawnTicks, int attackAnim, int blockAnim, int deathAnim,
            int meleeAttackBonus, int meleeDefenceBonus) {
        this(npcId,size,combatLevel,hp,attackLevel,defenceLevel,maxHit,attackSpeed,deathTicks,respawnTicks,
                attackAnim,blockAnim,deathAnim,meleeAttackBonus,meleeDefenceBonus,"creature",false,false,false,0);
    }
    Native950NpcCombatProfile(int npcId, int size, int combatLevel, int hp,
            int attackLevel, int defenceLevel, int maxHit, int attackSpeed, int deathTicks, int respawnTicks,
            int attackAnim, int blockAnim, int deathAnim, int meleeAttackBonus, int meleeDefenceBonus,
            String name, boolean cacheAttackSpeed, boolean cacheAttackBonus, boolean cacheDefenceBonus,
            int deathAnimationTicks) {
        this(npcId,size,combatLevel,hp,attackLevel,defenceLevel,maxHit,attackSpeed,deathTicks,respawnTicks,
                attackAnim,blockAnim,deathAnim,meleeAttackBonus,meleeDefenceBonus,name,cacheAttackSpeed,
                cacheAttackBonus,cacheDefenceBonus,deathAnimationTicks,meleeDefenceBonus*10,0,0,-1,null);
    }
    Native950NpcCombatProfile(int npcId, int size, int combatLevel, int hp,
            int attackLevel, int defenceLevel, int maxHit, int attackSpeed, int deathTicks, int respawnTicks,
            int attackAnim, int blockAnim, int deathAnim, int meleeAttackBonus, int meleeDefenceBonus,
            String name, boolean cacheAttackSpeed, boolean cacheAttackBonus, boolean cacheDefenceBonus,
            int deathAnimationTicks, int cacheArmour, int cacheAccuracy, int combatClass, int weaknessType,
            int[] affinities) {
        this(npcId,size,combatLevel,hp,attackLevel,defenceLevel,maxHit,attackSpeed,deathTicks,respawnTicks,
                attackAnim,blockAnim,deathAnim,meleeAttackBonus,meleeDefenceBonus,name,cacheAttackSpeed,
                cacheAttackBonus,cacheDefenceBonus,deathAnimationTicks,cacheArmour,cacheAccuracy,
                combatClass,weaknessType,affinities,Native950CombatStyles.MELEE,1,false);
    }
    Native950NpcCombatProfile(int npcId, int size, int combatLevel, int hp,
            int attackLevel, int defenceLevel, int maxHit, int attackSpeed, int deathTicks, int respawnTicks,
            int attackAnim, int blockAnim, int deathAnim, int meleeAttackBonus, int meleeDefenceBonus,
            String name, boolean cacheAttackSpeed, boolean cacheAttackBonus, boolean cacheDefenceBonus,
            int deathAnimationTicks, int cacheArmour, int cacheAccuracy, int combatClass, int weaknessType,
            int[] affinities, int attackStyle, int attackRange, boolean aggressive) {
        this(npcId,size,combatLevel,hp,attackLevel,defenceLevel,maxHit,attackSpeed,deathTicks,respawnTicks,
                attackAnim,blockAnim,deathAnim,meleeAttackBonus,meleeDefenceBonus,name,cacheAttackSpeed,
                cacheAttackBonus,cacheDefenceBonus,deathAnimationTicks,cacheArmour,cacheAccuracy,
                combatClass,weaknessType,affinities,attackStyle,attackRange,aggressive,false);
    }
    Native950NpcCombatProfile(int npcId, int size, int combatLevel, int hp,
            int attackLevel, int defenceLevel, int maxHit, int attackSpeed, int deathTicks, int respawnTicks,
            int attackAnim, int blockAnim, int deathAnim, int meleeAttackBonus, int meleeDefenceBonus,
            String name, boolean cacheAttackSpeed, boolean cacheAttackBonus, boolean cacheDefenceBonus,
            int deathAnimationTicks, int cacheArmour, int cacheAccuracy, int combatClass, int weaknessType,
            int[] affinities, int attackStyle, int attackRange, boolean aggressive, boolean exactMaxHit) {
        this(npcId,size,combatLevel,hp,attackLevel,defenceLevel,maxHit,attackSpeed,deathTicks,respawnTicks,
                attackAnim,blockAnim,deathAnim,meleeAttackBonus,meleeDefenceBonus,name,cacheAttackSpeed,
                cacheAttackBonus,cacheDefenceBonus,deathAnimationTicks,cacheArmour,cacheAccuracy,
                combatClass,weaknessType,affinities,attackStyle,attackRange,aggressive,exactMaxHit,attackStyle,0);
    }
    Native950NpcCombatProfile(int npcId, int size, int combatLevel, int hp,
            int attackLevel, int defenceLevel, int maxHit, int attackSpeed, int deathTicks, int respawnTicks,
            int attackAnim, int blockAnim, int deathAnim, int meleeAttackBonus, int meleeDefenceBonus,
            String name, boolean cacheAttackSpeed, boolean cacheAttackBonus, boolean cacheDefenceBonus,
            int deathAnimationTicks, int cacheArmour, int cacheAccuracy, int combatClass, int weaknessType,
            int[] affinities, int attackStyle, int attackRange, boolean aggressive, boolean exactMaxHit,
            int damageType, int maxHitParam) {
        this(npcId,size,combatLevel,hp,attackLevel,defenceLevel,maxHit,attackSpeed,deathTicks,respawnTicks,
                attackAnim,blockAnim,deathAnim,meleeAttackBonus,meleeDefenceBonus,name,cacheAttackSpeed,
                cacheAttackBonus,cacheDefenceBonus,deathAnimationTicks,cacheArmour,cacheAccuracy,
                combatClass,weaknessType,affinities,attackStyle,attackRange,aggressive,exactMaxHit,damageType,maxHitParam,-1);
    }
    Native950NpcCombatProfile(int npcId, int size, int combatLevel, int hp,
            int attackLevel, int defenceLevel, int maxHit, int attackSpeed, int deathTicks, int respawnTicks,
            int attackAnim, int blockAnim, int deathAnim, int meleeAttackBonus, int meleeDefenceBonus,
            String name, boolean cacheAttackSpeed, boolean cacheAttackBonus, boolean cacheDefenceBonus,
            int deathAnimationTicks, int cacheArmour, int cacheAccuracy, int combatClass, int weaknessType,
            int[] affinities, int attackStyle, int attackRange, boolean aggressive, boolean exactMaxHit,
            int damageType, int maxHitParam, int maxHitLifePoints) {
        if(attackStyle<0||attackStyle>3||attackRange<1||attackRange>16||damageType<0||damageType>3
                ||(maxHitParam!=0&&maxHitParam!=641&&maxHitParam!=643&&maxHitParam!=965&&maxHitParam!=8881)
                ||maxHitLifePoints<-1||maxHitLifePoints>1000000)
            throw new IllegalArgumentException("Invalid basic NPC attack style, range, damage type or max-hit store");
        this.maxHitLifePoints=maxHitLifePoints;
        this.attackStyle=attackStyle;this.attackRange=attackRange;this.aggressive=aggressive;this.exactMaxHit=exactMaxHit;
        this.damageType=damageType;this.maxHitParam=maxHitParam;
        this.name=name;this.cacheAttackSpeed=cacheAttackSpeed;this.cacheAttackBonus=cacheAttackBonus;
        this.cacheDefenceBonus=cacheDefenceBonus;this.deathAnimationTicks=deathAnimationTicks;
        this.npcId=npcId; this.size=size; this.combatLevel=combatLevel; this.hp=hp;
        this.attackLevel=attackLevel; this.defenceLevel=defenceLevel; this.maxHit=maxHit;
        this.attackSpeed=attackSpeed; this.deathTicks=deathTicks; this.respawnTicks=respawnTicks;
        this.attackAnim=attackAnim; this.blockAnim=blockAnim; this.deathAnim=deathAnim;
        this.meleeAttackBonus=meleeAttackBonus; this.meleeDefenceBonus=meleeDefenceBonus;
        this.cacheArmour=Math.max(0,cacheArmour); this.cacheAccuracy=Math.max(0,cacheAccuracy);
        this.combatClass=combatClass; this.weaknessType=weaknessType;
        this.affinities=affinities==null?new int[]{-1,-1,-1,-1}:affinities.clone();
    }
    /** Affinity slots 2849..2852; -1 means the cache omits the value and the wiki default applies. */
    public int[] affinities() { return affinities.clone(); }
    /**
     * npccombat (round 6): the maximum hit in life points (wiki LP, -1 when unknown). The round-6
     * LP-resolution roll (stream {@code combatmath}) reads this; {@link #maxHit} stays the engine
     * figure the current roll uses. See the field comment for the sources.
     */
    public int maxHitLifePoints() { return maxHitLifePoints; }
    /**
     * The optional per-row attack projectile graphic (#10): the id {@link Native950Projectiles}
     * verifies for this creature, or 0 when nothing does and the hit lands with no projectile.
     * It is a lookup rather than a constructor field on purpose - adding a creature is a row in
     * {@code resources/native950/projectiles-950.tsv}, not a change to every profile caller.
     */
    public int attackProjectile() { return Native950Projectiles.graphicFor(npcId); }
    /**
     * The sequence this creature plays on its swing. The optional per-row attack animation
     * {@link Native950NpcAttackAnimations} verifies for this creature - the one the 950 cache
     * publishes through the creature's own weapon struct - and otherwise the inherited 910-era
     * authored {@link #attackAnim}, which is {@code -1} for most creatures. A lookup rather than a
     * constructor field for the same reason as {@link #attackProjectile()}: adding a creature is a
     * row in {@code resources/native950/npcanim-attacks-950.tsv}, not a change to every caller.
     */
    public int attackAnimation() {
        int published = Native950NpcAttackAnimations.attackFor(npcId);
        return published >= 0 ? published : attackAnim >= 0 ? attackAnim : weapon952(2914);
    }
    /** The sequence this creature plays when it is hit; same precedence as {@link #attackAnimation()}. */
    public int blockAnimation() {
        int published = Native950NpcAttackAnimations.blockFor(npcId);
        return published >= 0 ? published : blockAnim >= 0 ? blockAnim : weapon952(2917);
    }
    /** 952: a creature with no shipped row still names its weapon struct in parameter 2816; that struct's 2914 / 2917 are its swing and block. */
    private int weapon952(int parameter) {
        if (!com.rs.network.protocol.modern950.Root952.active()) return -1;
        try {
            com.rs.cache.loaders.NPCDefinitions n = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(npcId);
            Object struct = n == null || n.clientScriptData == null ? null : n.clientScriptData.get(Integer.valueOf(2816));
            if (!(struct instanceof Integer)) return -1;
            com.rs.cache.loaders.rs3.RS3GeneralRequirementMap map = com.rs.cache.loaders.rs3.RS3GeneralRequirementMap.getMap(((Integer) struct).intValue());
            Object v = map == null || map.getValues() == null ? null : map.getValues().get(Long.valueOf(parameter));
            return v instanceof Integer && ((Integer) v).intValue() > 0 ? ((Integer) v).intValue() : -1;
        } catch (RuntimeException absent) { return -1; }
    }
}
