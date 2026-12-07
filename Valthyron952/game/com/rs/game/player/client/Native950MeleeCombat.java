package com.rs.game.player.client;

import com.rs.Settings;
import com.rs.game.Animation;
import com.rs.game.Entity;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.combat.rs2.Rs2CombatFormula;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import com.rs.utils.Utils;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** One world-thread basic combat loop. No legacy NPC combat, abilities or instance callbacks. */
public final class Native950MeleeCombat {
    private static final int LEASH = 16, APPROACH_TIMEOUT = 25, PLAYER_RESPAWN_TICKS = 6;
    // Wiki "Aggressiveness": most monsters become tolerant after 5-10 minutes near a player.
    // 1000 world ticks is ten minutes at the 0.6s cadence; leaving the map region resets it.
    private static final int TOLERANCE_TICKS = 1000, AGGRO_RESIDENCE_CAP = 2048;
    /** Aggression potion: wiki 17×17 AoE (8-tile radius from the creature) overrides docility and level. */
    private static final int AGGRESSION_POTION_RADIUS = 8;
    private final Thread owner;
    final Access access;
    Rolls rolls; // BOSSES C0: non-final for the rollsForTest seam (FOUNDATION 2.23)
    final Loadouts loadouts;
    final Rewards rewards;
    final Map<NPC,Fighter> fighters = new IdentityHashMap<>();
    final Map<Player,Fighter> targets = new IdentityHashMap<>();
    final Map<Player,Long> nextAttack = new IdentityHashMap<>();
    final Map<Player,Long> nextOffhand = new IdentityHashMap<>();
    private final java.util.Set<Player> pausedOrdinary=java.util.Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
    private final Map<Player,Integer> secondaryApproach=new IdentityHashMap<>();
    private final java.util.List<PlayerImpact> playerImpacts=new ArrayList<>();
    private final java.util.List<NpcImpact> npcImpacts=new ArrayList<>();
    private final Map<Player,Long> deadPlayers = new IdentityHashMap<>();
    /** Characters whose respawn teleport has been issued and whose Death's office opens next tick. */
    private final Map<Player,Long> officeAt = new IdentityHashMap<>();
    // Per-player residence for aggression tolerance: {firstEligibleTick, regionId}. Bounded and
    // session-only; never saved. A player docile in one area again threatens a fresh area.
    private final Map<Player,long[]> aggroResidence = new IdentityHashMap<>();
    private final Map<Integer,String> unavailableDefinitions = new java.util.TreeMap<>();
    /** BOSSES KBD: the King Black Dragon's own swing, pending breaths and poison. */
    private final Native950KingBlackDragon kingBlackDragon = new Native950KingBlackDragon();
    long tick, swings, hits, kills, respawns;

