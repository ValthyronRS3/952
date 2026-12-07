package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.content.InterfaceManager.MainInterfaceComponents;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.ArrayDeque;
import java.util.Deque;

/** Cache 1853 notification in the Task Complete HUD slot. Display only; never awards progress. */
final class Native950AchievementPopup {
    static final int INTERFACE=1853, ROOT=1477, HOST=626, WRAPPER=623;
    // Cache timer 13321 fades over 200 client cycles; eight server ticks allow 4.8 seconds.
    static final int DISPLAY_TICKS=8;
    private static final Object KEY=new Object();
    private static final class Notice {
        final String key, title, name, detail;
        final int icon;
        Notice(String key, String title, String name, String detail, int icon) {
            this.key = key; this.title = title; this.name = name; this.detail = detail; this.icon = icon;
        }
    }
    private static final class State {
        final Deque<Notice> pending=new ArrayDeque<>();
        Notice current;
        int remaining;
    }
    private Native950AchievementPopup() { }
    static void verify(){Native950QuestPinFile.verify("/native950/achievement-popup-950.properties");}
    private static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()
            &&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private static State state(Player p){return (State)p.getTemporaryAttributtes().get(KEY);}
    private static boolean mounted(Player p){return p.getInterfaceManager().getInterfaceParentId(INTERFACE)==((ROOT<<16)|HOST);}
    /** Called only after the new completion has been saved to achievement history. */
    static void earned(Player p,Native950AchievementDefinitions.Definition d){
        if(d==null||!d.visible())return;
        offer(p,new Notice("a"+d.id,"<col=ffcc66>ACHIEVEMENT COMPLETE!</col>",d.name,d.description,d.icon));
    }
    /** The same banner, with the caller's own title and lines. A league task uses this. */
    static void notice(Player p,String title,String name,String detail){
        if(title==null||name==null)return;
        offer(p,new Notice("n"+title+"\0"+name,title,name,detail==null?"":detail,-1));
    }
    private static void offer(Player p,Notice notice){
        if(!ready(p))return;
        State s=state(p);
        if(s==null){s=new State();p.getTemporaryAttributtes().put(KEY,s);}
        if(s.current!=null&&s.current.key.equals(notice.key))return;
        for(Notice queued:s.pending)if(queued.key.equals(notice.key))return;
        s.pending.addLast(notice);
        showNext(p,s);
    }
    private static void showNext(Player p,State s){
        if(s.current!=null||s.pending.isEmpty()||Native950QuestCompletion.isOpen(p))return;
        // Do not replace another owner of this HUD host.
        if(p.getInterfaceManager().getInterfaceIdIn(MainInterfaceComponents.TASK_COMPLETE)!=-1)return;
        verify();
        Notice d=s.pending.removeFirst();
        p.getRealChannel().write(Native950Packets.openSub(ROOT,HOST,INTERFACE,true));
        p.getInterfaceManager().registerNativeOpen(INTERFACE,ROOT,HOST);
        p.getRealChannel().write(Native950Packets.interfaceText(INTERFACE,7,d.title));
        p.getRealChannel().write(Native950Packets.interfaceText(INTERFACE,8,d.name));
        p.getRealChannel().write(Native950Packets.interfaceText(INTERFACE,9,d.detail));
        if(d.icon>=0)p.getRealChannel().write(Native950Packets.runClientScript(44,(INTERFACE<<16)|6,d.icon));
        else p.getRealChannel().write(Native950Packets.hideInterface(INTERFACE,6,true));
        p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,1,-1,-1,2));
        p.getRealChannel().write(Native950Packets.hideInterface(ROOT,WRAPPER,false));
        // Component 5's onLoad starts 13320/13321; running it twice would restart the fade.
        s.current=d;s.remaining=DISPLAY_TICKS;
    }
    static void tick(Player p){
        if(p==null)return;
        State s=state(p);if(s==null)return;
        if(!ready(p)){p.getTemporaryAttributtes().remove(KEY);return;}
        if(s.current!=null&&(!mounted(p)||--s.remaining<=0))dismiss(p,s);
        showNext(p,s);
        if(s.current==null&&s.pending.isEmpty())p.getTemporaryAttributtes().remove(KEY);
    }
    private static void dismiss(Player p,State s){
        if(mounted(p)){
            p.getRealChannel().write(Native950Packets.closeSub(ROOT,HOST));
            p.getInterfaceManager().unregisterNativeOpen(INTERFACE);
            p.getRealChannel().write(Native950Packets.hideInterface(ROOT,WRAPPER,true));
        }
        s.current=null;s.remaining=0;
    }
    static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(a.interfaceId()!=INTERFACE)return false;
        State s=state(p);
        if(ready(p)&&s!=null&&s.current!=null&&mounted(p)&&a.componentId()==1
                &&a.option()==1&&a.slot()==-1&&a.itemId()==-1)dismiss(p,s);
        return true;
    }
}
