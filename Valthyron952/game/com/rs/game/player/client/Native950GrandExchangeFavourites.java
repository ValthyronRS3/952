package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;

/** Current950 Favourites707, native container890, native search and offer-editor star. */
public final class Native950GrandExchangeFavourites {
    private static final int CONTAINER=890, MAX=18, NONE=-2;
    private static Object verified;
    private final Player player;
    private final Channel channel;
    private final Native950Navigation navigation;
    private final Thread owner=Thread.currentThread();
    private int pending=NONE, ticks;
    private List<Integer> expected=Collections.emptyList(), published=Collections.emptyList();
    public Native950GrandExchangeFavourites(Player player,Channel channel,Native950Navigation navigation) {
        this.player=player;this.channel=channel;this.navigation=navigation;
    }
    public void bootstrap() {
        if(Cache.STORE==null&&!NativeCacheVerification.isEnforced())return;
        verify();publish();
    }
    public void opened(int menu,int page) {
        if(menu!=5)return;
        cancel();if(!context())return;verify();publish();
        if(page==4)render();
        else if(page==1) {
            channel.write(Native950Packets.interfaceEvents(105,144,0,0,2));
            script(15020);
        }
    }
    public void closed(int menu,int page){if(menu==5)cancel();}
    public void close(){cancel();published=Collections.emptyList();}
    public boolean inputActive(){return pending!=NONE;}
    public boolean cancel() {
        boolean was=pending!=NONE;pending=NONE;ticks=0;expected=Collections.emptyList();
        if(was&&mounted())channel.write(Native950Packets.hideInterface(707,1,true));
        return was;
    }
    public void tick(){if(pending!=NONE&&(!available()||++ticks>100))cancel();}
    private Native950GrandExchangeUi ui(){return Native950GrandExchangeUi.forPlayer(player);}
    private boolean context(){Native950GrandExchangeUi ui=ui();return Thread.currentThread()==owner&&ui!=null&&ui.validContext()
            &&channel.isActive()&&player.getRealChannel()==channel&&player.isActive()&&!player.hasFinished()&&!player.isDead();}
    private boolean mounted(){return player.getInterfaceManager().getInterfaceParentId(707)==((1448<<16)|3);}
    private boolean available(){return context()&&navigation.isPage(5,4)&&mounted();}
    private List<Integer> current(){return new ArrayList<Integer>(Native950GrandExchange.favourites(player));}

    public boolean handle(Native950Actions.InterfaceAction action) {
        if(action.interfaceId()==105&&action.componentId()==144) {
            if(!context()||!navigation.isPage(5,1)||action.slot()!=0||action.itemId()!=-1||action.option()!=1)return true;
            int id=ui().selectedItemId();if(id<0)return true;
            List<Integer> next=current();int at=next.indexOf(id);
            if(at>=0)next.remove(at);
            else if(next.size()>=MAX){message("You can save up to eighteen Grand Exchange favourites.");return true;}
            else next.add(id);
            commit(next);return true;
        }
        if(action.interfaceId()!=707)return false;
        if(!available())return true;
        if(action.componentId()!=12||action.itemId()!=-1||action.option()!=1)return true;
        List<Integer> now=current();
        if(!now.equals(published)){cancel();publish();render();message("Your favourites changed. Please choose the item again.");return true;}
        int operation=actorOperation(action.slot(),now.size());
        if(operation<0)return true;
        int index=action.slot()/3;
        if(operation==0){cancel();ui().selectBuy(now.get(index));return true;}
        if(operation==1){cancel();now.remove(index);commit(now);return true;}
        pending=operation==3?-1:index;ticks=0;expected=new ArrayList<Integer>(now);
        // 15018 is the authored native search opener used by Add/Edit actors.
        script(15018);return true;
    }

    /** Native result packets may also be used by the offer editor; consume only our own input. */
    public boolean selection(Native950Actions.GrandExchangeItemAction action) {
        if(pending==NONE)return false;
        if(!available()){cancel();return true;}
        List<Integer> next=current();int target=pending;
        if(!next.equals(expected)){cancel();publish();render();message("Your favourites changed. Please choose the item again.");return true;}
        int id=Native950GrandExchangeCatalog.canonical(action.itemId());
        if(id<0){message("That item cannot be traded on the Grand Exchange.");return true;}
        if(next.contains(id)&&!(target>=0&&next.get(target)==id)){message("That item is already a favourite.");return true;}
        if(target<0) {
            if(next.size()>=MAX){cancel();message("You can save up to eighteen Grand Exchange favourites.");return true;}
            next.add(id);
        } else next.set(target,id);
        cancel();commit(next);return true;
    }

    private void commit(List<Integer> next) {
        Native950GrandExchange.Result result=Native950GrandExchange.setFavourites(player,next);
        if(!result.success){message(result.reason==null?"Unable to save your favourites.":result.reason);return;}
        publish();if(available())render();else if(context()&&navigation.isPage(5,1))script(15020);
    }
    private void publish() {
        published=current();int[] ids=new int[MAX],amounts=new int[MAX];Arrays.fill(ids,-1);
        for(int n=0;n<Math.min(MAX,published.size());n++){ids[n]=published.get(n);amounts[n]=1;}
        channel.write(Native950Packets.inventoryFull(CONTAINER,false,ids,amounts));
    }
    private void render() {
        if(!available())return;
        channel.write(Native950Packets.interfaceEvents(707,12,0,54,2));
        script(15011,CONTAINER);
        // Script15013 matches six supplied IDs against native price widgets. Three batches
        // cover all eighteen favourites; long stacks preserve discontinued-rare prices.
        for(int start=0;start<published.size();start+=6)script(15013,priceArguments(published,start));
    }
    static Object[] priceArguments(List<Integer> ids,int start) {
        if(start<0||start%6!=0||start>=MAX||ids.size()>MAX)throw new IllegalArgumentException("Favourite price batch");
        Object[] args=new Object[14];args[0]=CONTAINER;args[1]=0;
        for(int n=0;n<6;n++) {
            int id=start+n<ids.size()?ids.get(start+n):-1;
            args[2+n]=id;long price=id<0?0:Native950GrandExchangeCatalog.guidePrice(id);
            args[8+n]=Long.valueOf(Math.max(0,price));
        }
        return args;
    }
    /** Native15012 consumes exactly three actor children for each occupied row. */
    static int actorOperation(int actor,int size) {
        if(size<0||size>MAX||actor<0)return -1;
        if(actor<size*3)return actor%3;
        return size<MAX&&actor==size*3?3:-1;
    }
    private void script(int id,Object... args){channel.write(Native950Packets.runClientScript(id,args));}
    private void message(String text){player.sendMessage(text);}
    public static synchronized void verify() {
        if(verified==Cache.STORE&&verified!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("GE Favourites require the paired cache");
        try(InputStream input=Native950GrandExchangeFavourites.class.getResourceAsStream("/native950/ge-favourites-950.properties")) {
            if(input==null)throw new IOException("Missing Favourites pins");Properties pins=new Properties();pins.load(input);
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            for(String key:pins.stringPropertyNames()) {
                String[] p=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(p[0])].getFile(Integer.parseInt(p[1]),Integer.parseInt(p[2]));
                if(raw==null||!Native950TradeEligibility.hex(digest.digest(raw)).equals(pins.getProperty(key)))throw new IOException("GE Favourites cache drift: "+key);
            }
        }catch(Exception failure){throw new IllegalStateException("GE Favourites verification failed",failure);}
        verified=Cache.STORE;
    }
}
