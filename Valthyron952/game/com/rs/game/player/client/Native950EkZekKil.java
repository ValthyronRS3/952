package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import java.util.Arrays;

/** Igneous Showdown37070935 / Ashen Vow36959494: one personal rival, requiring the physical weapon.
 * Player resurrection preserves the mark; an NPC life token prevents reuse after respawn.
 * Shared damage callers evaluate physical equipment at impact, once per admitted direct hit. */
public final class Native950EkZekKil {
    static final int[] WEAPONS={52511,52513,52515,52516,52518,52519,52521,52522,52524,52525,52527,52528,
        52533,52535,52537,52539,52541,52543,54336,54337,54339,55137,55138,55140};
    private static final Object KEY=new Object(),LIFE=new Object();
    private Native950EkZekKil(){}
    private static final class State {final Object owner;NPC target,preparedTarget;Object life;long preparedAt;boolean repeat;State(Player p){owner=p.getRealChannel();}}
    private static State state(Player p,boolean create){if(p==null)return null;Object raw=p.getTemporaryAttributtes().get(KEY);State s=raw instanceof State?(State)raw:null;
        if(s!=null&&s.owner!=p.getRealChannel()){p.getTemporaryAttributtes().remove(KEY);s=null;}if(s==null&&create){s=new State(p);p.getTemporaryAttributtes().put(KEY,s);}return s;}
    static boolean physical(Player p){
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return false;
        Item item=p.getEquipment().getItem(3);if(item==null||item.getAmount()!=1||Arrays.binarySearch(WEAPONS,item.getId())<0||!Native950ItemState.supported(item)||item.getCharges()!=0)return false;
        verify();ItemDefinitions d=Native950CacheItems.definition(item.getId());
        if(d.isNoted()||d.equipSlot!=3||d.getCSOpcode(8928,0)!=51671||d.getCSOpcode(3793,0)!=0||d.getCSOpcode(5527,-1)>=0)return false;
        if(Native950EquipmentActions.missingRequirementsFromXp(Native950EquipmentTypes.requirements(d),p.getSkills()::getXp)!=null)return false;
        if(d.getCSOpcode(5524,0)==1)return item.getInventionData()!=null&&item.getInventionData().getOriginalItemId()==d.getCSOpcode(5525,-1)&&item.getChargesData()==null&&Native950ChargePack.powered(p,item);
        if(item.getInventionData()!=null)return false;
        ChargesData charges=item.getChargesData();
        if(charges!=null){int original=d.getCSOpcode(5200,item.getId());ItemDefinitions source=Native950CacheItems.definition(original);int worn=source.getCSOpcode(3382,-1);
            if(worn<0||charges.getOrignalId()!=original||charges.getWornId()!=worn||charges.getBrokenId()!=Native950CacheItems.definition(worn).getCSOpcode(3382,-1)
                ||charges.getMaxCharges()!=source.getCSOpcode(3385,0)||charges.getChargesLeft()<=0)return false;}
        return true;
    }
    private static boolean marked(Player p,NPC target){
        State s=state(p,false);if(s==null||s.target!=target||target==null)return false;
        if(target.isDead()||target.hasFinished()||s.life!=target.getTemporaryAttributtes().get(LIFE)){s.target=null;s.life=null;return false;}return true;
    }
    /** Current equipped visibility; the saved rival is retained when switching weapons. */
    static boolean rival(Player p,NPC target){return marked(p,target)&&physical(p);}
    /** Called only after accepted activation, before the damage roll and all damage modifiers. */
    static void prepare(Player p,NPC target,Ability ability){
        if(ability!=Native950MeleeWeaponSpecials.IGNEOUS_SHOWDOWN||target==null||!physical(p))return;
        boolean repeat=marked(p,target);State s=state(p,true);Object life=target.getTemporaryAttributtes().get(LIFE);
        if(life==null){life=new Object();target.getTemporaryAttributtes().put(LIFE,life);}
        s.target=target;s.life=life;s.repeat=repeat;s.preparedTarget=target;s.preparedAt=Native950Abilities.clock(p);
    }
    /** The additional hits and refund belong to this accepted cast even when its first hit kills. */
    static boolean repeatedCast(Player p,NPC target){State s=state(p,false);boolean result=s!=null&&s.preparedTarget==target&&s.preparedAt==Native950Abilities.clock(p)&&s.repeat;
        if(s!=null){s.preparedTarget=null;s.repeat=false;}return result;}
    static double outgoingMultiplier(Player p,NPC target,int style,boolean dot){return style==Native950CombatStyles.MELEE&&!dot&&rival(p,target)?1.12:1;}
    static double incomingMultiplier(Player p,NPC source){return rival(p,source)?.88:1;}
    static void targetGone(NPC target){if(target!=null)target.getTemporaryAttributtes().remove(LIFE);}
    static void reset(Player p){if(p!=null)p.getTemporaryAttributtes().remove(KEY);}
    static void verify(){Native950QuestPinFile.verify("/native950/ekzekkil-950.properties");}
}
