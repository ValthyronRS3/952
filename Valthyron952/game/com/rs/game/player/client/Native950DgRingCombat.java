package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import java.util.*;
import static com.rs.game.player.client.Native950DgRing.*;

/** Current passive roles: Classes rev37054225; Combust(status) rev36999769.
 * No worn-ring or selected-role requirement. Blaster is withheld in the purchase UI:
 * the published chance alone does not establish its slow strength or duration. */
public final class Native950DgRingCombat {
    private Native950DgRingCombat(){}
    private static final Object DRAIN=new Object(),BURNS=new Object(),BUSY=new Object();
    private static final int[] KEEN={0,40,47,53,60,67,73,80,87,93,100};

    /** Wiki calls these hit-chance increases (not a boost to the displayed combat level).
     * PROVISIONAL stacking: percentage-point addition before the100% cap; the current page
     * does not publish modern algebra or distinguish this from a minimum-chance floor.
     * Damage potential reads the same result. Exact retail stacking remains unverified. */
    static double chance(Player p,Native950MeleeCombat.Loadout gear,double chance){
        return Math.min(1,rawChance(p,gear,chance));
    }
    static double rawChance(Player p,Native950MeleeCombat.Loadout gear,double chance){
        if(!active(p)||gear==null)return chance;
        int style=gear.style(),role=-1,percent=0;
        if(style==Native950CombatStyles.MELEE&&p.getEquipment().getWeaponId()>0){
            boolean two=gear.melee!=null?gear.melee.main.twoHanded():gear.profile!=null&&gear.profile.twoHanded;
            role=two?BERSERKER:TACTICIAN;percent=2;
        }else if(style==Native950CombatStyles.RANGED){
            boolean bow=gear.ranged!=null&&(gear.ranged.main.family==Native950RangedFormulas.FAMILY_ARROW||gear.ranged.main.family==Native950RangedFormulas.FAMILY_CHARGE)
                ||gear.ranged==null&&gear.profile!=null&&gear.profile.ammoFamily==1;
            if(bow){role=SNIPER;percent=2;}
        }else if(style==Native950CombatStyles.MAGIC){role=BLITZER;percent=5;}
        else if(style==Native950CombatStyles.NECROMANCY){role=NECROLORD;percent=5;}
        return role<0?chance:Math.max(0,chance)+passiveTier(p,role)*percent/100.0;
    }
    /** Only the level term of Ranged damage is boosted; accuracy, gear and crit level stay unchanged. */
    static int rangedDamageLevel(Player p,int level){int t=passiveTier(p,DESPERADO);return t==0?level:(int)((long)level*(110+t)/100);}
    static int conjureDuration(Player p,int base){return (int)((long)base*(100+3*passiveTier(p,CONJURER))/100);}
    static int reduce(Player p,int damage){
        int t=passiveTier(p,TANK);if(t==0||damage<=0)return damage;
        Item shield=p.getEquipment().getItem(Equipment.SLOT_SHIELD);
        if(shield==null||!Native950CacheItems.definition(shield.getId()).isShield())return damage;
        return (int)((long)damage*(95-t)/100);
    }
    static boolean target(Player p,NPC n,Native950MeleeCombat c){
        if(!active(p)||n==null||n.isDead()||n.hasFinished()||!World.containsNPC(n)||c==null||p.getNative950Combat()!=c||!c.fighters.containsKey(n))return false;
        Native950DgFloor floor=Native950Dungeoneering.run(p).generated;
        if(floor.contains(p)&&floor.contains(n))return true;
        Native950DgBossEncounter e=Native950BDungeoneeringFloorBosses.of(p);
        return e!=null&&Native950BDungeoneeringFloorBosses.owns(p)&&e.run.generated==floor&&e.battle.arena().contains(p)&&e.battle.arena().contains(n);
    }
    static final class Drain {final Native950MeleeCombat c;final Native950MeleeCombat.Fighter fighter;final int life;int levels;
        Drain(Native950MeleeCombat c,NPC n){this.c=c;fighter=c.fighters.get(n);life=fighter.life;}}
    static int drained(NPC n){if(n==null)return 0;Object o=n.getTemporaryAttributtes().get(DRAIN);if(!(o instanceof Drain))return 0;Drain d=(Drain)o;
        if(n.isDead()||n.hasFinished()||d.c.fighters.get(n)!=d.fighter||d.fighter.life!=d.life||d.fighter.respawnAt>0){n.getTemporaryAttributtes().remove(DRAIN);return 0;}return d.levels;}
    static final class Burn {
        final NPC npc;final Native950MeleeCombat.Fighter fighter;final int life;final Native950Dungeoneering.Run run;final Object channel;
        long next;int hits=5;
        Burn(Player p,NPC n,Native950MeleeCombat c){npc=n;fighter=c.fighters.get(n);life=fighter.life;run=Native950Dungeoneering.run(p);channel=p.getRealChannel();next=c.tick+2;}
    }
    @SuppressWarnings("unchecked") static Map<NPC,Burn> burns(Player p,boolean create){Object o=p.getTemporaryAttributtes().get(BURNS);if(o instanceof Map)return (Map<NPC,Burn>)o;
        if(!create)return Collections.emptyMap();Map<NPC,Burn> map=new IdentityHashMap<>();p.getTemporaryAttributtes().put(BURNS,map);return map;}
    static boolean live(Player p,Burn b,Native950MeleeCombat c){return target(p,b.npc,c)&&Native950Dungeoneering.run(p)==b.run&&p.getRealChannel()==b.channel&&c.fighters.get(b.npc)==b.fighter&&b.fighter.life==b.life;}
    static boolean combust(NPC n,Native950MeleeCombat c){for(Player who:c.access.players())if(who!=null&&(Native950RangedMagicAbilityExpansion.ownBurning(who,n)||Native950OffensiveAbilities.burning(who,n)))return true;return false;}
    static boolean burning(Player p,NPC n){Burn b=burns(p,false).get(n);return b!=null&&b.hits>0&&live(p,b,p.getNative950Combat());}
    static void clearOn(Player p,NPC n){if(p!=null&&p.getTemporaryAttributtes().containsKey(BURNS))burns(p,false).remove(n);}
    /** Invoked only for landed direct player hits, never poison, conjures, reflected or ring DoT hits. */
    static void onHit(Player p,NPC n,int damage,int style,Native950MeleeCombat c){
        if(damage<=0||!target(p,n,c))return;
        if(style==Native950CombatStyles.RANGED){int t=passiveTier(p,KEEN_EYE);if(t>0&&c.rolls.unit()<KEEN[t]/100.0){
            int old=drained(n);Drain d=(Drain)n.getTemporaryAttributtes().get(DRAIN);if(d==null){d=new Drain(c,n);n.getTemporaryAttributtes().put(DRAIN,d);}d.levels=Math.min(Math.max(0,d.fighter.profile.defenceLevel-1),old+1);}}
        if(style==Native950CombatStyles.MAGIC){int t=passiveTier(p,BLAZER);if(t>0&&c.rolls.unit()<t*.05&&!combust(n,c))burns(p,true).put(n,new Burn(p,n,c));}
        if(style==Native950CombatStyles.NECROMANCY){int t=passiveTier(p,SOULWEAVER);if(t>0&&c.rolls.unit()<t*.01)Native950NecromancyAbilityExpansion.gainSouls(p,1);}
    }
    static void tick(Player p,Native950MeleeCombat c){
        Map<NPC,Burn> map=burns(p,false);if(map.isEmpty())return;
        for(Burn b:new ArrayList<>(map.values())){
            if(!live(p,b,c)||passiveTier(p,BLAZER)==0||combust(b.npc,c)){map.remove(b.npc);continue;}
            if(c.tick<b.next)continue;b.next=c.tick+2;
            if(--b.hits==0)map.remove(b.npc);
            fixedHit(p,b.npc,c,50); // 500 life points, five hits, two ticks apart.
        }
    }
    /** A fixed DoT still observes controller admission, NPC defence policies and normal kill credit. */
    static int fixedHit(Player p,NPC n,Native950MeleeCombat c,int damage){
        Native950MeleeCombat.Fighter f=c.fighters.get(n);if(!target(p,n,c)||!c.access.player(p)||!c.access.npc(n)||p.getTemporaryAttributtes().containsKey(BUSY)||passiveTier(p,BLAZER)==0)return 0;
        Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel();Native950Dungeoneering.Run run=Native950Dungeoneering.run(p);
        WorldTile from=new WorldTile(p),to=new WorldTile(n);byte[] ring=bytes(p);int life=f.life,hp=n.getHitpoints();
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{
            if(!p.getControlerManager().canHit(n)||!target(p,n,c)||c.fighters.get(n)!=f||f.life!=life||n.getHitpoints()!=hp
                ||!from.matches(p)||!to.matches(n)||p.getNextWorldTile()!=null||n.getNextWorldTile()!=null
                ||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||run!=Native950Dungeoneering.run(p)||!Arrays.equals(ring,bytes(p)))return 0;
            if(f.fight!=null&&!Native950BossCombat.admits(f.fight,p)||f.fight==null&&!c.ordinaryAdmission(f,p))return 0;
            int actual=f.fight==null?c.damage(p,n,damage,Hit.HitLook.MAGIC_DAMAGE,false):Native950BossCombat.ringDot(c,p,n,damage);
            if(actual>0)f.credit(p,Native950CombatStyles.MAGIC,actual);
            if(n.isDead())c.npcDied(f,p);return actual;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
}
