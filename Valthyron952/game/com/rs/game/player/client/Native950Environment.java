package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Locale;

/** Optional local lighting cycle. These authored colours are not claimed as retail skybox presets. */
public final class Native950Environment {
    private static final Object KEY=new Object();
    private static final int FEATURE=10;
    static final long CYCLE_MS=2*60*60*1000L;
    private static final int DEFAULT=0,AUTO=1,DAWN=2,DAY=3,DUSK=4,NIGHT=5;
    private static final int[] SUN={0,0,0xffd7ab,0xffffff,0xffa570,0x8da4dc};
    private static final float[] AMBIENT={0,0,0.85f,1.1523438f,0.7f,0.45f};
    private static final int[] FOG={0,0,0xcebbac,0xc8c8c8,0x8c718a,0x3a4968};
    private Native950Environment() { }
    /** r7 uifix: the override is one packet that replaces the previous one, so this class is its only writer and
     * composes the lighting mode with the skybox row chosen on interface 623 (Native950SkyboxUi). */
    private static final class State {int applied=DEFAULT,sky=0,filter=0;}
    private static State state(Player p){Object o=p.getTemporaryAttributtes().get(KEY);if(o instanceof State)return(State)o;
        State state=new State();p.getTemporaryAttributtes().put(KEY,state);return state;}
    static int mode(Player p){byte[] value=Native950FeatureState.stored(p).get(FEATURE);
        return value!=null&&value.length==2&&value[0]==1&&value[1]>=0&&value[1]<=NIGHT?value[1]:DEFAULT;}
    static int phase(long now){return DAWN+(int)(Math.floorMod(now,CYCLE_MS)/(CYCLE_MS/4));}
    static boolean automaticArea(Player p){return p.getPlane()==0&&p.getX()>=2000&&p.getX()<4000&&p.getY()>=2400&&p.getY()<4200
        &&Native950MapAreas.resolvedAreaType(p.getX(),p.getY())==Native950MapAreas.defaultAreaType();}
    public static String command(Player p,String[] args){
        if(args.length!=1)return "Usage: ;;nxt sky default|auto|dawn|day|dusk|night";
        int selected;switch(args[0].toLowerCase(Locale.ROOT)){
            case "default":selected=DEFAULT;break;case "auto":selected=AUTO;break;case "dawn":selected=DAWN;break;
            case "day":selected=DAY;break;case "dusk":selected=DUSK;break;case "night":selected=NIGHT;break;
            default:return "Usage: ;;nxt sky default|auto|dawn|day|dusk|night";
        }
        if(p==null||!p.isNative950()||!p.isActive()||p.hasFinished()||p.getRealChannel()==null||!p.getRealChannel().isActive())return "Enter the world before changing the lighting.";
        Native950FeatureState.put(p,FEATURE,selected==DEFAULT?null:new byte[]{1,(byte)selected});
        tick(p,false,System.currentTimeMillis());
        return selected==DEFAULT?"Map lighting restored.":selected==AUTO?"Local lighting cycle enabled: two hours per day, on the main surface map.":"Local "+args[0].toLowerCase(Locale.ROOT)+" lighting selected.";
    }
    public static void tick(Player p,boolean rebuilt){tick(p,rebuilt,System.currentTimeMillis());}
    static void tick(Player p,boolean rebuilt,long now){
        if(p==null||!p.isNative950()||!p.isActive()||p.hasFinished()||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        int chosen=mode(p),next=chosen==AUTO?(automaticArea(p)?phase(now):DEFAULT):chosen;
        int sky=Native950SkyboxUi.shownSkybox(p),filter=Native950SkyboxUi.shownFilter(p);
        State state=state(p);if(next==state.applied&&sky==state.sky&&filter==state.filter&&(!rebuilt||next==DEFAULT&&sky==0&&filter==0))return;
        p.getRealChannel().write(packet(next,sky,filter));
        state.applied=next;state.sky=sky;state.filter=filter;
    }
    /** One override for the lighting mode and the skybox row; neither selected clears it. */
    static Native950Packets.Packet packet(int lighting,int skyRow){return packet(lighting,skyRow,0);}
    /** r7 uifix repair: ... and the filter row's colour remap (bit 17); nothing selected clears it. */
    static Native950Packets.Packet packet(int lighting,int skyRow,int filterRow){
        int[] sky=skyRow==0?null:Native950UiFix.sky(skyRow);
        int remap=filterRow==0?-1:Native950UiFix.remap(filterRow);
        if(sky==null&&remap<0)return lighting==DEFAULT?Native950Packets.clearEnvironment(5000):Native950Packets.environmentLighting(SUN[lighting],AMBIENT[lighting],FOG[lighting],0,5000);
        return Native950Packets.environmentOverride(lighting!=DEFAULT,SUN[lighting],AMBIENT[lighting],FOG[lighting],0,
                sky==null?-1:sky[0],sky==null?-1:sky[1],remap,remap<0?0f:Native950UiFix.remapWeight(filterRow),5000);
    }
    /** Applies a new skybox choice now rather than on the next tick. */
    static void refresh(Player p){tick(p,false,System.currentTimeMillis());}
    public static void close(Player p){p.getTemporaryAttributtes().remove(KEY);}
}
