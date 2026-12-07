package com.rs.game.player.client;

import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.InventionDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Random;

/** Retail 1708 discovery: choose five modules, prototype, then arrange their hidden ranks.
 * Client scripts 12116..12154 own the artwork, local click/drag feedback and prototype audio.
 * 12126 acknowledges the client's edit counter and two packed board words; 5988/5994/5995
 * supply the same authoritative values for the client's timeout recovery. No real materials
 * are consumed by this puzzle. A saved per-character seed keeps each blueprint's solution
 * unchanged across closing, changing projects and relogging (Wiki Discovery).
 */
public final class Native950InventionDiscoveryUi {
    public static final int FACE=1708, TAG=206;
    private static final String KEY="native950.invention.discoveryUi";
    private static final int[] TRAY_ICONS={29,116,118,120,122};
    private static final SecureRandom SEEDS=new SecureRandom();
    private Native950InventionDiscoveryUi(){}

    static final class Board {
        final int index;
        final int[] correct=new int[5], slotRank=new int[5], sprites=new int[10];
        final int[] tray=new int[5], track=new int[5];
        int stage=1, blocked, selected=-1;
        Board(int index,long seed){
            this.index=index;
            Random random=new Random(seed ^ (0x9e3779b97f4a7c15L*(index+1L)));
            int[] modules={1,2,3,4,5,6,7,8,9,10};shuffle(modules,random);
            System.arraycopy(modules,0,correct,0,5);
            for(int i=0;i<5;i++)slotRank[i]=i;
            shuffle(slotRank,random);
            ClientScriptMap map=ClientScriptMap.getMap(10744);
            int[] icons=new int[map.getSize()];for(int i=0;i<icons.length;i++)icons[i]=map.getIntValue(i);
            shuffle(icons,random);System.arraycopy(icons,0,sprites,0,10);
        }
        static void shuffle(int[] a,Random r){for(int i=a.length-1;i>0;i--){int j=r.nextInt(i+1),t=a[i];a[i]=a[j];a[j]=t;}}
        int rank(int module){for(int i=0;i<5;i++)if(correct[i]==module)return i;return -1;}
        boolean complete(int[] a){for(int n:a)if(n==0)return false;return true;}
        int quality(){
            if(!complete(track))return -1;
            int score=0;for(int i=0;i<5;i++){int rank=rank(tray[track[i]-1]);if(rank<0)return -1;score+=Math.abs(slotRank[i]-rank);}
            return score==0?5:score==2?4:score==4?3:score==6?2:score==8?1:0;
        }
        boolean used(int traySlot){for(int n:track)if(n==traySlot+1)return true;return false;}
        int word1(){int n=blocked<<20;for(int i=0;i<5;i++)n|=(stage==2&&used(i)?0:tray[i])<<(4*i);return n;}
        int word2(){int n=(stage<<24)|(selected<0?0:selected);for(int i=0;i<5;i++)n|=track[i]<<(4+3*i);return n|((quality()<0?12:quality())<<19);}
    }
    static final class View {
        final WorldObject station;final WorldTile origin;final Object controller;
        Board board;int counter;boolean prototypeFeedback,finished;
        View(Player p,WorldObject station){this.station=station;origin=new WorldTile(p);controller=p.getControlerManager().getControler();}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    public static boolean opened(Player p){return view(p)!=null&&Native950InventionScreens.isOpen(p,FACE);}
    public static boolean validSaved(byte[] b){return b!=null&&b.length==9&&b[0]==1;}
    static long seed(Player p){
        byte[] raw=Native950FeatureState.stored(p).get(TAG);
        if(raw!=null){if(!validSaved(raw))throw new IllegalStateException("Unsupported saved discovery puzzle");return ByteBuffer.wrap(raw,1,8).getLong();}
        long seed=SEEDS.nextLong();byte[] next=ByteBuffer.allocate(9).put((byte)1).putLong(seed).array();
        Native950FeatureState.put(p,TAG,next);return seed;
    }
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    static void script(Player p,int id,Object...args){send(p,Native950Packets.runClientScript(id,args));}
    static void hide(Player p,int c,boolean hidden){send(p,Native950Packets.hideInterface(FACE,c,hidden));}
    static void text(Player p,int c,String text){send(p,Native950Packets.interfaceText(FACE,c,text));}
    static boolean valid(Player p,View v){return v!=null&&view(p)==v&&opened(p)&&Native950InventionScreens.live(p)&&v.origin.matches(p)
        &&v.controller==p.getControlerManager().getControler()&&Native950Invention.reach(p,v.station);}

