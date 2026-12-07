package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950CacheReader;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.util.*;

/** Current-cache boss information browser. Navigation owns753; this never starts encounters. */
public final class Native950Beasts {
    private static final Properties DATA=load();
    private static final int[] BOSSES=ids(DATA.getProperty("bosses"));
    private static Object verifiedStore;
    private final Player player;
    private final Channel channel;
    private boolean open,category;
    private int selected=0,categoryId=0,collection=-1;
    private final Native950AchievementsUi achievements;
    private final Native950ActivityTracker tracker;
    private final java.util.function.IntConsumer achievementOpener;
    private static final Object KEY=new Object();
    public Native950Beasts(Player player,Channel channel){this(player,channel,null);}
    public Native950Beasts(Player player,Channel channel,java.util.function.IntConsumer achievementOpener){
        this.player=Objects.requireNonNull(player);this.channel=Objects.requireNonNull(channel);this.achievementOpener=achievementOpener;
        this.tracker=new Native950ActivityTracker(player,channel,achievementOpener);this.achievements=new Native950AchievementsUi(player,channel);player.getTemporaryAttributtes().put(KEY,this);
    }
    public boolean collectionOpen(){return collection>=0&&player.getRealChannel()==channel&&channel.isActive()&&player.getInterfaceManager().getInterfaceParentId(656)==((1477<<16)|731);}
    public int collectionOrdinal(){return collection;}
    public static boolean closeOverlay(Player p){Object v=p.getTemporaryAttributtes().get(KEY);if(!(v instanceof Native950Beasts))return false;Native950Beasts b=(Native950Beasts)v;if(!b.collectionOpen())return false;b.closeCollection();return true;}
    public boolean isOpen(){return open;}
    public int selectedBoss(){return BOSSES[selected];}
    /** BOSSAUTH gwd1: the 861 instance timer's "Collection log" button - with the browser open, select the row of {@code log}'s boss and show that log (656). */
    public boolean openBossLog(int log){if(!open||Native950BossRecords.ordinal(log)<0)return false;if(categoryId==0)for(int i=0;i<BOSSES.length;i++){Native950BossRecords.Boss b=Native950BossRecords.BOSSES.get(BOSSES[i]);if(b!=null&&b.log==log){selected=i;details();break;}}openCollection(log);return collectionOpen();}
    public static int size(){return BOSSES.length;}
    public void bootstrapTracker(){tracker.bootstrap();}
    public boolean handleTracker(InterfaceAction action){return tracker.handle(action);}
    public void restored(int face){tracker.restored(face);}
    public void opened(int menu,int page){
        tracker.opened(menu,page);
        achievements.opened(menu,page);
        Native950HeroSummary.opened(player,channel,menu,page);
        if(menu!=3||page!=5)return;
        verifyCacheBindings();Native950BossRecords.verify();open=true;category=false;Native950BossRecords.publish(player,channel);
        //753:0 onLoad794 clears the list and installs hooks;3371 actually draws enum9031.
        channel.write(Native950Packets.varp(4517,categoryId));
        channel.write(Native950Packets.runClientScript(3371));
        channel.write(Native950Packets.interfaceEvents(753,5,0,BOSSES.length-1,2));
        channel.write(Native950Packets.interfaceEvents(753,120,-1,-1,2));
        details();
        for(int c:new int[]{72,98,109})channel.write(Native950Packets.interfaceEvents(753,c,-1,-1,2));
    }
    public void closed(int menu,int page){
        tracker.closed(menu,page);
        achievements.closed(menu,page);
        if(menu!=3||page!=5||!open)return;
        open=false;closeCategory();closeCollection();
        channel.write(Native950Packets.interfaceEvents(753,5,0,BOSSES.length-1,0));
        channel.write(Native950Packets.interfaceEvents(753,120,-1,-1,0));
    }
    public boolean handle(InterfaceAction a){
        if(tracker.handle(a)||achievements.handle(a))return true;
        if(!open||player.getInterfaceManager().getInterfaceParentId(753)!=(1448<<16|3)
          ||player.getRealChannel()!=channel||!channel.isActive()||player.isDead())return false;
        if(a.interfaceId()==656)return handleCollection(a);
        if(a.interfaceId()==1477&&a.componentId()==897){
            if(!category)return false;closeCategory();
            if(a.option()==1&&a.itemId()==-1&&a.slot()>=0&&a.slot()<3){
                categoryId=a.slot();channel.write(Native950Packets.varp(4517,categoryId));
                channel.write(Native950Packets.runClientScript(3371));
                channel.write(Native950Packets.runClientScript(categoryId==2?5511:6732));if(categoryId==0)details();
            }return true;
        }
        if(a.interfaceId()!=753)return false;
        if(a.componentId()==81&&a.slot()==-1&&a.itemId()==-1&&categoryId==0){
            int task=Native950BossRecords.BOSSES.get(selectedBoss()).achievement;
            if(a.option()==1){if(achievementOpener!=null)achievementOpener.accept(task);}
            else if(a.option()==2){tracker.trackAchievement(task,tracker.isAchievementTracked(task));achievementActions();}
            else if(a.option()==3){tracker.favouriteAchievement(task,tracker.isAchievementFavourite(task));achievementActions();}
            return true;
        }
        if(a.option()!=1||a.itemId()!=-1)return true;
        if(a.componentId()==5&&categoryId==0&&a.slot()>=0&&a.slot()<BOSSES.length){selected=a.slot();details();return true;}
        if(a.componentId()==120&&a.slot()==-1){category=true;channel.write(Native950Packets.interfaceEvents(1477,897,0,2,2));return true;}
        if(a.slot()!=-1)return true;
        if(a.componentId()==72||a.componentId()==98){openCollection(Native950BossRecords.BOSSES.get(selectedBoss()).log);return true;}
        if(a.componentId()==109){channel.write(Native950Packets.gameMessage(0,"The Slayer collection log is separate from the boss collection log."));return true;}
        return true;
    }
    private void openCollection(int log){
        int ordinal=Native950BossRecords.ordinal(log);if(ordinal<0)return;closeCategory();closeCollection();
        if(player.getInterfaceManager().containsInterfaceAtParent(1477,731))return;
        // Current slot1040 is wrapper728 / content730; mounting onto728 itself breaks frame sizing.
        Native950BossRecords.publish(player,channel);collection=ordinal;
        channel.write(Native950Packets.varp(9212,2631));channel.write(Native950Packets.varp(9213,ordinal));
        channel.write(Native950Packets.runClientScript(11145,650,450,0,0,(1477<<16)|729));
        channel.write(Native950Packets.openSub(1477,731,656,true));player.getInterfaceManager().registerNativeOpen(656,1477,731);
        channel.write(Native950Packets.hideInterface(1477,729,false));
        channel.write(Native950Packets.interfaceEvents(656,31,0,Native950BossRecords.LOGS.length-1,2));
        channel.write(Native950Packets.interfaceEvents(656,20,0,511,1024));
        for(int c:new int[]{12,13,27,51,52,53,54,56})channel.write(Native950Packets.interfaceEvents(656,c,-1,-1,2));
        channel.write(Native950Packets.runClientScript(14772,1));
    }
    private boolean handleCollection(InterfaceAction a){
        if(!collectionOpen())return true;
        if(a.componentId()==20&&a.option()==10){int[] items=Native950BossRecords.items(Native950BossRecords.LOGS[collection]);
            if(a.slot()>=0&&a.slot()<items.length&&(a.itemId()==-1||a.itemId()==items[a.slot()]))
                channel.write(Native950Packets.gameMessage(0,Native950Production.name(items[a.slot()])+": "+Native950BossRecords.collected(player,items[a.slot()])+" recorded boss drops."));return true;}
        if(a.option()!=1||a.itemId()!=-1)return true;
        if(a.componentId()==31&&a.slot()>=0&&a.slot()<Native950BossRecords.LOGS.length){collection=a.slot();channel.write(Native950Packets.varp(9213,collection));channel.write(Native950Packets.runClientScript(14772,1));return true;}
        if(a.slot()!=-1)return true;
        if(a.componentId()==27){closeCollection();return true;}
        if(a.componentId()==12){Native950BossRecords.favourite(player,collection);Native950BossRecords.publish(player,channel);channel.write(Native950Packets.runClientScript(14775));return true;}
        if(a.componentId()>=51&&a.componentId()<=54){int mask=1<<(a.componentId()-51);Native950BossRecords.toggleShare(player,mask);Native950BossRecords.publish(player,channel);return true;}
        return true;
    }
    private void closeCollection(){
        boolean owned=collectionOpen();collection=-1;if(!owned)return;
        channel.write(Native950Packets.closeSub(1477,731));player.getInterfaceManager().unregisterNativeOpen(656);channel.write(Native950Packets.hideInterface(1477,729,true));
    }
    private void details(){
        channel.write(Native950Packets.varc(4486,Native950BossRecords.kills(player,BOSSES[selected])));
        for(int id:new int[]{4487,4488,4489})channel.write(Native950Packets.varc(id,0));
        channel.write(Native950Packets.varc(4485,BOSSES[selected]));
        channel.write(Native950Packets.runClientScript(3869));
        achievementActions();
    }
    private void achievementActions(){
        int task=Native950BossRecords.BOSSES.get(selectedBoss()).achievement,hash=(753<<16)|81;
        //10370 is the cache's explicit IF_SETOP wrapper, independent of the VM active component.
        channel.write(Native950Packets.runClientScript(10370,2,hash,tracker.isAchievementTracked(task)?"Unpin achievement":"Pin achievement"));
        channel.write(Native950Packets.runClientScript(10370,3,hash,tracker.isAchievementFavourite(task)?"Unfavourite achievement":"Favourite achievement"));
        channel.write(Native950Packets.interfaceEvents(753,81,-1,-1,14));
    }
    private void closeCategory(){
        if(category){channel.write(Native950Packets.runClientScript(10444));channel.write(Native950Packets.interfaceEvents(1477,897,0,2,0));}
        category=false;
    }
    public static synchronized void verifyCacheBindings(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Boss browser requires the paired950 cache");
        if(verifiedStore==Cache.STORE)return;
        Native950CacheReader reader=new Native950CacheReader.Flat();
        for(String key:DATA.stringPropertyNames())if(key.startsWith("pin.")){
            String[] id=key.substring(4).split("/");String hash=reader.sha256(Integer.parseInt(id[0]),Integer.parseInt(id[1]),Integer.parseInt(id[2]));
            if(!DATA.getProperty(key).equals(hash))throw new IllegalStateException("Changed boss browser cache "+key);
        }
        for(int i=0;i<BOSSES.length;i++)if(reader.enumInt(9031,i)!=BOSSES[i])throw new IllegalStateException("Changed boss row "+i);
        verifiedStore=Cache.STORE;
    }
    private static Properties load(){
        Properties p=new Properties();try(InputStream in=Native950Beasts.class.getResourceAsStream("/native950/beasts-950.properties")){
            if(in==null)throw new IllegalStateException("Missing boss browser catalog");p.load(in);
        }catch(java.io.IOException ex){throw new IllegalStateException(ex);}
        if(!"1".equals(p.getProperty("catalog.version")))throw new IllegalStateException("Unknown boss browser catalog");return p;
    }
    private static int[] ids(String value){String[] raw=value.split(",");int[] ids=new int[raw.length];for(int i=0;i<ids.length;i++)ids[i]=Integer.parseInt(raw[i]);return ids;}
}
