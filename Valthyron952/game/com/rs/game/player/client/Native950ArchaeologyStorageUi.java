package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Properties;

/** Actual read-only material catalogue. The cache owns categories, tooltips and detail popups. */
public final class Native950ArchaeologyStorageUi {
    static final int FACE=477,CONTAINER=885,ROOT=1477,HOST=736,WRAPPER=733;
    private static final Object KEY=new Object();
    private static Object verified;
    private static final class View {
        final Channel channel;final long opened;int[] balances;
        View(Player p){channel=p.getRealChannel();opened=com.rs.utils.Utils.currentTimeMillis();}
    }
    private static View state(Player p){Object s=p==null?null:p.getTemporaryAttributtes().get(KEY);return s instanceof View?(View)s:null;}
    private static boolean live(Player p,View v){return p!=null&&v!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()
            &&v.channel==p.getRealChannel()&&v.channel!=null&&v.channel.isActive();}
    static boolean isOpen(Player p){View v=state(p);return live(p,v)&&p.getInterfaceManager().getInterfaceParentId(FACE)==(ROOT<<16|HOST);}
    public static void show(Player p){
        if(p==null||!p.isNative950()||!p.isActive()||p.hasFinished()||p.isDead()||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        verify();Native950MaterialTransfer.close(p);close(p);View v=new View(p);p.getTemporaryAttributtes().put(KEY,v);
        publish(p,v);
        v.channel.write(Native950Packets.runClientScript(11145,520,436,0,0,ROOT<<16|WRAPPER));
        v.channel.write(Native950Packets.runClientScript(11145,520,420,0,0,ROOT<<16|HOST));
        v.channel.write(Native950Packets.openSub(ROOT,HOST,FACE,false));p.getInterfaceManager().registerNativeOpen(FACE,ROOT,HOST);
        v.channel.write(Native950Packets.hideInterface(ROOT,WRAPPER,false));
        v.channel.write(Native950Packets.interfaceEvents(FACE,11,-1,-1,2));
        v.channel.write(Native950Packets.runClientScript(1364));
        int[] stock=Native950Archaeology.materials(p);
        if(stock[0]>0||stock[1]>0)p.sendMessage("Tutorial materials remain stored separately and can be withdrawn through the workbench menu.");
    }
    private static void publish(Player p,View v){
        int[] stock=Native950Archaeology.materials(p),ids=new int[45],amounts=new int[45];Arrays.fill(ids,-1);
        // Native enum order differs from the historical append-only save slots. Map by identity.
        RS3ClientScriptMap materials=RS3ClientScriptMap.getMap(14058);int at=0;
        for(int n=2;n<47;n++){
            int id=materials.getIntValue(n),slot=Native950Archaeology.materialSlot(id);
            if(slot<0)throw new IllegalStateException("Missing saved material identity "+id);
            if(stock[slot]>0){ids[at]=id;amounts[at]=stock[slot];}at++;
        }
        v.channel.write(Native950Packets.inventoryFull(CONTAINER,false,ids,amounts));v.balances=stock;
    }
    static void tick(Player p){View v=state(p);if(v==null)return;if(!isOpen(p)){close(p);return;}
        if(!Arrays.equals(v.balances,Native950Archaeology.materials(p)))publish(p,v);
    }
    static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(a.interfaceId()!=FACE)return false;
        if(!isOpen(p)){close(p);return true;}
        if(a.option()==1&&a.componentId()==11&&a.slot()==-1&&a.itemId()==-1)close(p);
        // Detail Close21 is client-local14958. Unknown or forged item operations never mutate storage.
        return true;
    }
    static boolean closeModal(Player p){View v=state(p);if(v==null)return false;
        if(!isOpen(p)){close(p);return false;}
        if(com.rs.utils.Utils.currentTimeMillis()-v.opened>=1500)close(p);return true;
    }
    public static void close(Player p){View v=state(p);if(v==null)return;
        boolean mounted=v.channel==p.getRealChannel()&&v.channel!=null&&v.channel.isActive()
                &&p.getInterfaceManager().getInterfaceParentId(FACE)==(ROOT<<16|HOST);
        p.getTemporaryAttributtes().remove(KEY);if(!mounted)return;
        p.getInterfaceManager().unregisterNativeOpen(FACE);v.channel.write(Native950Packets.closeSub(ROOT,HOST));
        v.channel.write(Native950Packets.hideInterface(ROOT,WRAPPER,true));
        v.channel.write(Native950Packets.runClientScript(11145,512,352,0,0,ROOT<<16|WRAPPER));
        v.channel.write(Native950Packets.runClientScript(8389));v.channel.write(Native950Packets.runClientScript(1364));
    }
    public static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Material catalogue requires paired950cache");
        try(InputStream in=Native950ArchaeologyStorageUi.class.getResourceAsStream("/native950/archaeology-storage-ui-950.properties")){
            if(in==null)throw new IllegalStateException("Missing material catalogue pins");Properties pins=new Properties();pins.load(in);
            if(pins.size()!=89)throw new IllegalStateException("Material catalogue pin count changed");
            for(String key:pins.stringPropertyNames()){
                String[] f=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));
                if(raw==null)throw new IllegalStateException("Missing material UI asset "+key);StringBuilder h=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))h.append(String.format("%02x",b&255));
                if(!h.toString().equals(pins.getProperty(key)))throw new IllegalStateException("Changed material UI asset "+key);
            }
        }catch(Exception e){throw new IllegalStateException("Material catalogue cache verification failed",e);}
        verified=Cache.STORE;
    }
}
