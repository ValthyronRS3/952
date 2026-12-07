package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import com.rs.utils.data.parsers.npcs.pojos.NPCStats;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;

/** NPC-independent basic attack profiles: current cache metadata plus concrete server stats. */
public final class Native950NpcCombatCatalog {
    private Native950NpcCombatCatalog() { }

    public static boolean supports(int npcId) {
        return Cache.STORE!=null && inspectRunningCache(npcId).profile!=null;
    }
    public static Native950NpcCombatProfile fromRunningCache(int npcId) {
        return inspectRunningCache(npcId).profile;
    }
    /** Missing content is a per-creature refusal, never a reason to remove a visual spawn. */
    public static Resolution inspectRunningCache(int npcId) {
        if(Cache.STORE==null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("Native950 NPC combat requires the paired read-only cache");
        if(npcId<0 || npcId>0x7fffff) return refused("invalid NPC id");
        if(npcId==Native950TutorialCombat.RAT) return new Resolution(Native950TutorialCombat.profile(),null);
        // npccombat (round 6): identity. The 910 comparison speaks for ids the 910 data described;
        // an id a pinned wiki overlay table places is a verified 950 identity on that table's own
        // cache-name pin (Native950PlacedIdentities). Such an id may only fight with a native row:
        // any data/npcs/*.json row keyed by it describes whatever the 910 cache called that number.
        boolean legacySafe=Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC,npcId);
        // A pinned native combat row is its own 950 identity: the row's pin is the cache definition,
        // and its numbers replace any 910 json. Goblin Village raider bosses are spawned, not placed.
        Native950NativeCombatRows.Row nativeRow=Native950NativeCombatRows.row(npcId);
        if(!legacySafe && !Native950PlacedIdentities.tablePlaced(npcId) && nativeRow==null)
            return refused("unverified legacy NPC identity");
        // The preflight throws on a drifted native row; at run time the creature is refused instead,
        // so a moved definition costs its fight, never the region population it is placed with.
        if(nativeRow!=null && !Native950NativeCombatRows.verified())
            return refused("native combat row no longer matches the 950 cache");
        // A row authored in wiki life-point units (the #11 defect) is normalised to engine units;
        // its definition/param bindings are verified against the live cache before it is used.
        if(Native950CombatDataRows.isDeclared(npcId)) Native950CombatDataRows.verifyCacheBindings();
        // combat2: the same contract for the per-row wiki corrections - the pins are re-hashed once
        // per cache before the first corrected row is used.
        if(Native950CombatRowCorrections.row(npcId)!=null) Native950CombatRowCorrections.verifyCacheBindings();
        // projectiles (#10): the same contract for a creature that ships an attack projectile -
        // the creature definition and the named item that publishes the graphic are re-hashed once
        // per cache before the first shot, so a moved id loses the row instead of drawing a guess.
        if(Native950Projectiles.row(npcId)!=null) Native950Projectiles.verifyCacheBindings();
        // npcanim (round 4): the same contract for a creature whose attack/block animation the cache
        // publishes through its own weapon struct - the creature, the struct, both sequences and the
        // wiki's named carrier item are re-hashed once per cache before the first swing.
        if(Native950NpcAttackAnimations.row(npcId)!=null) Native950NpcAttackAnimations.verifyCacheBindings();
        // npcanim2 (round 5): the same contract for a creature whose weapon the cache publishes only
        // through the MODEL it is drawn holding - the creature, the carrier item, the struct and both
        // sequences are re-hashed, and the sequences re-checked against the creature's BAS, once per
        // cache before the first swing.
        if(Native950NpcDrawnWeapons.row(npcId)!=null) Native950NpcDrawnWeapons.verifyCacheBindings();
        byte[] raw=Cache.STORE.getIndexes()[18].getFile(npcId>>>7,npcId&127);
        // npcanim (round 4): a PLACED creature the inherited data/npcs/*.json has no row for stands
        // inert; where this stream authors a wiki-cited, cache-checked row it fills the hole here.
        // The table never overrides an inherited row - it only supplies a missing one.
        NPCCombatDefinition inheritedCombat=legacySafe?NPCCombatDefinitionsDataParser.getDefinitions().get(npcId):null;
        NPCStats inheritedStats=legacySafe?NPCStatsDataParser.getDefinitions().get(npcId):null;
        NPCCombatDefinition combat=nativeRow!=null?nativeRow.combat(inheritedCombat!=null?inheritedCombat:Native950KingBlackDragon.presentation(npcId)):Native950PlacedCombatRows.combat(npcId,inheritedCombat);
        // Snake 128/1479/4343 have no inherited clips. Desert snake 1874 and bush snakes 2489/2490
        // already fight, with attack/block/death left at -1. The three sequences are skeleton 340.
        combat=Native950NativeCombatRows.snakeClips(npcId,combat);
        Resolution result=resolve(npcId,raw,true,
                combat,
                nativeRow!=null?nativeRow.stats():Native950PlacedCombatRows.stats(npcId,inheritedStats),
                Native950NpcCombatAnimations::durationCycles,
                (definition,sequence)->Native950NpcCombatAnimations.compatibleWithRender(definition.renderEmote,sequence),
                nativeRow);
        if(result.profile==null && !legacySafe && "missing authored combat row".equals(result.reason))
            return refused("placed 950 identity has no native combat row");
        return result.profile==null?result:new Resolution(Native950WarriorsGuild.combatProfile(result.profile),null);
    }

