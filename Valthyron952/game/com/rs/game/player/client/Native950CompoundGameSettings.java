package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;

/** Cache2721 CS2526 compound native preferences. Saved values are dropdown keys;
 * varbits carry the separate flags or enum outputs read by the current client. */
public final class Native950CompoundGameSettings {
    private static final int[] PET={4,3,6},LEGENDARY={5,4,3,8,9,6};
    private Native950CompoundGameSettings() { }

    /** Native fallback only: the shared owner must consult its saved dropdown key first. */
    public static Integer current(Player p,int struct){
        if(p==null||p.getVarsManager()==null)return null;
        if(struct==40648){
            int one=p.getVarsManager().getBitValue(47982),other=p.getVarsManager().getBitValue(49712);
            return one==other&&one>=0&&one<=6?one:0;
        }
        if(struct==41779){
            boolean players=p.getVarsManager().getBitValue(41260)==1;
            boolean npcs=p.getVarsManager().getBitValue(41261)==1;
            return players?(npcs?0:1):2;
        }
        if(struct==25701)return key(PET,p.getVarsManager().getBitValue(28964));
        if(struct==25702)return key(LEGENDARY,p.getVarsManager().getBitValue(28965));
        return null;
    }
    private static int key(int[] values,int raw){for(int i=0;i<values.length;i++)if(values[i]==raw)return i;return 0;}

    /** False for unknown ids or invalid native enum keys; never partially publishes a bad value. */
    public static boolean publish(Player p,int struct,int value){
        if(p==null||p.getRealChannel()==null||!p.getRealChannel().isActive())return false;
        // CS3873 chooses these two fields through CS13749's platform switch. A saved
        // per-character preference applies to both profiles without guessing that platform.
        if(struct==40648){if(value<0||value>6)return false;verify();bit(p,47982,value);bit(p,49712,value);return true;}
        if(struct==41779){
            if(value<0||value>2)return false;verify();
            bit(p,41260,value==2?0:1);bit(p,41261,value==1?0:1);return true;
        }
        int[] values=struct==25701?PET:struct==25702?LEGENDARY:null;
        if(values==null||value<0||value>=values.length)return false;
        verify();bit(p,struct==25701?28964:28965,values[value]);return true;
    }
    private static void bit(Player p,int id,int value){
        p.getVarsManager().setVarBit(id,value);
        p.getRealChannel().write(Native950Packets.varbitLarge(id,value));
    }
    public static void verify(){Native950QuestPinFile.verify("/native950/compound-game-settings-950.properties");}
}
