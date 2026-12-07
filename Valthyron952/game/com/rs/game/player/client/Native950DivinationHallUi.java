package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

/** The original Archivist recovery screen1243. CS4476 owns the five earned memory panels and current perk text. */
public final class Native950DivinationHallUi {
    static final int FACE=1243,RECOVERED=40686;static final int[] BUTTONS={2,7,12,17,22};
    private static final Object KEY=new Object(),BUSY=new Object();private static Object verified;
    private Native950DivinationHallUi() { }
    private static final class View {
        final NPC npc;final WorldTile tile,origin;final Object controller;final Native950InventionScreens.Central central;
        int recovered=-1,settle=2;
        View(Player p,NPC npc){this.npc=npc;tile=new WorldTile(npc);origin=new WorldTile(p);controller=p.getControlerManager().getControler();central=Native950InventionScreens.central(p);}
    }
    private static View view(Player p){Object o=p==null?null:p.getTemporaryAttributtes().get(KEY);return o instanceof View?(View)o:null;}
    private static boolean owns(Player p,View v){return v!=null&&v.central==Native950InventionScreens.central(p)&&Native950InventionScreens.isOpen(p,FACE);}
    private static boolean ready(Player p){return Native950InventionScreens.live(p)&&!p.isLocked()&&!p.closeInterfaceLocked&&!p.isNative950ForceMovementActive()
            &&p.getNextWorldTile()==null&&!p.hasWalkSteps()&&!Native950Thieving.underCombat(p)&&Native950DivinationHall.inHall(p);}
    private static boolean actor(Player p,NPC n){return n!=null&&n==Native950DivinationHall.archivist()&&!n.hasFinished()&&n.getId()==Native950DivinationHall.ARCHIVIST&&Native950Divination.npcReach(p,n);}
    private static boolean current(Player p,View v){return owns(p,v)&&ready(p)&&actor(p,v.npc)&&v.tile.matches(v.npc)&&v.origin.matches(p)&&v.controller==p.getControlerManager().getControler();}
    public static boolean isOpen(Player p){return current(p,view(p));}
    public static boolean open(Player p,NPC npc){
        if(!ready(p)||!actor(p,npc)||p.getTemporaryAttributtes().containsKey(BUSY)||!Native950InventionScreens.centralFree(p))return false;
        verify();WorldTile origin=new WorldTile(p),anchor=new WorldTile(npc);Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel();Native950InventionScreens.Central prior=Native950InventionScreens.central(p);
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{p.stopAll();p.setRouteEvent(null);p.resetWalkSteps();
            if(!ready(p)||!actor(p,npc)||!origin.matches(p)||!anchor.matches(npc)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()
                    ||!Native950InventionScreens.centralFree(p)||Native950InventionScreens.central(p)!=null&&Native950InventionScreens.central(p)!=prior
                    ||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue())return false;
            // Send the earned state before IF_OPENSUB invokes the authored onLoad4476.
            publishState(p);Native950InventionScreens.openCentral(p,FACE,400,307);View v=new View(p,npc);p.getTemporaryAttributtes().put(KEY,v);
            send(p,Native950Packets.interfaceEvents(FACE,31,-1,-1,2));render(p,v);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    private static void publishState(Player p){int n=Native950AchievementDivination.recovered(Native950DivinationHall.state(p));p.getVarsManager().setVarBit(RECOVERED,n);send(p,Native950Packets.varbitSmall(RECOVERED,n));}
    private static void render(Player p,View v){publishState(p);v.recovered=Native950DivinationHall.state(p).botsDone;
        for(int i=0;i<BUTTONS.length;i++)send(p,Native950Packets.interfaceEvents(FACE,BUTTONS[i],-1,-1,i<v.recovered?2:0));
        send(p,Native950Packets.runClientScript(4476));
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){if(a.interfaceId()!=FACE)return false;View v=view(p);if(v==null)return false;
        if(!owns(p,v)){close(p);return false;}if(!current(p,v)){close(p);return true;}
        if(a.option()!=1||a.slot()!=-1||a.itemId()!=-1)return true;int c=a.componentId(),row=-1;for(int i=0;i<BUTTONS.length;i++)if(c==BUTTONS[i])row=i;
        if(c!=31&&(row<0||row>=Native950DivinationHall.state(p).botsDone))return true;
        byte[] before=Native950DivinationHall.state(p).encode();
        if(!p.getControlerManager().processButtonClick(FACE,c,-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v)
                ||!java.util.Arrays.equals(before,Native950DivinationHall.state(p).encode()))return true;
        close(p);if(row>=0)Native950DivinationHall.inspectCore(p,Native950DivinationHall.Memory.values()[Native950DivinationHall.Memory.AAGI.ordinal()+row]);
        // Core-memory cinematic/voice playback remains the existing baseline path; no unverified effect or sound ID is fabricated here.
        return true;
    }
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}
        if(v.recovered!=Native950DivinationHall.state(p).botsDone||v.settle>0&&--v.settle==0)render(p,v);}
    public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);if(owns(p,v))Native950InventionScreens.closeCentral(p,FACE);}
    static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/divination-hall-ui-950.properties");
        for(int i=0;i<5;i++)if(ClientScriptMap.getMap(13914).getIntValue(8+i)!=Native950DivinationHall.NAMED_BOTS[i])throw new IllegalStateException("Changed Archivist memory order");
        if(!ClientScriptMap.getMap(13915).getStringValue(10).equals("Increased chance to spawn a chronicle fragment."))throw new IllegalStateException("Changed Juna recovery perk");verified=Cache.STORE;}
    private static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
}
