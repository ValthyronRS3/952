package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;

/** Current-cache Camera defaults and local ownership. Values are the native raw values,
 * before the Camera shake checkbox's param7524 inversion. The client initialises its own
 * sensitivities in CS8764; valid local values must survive an unsaved character bootstrap. */
public final class Native950InterfaceCameraSettings {
    private Native950InterfaceCameraSettings() { }
    private static final Object SLAYER_STATE=new Object();
    static final int SLAYER_INTERFACE=1639, SLAYER_WRAPPER=673;

    /** struct, UI365:19 row, VARC, minimum, maximum, out-of-range native fallback. */
    static final int[][] SLIDERS = {
        {4195,7169,6565,0,350,175},
        {41766,7424,2827,100,250,175},
        {41767,7425,2828,70,200,135},
        {41768,7426,2829,4,24,14},
        {41769,7427,2830,3,23,13}
    };

    public static boolean isClientInitialized(int struct) {
        for(int[] slider:SLIDERS)if(slider[0]==struct)return true;
        return false;
    }

    /** Only a fallback for reads with no saved value, never permission to publish an unsaved VARC. */
    public static int nativeDefault(int struct,int fallback) {
        for(int[] slider:SLIDERS)if(slider[0]==struct)return slider[5];
        return fallback;
    }

    public static boolean validate(int struct,int value) {
        for(int[] slider:SLIDERS)if(slider[0]==struct)return value>=slider[3]&&value<=slider[4];
        if(struct==41773)return value>=0&&value<=3;
        if(struct==41734)return value>=0&&value<=4;
        if(struct==41772||struct==1449)return value>=0&&value<=1;
        return true;
    }

    /** Enum10750: Off, top-right, bottom-right, bottom-left, top-left. The enabled bit
     * and component position are separate native values; neither can store the whole option. */
    public static void publishSlayer(Player p,int ordinal) {
        if(p==null||!p.isNative950()||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        if(ordinal<0||ordinal>4)throw new IllegalArgumentException("Invalid Slayer counter position");
        verifyCacheBindings();
        p.getVarsManager().setVarBit(28385,ordinal==0?0:1);
        p.getRealChannel().write(Native950Packets.varbitLarge(28385,ordinal==0?0:1));
        if(ordinal==0) {
            int parent=p.getInterfaceManager().getInterfaceParentId(SLAYER_INTERFACE);
            if(parent==(1477<<16|SLAYER_WRAPPER)) {
                p.getRealChannel().write(Native950Packets.closeSub(1477,SLAYER_WRAPPER));
                p.getRealChannel().write(Native950Packets.hideInterface(1477,SLAYER_WRAPPER,true));
                p.getInterfaceManager().unregisterNativeOpen(SLAYER_INTERFACE);
            }
            p.getTemporaryAttributtes().remove(SLAYER_STATE);return;
        }
        if(p.getInterfaceManager().getInterfaceParentId(SLAYER_INTERFACE)!=(1477<<16|SLAYER_WRAPPER)) {
            p.getRealChannel().write(Native950Packets.openSub(1477,SLAYER_WRAPPER,SLAYER_INTERFACE,true));
            p.getInterfaceManager().registerNativeOpen(SLAYER_INTERFACE,1477,SLAYER_WRAPPER);
        }
        // Native950InterfaceBootstrap starts layout1031 hidden, including its wrapper.
        p.getRealChannel().write(Native950Packets.hideInterface(1477,SLAYER_WRAPPER,false));
        // CS13686 resolves layout1031/struct31711 and the native corner enum. It also
        // supplies native defaults if the layout's dynamic component parameters are absent.
        p.getRealChannel().write(Native950Packets.runClientScript(13686,ordinal));
        p.getTemporaryAttributtes().remove(SLAYER_STATE);refreshSlayer(p,ordinal);
    }

    /** A task may change through assignment, cancellation, extension or a kill. Diff the
     * actual native skill state so all those paths update the counter without duplicate saves. */
    public static void tick(Player p) {
        Object previous=p.getTemporaryAttributtes().get(SLAYER_STATE);
        if(previous instanceof int[]&&p.getInterfaceManager().getInterfaceParentId(SLAYER_INTERFACE)==(1477<<16|SLAYER_WRAPPER))
            refreshSlayer(p,((int[])previous)[0]);
    }

    private static void refreshSlayer(Player p,int ordinal) {
        Native950Slayer.State task=p.getNative950Slayer();
        int[] values={ordinal,task.hasTask()?task.categoryId():0,task.hasTask()?task.remaining():0,task.points(),task.streak()};
        Object old=p.getTemporaryAttributtes().get(SLAYER_STATE);
        if(old instanceof int[]&&Arrays.equals((int[])old,values))return;
        // CS7469 uses enum1563 and VARP185; CS9031 uses VARP183. The old string4967
        // and streak bit9074 no longer drive this current-cache counter.
        p.getVarsManager().forceSendVar(185,values[1]);
        p.getVarsManager().forceSendVar(183,values[2]);
        p.getVarsManager().forceSendVarBit(9071,values[3]);
        p.getVarsManager().forceSendVar(10077,values[4]);
        p.getTemporaryAttributtes().put(SLAYER_STATE,values);
    }

    public static void verifyCacheBindings() {
        Native950QuestPinFile.verify("/native950/interface-camera-settings-950-pins.properties");
    }
}