    /** Pure resolution: no NPC-ID branches, mutable loader defaults or invented health/levels. */
    static Resolution resolve(int npcId,byte[] raw,boolean identitySafe,NPCCombatDefinition combat,
            NPCStats stats,IntUnaryOperator sequenceCycles) {
        return resolve(npcId,raw,identitySafe,combat,stats,sequenceCycles,(definition,sequence)->true);
    }
    static Resolution resolve(int npcId,byte[] raw,boolean identitySafe,NPCCombatDefinition combat,
            NPCStats stats,IntUnaryOperator sequenceCycles,
            java.util.function.BiPredicate<NPCDefinitions,Integer> compatible) {
        return resolve(npcId,raw,identitySafe,combat,stats,sequenceCycles,compatible,null);
    }
    /**
     * npccombat (round 6): {@code nativeRow}, when present, is the creature's authoritative wiki
     * row (Native950NativeCombatRows). {@code combat}/{@code stats} must then be the ones it built;
     * its damage type, life points, Defence level, aggression and maximum hit replace the combat2,
     * training and max-hit-store branches below, and the profile publishes its exact life-point
     * maximum. Every definition and cache-parameter check still runs exactly as for any row.
     */
    static Resolution resolve(int npcId,byte[] raw,boolean identitySafe,NPCCombatDefinition combat,
            NPCStats stats,IntUnaryOperator sequenceCycles,
            java.util.function.BiPredicate<NPCDefinitions,Integer> compatible,
            Native950NativeCombatRows.Row nativeRow) {
        if(!identitySafe) return refused("unverified legacy NPC identity");
        if(raw==null) return refused("missing NPC definition");
        final NPCDefinitions definition;
        try {definition=NPCDefinitions.decodeStrict947(npcId,raw,null);}
        catch(RuntimeException invalid){return refused("undecodable NPC definition");}
        if(!hasAttack(definition)) return refused("no Attack option");
        if(definition.transformTo!=null) return refused("transformed NPC requires a resolved combat form");
        if(definition.size<1 || definition.size>Native950MeleeReach.MAX_SIZE || definition.combatLevel<0
                || definition.name==null || definition.name.trim().isEmpty() || "null".equalsIgnoreCase(definition.name))
            return refused("invalid NPC combat metadata");
        if(combat==null) return refused("missing authored combat row");
        if(stats==null) return refused("missing authored stat row");
        // Stream combat2: per-row RS3 wiki corrections, applied only while the live definition still
        // reports the armour rating and combat level that corroborated the wiki row. Read before the
        // style-dependent fields below because a corrected style changes both of them.
        // npccombat: a native row supersedes the combat2 correction for every field it carries.
        Native950CombatRowCorrections.Row fix=nativeRow!=null?null:
                Native950CombatRowCorrections.match(npcId,parameter(definition,2865),definition.combatLevel);
        int style=fix!=null&&fix.style>=0?fix.style
                :"MELEE".equalsIgnoreCase(combat.attackStyle)?Native950CombatStyles.MELEE
                :"RANGE".equalsIgnoreCase(combat.attackStyle)?Native950CombatStyles.RANGED
                :"MAGE".equalsIgnoreCase(combat.attackStyle)?Native950CombatStyles.MAGIC:-1;
        if(style<0)return refused("special attack style requires an encounter script");
        Integer combatClass=parameter(definition,26);
        Native950CombatDataRows.Row declared=Native950CombatDataRows.row(npcId);
        // Stream combat2, round 2: the combat-triangle DAMAGE TYPE, split off from the reach. The
        // style above still selects the reach (1 tile melee, 7 otherwise) and is never promoted,
        // because nothing on this revision publishes a per-creature reach; the damage type decides
        // the hit look, the protection prayer, the level the creature attacks with and which of the
        // three cache max-hit stores its maximum comes from. A correction needs the wiki AND the
        // cache's own combat class (param 26) to agree, and never applies over a declared row. The
        // table only ever carries a ranged or magic damage type, so this can move a melee-reach row
        // to ranged/magic damage or retype one ranged/magic row as the other; either way the reach
        // is whatever the authored style already gave it.
        int damageType=nativeRow!=null?nativeRow.damage:declared==null&&fix!=null&&fix.damageType>=0
                &&combatClass!=null&&combatClass.intValue()==fix.combatClass?fix.damageType:style;
        int attackLevel=levelFor(stats,damageType);
        // A promotion must never cost a creature its combat row: where the promoted type's authored
        // level is absent the creature keeps its authored style for every purpose.
        if(attackLevel<=0&&damageType!=style){damageType=style;attackLevel=levelFor(stats,style);}
        if(!positive(combat.getHitpoints(),100000000) || !positive(attackLevel,10000)
                || !positive(stats.getDefenceLevel(),10000) || combat.getMaxHit()<0 || combat.getMaxHit()>10000000
                || !positive(combat.getDeathDelay(),1000) || !positive(combat.getRespawnDelay(),100000))
            return refused("invalid authored combat stats");
        Integer speed=parameter(definition,14),accuracy=parameter(definition,29),armour=parameter(definition,2865);
        // Present but malformed values must not silently select the fallback.
        if(invalidParameter(definition,14,speed) || invalidParameter(definition,29,accuracy)
                || invalidParameter(definition,2865,armour)) return refused("invalid cache combat parameter");
        int attackSpeed=speed==null?combat.getAttackDelay():speed;
        if(!positive(attackSpeed,100) || (accuracy!=null && (accuracy<0 || accuracy>10000000))
                || (armour!=null && (armour<0 || armour>10000000))) return refused("invalid cache combat parameter");
        if(combat.getAttackAnim() < -1 || combat.getDefenceAnim() < -1 || combat.getDeathAnim() < -1)
            return refused("invalid authored animation id");
        int attackCycles=cycles(sequenceCycles,combat.getAttackAnim());
        // An explicit absent animation does not make otherwise complete combat stats unusable.
        // A positive changed binding is different: do not emit an unrelated sequence.
        if(combat.getAttackAnim()>=0 && attackCycles<1) return refused("unverified attack animation binding");
        int blockCycles=cycles(sequenceCycles,combat.getDefenceAnim());
        int deathCycles=cycles(sequenceCycles,combat.getDeathAnim());
        int attack=compatible.test(definition,combat.getAttackAnim())?combat.getAttackAnim():-1,
                block=blockCycles>0&&compatible.test(definition,combat.getDefenceAnim())?combat.getDefenceAnim():-1,
                death=deathCycles>0&&compatible.test(definition,combat.getDeathAnim())?combat.getDeathAnim():-1;
        // Long final-pose holds (e.g. human836) are not a hundred-second corpse lifetime.
        // Ordinary animations get their actual duration, bounded to ten display ticks.
        int deathAnimationTicks=death>=0&&deathCycles>0?(int)Math.min(10,((long)deathCycles+29)/30):0;
        // Retail hit chance needs the unrounded armour rating, the creature's combat class and its
        // affinity slots; 2849..2852 are role ordered (weakness, weak class, neutral, strong class).
        Integer weakness=parameter(definition,2848);
        int[] affinities=new int[4];
        for(int slot=0;slot<4;slot++) {
            Integer value=parameter(definition,2849+slot);
            if(invalidParameter(definition,2849+slot,value)||(value!=null&&(value<0||value>100000)))
                return refused("invalid cache affinity parameter");
            affinities[slot]=value==null?-1:value;
        }
        if(invalidParameter(definition,26,combatClass)||invalidParameter(definition,2848,weakness))
            return refused("invalid cache combat parameter");
        // The cache stores no life points or Defence level; where the wiki documents them for a
        // training-guide creature (matched by its armour rating) they replace the authored numbers,
        // so combat experience (life points / 20) and hit chance are the retail values.
        Native950MeleeTrainingNpcs.Row wiki=nativeRow!=null?null:Native950MeleeTrainingNpcs.match(npcId,armour);
        int hitpoints=wiki!=null?wiki.engineHitpoints()
                :fix!=null&&fix.lifePoints>0?fix.engineHitpoints():combat.getHitpoints();
        int defenceLevel=wiki!=null?wiki.defence:stats.getDefenceLevel();
        // #11 max-hit units, decided by SOURCE and declared on the profile (exactMaxHit):
        //  1. a row declared in Native950CombatDataRows was authored in displayed life points; its
        //     engine max hit comes from the cache's own max-hit store (param 641/643/965 = LP x10)
        //     and the authored figure must still agree, so the table and the JSON cannot drift;
        //  2. an undeclared RANGE/MAGE row takes its style's cache param when the definition carries
        //     a USABLE one (the audit found the authored figures wrong for 87% of these rows while
        //     the cache param equals the wiki max hit for 97%) - see
        //     reports/top50-combatdata-2026-09-20.md. A param below 100 is less than one engine HP
        //     (the wire carries engine HP x10), so taking it would silently disarm the creature -
        //     it is treated exactly like an absent param and the authored figure is kept;
        //  3. every other row - all legacy melee rows and the Restless Ghost warlock adapter - keeps
        //     combat.getMaxHit() in engine units with the classic old-HP roll, unchanged.
        // The store belongs to the DAMAGE TYPE, not the reach: a creature the wiki and the cache
        // both type ranged takes its maximum from the cache's ranged store even though it still
        // attacks from one tile.
        int styleParamKey=damageType==Native950CombatStyles.MELEE?641:damageType==Native950CombatStyles.RANGED?643:965;
        Integer styleParam=parameter(definition,styleParamKey);
        if(invalidParameter(definition,styleParamKey,styleParam)||(styleParam!=null&&(styleParam<0||styleParam>10000000)))
            return refused("invalid cache combat parameter");
        Integer meleeParam=damageType==Native950CombatStyles.MELEE?styleParam:parameter(definition,641);
        if(invalidParameter(definition,641,meleeParam)||(meleeParam!=null&&(meleeParam<0||meleeParam>10000000)))
            return refused("invalid cache combat parameter");
        // npccombat (round 6): every branch also publishes the maximum in LIFE POINTS where a source
        // gives it exactly (maxHitLifePoints, -1 when unknown), for the LP-resolution roll.
        int maxHit;boolean exactMaxHit;int maxHitParam=0;int maxHitLifePoints=-1;
        if(nativeRow!=null) {
            // npccombat: the native row's maximum. Its store was re-checked against this cache
            // (store/10 == maxHitLp) by Native950NativeCombatRows.verifyCacheBindings, and a row
            // whose store this definition does not carry cannot have reached here.
            if(styleParam==null||styleParam/10!=nativeRow.maxHitLifePoints||nativeRow.maxStore!=styleParamKey)
                return refused("native combat row disagrees with the cache max-hit store");
            maxHit=nativeRow.engineMaxHit();exactMaxHit=true;maxHitParam=styleParamKey;
            maxHitLifePoints=nativeRow.maxHitLifePoints;
        } else if(declared!=null) {
            if(declared.style!=style||combat.getMaxHit()!=declared.authoredLifePoints
                    ||(declared.fromCache()&&(styleParam==null||styleParam!=declared.paramValue)))
                return refused("declared life-point row disagrees with the authored row or cache");
            maxHit=declared.engineMaxHit();exactMaxHit=true;
            maxHitLifePoints=declared.fromCache()?declared.paramValue/10:declared.authoredLifePoints;
        } else if(placedRowInUse(npcId,combat)&&meleeParam!=null
                &&meleeParam==Native950PlacedCombatRows.row(npcId).param641) {
            // npcanim: a row this stream supplied is authored in DISPLAYED life points, like a
            // declared Native950CombatDataRows row, so its engine maximum comes from the cache's
            // own melee store (param 641 = life points x10) rather than from the wiki text.
            maxHit=meleeParam/100;exactMaxHit=true;maxHitParam=641;maxHitLifePoints=meleeParam/10;
        } else if(damageType!=Native950CombatStyles.MELEE&&styleParam!=null&&styleParam>=100) {
            maxHit=styleParam/100;exactMaxHit=true;maxHitParam=styleParamKey;maxHitLifePoints=styleParam/10;
        } else if(fix!=null&&fix.param641>0&&meleeParam!=null&&meleeParam==fix.param641) {
            // combat2: a row whose cache melee max-hit store and wiki melee figure agree (Part 2 of
            // the report). Never a blanket divide: the row is listed one by one with its wiki page.
            // It is also the fallback for a promoted creature the cache gives no typed store, so a
            // damage-type promotion can never lose a corroborated maximum (e.g. Nechryael 1613).
            maxHit=fix.engineMaxHit();exactMaxHit=true;maxHitParam=641;maxHitLifePoints=fix.meleeMaxHit;
        } else {
            maxHit=combat.getMaxHit();exactMaxHit=false;
        }
        Native950NpcCombatProfile profile=new Native950NpcCombatProfile(npcId,definition.size,definition.combatLevel,
                hitpoints,attackLevel,defenceLevel,maxHit,
                attackSpeed,combat.getDeathDelay(),combat.getRespawnDelay(),attack,block,death,
                accuracy==null?0:(int)Math.round(accuracy/Rs2ValthyronCacheBonuses.NPC_ACCURACY_RATING_DIVISOR),
                armour==null?0:(int)Math.round(armour/Rs2ValthyronCacheBonuses.NPC_ARMOUR_RATING_DIVISOR),
                definition.name,speed!=null,accuracy!=null,armour!=null,deathAnimationTicks,
                armour==null?0:armour,accuracy==null?0:accuracy,
                combatClass==null?0:combatClass,weakness==null?-1:weakness,affinities,
                style,style==Native950CombatStyles.MELEE?1:7,
                fix!=null&&fix.aggressive!=null?fix.aggressive.booleanValue()
                        :combat.getAggressivenessType()==com.rs.game.npc.combat.NPCCombatDefinitionConstants.AGRESSIVE,
                exactMaxHit,damageType,maxHitParam,maxHitLifePoints);
        // Seven tiles is the authored engine's ordinary RANGE/MAGE reach (NPCCombat); a corrected
        // damage type never moves it, because no source on this revision publishes a real reach.
        // Projectile/GFX ids are deliberately not emitted until separately cache/protocol verified.
        return new Resolution(profile,null);
    }
    /** Compatibility seam for existing entity-state tests. Pure conversion grants no runtime admission. */
    static Native950NpcCombatProfile fromDefinitions(int id,byte[] raw,NPCCombatDefinition combat,
            NPCStats stats,IntPredicate animationVerified) {
        Resolution result=resolve(id,raw,true,combat,stats,
                sequence->animationVerified!=null && animationVerified.test(sequence)?30:-1);
        if(result.profile==null) throw new IllegalStateException(result.reason+": "+id);
        return result.profile;
    }
    /** The authored level a creature attacks with for a damage type; 0 or less means it has none. */
    private static int levelFor(NPCStats stats,int damageType) {
        return damageType==Native950CombatStyles.RANGED?stats.getRangeLevel()
                :damageType==Native950CombatStyles.MAGIC?stats.getMagicLevel():stats.getAttackLevel();
    }
    /**
     * True when the combat definition in hand is the one {@link Native950PlacedCombatRows} supplied
     * for this creature, rather than an inherited row. Both figures are compared so that an
     * inherited row that happened to share the id can never take the supplied row's max-hit path.
     */
    private static boolean placedRowInUse(int npcId,NPCCombatDefinition combat) {
        Native950PlacedCombatRows.Row placed=Native950PlacedCombatRows.row(npcId);
        return placed!=null && combat!=null && combat.getMaxHit()==placed.maxHitLifePoints
                && combat.getHitpoints()==placed.engineHitpoints();
    }
    private static int cycles(IntUnaryOperator resolver,int id) {return id<0 || resolver==null?-1:resolver.applyAsInt(id);}
    private static boolean hasAttack(NPCDefinitions definition) {
        if(definition.menuOptions!=null) for(String option:definition.menuOptions)
            if("Attack".equalsIgnoreCase(option)) return true;
        return false;
    }
    private static Integer parameter(NPCDefinitions definition,int key) {
        Object value=definition.clientScriptData==null?null:definition.clientScriptData.get(key);
        return value instanceof Integer?(Integer)value:null;
    }
    private static boolean invalidParameter(NPCDefinitions definition,int key,Integer value) {
        return definition.clientScriptData!=null && definition.clientScriptData.containsKey(key) && value==null;
    }
    private static boolean positive(int value,int max) {return value>0 && value<=max;}
    private static Resolution refused(String reason) {return new Resolution(null,reason);}
    public static final class Resolution {
        public final Native950NpcCombatProfile profile;
        public final String reason;
        private Resolution(Native950NpcCombatProfile profile,String reason){this.profile=profile;this.reason=reason;}
    }
}
