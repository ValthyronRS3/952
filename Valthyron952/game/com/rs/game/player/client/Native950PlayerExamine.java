package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Equipment;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Map;

/** Current-cache Player Inspect: interfaces1560/1558/1831/1557/1559/1892, scripts10775/10781-83. */
final class Native950PlayerExamine {
    private static final String TARGET="native950.inspect.target";
    // Skill id, current-level varbit, base-level varbit, XP varp (including Archaeology and Necromancy).
    private static final int[][] SKILLS={{0,26071,26072,4934},{3,26073,26074,4943},{14,26075,26076,4952},{2,26077,26078,4935},{16,26079,26080,4944},{13,26081,26082,4953},{1,26083,26084,4936},{15,26085,26086,4945},{10,26087,26088,4954},{4,26089,26090,4937},{17,26091,26092,4946},{7,26093,26094,4955},{5,26095,26096,4938},{12,26097,26098,4947},{11,26099,26100,4956},{6,26101,26102,4939},{9,26103,26104,4948},{8,26105,26106,4957},{20,26107,26108,4940},{18,26109,26110,4949},{19,26111,26112,4958},{22,26113,26114,4941},{21,26115,26116,4950},{23,26117,26118,4959},{24,26119,26120,4942},{25,26121,26122,4951},{26,30202,30203,6100},{27,46010,46011,9415},{28,53121,53122,11207}};
    private static final class View { final Player target; int ticks; boolean hidden; View(Player target){this.target=target;} }
    static boolean privateInfo(Player viewer,Player target){
        int privacy=target.getPlayerExamineManager().privacy;
        return privacy==2||(privacy==1&&!target.getFriendsIgnores().isFriend(viewer.getUsername()));
    }
    static void open(Player viewer,Player target){
        viewer.getTemporaryAttributtes().put(TARGET,new View(target));
        viewer.getInterfaceManager().sendPlayerInspectInterface(1560);
        viewer.getInterfaceManager().setInterface(true,1560,17,1558);
        viewer.getInterfaceManager().setInterface(true,1558,2,1831);
        viewer.getInterfaceManager().setInterface(true,1560,19,1557);
        viewer.getInterfaceManager().setInterface(true,1560,18,1559);
        viewer.getInterfaceManager().setInterface(true,1560,22,1892);
        publish(viewer,target);
        viewer.getPackets().sendOtherPlayerOnIComponent(1831,10,target);
        achievements(viewer,target);
        viewer.getPackets().sendExecuteScriptReverse(10775,0);
    }
    static void validate(Player viewer,Native950Frames frames){
        Object value=viewer.getTemporaryAttributtes().get(TARGET);
        if(!(value instanceof View))return;
        if(!viewer.getInterfaceManager().containsPlayerInspectInterface()){viewer.getTemporaryAttributtes().remove(TARGET);return;}
        View view=(View)value;Player target=view.target;
        if(!Native950PlayerOptions.available(viewer,target,frames)){close(viewer);return;}
        // The inspected actor can change equipment, gain levels or change privacy while this window is open.
        boolean changed=privateInfo(viewer,target)!=view.hidden;
        if(changed||++view.ticks%5==0)publish(viewer,target);
        if(changed)achievements(viewer,target);
    }
    private static void close(Player viewer){viewer.getTemporaryAttributtes().remove(TARGET);viewer.getInterfaceManager().removePlayerInspectInterface();}
    private static void publish(Player v,Player t){
        boolean hidden=privateInfo(v,t);
        ((View)v.getTemporaryAttributtes().get(TARGET)).hidden=hidden;
        Item[] items=t.getEquipment().getItems().getItemsCopy();
        // A cosmetic model can conceal the actual item underneath. Keep the public model,
        // but do not publish private equipment IDs or their stats through either container.
        if(hidden)java.util.Arrays.fill(items,null);
        v.getPackets().sendItems(742,items);v.getPackets().sendItems(743,items);
        v.getRealChannel().write(Native950Packets.varcString(4669,t.getDisplayName()));
        v.getRealChannel().write(Native950Packets.varcString(4671,t.getPlayerExamineManager().getPersonalMessage()));
        v.getRealChannel().write(Native950Packets.varcString(4672,t.getClanManager()==null?"":t.getClanName()));
        bit(v,26172,t.getPlayerExamineManager().getStatus());
        bit(v,26173,t.getAppearence().getTitle());bit(v,26174,t.getAppearence().isMale()?0:1);
        v.getPackets().sendConfig(4985,hidden?1:0);
        Item hand=t.getEquipment().getItem(3);if(hand==null)hand=t.getEquipment().getItem(5);
        Native950EquipmentTypes.Type type=hand==null?null:Native950EquipmentTypes.resolve(hand.getId());
        boolean combat=t.getCombatDefinitions().isCombatStance();
        v.getPackets().sendConfig(5005,type==null?(combat?2688:2699):(combat?type.combatBas:type.bas));
        for(int[] row:SKILLS){bit(v,row[1],hidden?0:t.getSkills().getLevel(row[0]));bit(v,row[2],hidden?0:t.getSkills().getLevelForXp(row[0]));v.getPackets().sendConfig(row[3],hidden?0:(int)t.getSkills().getXp(row[0]));}
        Map<Integer,Integer> stats=Native950EquipmentCombatStats.snapshot(t);
        int[][] fields={{4964,715},{4965,3531},{4971,3532},{11208,11308},{11209,11217},{4966,1037},{4967,1038},{4968,1039},{4969,3561},{4970,717},{4972,716},{4973,3562},{4974,718},{4975,711},{4976,3563},{4977,712},{4978,713},{4979,714},{4980,3596}};
        for(int[] row:fields)v.getPackets().sendConfig(row[0],hidden?0:stats.getOrDefault(row[1],0));
        v.getPackets().sendConfig(4962,hidden?0:t.getHitpoints()*10);
        v.getPackets().sendConfig(4963,hidden?0:t.getPrayer().getPrayerpoints()*10);
        bit(v,26124,hidden?0:t.getVarsManager().getBitValue(43));bit(v,26125,hidden?0:t.getVarsManager().getBitValue(43));
        v.getPackets().sendConfig(4981,0);
        bit(v,26126,hidden?0:(int)(Native950TankArmour.tankReduction(t)*1000));
        bit(v,26127,hidden?0:(int)(Native950TankArmour.shieldReduction(t)*1000));
        // Never inherit another inspected player's unlock/completion flags.
        v.getPackets().sendConfig(7156,hidden?0:1);
    }
    private static void achievements(Player viewer,Player target){
        boolean hidden=privateInfo(viewer,target);int total=0,done=0,score=0;
        Native950Achievements.Evaluation evaluation=Native950Achievements.evaluate(target);
        for(Native950AchievementDefinitions.Definition definition:evaluation.definitions.values())if(definition.visible()){
            total++;if(!hidden&&evaluation.done(definition.id)){done++;score+=definition.points;}
        }
        viewer.getPackets().sendConfig(7152,done);viewer.getPackets().sendConfig(7153,score);
        viewer.getPackets().sendConfig(7240,hidden?0:total);
    }
    private static void bit(Player p,int id,int value){p.getVarBitManager().sendVarBit(id,value);}
    static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(a.interfaceId()!=1560&&a.interfaceId()!=1558&&a.interfaceId()!=1559)return false;
        if(!p.getInterfaceManager().containsPlayerInspectInterface())return true;
        Object value=p.getTemporaryAttributtes().get(TARGET);if(!(value instanceof View))return true;
        View view=(View)value;Player target=view.target;
        if(a.interfaceId()==1560){
            if(a.componentId()==26){close(p);return true;}
            int[] buttons={31,58,40,49,112,67,85,76,121};
            for(int tab=0;tab<buttons.length;tab++)if(a.componentId()==buttons[tab]){
                publish(p,target);if(tab==4)achievements(p,target);p.getPackets().sendExecuteScriptReverse(10775,tab);return true;
            }
        }
        // Combat hand tabs and item tooltips have cache-owned onOp scripts.
        return true;
    }
}