    public static boolean open(Player p,WorldObject station){
        if(!Native950InventionScreens.live(p)||!Native950Invention.reach(p,station))return false;
        String why=Native950Invention.requirement(p);if(why!=null){p.sendMessage(why);return false;}
        if(!Native950InventionScreens.centralFree(p)){p.sendMessage("Close the open window first.");return false;}
        try{seed(p);}catch(IllegalArgumentException|IllegalStateException invalid){p.sendMessage("Your saved discovery project is not available.");return false;}
        Native950InventionBlueprints.verifyCacheBindings();Native950InventionUiPins.verify("discovery");
        Native950InventionClientVars.sync(p);
        Native950InventionGuild.republish(p);
        p.getPackets().sendSkillLevel(Skills.INVENTION);
        Native950InventionUnlocks.publish(p);
        Native950InventionTechTree.State technology=Native950InventionTechTree.state(p);
        Native950InventionTechTree.publish(p,technology,technology.specialisation==0?1:technology.specialisation);
        for(int i=0;i<3;i++)send(p,Native950Packets.varbitSmall(47351+i,Native950InventionBlueprintItems.unlocked(p,153+i)?1:0));
        Native950InventionScreens.openCentral(p,FACE,800,600);
        View v=new View(p,station);p.getTemporaryAttributtes().put(KEY,v);
        send(p,Native950Packets.varp(5992,-1));send(p,Native950Packets.varp(5988,0));
        send(p,Native950Packets.varp(5994,0));send(p,Native950Packets.varp(5995,0));
        script(p,12130,-1,0,"",0,0);script(p,12121);
        final View opened = v;
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                stop();
                if (!valid(p, opened)) return;
                Native950InventionGuild.republish(p);
                p.getPackets().sendSkillLevel(Skills.INVENTION);
                script(p, 12121);
            }
        }, 1);
        send(p,Native950Packets.interfaceEvents(FACE,33,0,Native950InventionBlueprints.size()-1,2));
        for(int c=43;c<=52;c++)send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,524290));
        for(int c=23;c<=27;c++)send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,2097154));
        for(int c:TRAY_ICONS)send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,786432));
        for(int c=14;c<=18;c++)send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,2621442));
        for(int c:new int[]{75,80,103,111})send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,2));
        return true;
    }

    static void choose(Player p,View v,int index){
        String why=Native950InventionDiscovery.nativeRefusal(p,v.station,index);
        if(why!=null){p.sendMessage(why);return;}
        if(v.board!=null&&v.board.index==index&&!v.finished)return;
        v.board=new Board(index,seed(p));v.counter++;v.finished=false;v.prototypeFeedback=false;
        Native950InventionBlueprints.Blueprint b=Native950InventionBlueprints.byIndex(index);
        Object description=InventionDefinitions.getData(b.dbRow).getDataInIndex(3);
        script(p,12130,b.dbRow,0,description instanceof String?(String)description:b.name,0,0);
        for(int i=0;i<10;i++)script(p,1093,FACE<<16|43+i,v.board.sprites[i]);
        hide(p,58,false);hide(p,57,true);hide(p,98,true);
        // Stage 2 hides the module pool, and a smashed prototype leaves its crosses on those
        // slots. Show the row first, then acknowledge a newer board so script 12131 redraws it.
        for(int i=0;i<10;i++){hide(p,43+i,false);hide(p,i==0?53:83+i,false);}
        publish(p,v);
    }
    static void publish(Player p,View v){
        Board b=v.board;if(b==null)return;
        int first=b.word1(),second=b.word2();
        send(p,Native950Packets.varp(5988,v.counter));send(p,Native950Packets.varp(5994,first));send(p,Native950Packets.varp(5995,second));
        script(p,12126,v.counter,first,second);
        if(b.stage==2){
            hide(p,57,false);hide(p,58,true);
            for(int i=0;i<10;i++){hide(p,43+i,true);hide(p,i==0?53:83+i,true);}
            int quality=b.quality();
            if(quality<0)text(p,4,"Place all the modules on the track.");
            else {Native950InventionBlueprints.Blueprint def=Native950InventionBlueprints.byIndex(b.index);
                long base=Math.round(def.perfectXp*.2),bonus=Math.round(Native950InventionDiscovery.xp(def,quality)-def.perfectXp*.2);
                text(p,4,"Optimisation: "+Native950InventionBlueprints.OPTIMISATION_NAME[quality]+"<br>You will gain: "+base+" + "+bonus+" extra XP.");}
            hide(p,104,quality>=0);
        }
    }
    static boolean permitted(Player p,View v){
        if(!valid(p,v)){close(p);return false;}
        if(v.board==null||v.finished)return false;
        String why=Native950InventionDiscovery.nativeRefusal(p,v.station,v.board.index);
        if(why!=null){p.sendMessage(why);close(p);return false;}return true;
    }
    static void add(Board b,int module,int slot){
        if(b.stage!=1||module<1||module>10||(b.blocked&(1<<(module-1)))!=0)return;
        for(int n:b.tray)if(n==module)return;
        if(slot==-1){for(int i=0;i<5;i++)if(b.tray[i]==0){slot=i;break;}}
        if(slot>=0&&slot<5)b.tray[slot]=module;
    }
    static void place(Board b,int tray,int track){
        if(b.stage!=2||tray<0||tray>=5||b.tray[tray]==0||b.used(tray))return;
        if(track<0){for(int i=0;i<5;i++)if(b.track[i]==0){track=i;break;}}
        if(track>=0&&track<5&&b.track[track]==0)b.track[track]=tray+1;
    }
    static void prototype(Player p,View v){
        Board b=v.board;if(b.stage!=1||!b.complete(b.tray)){script(p,12145);return;}
        boolean failed=false;for(int i=0;i<5;i++)if(b.rank(b.tray[i])<0){b.blocked|=1<<(b.tray[i]-1);b.tray[i]=0;failed=true;}
        if(failed){publish(p,v);script(p,12142,b.word1(),0);}
        else {b.stage=2;b.blocked=0;script(p,12146,0);publish(p,v);}
        v.prototypeFeedback=true;hide(p,98,false);
    }
    static void invent(Player p,View v){
        Board b=v.board;int quality=b.quality();if(b.stage!=2||quality<0)return;
        double awarded=Native950InventionDiscovery.completeNative(p,v.station,b.index,quality);
        if(awarded<0)return;
        v.finished=true;v.prototypeFeedback=false;
        Native950InventionClientVars.sync(p);script(p,12121);
        Native950InventionBlueprints.Blueprint def=Native950InventionBlueprints.byIndex(b.index);
        int sprite=Native950InventionPerkData.decode(def.dbRow).integer(5,-1);
        send(p,Native950Packets.openSub(FACE,71,847,false));
        p.getInterfaceManager().registerNativeOpen(847,FACE,71);hide(p,71,false);
        script(p,3959,"Success!","You earned "+Math.round(awarded)+" Invention XP, and discovered a new invention: <col=ffffff>"+def.name+"</col>.","OK","","",sprite,-1,0,0,1,0);
        send(p,Native950Packets.interfaceEvents(847,22,-1,-1,1));
        send(p,Native950Packets.interfaceEvents(847,33,-1,-1,2));
    }

    static boolean resultOpen(Player p,View v){return v!=null&&v.finished&&p.getInterfaceManager().getInterfaceParentId(847)==((FACE<<16)|71);}
    static void closeResult(Player p,View v){
        if(!resultOpen(p,v))return;
        p.getInterfaceManager().unregisterNativeOpen(847);send(p,Native950Packets.closeSub(FACE,71));hide(p,71,true);
    }
    static void resumeCatalogue(Player p,View v){
        closeResult(p,v);v.board=null;v.finished=false;hide(p,98,true);script(p,12130,-1,0,"",0,0);script(p,12121);
    }
    /** Native847 uses opcode101 pause responses; it is a popup, not a chat conversation. */
    public static boolean dialogue(Player p,Native950Actions.DialogueClickAction a){
        if(a.interfaceId()!=847)return false;
        View v=view(p);if(!resultOpen(p,v))return false;
        if(!valid(p,v)){close(p);return true;}
        if(a.componentId()==22&&a.slot()==-1)resumeCatalogue(p,v);
        return true;
    }

    public static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(a.interfaceId()==847){
            View v=view(p);if(!resultOpen(p,v))return false;
            if(!valid(p,v)){close(p);return true;}
            if(a.componentId()==33&&a.option()==1&&a.slot()==-1&&a.itemId()==-1)resumeCatalogue(p,v);
            return true;
        }
        if(a.interfaceId()!=FACE)return false;
        View v=view(p);if(!valid(p,v)){close(p);return true;}
        if(a.option()!=1||a.itemId()!=-1)return true;
        int c=a.componentId();
        if(!p.getControlerManager().processButtonClick(FACE,c,a.slot(),a.itemId(),PacketRepository.ACTION_BUTTON1_PACKET)||!valid(p,v))return true;
        if(c==75){close(p);return true;}
        if(v.finished)return true;
        if(c==33){choose(p,v,a.slot());return true;}
        if(a.slot()!=-1)return true;
        if(c==111){
            if(v.prototypeFeedback){v.prototypeFeedback=false;script(p,12145);if(v.board!=null)publish(p,v);}
            return true;
        }
        if(!permitted(p,v)||v.prototypeFeedback)return true;
        Board b=v.board;
        if(c>=43&&c<=52){v.counter++;add(b,c-42,-1);publish(p,v);}
        else if(c>=23&&c<=27){v.counter++;if(b.stage==1)b.tray[c-23]=0;else place(b,c-23,-1);publish(p,v);}
        else if(c>=14&&c<=18&&b.stage==2){v.counter++;int at=c-14;if(b.selected<0)b.selected=at;else{int n=b.track[at];b.track[at]=b.track[b.selected];b.track[b.selected]=n;b.selected=-1;}publish(p,v);}
        else if(c==80){v.counter++;prototype(p,v);}
        else if(c==103)invent(p,v);
        return true;
    }
    static int trayIcon(int c){for(int i=0;i<5;i++)if(TRAY_ICONS[i]==c)return i;return -1;}
    public static boolean drag(Player p,Native950Actions.DragAction a){
        if(a.sourceInterfaceId()!=FACE&&a.targetInterfaceId()!=FACE)return false;
        View v=view(p);if(!permitted(p,v)||v.prototypeFeedback)return true;
        if(a.sourceInterfaceId()!=FACE||a.sourceSlot()!=-1||a.sourceItemId()!=-1)return true;
        int from=a.sourceComponentId(),to=a.targetInterfaceId()==FACE?a.targetComponentId():-1;
        if(a.targetInterfaceId()==FACE&&(a.targetSlot()!=-1||a.targetItemId()!=-1))return true;
        Board b=v.board;int tray=trayIcon(from);
        if(from>=43&&from<=52){v.counter++;add(b,from-42,to>=23&&to<=27?to-23:-2);}
        else if(tray>=0){v.counter++;if(b.stage==1){if(to>=23&&to<=27){int n=b.tray[tray];b.tray[tray]=b.tray[to-23];b.tray[to-23]=n;}else b.tray[tray]=0;}
            else if(to>=14&&to<=18)place(b,tray,to-14);}
        else if(from>=14&&from<=18&&b.stage==2){v.counter++;if(to>=14&&to<=18){int n=b.track[from-14];b.track[from-14]=b.track[to-14];b.track[to-14]=n;}else b.track[from-14]=0;b.selected=-1;}
        publish(p,v);return true;
    }
    public static void tick(Player p){View v=view(p);if(v!=null&&!valid(p,v))close(p);}
    public static void close(Player p){if(p==null||view(p)==null)return;closeResult(p,view(p));p.getTemporaryAttributtes().remove(KEY);Native950InventionScreens.closeCentral(p,FACE);}
}