    Native950MeleeCombat(Thread owner) { this(owner, new LiveRolls()); }
    /** Live world access and loadouts with pinned rolls and a caller-supplied reward sink (acceptance programs). */
    Native950MeleeCombat(Thread owner, Rolls rolls, Rewards rewards) { this(owner, new LiveAccess(), rolls, Native950MeleeCombat::loadout, rewards); }
    Native950MeleeCombat(Thread owner, Rolls rolls) { this(owner, new LiveAccess(), rolls, Native950MeleeCombat::loadout, new Rewards() {
        public void hit(Player player,NPC npc,int damage){Native950CombatExperience.awardMelee(player,npc,damage);}
        public void hit(Player player,NPC npc,int damage,Loadout gear){Native950CombatExperience.award(player,npc,damage,gear.profile==null?Native950CombatStyles.MELEE:gear.profile.style);}
        public void kill(Player player,NPC npc,int maxEngineHp,int damage){Native950CombatExperience.awardMeleeKill(player,npc,maxEngineHp,damage);}
        public void kill(Player player,NPC npc,int maxEngineHp,int damage,int style){Native950CombatExperience.awardKill(player,npc,maxEngineHp,damage,style);Native950AchievementNecromancy.killed(player,npc,damage,style);}
        public void death(NPC npc,Player player){if(Native950BossHooks.rewardsDeath(npc,player))return; /* BOSSES C0 H32: a boss kill's rewards chain (FOUNDATION 2.12) */ Native950AchievementRegionalKills.killed(player,npc);Native950RuneMetrics.kill(player);Native950BossRecords.recordKill(player,npc.getId());Native950Loot.createDeathDrops(npc,player);Native950Slayer.onDeath(player,npc);Native950Dungeoneering.onNpcDeath(player,npc);Native950TutorialIsland.onNpcDeath(player,npc);Native950WarriorsGuild.onDeath(player,npc);Native950Clues.onDeath(player,npc);Native950MediumClues.onDeath(player,npc);Native950WitchsPotion.onNpcDeath(player,npc);Native950VampyreSlayer.onNpcDeath(player,npc);Native950QuestHooks.onNpcDeath(player,npc);Native950BossHooks.onNpcDeath(player,npc); /* BOSSES C0 H32 */}
    }); }
    Native950MeleeCombat(Thread owner, Access access, Rolls rolls, Loadouts loadouts) {
        this(owner,access,rolls,loadouts,new Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
    }
    Native950MeleeCombat(Thread owner, Access access, Rolls rolls, Loadouts loadouts, Rewards rewards) {
        this.owner=owner;this.access=access;this.rolls=rolls;this.loadouts=loadouts;this.rewards=rewards;
    }
    public void attach(Player player) {
        owned(); Native950AbyssalParasite.reset(player);player.setNative950Combat(this);
        // Worn tank armour adds life points; Player.getMaxHitpoints reads the same field on login.
        Native950MeleeGear.refreshLifeBonus(player);
        // A disconnect during the visible death stage may checkpoint HP0. Resume the safe
        // return on this world; never call the legacy death/instance machinery on login.
        if (player.isDead()) deadPlayers.put(player,tick+1);
    }
    public void detach(Player player) {
        Native950AbyssalParasite.reset(player);
        owned();stop(player);kingBlackDragon.forget(player);deadPlayers.remove(player);officeAt.remove(player);nextAttack.remove(player);nextOffhand.remove(player);aggroResidence.remove(player);player.setNative950Combat(null);
    }
    public void register(NPC npc) {
        owned();
        Native950NpcCombatCatalog.Resolution resolution=Native950NpcCombatCatalog.inspectRunningCache(npc.getId());
        Native950NpcCombatProfile profile=resolution.profile;
        if(profile==null) {
            // Region placement runs at startup, before the first admission loads data/npcs/*.json.
            // A miss then is "the table is not loaded yet", and Native950World.admitCombatAfterTables
            // registers the creature once the rows exist. Logging it would name every authored
            // creature, including the stone-circle dark wizards, as permanently unfightable.
            boolean tablesUnloaded=!com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.loaded()
                    &&("missing authored combat row".equals(resolution.reason)
                    ||"missing authored stat row".equals(resolution.reason));
            if(!tablesUnloaded && !"no Attack option".equals(resolution.reason) && !unavailableDefinitions.containsKey(npc.getId())) {
                unavailableDefinitions.put(npc.getId(),resolution.reason);
                System.out.println("[Valthyron952] NPC combat unavailable id="+npc.getId()+": "+resolution.reason);
            }
            return;
        }
        if(profile!=null) {
            if(!Native950CombatAnimations.verifyCache() || !Native950Hits.verifyCache())
                throw new IllegalStateException("Native melee requires verified 950 display definitions");
            Native950CombatUnits.verifyCacheBindings(); // r6 combatmath: NPC accuracy 29/4/3 and armour 2870 pins
            register(npc,profile);
        }
    }
    void register(NPC npc, Native950NpcCombatProfile profile) { register(npc,profile,false); }
    void register(NPC npc, Native950NpcCombatProfile profile, boolean scriptedHome) {
        owned();
        if(fighters.containsKey(npc)) return;
        // A few legacy rows land on scenery in950. Keep their presentation, but never
        // allow a combat encounter whose eventual respawn would be inside blocked scenery.
        // A metal dragon's 4x4 often covers the lava it is drawn standing on. That pit is its
        // home, not a wall it respawned inside, so the footprint check must not leave it unfightable.
        if(!scriptedHome&&!access.clear(npc,profile.size)&&!standsOnScenery(npc.getId())) return;
        npc.setNative950CombatProfile(profile);
        access.activate(npc);
        fighters.put(npc,new Fighter(npc,profile));
        unavailableDefinitions.remove(Integer.valueOf(npc.getId()));
    }
    // BOSSES C0 (FOUNDATION 3.1): the encounter seam's entry points on the combat owner. C0 behaviour only: the ordinary
    // Fighter is registered (register(npc, profile), a no-op when placement already did it) and the encounter is
    // remembered through Native950BossCombat; no encounter callback runs and ordinary combat is untouched (combat-seam).
    Native950BossFight attachEncounter(NPC npc, Native950NpcCombatProfile profile, Native950BossEncounter encounter, Native950BossBattle battle) {
        owned();
        if (npc == null || encounter == null) throw new IllegalArgumentException("attachEncounter needs an NPC and an encounter");
        if (profile != null) register(npc, profile);
        return Native950BossCombat.attach(this, npc, profile, encounter, battle);
    }
    /** BOSSES C0: forgets the NPC's encounter (it left the world or its battle closed). */
    void detachEncounter(NPC npc) { owned(); Native950BossCombat.detach(npc); }
    /** BOSSES C0: the boss facade of an attached NPC, or null. */
    Native950BossFight fight(NPC npc) { owned(); return Native950BossCombat.fight(npc); }
    /** BOSSES C0 test seam (FOUNDATION 2.23): pins this owner's rolls; null restores the live rolls. */
    void rollsForTest(Rolls pinned) { owned(); rolls = pinned == null ? new LiveRolls() : pinned; }
    public boolean supports(NPC npc) { owned();return fighters.containsKey(npc); }
    /** The creature this player is attacking, or null. Read by Necromancy conjures. */
    public NPC engagedTarget(Player player) {
        owned();Fighter fighter=targets.get(player);
        if(fighter!=null&&Native950DefensiveAbilities.ceasing(player)&&!fighter.npc.isDead()&&!fighter.npc.hasFinished())return fighter.npc;
        if(fighter!=null&&fighter.fight!=null)return Native950BossCombat.attacking(fighter.fight,player)?fighter.npc:null;
        return fighter==null||!ordinaryAttacking(fighter,player)||fighter.npc.isDead()||fighter.npc.hasFinished()?null:fighter.npc;
    }
    /** The selected victim survives the hit that kills it until reward/death bookkeeping runs. */
    NPC selectedTarget(Player player){owned();Fighter fighter=targets.get(player);return fighter==null?null:fighter.npc;}
    /** A Necromancy conjure's strike. It takes the owner's Necromancy ledger like any other
     * Necromancy damage: the wiki names weapon poison, the dwarf multicannon, the Oldak coil and
     * the kinetic cyclone as the damage that does NOT contribute (Necromancy training,
     * Miscellaneous), and conjured spirits are not among them. */
    public int conjureStrike(Player owner,NPC target,int engineDamage) { return conjureStrike(owner,target,engineDamage,null); }
    /** Command provenance is captured at the genuine conjure effect, never inferred from equipment or selection. */
    int conjureStrike(Player owner,NPC target,int engineDamage,String command) {
        owned();
        Fighter fighter=target==null?null:fighters.get(target);
        if(fighter!=null&&fighter.fight!=null){int first=target.getNextHits().size();int personalDamage=Native950BossCombat.conjureStrike(this,fighter,owner,engineDamage,command);markHits(target,first,Native950BossHitDisplay.Kind.CONJURE,false);return personalDamage;}
        if(fighter==null||owner==null||owner.isDead()||owner.hasFinished()||!owner.isActive()||!access.player(owner)||!access.npc(target)
                ||owner.getPlane()!=target.getPlane()||!owner.getControlerManager().canHit(target)||!ordinaryAdmission(fighter,owner)
                ||engineDamage<=0||target.isDead()||target.hasFinished())return 0;
        int first=target.getNextHits().size();
        Native950PrayerHit personal=new Native950PrayerHit(false);personal.conjureHaunt();
        int actual=damage(owner,target,engineDamage,Hit.HitLook.MAGIC_DAMAGE,false,personal);
        markHits(target,first,Native950BossHitDisplay.Kind.CONJURE,false);
        if(actual>0)fighter.credit(owner,Native950CombatStyles.NECROMANCY,actual);
        if(fighter.target==null){fighter.target=owner;target.setNative950CombatEngaged(true);}fighter.retaliating=true;
        Native950NecromancyAbilityExpansion.onDamage(owner,target,actual,this);
        if(target.isDead())npcDied(fighter,targets.get(owner)==fighter?owner:null);
        return personal.personalDamage();
    }
    long currentTick(){owned();return tick;}
    double familiarRoll(){owned();return rolls.unit();}
    /** An owned companion may assist only this owner's live, admitted encounter (including retaliation). */
    NPC familiarTarget(Player player,NPC familiar) {
        owned();Fighter fighter=targets.get(player);
        if(!familiarReady(player,familiar,fighter)||!available(player,fighter.npc)||!Native950Familiars.allowed(player))return null;
        // Controller callbacks may move/remove either actor, replace ownership or retire the encounter.
        return familiarReady(player,familiar,fighter)?fighter.npc:null;
    }
    private boolean familiarReady(Player player,NPC familiar,Fighter fighter){
        if(fighter!=null&&fighter.fight!=null)return Native950BossCombat.familiarReady(this,fighter,player,familiar);
        return player!=null&&!Native950DefensiveAbilities.ceasing(player)&&familiar!=null&&fighter!=null&&targets.get(player)==fighter&&fighter.target==player
                &&(fighter.attacking||fighter.retaliating)&&player.getNative950Combat()==this
                &&Native950Familiars.owner(familiar)==player&&Native950Familiars.activeNpc(player)==familiar
                &&!familiar.isDead()&&!familiar.hasFinished()&&!familiar.isStunned()&&World.containsNPC(familiar)
                &&player.getRealChannel()!=null&&player.getRealChannel().isActive()&&access.player(player)&&access.npc(fighter.npc)
                &&player.isActive()&&!player.hasFinished()&&!player.isDead()&&!player.isLocked()&&!player.isNative950ForceMovementActive()
                &&!fighter.npc.hasFinished()&&!fighter.npc.isDead()&&!fighter.npc.isCantInteract()&&!fighter.returning&&fighter.respawnAt==0
                &&!player.hasTeleported()&&player.getNextWorldTile()==null&&familiar.getNextWorldTile()==null
                &&fighter.npc.getNextWorldTile()==null&&familiar.getPlane()==player.getPlane()&&fighter.npc.getPlane()==player.getPlane()
                &&distance(familiar,player)<=12&&distanceToFootprint(player,fighter.npc,fighter.profile.size)<=LEASH
                &&distance(fighter.npc,fighter.home)<=LEASH&&Native950Slayer.attackRefusal(player,fighter.npc)==null
                &&Native950Dungeoneering.attackRefusal(player,fighter.npc)==null
                &&Native950QuestHooks.attackRefusal(player,fighter.npc)==null // QUESTS100
                &&Native950BossHooks.attackRefusal(player,fighter.npc)==null; // BOSSES C0 H33 (familiars)
    }
    /** Commits an already admitted helper attack without invoking controller callbacks after scroll payment. */
    int familiarStrike(Player player,NPC familiar,NPC target,int requested,int style) {
        owned();Fighter fighter=fighters.get(target);
        if(fighter!=null&&fighter.fight!=null)return Native950BossCombat.familiarStrike(this,fighter,player,familiar,requested,style);
        if(style<0||style>2||requested<0||!familiarReady(player,familiar,fighter)
                ||!Native950FamiliarCombat.reach(familiar,target,style))return 0;
        if(fighter==null||!Native950WarriorsGuild.allowsDamage(player,target,attackLook(style)))return 0;
        requested=Native950QuestHooks.damage(player,target,requested,attackLook(style)); // QUESTS100: a familiar's hit obeys the quest damage hook exactly as its owner's does
        fighter.retaliating=true;
        int actual=damage(familiar,target,requested,attackLook(style),false);swings++;
        if(actual>0)fighter.credit(player,style,actual);
        if(target.isDead())npcDied(fighter,player);
        else if(actual>0&&fighter.profile.blockAnimation()>=0&&target.getNextAnimation()==null)
            target.setNextAnimation(new Animation(fighter.profile.blockAnimation()));
        return actual;
    }
    /** Explicit quest aggression uses the normal encounter guards without a combat-level exemption. */
    public String provoke(Player player,NPC npc) {
        owned();Fighter fighter=npc==null?null:fighters.get(npc);
        if(fighter!=null&&fighter.fight!=null)return Native950BossCombat.provoke(this,fighter,player);
        if(fighter==null||!available(player,npc)||!provokeReady(player,fighter))return "That creature cannot attack you right now.";
        String refusal=Native950Dungeoneering.attackRefusal(player,npc);
        if(refusal==null)refusal=Native950Slayer.attackRefusal(player,npc);
        if(refusal==null)refusal=Native950WarriorsGuild.attackRefusal(player,npc);
        if(refusal==null)refusal=Native950QuestHooks.attackRefusal(player,npc); // QUESTS100: quest combat gate
        if(refusal==null)refusal=Native950BossHooks.attackRefusal(player,npc); // BOSSES C0 H33 (provoke)
        if(refusal!=null)return refusal;
        if(!provokeReady(player,fighter))return "That encounter is no longer available.";
        if(targets.get(player)!=fighter){targets.put(player,fighter);Native950MeleeAbilityExpansion.targetChanged(player,npc);fighter.target=player;fighter.attacking=false;}
        fighter.retaliating=true;npc.resetWalkSteps();npc.setNative950CombatEngaged(true);npc.setNextFaceEntity(player);
        player.setAttackedBy(npc);npc.setAttackedBy(player);return null;
    }
    private boolean provokeReady(Player player,Fighter fighter) {
        if(fighter!=null&&fighter.fight!=null)return Native950BossCombat.ready(this,fighter,player);
        NPC npc=fighter.npc;
        return player!=null&&fighters.get(npc)==fighter&&player.getNative950Combat()==this
                &&access.player(player)&&access.npc(npc)&&player.isActive()&&!player.hasFinished()&&!player.isDead()
                &&!player.isLocked()&&!player.isNative950ForceMovementActive()&&!player.hasTeleported()&&player.getNextWorldTile()==null
                &&!npc.isDead()&&!npc.hasFinished()&&!npc.isCantInteract()&&npc.getNextWorldTile()==null
                &&player.getPlane()==npc.getPlane()&&!fighter.returning&&fighter.respawnAt==0
                &&(fighter.target==null||fighter.target==player)&&(targets.get(player)==null||targets.get(player)==fighter)
                &&distanceToFootprint(player,npc,fighter.profile.size)<=LEASH
                &&distanceToFootprint(player,fighter.home,fighter.profile.size)<=LEASH&&distance(npc,fighter.home)<=LEASH;
    }
    /** Admission for a manual ability, with callback-safe identity/reach checks. */
    NPC offensiveTarget(Player player) {
        owned();Fighter fighter=targets.get(player);
        if(fighter==null||!available(player,fighter.npc)||!offensiveReady(player,fighter))return null;
        Loadout gear;try{gear=loadouts.get(player);}catch(IllegalArgumentException refused){return null;}
        // #9 abilities: every style the ability contract can resolve, not just melee.
        return Native950AbilityLoadout.basic(player,gear,fighter.profile,fighter.profile.defenceLevel)!=null
                &&playerReach(player,fighter.npc,gear)&&offensiveReady(player,fighter)?fighter.npc:null;
    }
    /** The player's resolved ability loadout against the creature they are fighting, or null. */
    Native950AbilityLoadout abilityLoadout(Player player) {
        owned();Fighter fighter=targets.get(player);
        if(fighter==null)return null;
        Loadout gear;try{gear=loadouts.get(player);}catch(IllegalArgumentException refused){return null;}
        Native950AbilityLoadout l=Native950AbilityLoadout.of(player,gear,fighter.profile,Native950CombatPrayer.npcDefenceLevel(fighter.npc,fighter.profile.defenceLevel));return l==null?null:l.against(fighter.npc);
    }
    Native950AbilityLoadout abilityLoadout(Player player,NPC npc){
        owned();Fighter f=fighters.get(npc);if(f==null)return null;
        try{Native950AbilityLoadout l=Native950AbilityLoadout.of(player,loadouts.get(player),f.profile,Native950CombatPrayer.npcDefenceLevel(npc,f.profile.defenceLevel));return l==null?null:l.against(npc);}catch(IllegalArgumentException invalid){return null;}
    }
    boolean abilityReach(Player player,NPC npc){try{return npc!=null&&playerReach(player,npc,loadouts.get(player));}catch(IllegalArgumentException invalid){return false;}}
    boolean abilityReach(Player player,NPC npc,Loadout capturedGear){return npc!=null&&capturedGear!=null&&playerReach(player,npc,capturedGear);}
    /** A committed non-damaging attack: admission and retaliation without fabricated hit callbacks. */
    boolean commitTargetEffect(Player player,NPC npc){
        try{return commitTargetEffect(player,npc,loadouts.get(player));}catch(IllegalArgumentException refused){return false;}
    }
    /** Uses the already-paid loadout so the final thrown weapon does not shorten this cast's reach. */
    boolean commitTargetEffect(Player player,NPC npc,Loadout paidGear){
        if(!canCommitTargetEffect(player,npc,paidGear))return false;
        Fighter fighter=fighters.get(npc);
        if(fighter.fight!=null)Native950BossCombat.aggress(fighter.fight,player);
        else {fighter.target=player;fighter.retaliating=true;npc.setNative950CombatEngaged(true);npc.setNextFaceEntity(player);}
        player.setAttackedBy(npc);npc.setAttackedBy(player);Native950Abilities.combatMark(player);return true;
    }
    /** The same admission without aggression, for atomic resource admission before payment. */
    boolean canCommitTargetEffect(Player player,NPC npc,Loadout paidGear){
        owned();Fighter fighter=npc==null?null:fighters.get(npc);
        if(fighter==null||paidGear==null||!offensiveReady(player,fighter)||!playerReach(player,npc,paidGear)||!spellTargetable(player,npc,16)
                ||!player.getControlerManager().canHit(npc)||fighters.get(npc)!=fighter
                ||targets.get(player)!=fighter||player.getNative950Combat()!=this
                ||!available(player,npc)||npc.isDead()||!playerReach(player,npc,paidGear))return false;
        return fighter.fight!=null?Native950BossCombat.admits(fighter.fight,player):ordinaryAdmission(fighter,player);
    }
    /** Hexes and binds share encounter admission and collision checks without spending a weapon's ammunition. */
    boolean spellTargetable(Player player,NPC npc,int range){
        owned();Fighter f=npc==null?null:fighters.get(npc);
        if(f==null||!available(player,npc)||npc.isDead()||player.hasTeleported()||player.getNextWorldTile()!=null
                ||npc.hasTeleported()||npc.getNextWorldTile()!=null||!access.rangedReach(player,npc,range))return false;
        if(f.fight!=null)return Native950BossCombat.spellTargetable(this,f,player)&&available(player,npc)
                &&fighters.get(npc)==f&&access.rangedReach(player,npc,range);
        if(f.returning||f.respawnAt!=0||!ordinaryAdmission(f,player)
                ||distanceToFootprint(player,f.home,f.profile.size)>LEASH)return false;
        Fighter selected=targets.get(player);
        if(selected!=null&&selected!=f&&selected.retaliating&&!sharedArea(player,npc))return false;
        return Native950Dungeoneering.attackRefusal(player,npc)==null&&Native950Slayer.attackRefusal(player,npc)==null
                &&Native950WarriorsGuild.attackRefusal(player,npc)==null&&Native950ChargePack.combatRefusal(player)==null
                &&Native950QuestHooks.attackRefusal(player,npc)==null&&Native950BossHooks.attackRefusal(player,npc)==null
                &&fighters.get(npc)==f&&available(player,npc)&&!npc.isDead()&&access.rangedReach(player,npc,range);
    }
    /** Area hits resolve the struck creature's task/armour, never inherit the primary's helmet accuracy. */
    double hitChance(Player player,NPC npc,double fallback){Native950AbilityLoadout l=abilityLoadout(player,npc);return l==null?fallback:l.chance;}
    /** Retarget a paid strike with captured attacker stats and the struck creature's current defences. */
    double hitChance(Player player,NPC npc,Native950AbilityLoadout captured){
        owned();Fighter f=fighters.get(npc);
        return f==null?captured.chance:captured.hitChance(npc,f.profile,Native950CombatPrayer.npcDefenceLevel(npc,f.profile.defenceLevel));
    }
    /** r6 combatmath (D9): the player's ability loadout with no creature (hit chance 0) - the equipment half
     * of an ability's admission, so a refusal about the weapon is said whether or not a fight is running. */
    Native950AbilityLoadout weaponLoadout(Player player) {
        owned();Loadout gear;try{gear=loadouts.get(player);}catch(IllegalArgumentException refused){return null;}
        return Native950AbilityLoadout.of(player,gear,null);
    }
    boolean offensiveReady(Player player,Fighter fighter){if(fighter!=null&&fighter.fight!=null)return Native950BossCombat.attacking(fighter.fight,player)&&Native950BossCombat.ready(this,fighter,player)&&!player.isStunned();return provokeReady(player,fighter)
            &&targets.get(player)==fighter&&fighter.target==player&&fighter.attacking&&!player.isStunned()
            &&Native950Dungeoneering.attackRefusal(player,fighter.npc)==null
            &&Native950Slayer.attackRefusal(player,fighter.npc)==null
            &&Native950WarriorsGuild.attackRefusal(player,fighter.npc)==null
            &&Native950QuestHooks.attackRefusal(player,fighter.npc)==null // QUESTS100
            &&Native950BossHooks.attackRefusal(player,fighter.npc)==null;} // BOSSES C0 H33 (abilities)
    public String attack(Player player, NPC npc) {
        owned();
        Native950DefensiveAbilities.resumeCombat(player);
        Fighter fighter=fighters.get(npc);
        if(fighter!=null&&fighter.fight!=null)return Native950BossCombat.attack(this,fighter,player);
        if(targets.get(player)!=null&&targets.get(player).fight!=null)return Native950BossCombat.attackOrdinary(this,player,npc);
        if(fighter==null) {
            if(Native950QuestHooks.consumeAttack(player,npc)) return null;
            String reason=npc==null?null:unavailableDefinitions.get(npc.getId());
            if("special attack style requires an encounter script".equals(reason))
                return "That creature's fighting style is not supported yet.";
            return "Combat is not available for that creature yet.";
        }
        if(!available(player,npc) || npc.isDead()) return "You cannot attack that creature right now.";
        String dungeonRefusal=Native950Dungeoneering.attackRefusal(player,npc);
        if(dungeonRefusal!=null)return dungeonRefusal;
        String guildRefusal=Native950WarriorsGuild.attackRefusal(player,npc);
        if(guildRefusal!=null)return guildRefusal;
        String powerRefusal=Native950ChargePack.combatRefusal(player);
        if(powerRefusal!=null)return powerRefusal;
        String slayerRefusal=Native950Slayer.attackRefusal(player,npc);
        if(slayerRefusal!=null)return slayerRefusal;
        String questRefusal=Native950QuestHooks.attackRefusal(player,npc); // QUESTS100: "only the owner / only at stage N / only with Silverlight"
        if(questRefusal!=null)return questRefusal;
        String bossRefusal=Native950BossHooks.attackRefusal(player,npc);if(bossRefusal!=null)return bossRefusal; // BOSSES C0 H33 (attack)
        if(distanceToFootprint(player,npc,fighter.profile.size)>LEASH || distanceToFootprint(player,fighter.home,fighter.profile.size)>LEASH)
            return "Move closer to that creature.";
        if(fighter.returning) return "That creature is returning home.";
        if(targets.containsKey(player) && targets.get(player)!=fighter && targets.get(player).retaliating && !sharedArea(player,npc)) return "You are already fighting another creature.";
        if(!ordinaryAdmission(fighter,player)) return "That creature is already fighting someone else.";
        try { Loadout initial=loadouts.get(player);String cost=initial.costRefusal(player);if(cost!=null)return cost; } catch(IllegalArgumentException unsupported) { return unsupported.getMessage(); }
        if(targets.get(player)==fighter) {
            pausedOrdinary.remove(player);secondaryApproach.remove(player);if(fighter.target==player){fighter.attacking=true;fighter.outOfSupplies=false;fighter.approachTicks=0;}player.resetWalkSteps();player.setRouteEvent(null);
            return null; // Clicking again resumes the action without resetting either swing timer.
        }
        releaseAction(player);
        player.getActionManager().forceStop();
        targets.put(player,fighter);pausedOrdinary.remove(player);Native950MeleeAbilityExpansion.targetChanged(player,npc);if(fighter.target==null||fighter.target==player){fighter.target=player;fighter.attacking=true;fighter.outOfSupplies=false;fighter.approachTicks=0;}
        npc.resetWalkSteps();npc.setNative950CombatEngaged(true);
        player.setRouteEvent(null);player.resetWalkSteps();
        player.setNextFaceEntity(npc);npc.setNextFaceEntity(player);
        player.setAttackedBy(npc);npc.setAttackedBy(player);
        if(!player.isBot())System.out.println("[Valthyron952] Melee target player="+player.getIndex()+" npc="+npc.getIndex()+" id="+npc.getId());
        return null;
    }
    /** Like stopping PlayerCombat in910: cancel the player's action, not NPCCombat.target. */
    public void walkAway(Player player){cancelAttack(player,true);}
    public void cancelAttack(Player player){cancelAttack(player,false);}
    private void cancelAttack(Player player,boolean walking) {
        owned();if(walking)Native950OffensiveAbilities.cancelForWalking(player);else Native950OffensiveAbilities.cancel(player);Fighter fighter=targets.get(player);
        if(fighter==null)return;
        // Walking preserves a mobile channel's target and attack ownership. The channel itself
        // checks reach after the step, and ordinary swings remain held until it completes.
        if(walking&&Native950OffensiveAbilities.channelling(player))return;
        if(fighter.fight!=null){Native950BossCombat.cancelAttack(this,fighter,player);return;}
        pausedOrdinary.add(player);secondaryApproach.remove(player);if(fighter.target==player){fighter.attacking=false;fighter.approachTicks=0;}Native950MeleeAbilityExpansion.targetChanged(player,null);
        player.resetWalkSteps();player.setNextFaceEntity(null);
        if(!fighter.retaliating)releaseAction(player);
    }
    /** Logout, death, teleport or a leash break retires both combat owners. */
    public void stop(Player player) {
        owned();invalidateImpacts(player);player.setAttackedBy(null);
        pausedOrdinary.remove(player);secondaryApproach.remove(player);
        if(Native950BossCombat.stop(this,player,Native950BossFight.Leave.TELEPORT))return;
        releaseAction(player);
        for(Fighter f:new ArrayList<>(fighters.values()))if(f.fight==null&&f.target==player)releaseRetaliation(f,player);
    }
    /** Cease preserves selection and encounter membership, and cannot recall a launched shot. */
    public void cease(Player player){
        owned();Native950OffensiveAbilities.cancel(player);player.resetWalkSteps();player.setRouteEvent(null);
        Native950MeleeAbilityExpansion.targetChanged(player,null);
    }
    private boolean ordinaryAttacking(Fighter f,Player p){
        return targets.get(p)==f&&!Native950DefensiveAbilities.ceasing(p)
                &&(f.target==p?f.attacking:!pausedOrdinary.contains(p));
    }
    private static boolean sharedArea(Player p,NPC npc){return p!=null&&npc!=null&&p.isAtMultiArea()&&npc.isAtMultiArea();}
    boolean ordinaryAdmission(Fighter f,Player p){return f.target==null||f.target==p||sharedArea(p,f.npc)&&sharedArea(f.target,f.npc);}
    private void releaseAction(Player player){
        Native950OffensiveAbilities.cancel(player);Native950MeleeAbilityExpansion.targetChanged(player,null);
        Fighter f=targets.remove(player);pausedOrdinary.remove(player);secondaryApproach.remove(player);
        player.resetWalkSteps();player.setNextFaceEntity(null);
        if(f==null||f.fight!=null)return;
        if(f.target==player){f.attacking=false;if(!f.retaliating)releaseRetaliation(f,player);}
    }
    /** Retiring one creature must not erase a newer attacker or the post-combat timestamps. */
    private static void clearAttackerReference(Player player,NPC retired){
        if(player!=null&&player.getAttackedBy()==retired)player.setAttackedBy(null);
    }
    private void clearDeadAttackerReferences(Fighter f){
        clearAttackerReference(f.target,f.npc);
        for(Player p:f.creditedDamage.keySet())clearAttackerReference(p,f.npc);
        for(Map.Entry<Player,Fighter> e:targets.entrySet())if(e.getValue()==f)clearAttackerReference(e.getKey(),f.npc);
        // A cancelled attack or secondary splash retaliation need not remain in targets or the damage ledger.
        for(Player p:access.players())clearAttackerReference(p,f.npc);
    }
    private void releaseRetaliation(Fighter f,Player leaving){
        clearAttackerReference(leaving,f.npc);
        Player next=null;
        for(Map.Entry<Player,Fighter> e:targets.entrySet())if(e.getValue()==f&&e.getKey()!=leaving
                &&available(e.getKey(),f.npc)&&(next==null||e.getKey().getIndex()<next.getIndex()))next=e.getKey();
        f.target=next;f.approachTicks=0;f.followFailures=0;f.outOfSupplies=false;
        if(next!=null){f.attacking=!pausedOrdinary.contains(next);f.npc.setNextFaceEntity(next);return;}
        f.attacking=false;f.retaliating=false;f.npc.resetWalkSteps();f.npc.setNextFaceEntity(null);f.npc.setAttackedBy(null);
        f.returning=!f.npc.isDead()&&distance(f.npc,f.home)>0;
        if(f.returning)f.creditedDamage.clear();f.npc.setNative950CombatEngaged(f.returning);
    }
    /**
     * Retires one encounter. A creature the player never clicked - a chinchompa splash victim that
     * turned on the thrower - is not the player's {@code targets} entry, so {@code stop(player)}
     * would reset the wrong fighter and leave this one chasing a player who has gone. Reset it
     * directly instead; for the player's own encounter this is exactly {@code stop(player)}.
     */
    private void retire(Fighter fighter,Player player) {
        if(fighter.fight!=null){Native950BossCombat.leave(fighter.fight,player,Native950BossFight.Leave.LEASH);return;}
        if(player!=null && targets.get(player)==fighter){stop(player);return;}
        clearAttackerReference(player,fighter.npc);
        fighter.target=null;fighter.attacking=false;fighter.retaliating=false;fighter.outOfSupplies=false;
        fighter.approachTicks=0;fighter.followFailures=0;
        fighter.npc.resetWalkSteps();fighter.npc.setNextFaceEntity(null);fighter.npc.setAttackedBy(null);
        fighter.returning=!fighter.npc.isDead() && distance(fighter.npc,fighter.home)>0;
        if(fighter.returning)fighter.creditedDamage.clear();
        fighter.npc.setNative950CombatEngaged(fighter.returning);
    }
    public void clear() {
        Native950AbyssalParasite.clear(this);for(NPC n:new ArrayList<>(fighters.keySet())){Native950StormShards.clear(n);Native950EkZekKil.targetGone(n);}
        Native950BossCombat.clear(this);
        owned();for(Player player:new ArrayList<>(targets.keySet()))stop(player);
        playerImpacts.clear();npcImpacts.clear();pausedOrdinary.clear();secondaryApproach.clear();fighters.clear();unavailableDefinitions.clear();nextAttack.clear();nextOffhand.clear();deadPlayers.clear();officeAt.clear();aggroResidence.clear();
    }
    /** Runs after input and before ordinary entity movement, on the same world tick. */
    public void beforeMovement() {
        owned();tick++;
        Native950AbyssalParasite.tick(this);
        pruneImpacts();
        // Aggression tolerance ("Aggressiveness", "Over time"): every native player's stay in its
        // current map region is counted from arrival, so docility accrues whether or not an
        // aggressive creature ever stood next to the player; a region change restarts the clock.
        for(Player player:access.players())if(player!=null&&player.getClientProfile()==ClientProfile.NATIVE_950)residence(player);
        Iterator<Map.Entry<Player,Long>> dead=deadPlayers.entrySet().iterator();
        while(dead.hasNext()) {
            Map.Entry<Player,Long> entry=dead.next();Player player=entry.getKey();
            try {
            if(!access.player(player)){dead.remove();continue;}
            if(tick<entry.getValue())continue;
            WorldTile tile=Native950Death.hub(player); // r6 deathrules: Edgeville after a Wilderness death (wiki "Spawning")
            WorldTile bossTile=Native950BossHooks.respawnTile(player);if(bossTile!=null)tile=bossTile; // BOSSES C0 H28 (the melee lethal path's recovery tile)
            if(!access.clear(tile))continue; // Wait for collision; other encounters keep running.
            Native950Vitals.respawn(player,"melee");player.getPrayer().reset(); // r6 vitals D2: stats first, then full LP
            player.setNextAnimation(new Animation(-1));player.unlock();player.setNextWorldTile(tile);
            player.getPackets().sendGameMessage("You recover in "+Native950Death.hubName(player)+".");
            // Death's office opens on the NEXT tick, once this teleport has actually been applied:
            // Native950Instances.enter records the character's CURRENT tile as the way back out, and
            // opening it here would make the office exit onto the tile they died on.
            if(Native950Death.officePending(player))officeAt.put(player,tick+1);
            dead.remove();
            } catch(RuntimeException failure) {
                System.err.println("[Valthyron952] Melee player recovery failed player="+player.getIndex()+": "+failure);
                failure.printStackTrace();dead.remove();officeAt.remove(player);
                if(player.getRealChannel()!=null)player.getRealChannel().close();
            }
        }
        Iterator<Map.Entry<Player,Long>> office=officeAt.entrySet().iterator();
        while(office.hasNext()) {
            Map.Entry<Player,Long> entry=office.next();Player player=entry.getKey();
            if(!access.player(player)){office.remove();continue;}
            if(tick<entry.getValue())continue;
            office.remove();
            try {Native950Death.respawned(player);}
            catch(RuntimeException failure) {
                System.err.println("[Valthyron952] Death's office failed for player="+player.getIndex()+": "+failure);
                failure.printStackTrace();
            }
        }
        Iterator<Fighter> iterator=fighters.values().iterator();
        while(iterator.hasNext()) {
            Fighter fighter=iterator.next();NPC npc=fighter.npc;
            if(fighter.fight!=null)continue;
            try {
            // A despawned creature retires only its own claim: a secondary area/splash victim that turned on the
            // player must not end the player's primary encounter (retire guards on targets.get(player)==fighter).
            if(!access.npc(npc)){Native950StormShards.clear(npc);Native950AbyssalParasite.clear(npc);Native950EkZekKil.targetGone(npc);if(fighter.target!=null)retire(fighter,fighter.target);iterator.remove();continue;}
            if(fighter.respawnAt>0) {
                if(tick>=fighter.respawnAt && (npc.getId()==15953||npc.getId()==15954||npc.getId()==15955)) {
                    Native950Dnd.despawnNpc(npc);iterator.remove();continue;
                }
                if(tick>=fighter.hideAt)npc.setNative950DeathVisible(false);
                if(tick>=fighter.respawnAt && (access.clear(fighter.home,fighter.profile.size)||standsOnScenery(npc.getId()))) {
                    Native950StormShards.clear(npc);Native950AbyssalParasite.clear(npc);npc.setHitpoints(fighter.profile.hp);npc.resetReceivedHits();npc.resetReceivedDamage();npc.setNextAnimation(new Animation(-1));
                    npc.setNative950DeathVisible(false);npc.setNative950CombatEngaged(false);
                    npc.setNextWorldTile(new WorldTile(fighter.home));fighter.life++;fighter.returning=false;fighter.respawnAt=0;fighter.hideAt=0;respawns++;
                    fighter.creditedDamage.clear();
                    if (Settings.DEBUG)
                        System.out.println("[Valthyron952] Melee respawn npc="+npc.getIndex()+" id="+npc.getId());
                }
                continue;
            }
            if(fighter.returning) {
                if(distance(npc,fighter.home)==0) {fighter.returning=false;npc.setNative950CombatEngaged(false);}
                else if(access.follow(npc,fighter.home))fighter.followFailures=0;
                else if(++fighter.followFailures>APPROACH_TIMEOUT && (access.clear(fighter.home,fighter.profile.size)||standsOnScenery(npc.getId()))) {
                    npc.setNextWorldTile(new WorldTile(fighter.home));fighter.returning=false;
                    npc.setNative950CombatEngaged(false);fighter.followFailures=0;
                }
                continue;
            }
            Player player=fighter.target;
            // Authored aggression shares the same ownership, level, collision and controller gates.
            // Aggression potion (wiki): also pulls non-aggressive creatures in an 8-tile radius.
            if(player==null&&(fighter.profile.aggressive||aggressionPotionNearby(fighter)))player=acquireTarget(fighter);
            // The world restore task owns regeneration; do not heal a second time here.
            if(player==null) continue;
            if(!available(player,npc) || npc.isDead() || distanceToFootprint(player,fighter.home,fighter.profile.size)>LEASH
                    || distance(npc,fighter.home)>LEASH || distanceToFootprint(player,npc,fighter.profile.size)>LEASH
                    || player.getNextWorldTile()!=null) {retire(fighter,player);continue;}
            Loadout gear;
            try{gear=loadouts.get(player);}catch(IllegalArgumentException unsupported){player.sendMessage(unsupported.getMessage());stop(player);continue;}
            boolean npcInReach=npcReach(fighter,player),inReach=playerReach(player,npc,gear);
            // BOSSES KBD: the King Black Dragon never walks toward its target; it only turns and breathes.
            boolean holds=Native950KingBlackDragon.handles(npc);
            if(holds){npc.resetWalkSteps();fighter.followFailures=0;npc.setNextFaceEntity(player);}
            if(inReach) {
                fighter.approachTicks=0;
                if(npcInReach){npc.resetWalkSteps();fighter.followFailures=0;}
                else if(fighter.retaliating&&!holds){if(access.follow(npc,player))fighter.followFailures=0;else if(++fighter.followFailures>APPROACH_TIMEOUT){retire(fighter,player);continue;}}
                if(ordinaryAttacking(fighter,player))player.resetWalkSteps();
            } else {
                // Same shared Entity.calcFollow path used by the ordinary910 NPCCombat.checkAll.
                if(fighter.retaliating&&!npcInReach&&!holds) {
                    if(access.follow(npc,player))fighter.followFailures=0;
                    else if(++fighter.followFailures>APPROACH_TIMEOUT){retire(fighter,player);continue;}
                }
                if(ordinaryAttacking(fighter,player) && (++fighter.approachTicks>APPROACH_TIMEOUT || !(access.approach(player,npc)||access.approachRange(player,npc,attackRange(player,npc,gear))))) { // QUESTS10 the-blood-pact: ranged approach
                    player.getPackets().sendGameMessage("You cannot reach that creature.");cancelAttack(player);
                }
            }
            if(fighter.retaliating&&!npcInReach&&!holds&&ordinaryAttacking(fighter,player))Native950CombatApproach.reserveContact(npc,player);
            } catch(RuntimeException failure) {failEncounter(fighter,failure);}
        }
        for(Map.Entry<Player,Fighter> e:new ArrayList<>(targets.entrySet())) {
            Player p=e.getKey();Fighter f=e.getValue();if(f.fight!=null||f.target==p)continue;
            if(!available(p,f.npc)||f.npc.isDead()||p.getNextWorldTile()!=null||!ordinaryAdmission(f,p)
                    ||distanceToFootprint(p,f.home,f.profile.size)>LEASH){stop(p);continue;}
            if(!ordinaryAttacking(f,p))continue;
            try {if(playerReach(p,f.npc,loadouts.get(p))){secondaryApproach.remove(p);p.resetWalkSteps();}
                else {int count=secondaryApproach.getOrDefault(p,0)+1;secondaryApproach.put(p,count);
                    if(count>APPROACH_TIMEOUT||!(access.approach(p,f.npc)||access.approachRange(p,f.npc,attackRange(p,f.npc,loadouts.get(p))))){p.sendMessage("You cannot reach that creature.");cancelAttack(p);}}} // QUESTS10 the-blood-pact: ranged approach
            catch(IllegalArgumentException refused){p.sendMessage(refused.getMessage());stop(p);}
        }
        Native950BossCombat.beforeMovement(this);
    }
    /** Damage is committed only after every actor has moved, before any viewer frame. */
    public void afterMovement() {
        owned();
        landImpacts();
        java.util.Set<Player> effectPlayers=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Player,Boolean>());
        for(Player p:access.players())if(p!=null&&p.isNative950())effectPlayers.add(p);
        for(Fighter f:fighters.values())if(f.target!=null)effectPlayers.add(f.target);
        for(Player p:effectPlayers)if(p.isActive()&&!p.hasFinished()&&!p.isDead()&&Native950Abilities.attached(p))Native950AbilityExpansion.tick(p,this,rolls);
        for(Player p:effectPlayers)Native950DgRingCombat.tick(p,this);
        try{kingBlackDragon.land(this,tick,rolls);}catch(RuntimeException failure){System.err.println("[Valthyron952] KBD breath failed: "+failure);failure.printStackTrace();}

        for(Fighter fighter:new ArrayList<>(fighters.values())) {
            if(fighter.fight!=null)continue;
            try {
            Player player=fighter.target;NPC npc=fighter.npc;
            if(player==null || npc.isDead())continue;
            if(!available(player,npc) || player.hasTeleported() || player.getNextWorldTile()!=null
                    || distanceToFootprint(player,fighter.home,fighter.profile.size)>LEASH
                    || distance(npc,fighter.home)>LEASH){retire(fighter,player);continue;}
            if(targets.get(player)==fighter)ordinaryPlayerSwing(fighter,player);
            if(npc.isDead())continue;
            // r6 combatmath: no separate off-hand swing. Dual wielding used to run the off-hand at its own
            // attack rate with its own Legacy-window roll; a basic attack's ability damage already holds the
            // off-hand (AD = AD_mh + AD_oh, Ability damage) and "Main- and off-hand weapons deal the same damage
            // ... The animation alternates which weapon deals the damage" (Classic Modes, 2 March 2026), so a
            // second hit would count the off-hand twice. Melee and ranged loadouts are the only ones with an
            // off-hand, and both are basic attacks now.
            if(Native950KingBlackDragon.handles(npc)) {
                // BOSSES KBD: stun-immune (infobox), melee in reach, dragonfire from anywhere in breath range.
                if(fighter.retaliating && npcReach(fighter,player) && tick>=fighter.nextAttack && !player.isDead()) {
                    fighter.nextAttack=tick+fighter.profile.attackSpeed;
                    kingBlackDragon.swing(this,npc,player,access.reach(npc,player),tick,rolls);swings++;
                }
            }
            else if(fighter.retaliating && npcReach(fighter,player) && tick>=fighter.nextAttack && !player.isDead() && !npc.isStunned()) {
                fighter.nextAttack=tick+fighter.profile.attackSpeed;
                npc.setNextFaceEntity(player);
                if(fighter.profile.attackAnimation()>=0)npc.setNextAnimation(new Animation(fighter.profile.attackAnimation()));
                // r6 combatmath (D12): RS3 hit chance, H = Aff x a / d capped at 100% (Hit chance): the
                // player's armour-weighted affinity against the creature's damage type (Affinity), the
                // creature's cache accuracy for that type (29 melee, 4 ranged, 3 magic) and the player's
                // armour rating = worn param-2870 armour + f(Defence incl. prayer levels). No 2009scape
                // crush defence and no RS2 roll any more. Creatures still hit or miss a player.
                boolean accurate=rolls.hits(Native950AncientMagicks.npcHitChance(npc,Native950CombatUnits.npcHitChance(player,npc,fighter.profile))); // SKILLS11 magic: smoke spells
                int damage=0;
                if(accurate){
                    Integer questDamage=Native950RestlessGhost.npcDamage(fighter.profile,0);
                    if(questDamage!=null)questDamage=Native950RestlessGhost.npcDamage(fighter.profile,rolls.unit());
                    // r6 combatmath (D3, roll half): every creature's hit is rolled in LIFE POINTS, 0..max
                    // from Native950CombatUnits.npcMaxHitLifePoints (the one max-hit accessor shared with
                    // npccombat), and rounded to engine HP with an exact expected value - no more 10-LP
                    // steps for exact rows or 100-LP steps for legacy rows. The warlock takes questDamage.
                    if(questDamage!=null)damage=questDamage;
                    else damage=Native950CombatUnits.engine(rolls.damage(Native950CombatUnits.npcMaxHitLifePoints(fighter.profile)),rolls.round());
                }
                if(fighter.profile.attackStyle!=Native950CombatStyles.MELEE||fighter.profile.attackProjectile()>0){
                    if(fighter.profile.attackProjectile()>0)Native950Projectiles.launch(npc,player,fighter.profile.attackProjectile());
                    npcImpacts.add(new NpcImpact(tick+Native950CombatProjectiles.ticks(npc,player),fighter,player,damage));
                } else scriptedNpcHit(npc,player,damage,fighter.profile.damageType,true,attackLook(fighter.profile.damageType),true,true);
                swings++;
            }
            } catch(RuntimeException failure) {failEncounter(fighter,failure);}
        }
        for(Map.Entry<Player,Fighter> e:new ArrayList<>(targets.entrySet()))if(e.getValue().fight==null&&e.getValue().target!=e.getKey()) {
            try {ordinaryPlayerSwing(e.getValue(),e.getKey());}catch(RuntimeException failure){failEncounter(e.getValue(),failure);}
        }
        Native950BossCombat.afterMovement(this);
        Native950Familiars.afterCombatMovement(this);
    }
    private void ordinaryPlayerSwing(Fighter fighter,Player player) {
        NPC npc=fighter.npc;
        if(!available(player,npc)||npc.isDead()||player.hasTeleported()||player.getNextWorldTile()!=null||!ordinaryAdmission(fighter,player))return;
            Loadout gear;
            try {gear=loadouts.get(player);}catch(IllegalArgumentException unsupported){player.getPackets().sendGameMessage(unsupported.getMessage());stop(player);return;}
            String guildRefusal=Native950WarriorsGuild.attackRefusal(player,npc);
            if(guildRefusal!=null){player.sendMessage(guildRefusal);stop(player);return;}
            String powerRefusal=Native950ChargePack.combatRefusal(player);
            if(powerRefusal!=null){player.sendMessage(powerRefusal);stop(player);return;}
            String slayerRefusal=Native950Slayer.attackRefusal(player,npc);
            if(slayerRefusal!=null){player.sendMessage(slayerRefusal);stop(player);return;}
            boolean abilityUsed=false;
            // Scheduled bleeds land in this phase through the same hit path, before the swing.
            Native950OffensiveAbilities.tickBleeds(player,npc,this,rolls);
            // #9 round 3: a channelled ability lands its remaining hits in the same phase and holds the
            // swing. Like every other melee hit it needs reach: "Can be channelled while moving as long
            // as the player stays within attack range of their target" (Assault, Flurry).
            if(!npc.isDead())Native950OffensiveAbilities.tickChannel(player,npc,this,rolls);
            if(npc.isDead()) {npcDied(fighter,player);return;}
            Long next=nextAttack.get(player);
            if(!Native950Abilities.globalBlocked(player)&&(!Native950OffensiveAbilities.channelling(player)||Native950OffensiveAbilities.readyOnslaughtReplacement(player,npc))&&ordinaryAttacking(fighter,player) && playerReach(player,npc,gear) && (next==null||tick>=next) && player.getFoodDelay()<=Utils.currentTimeMillis()) {
                // #9 abilities: Revolution may fill an empty queue, and the request is consumed BEFORE
                // the swing is paid for. Modern Magic abilities consume selected-spell runes
                // on a 15% roll; ranged abilities use the same ammunition transaction as basics.
                if(!Native950OffensiveAbilities.pending(player)&&offensiveReady(player,fighter))
                    Native950OffensiveAbilities.revolution(player,npc);
                // Revolution can commit a targetless buff immediately. Its new GCD forbids a second basic cast.
                if(!Native950Abilities.globalBlocked(player)) {
                Native950OffensiveAbilities.Strike ability=Native950OffensiveAbilities.pending(player)&&offensiveReady(player,fighter)
                        ?Native950OffensiveAbilities.consume(player,npc,gear,fighter.profile,rolls):null;
                if(ability==null&&Native950Onslaught.active(player))return;
                if(ability==null&&!Native950CombatGameplaySettings.automaticBasic(player))return;
                Native950CombatProjectiles.Flight flight=ability==null||Native950AbilityExpansion.basic(ability.ability)?Native950CombatProjectiles.prepare(player,npc,gear):null;
                boolean paid=gear.ranged!=null?gear.ranged.fire(player,groundTile(npc),Native950BasicAttack.firingHand(player,gear.ranged),rolls.unit(),npc,ability==null||Native950AbilityExpansion.basic(ability.ability))
                        :gear.profile==null||(gear.profile.style==Native950CombatStyles.MAGIC ? ability!=null||Native950CombatRuneCost.pay(player,Native950Magic.selected(player),rolls) : gear.profile.costRefusal(player)==null&&gear.profile.consume(player));
                if(!paid){player.sendMessage("You cannot supply the ammunition or runes for that attack.");if(Native950Onslaught.active(player))return;fighter.outOfSupplies=true;cancelAttack(player);}
                else {
                abilityUsed=ability!=null;
                if(abilityUsed)Native950Onslaught.cancel(player);
                // r5 adrenaline: a swing that is not an ability IS the 2026 "basic attack", and a
                // basic attack generates 9% adrenaline per cast (RS3 wiki, Basic attacks /
                // Adrenaline). One call covers melee, ranged and magic, since all three reach here.
                // r6 combatmath: paid by the player's own combat mode - Classic pays nothing.
                boolean basic=Native950BasicAttack.covers(gear);
                if(!abilityUsed)Native950BasicAttack.cast(player,gear.style());if(!abilityUsed)Native950NecromancyRings.cast(player,gear.style(),rolls); // NECROFEATURES: Infliction
                // r6 combatmath: "fixed 1.8 second global cooldown" for every basic attack (Basic attacks);
                // only the generic profile path (Necromancy, refused resolvers) keeps its weapon speed.
                nextAttack.put(player,tick+(abilityUsed||basic?Native950BasicAttack.TICKS:gear.speed));
                if(abilityUsed)nextOffhand.put(player,tick+3);
                // MERGE NOTE (round 5): r5/abardrag added a second basic-attack payment here,
                // Native950PowersRows.creditBasicAttack, independently of r5/adrenaline's call
                // above. Auto-merge also re-bound its "else" to the nextOffhand "if", so an
                // ordinary swing paid 9% TWICE. The adrenaline stream owns this semantics, so
                // its call is kept and the duplicate removed.
                player.setNextFaceEntity(npc);int sequence=abilityUsed?ability.animation:gear.attackAnimation;if(sequence>=0)player.setNextAnimation(new Animation(sequence));
                if(abilityUsed&&flight==null)Native950AbilityPresentation.cast(player,ability.ability,npc,sequence,ability.visualStruct);
                int damage;boolean critical=abilityUsed&&ability.critical;Native950OffensiveAbilities.Strike basicSnapshot=null;
                if(abilityUsed)damage=ability.damage;
                else if(basic) {
                    // r6 combatmath (D4): the style's 2026 basic attack on ability damage in EVERY combat
                    // mode (Attack 110-130%, Ranged/Magic 90-110%, damage potential, prayer, Berserk,
                    // 10% base critical), rolled in LP and rounded to engine HP - never the Legacy window.
                    Native950BasicAttack.Roll rolled=Native950BasicAttack.roll(player,gear,fighter.profile,Native950CombatPrayer.npcDefenceLevel(npc,fighter.profile.defenceLevel),rolls);damage=rolled.damage;critical=rolled.critical;basicSnapshot=rolled.necroSnapshot;
                } else {
                int skill=gear.profile==null?Skills.ATTACK:gear.profile.skill;
                int attack=Rs2CombatFormula.effectiveLevel(Native950CombatPrayer.level(player,skill),0,3,1);
                int strength=Rs2CombatFormula.effectiveLevel(player.getSkills().getLevel(gear.profile==null||gear.profile.style==0?Skills.STRENGTH:skill),0,0,1);
                int maximum=Rs2CombatFormula.meleeOrRangedMaxHit(strength,gear.strengthBonus,1);
                if(gear.profile!=null)maximum=gear.profile.maxHit(player,maximum);
                // r6 combatmath: the generic profile path (Necromancy, weapons the resolvers refuse) keeps its
                // RS2 roll, but in life points: 0..maximum old HP is 0..maximum x 100 LP, rounded to engine HP
                // with an exact mean (prayer applied in LP first), instead of 100-LP steps.
                damage=rolls.accurate(Math.round(Rs2CombatFormula.roll(attack,gear.attackBonus)*Native950SlayerHelmet.accuracy(player,npc.getId(),gear.style())),
                        Rs2CombatFormula.roll(Rs2CombatFormula.npcEffectiveLevel(Native950CombatPrayer.npcDefenceLevel(npc,fighter.profile.defenceLevel)),fighter.profile.meleeDefenceBonus))
                        ? Native950CombatUnits.engine(rolls.damage(Rs2CombatFormula.scaleDamageForValthyron(maximum)*Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP)
                                *Native950CombatPrayer.damageMultiplier(player,gear.style()),rolls.round()) : 0;
                }
                // Blood Siphon drains nearby creatures first; its untouched primary only
                // retaliates when the final strike lands (Wiki Blood Siphon37130718).
                // Do not clear retaliation earned by an earlier hit or natural aggression.
                if(!abilityUsed||ability.ability.book!=29||ability.ability.row!=11)fighter.retaliating=true;
                Hit.HitLook look=gear.ranged!=null?Hit.HitLook.RANGE_DAMAGE
                        :gear.profile==null?Hit.HitLook.MELEE_DAMAGE:gear.profile.look();
                if(flight!=null){flight.launch(player,npc);playerImpacts.add(new PlayerImpact(tick+flight.ticks,fighter,player,gear,damage,critical,flight,ability,basicSnapshot));}
                else applyPlayerStrike(fighter,player,gear,damage,critical,ability,basicSnapshot);
                boolean thrown=gear.ranged!=null&&gear.ranged.main.thrown();
                if((thrown||(gear.profile!=null&&gear.profile.ammoFamily==3))&&player.getEquipment().getItem(Equipment.SLOT_WEAPON)==null){
                    fighter.outOfSupplies=true;cancelAttack(player);player.sendMessage("You have run out of thrown weapons.");
                }
                if(npc.isDead()) {npcDied(fighter,player);return;}
                }
            }
            }
    }
    private void applyPlayerStrike(Fighter fighter,Player player,Loadout gear,int damage,boolean critical,Native950OffensiveAbilities.Strike ability,Native950OffensiveAbilities.Strike basicSnapshot){
        Native950AchievementLaboratoryMinis.Token scope=Native950AchievementLaboratoryMinis.begin(player,ability);boolean completed=false;try {
        NPC npc=fighter.npc;boolean abilityUsed=ability!=null;
        Native950AbilityLoadout captured=abilityUsed?ability.loadout:basicSnapshot==null?null:basicSnapshot.loadout;
        Native950Magic.Spell acceptedSpell=captured==null?null:captured.spell;
        Hit.HitLook look=attackLook(gear.style());
                int first=npc.getNextHits().size();
        Native950PrayerHit prayerHit=new Native950PrayerHit();
        int actual=abilityUsed&&Native950AbilityExpansion.suppressPrimaryHit(ability.ability)?0: fighter.fight!=null
                ?Native950BossCombat.primaryDamage(this,fighter,player,damage,look,gear.style(),abilityUsed?ability.ability:null,prayerHit,acceptedSpell,gear.ranged==null||gear.ranged.ammunition==null?-1:gear.ranged.ammunition.itemId)
                :abilityDamage(player,npc,damage,look,gear.style(),abilityUsed&&dot(ability.ability),prayerHit);swings++;
        markHits(npc,first,displayKind(gear.style()),critical);
                // Prayer effects are resolved once by the damage path, using pre-reduction damage.
                // Every style pays once, on the kill, by the share of life points removed. This
                // predicate MUST name the same set as Native950CombatExperience.paysOnKill and its
                // award() guard: a style missing here is paid nothing, and a credited style that can
                // still reach rewards.hit(...) is paid twice. The generic profile path takes the
                // ledger too, so the few weapons the cache resolvers refuse (lent and bound copies,
                // rows without an attack rate) still pay their kills.
                boolean onKill=gear.melee!=null||gear.ranged!=null
                        ||(gear.profile!=null&&Native950CombatExperience.paysOnKill(gear.profile.style));
                if(actual>0){if(onKill)fighter.credit(player,gear.style(),actual);else rewards.hit(player,npc,actual,gear);}
                Native950RangedMagicWeaponSpecials.afterHit(player,npc,gear.style(),critical,true,abilityUsed&&dot(ability.ability),abilityUsed?ability.ability.name:null,actual,this,rolls);
                if(gear.style()==Native950CombatStyles.MAGIC){
                    Native950AbilityLoadout ancient=abilityUsed?ability.loadout:basicSnapshot==null?null:basicSnapshot.loadout;
                    boolean ancientBasic=!abilityUsed||Native950AbilityExpansion.basic(ability.ability);
                    if(!abilityUsed||!dot(ability.ability))Native950AncientMagicks.afterHit(this,player,npc,ancient==null?null:ancient.spell,actual,ancientBasic,true,rolls.unit());
                    if(ancientBasic)Native950AncientMagicks.afterBasicStrike(this,player,npc,abilityUsed?ability:basicSnapshot,actual);
                }
                if(gear.style()==Native950CombatStyles.MELEE){if(abilityUsed)Native950JawsOfTheAbyss.onDamagingBasic(player,npc,ability.ability,actual);else Native950JawsOfTheAbyss.onBasicAttack(player,npc,actual);}
                if(abilityUsed)Native950MeleeWeaponSpecials.afterPersonalHit(player,npc,ability.ability,prayerHit.restorationDamage(),actual);
                prayerHit.apply(player,npc,actual,gear.style());
                // Ability effects (extra hits, stun/bind, bleed, area) follow the primary hit.
                if(abilityUsed)Native950OffensiveAbilities.afterStrike(player,npc,ability,actual,this,rolls);
                else if(gear.style()==Native950CombatStyles.MAGIC)Native950RangedMagicAbilityExpansion.afterBasicStrike(player,npc,this,rolls);
                if(gear.style()==Native950CombatStyles.NECROMANCY&&!abilityUsed)Native950NecromancyAbilityExpansion.afterBasicAttack(player,npc,actual,this,rolls,basicSnapshot);if(!abilityUsed)Native950BasicAttack.afterStrike(player,npc,basicSnapshot,this,rolls);Native950NecromancyAbilityExpansion.onDamage(player,npc,actual,this,gear.style());
                if(!abilityUsed||!dot(ability.ability))Native950DgRingCombat.onHit(player,npc,actual,gear.style(),this);Native950NecromancyRings.hit(player,gear.style(),actual,abilityUsed&&dot(ability.ability),rolls);Native950BloodNecklace.onHit(player,npc,actual,abilityUsed&&dot(ability.ability),this); // NECROFEATURES: Soul Spring, blood necklace
                Native950WeaponPoison.onHit(player,npc,actual,this); // SKILLS11 herblore: Poisonous buff 1/8 proc (wiki Poison)
                // A chinchompa explodes over a 3x3 around the target (Chinchompa (weapon)).
                if(gear.ranged!=null&&gear.ranged.main.family==Native950RangedFormulas.FAMILY_CHINCHOMPA&&actual>0)
                    explode(fighter,player,npc,actual);
        if(npc.isDead())npcDied(fighter,targets.get(player)==fighter?player:null);
        else if(damage>0&&fighter.profile.blockAnimation()>=0)npc.setNextAnimation(new Animation(fighter.profile.blockAnimation()));
    
        completed=true;
        }finally{Native950AchievementLaboratoryMinis.finish(scope,completed);}
    }
    private static Native950BossHitDisplay.Kind displayKind(int style){return style==Native950CombatStyles.RANGED?Native950BossHitDisplay.Kind.RANGED:
            style==Native950CombatStyles.MAGIC?Native950BossHitDisplay.Kind.MAGIC:style==Native950CombatStyles.NECROMANCY?Native950BossHitDisplay.Kind.NECROMANCY:Native950BossHitDisplay.Kind.MELEE;}
    private static void markHits(Entity target,int first,Native950BossHitDisplay.Kind kind,boolean critical){
        for(int i=first;i<target.getNextHits().size();i++){Hit hit=target.getNextHits().get(i);Native950BossHitDisplay.mark(hit,hit.getDamage()==0?Native950BossHitDisplay.Kind.BLOCKED:kind);if(critical&&hit.getDamage()>0)hit.setCriticalMark();}
    }
    private boolean impactPlayer(Player p){return p!=null&&access.player(p)&&p.getNative950Combat()==this&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.hasTeleported()&&p.getNextWorldTile()==null;}
    private void invalidateImpacts(Player p){playerImpacts.removeIf(i->i.player==p);npcImpacts.removeIf(i->i.player==p);}
    private void pruneImpacts(){playerImpacts.removeIf(i->!impactPlayer(i.player));npcImpacts.removeIf(i->!impactPlayer(i.player));}
    private void landImpacts(){
        for(PlayerImpact i:new ArrayList<>(playerImpacts)) {
            if(tick<i.due||!playerImpacts.remove(i))continue;NPC npc=i.fighter.npc;try {
            if(!impactPlayer(i.player)||fighters.get(npc)!=i.fighter||i.life!=i.fighter.life||npc.isDead()||npc.hasFinished()||!access.npc(npc)
                    ||npc.getNextWorldTile()!=null||npc.hasTeleported()||i.player.getPlane()!=npc.getPlane()||!i.player.getControlerManager().canHit(npc))continue;
            if(i.fighter.fight!=null&&!Native950BossCombat.admits(i.fighter.fight,i.player))continue;
            i.flight.land(npc);applyPlayerStrike(i.fighter,i.player,i.gear,i.damage,i.critical,i.ability,i.basicSnapshot);
            }catch(RuntimeException failure){failEncounter(i.fighter,failure);}
        }
        for(NpcImpact i:new ArrayList<>(npcImpacts)) {
            if(tick<i.due||!npcImpacts.remove(i))continue;NPC npc=i.fighter.npc;try {
            if(!impactPlayer(i.player)||fighters.get(npc)!=i.fighter||i.life!=i.fighter.life||npc.isDead()||npc.hasFinished()||!access.npc(npc)
                    ||npc.getNextWorldTile()!=null||npc.hasTeleported()||i.player.getPlane()!=npc.getPlane())continue;
            Native950Projectiles.impact(npc,i.player);
            scriptedNpcHit(npc,i.player,i.damage,i.style,true,attackLook(i.style),true,true);
            }catch(RuntimeException failure){failEncounter(i.fighter,failure);}
        }
    }
    private static final class PlayerImpact {
        final long due;final Fighter fighter;final Player player;final Loadout gear;final int damage,life;final boolean critical;final Native950CombatProjectiles.Flight flight;final Native950OffensiveAbilities.Strike ability,basicSnapshot;
        PlayerImpact(long due,Fighter f,Player p,Loadout gear,int damage,boolean critical,Native950CombatProjectiles.Flight flight,Native950OffensiveAbilities.Strike ability,Native950OffensiveAbilities.Strike snapshot){this.ability=ability;this.due=due;fighter=f;player=p;this.gear=gear;this.damage=damage;this.critical=critical;this.flight=flight;life=f.life;basicSnapshot=snapshot;}
    }
    private static final class NpcImpact {
        final long due;final Fighter fighter;final Player player;final int damage,style,life;
        NpcImpact(long due,Fighter f,Player p,int damage){this.due=due;fighter=f;player=p;this.damage=damage;style=f.profile.damageType;life=f.life;}
    }
    /** Encounter-only player swing. The ordinary combat body above retains its original ordering. */
    void bossPlayerSwing(Fighter fighter,Player player) {
        NPC npc=fighter.npc;
        if(Native950BossCombat.playerCombatStep(fighter.fight,player))return;
            Loadout gear;
            try {gear=loadouts.get(player);}catch(IllegalArgumentException unsupported){player.getPackets().sendGameMessage(unsupported.getMessage());stop(player);return;}
            String guildRefusal=Native950WarriorsGuild.attackRefusal(player,npc);
            if(guildRefusal!=null){player.sendMessage(guildRefusal);stop(player);return;}
            String powerRefusal=Native950ChargePack.combatRefusal(player);
            if(powerRefusal!=null){player.sendMessage(powerRefusal);stop(player);return;}
            String slayerRefusal=Native950Slayer.attackRefusal(player,npc);
            if(slayerRefusal!=null){player.sendMessage(slayerRefusal);stop(player);return;}
            boolean abilityUsed=false;
            // Scheduled bleeds land in this phase through the same hit path, before the swing.
            Native950OffensiveAbilities.tickBleeds(player,npc,this,rolls);
            // #9 round 3: a channelled ability lands its remaining hits in the same phase and holds the
            // swing. Like every other melee hit it needs reach: "Can be channelled while moving as long
            // as the player stays within attack range of their target" (Assault, Flurry).
            if(!npc.isDead())Native950OffensiveAbilities.tickChannel(player,npc,this,rolls);
            if(npc.isDead()) {npcDied(fighter,player);return;}
            Long next=nextAttack.get(player);
            if(!Native950DefensiveAbilities.ceasing(player)&&!Native950Abilities.globalBlocked(player)&&(!Native950OffensiveAbilities.channelling(player)||Native950OffensiveAbilities.readyOnslaughtReplacement(player,npc))&&Native950BossCombat.attacking(fighter.fight,player) && playerReach(player,npc,gear) && (next==null||tick>=next) && player.getFoodDelay()<=Utils.currentTimeMillis()) {
                // #9 abilities: Revolution may fill an empty queue, and the request is consumed BEFORE
                // the swing is paid for. Modern Magic abilities consume selected-spell runes
                // on a 15% roll; ranged abilities use the same ammunition transaction as basics.
                if(!Native950OffensiveAbilities.pending(player)&&offensiveReady(player,fighter))
                    Native950OffensiveAbilities.revolution(player,npc);
                // Revolution can commit a targetless buff immediately. Its new GCD forbids a second basic cast.
                if(!Native950Abilities.globalBlocked(player)) {
                Native950OffensiveAbilities.Strike ability=Native950OffensiveAbilities.pending(player)&&offensiveReady(player,fighter)
                        ?Native950OffensiveAbilities.consume(player,npc,gear,fighter.profile,rolls):null;
                if(ability==null&&Native950Onslaught.active(player))return;
                if(ability==null&&!Native950CombatGameplaySettings.automaticBasic(player))return;
                Native950CombatProjectiles.Flight flight=ability==null||Native950AbilityExpansion.basic(ability.ability)?Native950CombatProjectiles.prepare(player,npc,gear):null;
                boolean paid=gear.ranged!=null?gear.ranged.fire(player,groundTile(npc),Native950BasicAttack.firingHand(player,gear.ranged),rolls.unit(),npc,ability==null||Native950AbilityExpansion.basic(ability.ability))
                        :gear.profile==null||(gear.profile.style==Native950CombatStyles.MAGIC ? ability!=null||Native950CombatRuneCost.pay(player,Native950Magic.selected(player),rolls) : gear.profile.costRefusal(player)==null&&gear.profile.consume(player));
                if(!paid){player.sendMessage("You cannot supply the ammunition or runes for that attack.");if(Native950Onslaught.active(player))return;Native950BossCombat.outOfSupplies(fighter.fight,player);cancelAttack(player);}
                else {
                abilityUsed=ability!=null;
                if(abilityUsed)Native950Onslaught.cancel(player);
                // r5 adrenaline: a swing that is not an ability IS the 2026 "basic attack", and a
                // basic attack generates 9% adrenaline per cast (RS3 wiki, Basic attacks /
                // Adrenaline). One call covers melee, ranged and magic, since all three reach here.
                // r6 combatmath: paid by the player's own combat mode - Classic pays nothing.
                boolean basic=Native950BasicAttack.covers(gear);
                if(!abilityUsed)Native950BasicAttack.cast(player,gear.style());if(!abilityUsed)Native950NecromancyRings.cast(player,gear.style(),rolls); // NECROFEATURES: Infliction
                // r6 combatmath: "fixed 1.8 second global cooldown" for every basic attack (Basic attacks);
                // only the generic profile path (Necromancy, refused resolvers) keeps its weapon speed.
                nextAttack.put(player,tick+(abilityUsed||basic?Native950BasicAttack.TICKS:gear.speed));
                if(abilityUsed)nextOffhand.put(player,tick+3);
                // MERGE NOTE (round 5): r5/abardrag added a second basic-attack payment here,
                // Native950PowersRows.creditBasicAttack, independently of r5/adrenaline's call
                // above. Auto-merge also re-bound its "else" to the nextOffhand "if", so an
                // ordinary swing paid 9% TWICE. The adrenaline stream owns this semantics, so
                // its call is kept and the duplicate removed.
                player.setNextFaceEntity(npc);int sequence=abilityUsed?ability.animation:gear.attackAnimation;if(sequence>=0)player.setNextAnimation(new Animation(sequence));
                if(abilityUsed&&flight==null)Native950AbilityPresentation.cast(player,ability.ability,npc,sequence,ability.visualStruct);
                int damage;boolean critical=abilityUsed&&ability.critical;Native950OffensiveAbilities.Strike basicSnapshot=null;
                if(abilityUsed)damage=ability.damage;
                else if(basic) {
                    // r6 combatmath (D4): the style's 2026 basic attack on ability damage in EVERY combat
                    // mode (Attack 110-130%, Ranged/Magic 90-110%, damage potential, prayer, Berserk,
                    // 10% base critical), rolled in LP and rounded to engine HP - never the Legacy window.
                    Native950BasicAttack.Roll rolled=Native950BasicAttack.roll(player,gear,fighter.profile,Native950CombatPrayer.npcDefenceLevel(npc,fighter.profile.defenceLevel),rolls);damage=rolled.damage;critical=rolled.critical;basicSnapshot=rolled.necroSnapshot;
                } else {
                int skill=gear.profile==null?Skills.ATTACK:gear.profile.skill;
                int attack=Rs2CombatFormula.effectiveLevel(Native950CombatPrayer.level(player,skill),0,3,1);
                int strength=Rs2CombatFormula.effectiveLevel(player.getSkills().getLevel(gear.profile==null||gear.profile.style==0?Skills.STRENGTH:skill),0,0,1);
                int maximum=Rs2CombatFormula.meleeOrRangedMaxHit(strength,gear.strengthBonus,1);
                if(gear.profile!=null)maximum=gear.profile.maxHit(player,maximum);
                // r6 combatmath: the generic profile path (Necromancy, weapons the resolvers refuse) keeps its
                // RS2 roll, but in life points: 0..maximum old HP is 0..maximum x 100 LP, rounded to engine HP
                // with an exact mean (prayer applied in LP first), instead of 100-LP steps.
                damage=rolls.accurate(Math.round(Rs2CombatFormula.roll(attack,gear.attackBonus)*Native950SlayerHelmet.accuracy(player,npc.getId(),gear.style())),
                        Rs2CombatFormula.roll(Rs2CombatFormula.npcEffectiveLevel(Native950CombatPrayer.npcDefenceLevel(npc,fighter.profile.defenceLevel)),fighter.profile.meleeDefenceBonus))
                        ? Native950CombatUnits.engine(rolls.damage(Rs2CombatFormula.scaleDamageForValthyron(maximum)*Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP)
                                *Native950CombatPrayer.damageMultiplier(player,gear.style()),rolls.round()) : 0;
                }
                fighter.retaliating=true;
                Hit.HitLook look=gear.ranged!=null?Hit.HitLook.RANGE_DAMAGE
                        :gear.profile==null?Hit.HitLook.MELEE_DAMAGE:gear.profile.look();
                if(flight!=null){flight.launch(player,npc);playerImpacts.add(new PlayerImpact(tick+flight.ticks,fighter,player,gear,damage,critical,flight,ability,basicSnapshot));}
                else applyPlayerStrike(fighter,player,gear,damage,critical,ability,basicSnapshot);
                boolean thrown=gear.ranged!=null&&gear.ranged.main.thrown();
                if((thrown||(gear.profile!=null&&gear.profile.ammoFamily==3))&&player.getEquipment().getItem(Equipment.SLOT_WEAPON)==null){
                    Native950BossCombat.outOfSupplies(fighter.fight,player);cancelAttack(player);player.sendMessage("You have run out of thrown weapons.");
                }
                if(npc.isDead()) {npcDied(fighter,player);return;}
                if(damage>0 && fighter.profile.blockAnimation()>=0)npc.setNextAnimation(new Animation(fighter.profile.blockAnimation()));
                }
            }
            }
    }
    /** Already reduced scripted damage: the boss chain owns prayer and ability reductions. */
    int bossPlayerHit(NPC source,Player player,int requested,Hit.HitLook look,boolean strike) {return bossPlayerHit(source,player,requested,look,strike,false,false);}
    int bossPlayerHit(NPC source,Player player,int requested,Hit.HitLook look,boolean strike,boolean bypassImmortality,boolean bypassLifeSigns) {
        return bossPlayerHit(source,player,requested,look,strike,bypassImmortality,bypassLifeSigns,-1);
    }
    int bossPlayerHit(NPC source,Player player,int requested,Hit.HitLook look,boolean strike,boolean bypassImmortality,boolean bypassLifeSigns,int animateDeadStyle) {
        if(player==null||player.isDead()||player.hasFinished()||!access.player(player))return -1;
        int index=player.getNextHits().size();
        int actual=damage(source,player,requested,look,true,null,animateDeadStyle);
        if(look==Hit.HitLook.MELEE_DAMAGE||look==Hit.HitLook.RANGE_DAMAGE||look==Hit.HitLook.MAGIC_DAMAGE||look==Hit.HitLook.UNBLOCKABLE_MAGIC_DAMAGE)Native950LunarCombat.vengeance(this,player,source,actual);
        if(strike)Native950SmithingSpikes.attacked(this,player,source,incomingStyle(look));
        if(strike&&source!=null)Native950BloodNecklace.damaged(player,source,actual,this); // NECROFEATURES: blood necklace when damaged
        if(player.getNextHits().size()>index)Native950BossHitDisplay.mark(player.getNextHits().get(index),actual==0?Native950BossHitDisplay.Kind.BLOCKED:look==Hit.HitLook.MELEE_DAMAGE?Native950BossHitDisplay.Kind.MELEE:look==Hit.HitLook.RANGE_DAMAGE?Native950BossHitDisplay.Kind.RANGED:look==Hit.HitLook.MAGIC_DAMAGE?Native950BossHitDisplay.Kind.MAGIC:look==Hit.HitLook.POISON_DAMAGE?Native950BossHitDisplay.Kind.POISON:Native950BossHitDisplay.Kind.TYPELESS);
        if(player.isDead()){playerDied(player,bypassImmortality,bypassLifeSigns);return actual;}
        Native950CombatPrayer.redemption(player,actual);
        if(strike)Native950BossCombat.autoRetaliate(this,source,player);
        return actual;
    }
    private void failEncounter(Fighter fighter, RuntimeException failure) {
        Player affected=fighter.target;
        System.err.println("[Valthyron952] Melee encounter failed npc="+fighter.npc.getIndex()+": "+failure);
        failure.printStackTrace();
        if(affected!=null){stop(affected);if(affected.getRealChannel()!=null)affected.getRealChannel().close();}
        // If a callback failed between lethal HP and the death mask, still give the
        // world a finite recovery path for this NPC without invoking legacy death code.
        if(fighter.npc.isDead() && fighter.respawnAt==0){
            fighter.npc.setNative950DeathVisible(false);fighter.hideAt=tick;
            fighter.respawnAt=tick+fighter.profile.respawnTicks;
        }
    }
    /** True when a pot-active player stands in the potion's 8-tile pull around this creature. */
    private boolean aggressionPotionNearby(Fighter fighter) {
        for(Player candidate:access.players()) {
            if(candidate==null||candidate.getAggressiveDelay()<=0)continue;
            if(distanceToFootprint(candidate,fighter.npc,fighter.profile.size)<=AGGRESSION_POTION_RADIUS)return true;
        }
        return false;
    }
    /** Uses the legacy NPC.getPossibleTargets ordinary one-tile aggression radius. */
    private Player acquireTarget(Fighter fighter) {
        Player closest=null;int overrideRadius=Native950BossHooks.aggressionRadius(fighter.npc);
        for(Player candidate:access.players()) {
            boolean pot=candidate!=null&&candidate.getAggressiveDelay()>0;
            // Passive creatures only pull pot-active players; authored-aggressive rows keep their usual hunt.
            if(!fighter.profile.aggressive&&!pot)continue;
            int radius=overrideRadius<0?(pot?AGGRESSION_POTION_RADIUS:1):Math.min(16,overrideRadius);
            if(pot)radius=Math.max(radius,AGGRESSION_POTION_RADIUS);
            Boolean bossTolerance=Native950BossHooks.tolerant(candidate,fighter.npc);
            // Wiki "With level": docile toward players who are "double that monster's combat level
            // plus one", so a player at exactly twice the level is still a target (exclude above 2x).
            // Aggression potion skips the level and over-time tolerance gates (wiki Aggression potion).
            if(!available(candidate,fighter.npc)||targets.containsKey(candidate)
                    ||candidate.getNextWorldTile()!=null||candidate.getAppearence().isHidden()
                    ||(!pot&&bossTolerance!=Boolean.FALSE&&candidate.getSkills().getCombatLevelWithSummoning()>fighter.profile.combatLevel*2)
                    ||Native950BossHooks.aggressionSuppressed(candidate,fighter.npc)
                    ||distanceToFootprint(candidate,fighter.home,fighter.profile.size)>radius
                    ||distanceToFootprint(candidate,fighter.npc,fighter.profile.size)>radius
                    ||!access.npcRangedReach(fighter.npc,candidate,radius)
                    ||Native950Slayer.attackRefusal(candidate,fighter.npc)!=null
                    ||Native950Dungeoneering.attackRefusal(candidate,fighter.npc)!=null
                    ||Native950QuestHooks.attackRefusal(candidate,fighter.npc)!=null // QUESTS100
                    ||Native950BossHooks.attackRefusal(candidate,fighter.npc)!=null)continue; // BOSSES C0 H33 (aggression)
            // Wiki "Over time": a player who has lingered in this region becomes tolerated; an
            // already-engaged encounter is unaffected because it never reaches acquireTarget.
            if(!pot&&(bossTolerance==Boolean.TRUE||bossTolerance==null&&tolerant(candidate)&&!neverTolerant(fighter,candidate)))continue;
            if(closest==null||distance(candidate,fighter.npc)<distance(closest,fighter.npc))closest=candidate;
        }
        if(closest!=null) {
            targets.put(closest,fighter);fighter.target=closest;fighter.retaliating=true;
            fighter.npc.setNative950CombatEngaged(true);fighter.npc.setNextFaceEntity(closest);
            closest.setAttackedBy(fighter.npc);fighter.npc.setAttackedBy(closest);
            // Aggressive packs (Canifis ghouls) hit while the player is still walking in.
            // Auto-retaliate has to drop that path now; waiting for a later hit never sees a still player.
            if(closest.getCombatDefinitions().isAutoRetaliate()&&!Native950DefensiveAbilities.ceasing(closest)
                    &&!closest.getActionManager().hasSkillWorking()&&!Native950QuestScene.active(closest)){
                fighter.attacking=true;closest.resetWalkSteps();closest.setRouteEvent(null);closest.setNextFaceEntity(fighter.npc);
            }
        }
        return closest;
    }
    /** Records {firstTick, regionId} for this player's current region; a new region restarts the stay. */
    private void residence(Player player) {
        long[] residence=aggroResidence.get(player);
        int region=player.getRegionId();
        if(residence!=null&&residence[1]==region)return;
        if(residence==null&&aggroResidence.size()>=AGGRO_RESIDENCE_CAP)aggroResidence.clear();
        aggroResidence.put(player,new long[]{tick,region});
    }
    /**
     * Aggression tolerance ("Aggressiveness", "Over time"): a player who has stayed in one map
     * region for {@link #TOLERANCE_TICKS} becomes tolerated and is no longer newly attacked.
     * Changing region (moving too far) resets the timer, so a fresh area is threatening again.
     * This gates only new acquisition; a live encounter never reaches here. The 64x64 map region
     * stands in for the wiki's unpublished "tolerance range"; the ten-minute bound is the upper end
     * of the wiki's "5-10 minutes". Session-only state: never saved.
     */
    private boolean tolerant(Player player) {
        long[] residence=aggroResidence.get(player);
        return residence!=null&&residence[1]==player.getRegionId()&&tick-residence[0]>=TOLERANCE_TICKS;
    }
    /**
     * The wiki's exceptions to "Over time" ("Aggressiveness", "That never become tolerant" and
     * "With items"). Two rules, both cited per creature in
     * {@code resources/native950/combat2-rows-950.tsv}:
     * <ul>
     *   <li>place - "Most monsters in the Wilderness, including those that would be tolerant
     *       elsewhere". The native wiki bounds {@link Native950Wilderness} (r6 vitals) are used rather than a new
     *       coordinate table; either end of the encounter being inside it is enough;</li>
     *   <li>creature - the 43 rows the table flags, which is every creature of a listed family that
     *       the catalogue actually admits: Edimmu, one Exiled Kalphite and 22 Warped terrorbirds
     *       from "That never become tolerant", and the item-gated Vyreladies and Ape Atoll monkeys
     *       from "With items". This engine models none of those items, so for it they simply never
     *       become tolerant, which is the un-equipped behaviour. Tormented demons, revenants,
     *       Vyrewatch, Vyrelords and Monkey knife fighters are named by the same wiki sections but
     *       are NOT in the table: every one of them is already refused as a special/encounter-script
     *       attacker or has no admitted combat row, so the loop never arms them and there is nothing
     *       to except. Living rock creatures are excluded on purpose - the same paragraph ends
     *       "except for living rock creatures", so they go docile on the ordinary timer.
     * </ul>
     * Not modelled, and listed in the report: "most bosses and their minions", Daemonheim, the God
     * Wars factions, The Heart, the Black Knights' Catacombs and the Customs Officers, all of which
     * need a location or equipment model this loop does not have.
     */
    private boolean neverTolerant(Fighter fighter,Player player) {
        return Native950CombatRowCorrections.neverTolerant(fighter.profile.npcId)
                ||Native950Wilderness.contains(fighter.npc)
                ||Native950Wilderness.contains(player);
    }
    /**
     * Reach, and only reach, comes from {@code attackStyle}: the creature's combat-triangle damage
     * type ({@code damageType}) decides the hit look, the protection prayer and the levels, but a
     * wiki-and-cache-corroborated ranged or magic damage type does NOT move a creature away from
     * the player - RS3 giant spiders and scorpions bite from one tile and the damage is Ranged.
     * No source on this revision publishes a per-creature reach; see reports/r2-combat2-2026-09-21.md.
     */
    boolean npcReach(Fighter fighter,Player player) {
        if(Native950KingBlackDragon.handles(fighter.npc))
            return access.reach(fighter.npc,player)||access.npcRangedReach(fighter.npc,player,Native950KingBlackDragon.BREATH_RANGE);
        return fighter.profile.attackStyle==Native950CombatStyles.MELEE
                ?access.reach(fighter.npc,player)||sceneryContact(fighter.npc,player)
                :access.npcRangedReach(fighter.npc,player,fighter.profile.attackRange);
    }
    static Hit.HitLook attackLook(int style) {
        return style==Native950CombatStyles.RANGED?Hit.HitLook.RANGE_DAMAGE
                :style==Native950CombatStyles.MAGIC||style==Native950CombatStyles.NECROMANCY?Hit.HitLook.MAGIC_DAMAGE:Hit.HitLook.MELEE_DAMAGE;
    }
    boolean playerReach(Player p,NPC n,Loadout gear){
        int scripted=Native950BossCombat.playerAttackRange(p,n);if(scripted>=0)return access.rangedReach(p,n,scripted);
        Native950AbilityBook.Ability queued=Native950OffensiveAbilities.pendingAbility(p);
        if(queued!=null&&queued.book==29&&queued.row==12)return access.rangedReach(p,n,2);
        if(gear.melee!=null)return access.meleeReach(p,n,gear.melee.main.range);
        if(gear.ranged!=null)return access.rangedReach(p,n,gear.ranged.range());
        if(gear.profile==null||gear.profile.range<=1)return access.reach(p,n);
        return access.rangedReach(p,n,gear.profile.range);
    }
    /** QUESTS10 the-blood-pact: the reach {@link #playerReach} grants this loadout (1 = contact only). */
    int attackRange(Player p,NPC n,Loadout gear){
        int scripted=Native950BossCombat.playerAttackRange(p,n);if(scripted>=0)return scripted;
        if(gear.melee!=null)return Math.max(1,gear.melee.main.range);
        if(gear.ranged!=null)return Math.max(1,gear.ranged.range());
        return gear.profile==null?1:Math.max(1,gear.profile.range);
    }
    int damage(Entity source, Entity target, int requested) {return damage(source,target,requested,Hit.HitLook.MELEE_DAMAGE);}
    int damage(Entity source, Entity target, int requested,Hit.HitLook look) {return damage(source,target,requested,look,true);}
    int damage(Entity source, Entity target, int requested,Hit.HitLook look,boolean directPlayerHit) {
        return damage(source,target,requested,look,directPlayerHit,null);
    }
    private int damage(Entity source, Entity target, int requested,Hit.HitLook look,boolean directPlayerHit,Native950PrayerHit prayerHit) {
        return damage(source,target,requested,look,directPlayerHit,prayerHit,-1);
    }
    private int damage(Entity source, Entity target, int requested,Hit.HitLook look,boolean directPlayerHit,Native950PrayerHit prayerHit,int animateDeadStyle) {
        return damage(source,target,requested,look,directPlayerHit,prayerHit,animateDeadStyle,true);
    }
    private int damage(Entity source,Entity target,int requested,Hit.HitLook look,boolean directPlayerHit,Native950PrayerHit prayerHit,int animateDeadStyle,boolean restorationPortents) {return damage(source,target,requested,look,directPlayerHit,prayerHit,animateDeadStyle,restorationPortents,null);}
    private int damage(Entity source,Entity target,int requested,Hit.HitLook look,boolean directPlayerHit,Native950PrayerHit prayerHit,int animateDeadStyle,boolean restorationPortents,java.util.function.BooleanSupplier accepted) {
        if(target instanceof NPC&&Native950BossCombat.fight((NPC)target)!=null)return accepted!=null?0:Native950BossCombat.damageEncounter(this,source,(NPC)target,requested,look,directPlayerHit);
        int soulSplitDamage=prayerHit==null?Math.max(0,requested):prayerHit.requestedDamage(requested),targetHpBefore=target.getHitpoints();
        if(source instanceof Player&&target instanceof NPC){
            Player player=(Player)source;
            if(!Native950WarriorsGuild.allowsDamage(player,(NPC)target,look)||!Native950ChargePack.combatUse(player,directPlayerHit&&(prayerHit==null||prayerHit.internalChargeEligible)))return 0;
            if(prayerHit!=null)prayerHit.capturePrayerState(player);
            if(prayerHit!=null)soulSplitDamage=Native950GodMode.scaleOutgoing(player,Native950KingBlackDragon.outgoing(player,(NPC)target,soulSplitDamage));
            requested=Native950GodMode.scaleOutgoing(player,Native950KingBlackDragon.outgoing(player,(NPC)target,requested));
            if(prayerHit!=null&&prayerHit.onslaught)Native950Onslaught.personalDamage(player,(NPC)target,Math.min(3000,Math.max(0,requested)));
        }
        if(target instanceof NPC){
            NPC npc=(NPC)target;
            // Ability damage37193225: store Haunted before Vulnerability and add it afterwards.
            int haunted=prayerHit!=null&&source instanceof Player?prayerHit.hauntedBonus((Player)source,npc,requested):0;
            requested=(int)Math.min(Integer.MAX_VALUE,(long)Native950TargetModifiers.damageTaken(npc,requested)+haunted);
            if(prayerHit!=null)soulSplitDamage=(int)Math.min(Integer.MAX_VALUE,(long)Native950TargetModifiers.damageTaken(npc,soulSplitDamage)+prayerHit.hauntedPrayerBonus(haunted));
            if(prayerHit!=null)prayerHit.restorationDamage(requested);
            if(source instanceof Player){
                requested=Native950QuestHooks.damage((Player)source,npc,requested,look);
                requested=Native950DgPuzzleGhosts.damage(npc,requested);
                // Soul Split keeps the pre-cap personal snapshot, including overkill and target immunity.
                if(prayerHit==null||!prayerHit.capExempt)requested=Math.min(3000,requested);
            }
        }
        if(target instanceof Player){Native950InternalArmour.hit((Player)target);Native950ChargePack.combatUse((Player)target,false);}
        if(target instanceof Player)requested=Native950ArchaeologyRelicEffects.deathWard((Player)target,requested); // BIG8P2 archaeology: Death Ward relic
        if(target instanceof Player)requested=Native950Hellhound.absorb((Player)target,source,requested,rolls);
        // Animate Dead is the final flat reduction, after the familiar's absorbed share.
        // Only the ordinary/boss typed PvM routers supply a style; typeless, poison,
        // reflected, self and hard/instant-kill paths keep the explicit -1 exclusion.
        if(target instanceof Player&&!(source instanceof Player)&&animateDeadStyle>=0){
            double reduced=Native950AnimateDead.incoming((Player)target,requested*10.0,animateDeadStyle);
            if(reduced!=requested*10.0)requested=Native950CombatUnits.engine(reduced,rolls.round());
        }
        if(target instanceof NPC)requested=Native950SlayerFinishingBlows.damage(source,(NPC)target,requested); // SKILLS11P2 slayer: finishing blows hold the creature at its last unit
        if(source instanceof Player&&target instanceof NPC&&look==Hit.HitLook.MAGIC_DAMAGE
                &&Native950AchievementFaladorEasy.healWizard((Player)source,(NPC)target,requested))return 0;
        int damage=Math.max(0,Math.min(target.getHitpoints(),requested));
        if(target instanceof Player&&restorationPortents)damage=Native950DefensiveEffects.beforePlayerDamage(source,(Player)target,damage);
        if(accepted!=null&&!accepted.getAsBoolean())return 0;
        target.setHitpoints(target.getHitpoints()-damage);
        // Count the committed hit, not attempted damage or the net HP change after a portent heal.
        if(target instanceof Player)Native950ConstitutionRestoration.damageResolved((Player)target,damage,source);
        if(target instanceof Player)Native950Reprisal.damageResolved((Player)target,damage);
        if(source instanceof Player&&target instanceof NPC)Native950RuneMetrics.damage((Player)source,damage);
        Hit queued=new Hit(source,damage,look,0);target.getNextHits().add(queued);
        if(prayerHit!=null&&prayerHit.critical&&damage>0)queued.setCriticalMark();
        Native950BossHitDisplay.mark(queued,damage==0?Native950BossHitDisplay.Kind.BLOCKED:look==Hit.HitLook.MELEE_DAMAGE?Native950BossHitDisplay.Kind.MELEE:
                look==Hit.HitLook.RANGE_DAMAGE?Native950BossHitDisplay.Kind.RANGED:look==Hit.HitLook.MAGIC_DAMAGE?Native950BossHitDisplay.Kind.MAGIC:
                look==Hit.HitLook.POISON_DAMAGE?Native950BossHitDisplay.Kind.POISON:look==Hit.HitLook.HEALED_DAMAGE?Native950BossHitDisplay.Kind.HEAL:Native950BossHitDisplay.Kind.TYPELESS);
        target.addHitBars();
        target.setAttackedBy(source);target.setAttackedByDelay(Utils.currentTimeMillis()+6000);if(source!=null)source.setAttackingDelay(Utils.currentTimeMillis());
        // Any hit dealt or taken keeps the adrenaline combat stance, on the tick clock rather than wall time.
        if(source instanceof Player)Native950Abilities.combatMark((Player)source);
        if(target instanceof Player)Native950Abilities.combatMark((Player)target);
        if(target instanceof Player)((Player)target).refreshHitPoints();
        if(damage>0){hits++;Player familiarOwner=source instanceof NPC?Native950Familiars.owner((NPC)source):null;
            target.addReceivedDamage(familiarOwner==null?source:familiarOwner,damage);}
        if(directPlayerHit&&damage>0&&source instanceof Player&&target instanceof NPC){
            Fighter fighter=fighters.get((NPC)target);
            if(fighter!=null)Native950InventionExperience.combat((Player)source,(NPC)target,fighter.profile.hp,damage,look);
        }
        if(prayerHit!=null)prayerHit.capture(targetHpBefore,soulSplitDamage);
        // Living-world bots fight all day; only hits involving a real player are worth a log line.
        if(!(source instanceof Player&&((Player)source).isBot())&&!(target instanceof Player&&((Player)target).isBot()))
            System.out.println("[Valthyron952] Melee hit "+(source==null?-1:source.getClientIndex())+" -> "+target.getClientIndex()+" damage="+damage+" hp="+target.getHitpoints());
        return damage;
    }
    /**
     * One ability-sourced hit outside the swing (a bleed tick, an extra or area hit). Credits the
     * fighter's ledger like a swing; a secondary creature that dies retires like a chinchompa
     * splash victim, while the primary target's death is left to the caller's own check.
     */
    int abilityHit(Player player,NPC npc,int damage,boolean primary) {
        return abilityHit(player,npc,damage,primary,Hit.HitLook.MELEE_DAMAGE,Native950CombatStyles.MELEE);
    }
    /** The same, painted and paid as the activating ability's own style (#9 ranged and magic rows). */
    int abilityHit(Player player,NPC npc,int damage,boolean primary,Hit.HitLook look,int style) {return abilityHit(player,npc,damage,primary,look,style,false,null);}
    int abilityDotHit(Player player,NPC npc,int damage,boolean primary,Hit.HitLook look,int style){return abilityHit(player,npc,damage,primary,look,style,true,null);}
    int abilityPassiveDotHit(Player player,NPC npc,int damage,boolean primary,Hit.HitLook look,int style,String effect){return abilityHit(player,npc,damage,primary,look,style,true,effect);}
    int abilityHit(Player player,NPC npc,int damage,boolean primary,Hit.HitLook look,int style,Native950AbilityBook.Ability ability){return abilityHit(player,npc,damage,primary,look,style,false,ability==null?null:ability.name);}
    int abilityHit(Player player,NPC npc,int damage,boolean primary,Hit.HitLook look,int style,Native950AbilityBook.Ability ability,boolean critical){return abilityHit(player,npc,damage,primary,look,style,false,ability==null?null:ability.name,critical);}
    int abilityHit(Player player,NPC npc,int damage,boolean primary,Hit.HitLook look,int style,Native950AbilityBook.Ability ability,boolean critical,Native950Magic.Spell spell){return abilityHit(player,npc,damage,primary,look,style,false,ability==null?null:ability.name,critical,spell);}
    int abilityHit(Player player,NPC npc,int damage,boolean primary,Hit.HitLook look,int style,Native950AbilityBook.Ability ability,boolean critical,Native950Magic.Spell spell,boolean procPrimary){return abilityHit(player,npc,damage,primary,look,style,false,ability==null?null:ability.name,critical,spell,Boolean.valueOf(procPrimary));}
    int abilityDotHit(Player player,NPC npc,int damage,boolean primary,Hit.HitLook look,int style,Native950AbilityBook.Ability ability){return abilityHit(player,npc,damage,primary,look,style,true,ability==null?null:ability.name);}
    static boolean dot(Native950AbilityBook.Ability a){return a.effect==Native950AbilityBook.Effect.BLEED||a.effect==Native950AbilityBook.Effect.BURN||(a.book==1&&a.row==8)||(a.book==5&&a.row==13)||(a.book==6&&a.row==172);}
    /** Death Mark is the explicitly authored100,000LP execution, separate from the ordinary30,000LP hit cap. */
    int cracklingHit(Player player,NPC npc,int damage,Hit.HitLook look,int style){return abilityHit(player,npc,damage,false,look,style,false,"Crackling");}
    int executionHit(Player player,NPC npc,int damage){return abilityHit(player,npc,damage,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY,false,"Death Mark");}
    int abilityDamage(Player player,NPC npc,int damage,Hit.HitLook look,int style,boolean dot,Native950PrayerHit prayerHit){return abilityDamage(player,npc,damage,look,style,dot,prayerHit,null);}
    private int abilityDamage(Player player,NPC npc,int damage,Hit.HitLook look,int style,boolean dot,Native950PrayerHit prayerHit,java.util.function.BooleanSupplier accepted){
        if(prayerHit!=null)prayerHit.internalChargeEligible=!dot;
        damage=(int)Math.min(Integer.MAX_VALUE,Math.floor(damage*Native950EkZekKil.outgoingMultiplier(player,npc,style,dot)));
        damage=(int)Math.min(Integer.MAX_VALUE,Math.floor(damage*Native950Warpbane.outgoingMultiplier(player,npc,dot))); // NECROFEATURES: Warpbane
        if(prayerHit==null||prayerHit.rampageEligible)damage=(int)Math.min(Integer.MAX_VALUE,Math.floor(damage*Native950MeleeWeaponSpecials.rampageDamage(player,style,dot)));
        if(prayerHit==null||!prayerHit.revengeCaptured)damage=(int)Math.min(Integer.MAX_VALUE,Math.floor(damage*Native950DefensiveAbilities.revengeMultiplier(player)));
        Native950AbilityLoadout l=dot?null:abilityLoadout(player,npc);
        damage=Native950RangedMagicAbilityExpansion.outgoing(player,npc,style,l==null?0:l.base,damage,false,dot);
        int prayerDamage=damage;
        if(prayerHit!=null)prayerHit.haunt(player,style);
        if(!dot&&Native950SlayerHelmet.applies(player,npc.getId(),style)){
            double rounding=rolls.round();
            damage=Native950SlayerHelmet.damage(player,npc.getId(),style,damage,false,rounding);
            prayerDamage=Native950SlayerHelmet.damage(player,npc.getId(),style,prayerDamage,false,rounding);
        }
        if(prayerHit!=null)prayerHit.requested(prayerDamage);
        int first=npc.getNextHits().size();int actual=damage(player,npc,damage,look,true,prayerHit,-1,true,accepted);markHits(npc,first,displayKind(style),false);
        if(style==Native950CombatStyles.MELEE)Native950AbyssalParasite.onMeleeDamage(player,npc,actual);
        return actual;
    }
    private int abilityHit(Player player,NPC npc,int damage,boolean primary,Hit.HitLook look,int style,boolean dot,String ability) {
        return abilityHit(player,npc,damage,primary,look,style,dot,ability,false);
    }
    private int abilityHit(Player player,NPC npc,int damage,boolean primary,Hit.HitLook look,int style,boolean dot,String ability,boolean critical) {
        return abilityHit(player,npc,damage,primary,look,style,dot,ability,critical,null);
    }
    private int abilityHit(Player player,NPC npc,int damage,boolean primary,Hit.HitLook look,int style,boolean dot,String ability,boolean critical,Native950Magic.Spell spell) {
        return abilityHit(player,npc,damage,primary,look,style,dot,ability,critical,spell,null);
    }
    private int abilityHit(Player player,NPC npc,int damage,boolean primary,Hit.HitLook look,int style,boolean dot,String ability,boolean critical,Native950Magic.Spell spell,Boolean capturedPrimary) {return abilityHit(player,npc,damage,primary,look,style,dot,ability,critical,spell,capturedPrimary,null);}
    int guardedAbilityHit(Player player,NPC npc,int damage,Hit.HitLook look,int style,String ability,java.util.function.BooleanSupplier accepted){return accepted==null||!accepted.getAsBoolean()?0:abilityHit(player,npc,damage,false,look,style,false,ability,false,null,Boolean.TRUE,accepted);}
    private int abilityHit(Player player,NPC npc,int damage,boolean primary,Hit.HitLook look,int style,boolean dot,String ability,boolean critical,Native950Magic.Spell spell,Boolean capturedPrimary,java.util.function.BooleanSupplier accepted) {
        owned();Fighter fighter=fighters.get(npc);
        if(fighter!=null&&fighter.fight!=null)return Native950BossCombat.abilityHit(this,fighter,player,damage,look,style,dot,primary,ability,critical,spell,capturedPrimary,accepted);
        if(player==null||player.isDead()||player.hasFinished()||!player.isActive()||!access.player(player)||player.getPlane()!=npc.getPlane()||fighter==null||npc.isDead()||npc.hasFinished()||!access.npc(npc)||!player.getControlerManager().canHit(npc))return 0;
        if(!ordinaryAdmission(fighter,player)||accepted!=null&&!accepted.getAsBoolean())return 0;
        if("Crackling".equals(ability))Native950Ingenuity.consume(player);
        Native950PrayerHit prayerHit=new Native950PrayerHit();
        prayerHit.critical=critical;prayerHit.capExempt="Death Mark".equals(ability);prayerHit.rampageEligible=!"Crackling".equals(ability);
        prayerHit.revengeCaptured=dot&&style==Native950CombatStyles.NECROMANCY&&"Bloat".equals(ability);
        prayerHit.onslaught=!dot&&"Onslaught".equals(ability);
        int actual=abilityDamage(player,npc,damage,look,style,dot,prayerHit,accepted);swings++;
        if(actual>0)fighter.credit(player,style,actual);
        boolean procPrimary=capturedPrimary==null?primary||npc==engagedTarget(player):capturedPrimary.booleanValue();
        Native950RangedMagicWeaponSpecials.afterHit(player,npc,style,critical,procPrimary,dot,ability,actual,this,rolls);
        if(!dot&&style==Native950CombatStyles.MAGIC&&spell!=null){Native950AbilityBook.Ability row=Native950AbilityBook.byName(ability);
            Native950AncientMagicks.afterHit(this,player,npc,spell,actual,row!=null&&Native950AbilityExpansion.basic(row),procPrimary,rolls.unit());}
        if(primary&&!dot){Native950JawsOfTheAbyss.onDamagingBasic(player,npc,Native950AbilityBook.byName(ability),actual);Native950MeleeWeaponSpecials.afterPersonalHit(player,npc,Native950WeaponSpecials.named(ability),prayerHit.restorationDamage(),actual);}
        prayerHit.apply(player,npc,actual,style);
        Native950NecromancyAbilityExpansion.onDamage(player,npc,actual,this,style);
        if(!dot)Native950DgRingCombat.onHit(player,npc,actual,style,this);Native950NecromancyRings.hit(player,style,actual,dot,rolls);Native950BloodNecklace.onHit(player,npc,actual,dot,this); // NECROFEATURES: Soul Spring, blood necklace
        if(!dot)Native950WeaponPoison.onHit(player,npc,actual,this); // SKILLS11 herblore: ability hits proc weapon poison too
        if(fighter.target==null){fighter.target=player;npc.setNative950CombatEngaged(true);}
        fighter.retaliating=true;
        if(npc.isDead())npcDied(fighter,targets.get(player)==fighter?player:null);
        else if(actual>0&&!npc.isDead()&&fighter.profile.blockAnimation()>=0)npc.setNextAnimation(new Animation(fighter.profile.blockAnimation()));
        return actual;
    }
    /** The primary target first, then up to {@code extra} other live registered creatures within one tile of the player (a 3x3). */
    java.util.List<NPC> areaTargets(Player player,NPC target,int extra) {
        owned();java.util.List<NPC> out=new ArrayList<>();out.add(target);
        for(Fighter other:new ArrayList<>(fighters.values())) {
            if(out.size()>=1+extra)break;
            NPC npc=other.npc;
            if(npc==target||npc.isDead()||npc.hasFinished()||!access.npc(npc))continue;
            if(npc.getPlane()!=player.getPlane()||other.respawnAt>0||other.returning)continue;
            if(other.fight!=null?!Native950BossCombat.admits(other.fight,player):!ordinaryAdmission(other,player))continue;
            if(distanceToFootprint(player,npc,other.profile.size)>1)continue;
            if(!player.getControlerManager().canHit(npc))continue;
            out.add(npc);
        }
        return out;
    }
    /**
     * Up to {@code extra} further live registered creatures within {@code radius} tiles OF THE
     * TARGET, the target itself first (Ricochet: "2 nearby targets within a 5 square radius of the
     * primary target"; Dragon Breath: "a 3x3 square centred on the target"). Like
     * {@link #areaTargets} it never steals a creature another player is fighting.
     */
    java.util.List<NPC> chainTargets(Player player,NPC target,int extra,int radius) {
        owned();java.util.List<NPC> out=new ArrayList<>();out.add(target);
        for(Fighter other:new ArrayList<>(fighters.values())) {
            if(out.size()>=1+extra)break;
            NPC npc=other.npc;
            if(npc==target||npc.isDead()||npc.hasFinished()||!access.npc(npc))continue;
            if(npc.getPlane()!=player.getPlane()||other.respawnAt>0||other.returning)continue;
            if(other.fight!=null?!Native950BossCombat.admits(other.fight,player):!ordinaryAdmission(other,player))continue;
            if(distanceToFootprint(target,npc,other.profile.size)>radius)continue;
            if(!player.getControlerManager().canHit(npc))continue;
            out.add(npc);
        }
        return out;
    }
    /** Valid, registered targets around a fixed ability ground tile; never steals another player's fight. */
    java.util.List<NPC> targetsAt(Player player,WorldTile center,int maximum,int radius){
        owned();java.util.List<NPC> out=new ArrayList<NPC>();if(center==null||maximum<=0||radius<0)return out;
        for(Fighter f:new ArrayList<Fighter>(fighters.values())){
            NPC n=f.npc;if(n.isDead()||n.hasFinished()||!access.npc(n)||n.getPlane()!=center.getPlane()||f.respawnAt>0||f.returning)continue;
            if((f.fight!=null?!Native950BossCombat.admits(f.fight,player):!ordinaryAdmission(f,player))||distanceToFootprint(center,n,f.profile.size)>radius||!player.getControlerManager().canHit(n))continue;
            out.add(n);if(out.size()>=maximum)break;
        }return out;
    }
    /** Where a recovered arrow, bolt or thrown weapon lands: the tile under the creature. */
    static WorldTile groundTile(NPC npc) {
        return new WorldTile(npc.getCoordFaceX(npc.getSize()),npc.getCoordFaceY(npc.getSize()),npc.getPlane());
    }
    /**
     * A chinchompa "explodes in a 3x3 area around its target", damaging up to nine further
     * creatures for 90 %-110 % of the damage (Chinchompa (weapon)). Only registered, idle or
     * already-engaged creatures of this player are hit; the explosion never steals another
     * player's fight and never awakens an encounter the loop is not already running.
     */
    void explode(Fighter source,Player player,NPC target,int primary) {
        int extra=0;
        for(Fighter other:new ArrayList<>(fighters.values())) {
            if(extra>=Native950RangedFormulas.CHINCHOMPA_EXTRA_TARGETS)break;
            NPC npc=other.npc;
            if(other==source||npc.isDead()||!access.npc(npc))continue;
            if(npc.getPlane()!=target.getPlane()||other.respawnAt>0||other.returning)continue;
            if(other.fight!=null?!Native950BossCombat.admits(other.fight,player):!ordinaryAdmission(other,player))continue;
            if(distanceToFootprint(target,npc,other.profile.size)>1
                    &&distanceToFootprint(npc,target,target.getSize())>1)continue;
            if(!player.getControlerManager().canHit(npc))continue;
            int splash=Native950RangedFormulas.chinchompaSplash(primary,rolls.unit());
            int actual=damage(player,npc,splash,Hit.HitLook.RANGE_DAMAGE);swings++;
            extra++;
            if(actual>0)other.credit(player,Native950CombatStyles.RANGED,actual);
            // The thrower is fighting the primary target, so a splash kill retires only this
            // creature; never touch the player's own encounter through stop(player).
            if(npc.isDead()){
                npcDied(other,null);
                player.getPackets().sendGameMessage("You defeat the "+other.profile.name+".");
                continue;
            }
            // An idle creature that takes the splash turns on the thrower, like any other hit.
            if(other.fight!=null)Native950BossCombat.aggress(other.fight,player);
            else if(other.target==null){other.target=player;npc.setNative950CombatEngaged(true);}
            other.retaliating=true;
            if(actual>0&&other.profile.blockAnimation()>=0)npc.setNextAnimation(new Animation(other.profile.blockAnimation()));
        }
    }
    /** Passive damage has attribution/XP and death handling, but no attack, prayer or weapon procs. */
    int reactionHit(Player player,NPC npc,int requested,Hit.HitLook look){
        return reactionHit(player,npc,requested,look,false);
    }
    int reactionHit(Player player,NPC npc,int requested,Hit.HitLook look,boolean abyssal){
        owned();Fighter f=fighters.get(npc);
        if(player==null||npc==null||requested<=0||f==null||!player.isNative950()||player.isDead()||player.hasFinished()
                ||!player.isActive()||!access.player(player)||npc.isDead()||npc.hasFinished()||!access.npc(npc)
                ||player.getPlane()!=npc.getPlane()||!player.getControlerManager().canHit(npc))return 0;
        if(f.fight!=null)return Native950BossCombat.reactionHit(this,f,player,requested,look,abyssal);
        if(!ordinaryAdmission(f,player))return 0;
        Native950PrayerHit prayerHit=new Native950PrayerHit();prayerHit.onlySoulSplit();prayerHit.requested(requested);
        int actual=damage(player,npc,requested,look,false,prayerHit);
        if(actual>0)f.credit(player,Native950CombatStyles.MELEE,actual);
        prayerHit.apply(player,npc,actual,Native950CombatStyles.MELEE);
        if(abyssal)Native950AbyssalParasite.onSpikeDamage(player,npc,actual);
        if(npc.isDead())npcDied(f,targets.get(player)==f?player:null);
        return actual;
    }
    /** Fixed-base true bleed: usual bleed modifiers/attribution, without provoking an idle spread target. */
    int parasiteHit(Player player,NPC npc,int requested){
        owned();Fighter f=fighters.get(npc);
        if(player==null||npc==null||requested<=0||f==null||!player.isNative950()||player.isDead()||player.hasFinished()
                ||!player.isActive()||!access.player(player)||npc.isDead()||npc.hasFinished()||!access.npc(npc)
                ||player.getPlane()!=npc.getPlane()||!player.getControlerManager().canHit(npc))return 0;
        if(f.fight!=null)return Native950BossCombat.parasiteHit(this,f,player,requested);
        if(!ordinaryAdmission(f,player))return 0;
        int damage=(int)Math.min(Integer.MAX_VALUE,Math.floor(requested*Native950DefensiveAbilities.revengeMultiplier(player)));
        damage=Native950RangedMagicAbilityExpansion.outgoing(player,npc,Native950CombatStyles.MELEE,0,damage,false,true);
        Native950PrayerHit prayerHit=new Native950PrayerHit();prayerHit.haunt(player,Native950CombatStyles.MELEE);prayerHit.requested(damage);
        int actual=damage(player,npc,damage,Hit.HitLook.MELEE_DAMAGE,false,prayerHit);
        if(actual>0)f.credit(player,Native950CombatStyles.MELEE,actual);
        prayerHit.apply(player,npc,actual,Native950CombatStyles.MELEE);
        if(npc.isDead())npcDied(f,targets.get(player)==f?player:null);
        return actual;
    }
    private static int incomingStyle(Hit.HitLook look){return look==Hit.HitLook.MELEE_DAMAGE?Native950CombatStyles.MELEE:
            look==Hit.HitLook.RANGE_DAMAGE?Native950CombatStyles.RANGED:look==Hit.HitLook.MAGIC_DAMAGE?Native950CombatStyles.MAGIC:-1;}
    /** Reprisal returns committed HP loss, without rolling accuracy or applying ability-power
     * bonuses again. Target modifiers and the final 30,000LP cap stay in the shared damage path. */
    int reprisalHit(Player player,NPC npc,int requested,int style){
        owned();Fighter fighter=npc==null?null:fighters.get(npc);
        if(player==null||fighter==null||requested<=0||style<0||style>3||!player.isNative950()
                ||player.getNative950Combat()!=this||player.isDead()||player.hasFinished()||!player.isActive()
                ||!access.player(player)||npc.isDead()||npc.hasFinished()||!access.npc(npc)
                ||player.getPlane()!=npc.getPlane()||fighter.respawnAt>0||fighter.returning
                ||!Native950QuestNpcs.visible(player,npc)||!access.rangedReach(player,npc,15)
                ||!player.getControlerManager().canHit(npc))return 0;
        if(fighter.fight!=null)return Native950BossCombat.reprisalHit(this,fighter,player,requested,style);
        if(!ordinaryAdmission(fighter,player))return 0;
        Native950PrayerHit prayerHit=new Native950PrayerHit();prayerHit.requested(requested);
        int first=npc.getNextHits().size();
        int actual=damage(player,npc,requested,attackLook(style),false,prayerHit);
        markHits(npc,first,displayKind(style),false);
        if(actual>0)fighter.credit(player,style,actual);
        prayerHit.apply(player,npc,actual,style);
        Native950NecromancyAbilityExpansion.onDamage(player,npc,actual,this,style);
        if(fighter.target==null){fighter.target=player;npc.setNative950CombatEngaged(true);}
        fighter.retaliating=true;
        if(npc.isDead())npcDied(fighter,player);
        return actual;
    }
    void reflectDefensive(Player player,NPC npc,double lp){Fighter f=fighters.get(npc);if(f==null||npc.isDead()||!available(player,npc))return;damage(player,npc,Native950CombatUnits.engine(lp,rolls.round()),Hit.HitLook.REFLECTED_DAMAGE,false);if(npc.isDead())npcDied(f,player);}
    void npcDied(Fighter fighter,Player player) {
        if(fighter.fight!=null){Native950BossCombat.npcDied(this,fighter,player,true);return;}
        if(fighter.respawnAt>0)return; // Scheduled/AoE and primary hit paths can observe the same death.
        NPC npc=fighter.npc;Native950StormShards.clear(npc);Native950AbyssalParasite.onDeath(this,npc);Native950EkZekKil.targetGone(npc);Native950TargetModifiers.clear(npc);Native950NecromancyAbilityExpansion.resetNpc(npc);
        // Combat experience is paid here, once, by each contributor's share of the life points.
        for(Map.Entry<Player,int[]> credit:fighter.creditedDamage.entrySet())
            for(int style=0;style<credit.getValue().length;style++)
                if(credit.getValue()[style]>0)
                    rewards.kill(credit.getKey(),npc,fighter.profile.hp,credit.getValue()[style],style);
        clearDeadAttackerReferences(fighter);
        fighter.creditedDamage.clear();
        // A chinchompa splash may kill a creature nobody was fighting; it still dies and respawns.
        for(Map.Entry<Player,Fighter> e:new ArrayList<>(targets.entrySet()))if(e.getValue()==fighter){
            Native950Onslaught.targetDied(e.getKey(),npc);releaseAction(e.getKey());
        }
        fighter.target=null;fighter.attacking=false;fighter.retaliating=false;fighter.approachTicks=0;fighter.followFailures=0;
        npc.resetWalkSteps();npc.setNative950CombatEngaged(true);
        npc.setNative950DeathVisible(true);npc.setNextAnimation(new Animation(fighter.profile.deathAnim));
        fighter.hideAt=tick+Math.max(fighter.profile.deathTicks,fighter.profile.deathAnimationTicks);
        fighter.respawnAt=fighter.hideAt+fighter.profile.respawnTicks;kills++;
        Player credited=npc.getMostDamageReceivedSourcePlayer();
        if(credited!=null){Native950DefensiveAbilities.killed(credited);Native950InventionCombatPerks.onNpcDeath(credited,npc);rewards.death(npc,credited);} // BIG8 invention: Ruthless/Looting/Scavenging
        if(player!=null)player.getPackets().sendGameMessage("You defeat the "+fighter.profile.name+".");
        if(credited==null||!credited.isBot())System.out.println("[Valthyron952] Melee death npc="+npc.getIndex()+" id="+npc.getId()+" respawnIn="+(fighter.respawnAt-tick)+" ticks");
    }
    /** Ability recoil uses the same life-sign/death policy as NPC damage, without a legacy death task. */
    int abilitySelfHit(Player player,int requested){
        owned();if(player==null||player.isDead()||player.hasFinished()||!access.player(player))return 0;
        int actual=damage(player,player,requested,Hit.HitLook.REGULAR_DAMAGE);
        if(player.isDead())playerDied(player);return actual;
    }
    /** Onslaught37167706 recoil may be blocked by Barricade and may revive through life signs,
     * but cannot activate restoration portents. Constitution damage accounting still sees the hit. */
    int onslaughtSelfHit(Player player,int requested){
        owned();if(player==null||player.isDead()||player.hasFinished()||!access.player(player)||requested<=0)return 0;
        if(Native950DefensiveAbilities.effectRemaining(player,10)>0)requested=0;
        int actual=damage(player,player,requested,Hit.HitLook.REGULAR_DAMAGE,false,null,-1,false);
        if(player.isDead()){Native950Onslaught.cancel(player);playerDied(player);}
        else Native950CombatPrayer.redemption(player,actual);
        return actual;
    }
    /**
     * BOSSES KBD: one encounter-script hit on a player, through the same defensive-ability, damage and death
     * path as a creature's basic swing. {@code prayers} applies the ordinary protection/deflect rules of
     * {@code style}; a script that resolves its own protection (dragonfire) passes false. {@code strike}
     * is false for damage over time, which neither blocks nor provokes auto-retaliate.
     *
     * @return the damage dealt, or -1 when the hit could not land (either side gone)
     */
    int scriptedNpcHit(NPC npc,Player player,int damage,int style,boolean prayers,Hit.HitLook look,boolean strike) {
        return scriptedNpcHit(npc,player,damage,style,prayers,look,strike,false);
    }
    /** Only callers which actually checked accuracy may allow dodge; scripted guaranteed hits keep their contract. */
    int scriptedNpcHit(NPC npc,Player player,int damage,int style,boolean prayers,Hit.HitLook look,boolean strike,boolean accuracyChecked) {
        owned();Fighter fighter=fighters.get(npc);
        if(fighter==null||player==null||!available(player,npc)||player.isDead()||npc.isDead())return -1;
        if(accuracyChecked&&Native950NecromancyAbilityExpansion.dodgeChance(player)>0&&Native950NecromancyAbilityExpansion.dodge(player,true,rolls.unit())){
            int result=dodgedHit(npc,player);if(strike)Native950SmithingSpikes.attacked(this,player,npc,style);resumeOrdinaryRetaliation(player,fighter);return result;
        }
        damage=Native950TargetModifiers.damageDealt(npc,damage);
        damage=(int)Math.floor(damage*Native950EkZekKil.incomingMultiplier(player,npc));
        int reflected=0;
        if(prayers){
            damage=Native950CombatPrayer.npcDamage(npc,style,damage);
            reflected=Native950CombatPrayer.reflected(player,style,damage,rolls.unit());
            damage=Native950CombatPrayer.protectionOnly(player,style,damage);
        }
        damage=Native950DefensiveAbilities.ordinary(player,npc,damage,style,prayers,look!=Hit.HitLook.REFLECTED_DAMAGE&&look!=Hit.HitLook.POISON_DAMAGE);
        // Fortitude and the defensive ring still apply when an encounter owns protection itself.
        // Match the boss path: primary reduction and defensives precede these final reductions.
        damage=Native950DgRingCombat.reduce(player,Native950Fortitude.reduce(player,damage));
        if(strike){
            damage=Native950MeleeAbilityExpansion.incoming(player,npc,damage);
            damage=Native950NecromancyAbilityExpansion.incoming(player,damage,true,1);
            damage=Native950Abilities.incoming(player,damage);
        }
        damage=Native950SerenSpells.incoming(player,damage);
        double spirit=Native950SpiritShields.incoming(player,damage*10.0,false);
        if(spirit!=damage*10.0)damage=Native950CombatUnits.engine(spirit,rolls.round());
        int hitIndex=player.getNextHits().size();
        int animateDeadStyle=look==Hit.HitLook.POISON_DAMAGE||look==Hit.HitLook.REFLECTED_DAMAGE?-1:style;
        int actual=damage(npc,player,damage,look,true,null,animateDeadStyle);
        // Snake (Mos Le'Harmless) infobox poisonous 30. The hit is life points, so the engine
        // poison starts at 3. Ape Atoll's poisonous figure is unpublished, so it is not applied.
        if(actual>0&&npc.getId()==4343&&player.getPoison()!=null)player.getPoison().makePoisoned(3);
        // SKILLS11P2 smithing: an actual attack attempt (hit, miss, block or dodge), never a passive DoT.
        if(strike)Native950SmithingSpikes.attacked(this,player,npc,style);
        if(strike)Native950BloodNecklace.damaged(player,npc,actual,this); // NECROFEATURES: blood necklace when damaged
        if(look==Hit.HitLook.MELEE_DAMAGE||look==Hit.HitLook.RANGE_DAMAGE||look==Hit.HitLook.MAGIC_DAMAGE||look==Hit.HitLook.UNBLOCKABLE_MAGIC_DAMAGE)Native950LunarCombat.vengeance(this,player,npc,actual);
        Native950DivinationPortents.reflect(this,player,npc); // SKILLS11P2 divination: portent of degradation opponent damage
        if(style==Native950CombatStyles.NECROMANCY&&player.getNextHits().size()>hitIndex)Native950BossHitDisplay.mark(player.getNextHits().get(hitIndex),actual==0?Native950BossHitDisplay.Kind.BLOCKED:Native950BossHitDisplay.Kind.NECROMANCY);
        if(reflected>0){damage(player,npc,reflected,Hit.HitLook.REFLECTED_DAMAGE);if(npc.isDead())npcDied(fighter,targets.get(player)==fighter?player:null);}
        if(player.isDead()){playerDied(player);Native950DivinationPortents.reflect(this,player,npc);return actual;} // SKILLS11P2 divination: sign/portent of death target damage after the revive
        Native950CombatPrayer.redemption(player,actual);
        if(!strike)return actual;
        Loadout gear;try{gear=loadouts.get(player);}catch(IllegalArgumentException unsupported){gear=null;}
        if(actual>0&&gear!=null&&player.getNextAnimation()==null)player.setNextAnimation(new Animation(gear.blockAnimation));
        resumeOrdinaryRetaliation(player,fighter);
        return actual;
    }
    private void resumeOrdinaryRetaliation(Player player,Fighter fighter){
        if(player==null||fighter==null||Native950DefensiveAbilities.ceasing(player)||fighter.outOfSupplies
                ||!player.getCombatDefinitions().isAutoRetaliate()||player.getActionManager().hasSkillWorking()
                ||Native950QuestScene.active(player))return;
        Fighter current=targets.get(player);
        if(current!=null&&current!=fighter&&current.target==player&&(current.attacking||current.retaliating)&&!current.npc.isDead())return;
        if(fighter.target!=null&&fighter.target!=player&&!sharedArea(player,fighter.npc))return;
        if(current!=fighter){targets.put(player,fighter);Native950MeleeAbilityExpansion.targetChanged(player,fighter.npc);}
        if(fighter.target==null)fighter.target=player;
        if(fighter.target!=player)return;
        fighter.attacking=true;
        player.resetWalkSteps();
        player.setRouteEvent(null);
        player.setNextFaceEntity(fighter.npc);
    }
    /** A dodge publishes an attempted attack without invoking damage-triggered defences, reflects or healing. */
    int dodgedHit(NPC source,Player player){
        if(player==null||player.isDead()||player.hasFinished()||!access.player(player))return -1;
        Hit hit=new Hit(source,0,Hit.HitLook.MISSED,0);player.getNextHits().add(hit);
        Native950BossHitDisplay.mark(hit,Native950BossHitDisplay.Kind.DODGED);player.addHitBars();
        player.setAttackedBy(source);player.setAttackedByDelay(Utils.currentTimeMillis()+6000);
        if(source!=null)source.setAttackingDelay(Utils.currentTimeMillis());
        Native950Abilities.combatMark(player);return 0;
    }
    void playerDied(Player player) {playerDied(player,false,false);}
    private void playerDied(Player player,boolean bypassImmortality,boolean bypassLifeSigns) {
        if(deadPlayers.containsKey(player))return;
        kingBlackDragon.forget(player);
        if(!bypassImmortality&&Native950DefensiveAbilities.revive(player)){Native950BossCombat.playerRevived(player);return;}
        if(Native950BKezalamSanctum.revive(player,bypassImmortality||bypassLifeSigns)){Native950BossCombat.playerRevived(player);return;} // BOSSES10 kezalam: Sanctum of Rebirth Divine Protection revive / Icthlarin rescue (wiki "Divine Protection")
        if(!bypassLifeSigns&&Native950LifeSigns.revive(player)){Native950BossCombat.playerRevived(player);return;}
        if(Native950BNakatraDeath.revive(player)){Native950BossCombat.playerRevived(player);return;} // BOSSES10 nakatra: Sanctum of Rebirth Divine Protection (normal mode revives on the spot)
        if(Native950BAmascut.revive(player,bypassImmortality&&bypassLifeSigns)){Native950BossCombat.playerRevived(player);return;} // BOSSAUTH zamorak: Amascut normal-mode Divine Protection revives on the spot (Transcript:Divine Protection); full instant kills are not revived
        // The one policy point every lethal path reaches (round 4). It still delegates item custody
        // to Native950DeathLedger unchanged; what it adds is the death log line and the record of
        // whether this death earned Death's office, which this path never used to ask for.
        String itemOutcome=Native950Death.commit(player,false);
        Native950Dungeoneering.onPlayerDeath(player);
        // Retribution / Wrath: the dying player's last blast on the creatures around them.
        for(Fighter other:new ArrayList<>(fighters.values())) {
            int blast=Native950CombatPrayer.deathDamage(player,other.npc,rolls.unit());
            if(blast<=0||!player.getControlerManager().canHit(other.npc))continue;
            damage(player,other.npc,blast,Hit.HitLook.REGULAR_DAMAGE);
            if(other.npc.isDead())npcDied(other,null);
        }
        player.getPrayer().closeAllPrayers();
        if(player.getPoison()!=null)player.getPoison().reset();
        stop(player);player.resetWalkSteps();player.setRouteEvent(null);player.setNextForceMovement(null);
        player.setNextAnimation(new Animation(Native950CombatAnimations.deathAnimation()));player.lock(PLAYER_RESPAWN_TICKS);
        deadPlayers.put(player,tick+PLAYER_RESPAWN_TICKS);
        // r6 vitals: wiki "Death (mechanic)" - "A message in the chat box informs the player: Oh dear, you are dead!"
        player.getPackets().sendGameMessage("Oh dear, you are dead!");player.getPackets().sendGameMessage(itemOutcome);
    }
    public WorldTile trainingTile() {
        owned();
        java.util.List<Fighter> choices=new ArrayList<>(fighters.values());
        choices.sort((a,b)->Integer.compare(a.npc.getIndex(),b.npc.getIndex()));
        for(Fighter fighter:choices) {
            if(fighter.npc.isDead() || fighter.target!=null)continue;
            for(WorldTile tile:Native950MeleeReach.contactTiles(fighter.npc,fighter.profile.size))
                if(access.clear(tile))return tile;
        }
        return null;
    }
    public String status() {owned();return "fighters="+fighters.size()+", unavailableTypes="+unavailableDefinitions.size()+", engaged="+targets.size()+", swings="+swings+", damagingHits="+hits+", kills="+kills+", respawns="+respawns;}
    /** The shared Lumbridge respawn hub; Player.sendDeath's native branch now recovers here too. */
    static WorldTile respawnTile(){return new WorldTile(Native950Death.RESPAWN);}
    boolean available(Player player,NPC npc) {
        return player!=null&&player.getClientProfile()==ClientProfile.NATIVE_950&&access.player(player)&&access.npc(npc)
                &&player.isActive()&&!player.hasFinished()&&!player.isDead()&&!player.isLocked()&&!player.isNative950ForceMovementActive()
                &&!npc.hasFinished()&&!npc.isCantInteract()&&player.getPlane()==npc.getPlane()
                &&player.getControlerManager().canHit(npc)
                &&Native950TutorialIsland.mayAttack(player,npc)
                &&Native950QuestNpcs.visible(player,npc); // QUESTS100: a creature this player cannot see (another player's private NPC) is neither a target nor an attacker
    }
    private void owned(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Native melee state belongs to its world thread");}
    private static int distance(WorldTile a,WorldTile b){return Math.max(Math.abs(a.getX()-b.getX()),Math.abs(a.getY()-b.getY()));}
    /**
     * Red, bronze, iron, steel, mithril, adamant and rune dragons are drawn on the ground under them.
     * Part of the cache size is that pit, so a strict free-footprint test refuses the fight.
     */
    static boolean standsOnScenery(int npcId) {
        switch(npcId) {
            case 53: case 1590: case 1591: case 1592: case 5363: case 21135: case 21136: return true;
            default: return false;
        }
    }
    /** One tile off the dragon's body, with a clear line to it. Used when the body itself is not a walkable floor. */
    static boolean sceneryContact(Entity from,Entity body) {
        NPC dragon=from instanceof NPC&&standsOnScenery(((NPC)from).getId())?(NPC)from
                :body instanceof NPC&&standsOnScenery(((NPC)body).getId())?(NPC)body:null;
        if(dragon==null||from==null||body==null)return false;
        Entity other=dragon==from?body:from;
        return other.getPlane()==dragon.getPlane()&&distanceToFootprint(other,dragon,dragon.getSize())==1
                &&other.clipedProjectile(dragon,false);
    }
    static int distanceToFootprint(WorldTile point,WorldTile origin,int size) {
        int dx=Math.max(0,Math.max(origin.getX()-point.getX(),point.getX()-(origin.getX()+size-1)));
        int dy=Math.max(0,Math.max(origin.getY()-point.getY(),point.getY()-(origin.getY()+size-1)));
        return Math.max(dx,dy);
    }
    /**
     * Melee weapons (and bare hands) fight on the cache-derived retail contract; every other
     * combat class keeps the existing generic profile path untouched.
     */
    static Loadout loadout(Player player) {
        if(!Native950CombatAnimations.verifyCache() || !Native950Hits.verifyCache())
            throw new IllegalStateException("Native melee requires the verified 950 animation and hit definitions");
        Native950MeleeLoadout melee=Native950MeleeLoadout.of(player);
        // r6 combatmath: the defence figure a Loadout carries is the worn RS3 armour (param 2870, Hit
        // chance "armour rating"); the 2009scape crush-defence sum is gone from the live path (D12).
        if(melee!=null)
            return new Loadout(melee.accuracy(melee.main),(int)Math.round(melee.loadoutDamage(melee.main)),
                    (int)Math.floor(melee.gear.armour),melee.main.speed,melee.main.attackAnimation,melee.main.blockAnimation,
                    null,melee);
        // Ranged weapons fight on the same cache-derived retail contract (reports/ranged.md).
        Native950RangedLoadout ranged=Native950RangedLoadout.of(player);
        if(ranged!=null)
            return new Loadout(ranged.accuracy(),(int)Math.round(ranged.loadoutDamage(ranged.main)),
                    (int)Math.floor(ranged.gear.armour),ranged.main.speed,ranged.main.attackAnimation,
                    ranged.main.blockAnimation,null,null,ranged);
        return Native950CombatStyles.loadout(player);
    }
    static final class Loadout {
        final int attackBonus,strengthBonus,defenceBonus,speed,attackAnimation,blockAnimation;
        final Native950CombatStyles.Profile profile;
        /** Present for melee weapons and bare hands; null for every other combat class. */
        final Native950MeleeLoadout melee;
        /** Present for ranged weapons; null for every other combat class. */
        final Native950RangedLoadout ranged;
        Loadout(int attackBonus,int strengthBonus,int defenceBonus,int speed,int attackAnimation,int blockAnimation){
            this(attackBonus,strengthBonus,defenceBonus,speed,attackAnimation,blockAnimation,null);
        }
        Loadout(int attackBonus,int strengthBonus,int defenceBonus,int speed,int attackAnimation,int blockAnimation,Native950CombatStyles.Profile profile){
            this(attackBonus,strengthBonus,defenceBonus,speed,attackAnimation,blockAnimation,profile,null);
        }
        Loadout(int attackBonus,int strengthBonus,int defenceBonus,int speed,int attackAnimation,int blockAnimation,Native950CombatStyles.Profile profile,Native950MeleeLoadout melee){
            this(attackBonus,strengthBonus,defenceBonus,speed,attackAnimation,blockAnimation,profile,melee,null);
        }
        Loadout(int attackBonus,int strengthBonus,int defenceBonus,int speed,int attackAnimation,int blockAnimation,Native950CombatStyles.Profile profile,Native950MeleeLoadout melee,Native950RangedLoadout ranged){
            this.profile=profile;this.melee=melee;this.ranged=ranged;
            if(speed<1)throw new IllegalArgumentException("Melee speed must be positive");
            this.attackBonus=attackBonus;this.strengthBonus=strengthBonus;this.defenceBonus=defenceBonus;this.speed=speed;this.attackAnimation=attackAnimation;this.blockAnimation=blockAnimation;
        }
        /** The combat style this loadout trains, for the on-kill experience ledger. */
        int style(){
            if(melee!=null)return Native950CombatStyles.MELEE;
            if(ranged!=null)return Native950CombatStyles.RANGED;
            return profile==null?Native950CombatStyles.MELEE:profile.style;
        }
        String costRefusal(Player player){
            if(ranged!=null)return ranged.costRefusal(player);
            return profile==null?null:profile.costRefusal(player);
        }
    }
    interface Rewards {void hit(Player player,NPC npc,int damage);default void hit(Player player,NPC npc,int damage,Loadout gear){hit(player,npc,damage);}void death(NPC npc,Player owner);
        /** Melee experience is paid once per kill, by the share of the creature's life points. */
        default void kill(Player player,NPC npc,int maxEngineHp,int damage){}
        /** The same, for the style that removed those life points. Merge round 2: ONE kill entry
         * for all four styles - a second, parallel Necromancy ledger pays Necromancy twice or, if
         * the per-hit path is switched off first, nothing at all. */
        default void kill(Player player,NPC npc,int maxEngineHp,int damage,int style){kill(player,npc,maxEngineHp,damage);}}
    interface Loadouts {Loadout get(Player player);}
    interface Rolls {boolean accurate(long attack,long defence);int damage(int maximum);
        /** Uniform sample in [0,1] for the retail auto-attack window; 1.0 is the deterministic maximum. */
        default double unit(){return 1.0;}
        /** r6 combatmath: uniform sample in [0,1] for the life-point -> engine-HP rounding of a hit
         * ({@link Native950CombatUnits#engine}). The default 1.0 always rounds down, the pre-r6 floor, so
         * pinned test rolls keep their exact values; the live rolls draw it. */
        default double round(){return 1.0;}
        /** r6 combatmath: true with probability {@code chance} (an RS3 hit chance). The default goes through
         * {@link #accurate} so a pinned test roll that forces every hit or every miss keeps doing so. */
        default boolean hits(double chance){return accurate(Math.round(Math.max(0.0,Math.min(1.0,chance))*1000000L),1000000L);}}
    interface Access {void activate(NPC npc);boolean player(Player player);boolean npc(NPC npc);boolean clear(WorldTile tile);default boolean clear(WorldTile tile,int size){return clear(tile);}boolean reach(Entity from,Entity to);default boolean rangedReach(Player from,NPC to,int range){return reach(from,to);}default boolean npcRangedReach(NPC from,Player to,int range){return reach(from,to);}default Iterable<Player> players(){return java.util.Collections.emptyList();}default boolean meleeReach(Player from,NPC to,int range){return reach(from,to);}boolean approach(Player player,NPC npc);default boolean approachRange(Player player,NPC npc,int range){return false;}default boolean follow(NPC npc,WorldTile target){return false;}}
    private static final class LiveRolls implements Rolls {
        public boolean accurate(long a,long d){return ThreadLocalRandom.current().nextDouble()<Rs2CombatFormula.hitChance(a,d);}
        public int damage(int maximum){return maximum<=0?0:ThreadLocalRandom.current().nextInt(maximum+1);}
        public double unit(){return ThreadLocalRandom.current().nextDouble();}
        public double round(){return ThreadLocalRandom.current().nextDouble();}
        public boolean hits(double chance){return ThreadLocalRandom.current().nextDouble()<chance;}
    }
    private static final class LiveAccess implements Access {
        public void activate(NPC npc){npc.enableNative950Movement();}
        public boolean player(Player player){return World.getPlayers().get(player.getIndex())==player&&player.getRealChannel()!=null&&player.getRealChannel().isActive();}
        public boolean npc(NPC npc){return npc!=null&&World.getNPCs().get(npc.getIndex())==npc;}
        public boolean clear(WorldTile tile){return Native950MeleeReach.clearFootprint(tile,1);}
        public boolean clear(WorldTile tile,int size){return Native950MeleeReach.clearFootprint(tile,size);}
        public boolean reach(Entity a,Entity b){return Native950MeleeReach.canReach(a,b);}
        public Iterable<Player> players(){return World.getPlayers();}
        public boolean npcRangedReach(NPC from,Player to,int range){return from.getPlane()==to.getPlane()
                &&distanceToFootprint(to,from,from.getSize())>0
                &&distanceToFootprint(to,from,from.getSize())<=range&&from.clipedProjectile(to,false);}
        /** Melee range 1 includes the diagonals; halberd-type range 2 hits over small obstacles. */
        public boolean meleeReach(Player p,NPC n,int range){
            if(range<=1&&!Native950BossCombat.scriptedPlacement(n))
                return Native950MeleeReach.canReachAdjacent(p,n)||sceneryContact(p,n);
            return rangedReach(p,n,range);
        }
        public boolean rangedReach(Player p,NPC n,int range){return p.getPlane()==n.getPlane()
                &&distanceToFootprint(p,n,n.getSize())>0&&distanceToFootprint(p,n,n.getSize())<=range
                &&p.clipedProjectile(n,false);}
        public boolean follow(NPC npc,WorldTile target){
            npc.resetWalkSteps();
            if(npc.getFreezeDelay()>=Utils.currentTimeMillis() || npc.isCantFollowUnderCombat())return true;
            //910's intelligent path uses EntityStrategy for a footprint and FixedTileStrategy for home.
            // The basic variant stops adjacent to home and may stop diagonally outside950 melee reach.
            npc.calcFollow(target,npc.getRun()?2:1,true,true);
            return npc.hasWalkSteps() || (target instanceof Entity?reach(npc,(Entity)target):npc.matches(target));
        }
        public boolean approach(Player player,NPC npc){
            // A wall may make the closest side unreachable even though another side is open.
            // Try each collision-valid side in distance order; RouteFinder buffers are consumed
            // immediately, before another route request can replace them.
            java.util.List<WorldTile> sides=Native950MeleeReach.contactTiles(npc,npc.getSize());
            if(Native950BossCombat.scriptedPlacement(npc)||standsOnScenery(npc.getId())&&sides.isEmpty()){int size=npc.getSize();for(int x=-1;x<=size;x++)for(int y=-1;y<=size;y++){if(x>=0&&x<size&&y>=0&&y<size)continue;WorldTile side=npc.transform(x,y,0);if(clear(side))sides.add(side);}}
            sides.sort((a,b)->Integer.compare(distance(player,a),distance(player,b)));
            player.resetWalkSteps();
            for(WorldTile side:sides){
                int count=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),1,new FixedTileStrategy(side.getX(),side.getY()),false);
                if(count<0||RouteFinder.lastIsAlternative())continue;
                int[] xs=RouteFinder.getLastPathBufferX(),ys=RouteFinder.getLastPathBufferY();int remaining=32;
                for(int step=count-1;step>=0&&remaining>0;step--){if(!player.addWalkSteps(xs[step],ys[step],remaining,true))break;remaining=32-player.getWalkSteps().size();}
                if(player.hasWalkSteps()||reach(player,npc))return true;
            }
            return false;
        }
        /**
         * QUESTS10 the-blood-pact: an attacker whose weapon reaches further than contact, when no contact side can be walked to
         * (the target stands across water or a chasm), walks to the nearest reachable tile within that range with a clear shot.
         */
        public boolean approachRange(Player player,NPC npc,int range){
            if(range<=1||player.getPlane()!=npc.getPlane())return false;
            int size=npc.getSize();java.util.List<WorldTile> tiles=new java.util.ArrayList<>();
            for(int dx=-range;dx<size+range;dx++)for(int dy=-range;dy<size+range;dy++){
                WorldTile t=npc.transform(dx,dy,0);int d=distanceToFootprint(t,npc,size);
                if(d>0&&d<=range&&clear(t)&&npc.clipedProjectile(t,false))tiles.add(t);
            }
            tiles.sort((a,b)->Integer.compare(distance(player,a),distance(player,b)));
            player.resetWalkSteps();
            int tries=0;
            for(WorldTile t:tiles){
                if(player.matches(t))return true;
                if(++tries>24)break;
                int count=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),1,new FixedTileStrategy(t.getX(),t.getY()),false);
                if(count<0||RouteFinder.lastIsAlternative())continue;
                int[] xs=RouteFinder.getLastPathBufferX(),ys=RouteFinder.getLastPathBufferY();int remaining=32;
                for(int step=count-1;step>=0&&remaining>0;step--){if(!player.addWalkSteps(xs[step],ys[step],remaining,true))break;remaining=32-player.getWalkSteps().size();}
                if(player.hasWalkSteps())return true;
            }
            return false;
        }
    }
    static final class Fighter {
        final NPC npc;Native950NpcCombatProfile profile;final WorldTile home;
        Native950BossFight fight;
        /** Damage each player has removed this life, per combat style, for the on-kill share.
         * Merge round 2: this is the ONLY combat-experience ledger; every style is keyed here. */
        final Map<Player,int[]> creditedDamage=new IdentityHashMap<>();
        int life;Player target;boolean attacking,retaliating,returning,outOfSupplies;int approachTicks,followFailures;long nextAttack,hideAt,respawnAt;
        Fighter(NPC npc,Native950NpcCombatProfile profile){this.npc=npc;this.profile=profile;home=new WorldTile(npc);}
        void credit(Player player,int style,int damage){
            if(style<0||style>3)return;
            int[] had=creditedDamage.get(player);
            if(had==null && creditedDamage.size()>=(fight==null?16:200))return; // bounded ledger; single combat needs one entry
            if(had==null){had=new int[4];creditedDamage.put(player,had);}
            had[style]+=damage;
        }
    }
}
