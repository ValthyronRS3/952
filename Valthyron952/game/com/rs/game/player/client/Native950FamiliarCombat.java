package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Owned companions assist their owner's admitted encounter; no legacy NPCCombat or guessed effects. */
public final class Native950FamiliarCombat {
    private static final Object KEY=new Object();
    private static final Map<Integer,Row> ROWS=rows();
    private static final Properties ANIMATIONS=animations();
    private static Object cache;
    private static Map<Integer,Profile> profiles=Collections.emptyMap();
    private Native950FamiliarCombat(){}
    static final class State {long nextAttack,nextSpecial;NPC familiar,target;}
    private static State state(Player player){Object found=player.getTemporaryAttributtes().get(KEY);
        if(found instanceof State)return (State)found;State made=new State();player.getTemporaryAttributtes().put(KEY,made);return made;}
    static void clear(Player player){if(player!=null)player.getTemporaryAttributtes().remove(KEY);}
    static synchronized void verify(){
        if(Cache.STORE==cache)return;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Familiar combat needs paired read-only cache");
        Map<Integer,Profile> verified=new TreeMap<>();
        for(Row row:ROWS.values()){
            Native950Familiars.Profile familiar=Native950Familiars.profile(row.pouch);
            if(familiar==null||familiar.npcId!=row.npc)throw new IllegalStateException("Changed familiar combat identity");
            byte[] raw=Cache.STORE.getIndexes()[18].getFile(row.npc>>>7,row.npc&127);
            NPCDefinitions npc=NPCDefinitions.decodeStrict947(row.npc,raw,null);
            int speed=integer(npc,14),armour=integer(npc,2865),combatClass=integer(npc,26);
            int[] damage={integer(npc,641),optionalUnused(npc,row,643),optionalUnused(npc,row,965)};
            int[] accuracy={integer(npc,29),optionalUnused(npc,row,4),optionalUnused(npc,row,3)};
            if(speed<1||speed>20||armour<0||combatClass<1||combatClass>3)throw new IllegalStateException("Invalid familiar combat parameters");
            for(int i=0;i<3;i++){
                if(row.pouch==Native950Hellhound.POUCH&&i!=row.style&&damage[i]==0&&accuracy[i]==0)continue;
                if(damage[i]<100||damage[i]>1000000||accuracy[i]<1||accuracy[i]>100000)throw new IllegalStateException("Invalid familiar damage or accuracy");
            }
            if(row.animation>=0)verifyAnimation(npc,row.animation); // SKILLS11P2 summoning: -1 = no verified attack sequence
            if(row.pouch==12790)verifyAnimation(npc,8190);
            if(row.pouch==12822){verifyAnimation(npc,7694);verifyAnimation(npc,7954);}
            verified.put(row.pouch,new Profile(row,familiar,speed,armour,combatClass,damage,accuracy));
        }
        if(verified.size()!=CATALOGUE)throw new IllegalStateException("Incomplete familiar combat catalogue");
        profiles=Collections.unmodifiableMap(verified);cache=Cache.STORE;
    }
    /** Pass-1 had 25 verified rows; SKILLS11P2 summoning adds 37 wiki {{Infobox Monster}} rows (ice nihil is Necromancy-styled: not built). */
    static final int CATALOGUE=63;
    static Profile profile(int pouch){verify();return profiles.get(pouch);}
    public static int size(){verify();return profiles.size();}
    static void configure(NPC npc,Native950Familiars.Profile familiar){
        Profile profile=profile(familiar.pouchId);if(profile==null)return;
        Row r=profile.row;
        npc.setNative950CombatProfile(new Native950NpcCombatProfile(r.npc,familiar.size,0,r.lifePoints/10,
                r.levels[r.style],r.defence,profile.damage[r.style]/100,profile.speed,1,1,r.animation,-1,-1,
                0,0,familiar.name,true,true,true,0,profile.armour,profile.accuracy[r.style],profile.combatClass,0,
                new int[]{40,40,40,40},r.style,r.style==0?1:7,false));
    }
    /** Called by the existing familiar lifecycle after leash/restriction checks, before NPC movement. */
    static boolean follow(Player player,NPC familiar){
        Native950MeleeCombat combat=player.getNative950Combat();
        Native950Familiars.Profile active=Native950Familiars.active(player);
        Profile profile=active==null?null:profile(active.pouchId);
        NPC target=profile==null||combat==null?null:automaticTarget(combat,player,familiar);
        State state=state(player);
        if(target==null){reset(state,familiar);return false;}
        if(state.familiar!=familiar){state.familiar=familiar;state.nextAttack=0;state.nextSpecial=0;}
        state.target=target;
        int style=profile.style(familiar,target);
        familiar.setNextFaceEntity(target);
        if(reach(familiar,target,style)){familiar.resetWalkSteps();return true;}
        familiar.resetWalkSteps();familiar.setRun(player.getRun());familiar.calcFollow(target,2,true,true);
        return familiar.hasWalkSteps();
    }
    static void afterMovement(Native950MeleeCombat combat,Player player,NPC familiar){
        if(player.getNative950Combat()!=combat)return;
        State state=state(player);Native950Familiars.Profile active=Native950Familiars.active(player);
        Profile profile=active==null?null:profile(active.pouchId);
        NPC target=profile==null?null:automaticTarget(combat,player,familiar);
        if(target==null||target!=state.target||state.familiar!=familiar){reset(state,familiar);return;}
        int style=profile.style(familiar,target);
        if(combat.currentTick()<state.nextAttack||!reach(familiar,target,style))return;
        state.nextAttack=combat.currentTick()+profile.speed;
        if(Native950FamiliarScrollStore.onFamiliarAttack(player,familiar))return; // SKILLS11P2 summoning: autofire on the familiar's attack
        strike(combat,player,familiar,target,profile,style,profile.animation(style),1);
    }
    private static void reset(State state,NPC familiar){state.target=null;if(familiar!=null)familiar.setNextFaceEntity(null);}
    /** Current enum1663: 0 follows the player's target, 1 only defends the familiar, 2 is passive.
     * Explicit special-move commands use the separate authenticated target path below. */
    private static NPC automaticTarget(Native950MeleeCombat combat,Player player,NPC familiar){
        int mode=Native950GameSettings.get(player,19409);if(mode==2)return null;
        NPC target=combat.familiarTarget(player,familiar);
        if(mode==1&&(target==null||familiar.getAttackedBy()!=target
                ||familiar.getAttackedByDelay()<com.rs.utils.Utils.currentTimeMillis()))return null;
        return target;
    }
    static boolean reach(NPC familiar,NPC target,int style){
        if(familiar==null||target==null||familiar.getPlane()!=target.getPlane()||familiar.getNextWorldTile()!=null)return false;
        return style==0?Native950MeleeReach.canReachAdjacent(familiar,target)
                :com.rs.utils.Utils.isOnRange(familiar.getX(),familiar.getY(),familiar.getSize(),target.getX(),target.getY(),target.getSize(),7)
                  &&!com.rs.utils.Utils.colides(familiar.getX(),familiar.getY(),familiar.getSize(),target.getX(),target.getY(),target.getSize())
                  &&familiar.clipedProjectile(target,false);
    }
    static boolean offensive(int scroll){return scroll==12825||scroll==12828||STRIKES.containsKey(scroll)||Native950FamiliarCombatScrolls.spec(scroll)!=null;}
    /**
     * SKILLS11 summoning: single-hit offensive scrolls of familiars that already have a verified combat profile.
     * {wiki max hit in life points (-1 = the familiar's own cache damage, which equals the wiki's figure where one is
     * printed: steel 734, mithril 864, adamant 993, rune 1,123), style 0 melee / 1 ranged / 2 magic, stun ticks}.
     * Pages: [[Dreadfowl scroll (Dreadfowl Strike)]] "magic damage ... up to 51 life points"; [[Desert Wyrm scroll
     * (Electric Lash)]] "stunning them and dealing magic damage"; [[Spirit Mosquito scroll (Pester)]] "dealing melee
     * damage"; [[Bronze Minotaur scroll (Bronze Bull Rush)]] "stunning them and dealing up to 800 ranged damage" (the
     * cache would give 475; the wiki wins) and the other five Bull Rush pages; [[Lesser Demon scroll (Ring of Fire)]]
     * "dealing magic damage to it" (its extra 6 targets within 4 squares are not built).
     * APPROX (duration unpublished): a stun lasts 3 ticks.
     */
    static final Map<Integer,int[]> STRIKES=strikes();
    private static Map<Integer,int[]> strikes(){Map<Integer,int[]> m=new LinkedHashMap<>();
        m.put(12445,new int[]{51,2,0});                                   // Dreadfowl Strike
        m.put(12460,new int[]{-1,2,3});                                   // Electric Lash
        m.put(12838,new int[]{-1,0,0});                                   // Pester
        m.put(12461,new int[]{800,1,3});m.put(12462,new int[]{-1,1,3});m.put(12463,new int[]{734,1,3}); // Bull Rush
        m.put(12464,new int[]{864,1,3});m.put(12465,new int[]{993,1,3});m.put(12466,new int[]{1123,1,3});
        m.put(34146,new int[]{-1,2,0});                                   // Ring of Fire (primary target)
        return Collections.unmodifiableMap(m);}
    /** Exact selected-scroll consumption; unsupported, stale, out-of-range and cooldown casts spend nothing. */
    static String special(Player player,NPC familiar,int slot,int scroll){return special(player,familiar,slot,scroll,null);}
    /**
     * SKILLS11P2 summoning: {@code slot} may be {@link Native950FamiliarScrollStore#STORED} (a scroll the familiar holds) and
     * {@code chosen} a creature the scroll was used on, which must be the one the familiar is fighting for its owner.
     */
    static String special(Player player,NPC familiar,int slot,int scroll,NPC chosen){
        boolean stored=slot==Native950FamiliarScrollStore.STORED;
        Item held=slot<0||slot>=28?null:player.getInventory().getItem(slot);
        Native950Familiars.Profile active=Native950Familiars.active(player);
        Profile profile=active==null?null:profile(active.pouchId);
        Native950MeleeCombat combat=player.getNative950Combat();
        if(!offensive(scroll)||profile==null||combat==null||!Native950Familiars.controls(player,familiar))
            return "Your familiar cannot perform that combat move right now.";
        NPC target=combat.familiarTarget(player,familiar);
        if(target==null)return "Your familiar needs a creature you are fighting to use that move.";
        if(chosen!=null&&chosen!=target)return "Your familiar can only use that move on the creature you are fighting.";
        State state=state(player);long tick=combat.currentTick();
        if(tick<state.nextSpecial)return "Your familiar's special move is still recovering.";
        int[] strikeRow=STRIKES.get(scroll); // SKILLS11 summoning
        Native950FamiliarCombatScrolls.Spec spec=Native950FamiliarCombatScrolls.spec(scroll); // SKILLS11P2 summoning
        int style=spec!=null?(spec.style<0?profile.style(familiar,target):spec.style):strikeRow!=null?strikeRow[1]:scroll==12828?0:profile.style(familiar,target);
        if(!reach(familiar,target,style))return "Your familiar must be within attack range of your opponent.";
        int cost=Native950FamiliarSpecials.cost(scroll);
        boolean source=stored?Native950FamiliarScrollStore.scroll(player)==scroll&&Native950FamiliarScrollStore.stored(player)>0
                :Native950Familiars.ordinary(held)&&player.getInventory().getItem(slot)==held&&held.getId()==scroll;
        if(!source||cost<1||Native950Familiars.specialPoints(player)<Native950SummoningPerks.specialCost(player,cost)
                ||!Native950FamiliarSpecials.matches(scroll,active.pouchId))return "That scroll or your familiar's special points have changed.";
        // The encounter gate includes controller callbacks. Recheck exact source/liveness after those callbacks.
        if(combat.familiarTarget(player,familiar)!=target||!stored&&player.getInventory().getItem(slot)!=held
                ||!Native950Familiars.controls(player,familiar)||!reach(familiar,target,style))
            return "Your familiar's target has changed.";
        if(stored){if(!Native950LeagueRelics.devoutScrollFree(player)&&!Native950FamiliarScrollStore.spendStored(player,scroll))return "That scroll could not be used.";}
        else if(!Native950LeagueRelics.devoutScrollFree(player)&&!Native950Skilling.exchangeSlot(player,slot,scroll,1,new Item[0]))return "That scroll could not be used.";
        Native950Familiars.spendSpecial(player,Native950SummoningPerks.specialCost(player,cost));
        state.familiar=familiar;state.target=target;state.nextAttack=tick+profile.speed;
        state.nextSpecial=tick+(scroll==12825?10:profile.speed);
        double xp=Native950FamiliarSpecials.experience(scroll);if(xp>0)player.getSkills().addXp(Skills.SUMMONING,xp);
        if(spec!=null){ // SKILLS11P2 summoning: the wiki scroll page's cap, hit count, targets and effect
            state.nextSpecial=tick+profile.speed;
            int sequence=profile.row.animation;
            int dealt=strike(combat,player,familiar,target,profile,style,sequence,spec.hits,Native950FamiliarCombatScrolls.cacheDamage(profile,spec,style,target));
            for(NPC other:Native950FamiliarCombatScrolls.targets(combat,player,target,spec)){
                if(other==target||other.isDead())continue;
                Native950NpcCombatProfile victim=other.getNative950CombatProfile();if(victim==null)continue;
                int amount=roll(Native950FamiliarCombatScrolls.cacheDamage(profile,spec,style,other),chance(profile.accuracy[style],profile.row.levels[style],style,victim),combat.familiarRoll(),combat.familiarRoll());
                if(amount>0)combat.abilityDotHit(player,other,amount,false,style==0?com.rs.game.Hit.HitLook.MELEE_DAMAGE:style==1?com.rs.game.Hit.HitLook.RANGE_DAMAGE:com.rs.game.Hit.HitLook.MAGIC_DAMAGE,style);
            }
            if(dealt>0&&!target.isDead()){
                if(spec.stunTicks>0&&spec.effect!=Native950FamiliarCombatScrolls.Effect.STUN_CHANCE)target.addStunDelay(spec.stunTicks*600L,false);
                if(spec.bindTicks>0)target.addFreezeDelay(spec.bindTicks*600L,false);
            }
            String extra=Native950FamiliarCombatScrolls.after(combat,player,familiar,target,profile,spec,dealt);
            return "Your "+active.name.toLowerCase(java.util.Locale.ROOT)+" unleashes its special move"+(dealt>0?" for "+dealt*10+" damage.":", but misses.")+extra;
        }
        if(strikeRow!=null){ // SKILLS11 summoning: one wiki-capped hit, stun on a landed hit
            state.nextSpecial=tick+profile.speed;
            int dealt=strike(combat,player,familiar,target,profile,style,profile.row.animation,1,strikeRow[0]<0?profile.damage[style]:strikeRow[0]*10);
            if(dealt>0&&strikeRow[2]>0&&!target.isDead())target.addStunDelay(strikeRow[2]*600L,false);
            return "Your "+active.name.toLowerCase(java.util.Locale.ROOT)+" unleashes its special move"+(dealt>0?" for "+dealt*10+" damage.":", but misses.");
        }
        strike(combat,player,familiar,target,profile,style,scroll==12825?8190:7954,scroll==12825?4:3);
        return scroll==12825?"Your steel titan unleashes Steel of Legends.":"Your iron titan unleashes Iron Within.";
    }
    private static void strike(Native950MeleeCombat combat,Player player,NPC familiar,NPC target,Profile profile,int style,int sequence,int hits){
        strike(combat,player,familiar,target,profile,style,sequence,hits,profile.damage[style]);
    }
    /** Returns the total damage dealt; {@code cacheDamage} is in the cache's damage units (life points x 10). */
    private static int strike(Native950MeleeCombat combat,Player player,NPC familiar,NPC target,Profile profile,int style,int sequence,int hits,int cacheDamage){
        familiar.resetWalkSteps();familiar.setNextFaceEntity(target);if(sequence>=0)familiar.setNextAnimation(new Animation(sequence));
        Native950NpcCombatProfile victim=target.getNative950CombatProfile();
        if(victim==null)return 0;
        int dealt=0;
        for(int i=0;i<hits&&!target.isDead();i++){
            double chance=chance(profile.accuracy[style],profile.row.levels[style],style,victim);
            int amount=roll((int)Math.floor(cacheDamage*Native950LeagueRelics.devoutFamiliarDamage(player)),chance,combat.familiarRoll(),combat.familiarRoll());
            dealt+=combat.familiarStrike(player,familiar,target,amount,style);
        }
        return dealt;
    }
    /** Familiar accuracy retains hit/miss rolls; it does not use player damage-potential scaling. */
    static int accuracy(int base,int level){
        if(base<1||level<1||level>120)throw new IllegalArgumentException("Invalid familiar accuracy");
        return (int)Math.floor(base+(level*level*(double)level/1250+4*level+40)*.5);
    }
    static double chance(int base,int level,int style,Native950NpcCombatProfile target){
        int affinity=Native950MeleeFormulas.affinity(target.weaknessType,target.combatClass,style+1,-1,target.affinities());
        return Native950MeleeFormulas.hitChance(affinity,accuracy(base,level),Native950MeleeFormulas.armourRating(target.cacheArmour,target.defenceLevel));
    }
    static int roll(int cacheDamage,double chance,double hitRoll,double damageRoll){
        if(cacheDamage<0||!Double.isFinite(chance)||chance<0||chance>1||!Double.isFinite(hitRoll)||hitRoll<0||hitRoll>1
                ||!Double.isFinite(damageRoll)||damageRoll<0||damageRoll>1)throw new IllegalArgumentException("Invalid familiar roll");
        if(chance<=0||(chance<1&&hitRoll>=chance))return 0;
        return (int)Math.floor(cacheDamage*damageRoll/100);
    }
    static final class Profile {
        final Row row;final Native950Familiars.Profile familiar;final int speed,armour,combatClass;final int[] damage,accuracy;
        Profile(Row row,Native950Familiars.Profile familiar,int speed,int armour,int combatClass,int[] damage,int[] accuracy){
            this.row=row;this.familiar=familiar;this.speed=speed;this.armour=armour;this.combatClass=combatClass;this.damage=damage;this.accuracy=accuracy;}
        int style(NPC source,NPC target){if(row.pouch==12790)return Native950MeleeReach.canReachAdjacent(source,target)?0:1;
            if(row.pouch==12822)return Native950MeleeReach.canReachAdjacent(source,target)?0:2;return row.style;}
        int animation(int style){if(row.pouch==12790&&style==1)return 8190;if(row.pouch==12822&&style==2)return 7694;return row.animation;}
    }
    static final class Row {
        final int pouch,npc,lifePoints,defence,style,animation;final int[] levels;final String source;
        Row(String[] p){pouch=Integer.parseInt(p[0]);npc=Integer.parseInt(p[1]);lifePoints=Integer.parseInt(p[2]);
            levels=new int[]{Integer.parseInt(p[3]),Integer.parseInt(p[4]),Integer.parseInt(p[5])};defence=Integer.parseInt(p[6]);style=Integer.parseInt(p[7]);animation=Integer.parseInt(p[8]);source=p[9];
            if(pouch<1||npc<1||lifePoints<10||lifePoints%10!=0||defence<1||style<0||style>2||levels[style]<1||animation<-1||source.isEmpty())
                throw new IllegalStateException("Invalid familiar combat row");}
    }
    private static Map<Integer,Row> rows(){
        Map<Integer,Row> values=new TreeMap<>();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(Native950FamiliarCombat.class.getResourceAsStream("/native950/familiar-combat-950.tsv"),StandardCharsets.UTF_8))){
            for(String line;(line=in.readLine())!=null;){if(line.isEmpty()||line.startsWith("#"))continue;String[] cells=line.split("\t",-1);
                if(cells.length!=10)throw new IllegalStateException("Malformed familiar combat row");Row row=new Row(cells);if(values.put(row.pouch,row)!=null)throw new IllegalStateException("Duplicate familiar combat row");}
        }catch(IOException failure){throw new ExceptionInInitializerError(failure);}return Collections.unmodifiableMap(values);
    }
    private static Properties animations(){Properties pins=new Properties();try(InputStream in=Native950FamiliarCombat.class.getResourceAsStream("/native950/familiar-combat-animations-950.properties")){pins.load(in);}catch(IOException failure){throw new ExceptionInInitializerError(failure);}return pins;}
    private static int integer(NPCDefinitions npc,int key){Object value=npc.clientScriptData.get(key);if(!(value instanceof Integer))throw new IllegalStateException("Missing familiar combat parameter "+key);return (Integer)value;}
    /** The Ancient Hellhound defines melee only; its independently pinned unused styles are absent/zero. */
    private static int optionalUnused(NPCDefinitions npc,Row row,int key){return row.pouch==Native950Hellhound.POUCH&&!npc.clientScriptData.containsKey(key)?0:integer(npc,key);}
    private static void verifyAnimation(NPCDefinitions npc,int id){
        String value=ANIMATIONS.getProperty(Integer.toString(id));if(value==null)throw new IllegalStateException("Unbound familiar animation");String[] fields=value.split(",");
        byte[] raw=Cache.STORE.getIndexes()[20].getFile(id>>>7,id&127);
        if(raw==null||fields.length!=3||!sha(raw).equals(fields[0])||!Native950NpcCombatAnimations.compatibleWithRender(npc.renderEmote,id))
            throw new IllegalStateException("Changed familiar animation binding "+id);
        AnimationDefinitions sequence=AnimationDefinitions.decodeStrict947(id,raw,null);long cycles=sequence.modernInt26b;
        if(sequence.anIntArray2153!=null)for(int duration:sequence.anIntArray2153)cycles+=duration;
        if(cycles<=0||cycles!=Integer.parseInt(fields[1]))throw new IllegalStateException("Changed familiar sequence duration");
    }
    private static String sha(byte[] bytes){try{StringBuilder result=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))result.append(String.format("%02x",b&255));return result.toString();}catch(Exception impossible){throw new IllegalStateException(impossible);}}
}
