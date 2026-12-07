package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.*;

/** Three ordinary five-tick armour preparation steps, using their existing native Make-X cards. */
public final class Native950RunecraftingArmour {
    static final class Row {
        final int source,product,requirement;final Item[] inputs;
        Row(int source,int product,int requirement,Item...inputs){this.source=source;this.product=product;this.requirement=requirement;this.inputs=inputs;}
    }
    static final Row[] ROWS={new Row(59212,59084,323,new Item(59212,1),new Item(50345,1),new Item(30566,5)),
        new Row(59087,59088,323,new Item(59087,1)),new Row(60541,60542,324,new Item(60541,1))};
    private static Object verified;private static final Object OPENING=new Object();
    private Native950RunecraftingArmour(){ }
    static Row row(int source){for(Row r:ROWS)if(r.source==source)return r;return null;}
    public static boolean handles(int id,String option){return row(id)!=null&&"Craft".equalsIgnoreCase(option);}
    public static synchronized void verify(){
        if(verified!=null&&verified==Cache.STORE)return;Native950QuestPinFile.verify("/native950/runecrafting-armour-950.properties");
        for(Row r:ROWS){ItemDefinitions source=ItemDefinitions.getItemDefinitions(r.source),out=ItemDefinitions.getItemDefinitions(r.product);
            if(!"Craft".equals(source.inventoryOptions[0])||source.isStackable()||out.isStackable()||out.getCSOpcode(2640,0)!=12
                    ||out.getCSOpcode(2645,0)!=90||out.getCSOpcode(2641,0)!=62||out.getCSOpcode(2646,0)!=r.requirement
                    ||out.getCSOpcode(5446,0)!=5||out.getCSOpcode(2697,0)!=100||Native950ProductionUiCatalog.forProduct(r.product).isEmpty())throw new IllegalStateException("Changed armour Runecrafting row "+r.product);
            for(int n=0;n<10;n++)if(out.getCSOpcode(2655+n,0)!=(n<r.inputs.length?r.inputs[n].getId():0)
                    ||out.getCSOpcode(2665+n,0)!=(n<r.inputs.length?r.inputs[n].getAmount():0)||out.getCSOpcode(2675+n,0)!=0)throw new IllegalStateException("Changed armour Runecrafting ingredient "+r.product);
        }verified=Cache.STORE;
    }
    private static final class Selected {
        final Native950RunecraftingBow.Claim claim;final Row row;final int slot;
        Selected(Player p,int slot,Row row){claim=new Native950RunecraftingBow.Claim(p);this.slot=slot;this.row=row;}
        String refusal(){Player p=claim.player;if(!claim.current()||slot<0||slot>=28)return "The selected materials or interaction have changed.";
            Item source=p.getInventory().getItem(slot);if(source==null||source.getId()!=row.source||source.getAmount()!=1||!Native950QuestExchange.ordinary(source))return "The selected armour material has changed.";
            String gate=Native950CraftingMasterwork.refusal(p,row.requirement);if(gate!=null)return gate;
            if(p.getSkills().getLevel(Skills.RUNECRAFTING)<90)return "You need level 90 Runecrafting to prepare this material.";
            for(Item required:row.inputs){if(!Native950QuestExchange.ordinaryHeld(p,required.getId(),required.getAmount()))return "You do not have the required materials.";
                for(Item item:p.getInventory().items.getItems())if(item!=null&&item.getId()==required.getId()&&!item.getDefinitions().isStackable()&&item.getAmount()!=1)return "A selected material is unavailable.";}
            return Native950Skilling.canExchange(p,row.inputs,new Item[]{new Item(row.product,1)})?null:"Your backpack cannot hold the result.";
        }
        int maximum(){if(refusal()!=null)return 0;int max=60;for(Item item:row.inputs)max=Math.min(max,claim.player.getInventory().getAmountOf(item.getId())/item.getAmount());return max;}
    }
    public static boolean open(Player p,int slot,Runnable cleanup){
        if(p==null||slot<0||slot>=28||p.getTemporaryAttributtes().containsKey(OPENING))return false;Item item=p.getInventory().getItem(slot);Row row=item==null?null:row(item.getId());if(row==null||!Native950QuestExchange.ordinary(item))return false;verify();
        Selected selected=new Selected(p,slot,row);if(!selected.claim.custody())return false;p.getTemporaryAttributtes().put(OPENING,Boolean.TRUE);
        try{if(cleanup!=null)cleanup.run();if(!selected.claim.current()||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||!Native950RunecraftingBow.free(p))return false;
            Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return false;
            menu.openChoices("Masterwork armour",Collections.singletonList(Native950ProductionMenu.Choice.nativeProduct(Native950Production.name(row.product),row.product,selected::maximum,selected::refusal,n->start(selected,n))));
            if(!menu.isNativeOpen()){menu.close();return false;}return true;
        }finally{p.getTemporaryAttributtes().remove(OPENING);}
    }
    private static boolean start(Selected s,int count){Player p=s.claim.player;
        if(count<1||count>s.maximum()||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||!Native950RunecraftingBow.free(p))return false;
        return p.getActionManager().setAction(new Work(s,count));
    }
    private static int[] ints(List<Integer> values){int[] result=new int[values.size()];for(int n=0;n<result.length;n++)result[n]=values.get(n);return result;}
    private static final class Work extends Action {
        Selected selected;int remaining;boolean committing;
        Work(Selected selected,int remaining){this.selected=selected;this.remaining=remaining;}
        public boolean start(Player p){if(!process(p))return false;setActionDelay(p,4);return true;}
        public boolean process(Player p){return p==selected.claim.player&&remaining>0&&selected.refusal()==null;}
        int abort(Player p){return p.getActionManager().getAction()==this?-1:0;}
        public int processWithDelay(Player p){
            if(committing)return 0;if(p.getActionManager().getAction()!=this||!process(p))return abort(p);committing=true;
            try{Row row=selected.row;List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
                for(Item input:row.inputs){int needed=input.getAmount();if(input.getId()==row.source){slots.add(selected.slot);ids.add(row.source);amounts.add(1);needed--;}
                    for(int slot=0;slot<28&&needed>0;slot++){Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=input.getId()||slot==selected.slot)continue;int n=Math.min(needed,item.getAmount());slots.add(slot);ids.add(item.getId());amounts.add(n);needed-=n;}if(needed>0)return abort(p);}
                Native950Containers c=selected.claim.containers;Native950Containers.EquipmentChange change=c.prepareItemExchange(ints(slots),ints(ids),ints(amounts),new Item[]{new Item(row.product,1)});
                if(change==null||change.result.moved<1)return abort(p);Object dialogue=p.getDialogueManager().getDialogue();
                for(int n=0;n<ids.size();n++)if(!p.getControlerManager().canDeleteInventoryItem(ids.get(n),amounts.get(n))||p.getActionManager().getAction()!=this)return abort(p);
                if(!p.getControlerManager().canAddInventoryItem(row.product,1)||p.getActionManager().getAction()!=this||dialogue!=p.getDialogueManager().getDialogue()||!process(p)||change.commit().moved<1)return abort(p);
                Native950RunecraftingMasterwork.xp(p,Skills.RUNECRAFTING,10);String message=ItemDefinitions.getItemDefinitions(row.product).getStringOpcode(8318,"");if(!message.isEmpty())p.sendMessage(message);remaining--;if(remaining<1)return -1;
                int next=Native950QuestExchange.findOrdinary(p,row.source);selected=new Selected(p,next,row);return 4;
            }finally{committing=false;}
        }
        public void stop(Player p){setActionDelay(p,1);}
    }
}
