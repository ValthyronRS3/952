package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;

/** The cache's furniture picker1306: container398, five contract tiers, and native Build children. */
public final class Native950ConstructionRepairUi {
    static final int FACE=1306,CONTAINER=398,VARP=841;
    private static final Object KEY=new Object();
    private static Object verified;
    private static final Map<Integer,Integer> PRODUCTS=new HashMap<>();
    private Native950ConstructionRepairUi(){}
    static boolean station(Player p,WorldObject o){return Native950InventionScreens.live(p)&&!p.isLocked()&&!p.closeInterfaceLocked
        &&o!=null&&World.getObjectWithType(o,o.getType())==o&&reach(p,o)&&Native950ConstructionContractUi.known(p)&&Native950ConstructionContracts.pending(p,o);}
    static boolean reach(Player p,WorldObject o){return p.getPlane()==o.getPlane()&&!p.hasWalkSteps()&&p.withinDistance(o,4)
        &&com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),p.getSize(),new com.rs.game.route.strategy.ObjectStrategy(o),false)==0&&!com.rs.game.route.RouteFinder.lastIsAlternative();}
    static final class View {
        final WorldObject object;final WorldTile origin;final Object controller;final io.netty.channel.Channel channel;
        final Native950ConstructionContracts.State contract;final byte[] saved;final long opened=System.nanoTime();
        int mask=-1,settle=3;boolean busy;
        View(Player p,WorldObject o){object=o;origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();contract=Native950ConstructionContracts.state(p);saved=contract.encode();}
        boolean anchor(Player p){return station(p,object)&&origin.matches(p)&&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel()
            &&contract==Native950ConstructionContracts.state(p)&&Arrays.equals(saved,contract.encode());}
    }
    static View view(Player p){Object o=p==null?null:p.getTemporaryAttributtes().get(KEY);return o instanceof View?(View)o:null;}
    static boolean current(Player p,View v){return v!=null&&view(p)==v&&v.anchor(p)&&Native950InventionScreens.isOpen(p,FACE);}
    static int product(int object,int tier){verify();Integer base=PRODUCTS.get(object);return base==null||tier<0||tier>=5?-1:tier==4?63412+(base-50917)/4:base+tier;}
    public static void open(Player p,WorldObject o){if(!station(p,o))return;verify();close(p);p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();p.setRouteEvent(null);p.resetWalkSteps();
        View v=new View(p,o);p.getTemporaryAttributtes().put(KEY,v);publish(p,v,true);Native950InventionScreens.openCentral(p,FACE,480,325);
        for(int tier=0;tier<5;tier++)send(p,Native950Packets.interfaceEvents(FACE,6+7*tier,4,4,2));send(p,Native950Packets.interfaceEvents(FACE,54,-1,-1,2));refresh(p);p.getRealChannel().flush();
    }
    static void publish(Player p,View v,boolean cards){int mask=0;for(int i=0;i<5;i++)if(Native950ConstructionContracts.refusal(p,v.object,Native950ConstructionContracts.TIERS[i])==null)mask|=1<<(i+1);
        if(mask!=v.mask){v.mask=mask;Native950ArchaeologyUi.varp(p,VARP,mask);}if(cards){int[] ids={-1,-1,-1,-1,-1,-1,-1},amounts=new int[7];for(int i=0;i<5;i++){ids[i]=product(v.object.getId(),i);amounts[i]=1;}send(p,Native950Packets.inventoryFull(CONTAINER,false,ids,amounts));}
    }
    static void refresh(Player p){for(int i=0;i<7;i++){int c=6+7*i;send(p,Native950Packets.runClientScript(6312,i+1,FACE<<16|c,FACE<<16|c-4,FACE<<16|c-3,FACE<<16|c-2,FACE<<16|c-1,FACE<<16|c+1));}}
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){if(a.interfaceId()!=FACE||view(p)==null)return false;View v=view(p);if(!current(p,v)){close(p);return true;}if(v.busy||a.itemId()!=-1||a.option()!=1)return true;
        if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),a.slot(),a.itemId(),PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v))return true;
        if(a.componentId()==54&&a.slot()==-1){close(p);return true;}int tier=(a.componentId()-6)/7;
        if(a.componentId()<6||a.componentId()!=6+7*tier||tier<0||tier>=5||a.slot()!=4)return true;
        String reason=Native950ConstructionContracts.refusal(p,v.object,Native950ConstructionContracts.TIERS[tier]);if(reason!=null){p.sendMessage(reason);publish(p,v,false);refresh(p);return true;}
        v.busy=true;close(p);if(v.anchor(p))Native950ConstructionContracts.repair(p,v.object,Native950ConstructionContracts.TIERS[tier]);return true;
    }
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}int before=v.mask;publish(p,v,false);if(v.settle>0&&--v.settle==0){publish(p,v,true);refresh(p);}else if(before!=v.mask)refresh(p);}
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(!Native950InventionScreens.isOpen(p,FACE)){close(p);return false;}if(System.nanoTime()-v.opened>=800000000L)close(p);return true;}
    public static void close(Player p){if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);Native950InventionScreens.closeCentral(p,FACE);}
    private static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    static Map<Integer,Integer> materials(int item){ItemDefinitions d=ItemDefinitions.getItemDefinitions(item);Map<Integer,Integer> m=new TreeMap<>();for(int param=211;param<=221;param+=2){int id=d.getCSOpcode(param,-1),n=d.getCSOpcode(param+1,0);if(id>=0&&n>0)m.put(id,n);}return m;}
    public static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/construction-repair-ui-950.properties");Native950ConstructionContractUi.verify();PRODUCTS.clear();
        for(int owner=0;owner<11;owner++){Native950InventionPerkData.Row row=Native950InventionPerkData.decode(Native950ConstructionContractUi.DB[owner]);for(Native950ConstructionContracts.Spot spot:Native950ConstructionContracts.spots(Native950ConstructionContractUi.KEYS[owner])){
            int tuple=Native950ConstructionContractUi.tuple(row,spot.object);int base=(Integer)row.column(5).get(tuple)[1];if(base<50917||base>51013||(base-50917)%4!=0)throw new IllegalStateException("Unknown contract product "+base);PRODUCTS.put(spot.object,base);
            Native950ConstructionContracts.Furniture f=Native950ConstructionContracts.FURNITURE.get(spot.furniture);
            for(int tier=0;tier<5;tier++){Native950ConstructionContracts.Tier t=Native950ConstructionContracts.TIERS[tier];int id=tier==4?63412+(base-50917)/4:base+tier;Map<Integer,Integer> expected=new TreeMap<>();expected.put(t.plank,f.planks);expected.put(1539,f.nails);for(int[] extra:f.extras)expected.put(extra[0]<0?t.bar:extra[0],extra[1]);
                if(ItemDefinitions.getItemDefinitions(id).getCSOpcode(23,-1)!=t.level||!materials(id).equals(expected))throw new IllegalStateException("Contract repair material disagreement "+spot.object+"/"+id+": "+materials(id)+" != "+expected);
            }
        }}verified=Cache.STORE;
    }
}
