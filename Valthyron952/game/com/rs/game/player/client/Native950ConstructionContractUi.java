package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;

/** Actual Construction Contracts minigame sidebar736, driven by the paired client's table116. */
public final class Native950ConstructionContractUi {
    static final int FACE=736,ROOT=1477,HOST=291,WRAPPER=289,CONTRACT=48371,TOWN=48373;
    static final int[] PIECES={48597,48598,48599,48600,48601};
    static final String[] KEYS={"bob","victoria","aereck","shoplumb","charos","shopvarr","bartender","ned","aggie","wom","shopedge"};
    static final int[] DB={3756,3757,3793,3794,3795,3796,3797,3798,3799,3800,3801};
    private static Object verified;private static final Map<String,Native950InventionPerkData.Row> ROWS=new HashMap<>();
    private Native950ConstructionContractUi(){}
    static boolean live(Player p){return Native950HunterMarkShop.live(p);}
    static boolean mounted(Player p){return p.getInterfaceManager().getInterfaceParentId(FACE)==((ROOT<<16)|HOST);}
    static int tuple(Native950InventionPerkData.Row row,int object){List<Object[]> furniture=row.column(5);int bit=ObjectDefinitions.getObjectDefinitions(object).configFileId;
        for(int i=0;i<furniture.size();i++){int candidate=(Integer)furniture.get(i)[0];if(candidate==object||bit>=0&&ObjectDefinitions.getObjectDefinitions(candidate).configFileId==bit)return i;}return -1;
    }
    static boolean known(Player p){return Native950ConstructionContracts.validSaved(Native950FeatureState.stored(p).get(136));}
    public static void open(Player p){if(!live(p)||!known(p))return;verify();
        if(!mounted(p)&&p.getInterfaceManager().containsInterfaceAtParent(ROOT,HOST)){p.sendMessage("Finish the current minigame view before reading your contract.");return;}
        publish(p);
        if(!mounted(p)){send(p,Native950Packets.openSub(ROOT,HOST,FACE,true));p.getInterfaceManager().registerNativeOpen(FACE,ROOT,HOST);send(p,Native950Packets.hideInterface(ROOT,WRAPPER,false));}
        send(p,Native950Packets.runClientScript(8862,17,1));send(p,Native950Packets.runClientScript(8310,17));send(p,Native950Packets.runClientScript(1364));refresh(p);p.getRealChannel().flush();
    }
    public static void publish(Player p){if(!live(p)||!known(p))return;verify();Native950ConstructionContracts.State s=Native950ConstructionContracts.state(p);Native950InventionPerkData.Row row=ROWS.get(s.contractee());
        int[] selected=new int[5];if(s.contractee()!=null){if(row==null)return;int[] spots=s.spots();for(int i=0;i<5;i++){selected[i]=tuple(row,spots[i]);if(selected[i]<0)return;}}
        bit(p,CONTRACT,row==null?0:row.integer(0,0));bit(p,TOWN,row==null?0:row.integer(7,0));for(int i=0;i<5;i++)bit(p,PIECES[i],selected[i]);
        if(mounted(p))refresh(p);
    }
    static void refresh(Player p){send(p,Native950Packets.runClientScript(15400));send(p,Native950Packets.runClientScript(15402));}
    public static void close(Player p){if(!mounted(p))return;send(p,Native950Packets.closeSub(ROOT,HOST));p.getInterfaceManager().unregisterNativeOpen(FACE);send(p,Native950Packets.hideInterface(ROOT,WRAPPER,true));send(p,Native950Packets.runClientScript(8841,58,0));send(p,Native950Packets.runClientScript(8862,17,0));send(p,Native950Packets.runClientScript(1364));}
    private static void bit(Player p,int id,int value){p.getVarsManager().setVarBit(id,value);send(p,Native950Packets.varbitSmall(id,value));}
    private static void send(Player p,Native950Packets.Packet packet){if(p.getRealChannel()!=null&&p.getRealChannel().isActive())p.getRealChannel().write(packet);}
    public static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/construction-contract-ui-950.properties");ROWS.clear();
        for(int i=0;i<KEYS.length;i++){Native950InventionPerkData.Row row=Native950InventionPerkData.decode(DB[i]);if(row.table!=116||row.integer(0,-1)!=i+1||row.integer(6,0)!=5||row.string(2)==null||row.string(3)==null||row.integer(7,-1)<0||row.integer(7,4)>3)throw new IllegalStateException("Changed contract DB row "+DB[i]);
            for(Native950ConstructionContracts.Spot spot:Native950ConstructionContracts.spots(KEYS[i]))if(tuple(row,spot.object)<0)throw new IllegalStateException("Contract spot missing from native HUD "+spot.object);
            ROWS.put(KEYS[i],row);
        }verified=Cache.STORE;
    }
}
