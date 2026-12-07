package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

/** Server mounts the cache's achievement browser; native CS2 owns category/detail expansion. */
public final class Native950AchievementsUi {
    private static final Object SELECT=new Object();
    private static final int DISABLED_TABS=44754;
    private static final int[] TAB_BACKGROUNDS={13,18,30,35,25};
    private final Player player;private final Channel channel;
    private boolean open;private int mounted=-1,tab=1;
    public Native950AchievementsUi(Player p,Channel c){player=p;channel=c;}
    public static void selectOnOpen(Player p,int task){if(Native950ActivityTracker.validAchievement(task))p.getTemporaryAttributtes().put(SELECT,task);}
    public boolean isOpen(){return open;}
    public int selectedTab(){return tab;}
    public void opened(int menu,int page){
        if(menu!=0||page!=4)return;Native950BossRecords.verify();boolean refresh=open;open=true;
        Native950BossRecords.publish(player,channel);
        Native950FletchingMasterwork.publish(player);
        Native950FarmingSpiritTrees.publish(player);
        Native950DgTasks.publish(player);
        Native950CraftingMasterwork.publish(player);
        Native950Achievements.refresh(player);
        Object selected=player.getTemporaryAttributtes().remove(SELECT);if(selected instanceof Integer)tab=1;
        for(int button:new int[]{12,17,22,23,24})channel.write(Native950Packets.interfaceEvents(1850,button,-1,-1,2));
        // Repeated management-header clicks refresh progress without destroying
        // the native browser's expanded rows and selection. An explicit task link
        // still opens its target browser even while this page is already visible.
        if(!refresh||selected instanceof Integer)show(tab);
        if(selected instanceof Integer){setVar(9607,(Integer)selected);channel.write(Native950Packets.runClientScript(15362,(1851<<16)|10,(1851<<16)|11));}
    }
    public void closed(int menu,int page){if(menu!=0||page!=4||!open)return;unmount();open=false;}
    private boolean live(){return open&&player.isActive()&&!player.hasFinished()&&!player.isDead()&&channel==player.getRealChannel()&&channel.isActive()
        &&player.getInterfaceManager().getInterfaceParentId(1850)==((1448<<16)|3);}
    private void show(int next){
        tab=next;unmount();
        // CS8949 bit-tests this value as a disabled-tab mask; it is not the selected
        // tab ordinal. Every browser here is available, while its content retains
        // its own earned-progress/requirement checks. CS13316 owns the highlight.
        player.getVarsManager().setVarBit(DISABLED_TABS,0);channel.write(Native950Packets.varbitSmall(DISABLED_TABS,0));
        channel.write(Native950Packets.runClientScript(13316,(1850<<16)|TAB_BACKGROUNDS[next]));
        boolean tracker=next==4;
        channel.write(Native950Packets.hideInterface(1448,5,!tracker));channel.write(Native950Packets.hideInterface(1448,7,!tracker));
        if(tracker){channel.write(Native950Packets.runClientScript(9057,1));channel.write(Native950Packets.runClientScript(13585));return;}
        int face=next==0?1852:next==3?1329:1851;mounted=face;
        channel.write(Native950Packets.openSub(1850,29,face,true));player.getInterfaceManager().registerNativeOpen(face,1850,29);
        if(face==1329){
            channel.write(Native950Packets.runClientScript(19854));
            for(int button:new int[]{32,81,96,111,126,141,172,173,174,175,63,66})channel.write(Native950Packets.interfaceEvents(1329,button,-1,-1,2));
        }
        if(face==1851){
            // The CS2 tree creates its own category rows, subcategories, achievement descriptions,
            // requirements, progress and detail toggles from cache index 57. No invented completion.
            player.getVarsManager().setVarBit(48340,1);player.getVarsManager().setVarBit(48341,1);
            channel.write(Native950Packets.varbitSmall(48340,1));channel.write(Native950Packets.varbitSmall(48341,1));
            setVar(9607,-1); //1851:9 onLoad builds15344 once; it appends drawing children and must not be repeated.
            channel.write(Native950Packets.interfaceEvents(1851,11,0,9,2));
            channel.write(Native950Packets.interfaceEvents(1851,21,0,255,2));
            channel.write(Native950Packets.interfaceEvents(1851,40,0,65534,62));
            for(int button:new int[]{37,45,47})channel.write(Native950Packets.interfaceEvents(1851,button,-1,-1,2));
            int ordinal=next==2?2:0;
            channel.write(Native950Packets.runClientScript(15353,(1851<<16)|10,(1851<<16)|11,ordinal));
        }
    }
    private void unmount(){
        if(mounted!=-1&&player.getInterfaceManager().getInterfaceParentId(mounted)==((1850<<16)|29)){
            channel.write(Native950Packets.closeSub(1850,29));player.getInterfaceManager().unregisterNativeOpen(mounted);
        }mounted=-1;
    }
    public boolean handle(InterfaceAction a){
        if(!live())return false;
        if(a.interfaceId()==1850){
            if(a.option()!=1||a.slot()!=-1||a.itemId()!=-1)return true;
            int[] buttons={12,17,22,23,24};for(int i=0;i<buttons.length;i++)if(a.componentId()==buttons[i]){show(i);return true;}return true;
        }
        if(a.interfaceId()==1851&&mounted==1851&&player.getInterfaceManager().getInterfaceParentId(1851)==((1850<<16)|29)){
            if(a.componentId()==37||a.componentId()==45||a.componentId()==47){
                if(a.option()!=1||a.slot()!=-1||a.itemId()!=-1)return true;
                int bit=a.componentId()==37?48340:a.componentId()==45?48341:37059;
                int value=1-player.getVarsManager().getBitValue(bit);player.getVarsManager().setVarBit(bit,value);channel.write(Native950Packets.varbitSmall(bit,value));
                // Rebuild the current native category after changing the filter; keep the panel mounted.
                channel.write(Native950Packets.runClientScript(15361));return true;
            }
            // 11 category,21 subcategory and40 detail toggles have cache-authored onOp scripts.
            // They mutate only the client's selection/expanded row, never earned progress.
            return a.componentId()==11||a.componentId()==21||a.componentId()==40;
        }
        return (a.interfaceId()==1329&&mounted==1329)||(a.interfaceId()==1852&&mounted==1852)||(tab==4&&(a.interfaceId()==1855||a.interfaceId()==1895));
    }
    private void setVar(int id,int value){player.getVarsManager().setVar(id,value);channel.write(Native950Packets.varp(id,value));}
}
