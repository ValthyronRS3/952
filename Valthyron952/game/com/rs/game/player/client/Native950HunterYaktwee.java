package com.rs.game.player.client;

import com.google.gson.Gson;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.utils.data.parsers.misc.pojos.ShopPojo;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.*;

/** Yaktwee's original bag1408 (CS14329-31) and ordinary stall1265; Wiki revisions37131669/37120836/37151447. */
public final class Native950HunterYaktwee {
    public static final int TAG=209,FACE=1408;
    static final int NPC_ID=12337;
    static final int[] ITEMS={19805,19808,19809,19819,19814,19824,28085},LIMITS={1,1,15,15,15,15,255};
    static final int[] BUTTONS={13,17,26,28,30,32,34},ART={14,18,27,29,31,33,35},CARDS={11,12,21,22,23,24,25};
    static final int[] BITS={18339,18340,18341,18342,18343,18344,18345};
    private static final Object KEY=new Object();
    private static ShopViewer shop,ironShop;
    private Native950HunterYaktwee(){}
    /** Version1 + lure/stick-kind/five bounded slice counts. Stick2 means one enhanced stick, never two tools. */
    public static boolean validSaved(byte[] raw){if(raw==null||raw.length!=8||raw[0]!=1)return false;for(int i=0;i<7;i++)if((raw[i+1]&255)>(i==1?2:LIMITS[i]))return false;return true;}
    static int[] read(Player p){byte[] raw=Native950FeatureState.stored(p).get(TAG);if(raw==null)return new int[7];if(!validSaved(raw))return null;int[] a=new int[7];for(int i=0;i<7;i++)a[i]=raw[i+1]&255;return a;}
    static byte[] encode(int[] a){byte[] raw=new byte[8];raw[0]=1;for(int i=0;i<7;i++)raw[i+1]=(byte)a[i];if(!validSaved(raw))throw new IllegalArgumentException("Invalid Yaktwee custody");return raw;}
    static boolean ready(Player p,NPC n){return n!=null&&n.getId()==NPC_ID&&Native950QuestReach.nearNpc(p,n)&&p.getSkills().getLevelForXp(Skills.HUNTER)>=72;}
    static boolean gate(Player p,NPC n){if(n==null||n.getId()!=NPC_ID||!Native950QuestReach.nearNpc(p,n))return false;if(p.getSkills().getLevelForXp(Skills.HUNTER)<72){p.sendMessage("You need a Hunting skill of level 72 to catch charm sprites.");return false;}return true;}
    static synchronized ShopViewer store(boolean iron){if(shop==null){ShopPojo data=new Gson().fromJson("{\"shopId\":0,\"name\":\"Yaktwee's Invizzy Critters Stall\",\"npcIds\":[12337],\"isSellingBlocked\":true,\"items\":[{\"id\":19805,\"amount\":1,\"noBuyback\":true},{\"id\":19808,\"amount\":1,\"noBuyback\":true}]}",ShopPojo.class);shop=new ShopViewer(data);ironShop=new ShopViewer((ShopPojo)data.clone());}return iron?ironShop:shop;}
    static boolean openShop(Player p,NPC n){if(!gate(p,n))return false;verify();Native950Shops.verifyCacheBindings();close(p);p.stopAll(true,true);if(p.getDialogueManager().getDialogue()!=null||!ready(p,n))return false;ShopViewer s=store(p.isIronMan()||p.isHCIronMan()||p.isNoviceIronMan()||p.isExpertIronMan()||p.isIntermediateIronMan());s.addPlayer(p);if(Native950ShopUi.viewing(p)!=s)return false;Native950ShopTransactions.bindMerchant(p,n);Native950FaceLock.lock(p,n);return true;}
    static boolean talk(Player p,NPC n){if(!Native950QuestReach.nearNpc(p,n))return false;Item weapon=p.getEquipment().getItem(3);int slot=Native950QuestExchange.findOrdinary(p,19808);if(Native950HunterCharmSprites.total(p)>=1000&&(weapon!=null&&weapon.getId()==19808||slot>=0)){
        final Item held=weapon!=null&&weapon.getId()==19808?weapon:p.getInventory().getItem(slot);final int place=held==weapon?-1:slot;final Channel channel=p.getRealChannel();final Object controller=p.getControlerManager().getControler();final WorldTile origin=new WorldTile(p);
        Native950PofDialogue.open(p,Native950PofDialogue.npcPage(NPC_ID,"Ah, "+p.getDisplayName()+". I see you've caught 1,000 vizzy critters recently, so I'll do you a favour and upgrade your Yaktwee stick. How about that?"),Native950PofDialogue.choose("Select an option","Sure!",(Runnable)()->{java.util.function.BooleanSupplier valid=()->Native950QuestReach.nearNpc(p,n)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&origin.matches(p)&&Native950HunterCharmSprites.total(p)>=1000&&Native950QuestExchange.ordinary(held)&&held.getId()==19808&&held.getAmount()==1;boolean changed=false;
            if(place>=0)changed=Native950QuestExchange.exchangeSlot(p,place,19808,new Item[]{new Item(28084)},()->Native950HunterCharmSprites.total(p),()->valid.getAsBoolean()&&p.getInventory().getItem(place)==held,()->{});
            else if(valid.getAsBoolean()&&p.getEquipment().getItem(3)==held&&p.getControlerManager().canRemoveEquip(3,19808)&&valid.getAsBoolean()&&p.getEquipment().getItem(3)==held){p.getEquipment().getItems().set(3,new Item(28084));p.getEquipment().refresh(3);p.getAppearence().generateAppearenceData();changed=true;}
            if(changed)Native950PofDialogue.open(p,Native950PofDialogue.npcPage(NPC_ID,"There, I've improved your stick. Hope you're happy!"));},"Nah, I'll pass",(Runnable)()->{if(Native950QuestReach.nearNpc(p,n))Native950PofDialogue.open(p,Native950PofDialogue.npcPage(NPC_ID,"Your loss!"));}));return true;}
        Native950PofDialogue.open(p,Native950PofDialogue.choose("Select an option","Hey, Yaktwee. How are you?",(Runnable)()->{if(Native950QuestReach.nearNpc(p,n))Native950PofDialogue.open(p,Native950PofDialogue.npcPage(NPC_ID,"I've been keeping count on how many of them vizzy critters have been caught. I reckon it must be about "+Native950HunterCharmSprites.total(p)+" already!"));},"Can you remind me about 'sumna critters', please?",(Runnable)()->{if(Native950QuestReach.nearNpc(p,n))Native950PofDialogue.open(p,Native950PofDialogue.npcPage(NPC_ID,"Wield the stick, throw the sprite lure by targeting a moving bush - it'll automatically return to ya once you're done."));},"Could you store a few items for me?",(Runnable)()->open(p,n),"Can you open the shop please?",(Runnable)()->openShop(p,n),"Okay, thanks.",(Runnable)()->{}));return true;
    }
    static final class View {
        final NPC npc;final Channel channel;final Object controller;final WorldTile origin;final long opened=System.nanoTime();
        Native950FeatureState features;Native950Containers.Snapshot inventory;Item[] identities;Item weapon;Native950ItemState weaponState;int pending=-1,timeout,settle=3;boolean busy;
        View(Player p,NPC n){npc=n;channel=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean current(Player p,View v){return v!=null&&view(p)==v&&v.channel==p.getRealChannel()&&v.controller==p.getControlerManager().getControler()&&v.origin.matches(p)&&ready(p,v.npc)&&Native950InventionScreens.isOpen(p,FACE);}
    static boolean unchanged(Player p,View v){if(!current(p,v)||!Arrays.equals(v.features.get(TAG),Native950FeatureState.stored(p).get(TAG))||!v.inventory.same(Native950Skilling.containers(p).inventorySnapshot())||v.weapon!=p.getEquipment().getItem(3)||!v.weaponState.equals(Native950ItemState.capture(v.weapon)))return false;for(int i=0;i<28;i++)if(v.identities[i]!=p.getInventory().getItem(i))return false;return true;}
    static int item(int[] a,int row){return row==1&&a[1]==2?28084:ITEMS[row];}
    static int amount(int[] a,int row){return row==1&&a[1]==2?1:a[row];}
    static void lockBackpack(Player p,boolean locked){for(int[] c:new int[][]{{1473,5},{1474,8}})send(p,Native950Packets.interfaceEvents(c[0],c[1],0,27,locked?0:Native950InventoryMenu.EVENT_MASK));}
    public static boolean open(Player p,NPC n){if(!gate(p,n)||read(p)==null)return false;verify();p.stopAll(true,true);if(p.getDialogueManager().getDialogue()!=null||!ready(p,n))return false;close(p);Native950InventionScreens.openCentral(p,FACE,188,268);View v=new View(p,n);p.getTemporaryAttributtes().put(KEY,v);for(int c:new int[]{7,13,17,16,26,28,30,32,34,37})send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,IComponentDefinitions.getInterface(FACE)[c].activeProperties.settings));lockBackpack(p,true);refresh(p,v);return true;}
    static void refresh(Player p,View v){int[] a=read(p);if(a==null){close(p);return;}v.features=Native950FeatureState.stored(p);v.inventory=Native950Skilling.containers(p).inventorySnapshot();v.identities=p.getInventory().items.getItems().clone();v.weapon=p.getEquipment().getItem(3);v.weaponState=Native950ItemState.capture(v.weapon);
        Native950ArchaeologyUi.varbit(p,18338,Math.min(1023,Math.max(0,Native950HunterCharmSprites.total(p))));
        for(int i=0;i<7;i++){Native950ArchaeologyUi.varbit(p,BITS[i],a[i]);send(p,Native950Packets.runClientScript(14329,FACE<<16|CARDS[i],FACE<<16|BUTTONS[i],FACE<<16|ART[i]));}
    }
    static boolean transfer(Player p,View v,int row,int requested,boolean deposit){if(v.busy||v.pending>=0||requested<1||!unchanged(p,v))return false;int[] before=read(p);if(before==null)return false;int[] next=before.clone();List<Item> in=new ArrayList<Item>(),out=new ArrayList<Item>();
        for(int i=0;i<7;i++){if(row>=0&&row!=i)continue;int id=item(before,i),q;if(deposit){if(i==1&&before[i]!=0)continue;if(i==1&&p.getInventory().containsItem(28084,1))id=28084;int held=p.getInventory().getAmountOf(id);q=Math.min(Math.min(requested,held),LIMITS[i]-amount(before,i));if(q<1||!Native950QuestExchange.ordinaryHeld(p,id,q))continue;in.add(new Item(id,q));next[i]=i==1&&id==28084?2:before[i]+q;
            }else{q=Math.min(requested,amount(before,i));if(q<1)continue;List<Item> proposed=new ArrayList<Item>(out);while(q>0){proposed.clear();proposed.addAll(out);proposed.add(new Item(id,q));if(Native950Skilling.containers(p).canReceiveItems(proposed.toArray(new Item[0])))break;q--;}if(q<1)continue;out.add(new Item(id,q));next[i]=i==1?0:before[i]-q;}}
        if(in.isEmpty()&&out.isEmpty())return false;final byte[] raw=encode(next);final Native950FeatureState fs=Native950FeatureState.stored(p);try{fs.with(TAG,raw);}catch(IllegalArgumentException full){return false;}v.busy=true;try{boolean changed=Native950QuestExchange.exchange(p,in.toArray(new Item[0]),out.toArray(new Item[0]),()->0,()->unchanged(p,v)&&Native950FeatureState.stored(p)==fs,()->Native950FeatureState.put(p,TAG,raw));if(current(p,v))refresh(p,v);return changed;}finally{v.busy=false;}
    }
    static void request(Player p,View v,int row){if(v.pending>=0||!unchanged(p,v))return;Native950QuantityInput.verify();v.pending=row;v.timeout=300;send(p,Native950Packets.openSub(1477,750,1418,true));send(p,Native950Packets.openSub(1418,2,1469,true));send(p,Native950Packets.hideInterface(1477,748,false));send(p,Native950Packets.runClientScript(17396,"How many would you like to remove?"));}
    public static boolean cancel(Player p){View v=view(p);if(v==null||v.pending<0)return false;v.pending=-1;v.timeout=0;send(p,Native950Packets.closeSub(1477,750));send(p,Native950Packets.hideInterface(1477,748,true));return true;}
    public static boolean count(Player p,long n){View v=view(p);if(v==null||v.pending<0)return false;int row=v.pending;cancel(p);if(n>0&&n<=Integer.MAX_VALUE&&unchanged(p,v))transfer(p,v,row,(int)n,false);return true;}
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){if(a.interfaceId()!=FACE)return false;View v=view(p);if(!current(p,v)){close(p);return true;}if(a.slot()!=-1||v.busy)return true;int c=a.componentId(),op=a.option();if(c==16&&op==1&&a.itemId()==-1){close(p);return true;}int row=-1;for(int i=0;i<7;i++)if(BUTTONS[i]==c)row=i;int[] stock=read(p);if(stock==null)return true;
        // The scripted tool/item model is on the sibling art component; the button itself carries no item id.
        if(a.itemId()!=-1||op<1||op>(row>=2?4:1)||row<0&&c!=7&&c!=37)return true;
        if(!p.getControlerManager().processButtonClick(FACE,c,-1,-1,Native950ActionRouter.packetIdFor(op))||!current(p,v))return true;if(!unchanged(p,v)){cancel(p);refresh(p,v);return true;}if(v.pending>=0)return true;
        if(c==7)transfer(p,v,-1,Integer.MAX_VALUE,true);else if(c==37)transfer(p,v,-1,Integer.MAX_VALUE,false);else if(op==4)request(p,v,row);else transfer(p,v,row,op==1?1:op==2?5:Integer.MAX_VALUE,false);return true;
    }
    /** The 2013 storage change locks the backpack while this original screen is open. */
    public static boolean blocks(Player p,Native950Actions.Action a){View v=view(p);if(!current(p,v))return false;if(a instanceof Native950Actions.InterfaceAction){Native950Actions.InterfaceAction b=(Native950Actions.InterfaceAction)a;return b.interfaceId()==1473&&b.componentId()==5||b.interfaceId()==1474&&b.componentId()==8;}
        return a instanceof Native950Actions.ItemOnItemAction||a instanceof Native950Actions.ItemOnObjectAction||a instanceof Native950Actions.ItemOnNpcAction||a instanceof Native950Actions.ItemOnGroundItemAction||a instanceof Native950Actions.ItemOnPlayerAction||a instanceof Native950Actions.DragAction;
    }
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.busy)return;if(v.pending>=0&&--v.timeout<=0)cancel(p);if(!unchanged(p,v)){cancel(p);refresh(p,v);}else if(v.settle>0&&--v.settle==0)refresh(p,v);}
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(cancel(p))return true;if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    public static void close(Player p){View v=view(p);if(v==null)return;cancel(p);p.getTemporaryAttributtes().remove(KEY);Native950InventionScreens.closeCentral(p,FACE);if(v.channel==p.getRealChannel())lockBackpack(p,false);}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    public static void verify(){Native950QuestPinFile.verify("/native950/hunter-yaktwee-ui-950.properties");if(Native950ShopPrices.buy(19805)!=2000||Native950ShopPrices.buy(19808)!=2000)throw new IllegalStateException("Yaktwee price drift");}
}
