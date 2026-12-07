package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Arrays;

/** Native1900, its capacity-lock script13652 and invalid-backpack mask7255. */
public final class Native950InventionGizmoBagUi {
    static final int FACE=1900,CONTAINER=841;
    private static final Object KEY=new Object();
    private Native950InventionGizmoBagUi(){}
    static final class View {
        final int bag;final WorldTile origin;final Channel owner;final Object controller;
        byte[] shown;Native950Containers.Snapshot backpack;int selected=-1;
        View(Player p,int bag){this.bag=bag;origin=new WorldTile(p);owner=p.getRealChannel();controller=p.getControlerManager().getControler();}
    }
    static View view(Player p){Object o=p==null?null:p.getTemporaryAttributtes().get(KEY);return o instanceof View?(View)o:null;}
    static boolean opened(Player p){View v=view(p);return v!=null&&Native950InventionScreens.isOpen(p,FACE)&&Native950InventionScreens.live(p)
        &&!p.isLocked()&&!p.closeInterfaceLocked&&!p.isNative950ForceMovementActive()&&p.getNextWorldTile()==null
        &&v.owner==p.getRealChannel()&&v.origin.matches(p)&&v.controller==p.getControlerManager().getControler()
        &&Native950InventionGizmoBag.carried(p)==v.bag;}
    static void open(Player p,int slot,int bag){
        if(!Native950InventionItems.ready(p)||slot<0||slot>=28||!Native950InventionGizmoBag.isBag(bag))return;
        Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=bag)return;
        Native950QuestPinFile.verify("/native950/invention-gizmo-bag-ui-950.properties");
        p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        Native950InventionScreens.openCentral(p,FACE,446,370);View v=new View(p,bag);p.getTemporaryAttributtes().put(KEY,v);
        grid(p,3,CONTAINER,5,4,"Withdraw","Check perks");grid(p,2,93,4,7,"Deposit","Check perks");
        Native950InventionScreens.send(p,Native950Packets.runClientScript(13652,FACE<<16|11,5,4,bag));
        for(int c:new int[]{13,18,26})events(p,c,-1,-1,2);
        refresh(p,v);
    }
    private static void grid(Player p,int component,int container,int cols,int rows,String first,String second){
        Native950InventionScreens.send(p,Native950Packets.runClientScript(150,FACE<<16|component,container,cols,rows,0,-1,
            first,second,"","","","","","","",0));events(p,component,0,component==2?27:19,0x406);
    }
    private static void events(Player p,int c,int low,int high,int mask){Native950InventionScreens.send(p,Native950Packets.interfaceEvents(FACE,c,low,high,mask));}
    static void refresh(Player p,View v){
        Native950InventionDeviceState s=Native950InventionDeviceState.of(p);int[] ids=new int[36],amounts=new int[36];Arrays.fill(ids,-1);
        for(int i=0;i<s.bagIds.size();i++){ids[i]=s.bagIds.get(i)[0];amounts[i]=1;}
        Native950InventionScreens.send(p,Native950Packets.inventoryFull(CONTAINER,false,ids,amounts));
        int invalid=0;for(int i=0;i<28;i++)if(!Native950InventionGizmoBag.storable(p.getInventory().getItem(i)))invalid|=1<<i;
        Native950ArchaeologyUi.varp(p,7255,invalid);Native950InventionScreens.send(p,Native950Packets.runClientScript(13654));
        if(v.selected>=s.bagIds.size())v.selected=-1;
        Item selected=v.selected<0?null:Native950ItemState.decode(s.bagStates.get(v.selected)).materialize(s.bagIds.get(v.selected)[0],1);
        details(p,selected);v.shown=s.encode();v.backpack=Native950Skilling.containers(p).inventorySnapshot().detachedCopy();
    }
    /** The existing native perk-row renderer supplies the name/rank and cache-authored hover description. */
    private static void details(Player p,Item item){
        int panel=FACE<<16;Native950InventionScreens.send(p,Native950Packets.runClientScript(11,panel));
        Native950InventionScreens.send(p,Native950Packets.runClientScript(12086,panel,0,6,5,197,
            item==null?"Choose Check perks on a gizmo to inspect it.":Native950Production.name(item.getId()),29166));
        if(item==null)return;InventionData data=item.getInventionData();
        InventionData.Perk[] perks=data.getGizmos()[0].getPerks();
        for(int i=0;i<2;i++)if(perks[i]!=null&&perks[i].getId()>0){
            int packed=perks[i].getId()|perks[i].getRank()<<16;
            Native950InventionScreens.send(p,Native950Packets.runClientScript(12189,panel,1+i*2,6,35+i*48,197,packed));
        }
    }
    static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(a.interfaceId()!=FACE)return false;View v=view(p);if(!opened(p)){close(p);return true;}
        int c=a.componentId(),op=a.option();if(!p.getControlerManager().processButtonClick(FACE,c,a.slot(),a.itemId(),PacketRepository.ACTION_BUTTON1_PACKET))return true;
        if(!opened(p)){close(p);return true;}
        if(c==13&&op==1&&a.slot()==-1&&a.itemId()==-1){close(p);return true;}
        Native950InventionDeviceState s=Native950InventionDeviceState.of(p);
        if(!Arrays.equals(v.shown,s.encode())){refresh(p,v);return true;}
        if((c==18||c==26)&&op==1&&a.slot()==-1&&a.itemId()==-1){
            if(c==18){while(Native950InventionGizmoBag.stored(p)>0&&Native950InventionGizmoBag.withdraw(p,0)){}v.selected=-1;}
            else Native950InventionGizmoBag.depositAll(p,v.bag);refresh(p,v);return true;
        }
        Item item=null;int slot=a.slot();
        if(c==3&&slot>=0&&slot<s.bagIds.size())item=Native950ItemState.decode(s.bagStates.get(slot)).materialize(s.bagIds.get(slot)[0],1);
        else if(c==2&&slot>=0&&slot<28)item=p.getInventory().getItem(slot);
        if(item==null||a.itemId()!=item.getId()||!Native950InventionGizmoBag.storable(item))return true;
        if(op==10){p.sendMessage(com.rs.utils.data.parsers.items.ItemExaminesDataParser.getExamine(item));return true;}
        if(op==2){v.selected=c==3?slot:-1;details(p,item);return true;}
        if(op!=1)return true;
        if(c==3){Native950InventionGizmoBag.withdraw(p,slot);v.selected=-1;}
        else if(c==2)Native950InventionGizmoBag.deposit(p,v.bag,slot);
        refresh(p,v);return true;
    }
    static void tick(Player p){View v=view(p);if(v==null)return;if(!opened(p)){close(p);return;}
        Native950Containers c=Native950Skilling.containers(p);if(c==null){close(p);return;}
        if(!Arrays.equals(v.shown,Native950InventionDeviceState.of(p).encode())||!v.backpack.same(c.inventorySnapshot()))refresh(p,v);
    }
    static void close(Player p){if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);Native950InventionScreens.closeCentral(p,FACE);}
}
