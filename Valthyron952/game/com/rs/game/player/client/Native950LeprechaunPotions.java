package com.rs.game.player.client;

import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Arrays;

/** Herblore Habitat's actual Potion Store763, separate bounded custody from ordinary farming tools. */
public final class Native950LeprechaunPotions {
    public static final int TAG=211,FACE=763,NPC_ID=3121;
    static final int[] ITEMS={20024,20012,20028,20032,20040,20036,19979,19980,19977,19981,19983,19982};
    static final int[] NOTES={27021,27009,27025,27029,27037,27033,-1,-1,-1,-1,-1,-1};
    static final int[] BITS={16128,16129,16130,16132,16133,16131,16134,16135,16136,16137,16138,16139};
    private static final Object KEY=new Object();
    private Native950LeprechaunPotions(){}
    static int[] decode(byte[] raw){int[] a=new int[12];if(raw==null)return a;if(raw.length!=13||raw[0]!=1)return null;for(int i=0;i<12;i++){a[i]=raw[i+1]&255;if(a[i]>30)return null;}return a;}
    static byte[] encode(int[] a){if(a==null||a.length!=12)throw new IllegalArgumentException("Invalid potion store");byte[] b=new byte[13];b[0]=1;boolean empty=true;for(int i=0;i<12;i++){if(a[i]<0||a[i]>30)throw new IllegalArgumentException("Invalid potion count");b[i+1]=(byte)a[i];empty&=a[i]==0;}return empty?null:b;}
    static int[] stock(Player p){return decode(Native950FeatureState.stored(p).get(TAG));}
    static boolean ready(Player p,NPC n){return n!=null&&n.getId()==NPC_ID&&Native950Leprechaun.ready(p,n);}
    static int row(int id){for(int i=0;i<12;i++)if(id==ITEMS[i]||id==NOTES[i]&&id>=0)return i;return -1;}
    public static void choose(Player p,NPC n,boolean talk){if(!ready(p,n))return;verify();p.getDialogueManager().startDialogue(new Dialogue(){
        final WorldTile at=new WorldTile(p);final Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel();
        boolean live(){return player.getDialogueManager().getDialogue()==this&&ready(player,n)&&at.matches(player)&&controller==player.getControlerManager().getControler()&&channel==player.getRealChannel();}
        public void start(){if(live())sendOptionsDialogue(talk?"What would you like to store?":"What would you like to exchange?","Farming tools.","Vine potions.","Cancel");else end();}
        public void run(int face,int c){if(!live()){end();return;}if(face!=1188||c!=8&&c!=13&&c!=18)return;end();if(c==8)Native950LeprechaunUi.open(player,n);else if(c==13)open(player,n);}
        public void finish(){}
    });}
    static final class View {
        final NPC npc;final Channel channel;final Object controller,central;final WorldTile at;final long opened=System.nanoTime();
        byte[] saved;Native950Containers.Snapshot inventory;Item[] identities;int pending=-1,timeout,settle=3;boolean deposit,noted,busy;
        View(Player p,NPC n){npc=n;channel=p.getRealChannel();controller=p.getControlerManager().getControler();central=Native950InventionScreens.central(p);at=new WorldTile(p);}
    }
    static View view(Player p){Object o=p==null?null:p.getTemporaryAttributtes().get(KEY);return o instanceof View?(View)o:null;}
    static boolean current(Player p,View v){return v!=null&&view(p)==v&&v.channel==p.getRealChannel()&&v.controller==p.getControlerManager().getControler()&&v.at.matches(p)&&ready(p,v.npc)&&v.central==Native950InventionScreens.central(p)&&Native950InventionScreens.isOpen(p,FACE);}
    static boolean unchanged(Player p,View v){if(!current(p,v)||!Arrays.equals(v.saved,Native950FeatureState.stored(p).get(TAG))||!v.inventory.same(Native950Skilling.containers(p).inventorySnapshot()))return false;for(int i=0;i<28;i++)if(v.identities[i]!=p.getInventory().getItem(i))return false;return true;}
    public static void open(Player p,NPC n){if(!ready(p,n)||stock(p)==null){if(p!=null)p.sendMessage("Your saved potion store is unavailable.");return;}verify();Native950LeprechaunUi.close(p);p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);Native950InventionScreens.openCentral(p,FACE,600,360);View v=new View(p,n);p.getTemporaryAttributtes().put(KEY,v);
        for(int c:new int[]{9,12,15,18,73})events(p,c,IComponentDefinitions.getInterface(FACE)[c].activeProperties.settings);
        for(int i=0;i<12;i++)for(int c:new int[]{21+i*2,45+i*2})events(p,c,IComponentDefinitions.getInterface(FACE)[c].activeProperties.settings|(4<<18));refresh(p,v);
    }
    static void refresh(Player p,View v){int[] counts=stock(p);if(counts==null){close(p);return;}v.saved=Native950FeatureState.stored(p).get(TAG);v.inventory=Native950Skilling.containers(p).inventorySnapshot();v.identities=p.getInventory().items.getItems().clone();
        for(int i=0;i<12;i++){Native950ArchaeologyUi.varbit(p,BITS[i],i==11?counts[i]&7:counts[i]);send(p,Native950Packets.runClientScript(5391,FACE<<16|45+i*2,FACE<<16|44+i*2,ITEMS[i],0));send(p,Native950Packets.runClientScript(5483,FACE<<16|21+i*2,FACE<<16|20+i*2,ITEMS[i],0));}Native950ArchaeologyUi.varbit(p,16140,counts[11]>>>3);
    }
    static boolean transfer(Player p,View v,int row,int requested,boolean deposit,boolean noted){if(v.busy||row<0||row>=12||requested<1||!unchanged(p,v))return false;int[] old=stock(p);if(old==null)return false;v.busy=true;try{
        int[] next=old.clone();Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(p,()->unchanged(p,v));int amount;
        if(deposit){int left=Math.min(requested,30-next[row]);amount=0;for(int slot=0;slot<28&&left>0;slot++){Item item=tx.next[slot];if(item==null||row(item.getId())!=row||!Native950Leprechaun.ordinary(item))continue;int n=Math.min(left,item.getAmount());if(!tx.remove(slot,n))return false;left-=n;amount+=n;}if(amount==0)return false;next[row]+=amount;}
        else{int id=noted?NOTES[row]:ITEMS[row];if(id<0)return false;amount=Math.min(requested,next[row]);Native950ItemCatalog.Entry kind=Native950Skilling.itemType(p,id);if(kind==null)return false;if(!kind.stackable){int free=0;for(Item item:tx.next)if(item==null)free++;amount=Math.min(amount,free);}if(amount<1||!tx.add(id,amount))return false;next[row]-=amount;}
        boolean done=tx.commit(TAG,encode(next),true);if(current(p,v))refresh(p,v);return done;
    }finally{v.busy=false;}}
    static void request(Player p,View v,int row,boolean deposit,boolean noted){if(v.pending>=0||!unchanged(p,v))return;Native950QuantityInput.verify();v.pending=row;v.deposit=deposit;v.noted=noted;v.timeout=300;send(p,Native950Packets.openSub(1477,750,1418,true));send(p,Native950Packets.openSub(1418,2,1469,true));send(p,Native950Packets.hideInterface(1477,748,false));send(p,Native950Packets.runClientScript(17396,deposit?"How many would you like to store?":"How many would you like to remove?"));}
    static boolean cancel(Player p){View v=view(p);if(v==null||v.pending<0)return false;v.pending=-1;v.timeout=0;send(p,Native950Packets.closeSub(1477,750));send(p,Native950Packets.hideInterface(1477,748,true));return true;}
    static boolean count(Player p,long count){View v=view(p);if(v==null||v.pending<0)return false;int row=v.pending;boolean deposit=v.deposit,noted=v.noted;cancel(p);if(count>0&&count<=Integer.MAX_VALUE&&unchanged(p,v))transfer(p,v,row,(int)count,deposit,noted);return true;}
    static boolean controller(Player p,int component,int item){return p.getControlerManager().processButtonClick(FACE,component,-1,item,PacketRepository.ACTION_BUTTON1_PACKET);}
    static boolean handle(Player p,Native950Actions.InterfaceAction a){if(a.interfaceId()!=FACE)return false;View v=view(p);if(!current(p,v)){close(p);return true;}if(v.busy||a.slot()!=-1)return true;int c=a.componentId(),op=a.option();if(c==73&&op==1&&a.itemId()==-1){close(p);return true;}
        boolean deposit=c>=21&&c<=43&&(c&1)==1;int row=deposit?(c-21)/2:c>=45&&c<=67&&(c&1)==1?(c-45)/2:-1;if(row<0||a.itemId()!=ITEMS[row]||op<1||op>10)return true;
        if(!controller(p,c,a.itemId())||!current(p,v))return true;if(!unchanged(p,v)){cancel(p);refresh(p,v);return true;}String[] options=IComponentDefinitions.getInterface(FACE)[c].ops;if(op>options.length||options[op-1]==null||options[op-1].isEmpty())return true;
        if(op==10){p.sendMessage(Native950Production.name(ITEMS[row])+": "+stock(p)[row]+" stored.");return true;}if(v.pending>=0)return true;if(op==4||op==5){if(op==4||!deposit&&NOTES[row]>=0)request(p,v,row,deposit,op==5);return true;}int amount=op==1?1:op==2?5:op==3?Integer.MAX_VALUE:0;if(amount>0)transfer(p,v,row,amount,deposit,false);return true;
    }
    static boolean drag(Player p,Native950Actions.DragAction a){if(a.sourceInterfaceId()!=FACE&&a.targetInterfaceId()!=FACE)return false;View v=view(p);if(!current(p,v)||v.busy||v.pending>=0||a.sourceInterfaceId()!=FACE||a.targetInterfaceId()!=FACE||a.sourceSlot()!=-1||a.targetSlot()!=-1||a.targetItemId()!=-1)return true;int c=a.sourceComponentId();boolean deposit=c>=21&&c<=43&&(c&1)==1;int row=deposit?(c-21)/2:c>=45&&c<=67&&(c&1)==1?(c-45)/2:-1;if(row<0||a.sourceItemId()!=ITEMS[row])return true;int target=deposit?(row<6?15:18):(row<6?9:12);if(a.targetComponentId()!=target||!controller(p,c,a.sourceItemId())||!current(p,v))return true;if(!unchanged(p,v)){refresh(p,v);return true;}transfer(p,v,row,1,deposit,false);return true;}
    static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.busy)return;if(v.pending>=0&&--v.timeout<=0)cancel(p);if(!unchanged(p,v)){cancel(p);refresh(p,v);}else if(v.settle>0&&--v.settle==0)refresh(p,v);}
    static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(cancel(p))return true;if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    static void close(Player p){View v=view(p);if(v==null)return;cancel(p);p.getTemporaryAttributtes().remove(KEY);if(v.central==Native950InventionScreens.central(p))Native950InventionScreens.closeCentral(p,FACE);}
    static void events(Player p,int c,int mask){send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,mask));}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    static void verify(){Native950Leprechaun.verifyCacheBindings();Native950QuestPinFile.verify("/native950/farming-potion-store-950.properties");}
}
