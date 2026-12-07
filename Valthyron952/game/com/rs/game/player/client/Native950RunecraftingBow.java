package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.ArrayList;
import java.util.List;

/** Ordinary five-tick essence/sapphire creation; output progress belongs to the later Magic operation. */
public final class Native950RunecraftingBow {
    static final int SAPPHIRE=1607;
    static final int[][] ROWS={{58219,58119},{58221,58123}};
    private static Object verified;
    private static final Object OPENING=new Object();
    private Native950RunecraftingBow() { }
    static int[] row(int essence){for(int[] row:ROWS)if(row[0]==essence)return row;return null;}
    static boolean pair(int first,int second){return row(first)!=null&&second==SAPPHIRE||row(second)!=null&&first==SAPPHIRE;}
    public static boolean handlesPair(int first,int second){return pair(first,second);}
    public static boolean handlesItem(int item,int option){return row(item)!=null&&option==1;}
    static synchronized void verify(){
        if(verified!=null&&verified==Cache.STORE)return;
        Native950QuestPinFile.verify("/native950/runecrafting-bow-950.properties");
        for(int[] row:ROWS){ItemDefinitions material=ItemDefinitions.getItemDefinitions(row[0]),product=ItemDefinitions.getItemDefinitions(row[1]);
            if(!"Craft".equals(material.inventoryOptions[0])||material.isStackable()||product.isStackable()
                    ||product.getCSOpcode(2640,0)!=12||product.getCSOpcode(2645,0)!=90||product.getCSOpcode(2697,0)!=100||product.getCSOpcode(5446,0)!=5
                    ||product.getCSOpcode(2641,0)!=62||product.getCSOpcode(2646,0)!=321
                    ||product.getCSOpcode(2655,0)!=row[0]||product.getCSOpcode(2665,0)!=2||product.getCSOpcode(2656,0)!=SAPPHIRE||product.getCSOpcode(2666,0)!=1)
                throw new IllegalStateException("Changed Runecrafting bow component "+row[1]);
        }verified=Cache.STORE;
    }
    static final class Claim {
        final Player player;final WorldTile origin;final Object channel,controller;final Native950Containers containers;
        final Item[] items=new Item[28];final int[] ids=new int[28],amounts=new int[28];final Native950ItemState[] states=new Native950ItemState[28];boolean valid=true;
        Claim(Player p){player=p;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();containers=Native950Skilling.containers(p);
            for(int i=0;i<28;i++){Item item=items[i]=p.getInventory().getItem(i);ids[i]=item==null?-1:item.getId();amounts[i]=item==null?0:item.getAmount();try{states[i]=Native950ItemState.capture(item);}catch(IllegalArgumentException bad){valid=false;}}}
        boolean custody(){Player p=player;if(!valid||p.getRealChannel()==null||!p.getRealChannel().isActive()
                ||channel!=p.getRealChannel()||controller!=p.getControlerManager().getControler()||!origin.matches(p)||containers==null||containers!=Native950Skilling.containers(p)||!containers.ownsInventory(p))return false;
            for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);try{if(item!=items[i]||(item==null?-1:item.getId())!=ids[i]||(item==null?0:item.getAmount())!=amounts[i]||!states[i].equals(Native950ItemState.capture(item)))return false;}catch(IllegalArgumentException bad){return false;}}return true;}
        boolean current(){return Native950Production.Recipe.ready(player)&&!player.isStunned()&&custody();}
    }
    static String refusal(Claim claim,int[] row){Player p=claim.player;
        if(!claim.current())return "Your selected materials or current interaction have changed.";
        if(!Native950FletchingMasterwork.unlocked(p))return Native950FletchingMasterwork.refusal(p);
        if(p.getSkills().getLevel(Skills.RUNECRAFTING)<90)return "You need level 90 Runecrafting to make this.";
        if(!ordinaryMaterials(p,row))return "You need two "+Native950Production.name(row[0])+" and a cut sapphire.";
        return Native950Skilling.canExchange(p,inputs(row),new Item[]{new Item(row[1],1)})?null:"Your backpack cannot hold the result.";
    }
    static Item[] inputs(int[] row){return new Item[]{new Item(row[0],2),new Item(SAPPHIRE,1)};}
    static boolean ordinaryMaterials(Player p,int[] row){
        if(!Native950QuestExchange.ordinaryHeld(p,row[0],2)||!Native950QuestExchange.ordinaryHeld(p,SAPPHIRE,1))return false;
        for(Item item:p.getInventory().items.getItems())if(item!=null&&(item.getId()==row[0]||item.getId()==SAPPHIRE)&&item.getAmount()!=1)return false;
        return true;
    }
    static boolean free(Player p){return p.getInterfaceManager()!=null&&!p.getInterfaceManager().containsInterfaceAtParent(1477,736);}
    static int maximum(Claim claim,int[] row){return refusal(claim,row)==null?Math.min(60,Math.min(claim.player.getInventory().getAmountOf(row[0])/2,claim.player.getInventory().getAmountOf(SAPPHIRE))):0;}
    public static boolean use(Player p,int sourceSlot,int sourceId,int targetSlot,int targetId,Runnable cleanup){
        if(p==null||sourceSlot<0||sourceSlot>=28||targetSlot<0||targetSlot>=28||sourceSlot==targetSlot||!pair(sourceId,targetId))return false;Item source=p.getInventory().getItem(sourceSlot),target=p.getInventory().getItem(targetSlot);
        if(source==null||target==null||source.getId()!=sourceId||target.getId()!=targetId)return false;
        return open(p,row(sourceId)!=null?sourceSlot:targetSlot,row(sourceId)!=null?sourceId:targetId,cleanup);
    }
    public static boolean open(Player p,int slot,int essence,Runnable cleanup){
        int[] selected=row(essence);if(p==null||selected==null||slot<0||slot>=28||p.getTemporaryAttributtes().containsKey(OPENING))return false;Item item=p.getInventory().getItem(slot);
        if(item==null||item.getId()!=essence||!Native950QuestExchange.ordinary(item))return false;
        verify();Claim claim=new Claim(p);if(!claim.custody())return false;
        p.getTemporaryAttributtes().put(OPENING,Boolean.TRUE);
        try{if(cleanup!=null)cleanup.run();if(!claim.current()||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||!free(p))return false;
        Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return false;
        List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
        for(int[] row:ROWS)choices.add(Native950ProductionMenu.Choice.nativeProduct(Native950Production.name(row[1]),row[1],()->maximum(claim,row),()->refusal(claim,row),amount->start(claim,row,amount)));
        menu.openChoices("Masterwork bow components",choices);menu.preferNativeProduct(selected[1]);
        if(!menu.isNativeOpen()){menu.close();return false;}return true;
        }finally{p.getTemporaryAttributtes().remove(OPENING);}
    }
    static boolean start(Claim claim,int[] row,int amount){Player p=claim.player;if(amount<1||amount>maximum(claim,row)||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||!free(p))return false;return p.getActionManager().setAction(new Work(claim,row,amount));}
    static final class Work extends Action {
        Claim claim;final int[] row;int remaining;
        Work(Claim claim,int[] row,int remaining){this.claim=claim;this.row=row;this.remaining=remaining;}
        @Override public boolean start(Player p){if(p!=claim.player||refusal(claim,row)!=null)return false;setActionDelay(p,4);return true;}
        @Override public boolean process(Player p){return p==claim.player&&remaining>0&&refusal(claim,row)==null;}
        @Override public int processWithDelay(Player p){
            if(!process(p))return -1;
            boolean committed=Native950QuestExchange.exchange(p,inputs(row),new Item[]{new Item(row[1],1)},(java.util.function.IntSupplier)()->remaining,
                    ()->p.getActionManager().getAction()==this&&process(p),()->{});
            if(!committed)return p.getActionManager().getAction()==this?-1:0;
            Native950RunecraftingMasterwork.xp(p,Skills.RUNECRAFTING,10);remaining--;claim=new Claim(p);
            return remaining>0?4:-1;
        }
        @Override public void stop(Player p){setActionDelay(p,1);}
    }
}
