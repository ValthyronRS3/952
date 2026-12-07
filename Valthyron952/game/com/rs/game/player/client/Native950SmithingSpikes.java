package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Hit;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/** PvM armour spikes. Current mechanics and all six950 passive descriptions are in the combat audit. */
public final class Native950SmithingSpikes {
    static final int SPIKES=47071,ALLOY_SPIKES=47872,ABYSSAL=52938,ABYSSAL_ALLOY=52939,PRIMAL=57389,PRIMAL_ABYSSAL=57390;
    private static final int[] PRIORITY={PRIMAL_ABYSSAL,PRIMAL,ABYSSAL_ALLOY,ALLOY_SPIKES,ABYSSAL,SPIKES};
    private static final Object KEY=new Object();
    private Native950SmithingSpikes(){}
    static int requirement(int id){return id==SPIKES||id==ABYSSAL?90:id==ALLOY_SPIKES||id==ABYSSAL_ALLOY?99:id==PRIMAL||id==PRIMAL_ABYSSAL?100:-1;}
    static boolean primal(int id){return id==PRIMAL||id==PRIMAL_ABYSSAL;}
    static boolean alloy(int id){return id==ALLOY_SPIKES||id==ABYSSAL_ALLOY||primal(id);}
    static boolean abyssal(int id){return id==ABYSSAL||id==ABYSSAL_ALLOY||id==PRIMAL_ABYSSAL;}
    private static boolean usable(Player p,Item item){return item!=null&&item.getAmount()>0&&requirement(item.getId())>0&&p.getSkills().getLevel(Skills.SMITHING)>=requirement(item.getId());}
    /** The equipped stack has precedence; otherwise select the strongest usable backpack variant. */
    static Item carried(Player p){
        Item ammo=p.getEquipment().getItem(Equipment.SLOT_ARROWS);if(usable(p,ammo))return ammo;
        for(int id:PRIORITY)for(Item item:p.getInventory().items.getItems())if(item!=null&&item.getId()==id&&usable(p,item))return item;return null;
    }
    private static ItemDefinitions worn(Player p,int slot){
        Item item=p.getEquipment().getItem(slot);if(item==null||item.getAmount()!=1||item.getChargesData()!=null&&item.getChargesData().getChargesLeft()<=0)return null;
        ItemDefinitions d=Native950CacheItems.definition(item.getId());return d==null||!d.loaded||d.isNoted()||d.getEquipSlot()!=slot||d.getCSOpcode(3793,0)==1?null:d;
    }
    static boolean meleeArmour(Player p,int slot){ItemDefinitions d=worn(p,slot);return d!=null&&d.getCSOpcode(2821,0)==1&&d.getCSOpcode(2870,0)>0;}
    static boolean meleeOnly(Player p){
        ItemDefinitions main=worn(p,Equipment.SLOT_WEAPON);if(main==null||Native950MeleeWeapons.resolve(main.getId())==null)return false;
        Item off=p.getEquipment().getItem(Equipment.SLOT_SHIELD);if(off==null)return true;ItemDefinitions d=worn(p,Equipment.SLOT_SHIELD);
        return d!=null&&(d.isShield()||Native950MeleeWeapons.resolve(d.getId())!=null);
    }
    static double offhandMultiplier(Player p){ItemDefinitions d=worn(p,Equipment.SLOT_SHIELD);return d==null?1:d.isShield()?2:Native950MeleeWeapons.resolve(d.getId())!=null&&d.getCSOpcode(2870,0)>0?1.5:1;}
    /** Floor once in life points: primal110*1.25*11*2=3025LP, not floor(137.5)*22. */
    static int lifePoints(int id,int smithing,double offhand,boolean proc){
        if(requirement(id)<0)return 0;double multiplier=primal(id)?1.25:1;if(proc&&alloy(id))multiplier*=primal(id)?11:10;
        return Math.max(0,(int)Math.floor(Math.max(0,smithing)*multiplier*offhand));
    }
    static int damage(Player p){return lifePoints(SPIKES,p.getSkills().getLevel(Skills.SMITHING),offhandMultiplier(p),false);}
    static boolean adjacent(Player p,NPC n){int size=Math.max(1,n.getSize());int dx=p.getX()<n.getX()?n.getX()-p.getX():p.getX()>n.getX()+size-1?p.getX()-(n.getX()+size-1):0;int dy=p.getY()<n.getY()?n.getY()-p.getY():p.getY()>n.getY()+size-1?p.getY()-(n.getY()+size-1):0;return p.getPlane()==n.getPlane()&&Math.max(dx,dy)==1;}
    static boolean reaches(Player p,NPC n,int id,int style){return p.getPlane()==n.getPlane()&&(adjacent(p,n)||alloy(id)&&style==Native950CombatStyles.MELEE);}
    /** At most eight different attackers in a two-tick burst, with two ticks between a target's procs.
     * A burst starts at its first attack; it is not a free-running damage aura. */
    static final class Burst {
        long until=Long.MIN_VALUE,last=Long.MIN_VALUE;final Map<Object,Long> targets=new IdentityHashMap<>();final Set<Object> burst=Collections.newSetFromMap(new IdentityHashMap<Object,Boolean>());
        boolean take(Object target,long tick){if(tick<last){targets.clear();burst.clear();until=Long.MIN_VALUE;}last=tick;
            if(tick>=until){burst.clear();until=tick+2;}for(Iterator<Long> it=targets.values().iterator();it.hasNext();)if(it.next()<=tick)it.remove();
            if(targets.containsKey(target)||burst.size()>=8)return false;targets.put(target,tick+2);burst.add(target);return true;}
    }
    private static final class State {final Object channel,combat;final Burst burst=new Burst();State(Player p,Native950MeleeCombat c){channel=p.getRealChannel();combat=c;}}
    private static State state(Player p,Native950MeleeCombat c){Object old=p.getTemporaryAttributtes().get(KEY);State s=old instanceof State?(State)old:null;if(s==null||s.channel!=p.getRealChannel()||s.combat!=c){s=new State(p,c);p.getTemporaryAttributtes().put(KEY,s);}return s;}
    static void reset(Player p){if(p!=null)p.getTemporaryAttributtes().remove(KEY);}
    static int attacked(Native950MeleeCombat c,Player p,NPC attacker){return attacked(c,p,attacker,-1);}
    /** Called once for a real NPC attack attempt, including a block or dodge, never a passive DoT. */
    static int attacked(Native950MeleeCombat c,Player p,NPC attacker,int incomingStyle){
        if(c==null||p==null||!p.isNative950()||p.isDead()||p.hasFinished()||!p.isActive()||attacker==null||attacker.isDead()||attacker.hasFinished()||Cache.STORE==null||!Cache.isFlatReadOnly()||!c.supports(attacker)||attacker.isCantInteract())return 0;
        Item spikes=carried(p);if(spikes==null||!meleeOnly(p)||!meleeArmour(p,Equipment.SLOT_CHEST)||!meleeArmour(p,Equipment.SLOT_LEGS)||!reaches(p,attacker,spikes.getId(),incomingStyle))return 0;
        verify();if(!state(p,c).burst.take(attacker,c.currentTick()))return 0;
        int id=spikes.getId(),lp=lifePoints(id,p.getSkills().getLevel(Skills.SMITHING),offhandMultiplier(p),alloy(id)&&c.rolls.unit()<.1);
        if(p.getEquipment().getItem(Equipment.SLOT_ARROWS)==spikes){if(spikes.getAmount()==1)p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,null);else spikes.setAmount(spikes.getAmount()-1);p.getEquipment().refresh(Equipment.SLOT_ARROWS);}
        else p.getInventory().deleteItem(id,1);
        return c.reactionHit(p,attacker,Native950CombatUnits.engine(lp,c.rolls.round()),Hit.HitLook.REGULAR_DAMAGE,abyssal(id));
    }
    static void verify(){
        Native950QuestPinFile.verify("/native950/armour-spikes-combat-950.properties");int[] ids={SPIKES,ALLOY_SPIKES,ABYSSAL,ABYSSAL_ALLOY,PRIMAL,PRIMAL_ABYSSAL},structs={50170,50172,3697,50173,50171,50174};
        for(int i=0;i<ids.length;i++){ItemDefinitions d=Native950CacheItems.definition(ids[i]);if(d.isNoted()||d.getEquipSlot()!=Equipment.SLOT_ARROWS||d.getCSOpcode(749,-1)!=Skills.SMITHING||d.getCSOpcode(750,0)!=requirement(ids[i])||d.getCSOpcode(6186,0)!=structs[i])throw new IllegalStateException("Changed armour spike identity "+ids[i]);}
    }
}
