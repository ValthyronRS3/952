package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950DivinationMemorial.Engram;
import com.rs.game.player.client.Native950DivinationMemorial.State;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Arrays;

/** Paired Memorial selector1822. Wiki transcript36852671: draft, reset, confirmation and weekly lock. */
public final class Native950DivinationMemorialUi {
    static final int FACE=1822;
    static final int[] SELECT={51,60,70,80,90,100,110,120,130,140,150,160};
    static final int[] DESELECT={50,59,69,79,89,99,109,119,129,139,149,159};
    static final int[] ICON={2,63,73,83,93,103,113,123,133,143,153,163};
    static final int[] COVER={52,61,71,81,91,101,111,121,131,141,151,161};
    static final int[] LABEL={55,65,75,85,95,105,115,125,135,145,155,165};
    private static final Object KEY=new Object();
    private static Object verified;
    private Native950DivinationMemorialUi(){}
    static final class View {
        final Channel channel;final Object controller;final WorldObject fountain;final WorldTile origin;
        final byte[] state;final int week,slots;final long opened=System.nanoTime();
        int draft,settle=2;boolean confirming;
        View(Player p,WorldObject fountain){this.channel=p.getRealChannel();controller=p.getControlerManager().getControler();
            this.fountain=fountain;origin=new WorldTile(p);state=Native950DivinationMemorial.state(p).encode();
            draft=Native950DivinationMemorial.state(p).active;slots=Native950DivinationMemorial.buffSlots(p);
            week=Native950DivinationMemorial.week(Native950DivinationMemorial.clock.getAsLong());}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean live(Player p){return Native950InventionScreens.live(p)&&!p.isLocked()&&!p.closeInterfaceLocked
        &&!p.isNative950ForceMovementActive()&&p.getNextWorldTile()==null&&!p.hasWalkSteps();}
    static boolean current(Player p,View v){return v!=null&&live(p)&&v.channel==p.getRealChannel()
        &&v.controller==p.getControlerManager().getControler()&&v.origin.matches(p)
        &&World.getObjectWithType(v.fountain,v.fountain.getType())==v.fountain&&Native950Mining.inReach(p,v.fountain)
        &&v.slots==Native950DivinationMemorial.buffSlots(p)
        &&v.week==Native950DivinationMemorial.week(Native950DivinationMemorial.clock.getAsLong())
        &&Arrays.equals(v.state,Native950DivinationMemorial.state(p).encode())&&Native950InventionScreens.isOpen(p,FACE);}
    public static void open(Player p){if(!live(p))return;State s=Native950DivinationMemorial.state(p);
        if(s.tutorial<Native950DivinationMemorial.T_FOUNTAIN||s.unlocked==0)return;
        WorldTile tile=new WorldTile(2268,3553,0);World.getRegion(tile.getRegionId(),true);
        WorldObject fountain=World.getObjectWithType(tile,10);
        if(fountain==null||fountain.getId()!=Native950DivinationMemorial.FOUNTAIN||!Native950Mining.inReach(p,fountain))return;
        verify();p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        Native950InventionScreens.openCentral(p,FACE,600,364);View v=new View(p,fountain);p.getTemporaryAttributtes().put(KEY,v);
        for(int c:SELECT)events(p,c);for(int c:DESELECT)events(p,c);
        for(int c:new int[]{30,35,43,170,183,192})events(p,c);render(p,v);
    }
    static void render(Player p,View v){State s=Native950DivinationMemorial.state(p);boolean locked=Native950DivinationMemorial.selectionLocked(s);
        String message;
        if(locked){long next=(6L+7L*(v.week+1))*86400000L;long days=Math.max(0,(next-Native950DivinationMemorial.clock.getAsLong()+86399999L)/86400000L);
            message="Your current selection is locked and can be changed in "+days+" days.";
        }else message="You are at prestige level "+s.prestige+". "+ClientScriptMap.getMap(12050).getStringValue(v.slots);
        send(p,Native950Packets.interfaceText(FACE,27,message));
        hide(p,26,!v.confirming);hide(p,43,locked);hide(p,44,!locked);hide(p,170,locked);hide(p,171,!locked);
        for(int i=0;i<12;i++){Engram e=Engram.ofItem(39462+i);boolean selected=(v.draft&e.bit())!=0,allowed=(s.unlocked&e.bit())!=0;
            hide(p,DESELECT[i],locked||!allowed||!selected);hide(p,SELECT[i],locked||!allowed||selected);hide(p,COVER[i],!locked&&allowed);
            // Native26px pixels:28669 empty checkbox,29170 checked,29172 hourglass,29175 empty circle.
            int sprite=locked?(selected?29172:29175):(selected?29170:28669);
            hide(p,ICON[i],false);send(p,Native950Packets.runClientScript(1093,FACE<<16|ICON[i],sprite));
            send(p,Native950Packets.interfaceText(FACE,LABEL[i],(!allowed||locked&&!selected?"<col=777777>":"<col=FFFFFF>")+e.buff+"</col>"));
        }
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){if(a.interfaceId()==Native950DivinationEchoes.FACE)return Native950DivinationEchoes.handle(p,a);if(a.interfaceId()!=FACE)return false;
        View v=view(p);if(!current(p,v)){close(p);return true;}
        if(a.option()!=1||a.slot()!=-1||a.itemId()!=-1)return true;
        int c=a.componentId();if(c!=30&&c!=35&&c!=43&&c!=170&&c!=183&&c!=192&&!contains(SELECT,c)&&!contains(DESELECT,c))return true;
        Native950FeatureState before=Native950FeatureState.stored(p);
        if(!p.getControlerManager().processButtonClick(FACE,c,-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v)
                ||before!=Native950FeatureState.stored(p))return true;
        if(c==30||c==35){close(p);return true;}
        if(v.confirming){if(c==183){v.confirming=false;render(p,v);}else if(c==192){
                Native950DivinationMemorial.confirmSelection(p,v.state,v.draft);close(p);
            }return true;}
        if(Native950DivinationMemorial.selectionLocked(Native950DivinationMemorial.state(p)))return true;
        if(c==170){v.draft=0;render(p,v);return true;}
        if(c==43){if(v.draft==0){p.sendMessage("You must select a beneficial effect before confirming.");return true;}
            v.confirming=true;render(p,v);return true;}
        for(int i=0;i<12;i++){Engram e=Engram.ofItem(39462+i);if((Native950DivinationMemorial.state(p).unlocked&e.bit())==0)continue;
            if(c==SELECT[i]){if((v.draft&e.bit())!=0)return true;if(Integer.bitCount(v.draft)>=v.slots){
                    p.sendMessage("You are at the maximum number of selected effects for this prestige level.");return true;}v.draft|=e.bit();render(p,v);return true;}
            if(c==DESELECT[i]){v.draft&=~e.bit();render(p,v);return true;}}
        return true;
    }
    static boolean contains(int[] list,int c){for(int n:list)if(n==c)return true;return false;}
    /** The two fountain maintenance operations use the transcript's ordinary dialogue confirmation. */
    static boolean request(Player p,boolean prestige){
        if(!live(p))return false;State s=Native950DivinationMemorial.state(p);
        if(s.tutorial<Native950DivinationMemorial.T_FOUNTAIN)return false;
        WorldObject fountain=World.getObjectWithType(new WorldTile(2268,3553,0),10);
        if(fountain==null||fountain.getId()!=Native950DivinationMemorial.FOUNTAIN||!Native950Mining.inReach(p,fountain))return false;
        if(!prestige){if(!Native950DivinationMemorial.selectionLocked(s)){p.sendMessage("You feel you shouldn't be using this right now.");return false;}
            if(s.pouch<Native950DivinationMemorial.UNLOCK_COST){p.sendMessage("You do not have enough memory strands in your currency pouch to unlock your reward selection. You need "+(Native950DivinationMemorial.UNLOCK_COST-s.pouch)+" more.");return false;}}
        close(p);final WorldTile origin=new WorldTile(p);final Channel channel=p.getRealChannel();
        final Object controller=p.getControlerManager().getControler();final byte[] before=s.encode();
        final int week=Native950DivinationMemorial.week(Native950DivinationMemorial.clock.getAsLong());
        Runnable accept=()->{if(live(p)&&origin.matches(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()
            &&World.getObjectWithType(fountain,fountain.getType())==fountain&&Native950Mining.inReach(p,fountain)
            &&week==Native950DivinationMemorial.week(Native950DivinationMemorial.clock.getAsLong()))Native950DivinationMemorial.confirmMaintenance(p,before,prestige);};
        if(prestige)Native950PofDialogue.open(p,
            Native950PofDialogue.textPage("Prestiging will grant you a small amount of Divination experience, and severs the connection between all charged engrams and their echoes."),
            Native950PofDialogue.textPage("You will be able to charge the engrams again, allowing you to gain experience in Divination for each newly charged engram. All currently active bonuses will remain."),
            Native950PofDialogue.choose("Would you like to proceed?","Prestige.",accept,"Cancel.",(Runnable)()->{}));
        else Native950PofDialogue.open(p,Native950PofDialogue.choose("Unlock currently selected rewards for 1000 Memory Strands?","Yes.",accept,"No.",(Runnable)()->{}));
        return true;
    }
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0)render(p,v);}
    public static boolean closeModal(Player p){if(Native950DivinationEchoes.closeModal(p))return true;View v=view(p);if(v==null)return false;if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    public static void close(Player p){if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);Native950InventionScreens.closeCentral(p,FACE);}
    static void events(Player p,int c){send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,2));}
    static void hide(Player p,int c,boolean hidden){send(p,Native950Packets.hideInterface(FACE,c,hidden));}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    public static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;
        Native950QuestPinFile.verify("/native950/divination-memorial-ui-950.properties");
        int[][] mappings={DESELECT,ICON,SELECT,COVER,LABEL};for(int a=0;a<mappings.length;a++)for(int i=0;i<12;i++)
            if(ClientScriptMap.getMap(12052+a).getIntValue(i)!=(FACE<<16|mappings[a][i]))throw new IllegalStateException("Changed Memorial selector row");
        for(int i=0;i<12;i++)if(ClientScriptMap.getMap(12045).getIntValue(i)!=39462+i
            ||!ClientScriptMap.getMap(12051).getStringValue(i).equals(Engram.ofItem(39462+i).buff))throw new IllegalStateException("Changed Memorial effect order");verified=Cache.STORE;
    }
}
