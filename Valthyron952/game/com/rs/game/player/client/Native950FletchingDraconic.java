package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.player.Player;import com.rs.game.player.Skills;import com.rs.game.player.actions.Action;import java.util.Collections;

/** Earned Chinskin route: one exact visage, ten ticks, 120 draconic shards and ten Wiki XP. */
public final class Native950FletchingDraconic {
    static final int VISAGE=11286,SHARDS=60538,CATEGORY=6957;
    private static Object store;private static Native950Production.Recipe recipe;
    private static final Object OPENING=new Object();
    private Native950FletchingDraconic(){ }
    static synchronized Native950Production.Recipe recipe(){
        if(store==Cache.STORE&&recipe!=null)return recipe;
        Native950QuestPinFile.verify("/native950/fletching-draconic-950.properties");ItemDefinitions item=ItemDefinitions.getItemDefinitions(SHARDS);
        if(!item.isStackable()||item.getCSOpcode(2640,0)!=19||item.getCSOpcode(2645,0)!=90||item.getCSOpcode(2641,0)!=62||item.getCSOpcode(2646,0)!=324
                ||item.getCSOpcode(2655,0)!=VISAGE||item.getCSOpcode(2665,0)!=1||item.getCSOpcode(2653,0)!=120||item.getCSOpcode(5446,0)!=10||item.getCSOpcode(2697,0)!=10
                ||!Native950ProductionUiCatalog.byId(CATEGORY).containsDisplay(SHARDS))throw new IllegalStateException("Changed draconic-shard production record");
        recipe=new Native950Production.Recipe("Fletch: Draconic shards",Skills.FLETCHING,90,10,-1,9,new Item[]{new Item(VISAGE)},new Item[]{new Item(SHARDS,120)}).withGate(p->Native950CraftingMasterwork.refusal(p,324));store=Cache.STORE;return recipe;
    }
    public static boolean handles(int id,String option){return id==VISAGE&&"Fletch into shards".equalsIgnoreCase(option);}
    static final class Claim {
        final Player p;final WorldTile origin;final Object channel,controller;final Item[] items;final Native950ItemState[] states=new Native950ItemState[28];final int[] ids=new int[28],amounts=new int[28];final int slot;final Item source;boolean valid=true;
        Claim(Player p,int slot){this.p=p;this.slot=slot;source=slot<0||slot>=28?null:p.getInventory().getItem(slot);origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();items=p.getInventory().items.getItems().clone();
            try{for(int n=0;n<28;n++)if(items[n]!=null){ids[n]=items[n].getId();amounts[n]=items[n].getAmount();states[n]=Native950ItemState.capture(items[n]);}}catch(IllegalArgumentException bad){valid=false;}}
        boolean current(){if(!valid||!Native950Production.Recipe.ready(p)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!origin.matches(p)||source==null||source.getId()!=VISAGE||source.getAmount()!=1||!Native950QuestExchange.ordinary(source))return false;
            try{for(int n=0;n<28;n++)if(p.getInventory().getItem(n)!=items[n]||items[n]!=null&&(items[n].getId()!=ids[n]||items[n].getAmount()!=amounts[n]||!states[n].equals(Native950ItemState.capture(items[n]))))return false;}catch(IllegalArgumentException bad){return false;}return true;}
        String refusal(){return !current()?"Your selected visage or surroundings have changed.":recipe().refusal(p);}
        int maximum(){return refusal()==null?Math.min(60,recipe().maximumByMaterials(p)):0;}
    }
    public static void open(Player p,int slot,Runnable cleanup){
        if(p==null||p.getTemporaryAttributtes().containsKey(OPENING))return;recipe();Claim claim=new Claim(p,slot);if(!claim.current())return;p.getTemporaryAttributtes().put(OPENING,Boolean.TRUE);
        try{if(cleanup!=null)cleanup.run();if(!claim.current()||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue())return;
            p.getInterfaceManager().getNative950ProductionMenu().openChoices("Draconic shards",Collections.singletonList(Native950ProductionMenu.Choice.nativeRecipe("Draconic shards (level 90)",recipe(),SHARDS,claim::maximum,claim::refusal,n->{if(n>0&&n<=claim.maximum())p.getActionManager().setAction(new Work(claim,n));})));
        }finally{p.getTemporaryAttributtes().remove(OPENING);}
    }
    static final class Work extends Action {
        Claim claim;int remaining;boolean busy;
        Work(Claim claim,int count){this.claim=claim;remaining=count;}
        public boolean start(Player p){if(!process(p))return false;p.sendFilteredMessage("You begin fletching the draconic visage into shards.");setActionDelay(p,9);return true;}
        public boolean process(Player p){return p==claim.p&&remaining>0&&claim.refusal()==null;}
        public int processWithDelay(Player p){if(busy)return 0;if(!process(p))return p.getActionManager().getAction()==this?-1:0;busy=true;
            try{if(!Native950QuestExchange.exchangeSlot(p,claim.slot,VISAGE,new Item[]{new Item(SHARDS,120)},()->Native950CraftingMasterwork.bits(p),()->p.getActionManager().getAction()==this&&process(p),()->{}))return p.getActionManager().getAction()==this?-1:0;
                p.getSkills().addXp(Skills.FLETCHING,10*(1+Native950FletchingSkills15.passiveBonus(p)));/* SKILLS15 fletching */Native950SkillingPets.experience(p,Skills.FLETCHING,10);Native950PortableFletcher.extraExperience(p,recipe(),10);Native950FletchingPerks.produced(p,recipe());Native950Tutorial.produced(p,Skills.FLETCHING,recipe().consumed(),recipe().produced());
                if(--remaining<1)return -1;int next=Native950QuestExchange.findOrdinary(p,VISAGE);if(next<0)return -1;claim=new Claim(p,next);return 9;
            }finally{busy=false;}}
        public void stop(Player p){setActionDelay(p,1);}
    }
}
