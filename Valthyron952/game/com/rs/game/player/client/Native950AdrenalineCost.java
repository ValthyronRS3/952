package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import io.netty.channel.Channel;

/** Current Wiki37168586/37048822: Asylum saves 15 percentage points, with a 30-second cooldown.
 * The former separate special-attack effect was removed in March2026. */
final class Native950AdrenalineCost {
    private static final Object KEY=new Object();
    private static final class State {final Channel owner;long until;State(Player p){owner=p.getRealChannel();}}
    private Native950AdrenalineCost(){}
    private static State state(Player p){Object v=p.getTemporaryAttributtes().get(KEY);State s=v instanceof State?(State)v:null;
        if(s==null||s.owner!=p.getRealChannel()){s=new State(p);p.getTemporaryAttributtes().put(KEY,s);}return s;}
    private static boolean worn(Player p){Item ring=p.getEquipment().getItem(Equipment.SLOT_RING);
        return ring!=null&&ring.getAmount()==1&&(ring.getId()==32525||ring.getId()==44564);}
    /** Called after admission and Relentless, once per successful payment. Never lowers admission requirements. */
    static int cost(Player p,Ability a,int cost){
        if(p==null||!p.isNative950()||cost<=0||a==null||Native950WeaponSpecials.owns(a)||Native950WeaponSpecials.generic(a)||!worn(p))return cost;
        State s=state(p);long now=Native950Abilities.clock(p);
        if(now<s.until||Native950InventionCombatPerks.unit()>=.10)return cost;
        s.until=now+50;tick(p);return Math.max(0,cost-150);
    }
    static void tick(Player p){Object v=p.getTemporaryAttributtes().get(KEY);if(!(v instanceof State))return;
        State s=(State)v;if(s.owner==p.getRealChannel())Native950BuffBar.until(p,44793,s.until);}
    static int remaining(Player p){Object v=p.getTemporaryAttributtes().get(KEY);return v instanceof State&&((State)v).owner==p.getRealChannel()?(int)Math.max(0,((State)v).until-Native950Abilities.clock(p)):0;}
    static void verify(){Native950AbilityBook.pins("/native950/adrenaline-cost-950.properties");}
}
