package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.*;

/** Wiki Transcript:Portable sawmill (36004004): native quantity, then Ok/Wait a minute price confirmation. */
public final class Native950ConstructionPortableSawmillUi {
    private static final Object KEY=new Object();
    private Native950ConstructionPortableSawmillUi(){}
    static final class View {
        final Player player;final WorldObject mill;final WorldTile origin;final Channel channel;final Object controller;
        final Item[] items,copies;final long pouch,expires;final int[] row;boolean input;Native950PofDialogue dialogue;
        View(Player p,WorldObject mill,int[] row){player=p;this.mill=mill;this.row=row;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();pouch=p.getMoneyPouchValue();expires=Native950Abilities.clock(p)+300;
            items=p.getInventory().items.getItems().clone();copies=new Item[items.length];for(int i=0;i<items.length;i++)copies[i]=Native950ItemState.copy(items[i]);}
        boolean current(){Player p=player;if(!Native950ConstructionPortableSawmill.available(p,mill)||p.hasWalkSteps()||!origin.matches(p)||p.getRealChannel()!=channel||!channel.isActive()
                ||p.getControlerManager().getControler()!=controller||p.getMoneyPouchValue()!=pouch||Native950Abilities.clock(p)>=expires)return false;
            for(int i=0;i<items.length;i++)if(p.getInventory().getItem(i)!=items[i]||items[i]!=null&&!Native950ItemState.supported(items[i])||!Native950ItemState.same(items[i],copies[i]))return false;return true;}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean pending(Player p){View v=view(p);return v!=null&&v.input;}
    public static void open(Player p,WorldObject mill){
        if(!Native950ConstructionPortableSawmill.available(p,mill)||!Native950InventionScreens.live(p)||p.hasWalkSteps())return;
        Native950QuestPinFile.verify("/native950/construction-portable-ui-950.properties");for(Item item:p.getInventory().items.getItems())if(item!=null&&!Native950ItemState.supported(item))return;cancel(p);List<int[]> rows=new ArrayList<>();
        for(int[] row:Native950PlankSeller.conversions()){int[] cheap=Native950ConstructionPortableSawmill.conversion(row[0]);if(cheap!=null&&Native950ConstructionAssets.item(row[0])&&Native950ConstructionAssets.item(row[1])&&Native950QuestExchange.ordinaryHeld(p,row[0],1))rows.add(cheap);}
        if(rows.isEmpty()){p.sendMessage("You have no appropriate materials to process.");return;}
        if(rows.size()==1){quantity(new View(p,mill,rows.get(0)));return;}
        // The published transcript does not specify mixed-log priority; retain an explicit choice before its exact flow.
        List<String> labels=new ArrayList<>();List<Runnable> actions=new ArrayList<>();
        for(int[] row:rows){View a=new View(p,mill,row);labels.add(Native950Production.name(row[1]));actions.add(()->{if(a.current())quantity(a);});}
        Native950PofDialogue.open(p,Native950PofDialogue.options("Which planks would you like?",labels,actions));
    }
    static void quantity(View v){if(!v.current())return;Player p=v.player;Native950QuantityInput.verify();p.getTemporaryAttributtes().put(KEY,v);v.input=true;
        Channel c=v.channel;c.write(Native950Packets.openSub(1477,750,1418,true));c.write(Native950Packets.openSub(1418,2,1469,true));
        c.write(Native950Packets.hideInterface(1477,748,false));c.write(Native950Packets.runClientScript(17396,"Enter amount:"));}
    static void hideInput(View v){if(!v.input)return;v.input=false;if(v.channel.isActive())for(Native950Packets.Packet p:new Native950QuantityInput().cancelPackets())v.channel.write(p);}
    public static boolean count(Player p,long requested){View v=view(p);if(v==null||!v.input)return false;hideInput(v);
        if(!v.current()||requested<=0){cancel(p);return true;}int amount=(int)Math.min(requested,p.getInventory().items.getNumberOf(v.row[0]));
        if(amount<1){cancel(p);return true;}
        Native950PofDialogue.open(p,Native950PofDialogue.choose("This will cost "+v.row[2]+" coins per plank.","Ok.",(Runnable)()->commit(v,amount),"Wait a minute!",(Runnable)()->cancel(p)));
        v.dialogue=Native950PofDialogue.current(p);return true;}
    static boolean commit(View v,int wanted){Player p=v.player;if(view(p)!=v||!v.current()||wanted<1)return false;
        // Retire this quote before any policy callback; recursive or replayed confirmations cannot spend it again.
        p.getTemporaryAttributtes().remove(KEY);Object dialogue=p.getDialogueManager().getDialogue();long cash=p.getInventory().items.getNumberOf(995);long available=v.pouch+cash;
        if(v.pouch<0||!Native950QuestExchange.ordinaryHeld(p,995,(int)cash))return false;
        int amount=(int)Math.min(wanted,available/v.row[2]);if(amount<1){p.sendMessage("You do not have enough coins.");return false;}
        long price=(long)amount*v.row[2],pouchDebit=Math.min(v.pouch,price);int backpackDebit=(int)(price-pouchDebit);
        if(pouchDebit>0&&(!p.getControlerManager().processMoneyPouch()||!v.current()||view(p)!=null||p.getDialogueManager().getDialogue()!=dialogue))return false;
        Item[] consumed=backpackDebit==0?new Item[]{new Item(v.row[0],amount)}:new Item[]{new Item(v.row[0],amount),new Item(995,backpackDebit)};
        boolean ok=Native950QuestExchange.exchange(p,consumed,new Item[]{new Item(v.row[1],amount)},()->v.pouch,()->v.current()&&view(p)==null&&p.getDialogueManager().getDialogue()==dialogue,()->p.setMoneyPouchValue(v.pouch-pouchDebit));
        if(ok){if(pouchDebit>0)p.sendMessage(pouchDebit+" coins have been removed from your money pouch.");if(backpackDebit>0)p.sendMessage(backpackDebit+" coins have been removed from your backpack.");}
        return ok;}
    public static boolean cancel(Player p){View v=view(p);if(v==null)return false;p.getTemporaryAttributtes().remove(KEY);hideInput(v);
        if(v.dialogue!=null&&p.getDialogueManager().getDialogue()==v.dialogue)p.getDialogueManager().finishDialogue();return true;}
    public static void tick(Player p){View v=view(p);if(v!=null&&(!v.current()||!v.input&&p.getDialogueManager().getDialogue()!=v.dialogue))cancel(p);}
}
