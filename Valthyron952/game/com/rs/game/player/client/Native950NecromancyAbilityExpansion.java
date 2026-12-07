package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.game.player.client.Native950AbilityBook.Effect;
import com.rs.game.player.client.Native950OffensiveAbilities.Strike;
import java.util.*;
import java.io.InputStream;
import java.security.MessageDigest;

/** Revision-950 Necromancy book (enum 16973), including shared-row commands and incantations.
 * Mechanics and source links: reports/necromancy-abilities-2026-09-23.md.
 * All transient combat state belongs to the player session; only learned talents and combat XP persist. */
public final class Native950NecromancyAbilityExpansion {
    public static final int BOOK=29, ENUM=16973;
    private static final Object KEY=new Object(), MARK=new Object(), HAUNT=new Object(), BONES=new Object();
    private static Object verified;
    private Native950NecromancyAbilityExpansion(){}
    private static Ability row(int row,int struct,String name,int kind,int level,int cd,int cost,int gain,boolean self,int min,int max){
        return new Ability(BOOK,row,struct,name,kind,level,cd,cost,gain,0,self,false,false,min,max,Effect.EXTERNAL,0,0,0,0,0,0,0,0,0);
    }
    private static final List<Ability> ALL=Collections.unmodifiableList(Arrays.asList(
        row(1,48293,"Necromancy",0,1,0,0,90,false,90,110),
        row(2,48296,"Touch of Death",1,13,24,0,90,false,90,110),
        row(3,48297,"Finger of Death",2,8,0,600,0,false,270,330),
        row(4,48302,"Conjure Skeleton Warrior",2,2,0,0,0,true,0,0),
        row(5,48298,"Soul Sap",1,54,9,0,90,false,90,110),
        row(6,48299,"Soul Strike",2,54,0,0,0,false,135,165),
        row(7,48301,"Volley of Souls",2,66,0,0,0,false,135,165),
        row(8,48304,"Conjure Putrid Zombie",2,40,50,0,0,true,0,0),
        row(9,48306,"Conjure Vengeful Ghost",2,40,0,0,0,true,0,0),
        row(10,48308,"Bloat",2,48,0,200,0,false,135,165),
        row(11,48309,"Blood Siphon",2,36,75,0,0,false,0,0),
        row(12,48311,"Spectral Scythe",2,62,25,100,0,false,72,88),
        row(13,48314,"Death Skulls",4,28,100,600,0,false,225,275),
        row(14,48324,"Living Death",4,76,150,1000,0,true,0,0),
        row(15,33965,"Conjure Undead Army",2,99,0,0,0,true,0,0),
        row(16,31820,"Conjure Phantom Guardian",2,70,0,0,0,true,0,0),
        row(101,48325,"City of Um Teleport",2,24,0,0,0,true,0,0),
        row(102,48328,"Life Transfer",2,76,75,0,0,true,0,0),
        row(103,48326,"Lesser Bone Shield",2,25,0,0,0,true,0,0),
        row(104,48327,"Greater Bone Shield",2,73,0,0,0,true,0,0),
        row(105,48329,"Threads of Fate",2,44,75,0,0,true,0,0),
        row(106,48330,"Invoke Death",2,80,6,0,0,true,0,0),
        row(107,48331,"Darkness",2,86,0,0,0,true,0,0),
        row(108,48332,"Split Soul",2,92,100,0,0,true,0,0),
        row(109,49072,"Invoke Lord of Bones",2,78,0,0,0,true,0,0),
        row(110,49390,"Ungael Teleport",2,75,0,0,0,true,0,0)
    ));
    public static List<Ability> abilities(){return ALL;}
    public static boolean owns(Ability a){return a!=null&&a.book==BOOK;}
    public static Ability ability(int row){for(Ability a:ALL)if(a.row==row)return a;return null;}
    /** Classic permits the split Incantations panel; callers must also validate that input surface. */
    public static boolean incantation(Ability a){return a!=null&&a.book==BOOK&&a.row>=101&&a.row<=110&&ability(a.row)==a;}
    private static final class State {
        int necrosis,souls,volley,scytheStage,lastScythe,boneShield,lifeTransferDamage;long scytheUntil,scytheCooldownUntil,livingUntil,threadsUntil,deathUntil,darknessUntil,splitUntil,bonesUntil,lastCombat,lifeTransferAt;
        final List<Dot> dots=new ArrayList<Dot>();final List<Bounce> bounces=new ArrayList<Bounce>();Siphon siphon;
        boolean recursive;
    }
    private static State state(Player p){Object v=p.getTemporaryAttributtes().get(KEY);if(v instanceof State)return (State)v;State s=new State();s.boneShield=(int)Math.min(2,Native950AbilityUnlocks.counter(p,"necro_bone_shield"));p.getTemporaryAttributtes().put(KEY,s);return s;}
    private static long clock(Player p){return Native950Abilities.clock(p);}
    public static void reset(Player p){
        Native950UndeadArmy.close(p);
        p.getTemporaryAttributtes().remove(KEY);
        Native950NecromancyWeaponEffects.reset(p);
        for(int entry:BUFFS)Native950BuffBar.clear(p,entry);
        Native950BuffBar.necromancyCounts(p,0,0,0,false);
    }
    private static final int[] BUFFS={Native950BuffBar.NECROSIS,Native950BuffBar.RESIDUAL_SOUL,
        Native950BuffBar.SKELETON,Native950BuffBar.ZOMBIE,Native950BuffBar.GHOST,Native950BuffBar.PHANTOM,
        Native950BuffBar.LIVING_DEATH,Native950BuffBar.BONE_SHIELD,Native950BuffBar.THREADS,
        Native950BuffBar.DEATH_INVOCATION,Native950BuffBar.DARKNESS,Native950BuffBar.SPLIT_SOUL,
        Native950BuffBar.LORD_OF_BONES,Native950BuffBar.SPECTRAL_SCYTHE,Native950BuffBar.BLOOD_SIPHON};
    public static int necrosis(Player p){return state(p).necrosis;}
    public static int souls(Player p){return state(p).souls;}
    static int takeNecrosis(Player p){State s=state(p);int n=s.necrosis;s.necrosis=0;return n;}
    static int takeSouls(Player p){State s=state(p);int n=s.souls;s.souls=0;return n;}
    public static int fingerCost(int stacks){return Math.max(0,600-100*Math.min(6,Math.max(0,stacks)));}
    public static int soulCapacity(Player p){Item off=p.getEquipment().getItem(Equipment.SLOT_SHIELD);ItemDefinitions d=off==null?null:Native950CacheItems.definition(off.getId());return d!=null&&d.getCSOpcode(8928,0)==48397?5:3;}
    static void gainSouls(Player p,int amount){State s=state(p);s.souls=Math.min(soulCapacity(p),s.souls+Math.max(0,amount));s.lastCombat=clock(p);}
    static void gainNecrosis(Player p,int amount){State s=state(p);s.necrosis=Math.min(12,s.necrosis+Math.max(0,amount));s.lastCombat=clock(p);}
    public static boolean livingDeath(Player p){return state(p).livingUntil>clock(p);}
    public static void basicAttack(Player p){State s=state(p);s.lastCombat=clock(p);if(livingDeath(p))gainNecrosis(p,2);}
    private static int scythe(Player p){State s=state(p);if(s.scytheUntil<=clock(p))s.scytheStage=0;return s.scytheStage+1;}
    public static int cost(Player p,Ability a){if(a.row==3)return fingerCost(necrosis(p));if(a.row==12)return scythe(p)*100;return a.cost;}
    public static int cooldown(Player p,Ability a){
        if(a.row==13&&livingDeath(p))return 17;
        if(a.row==12)return scythe(p)==1?25:(int)Math.max(0,state(p).scytheCooldownUntil-clock(p));
        if(a.row==4&&Native950Conjures.active(p,0))return 25;
        if(a.row==16&&Native950Conjures.active(p,3))return 15;
        if((a.row==8&&Native950Conjures.active(p,1))||(a.row==9&&Native950Conjures.active(p,2)))return 0;
        return a.cooldown;
    }
    public static int overrideRemaining(Player p,Ability a,int value){return a.row==8&&Native950Conjures.active(p,1)||a.row==12&&scythe(p)>1?0:value;}
    private static int spirit(Ability a){return a.row==4?0:a.row==8?1:a.row==9?2:a.row==16?3:-1;}
    private static String talentFor(Player p,Ability a){int spirit=spirit(a);if(spirit>=0)return Native950Conjures.active(p,spirit)?new String[]{"command_skeleton","command_zombie","command_ghost","command_phantom"}[spirit]:new String[]{"skeleton","zombie","ghost","phantom"}[spirit];
        switch(a.row){case 12:return "scythe";case 15:return "army";case 102:return "life_transfer";case 104:return "greater_shield";case 105:return "threads";case 106:return "invoke_death";case 107:return "darkness";case 108:return "split_soul";default:return null;}}
    public static String refusal(Player p,Ability a){
        if(!owns(a))return null;
        if(Native950NecromancyWeaponSpecials.owns(a))return Native950NecromancyWeaponSpecials.refusal(p,a);
        if(a.row==107&&Native950AnimateDead.active(p))return "You already have another aspect active.";
        if((a.row==103||a.row==104)&&state(p).boneShield!=0)return null;
        if((a.row==106||a.row==108)&&!Native950Conjures.hasSiphon(p))return "Equip a Necromancy siphon to cast "+a.name+".";
        if(a.row==5&&!Native950Conjures.hasConduit(p))return "Soul Sap requires a Necromancy conduit in your off hand.";
        String talent=talentFor(p,a);if(talent!=null&&!unlocked(p,talent))return "Learn "+displayTalent(talent)+" at the Well of Souls first.";
        if(a.row==109&&!Native950AbilityUnlocks.has(p,"necro_lord_of_bones"))return "Read an Invoke Lord of Bones incantation codex first.";
        int index=spirit(a);
        if(index>=0){if(!Native950Conjures.hasConduit(p))return "Equip a conduit to conjure or command spirits.";
            if(Native950Conjures.active(p,index)){String command=Native950Conjures.commandRefusal(p,index);if(command!=null)return command;int level=index==0?20:index==3?80:60;if(p.getSkills().getLevelForXp(Skills.NECROMANCY)<level)return "You need Necromancy level "+level+" to command that spirit.";
                if(index==1){Native950MeleeCombat c=p.getNative950Combat();if(c==null||c.engagedTarget(p)==null)return "You need a combat target to command that spirit.";}
            }else return Native950Conjures.refusal(p,Native950Conjures.SPIRITS.get(index));}
        if(a.row==15)return Native950Conjures.armyRefusal(p);
        if(a.row==6&&souls(p)<1)return "Soul Strike requires a residual soul. Use Soul Sap first.";
        if(a.row==7&&souls(p)<2)return "Volley of Souls requires at least two residual souls.";
        if(a.row==102){if(Native950Conjures.activeCount(p)==0)return "You do not have any active spirits.";if(p.getHitpoints()<=lifeTransferDamage(p))return "You need more life points to survive Life Transfer.";}
        if(a.row==101||a.row==110){String boss=Native950BossHooks.teleportRefusal(p,null);if(boss!=null)return boss;} // BOSSES C0 H31: the Necromancy teleport spells
        if((a.row==101||a.row==110)&&(p.isLocked()||!p.getControlerManager().processMagicTeleport(destination(a))))return "You cannot teleport from here.";
        for(Item cost:runes(a))if(Native950Nexus.held(p,cost.getId())<cost.getAmount())return "You need "+cost.getAmount()+" "+cost.getName()+" to cast "+a.name+".";
        return null;
    }
    public static Item[] runes(Ability a){
        int[] n;switch(a.row){case 101:case 110:n=new int[]{5,0,0,0};break;case 103:n=new int[]{5,5,0,0};break;case 104:n=new int[]{10,10,5,0};break;case 105:n=new int[]{5,2,1,0};break;case 106:n=new int[]{5,2,2,1};break;case 107:n=new int[]{40,20,10,5};break;case 102:case 108:n=new int[]{10,5,2,1};break;case 109:n=new int[]{8,6,2,1};break;default:return new Item[0];}
        List<Item> out=new ArrayList<Item>();for(int i=0;i<n.length;i++)if(n[i]>0)out.add(new Item(55337+i,n[i]));return out.toArray(new Item[out.size()]);
    }
    public static boolean spendCost(Player p,Ability a){
        if((a.row==103||a.row==104)&&state(p).boneShield!=0)return true;
        if((a.row==103||a.row==104)&&Native950NecromancyCape.saveBoneShieldRunes(p))return true; // SKILLS11P2 necromancy: master cape 10% rune save
        Item[] in=runes(a);return in.length==0||Native950Skilling.exchange(p,in,new Item[0]);
    }
    /** The same enum row changes its native struct when a spirit or Scythe recast is active. */
    public static int visualStructure(Player p,Ability a){
        if(a.row==12)return a.struct+scythe(p)-1;
        int index=spirit(a);if(index<0||!Native950Conjures.active(p,index))return a.struct;
        return index==0?48303:index==1?48305:index==2?48307:32342;
    }
    public static int animation(Player p,Ability a){
        int struct=a.struct;if(a.row==12)struct+=scythe(p)-1;
        if(spirit(a)>=0&&Native950Conjures.active(p,spirit(a)))return -1;
        int animation=RS3GeneralRequirementMap.getMap(struct).getIntValue(2914);if(animation==0)animation=RS3GeneralRequirementMap.getMap(struct).getIntValue(2535);return animation==0?-1:animation;
    }
    public static void activated(Player p,Ability a,NPC target){
        State s=state(p);s.lastCombat=clock(p);
        Native950NecromancyWeaponEffects.activated(p,a);
        if(Native950NecromancyWeaponSpecials.owns(a)){Native950NecromancyWeaponSpecials.activated(p,a);return;}
        switch(a.row){case 1:basicAttack(p);break;case 2:gainNecrosis(p,4);if(livingDeath(p))Native950Abilities.gainAdrenaline(p,60);break;
            case 3:if(s.necrosis>=6)Native950AchievementEvents.mark(p,3385,0);s.necrosis=Math.max(0,s.necrosis-6);break;case 6:s.souls=Math.max(0,s.souls-1);break;
            case 7:s.volley=s.souls;s.souls=0;break;
            case 12:s.lastScythe=scythe(p);if(s.lastScythe==1)s.scytheCooldownUntil=clock(p)+25;s.scytheStage=s.lastScythe==1&&unlocked(p,"scythe2")?1:s.lastScythe==2&&unlocked(p,"scythe3")?2:0;s.scytheUntil=clock(p)+25;break;default:break;}
        // Accepted self-casts must publish their timers in the same transaction as their rune cost.
        refreshBuffs(p,s);
    }
    public static double multiplier(Player p,Ability a,NPC npc){return a.row==1?Native950NecromancyWeaponEffects.beforeBasicDamage(p,Native950CombatStyles.NECROMANCY):a.row==3&&livingDeath(p)?1.5:1;}
    public static double criticalBonus(Player p,Ability a){return 0;}
    public static Integer primaryDamage(Player p,Ability a,NPC target,double base,double chance,double prayer,double critical,int level,Native950MeleeCombat.Rolls rolls){
        return primaryDamage(p,a,target,base,chance,prayer,critical,level,rolls,Native950InventionCombatPerks.precise(p));
    }
    static Integer primaryDamage(Player p,Ability a,NPC target,double base,double chance,double prayer,double critical,int level,Native950MeleeCombat.Rolls rolls,double precise){
        if(Native950NecromancyWeaponSpecials.owns(a)){int[] window=Native950NecromancyWeaponSpecials.currentWindow(p,a);return Native950OffensiveAbilities.hit(base,chance,rolls.unit(),rolls.unit(),critical,level,window[0],window[1],1,prayer,rolls.round(),Native950Hexes.criticalDamageBonus(target,Native950CombatStyles.NECROMANCY)+Native950CombatRings.criticalDamage(p,target),precise);}
        if(a.row==11)return 0;
        if(a.row!=12)return null;
        int stage=scythe(p),min=stage==1?72:stage==2?180:225,max=stage==1?88:stage==2?220:275;
        double multiplier=stage==3?missingHealthMultiplier(target.getHitpoints(),target.getMaxHitpoints()):1;
        return Native950OffensiveAbilities.hit(base,chance,rolls.unit(),rolls.unit(),critical,level,min,max,multiplier,prayer,rolls.round(),Native950Hexes.criticalDamageBonus(target,Native950CombatStyles.NECROMANCY)+Native950CombatRings.criticalDamage(p,target),precise);
    }
    public static double missingHealthMultiplier(int current,int maximum){return 1+Math.max(0,Math.min(1,1-current/(double)Math.max(1,maximum)));}
    public static boolean self(Player p,Ability a){
        State s=state(p);int xp=a.row==102?118:a.row==105?107:a.row==106?157:a.row==107?178:a.row==109?168:0;if(xp>0)p.getSkills().addXp(Skills.NECROMANCY,xp);int spirit=spirit(a);if(spirit>=0){
            if(Native950Conjures.active(p,spirit))Native950Conjures.command(p,spirit);else Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(spirit));return true;}
        switch(a.row){
            case 14:s.livingUntil=clock(p)+50;Native950OffensiveAbilities.resetCooldown(p,BOOK,2);Native950OffensiveAbilities.resetCooldown(p,BOOK,13);return true;
            case 15:Native950Conjures.army(p);return true;
            case 101:case 110:teleport(p,destination(a));Native950AchievementEvents.mark(p,a.row==101?3392:3433,0);return true;
            // One tick is inferred from the current Wiki-linked recording; the delayed hit and
            // lethal intervening-damage interaction are explicit in Life Transfer rev37189186.
            case 102:s.lifeTransferDamage=lifeTransferDamage(p);s.lifeTransferAt=clock(p)+1;return true;
            case 103:case 104:s.boneShield=s.boneShield==0?(a.row==103?1:2):0;Native950AbilityUnlocks.setCounter(p,"necro_bone_shield",s.boneShield);if(s.boneShield!=0)p.getSkills().addXp(Skills.NECROMANCY,s.boneShield==1?44:132);p.sendMessage(s.boneShield==0?"Bone Shield deactivated.":"Bone Shield activated.");return true;
            case 105:s.threadsUntil=clock(p)+11;return true;
            case 106:s.deathUntil=clock(p)+20;return true;
            case 107:s.darknessUntil=Math.min(clock(p)+6000,Math.max(clock(p),s.darknessUntil)+1200);return true;
            case 108:s.splitUntil=clock(p)+34;return true;
            case 109:s.bonesUntil=clock(p)+100;return true;
            default:return false;
        }
    }
    public static WorldTile destination(Ability a){return a.row==101?new WorldTile(1038,1760,1):new WorldTile(5796,6436,2);}
    private static void teleport(Player p,WorldTile tile){p.stopAll();if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);p.resetWalkSteps();p.setRouteEvent(null);p.setNextWorldTile(tile);p.getControlerManager().magicTeleported(com.rs.game.player.content.Magic.MAGIC_TELEPORT);}
    static int lifeTransferDamage(Player p){return p.getSkills().getLevelForXp(Skills.HITPOINTS)*5;}
    public static int boneShieldTier(Player p){int mode=state(p).boneShield;if(mode==0)return 0;return p.getSkills().getLevelForXp(Skills.NECROMANCY)*(mode==1?25:50)/100+(Native950NecromancyWeaponEffects.fortifiedBonesReady(p)?15:0);}
    static boolean lesserBoneShield(Player p){return state(p).boneShield==1;}
    public static boolean payBoneShield(Player p){int mode=state(p).boneShield;return mode>0&&spendCostForShield(p,ability(mode==1?103:104));}
    private static boolean spendCostForShield(Player p,Ability a){boolean paid=Native950NecromancyCape.saveBoneShieldRunes(p)||Native950Skilling.exchange(p,runes(a),new Item[0]);if(paid)p.getSkills().addXp(Skills.NECROMANCY,a.row==103?44:132);return paid;} // SKILLS11P2 necromancy: master cape 10% rune save
    /** Called before hit effects or mitigation. Guaranteed-hit scripts and PvP are ineligible. */
    static boolean darknessActive(Player p){Object value=p==null?null:p.getTemporaryAttributtes().get(KEY);return value instanceof State&&((State)value).darknessUntil>clock(p);}
    public static double dodgeChance(Player p){return p==null?0:Native950NecromancyArmour.dodgeChance(p,darknessActive(p));}
    public static boolean dodge(Player p,boolean accuracyEligible,double roll){return p!=null&&accuracyEligible&&Native950NecromancyArmour.succeeds(dodgeChance(p),roll);}
    public static int incoming(Player p,int damage,boolean core,double roll){return Native950Conjures.incoming(p,damage,core);}
    public static boolean splitSoul(Player p){return state(p).splitUntil>clock(p);}
    public static boolean redirectSoulSplit(Player p,NPC target,int heal,Native950MeleeCombat combat){if(!splitSoul(p))return false;if(state(p).recursive)return true;if(heal>0)guardedHit(p,target,Math.min(1000,heal*4),combat);return true;}
    static boolean lordOfBones(Player p){return state(p).bonesUntil>clock(p);}
    static void shatter(Player p,NPC target){Object v=target.getTemporaryAttributtes().get(BONES);int stacks=v instanceof Integer?(Integer)v:0;target.getTemporaryAttributtes().put(BONES,Math.min(200,stacks+1));}
    /** Invoke Lord of Bones reduces armour rating by 0.2% per stack, before affinity/hit chance. */
    public static double armourMultiplier(NPC target){Object v=target.getTemporaryAttributtes().get(BONES);return 1-(v instanceof Integer?(Integer)v:0)*0.002;}
    private static long npcClock(Player p){return p.getNative950Combat()==null?clock(p):p.getNative950Combat().currentTick();}
    private static final class Haunt {final Player owner;final long until,epoch;final double base;final boolean vigour;Haunt(Player p,long until,double base,boolean vigour,long epoch){owner=p;this.until=until;this.base=base;this.vigour=vigour;this.epoch=epoch;}}
    static void haunt(Player p,NPC target,double base){haunt(p,target,base,false,0);}
    static void haunt(Player p,NPC target,double base,boolean vigour,long epoch){target.getTemporaryAttributtes().put(HAUNT,new Haunt(p,npcClock(p)+8,base,vigour,epoch));}
    public static int haunted(Player p,NPC target,int damage){Object v=target.getTemporaryAttributtes().get(HAUNT);if(!(v instanceof Haunt))return damage;Haunt h=(Haunt)v;if(h.until<=npcClock(p))return damage;
        boolean vigour=h.vigour&&Native950NecromancyWeaponEffects.nexusActive(h.owner,h.epoch);
        return damage+(int)Math.min(damage*(vigour?.15:.1),h.base*(vigour?.03:.02));}
    /** Conjures and Bloat retain the Necromancy style when checking an existing Death Mark. */
    public static void onDamage(Player p,NPC target,int actual,Native950MeleeCombat combat){
        onDamage(p,target,actual,combat,Native950CombatStyles.NECROMANCY);
    }
    public static void onDamage(Player p,NPC target,int actual,Native950MeleeCombat combat,int style){
        State s=state(p);if(s.recursive||actual<=0||style!=Native950CombatStyles.NECROMANCY)return;
        Object deadline=target.getTemporaryAttributtes().get(MARK);
        if(!(deadline instanceof Long))return;
        if(npcClock(p)>=(Long)deadline){target.getTemporaryAttributtes().remove(MARK);return;}
        if(executeEligible(target.getHitpoints(),target.getMaxHitpoints())){
            // Death Mark is a single 100,000-LP hit. Boss mitigation/immunity may let the target
            // survive; consume the mark before dispatch so that it cannot execute repeatedly.
            target.getTemporaryAttributtes().remove(MARK);
            boolean was=s.recursive;s.recursive=true;
            try{combat.executionHit(p,target,10000);}finally{s.recursive=was;}
        }
    }
    public static boolean executeEligible(int current,int max){return current>0&&current<3000&&(long)current*5<max;}
    private static int guardedHit(Player p,NPC target,int damage,Native950MeleeCombat combat){
        if(target==null||target.isDead()||target.hasFinished()||damage<0)return 0;State s=state(p);boolean was=s.recursive;s.recursive=true;
        try{return combat.abilityHit(p,target,damage,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY);}finally{s.recursive=was;}
    }
    private static boolean markAttack(Player p,NPC target){State s=state(p);boolean invoke=s.deathUntil>clock(p);if(invoke){s.deathUntil=0;mark(p,target,true);}return invoke;}
    private static void mark(Player p,NPC n,boolean invoke){if(invoke)n.getTemporaryAttributtes().put(MARK,npcClock(p)+1000);}
    /** Direct personal Necromancy hits can roll Deathdealer; conjures and DOTs only execute an
     * existing mark. Invoke Death remains its separately guaranteed, first-hit application. */
    private static void armourMark(Player p,NPC target,int actual,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        if(actual<=0||target==null||target.isDead()||target.hasFinished()||state(p).recursive)return;
        double chance=Native950NecromancyArmour.chance(p,false);
        if(chance>0&&Native950NecromancyArmour.succeeds(chance,rolls.unit())){mark(p,target,true);onDamage(p,target,actual,combat);}
    }
    /** Preserve this hit's critical mark through nested prayer hits and resolve its own target's
     * damage potential. The immediate caller retains the shared rolled-critical proc boundary. */
    private static int rolledHit(Player p,NPC target,Strike s,int min,int max,double multiplier,int extra,Native950MeleeCombat combat,Native950MeleeCombat.Rolls r){
        if(target==null||target.isDead()||target.hasFinished())return 0;
        double chance=s.hitChance(combat,p,target),window=r.unit(),critical=r.unit(),critChance=s.critChance-s.ringCriticalChance+Native950CombatRings.criticalChance(p,target);
        int beforeCriticals=Native950EclipsedSoul.pendingCriticals();
        double prayer=s.prayer/(s.ability.row==6&&s.ability.book==29?Math.max(1,s.flankingMultiplier):1);
        int damage=Native950OffensiveAbilities.hit(s.base,chance,window,critical,critChance,s.strength,min,max,multiplier,prayer,r.round(),Native950Hexes.criticalDamageBonus(target,Native950CombatStyles.NECROMANCY)+Native950CombatRings.criticalDamage(p,target),s.loadout==null?0:s.loadout.precise)+extra;
        int actual=combat.abilityHit(p,target,damage,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY,s.ability,Native950EclipsedSoul.pendingCriticals()>beforeCriticals);
        armourMark(p,target,actual,combat,r);
        Native950AbilityPresentation.impact(p,s.ability,target,s.animation,s.visualStruct);return actual;
    }
    public static boolean afterStrike(Player p,NPC target,Strike strike,int actual,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        Ability a=strike.ability;State s=state(p);long tick=clock(p);int volley=s.volley;
        // Bloat37076227 snapshots personal Revenge on the initial hit. Its later ticks
        // retain this value while the shared Bloat-dot transaction skips fresh Revenge.
        int bloatInitial=a.row==10?(int)Math.min(Integer.MAX_VALUE,Math.floor(strike.damage*Native950DefensiveAbilities.revengeMultiplier(p))):0;
        if(a.row!=11)armourMark(p,target,actual,combat,rolls);
        // Blood Siphon has no primary hit at cast time: its first drain applies the invocation.
        boolean invoke=a.row==11?s.deathUntil>tick:markAttack(p,target);
        if(a.row==11&&invoke)s.deathUntil=0;
        if(a.row==5&&actual>0)gainSouls(p,1);
        if(a.row==1)Native950NecromancyWeaponEffects.afterBasicHit(p,actual);
        if(Native950NecromancyWeaponSpecials.owns(a)){
            Native950NecromancyWeaponSpecials.onTarget(p,target,a);
            if(s.threadsUntil>tick){int[] window=Native950NecromancyWeaponSpecials.castWindow(p,a);for(NPC n:combat.chainTargets(p,target,4,4))if(n!=target){mark(p,n,invoke);rolledHit(p,n,strike,window[0],window[1],1,0,combat,rolls);Native950NecromancyWeaponSpecials.onTarget(p,n,a);}}
            return true;
        }
        if(a.row==6){if(strike.flankingMultiplier<=1){Native950BossCombat.applyStatus(p,target,Native950BossFight.StatusKind.STUN,5);Native950BossCombat.applyStatus(p,target,Native950BossFight.StatusKind.BIND,5);}for(NPC n:combat.chainTargets(p,target,9,1))if(n!=target){mark(p,n,invoke);rolledHit(p,n,strike,90,110,1,0,combat,rolls);}}
        if(a.row==7){for(int i=1;i<s.volley;i++)rolledHit(p,target,strike,135,165,1,0,combat,rolls);s.volley=0;}
        if(a.row==10)applyBloat(s,target,bloatInitial,tick,combat);
        if(a.row==11){s.siphon=new Siphon(target,strike,new WorldTile(p),tick+1,invoke,combat);Native950ChannelBar.start(p,a.name,9);}
        if(a.row==12){int stage=s.lastScythe;WorldTile center=p.transform(Integer.signum(target.getX()-p.getX()),Integer.signum(target.getY()-p.getY()),0);
            List<NPC> nearby=stage==1?combat.targetsAt(p,center,Integer.MAX_VALUE,1):combat.targetsAt(p,p,Integer.MAX_VALUE,2);
            for(NPC n:Native950MeleeAbilityExpansion.primaryFirst(target,nearby,stage==1?9:25)){
                mark(p,n,invoke);int dealt=actual;
                if(n!=target){int min=stage==1?72:stage==2?180:225,max=stage==1?88:stage==2?220:275;dealt=rolledHit(p,n,strike,min,max,stage==3?missingHealthMultiplier(n.getHitpoints(),n.getMaxHitpoints()):1,0,combat,rolls);}
                if(dealt>0&&stage<=2&&rolls.unit()<0.25)gainSouls(p,1);
            }}
        if(a.row==13){Bounce bounce=new Bounce(target,strike,deathSkullsBounces(p));if(scheduleBounce(p,bounce,tick,combat,rolls))s.bounces.add(bounce);}
        if(s.threadsUntil>tick&&(a.row==1||a.row==2||a.row==3||a.row==5||a.row==7||a.row==10)){
            // Strike.prayer already contains the cast's common multiplier, including Living Death.
            for(NPC n:combat.chainTargets(p,target,4,4))if(n!=target){mark(p,n,invoke);int dealt=rolledHit(p,n,strike,a.minPercent,a.maxPercent,1,0,combat,rolls);if(a.row==7)for(int i=1;i<volley;i++)rolledHit(p,n,strike,135,165,1,0,combat,rolls);if(a.row==1)Native950NecromancyWeaponEffects.afterBasicHit(p,dealt);if(a.row==5&&dealt>0)gainSouls(p,1);if(a.row==10)applyBloat(s,n,bloatInitial,tick,combat);}}
        return true;
    }
    public static void afterBasicAttack(Player p,NPC target,int actual,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        afterBasicAttack(p,target,actual,combat,rolls,null);
    }
    /** A primary's mitigated/overkill-capped damage is not a reusable roll. The combat owner
     * transports this activation's personal basic snapshot, including Death Spark, to impact. */
    public static void afterBasicAttack(Player p,NPC target,int actual,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls,Strike snapshot){
        armourMark(p,target,actual,combat,rolls);
        Native950NecromancyWeaponEffects.afterBasicHit(p,actual);
        boolean invoke=markAttack(p,target);
        if(snapshot!=null&&state(p).threadsUntil>clock(p)){
            Native950EclipsedSoul.takeCriticals();
            for(NPC n:combat.chainTargets(p,target,4,4))if(n!=target){mark(p,n,invoke);int dealt=rolledHit(p,n,snapshot,90,110,1,0,combat,rolls);Native950NecromancyWeaponEffects.afterBasicHit(p,dealt);}
            Native950AbilityExpansion.critical(p,Native950CombatStyles.NECROMANCY,Native950EclipsedSoul.takeCriticals());
        }
    }
    static void clearDotsOn(Player p,NPC target){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);if(v instanceof State)for(Dot d:((State)v).dots)if(d.target==target)d.left=0;}
    public static void resetNpc(NPC target){target.getTemporaryAttributtes().remove(MARK);target.getTemporaryAttributtes().remove(HAUNT);target.getTemporaryAttributtes().remove(BONES);}
    private static void applyBloat(State s,NPC target,int initial,long tick,Native950MeleeCombat combat){for(Iterator<Dot> it=s.dots.iterator();it.hasNext();)if(it.next().target==target)it.remove();s.dots.add(new Dot(target,Math.max(0,initial/4),10,tick+3,combat));}
    private static final class Dot{final NPC target;final int damage;final Native950TargetLife life;int left;long next;Dot(NPC n,int d,int count,long next,Native950MeleeCombat combat){target=n;damage=d;left=count;this.next=next;life=new Native950TargetLife(combat,n);}}
    private static final class Bounce{NPC target,destination;Native950TargetLife destinationLife;final Strike strike;int left;long next;boolean player,toPlayer;Bounce(NPC n,Strike s,int left){target=n;strike=s;this.left=left;}}
    /** Only the two physical Igneous capes author this passive; TokHaar-Kal-Mor is not upgraded. */
    static int deathSkullsBounces(Player p){
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return 4;
        Item cape=p.getEquipment().getItem(Equipment.SLOT_CAPE);if(cape==null||cape.getAmount()!=1||!Native950ItemState.supported(cape))return 4;
        int id=cape.getId();if(id!=55189&&id!=52504)return 4;
        Native950QuestPinFile.verify("/native950/death-skulls-capes-950.properties");ItemDefinitions d=Native950CacheItems.definition(id);
        return d!=null&&d.loaded&&d.equipSlot==Equipment.SLOT_CAPE&&d.certTemplateId==-1&&d.lendTemplateId==-1&&d.bindTemplateId==-1&&d.getCSOpcode(6186,0)==(id==55189?48355:45806)?6:4;
    }
    private static boolean skullImmune(NPC n){Native950BossFight fight=Native950BossCombat.fight(n);return fight!=null&&(fight.invulnerable()||fight.defences().immune(Native950CombatStyles.NECROMANCY)||fight.defences().prayer()==Native950CombatStyles.NECROMANCY);}
    /** Select at launch so this leg's destination, not the previous leg's distance, sets its delay. */
    private static boolean scheduleBounce(Player p,Bounce b,long tick,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        if(b.left<=0)return false;WorldTile origin=b.player?p:b.target;NPC normal=null,immune=null;int normalTies=0,immuneTies=0;
        for(NPC n:combat.targetsAt(p,origin,Integer.MAX_VALUE,6)){
            if(!b.player&&n==b.target)continue;
            if(skullImmune(n)){if(immune==null||n.getMaxHitpoints()>immune.getMaxHitpoints()){immune=n;immuneTies=1;}else if(n.getMaxHitpoints()==immune.getMaxHitpoints()&&rolls.unit()*++immuneTies<1)immune=n;}
            else {if(normal==null||n.getMaxHitpoints()>normal.getMaxHitpoints()){normal=n;normalTies=1;}else if(n.getMaxHitpoints()==normal.getMaxHitpoints()&&rolls.unit()*++normalTies<1)normal=n;}
        }
        b.toPlayer=normal==null&&!b.player&&!p.isDead()&&!p.hasFinished()&&p.withinDistance(origin,6);
        b.destination=normal!=null?normal:b.toPlayer?null:immune;if(b.destination==null&&!b.toPlayer)return false;
        b.destinationLife=b.toPlayer?null:new Native950TargetLife(combat,b.destination);
        WorldTile destination=b.toPlayer?p:b.destination;int distance=Native950MeleeCombat.distanceToFootprint(origin,destination,b.toPlayer?1:b.destination.getSize());
        int flightTicks=distance>=6?3:2;b.next=tick+flightTicks;
        Native950AbilityPresentation.Visual visual=Native950AbilityPresentation.resolve(b.strike.ability,b.strike.animation,b.strike.visualStruct);
        if(visual.projectile>0)Native950Projectiles.launch(b.player?p:b.target,b.toPlayer?p:b.destination,visual.projectile,0,flightTicks*30);
        return true;
    }
    private static final class Siphon{final NPC target;final Strike strike;final WorldTile anchor;final Native950TargetLife life;int count,healed;long next;final boolean invoke;Siphon(NPC n,Strike s,WorldTile tile,long next,boolean invoke,Native950MeleeCombat combat){target=n;strike=s;anchor=tile;this.next=next;this.invoke=invoke;life=new Native950TargetLife(combat,n);}}
    public static boolean channelling(Player p){return state(p).siphon!=null;}
    public static void cancel(Player p){State s=state(p);if(s.siphon!=null)Native950ChannelBar.end(p,Native950ChannelBar.CANCELLED);s.siphon=null;}
    public static void tick(Player p,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        if(p==null||combat==null)return;refresh(p);State s=state(p);long tick=clock(p);
        if(p.isDead()||p.hasFinished()){reset(p);return;}
        if(s.lifeTransferAt>0&&tick>=s.lifeTransferAt){
            int damage=s.lifeTransferDamage;s.lifeTransferAt=0;s.lifeTransferDamage=0;
            // Barricade is the explicit exception; other defensive ability reducers do not
            // participate. The native self-hit already applies Death Ward and death recovery.
            if(Native950DefensiveAbilities.effectRemaining(p,10)>0)damage=0;
            combat.abilitySelfHit(p,damage);
            if(p.isDead()||p.hasFinished())return;
            Native950Conjures.lifeTransfer(p);
        }
        if(combat.engagedTarget(p)!=null)s.lastCombat=tick;else if(tick-s.lastCombat>=10){s.souls=0;}
        s.souls=Math.min(s.souls,soulCapacity(p));
        List<Dot> added=new ArrayList<Dot>();Set<NPC> spread=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
        for(Iterator<Dot> it=s.dots.iterator();it.hasNext();){Dot d=it.next();if(d.left<=0||!d.life.sameEpoch(combat)){it.remove();continue;}if(d.target.isDead()){
            int spreadCount=0;
            for(NPC n:combat.chainTargets(p,d.target,9,1))if(n!=d.target&&!hasDot(s,n,combat)&&spread.add(n)){added.add(new Dot(n,d.damage,4,tick+3,combat));spreadCount++;}
            if(spreadCount>=2)Native950AchievementEvents.mark(p,3397,0);it.remove();continue;}
            if(d.target.hasFinished()||d.left<=0||!d.life.matches(combat)){it.remove();continue;}if(tick>=d.next){combat.abilityDotHit(p,d.target,d.damage,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY,ability(10));d.left--;d.next=tick+3;}}
        s.dots.addAll(added);
        for(Iterator<Bounce> it=s.bounces.iterator();it.hasNext();){Bounce b=it.next();if(tick<b.next)continue;
            b.player=b.toPlayer;if(!b.player){if(b.destinationLife==null||!b.destinationLife.matches(combat)){it.remove();continue;}b.target=b.destination;int actual=combat.abilityHit(p,b.target,b.strike.damage,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY,b.strike.ability,b.strike.critical);
                armourMark(p,b.target,actual,combat,rolls);
                if(actual>0&&b.strike.critical)Native950AbilityExpansion.critical(p,Native950CombatStyles.NECROMANCY,1);
                Native950AbilityPresentation.impact(p,b.strike.ability,b.target,b.strike.animation,b.strike.visualStruct);}
            b.left--;if(!scheduleBounce(p,b,tick,combat,rolls))it.remove();
        }
        Siphon c=s.siphon;if(c!=null){if(p.isStunned()||p.hasTeleported()||p.getX()!=c.anchor.getX()||p.getY()!=c.anchor.getY()||p.getPlane()!=c.anchor.getPlane()||combat.engagedTarget(p)!=c.target||c.target.isDead()||!c.life.matches(combat)||!combat.abilityReach(p,c.target)){s.siphon=null;Native950ChannelBar.end(p,Native950ChannelBar.INTERRUPTED);return;}
            if(tick>=c.next){
                Native950EclipsedSoul.takeCriticals();
                if(c.count>=4){s.siphon=null;rolledHit(p,c.target,c.strike,117,143,1,(int)(c.healed*c.strike.hitChance(combat,p,c.target)),combat,rolls);Native950AbilityExpansion.critical(p,Native950CombatStyles.NECROMANCY,Native950EclipsedSoul.takeCriticals());Native950ChannelBar.end(p,Native950ChannelBar.COMPLETE);return;}
                int total=0,targets=0;for(NPC n:combat.targetsAt(p,p,Integer.MAX_VALUE,2))if(n!=c.target){mark(p,n,c.invoke&&c.count==0);total+=rolledHit(p,n,c.strike,22,28,1,0,combat,rolls);if(++targets>=25)break;}
                Native950AbilityExpansion.critical(p,Native950CombatStyles.NECROMANCY,Native950EclipsedSoul.takeCriticals());
                Native950ChannelBar.pulse(p);
                int healed=total*70/100;c.healed+=healed;Native950DefensiveAbilities.heal(p,healed);c.count++;c.next=tick+2;
            }
        }
    }
    private static boolean hasDot(State s,NPC n,Native950MeleeCombat combat){for(Dot d:s.dots)if(d.target==n&&d.left>0&&d.life.matches(combat))return true;return false;}
    /** Read-only target-HUD state; querying a target never creates or refreshes an effect. */
    public static boolean bloatActive(Player p,NPC target){
        if(p==null||target==null||target.isDead()||target.hasFinished())return false;
        Object raw=p.getTemporaryAttributtes().get(KEY);if(!(raw instanceof State))return false;
        for(Dot dot:((State)raw).dots)if(dot.target==target&&dot.left>0&&dot.life.matches(p.getNative950Combat())&&clock(p)<dot.next+3L*(dot.left-1))return true;
        return false;
    }
    public static boolean hauntedActive(Player p,NPC target){
        if(p==null||target==null||target.isDead()||target.hasFinished())return false;
        Object raw=target.getTemporaryAttributtes().get(HAUNT);return raw instanceof Haunt&&((Haunt)raw).until>npcClock(p);
    }
    public static boolean deathMarkActive(Player p,NPC target){
        if(p==null||target==null||target.isDead()||target.hasFinished())return false;
        Object raw=target.getTemporaryAttributtes().get(MARK);return raw instanceof Long&&(Long)raw>npcClock(p);
    }

    // Permanent talent progress: the cumulative XP threshold is exact; no ritual or Constitution XP enters it.
    static final class Talent{final String key,name,previous;final int tier,level,souls;Talent(String k,String n,int t,int l,int souls,String pre){key=k;name=n;tier=t;level=l;this.souls=souls;previous=pre;}}
    private static Talent talent(String k,String n,int t,int l,int souls,String pre){return new Talent(k,n,t,l,souls,pre);}
    static final List<Talent> TALENTS=Collections.unmodifiableList(Arrays.asList(
        talent("skeleton","Conjure Skeleton Warrior",1,1,1,null),talent("command_skeleton","Command Skeleton Warrior",2,20,50,"skeleton"),
        talent("zombie","Conjure Putrid Zombie",3,40,400,null),talent("ghost","Conjure Vengeful Ghost",3,40,400,null),talent("threads","Threads of Fate",3,40,400,null),
        talent("command_zombie","Command Putrid Zombie",4,60,2000,"zombie"),talent("command_ghost","Command Vengeful Ghost",4,60,2000,"ghost"),talent("scythe","Spectral Scythe",4,60,2000,null),talent("pact1","Spirit Pact I",4,60,2000,null),
        talent("greater_shield","Greater Bone Shield",5,70,4500,null),talent("scythe2","Spectral Scythe Upgrade 1",5,70,4500,"scythe"),talent("phantom","Conjure Phantom Guardian",5,70,4500,null),talent("pact2","Spirit Pact II",5,70,4500,"pact1"),talent("life_transfer","Life Transfer",5,70,4500,null),
        talent("darkness","Darkness",6,80,8500,null),talent("scythe3","Spectral Scythe Upgrade 2",6,80,8500,"scythe2"),talent("command_phantom","Command Phantom Guardian",6,80,8500,"phantom"),talent("pact3","Spirit Pact III",6,80,8500,"pact2"),talent("invoke_death","Invoke Death",6,80,8500,null),
        talent("split_soul","Split Soul",7,90,35000,null),talent("army","Conjure Undead Army",7,90,35000,null)));
    static boolean unlocked(Player p,String key){return Native950AbilityUnlocks.has(p,"necro_talent_"+key);}
    private static String displayTalent(String key){for(Talent t:TALENTS)if(t.key.equals(key))return t.name;return key;}
    public static int pactTicks(Player p){return unlocked(p,"pact3")?30:unlocked(p,"pact2")?20:unlocked(p,"pact1")?10:0;}
    public static long xpForPoints(int n){if(n<=0)return 0;if(n==1)return 800;long sum=800;for(int i=1;i<n;i++)sum+=20000L*i*i;return sum;}
    public static int pointsForXp(long tenths){int n=0;while(n<21&&tenths>=xpForPoints(n+1))n++;return n;}
    public static int availablePoints(Player p){int spent=0;for(Talent t:TALENTS)if(unlocked(p,t.key))spent++;return Math.max(0,pointsForXp(Native950AbilityUnlocks.counter(p,"necro_combat_xp"))-spent);}
    public static void awardExperience(Player p,double xp){if(xp<=0)return;long old=Native950AbilityUnlocks.counter(p,"necro_combat_xp"),value=Math.min(xpForPoints(21),old+(long)Math.floor(xp*10));Native950AbilityUnlocks.setCounter(p,"necro_combat_xp",value);
        if(pointsForXp(value)>pointsForXp(old))p.sendMessage("You have earned a Necromancy talent point. Visit the Well of Souls to learn a talent.");}
    public static List<Native950ProductionMenu.Choice> talentChoices(final Player p){List<Native950ProductionMenu.Choice> out=new ArrayList<Native950ProductionMenu.Choice>();
        for(final Talent t:TALENTS)if(!unlocked(p,t.key))out.add(new Native950ProductionMenu.Choice("Learn "+t.name+" (tier "+t.tier+", 1 point)",new Runnable(){public void run(){learn(p,t);}}));return out;}
    static boolean learn(Player p,Talent t){
        if(unlocked(p,t.key)){p.sendMessage("You already know "+t.name+".");return false;}
        if(p.getSkills().getLevelForXp(Skills.NECROMANCY)<t.level){p.sendMessage("This talent tier requires Necromancy "+t.level+".");return false;}
        String own=Native950NecromancyTalents.refusal(p,t.key);if(own!=null){p.sendMessage(own);return false;} // SKILLS11 necromancy: per-talent level/quest (Template:Talents)
        if(Native950Rituals.souls(p)<t.souls){p.sendMessage("The Well of Souls needs at least "+t.souls+" souls for this tier.");return false;}
        if(t.previous!=null&&!unlocked(p,t.previous)){p.sendMessage("Learn "+displayTalent(t.previous)+" first.");return false;}
        if(t.tier>1){boolean previous=false;for(Talent other:TALENTS)if(other.tier==t.tier-1&&unlocked(p,other.key))previous=true;if(!previous){p.sendMessage("Learn a talent from the previous tier first.");return false;}}
        if(availablePoints(p)<1){p.sendMessage("You need a talent point. Earn them through Necromancy combat experience.");return false;}
        Native950AbilityUnlocks.grant(p,"necro_talent_"+t.key);refresh(p);p.sendMessage("You learn "+t.name+".");return true;
    }
    /** The client chooses command icons and Scythe stages from these authored variables. */
    public static void refresh(Player p){
        if(p==null||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        Native950UndeadArmy.publish(p);
        String[] keys={"skeleton","command_skeleton","zombie","command_zombie","ghost","command_ghost","phantom","command_phantom","scythe","scythe2","scythe3","army","greater_shield","life_transfer","threads","invoke_death","darkness","split_soul"};
        int[] bits={53571,53572,53573,53574,53575,53576,55973,55974,53577,53578,53579,54631,53581,53582,53583,53584,53585,53586};
        for(int i=0;i<bits.length;i++)Native950AbilityUnlockBindings.bit(p,bits[i],unlocked(p,keys[i])?1:0);
        Native950AbilityUnlockBindings.bit(p,53580,p.getSkills().getLevelForXp(Skills.NECROMANCY)>=25?1:0);
        Native950AbilityUnlockBindings.bit(p,54732,Native950AbilityUnlocks.has(p,"necro_lord_of_bones")?1:0);
        Native950AbilityUnlockBindings.bit(p,53587,pactTicks(p)/10);
        int[] active={10994,11006,11018,11820};for(int i=0;i<active.length;i++)Native950AbilityUnlockBindings.varp(p,active[i],Native950Conjures.active(p,i)?1:0);
        State s=state(p);refreshBuffs(p,s);Native950AbilityUnlockBindings.varp(p,10986,s.necrosis);Native950AbilityUnlockBindings.varp(p,11035,s.souls);scythe(p);Native950AbilityUnlockBindings.varp(p,11051,s.scytheStage==1?1:0);Native950AbilityUnlockBindings.varp(p,11054,s.scytheStage==2?1:0);
    }
    private static void stackBuff(Player p,int entry,boolean active){if(active)Native950BuffBar.show(p,entry,0);else Native950BuffBar.clear(p,entry);}
    private static void refreshBuffs(Player p,State s){
        long tick=clock(p);
        Native950BuffBar.necromancyCounts(p,Native950Conjures.rage(p),Native950Conjures.valour(p),s.boneShield,s.livingUntil>tick);
        stackBuff(p,Native950BuffBar.NECROSIS,s.necrosis>0);
        stackBuff(p,Native950BuffBar.BONE_SHIELD,s.boneShield>0);
        Native950MeleeCombat combat=p.getNative950Combat();
        if(s.souls==0)Native950BuffBar.clear(p,Native950BuffBar.RESIDUAL_SOUL);
        else if(combat!=null&&combat.engagedTarget(p)!=null)Native950BuffBar.show(p,Native950BuffBar.RESIDUAL_SOUL,0);
        else Native950BuffBar.until(p,Native950BuffBar.RESIDUAL_SOUL,s.lastCombat+10);
        int[] spirits={Native950BuffBar.SKELETON,Native950BuffBar.ZOMBIE,Native950BuffBar.GHOST,Native950BuffBar.PHANTOM};
        for(int i=0;i<spirits.length;i++)Native950BuffBar.until(p,spirits[i],tick+Native950Conjures.remaining(p,i));
        Native950BuffBar.until(p,Native950BuffBar.LIVING_DEATH,s.livingUntil);
        Native950BuffBar.until(p,Native950BuffBar.THREADS,s.threadsUntil);
        Native950BuffBar.until(p,Native950BuffBar.DEATH_INVOCATION,s.deathUntil);
        Native950BuffBar.until(p,Native950BuffBar.DARKNESS,s.darknessUntil);
        Native950BuffBar.until(p,Native950BuffBar.SPLIT_SOUL,s.splitUntil);
        Native950BuffBar.until(p,Native950BuffBar.LORD_OF_BONES,s.bonesUntil);
        Native950BuffBar.until(p,Native950BuffBar.SPECTRAL_SCYTHE,s.scytheStage>0?s.scytheUntil:0);
        Native950BuffBar.until(p,Native950BuffBar.BLOOD_SIPHON,s.siphon==null?0:s.siphon.next+(4-s.siphon.count)*2);
    }
    public static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;if(Cache.STORE==null||!Cache.isFlatReadOnly())return;
        Native950QuestPinFile.verify("/native950/death-skulls-capes-950.properties");
        try(InputStream in=Native950NecromancyAbilityExpansion.class.getResourceAsStream("/native950/necromancy-abilities-950.properties")){
            if(in==null)throw new IllegalStateException("Missing Necromancy ability pins");Properties p=new Properties();p.load(in);
            for(String key:p.stringPropertyNames()){String[] k=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(k[0])].getFile(Integer.parseInt(k[1]),Integer.parseInt(k[2]));if(raw==null)throw new IllegalStateException("Missing Necromancy asset "+key);
                StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));if(!hash.toString().equals(p.getProperty(key)))throw new IllegalStateException("Necromancy asset changed: "+key);}
        }catch(Exception e){throw new IllegalStateException("Necromancy ability cache verification failed",e);}verified=Cache.STORE;
    }
}
