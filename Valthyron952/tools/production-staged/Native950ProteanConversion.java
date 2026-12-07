package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Protean conversion: same-family 3:2 exchanges, with exact selected-item custody. */
public final class Native950ProteanConversion {
    static final int[][] ITEMS={{31350,30037,32337,33740,34528,37363,39401,53120,53129,53128},
        {56652,56718,56677,56644,56649,56663,56729,56691,56678,56699}};
    private static final Object PENDING=new Object(),BUSY=new Object();
    private Native950ProteanConversion() { }
    static int family(int id){for(int i=0;i<ITEMS.length;i++)for(int item:ITEMS[i])if(item==id)return i;return -1;}
    public static boolean handles(int id,String option){return family(id)>=0&&"Convert".equalsIgnoreCase(option);}
    public static void verify(){
        Native950QuestPinFile.verify("/native950/protean-conversion-950.properties");
        for(int group=0;group<2;group++)for(int i=0;i<ITEMS[group].length;i++){
            int id=ITEMS[group][i];
            if(RS3ClientScriptMap.getMap(group==0?16719:17429).getIntValue(i+1)!=id
                    ||!"Convert".equals(ItemDefinitions.getItemDefinitions(id).inventoryOptions[3]))
                throw new IllegalStateException("Changed protean conversion item "+id);
        }
    }
    static final class Anchor {
        final Player player;final Item item,copy;final int slot,id;
        final WorldTile tile;final Object controller;final Channel channel;final long expires;
        Anchor(Player p,int slot){player=p;this.slot=slot;item=p.getInventory().getItem(slot);copy=Native950ItemState.copy(item);id=item.getId();
            tile=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();expires=Native950Abilities.clock(p)+300;}
        boolean current(){Player p=player;return Native950ProteanBoosts.live(p)&&Native950Abilities.clock(p)<expires
            &&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&tile.matches(p)
            &&p.getInventory().getItem(slot)==item&&Native950ItemState.same(item,copy);}
    }
    static final class Pending {
        final Anchor anchor;final int target;final Native950ProductionMenu menu;
        Pending(Anchor anchor,int target,Native950ProductionMenu menu){this.anchor=anchor;this.target=target;this.menu=menu;}
    }
    static boolean pending(Player p){return p.getTemporaryAttributtes().get(PENDING) instanceof Pending;}
    public static void open(Player p,int slot,Native950ProductionMenu menu){
        if(!Native950ProteanBoosts.live(p)||slot<0||slot>=28||menu==null)return;
        Item item=p.getInventory().getItem(slot);if(item==null||family(item.getId())<0)return;verify();
        if(!Native950ItemState.supported(item)||!Native950ItemState.capture(item).isEmpty())return;
        if(item.getAmount()<3){p.sendMessage("You need at least 3 protean items to convert.");return;}
        cancel(p);Anchor anchor=new Anchor(p,slot);List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
        for(int target:ITEMS[family(item.getId())])if(target!=item.getId())choices.add(new Native950ProductionMenu.Choice(
            Native950Production.name(target),()->quantity(anchor,target,menu)));
        menu.openChoices("Convert "+Native950Production.name(item.getId()).toLowerCase(java.util.Locale.ROOT),choices);
    }
    static void quantity(Anchor anchor,int target,Native950ProductionMenu menu){
        if(!anchor.current()||target==anchor.id||family(target)!=family(anchor.id))return;
        Player p=anchor.player;cancel(p);Native950QuantityInput.verify();p.getTemporaryAttributtes().put(PENDING,new Pending(anchor,target,menu));
        Channel c=p.getRealChannel();c.write(Native950Packets.openSub(1477,750,1418,true));c.write(Native950Packets.openSub(1418,2,1469,true));
        c.write(Native950Packets.hideInterface(1477,748,false));
        c.write(Native950Packets.runClientScript(17396,"How many "+Native950Production.name(anchor.id).toLowerCase(java.util.Locale.ROOT)+" would you like to convert? (3 gives 2)"));
    }
    public static boolean count(Player p,long requested){
        Object value=p.getTemporaryAttributtes().get(PENDING);if(!(value instanceof Pending))return false;
        Pending pending=(Pending)value;cancel(p);Anchor anchor=pending.anchor;
        if(!anchor.current()||requested<=0||requested>Integer.MAX_VALUE)return true;
        int consumed=(int)Math.min(requested,anchor.copy.getAmount());consumed-=consumed%3;
        if(consumed<3){p.sendMessage("You need to convert at least 3 protean items.");return true;}
        final int amount=consumed,received=consumed/3*2;
        pending.menu.openChoices("Convert "+amount+" "+Native950Production.name(anchor.id).toLowerCase(java.util.Locale.ROOT)
            +" into "+received+" "+Native950Production.name(pending.target).toLowerCase(java.util.Locale.ROOT)+"?",
            Arrays.asList(new Native950ProductionMenu.Choice("Convert",()->convert(anchor,pending.target,amount)),
                new Native950ProductionMenu.Choice("Keep my items",()->{})));
        return true;
    }
    static boolean convert(Anchor anchor,int target,int amount){
        Player p=anchor.player;if(!anchor.current()||amount<3||amount%3!=0||amount>anchor.copy.getAmount()
            ||target==anchor.id||family(target)!=family(anchor.id)||p.getTemporaryAttributtes().containsKey(BUSY))return false;
        int received=amount/3*2;Item output=new Item(target,received);
        Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(
            new int[]{anchor.slot},new int[]{anchor.id},new int[]{amount},new Item[]{output});
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            if(!p.getControlerManager().canDeleteInventoryItem(anchor.id,amount)
                    ||!p.getControlerManager().canAddInventoryItem(target,received)||!anchor.current())return false;
            Native950Containers.Result result=change.commit();
            if(result.moved==0){p.sendMessage(result.reason==null?"You do not have enough backpack space for that conversion.":result.reason);return false;}
            p.sendMessage("You convert "+amount+" "+Native950Production.name(anchor.id).toLowerCase(java.util.Locale.ROOT)
                +" into "+received+" "+Native950Production.name(target).toLowerCase(java.util.Locale.ROOT)+".");return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    public static boolean cancel(Player p){
        Object value=p.getTemporaryAttributtes().remove(PENDING);if(!(value instanceof Pending))return false;
        Channel c=((Pending)value).anchor.channel;if(c.isActive())for(Native950Packets.Packet packet:new Native950QuantityInput().cancelPackets())c.write(packet);
        return true;
    }
    public static void tick(Player p){Object value=p.getTemporaryAttributtes().get(PENDING);if(value instanceof Pending&&!((Pending)value).anchor.current())cancel(p);}
}
