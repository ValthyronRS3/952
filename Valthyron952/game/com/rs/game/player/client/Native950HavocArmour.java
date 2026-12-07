package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import io.netty.channel.Channel;

/** Herald of Chaos36964588, armour37034002 and Berserk37076070; current950 passive46212. */
public final class Native950HavocArmour {
    private static final Object KEY=new Object();
    private static final int[] SLOTS={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_FEET};
    private Native950HavocArmour(){}
    private static final class State {final Channel owner;long next,until;State(Player p){owner=p.getRealChannel();}}
    private static State state(Player p){Object value=p==null?null:p.getTemporaryAttributtes().get(KEY);return value instanceof State?(State)value:null;}
    private static boolean live(Player p,State s){return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&s.owner!=null&&s.owner==p.getRealChannel()&&s.owner.isActive();}
    static void attach(Player p){if(p!=null&&p.isNative950())p.getTemporaryAttributtes().put(KEY,new State(p));}
    static void reset(Player p){State s=state(p);if(s!=null)s.next=s.until=0;Native950BuffBar.clear(p,Native950BuffBar.HAVOC);}
    static void close(Player p){if(p!=null){reset(p);p.getTemporaryAttributtes().remove(KEY);}}
    private static boolean member(int id){switch(id){case 53375:case 53377:case 53378:case 53380:case 53381:case 53383:case 53384:case 53386:case 53434:case 53436:return true;default:return false;}}
    static int pieces(Player p){
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return 0;
        int count=0;for(int slot:SLOTS){Item item=p.getEquipment().getItem(slot);if(item==null||item.getAmount()!=1||!member(item.getId())||item.getChargesData()!=null&&item.getChargesData().getChargesLeft()<=0)continue;
            ItemDefinitions d=Native950CacheItems.definition(item.getId());
            if(d==null||!d.loaded||d.isNoted()||d.equipSlot!=slot||d.getCSOpcode(3203,0)!=46212||d.getCSOpcode(3793,0)==1)continue;
            if((item.getId()==53434||item.getId()==53436)&&!Native950ChargePack.powered(p,item))continue;count++;
        }return count;
    }
    static int maximumBonus(Player p){
        if(pieces(p)!=4)return 0;Item weapon=p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if(weapon==null||weapon.getAmount()!=1||weapon.getChargesData()!=null&&weapon.getChargesData().getChargesLeft()<=0)return 0;
        ItemDefinitions d=Native950CacheItems.definition(weapon.getId());
        return d!=null&&d.loaded&&!d.isNoted()&&d.equipSlot==Equipment.SLOT_WEAPON&&d.getCSOpcode(3793,0)!=1&&Native950MeleeWeapons.resolve(weapon.getId())!=null?200:0;
    }
    static int berserkExtension(Player p){return pieces(p)>=3?10:0;}
    static int remaining(Player p){State s=state(p);return live(p,s)?(int)Math.max(0,s.until-Native950Abilities.clock(p)):0;}
    /** Snapshot trigger: later armour removal does not invent a second activation or a new refund. */
    static void afterAbility(Player p,Ability a){
        State s=state(p);if(!live(p,s)||Native950ActionBar.classic(p)||a==null||a.style()!=Native950CombatStyles.MELEE||a.kind!=Native950AbilityBook.ULTIMATE||pieces(p)<2)return;
        long now=Native950Abilities.clock(p);if(s.until>now){s.until=s.next=0;Native950Abilities.setAdrenaline(p,Native950Abilities.adrenaline(p)+200);}
        else{s.until=now+30;s.next=now+1;}
        Native950BuffBar.until(p,Native950BuffBar.HAVOC,s.until);
    }
    static void equipmentChanged(Player p){
        if(p==null||!p.isNative950()||!Native950Abilities.attached(p))return;
        int cap=Native950ActionBar.classic(p)?1000:Native950ArchaeologyRelicEffects.maxAdrenaline(p);
        if(Native950Abilities.adrenaline(p)>cap)Native950Abilities.setAdrenaline(p,cap);
    }
    static void tick(Player p){
        State s=state(p);if(s==null)return;equipmentChanged(p);if(!live(p,s)||Native950ActionBar.classic(p)){reset(p);return;}
        long now=Native950Abilities.clock(p);if(s.next>0&&now>=s.next){
            //0.5% on each of30 ticks. Natural Instinct explicitly excludes this source.
            if(now<=s.until)Native950Abilities.setAdrenaline(p,Native950Abilities.adrenaline(p)+5);
            s.next=now+1;if(now>=s.until)s.until=s.next=0;
        }
        Native950BuffBar.until(p,Native950BuffBar.HAVOC,s.until);
    }
    static void verify(){Native950QuestPinFile.verify("/native950/havoc-armour-950.properties");}
}
