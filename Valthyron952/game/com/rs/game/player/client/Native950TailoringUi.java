package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import java.util.*;

/** Actual Tailoring root8466 and adornment8474, backed by the existing per-item draft process. */
public final class Native950TailoringUi {
    private Native950TailoringUi() { }
    private static final class Anchor {
        final Player player; final WorldObject station; final WorldTile origin;
        final Object controller; final io.netty.channel.Channel channel; final boolean adornment;
        Anchor(Player player,WorldObject station,boolean adornment){
            this.player=player;this.station=station;this.adornment=adornment;origin=new WorldTile(player);
            controller=player.getControlerManager().getControler();channel=player.getRealChannel();
        }
        boolean current(){
            return Native950ProteanBoosts.live(player)&&player.getRealChannel()==channel
                &&player.getControlerManager().getControler()==controller&&origin.matches(player)
                &&World.getObjectWithType(station,station.getType())==station&&Native950Tailoring.inReach(player,station)
                &&(adornment?"display":"pattern").equals(Native950Tailoring.station(station));
        }
    }
    static List<Native950ProductionMenu.Choice> choices(Player p,WorldObject object,boolean adornment){
        if(p==null||object==null)return Collections.emptyList();
        Anchor anchor=new Anchor(p,object,adornment);if(!anchor.current())return Collections.emptyList();
        List<Native950ProductionMenu.Choice> result=new ArrayList<>();
        for(Native950Tailoring.Product product:Native950Tailoring.products().values())if(product.adornment==adornment)
            result.add(Native950ProductionMenu.Choice.nativeProduct(product.name()+" (level "+product.level+")",product.id,
                ()->anchor.current()?maximum(p,product):0,
                ()->anchor.current()?Native950Tailoring.designRefusal(p,product):"The tailoring station has changed.",
                n->{if(anchor.current())start(p,object,product,n);}));
        return result;
    }
    static boolean open(Player p,WorldObject object,boolean adornment,Native950ProductionMenu menu){
        if(menu==null)return false;List<Native950ProductionMenu.Choice> choices=choices(p,object,adornment);
        if(choices.isEmpty())return false;
        menu.openChoices(adornment?"Adorn a set":"Design a pattern",choices);
        // Wiki Pattern table patch23June2025: prefer the highest craftable magic-armour tier.
        if(!adornment)for(int category:new int[]{8552,8473,8472,8471,8470,8469,8468}){
            Native950ProductionUiCatalog.Category row=Native950ProductionUiCatalog.byId(category);
            if(row==null)continue;
            for(int id:row.displayIds){Native950Tailoring.Product product=Native950Tailoring.products().get(id);
                if(product!=null&&maximum(p,product)>0&&menu.preferNativeProduct(id))return true;
            }
        }
        return menu.isNativeOpen();
    }
    static int maximum(Player p,Native950Tailoring.Product product){
        if(Native950Tailoring.designRefusal(p,product)!=null)return 0;
        int count=28;for(Item input:product.inputs)count=Math.min(count,p.getInventory().getAmountOf(input.getId())/input.getAmount());
        Native950Containers containers=Native950Skilling.containers(p);
        if(containers==null||!containers.canExchangeItems(product.inputs,new Item[]{new Item(stage(product),1)}))return 0;
        return count;
    }
    private static int stage(Native950Tailoring.Product product){return product.adornment?product.unfinished:product.draft;}
    static boolean start(Player p,WorldObject object,Native950Tailoring.Product product,int quantity){
        if(p==null||object==null||product==null||quantity<1||quantity>10000)return false;
        Anchor anchor=new Anchor(p,object,product.adornment);if(!anchor.current())return false;
        String refusal=Native950Tailoring.designRefusal(p,product);
        if(refusal!=null){p.sendMessage(refusal);return false;}
        return p.getActionManager().setAction(new Design(anchor,product,Math.min(quantity,28)));
    }
    private static final class Design extends Action {
        final Anchor anchor;final Native950Tailoring.Product product;int left;boolean committing;
        Design(Anchor anchor,Native950Tailoring.Product product,int count){this.anchor=anchor;this.product=product;left=count;}
        @Override public boolean start(Player p){if(!process(p))return false;setActionDelay(p,1);return true;}
        @Override public boolean process(Player p){return left>0&&anchor.current()&&Native950Tailoring.designRefusal(p,product)==null;}
        @Override public int processWithDelay(Player p){
            if(committing)return 0;if(!process(p))return abort(p);committing=true;
            try {
                Native950Containers containers=Native950Skilling.containers(p);if(containers==null)return abort(p);
                List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
                for(Item input:product.inputs){int needed=input.getAmount();
                    for(int slot=0;slot<28&&needed>0;slot++){
                        Item held=p.getInventory().getItem(slot);if(held==null||held.getId()!=input.getId())continue;
                        if(held.getCharges()!=0||held.getAttributes()!=null||held.getInventionData()!=null||held.getChargesData()!=null)return abort(p);
                        int take=Math.min(needed,held.getAmount());slots.add(slot);ids.add(held.getId());amounts.add(take);needed-=take;
                    }
                    if(needed>0)return abort(p);
                }
                Item draft=new Item(stage(product),1);draft.setCharges(Native950Tailoring.pack(product.id,0,0));draft.generateUUID();
                Native950Containers.EquipmentChange plan=containers.prepareItemExchange(ints(slots),ints(ids),ints(amounts),new Item[]{draft});
                if(plan.result.moved<1)return abort(p);
                for(Item input:product.inputs)if(!p.getControlerManager().canDeleteInventoryItem(input.getId(),input.getAmount()))return abort(p);
                if(!p.getControlerManager().canAddInventoryItem(draft.getId(),1))return abort(p);
                if(!process(p)||p.getActionManager().getAction()!=this||plan.commit().moved<1)return abort(p);
                p.sendMessage(product.adornment?"You prepare the set for adornment: "+product.name()+".":"You design a pattern for "+product.name().toLowerCase()+".");
                left--;return left>0?0:-1;
            }finally{committing=false;}
        }
        private int abort(Player p){return p.getActionManager().getAction()==this?-1:0;}
        @Override public void stop(Player p){setActionDelay(p,1);}
    }
    private static int[] ints(List<Integer> rows){int[] result=new int[rows.size()];for(int i=0;i<result.length;i++)result[i]=rows.get(i);return result;}
}
