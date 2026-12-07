package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.content.dungeoneering.journals.Chronicles;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;

/** Paired Dungeon Journal948 and matching journal reader937; 959 was repurposed in this cache. */
public final class Native950DgJournalsUi {
    static final int CATALOGUE=948, BOOK=937, ROOT=1477, HOST=736, WRAPPER=733;
    static final int[] COMPONENTS={297,295,293,291,289,287,285,283,281,279,277,275,273,271,269,267,265,263,261,259,257,255,253,251,249,247,245,243,241,239,139,137,135,133,131,173,171,169,167,165,156,154,152,150,148,199,197,195,193,191,189,187,185,300,303,122,120,118,116,114,112,110,108,106,104,102,100,98,96,94,308,306,311,314,317};
    static final int[] PARENTS={203,204,205,206,207,208,209,210,211,212,213,214,215,216,217,218,219,220,221,222,223,224,225,226,227,228,229,230,231,232,126,127,128,129,130,160,161,162,163,164,143,144,145,146,147,177,178,179,180,181,182,183,184,299,302,78,79,80,81,82,83,84,85,86,87,88,89,90,91,92,93,305,310,313,316};
    static final int[] HEADERS={201,124,158,141,175};
    static final String[] TITLES={"Chronicles of Bilrach","Kal'Gerion Notes","Stalker Notes","Behemoth Notes","Marmaros and Thok"};
    private static final Object KEY=new Object(), BUSY=new Object();
    private Native950DgJournalsUi() {}
    static final class View {
        final WorldTile origin; final Object controller; final io.netty.channel.Channel channel; final Thread owner;
        final int face; final Chronicles source; final List<String[]> spreads; final long opened=System.nanoTime(); int page;
        View(Player p,int face,Chronicles source,int page){origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();owner=Thread.currentThread();this.face=face;this.source=source;spreads=source==null?Collections.emptyList():spreads(source);this.page=page;}
    }
    static View view(Player p){Object value=p==null?null:p.getTemporaryAttributtes().get(KEY);return value instanceof View?(View)value:null;}
    static boolean ready(Player p){return Native950InventionScreens.live(p)&&Native950Production.Recipe.ready(p);}
    static boolean mounted(Player p,View v){return v!=null&&p.getInterfaceManager().getInterfaceParentId(v.face)==((ROOT<<16)|HOST);}
    static boolean current(Player p,View v){return view(p)==v&&v!=null&&ready(p)&&v.owner==Thread.currentThread()&&v.channel==p.getRealChannel()&&v.origin.matches(p)&&v.controller==p.getControlerManager().getControler()&&mounted(p,v);}
    static boolean known(Player p,int id){try{return Native950DgRewardState.read(p).known(id);}catch(IllegalStateException bad){return false;}}
    static Chronicles source(int id){for(Chronicles c:Chronicles.values())if(c.getItemId()==id)return c;return null;}
    public static void open(Player p){show(p,null,0);}
    static void read(Player p,int id,int page){Chronicles c=source(id);if(c==null||!known(p,id)){p.sendMessage("Pick up this journal before reading your recorded copy.");return;}show(p,c,page);}
    private static void show(Player p,Chronicles source,int page){
        if(!ready(p)||p.getTemporaryAttributtes().containsKey(BUSY))return;
        try{Native950DgRewardState.read(p);}catch(IllegalStateException bad){p.sendMessage(bad.getMessage());return;}
        View candidate=new View(p,source==null?CATALOGUE:BOOK,source,page);
        if(page<0||source!=null&&page>=candidate.spreads.size())return;
        verify();p.stopAll();close(p);
        if(!ready(p)||!candidate.origin.matches(p)||candidate.channel!=p.getRealChannel()||candidate.controller!=p.getControlerManager().getControler()||source!=null&&!known(p,source.getItemId()))return;
        if(p.getInterfaceManager().containsInterfaceAtParent(ROOT,HOST))return;
        send(p,Native950Packets.runClientScript(11145,512,350,0,0,(ROOT<<16)|WRAPPER));
        send(p,Native950Packets.runClientScript(11145,512,334,0,0,(ROOT<<16)|HOST));
        send(p,Native950Packets.openSub(ROOT,HOST,candidate.face,false));p.getInterfaceManager().registerNativeOpen(candidate.face,ROOT,HOST);
        send(p,Native950Packets.hideInterface(ROOT,WRAPPER,false));send(p,Native950Packets.runClientScript(1364));p.getTemporaryAttributtes().put(KEY,candidate);render(p,candidate);
    }
    static int group(int ordinal){return ordinal<30?0:ordinal<35?1:ordinal<40?2:ordinal<45?3:ordinal<55?4:-1;}
    static void render(Player p,View v){
        if(v.face==CATALOGUE){
            Native950DgRewardState state=Native950DgRewardState.read(p);boolean[] found=new boolean[5];Chronicles[] rows=Chronicles.values();
            for(int i=0;i<rows.length;i++){boolean unlocked=state.known(rows[i].getItemId());hide(p,CATALOGUE,PARENTS[i],!unlocked);send(p,Native950Packets.interfaceEvents(CATALOGUE,COMPONENTS[i],-1,-1,unlocked?2:0));int g=group(i);if(g>=0&&unlocked)found[g]=true;}
            // Authored spare chronicle31/32 have no current Wiki item or saved unlock.
            hide(p,CATALOGUE,233,true);hide(p,CATALOGUE,234,true);
            for(int i=0;i<5;i++)text(p,CATALOGUE,HEADERS[i],found[i]?TITLES[i]:"?????");
            send(p,Native950Packets.interfaceEvents(CATALOGUE,3,-1,-1,2));
        }else{
            text(p,BOOK,2,v.source.getTitle());String[] lines=v.spreads.get(v.page);
            for(int i=0;i<22;i++)text(p,BOOK,26+i,lines[i]);
            hide(p,BOOK,56,v.page==0);hide(p,BOOK,57,v.page+1==v.spreads.size());
            send(p,Native950Packets.interfaceEvents(BOOK,56,-1,-1,v.page>0?1:0));send(p,Native950Packets.interfaceEvents(BOOK,57,-1,-1,v.page+1<v.spreads.size()?1:0));
            send(p,Native950Packets.interfaceEvents(BOOK,1,-1,-1,2));send(p,Native950Packets.interfaceEvents(BOOK,60,-1,-1,2));
            text(p,BOOK,59,Integer.toString(v.page*2+1));text(p,BOOK,58,Integer.toString(v.page*2+2));
        }
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){
        View v=view(p);if(v==null||a.interfaceId()!=v.face)return false;if(!current(p,v)){close(p);return true;}
        if(a.option()!=1||a.slot()!=-1||a.itemId()!=-1||p.getTemporaryAttributtes().containsKey(BUSY))return true;
        int component=a.componentId();if(v.face==CATALOGUE&&component==3||v.face==BOOK&&component==60){close(p);return true;}
        if(v.face==BOOK&&component!=1)return true;
        int row=-1;if(v.face==CATALOGUE)for(int i=0;i<COMPONENTS.length;i++)if(COMPONENTS[i]==component)row=i;
        if(v.face==CATALOGUE&&(row<0||!known(p,Chronicles.values()[row].getItemId())))return true;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);boolean allowed;
        try{allowed=p.getControlerManager().processButtonClick(v.face,component,-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)&&current(p,v);}finally{p.getTemporaryAttributtes().remove(BUSY);}
        if(allowed){if(v.face==BOOK)open(p);else read(p,Chronicles.values()[row].getItemId(),0);}return true;
    }
    public static boolean dialogue(Player p,Native950Actions.DialogueClickAction a){
        View v=view(p);if(v==null||v.face!=BOOK||a.interfaceId()!=BOOK)return false;if(!current(p,v)||!known(p,v.source.getItemId())){close(p);return true;}
        if(a.slot()!=-1||a.componentId()!=56&&a.componentId()!=57||p.getTemporaryAttributtes().containsKey(BUSY))return true;
        int page=v.page+(a.componentId()==56?-1:1);if(page<0||page>=v.spreads.size())return true;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{if(p.getControlerManager().processButtonClick(BOOK,a.componentId(),-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)&&current(p,v)&&known(p,v.source.getItemId())){v.page=page;render(p,v);}}finally{p.getTemporaryAttributtes().remove(BUSY);}return true;
    }
    public static void tick(Player p){View v=view(p);if(v==null)return;try{Native950DgRewardState.read(p);}catch(IllegalStateException bad){close(p);return;}if(!current(p,v)||v.source!=null&&!known(p,v.source.getItemId()))close(p);}
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(System.nanoTime()-v.opened>=800_000_000L)close(p);return true;}
    public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);if(v.channel!=p.getRealChannel()||!mounted(p,v))return;p.getInterfaceManager().unregisterNativeOpen(v.face);send(p,Native950Packets.closeSub(ROOT,HOST));send(p,Native950Packets.hideInterface(ROOT,WRAPPER,true));send(p,Native950Packets.runClientScript(11145,512,352,0,0,(ROOT<<16)|WRAPPER));send(p,Native950Packets.runClientScript(8389));send(p,Native950Packets.runClientScript(1364));}
    /** Keep every authored source-part boundary and every word; overflow gets another spread rather than being discarded. */
    static List<String[]> spreads(Chronicles c){
        List<String[]> out=new ArrayList<>();for(String source:c.getPages()){
            List<String> lines=new ArrayList<>();StringBuilder line=new StringBuilder();
            for(String token:source.replace("<br>"," <br> ").trim().split("\\s+")){
                if(token.equals("<br>")){lines.add(line.toString());line.setLength(0);continue;}
                if(line.length()>0&&line.length()+1+token.length()>22){lines.add(line.toString());line.setLength(0);}
                if(line.length()>0)line.append(' ');line.append(token);
            }
            if(line.length()>0||lines.isEmpty())lines.add(line.toString());
            for(int at=0;at<lines.size();at+=22){String[] spread=new String[22];Arrays.fill(spread,"");for(int i=0;i<22&&at+i<lines.size();i++)spread[i]=lines.get(at+i);out.add(spread);}
        }return Collections.unmodifiableList(out);
    }
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    static void text(Player p,int face,int component,String s){send(p,Native950Packets.interfaceText(face,component,s));}
    static void hide(Player p,int face,int component,boolean hidden){send(p,Native950Packets.hideInterface(face,component,hidden));}
    static void verify(){Native950QuestPinFile.verify("/native950/dg-journals-ui-950.properties");if(Chronicles.values().length!=COMPONENTS.length||COMPONENTS.length!=75)throw new IllegalStateException("Journal corpus changed");for(int i=0;i<75;i++){com.rs.cache.loaders.IComponentDefinitions d=com.rs.cache.loaders.IComponentDefinitions.getInterface(CATALOGUE)[COMPONENTS[i]];if(d.parentLayer!=((CATALOGUE<<16)|PARENTS[i])||d.ops==null||!"Read".equals(d.ops[0]))throw new IllegalStateException("Journal card changed: "+i);}}
}
