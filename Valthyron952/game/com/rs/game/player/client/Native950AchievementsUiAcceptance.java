package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual encrypted tab clicks must never become bits in the native disabled-tab mask. */
public final class Native950AchievementsUiAcceptance {
    private static int checks;
    private static final int[] BUTTONS={12,17,22,23,24};
    private static final int[] BACKGROUNDS={13,18,30,35,25};
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static int readInt(byte[] b,int at){return (b[at]&255)<<24|(b[at+1]&255)<<16|(b[at+2]&255)<<8|b[at+3]&255;}
    private static void view(Native950ProductionThirdPassAcceptance.Fixture f,int tab,int mark){
        check(f.player.getVarsManager().getBitValue(44754)==0,"Tab "+tab+" must not lock another browser");
        boolean mask=false,highlight=false;
        for(int i=mark;i<f.captured.size();i++){
            Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket packet=f.captured.get(i);byte[] b=packet.body;
            // Literal VARBIT_SMALL fixture: unchanged-value+128, little-endian id44754.
            if(packet.kind==ServerPacket.VARBIT_SMALL&&b.length==3&&(b[1]&255)==0xd2&&(b[2]&255)==0xae){
                check((b[0]&255)==0x80,"Outgoing tab availability must be mask0, not selected ordinal");mask=true;
            }
            if(packet.kind==ServerPacket.RUNCLIENTSCRIPT&&b.length==10&&b[0]=='i'&&b[1]==0&&readInt(b,6)==13316){
                check(readInt(b,2)==((1850<<16)|BACKGROUNDS[tab]),"Selected highlight must target the shown browser");highlight=true;
            }
        }
        check(mask&&highlight,"Browser transition publishes separate availability and selection");
        int face=tab==0?1852:tab==3?1329:tab==4?-1:1851;
        if(face!=-1)check(f.player.getInterfaceManager().getInterfaceParentId(face)==((1850<<16)|29),"Correct browser remains mounted");
        else check(f.player.getInterfaceManager().getInterfaceParentId(1851)==-1&&f.player.getInterfaceManager().getInterfaceParentId(1852)==-1&&f.player.getInterfaceManager().getInterfaceParentId(1329)==-1,"Tracker retires the previous browser");
        check(Native950BossRecords.kills(f.player,28652)==1,"Browsing preserves earned boss progress");
    }
    private static void run(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{
        Field guide=Native950Interactions.class.getDeclaredField("skillGuide");guide.setAccessible(true);
        Native950Navigation nav=((Native950SkillGuide)guide.get(f.input)).navigation();
        Method open=Native950Navigation.class.getDeclaredMethod("open",int.class,int.class);open.setAccessible(true);
        Native950BossRecords.recordKill(f.player,50);f.drain();
        f.player.getVarsManager().setVarBit(44754,3); // stale mask left by the old Combat Mastery route
        int mark=f.captured.size();open.invoke(nav,0,4);f.drain();view(f,1,mark);
        for(int pass=0;pass<2;pass++)for(int tab=0;tab<BUTTONS.length;tab++){
            mark=f.captured.size();f.nativeButton(1850,BUTTONS[tab],-1,-1);f.drain();view(f,tab,mark);
            int opens=f.count(ServerPacket.IF_OPENSUB),closes=f.count(ServerPacket.IF_CLOSESUB);
            f.nativeButton(1477,715,15,-1);f.drain();
            check(f.count(ServerPacket.IF_OPENSUB)==opens&&f.count(ServerPacket.IF_CLOSESUB)==closes,
                    "Repeated Achievements header preserves tab "+tab+" and its native browser state");
        }
        // Reopening remembers the panel and restores its highlight without a native click.
        nav.close();f.drain();mark=f.captured.size();open.invoke(nav,0,4);f.drain();view(f,4,mark);
        f.nativeButton(1850,17,0,-1);f.nativeButton(1850,12,-1,4151);f.drain();
        check(f.player.getVarsManager().getBitValue(44754)==0&&f.player.getInterfaceManager().getInterfaceParentId(1851)==-1,"Forged row/item claims cannot select or lock a tab");
        int task=Native950BossRecords.BOSSES.get(28652).achievement;
        Native950AchievementsUi.selectOnOpen(f.player,task);mark=f.captured.size();
        open.invoke(nav,0,4);f.drain();view(f,1,mark);
        check(Integer.valueOf(task).equals(f.varps.get(9607))&&f.scripts.contains(15362),
                "Explicit task selection still opens the achievement browser from an already visible Tracker tab");
        int opens=f.count(ServerPacket.IF_OPENSUB),closes=f.count(ServerPacket.IF_CLOSESUB);
        f.nativeButton(1477,715,15,-1);f.drain();
        check(f.count(ServerPacket.IF_OPENSUB)==opens&&f.count(ServerPacket.IF_CLOSESUB)==closes&&Integer.valueOf(task).equals(f.varps.get(9607)),
                "Repeated header preserves the selected achievement");
        nav.close();f.drain();mark=f.captured.size();f.nativeButton(1850,23,-1,-1);f.drain();
        check(f.captured.size()==mark&&f.player.getVarsManager().getBitValue(44754)==0,"Closed-tab replay cannot change availability");
    }
    public static void main(String[] args)throws Exception{
        Cache.initFlatReadOnly(Paths.get(args[0]));System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Native950BossRecords.verify();
        Native950World.getInstance().execute(()->{try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){run(f);}return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS achievement sidebar: "+checks+" checks; all five tabs twice, exact mask/highlight packets, repeat headers without remount, pending task links, reopen, malformed/stale input and earned progress.");System.exit(0);
    }
}
