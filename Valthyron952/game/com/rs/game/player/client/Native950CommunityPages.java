package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.*;
import java.security.MessageDigest;
import java.util.Properties;

/** Native empty states for pages whose retail services have no local backend.
 * Does not register a poll, invent an event, award a challenge or replace the management shell.
 */
public final class Native950CommunityPages {
    private Native950CommunityPages(){}
    private static boolean mounted(Player p,int face,int host){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&p.getInterfaceManager().getInterfaceParentId(face)==((1448<<16)|host);}
    /** Called after the normal management-page mount/render, and on same-page refresh. */
    public static void opened(Player p,int menu,int page){
        if(menu==4&&page==1&&mounted(p,1029,3)){
            verify();
            //1029's authored loading overlay99 supplies a centred message102. Remove only its
            //spinner101 and shade100; hide the sample polls and retail subscribe/forum branches.
            hide(p,1029,true,2,8,61,100,101,103,107);hide(p,1029,false,0,1,99,102);
            text(p,1029,102,"No local polls are currently available.");
        }else if(menu==4&&page==6&&mounted(p,1784,3)&&mounted(p,1802,5)){
            verify();
            //12693's native no-event pane is1784:6.1802 contains retail event/shop/reward
            //details; hide its root so a dated cache entry cannot advertise unimplemented rewards.
            hide(p,1802,true,0);hide(p,1784,true,3,4);hide(p,1784,false,5,6,1);
            text(p,1784,1,"No local seasonal events are currently active.");
        }else if(menu==3&&page==3&&mounted(p,1343,3)){
            verify();
            //18244/18250 otherwise interpret zero challenge state as completed/basic challenges.
            //Use the existing empty details pane80; hide daily/weekly progress and claim controls.
            hide(p,1343,true,6,27,28,29,30,43,56,59,79,81);hide(p,1343,false,0,1,26,38,39,40,80,42);
            text(p,1343,42,"Daily challenges are not available on this server.");
        }
    }
    private static void hide(Player p,int face,boolean hidden,int...children){for(int child:children)p.getRealChannel().write(Native950Packets.hideInterface(face,child,hidden));}
    private static void text(Player p,int face,int child,String text){p.getRealChannel().write(Native950Packets.interfaceText(face,child,text));}
    private static Object verified;
    public static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Community pages require paired950 cache");
        try(InputStream in=Native950CommunityPages.class.getResourceAsStream("/native950/community-pages-950.properties")){
            Properties pins=new Properties();if(in==null)throw new IOException("Missing Community page bindings");pins.load(in);
            for(String key:pins.stringPropertyNames()){
                String[] ids=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(ids[0])].getFile(Integer.parseInt(ids[1]),Integer.parseInt(ids[2]));
                if(raw==null)throw new IOException("Missing "+key);StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!hash.toString().equals(pins.getProperty(key)))throw new IOException("Changed "+key);
            }
        }catch(Exception failure){throw new IllegalStateException("Community page cache verification failed",failure);}
        verified=Cache.STORE;
    }
}
