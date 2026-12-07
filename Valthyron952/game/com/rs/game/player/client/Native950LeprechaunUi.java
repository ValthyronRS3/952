package com.rs.game.player.client;

import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Arrays;

/** Actual Farming Store761, paired storage varbits and native Store/Remove/Noted-X/drag controls. */
public final class Native950LeprechaunUi {
    public static final int FACE=761;
    static final int[] LEFT={23,28,30,32,34,36,38,76,80,13,15,17,19,21};
    static final int[] RIGHT={54,59,61,63,65,67,69,78,81,44,46,48,50,52};
    static final int[] LEFT_BG={22,27,29,31,33,35,37,39,77,12,14,16,18,20};
    static final int[] RIGHT_BG={53,58,60,62,64,66,68,70,79,43,45,47,49,51};
    static final int[] CANS={5331,5333,5334,5335,5336,5337,5338,5339,5340,18682};
    private static final Object KEY=new Object();
    private Native950LeprechaunUi(){}
    static final class View {
        final NPC npc;final Channel channel;final Object controller;final WorldTile origin;final long opened=System.nanoTime();
        byte[] stock;Native950Containers.Snapshot inventory;Item[] identities;Item weapon;Native950ItemState weaponState;int[] shownLeft=new int[14],shownRight=new int[14];
        int settle=3,pending=-1,timeout;boolean deposit,noted,busy;
        View(Player p,NPC n){npc=n;channel=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean current(Player p,View v){return v!=null&&view(p)==v&&v.channel==p.getRealChannel()&&v.controller==p.getControlerManager().getControler()&&v.origin.matches(p)&&Native950Leprechaun.ready(p,v.npc)&&Native950InventionScreens.isOpen(p,FACE);}
    static boolean unchanged(Player p,View v){if(!current(p,v)||!Arrays.equals(v.stock,Native950FeatureState.stored(p).get(5))||v.weapon!=p.getEquipment().getItem(3)||!v.weaponState.equals(Native950ItemState.capture(p.getEquipment().getItem(3)))||!v.inventory.same(Native950Skilling.containers(p).inventorySnapshot()))return false;for(int i=0;i<28;i++)if(v.identities[i]!=p.getInventory().getItem(i))return false;return true;}
    public static void open(Player p,NPC n){if(!Native950Leprechaun.ready(p,n)||Native950Leprechaun.read(p)==null)return;verify();p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);p.getDialogueManager().finishDialogue();
        close(p);Native950InventionScreens.openCentral(p,FACE,600,360);View v=new View(p,n);p.getTemporaryAttributtes().put(KEY,v);
        for(int c:new int[]{10,25,41,56,75})events(p,c,IComponentDefinitions.getInterface(FACE)[c].activeProperties.settings);
        for(int i=0;i<14;i++)for(int c:new int[]{LEFT[i],RIGHT[i]})events(p,c,IComponentDefinitions.getInterface(FACE)[c].activeProperties.settings|(4<<18));
        refresh(p,v);
    }
    static int inventoryItem(Player p,int row){
        if(row==0){int chosen=6797;for(int can:CANS)for(Item i:p.getInventory().items.getItems())if(i!=null&&Native950Leprechaun.unnoted(i.getId())==can&&i.getAmount()>0)chosen=can;return chosen;}
        if(row==13){Item weapon=p.getEquipment().getItem(3);if(weapon!=null&&weapon.getId()==7409&&weapon.getAmount()>0)return 7409;for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==7409&&i.getAmount()>0)return 7409;}
        return Native950Leprechaun.ITEMS[row];
    }
    static void refresh(Player p,View v){Native950Leprechaun.Stock s=Native950Leprechaun.read(p);if(s==null){close(p);return;}
        v.stock=Native950FeatureState.stored(p).get(5);v.inventory=Native950Skilling.containers(p).inventorySnapshot();v.identities=p.getInventory().items.getItems().clone();v.weapon=p.getEquipment().getItem(3);v.weaponState=Native950ItemState.capture(v.weapon);
        int can=0;for(int i=0;i<CANS.length;i++)if(s.can==CANS[i])can=i+1;
        int[] bits={176,177,178,179,180,181,182,183,185,5061,5054,5062,36900,41580,36901,43922};
        int[] values={s.count(9),s.count(10),s.count(11),s.count(13),can,s.count(12),s.count(1)&31,s.count(2),s.item(13)==7409?1:0,s.count(1)>>>5,s.count(6),s.count(5),s.count(3),s.count(4),s.count(7),s.count(8)};
        for(int i=0;i<bits.length;i++)Native950ArchaeologyUi.varbit(p,bits[i],values[i]);
        for(int row=0;row<14;row++){
            v.shownLeft[row]=row==0&&s.can==0?6797:s.item(row);v.shownRight[row]=inventoryItem(p,row);
            int base=row==0?6797:Native950Leprechaun.ITEMS[row];
            send(p,Native950Packets.runClientScript(5391,FACE<<16|LEFT[row],FACE<<16|LEFT_BG[row],base,0));
            send(p,Native950Packets.runClientScript(5483,FACE<<16|RIGHT[row],FACE<<16|RIGHT_BG[row],base,0));
        }
    }
    static int row(int[] components,int component){for(int i=0;i<components.length;i++)if(components[i]==component)return i;return -1;}
    static boolean controller(Player p,int component,int item){return p.getControlerManager().processButtonClick(FACE,component,-1,item,PacketRepository.ACTION_BUTTON1_PACKET);}
    static boolean transfer(Player p,View v,int row,int amount,boolean deposit,boolean noted){if(v.busy||row<0||row>=14||amount<1||!unchanged(p,v))return false;v.busy=true;
        try{boolean changed;
            if(deposit){int chosen=-1,expected=-1;if(row==0||row==13)for(int i=0;i<28;i++){Item held=p.getInventory().getItem(i);if(held!=null&&Native950Leprechaun.unnoted(held.getId())==v.shownRight[row]){chosen=i;expected=held.getId();break;}}if((row==0||row==13)&&chosen<0){if(row==13&&storeWorn(p,v)){if(current(p,v))refresh(p,v);return true;}return false;}
                changed=Native950Leprechaun.store(p,v.npc,row,amount,chosen,expected,()->unchanged(p,v));
            }else changed=Native950Leprechaun.withdraw(p,v.npc,row,amount,noted,()->unchanged(p,v));
            if(current(p,v))refresh(p,v);return changed;
        }finally{v.busy=false;}
    }
    static boolean storeWorn(Player p,View v){
        Item worn=p.getEquipment().getItem(3);Native950Leprechaun.Stock s=Native950Leprechaun.read(p);if(worn==null||worn.getId()!=7409||worn.getAmount()!=1||!Native950Leprechaun.ordinary(worn)||s==null||s.count(13)!=0||!unchanged(p,v))return false;
        Native950FeatureState before=Native950FeatureState.stored(p);Native950Leprechaun.Stock next=s.copy();next.counts[12]=7409;byte[] saved=Native950Leprechaun.encode(next);try{before.with(5,saved);}catch(IllegalArgumentException full){return false;}
        if(!p.getControlerManager().canRemoveEquip(3,7409)||Native950FeatureState.stored(p)!=before||!unchanged(p,v)||p.getEquipment().getItem(3)!=worn||!Native950Leprechaun.ordinary(worn))return false;
        p.getEquipment().getItems().set(3,null);Native950FeatureState.put(p,5,saved);p.getEquipment().refresh(3);p.getAppearence().generateAppearenceData();Native950MeleeGear.refreshLifeBonus(p);return true;
    }
    static void request(Player p,View v,int row,boolean deposit,boolean noted){if(v.pending>=0||!unchanged(p,v))return;Native950QuantityInput.verify();v.pending=row;v.deposit=deposit;v.noted=noted;v.timeout=300;
        send(p,Native950Packets.openSub(1477,750,1418,true));send(p,Native950Packets.openSub(1418,2,1469,true));send(p,Native950Packets.hideInterface(1477,748,false));send(p,Native950Packets.runClientScript(17396,deposit?"How many would you like to store?":"How many would you like to remove?"));
    }
    public static boolean cancel(Player p){if(Native950LeprechaunPotions.cancel(p))return true;View v=view(p);if(v==null||v.pending<0)return false;v.pending=-1;v.timeout=0;send(p,Native950Packets.closeSub(1477,750));send(p,Native950Packets.hideInterface(1477,748,true));return true;}
    public static boolean count(Player p,long count){if(Native950LeprechaunPotions.count(p,count))return true;View v=view(p);if(v==null||v.pending<0)return false;int row=v.pending;boolean deposit=v.deposit,noted=v.noted;cancel(p);if(count>0&&count<=Integer.MAX_VALUE&&unchanged(p,v))transfer(p,v,row,(int)count,deposit,noted);return true;}
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){if(Native950LeprechaunPotions.handle(p,a))return true;if(a.interfaceId()!=FACE)return false;View v=view(p);if(!current(p,v)){close(p);return true;}if(v.busy||a.slot()!=-1)return true;
        int c=a.componentId(),op=a.option();if(c==75&&op==1&&a.itemId()==-1){close(p);return true;}
        int row=row(LEFT,c);boolean deposit=false;if(row<0){row=row(RIGHT,c);deposit=true;}if(row<0||a.itemId()!=(deposit?v.shownRight[row]:v.shownLeft[row])||op<1||op>10)return true;
        if(!controller(p,c,a.itemId())||!current(p,v))return true;if(!unchanged(p,v)){cancel(p);refresh(p,v);return true;}
        String[] options=IComponentDefinitions.getInterface(FACE)[c].ops;if(options==null||op>options.length||options[op-1]==null||options[op-1].isEmpty())return true;
        if(op==10){p.sendMessage(Native950Production.name(a.itemId())+": "+Native950Leprechaun.stored(p,row)+" stored.");return true;}
        if(v.pending>=0)return true;
        if(op==4||op==6){if(op!=6||!deposit&&Native950Leprechaun.storageNote(Native950Leprechaun.read(p).item(row))>=0)request(p,v,row,deposit,op==6);return true;}
        int amount=op==1?1:op==2?5:op==3?15:op==5?Integer.MAX_VALUE:0;if(amount>0)transfer(p,v,row,amount,deposit,false);return true;
    }
    public static boolean drag(Player p,Native950Actions.DragAction a){if(Native950LeprechaunPotions.drag(p,a))return true;if(a.sourceInterfaceId()!=FACE&&a.targetInterfaceId()!=FACE)return false;View v=view(p);if(!current(p,v)||v.busy||v.pending>=0||a.sourceInterfaceId()!=FACE||a.targetInterfaceId()!=FACE||a.sourceSlot()!=-1||a.targetSlot()!=-1||a.targetItemId()!=-1)return true;
        int row=row(LEFT,a.sourceComponentId());boolean deposit=false;if(row<0){row=row(RIGHT,a.sourceComponentId());deposit=true;}if(row<0||a.sourceItemId()!=(deposit?v.shownRight[row]:v.shownLeft[row]))return true;
        boolean tool=row==0||row>=9;int target=deposit?(tool?10:25):(tool?41:56);if(a.targetComponentId()!=target||!controller(p,a.sourceComponentId(),a.sourceItemId())||!current(p,v))return true;
        if(!unchanged(p,v)){refresh(p,v);return true;}transfer(p,v,row,1,deposit,false);return true;
    }
    public static void tick(Player p){Native950LeprechaunPotions.tick(p);View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.busy)return;if(v.pending>=0&&--v.timeout<=0)cancel(p);
        if(!unchanged(p,v)){cancel(p);refresh(p,v);}else if(v.settle>0&&--v.settle==0)refresh(p,v);
    }
    public static boolean closeModal(Player p){if(Native950LeprechaunPotions.closeModal(p))return true;View v=view(p);if(v==null)return false;if(cancel(p))return true;if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    public static void close(Player p){Native950LeprechaunPotions.close(p);if(view(p)==null)return;cancel(p);p.getTemporaryAttributtes().remove(KEY);Native950InventionScreens.closeCentral(p,FACE);}
    static void events(Player p,int c,int mask){send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,mask));}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    public static void verify(){Native950Leprechaun.verifyCacheBindings();Native950QuestPinFile.verify("/native950/farming-leprechaun-ui-950.properties");}
}
