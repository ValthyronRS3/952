package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950DivinationMemorial.Engram;
import com.rs.game.player.client.Native950DivinationMemorial.State;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;

/** Native1821 echo selector, private display NPCs and earned colours. Wiki transcript36774133. */
public final class Native950DivinationEchoes {
    static final int FACE=1821;
    static final int[] SELECT={33,42,52,62,72,82,92,102,112,122,132,142};
    static final int[] SELECTED={32,41,51,61,71,81,91,101,111,121,131,141};
    static final int[] ICON={0,45,55,65,75,85,95,105,115,125,135,145};
    static final int[] COVER={34,43,53,63,73,83,93,103,113,123,133,143};
    static final int[] LABEL={37,47,57,67,77,87,97,107,117,127,137,147};
    private static final Object KEY=new Object();private static Object verified;
    private static final Map<Player,NPC[]> DISPLAYS=new IdentityHashMap<>();
    private static final Map<NPC,Player> OWNERS=new IdentityHashMap<>();
    private Native950DivinationEchoes(){}
    static int index(NPC n){if(n==null)return -1;for(int i=0;i<12;i++)if(n.getPlane()==0&&n.getX()==Native950DivinationMemorial.PLINTHS[i][0]
        &&n.getY()==Native950DivinationMemorial.PLINTHS[i][1])return i;return -1;}
    static int echo(State s,int index){return (int)(s.plinths>>>(index*4)&15)-1;}
    static int colour(State s,int index){return s.colours>>>(index*2)&3;}
    static int placed(State s){int mask=0;for(int i=0;i<12;i++){int e=echo(s,i);if(e>=0)mask|=1<<e;}return mask;}
    public static boolean handles(NPC n,int option){return option==1&&OWNERS.containsKey(n);}
    public static boolean visible(Player p,NPC n){Player owner=OWNERS.get(n);if(owner!=null)return owner==p&&expected(p,n);
        int i=index(n);return n.getId()!=Native950DivinationMemorial.ECHO_PLINTH||i<0||!Native950DivinationMemorial.plinths().contains(n)||echo(Native950DivinationMemorial.state(p),i)<0;}
    static boolean expected(Player p,NPC n){int i=index(n);if(i<0||OWNERS.get(n)!=p)return false;State s=Native950DivinationMemorial.state(p);int e=echo(s,i);
        return e>=0&&n.getId()==Engram.values()[e].echoNpc+colour(s,i);}
    static boolean nearby(Player p,NPC n){return Native950DivinationMemorialUi.live(p)&&n!=null&&n.isNative950()&&!n.hasFinished()
        &&World.getNPCs().get(n.getIndex())==n&&p.getPlane()==n.getPlane()&&p.withinDistance(n,2)&&visible(p,n);}
    static final class Anchor {
        final NPC npc;final Channel channel;final Object controller;final WorldTile origin;final byte[] state;final int index;
        Anchor(Player p,NPC n){npc=n;channel=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);state=Native950DivinationMemorial.state(p).encode();index=index(n);}
        boolean current(Player p){return index>=0&&nearby(p,npc)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()
            &&origin.matches(p)&&Arrays.equals(state,Native950DivinationMemorial.state(p).encode());}
    }
    static final class View {final Anchor anchor;final long opened=System.nanoTime();int settle=2;View(Anchor a){anchor=a;}}
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean current(Player p,View v){return v!=null&&v.anchor.current(p)&&Native950InventionScreens.isOpen(p,FACE);}
    public static boolean check(Player p,NPC n){if(!nearby(p,n))return false;int index=index(n);if(index<0)return false;
        State s=Native950DivinationMemorial.state(p);if(echo(s,index)<0){open(p,n);return true;}
        Anchor a=new Anchor(p,n);Native950PofDialogue.open(p,Native950PofDialogue.choose("What would you like to do?",
            "Talk to the echo.",(Runnable)()->{if(a.current(p))Native950DivinationMemorial.watchEcho(p,a.index);},
            "Recolour this echo.",(Runnable)()->{if(a.current(p))colours(p,a);},
            "Clear this plinth.",(Runnable)()->{if(a.current(p)){Native950DivinationMemorial.changeEcho(p,a.state,a.index,-1,0);tick(p);}}));return true;
    }
    static void colours(Player p,Anchor a){int maximum=Math.min(2,Native950DivinationMemorial.state(p).prestige);
        java.util.List<String> names=new java.util.ArrayList<>();java.util.List<Runnable> choices=new java.util.ArrayList<>();String[] labels={"Blue.","Green.","Gold."};
        for(int i=0;i<=maximum;i++){final int selected=i;names.add(labels[i]);choices.add(()->{if(a.current(p)){
            Native950DivinationMemorial.changeEcho(p,a.state,a.index,echo(Native950DivinationMemorial.state(p),a.index),selected);tick(p);}});}
        Native950PofDialogue.open(p,Native950PofDialogue.options("Which colour?",names,choices));
    }
    static void open(Player p,NPC n){verify();Anchor a=new Anchor(p,n);if(!a.current(p)||echo(Native950DivinationMemorial.state(p),a.index)>=0)return;
        p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);Native950InventionScreens.openCentral(p,FACE,512,334);
        View v=new View(a);p.getTemporaryAttributtes().put(KEY,v);for(int c:SELECT)events(p,c);events(p,20);events(p,25);render(p,v);
    }
    static void render(Player p,View v){State s=Native950DivinationMemorial.state(p);int used=placed(s);
        for(int i=0;i<12;i++){Engram e=Engram.ofItem(39462+i);boolean charged=(s.echoes&e.bit())!=0,shown=(used&e.bit())!=0,allowed=charged&&!shown;
            hide(p,SELECT[i],!allowed);hide(p,SELECTED[i],!shown);hide(p,COVER[i],allowed);
            send(p,Native950Packets.interfaceText(FACE,LABEL[i],(allowed?"<col=FFFFFF>":"<col=777777>")+(charged?e.name:"[Uncharged]")+"</col>"));
            send(p,Native950Packets.runClientScript(13914,FACE<<16|ICON[i],!charged?29173:shown?29170:28669));}
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){if(a.interfaceId()!=FACE)return false;View v=view(p);if(!current(p,v)){close(p);return true;}
        if(a.option()!=1||a.slot()!=-1||a.itemId()!=-1)return true;int c=a.componentId();if(c!=20&&c!=25&&!Native950DivinationMemorialUi.contains(SELECT,c))return true;
        Native950FeatureState before=Native950FeatureState.stored(p);
        if(!p.getControlerManager().processButtonClick(FACE,c,-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v)||before!=Native950FeatureState.stored(p))return true;
        if(c==20||c==25){close(p);return true;}State s=Native950DivinationMemorial.state(p);int used=placed(s);
        for(int i=0;i<12;i++)if(c==SELECT[i]){Engram e=Engram.ofItem(39462+i);if((s.echoes&e.bit())==0||(used&e.bit())!=0)return true;
            if(Native950DivinationMemorial.changeEcho(p,v.anchor.state,v.anchor.index,e.ordinal(),Math.min(2,s.prestige))){close(p);tick(p);}return true;}return true;
    }
    public static void tick(Player p){View v=view(p);if(v!=null){if(!current(p,v))close(p);else if(v.settle>0&&--v.settle==0)render(p,v);}
        if(p==null||!p.isActive()||p.hasFinished()||p.getPlane()!=0||p.getRegionId()!=Native950DivinationMemorial.MEMORIAL_REGION){onLogout(p);return;}
        State s=Native950DivinationMemorial.state(p);NPC[] actors=DISPLAYS.get(p);
        if(s.plinths==0){if(actors!=null)onLogout(p);return;}if(actors==null){actors=new NPC[12];DISPLAYS.put(p,actors);}verify();
        for(int i=0;i<12;i++){int e=echo(s,i),id=e<0?-1:Engram.values()[e].echoNpc+colour(s,i);NPC current=actors[i];
            if(current!=null&&(current.hasFinished()||current.getId()!=id)){remove(current);actors[i]=null;}
            if(id>=0&&actors[i]==null){int[] tile=Native950DivinationMemorial.PLINTHS[i];NPC actor=Native950DivinationHall.place(id,new WorldTile(tile[0],tile[1],0),0);actors[i]=actor;OWNERS.put(actor,p);}}
    }
    static NPC display(Player p,int i){NPC[] actors=DISPLAYS.get(p);return actors==null?null:actors[i];}
    static void remove(NPC n){OWNERS.remove(n);if(!n.hasFinished())World.removeNative950Npc(n);}
    public static void onLogout(Player p){NPC[] actors=DISPLAYS.remove(p);if(actors!=null)for(NPC n:actors)if(n!=null)remove(n);close(p);}
    static void resetWorld(){for(NPC n:new java.util.ArrayList<>(OWNERS.keySet()))remove(n);DISPLAYS.clear();}
    public static void close(Player p){if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);Native950InventionScreens.closeCentral(p,FACE);}
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    static void events(Player p,int c){send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,2));}
    static void hide(Player p,int c,boolean b){send(p,Native950Packets.hideInterface(FACE,c,b));}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/divination-echoes-950.properties");
        int[][] rows={SELECTED,ICON,SELECT,COVER,LABEL};for(int a=0;a<rows.length;a++)for(int i=0;i<12;i++)if(ClientScriptMap.getMap(12058+a).getIntValue(i)!=(FACE<<16|rows[a][i]))throw new IllegalStateException("Changed Echo selector row");
        for(int i=0;i<12;i++){Engram e=Engram.ofItem(39462+i);if(ClientScriptMap.getMap(12057).getIntValue(i)!=e.echoNpc)throw new IllegalStateException("Changed Echo NPC order");
            for(int c=0;c<3;c++){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(e.echoNpc+c);if(!e.name.equals(d.name)||!"Check".equals(d.menuOptions[0]))throw new IllegalStateException("Changed Echo colour definition");}}
        verified=Cache.STORE;
    }
}
