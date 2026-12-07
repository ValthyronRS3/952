package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.dialogue.Dialogue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The three ordinary bow materials: transcript direct Craft, Make-X fallback and exact 0/0/1 ticks. */
public final class Native950CraftingBowMaterials {
    private static final Object FLOW=new Object(),OPENING=new Object(),EXCHANGING=new Object();
    private static Object verified;
    private static final String[] TEXT={"You mix the mud and miasma rune powder into the tree sap. It looks sticky.",
        "You glue the shavings into a soft block of wood.","With additional wood shavings, you harden the block into a dense composite."};
    private Native950CraftingBowMaterials() { }
    static boolean owns(Native950Production.Recipe r){
        if(r==null||r.skill!=Skills.CRAFTING)return false;Item[] out=r.produced();
        return out.length==1&&out[0].getId()>=58142&&out[0].getId()<=58144&&Native950Crafting.recipes().contains(r);
    }
    static Native950Production.Recipe recipe(int output){for(Native950Production.Recipe r:Native950Crafting.recipes())if(owns(r)&&r.produced()[0].getId()==output)return r;return null;}
    static synchronized void verify(){
        if(verified!=null&&verified==Cache.STORE)return;
        for(int id=58141;id<=58144;id++)if(!Native950CraftingAssets.item(id))throw new IllegalStateException("Unpinned bow material "+id);
        for(int id=58142;id<=58144;id++){
            Native950Production.Recipe r=recipe(id);ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
            if(r==null||r.level!=90||r.xp!=10||r.tools().length!=0||d.getCSOpcode(2640,0)!=11
                ||d.getCSOpcode(2641,0)!=62||d.getCSOpcode(2646,0)!=321||d.getCSOpcode(2655,0)!=id-1)
                throw new IllegalStateException("Changed bow material recipe "+id);
        }
        if(!"Empty".equals(ItemDefinitions.getItemDefinitions(58142).inventoryOptions[3]))throw new IllegalStateException("Changed glue Empty");
        verified=Cache.STORE;
    }
    public static boolean handles(int id,String option){return id>=58141&&id<=58143&&"Craft".equalsIgnoreCase(option)||id==58142&&"Empty".equalsIgnoreCase(option);}
    private static boolean material(int id){return id>=58130&&id<=58143||id==9594||id==55697;}
    private static Native950Production.Recipe paired(int a,int b){if(a==b||!material(a)||!material(b))return null;
        for(int id=58142;id<=58144;id++){Native950Production.Recipe r=recipe(id);if(r!=null&&r.usesInput(a)&&r.usesInput(b))return r;}return null;}
    public static boolean pair(int a,int b){return paired(a,b)!=null;}
    static final class Claim {
        final Player player;final WorldTile origin;final Object channel,controller;final Item[] refs;
        final int[] ids=new int[28],amounts=new int[28];final Native950ItemState[] states=new Native950ItemState[28];boolean valid=true;
        Claim(Player p){player=p;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();refs=p.getInventory().items.getItems().clone();
            for(int s=0;s<28;s++){Item i=refs[s];ids[s]=i==null?-1:i.getId();amounts[s]=i==null?0:i.getAmount();try{states[s]=Native950ItemState.capture(i);}catch(IllegalArgumentException invalid){valid=false;}}}
        boolean current(){Player p=player;if(!valid||!Native950Production.Recipe.ready(p)||p.isStunned()||p.getRealChannel()==null||!p.getRealChannel().isActive()
                ||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!origin.matches(p))return false;
            for(int s=0;s<28;s++){Item i=p.getInventory().getItem(s);try{if(i!=refs[s]||(i==null?-1:i.getId())!=ids[s]||(i==null?0:i.getAmount())!=amounts[s]||!states[s].equals(Native950ItemState.capture(i)))return false;}catch(IllegalArgumentException invalid){return false;}}return true;}
    }
    static final class Flow {
        final Player player;final Native950Production.Recipe recipe;Claim claim;int selected;
        Flow(Player p,Native950Production.Recipe r,int slot){player=p;recipe=r;claim=new Claim(p);selected=slot;}
        String refusal(){return !claim.current()?"Your selected materials have changed.":recipe.refusal(player);}
        int maximum(){return refusal()==null?Math.min(60,recipe.maximumByMaterials(player)):0;}
    }
    static Native950ProductionMenu.Choice choice(Player p,Native950Production.Recipe r){return choice(new Flow(p,r,-1));}
    private static Native950ProductionMenu.Choice choice(Flow f){verify();return Native950ProductionMenu.Choice.nativeProduct(f.recipe.productName(),f.recipe.produced()[0].getId(),f::maximum,f::refusal,n->start(f,n));}
    static boolean start(Player p,Native950Production.Recipe r,int n){return owns(r)&&start(new Flow(p,r,-1),n);}
    private static boolean start(Flow f,int n){
        Player p=f.player;if(n<1||n>f.maximum()||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||p.getTemporaryAttributtes().containsKey(FLOW))return false;
        if(f.recipe.produced()[0].getId()==58144)return p.getActionManager().setAction(new Work(f,n));
        int made=0;while(made<n&&complete(f,null))made++;
        if(made>0&&p.getActionManager().getAction()==null&&!p.getDialogueManager().hasDialogue())result(p,f.recipe.produced()[0].getId());return made>0;
    }
    private static boolean complete(Flow f,Object action){Player p=f.player;if(f.refusal()!=null||p.getActionManager().getAction()!=action||p.getTemporaryAttributtes().containsKey(FLOW))return false;
        p.getTemporaryAttributtes().put(FLOW,f);boolean done;
        try{done=f.recipe.complete(p);}finally{p.getTemporaryAttributtes().remove(FLOW);}
        if(!done)return false;
        Native950CraftingChisel.completed(p,f.recipe);Native950PortableCrafter.completed(p,f.recipe);
        f.claim=new Claim(p);f.selected=-1;return true;
    }
    /** Called only for these three immutable registry rows; all other production remains unchanged. */
    static boolean exchange(Player p,Native950Production.Recipe r,Item[] inputs,Item[] outputs){
        if(!owns(r)||p.getTemporaryAttributtes().containsKey(EXCHANGING))return false;Object active=p.getTemporaryAttributtes().get(FLOW);Flow f=active instanceof Flow?(Flow)active:new Flow(p,r,-1);
        if(f.recipe!=r||f.player!=p||f.refusal()!=null)return false;
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return false;
        List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
        for(Item input:inputs){if(!Native950QuestExchange.ordinaryHeld(p,input.getId(),input.getAmount()))return false;int left=input.getAmount();
            for(int pass=-1;pass<28&&left>0;pass++){int slot=pass<0?f.selected:pass;if(slot<0||slot>=28||pass>=0&&slot==f.selected)continue;Item i=p.getInventory().getItem(slot);if(i==null||i.getId()!=input.getId())continue;
                int amount=Math.min(left,i.getAmount());slots.add(slot);ids.add(i.getId());amounts.add(amount);left-=amount;}if(left>0)return false;}
        int[] ss=new int[slots.size()],ii=new int[ss.length],nn=new int[ss.length];for(int n=0;n<ss.length;n++){ss[n]=slots.get(n);ii[n]=ids.get(n);nn[n]=amounts.get(n);}
        Native950Containers.EquipmentChange change=containers.prepareItemExchange(ss,ii,nn,outputs);if(change.result.moved==0)return false;
        Object action=p.getActionManager().getAction(),dialogue=p.getDialogueManager().getDialogue();
        p.getTemporaryAttributtes().put(EXCHANGING,Boolean.TRUE);
        try{for(Item i:inputs)if(!p.getControlerManager().canDeleteInventoryItem(i.getId(),i.getAmount()))return false;
            for(Item i:outputs)if(!p.getControlerManager().canAddInventoryItem(i.getId(),i.getAmount()))return false;
            return p.getActionManager().getAction()==action&&p.getDialogueManager().getDialogue()==dialogue&&f.refusal()==null
                &&Native950Skilling.containers(p)==containers&&change.commit().moved>0;
        }finally{p.getTemporaryAttributtes().remove(EXCHANGING);}
    }
    static final class Work extends Action {
        final Flow flow;int left;Work(Flow f,int n){flow=f;left=n;}
        public boolean start(Player p){if(flow.refusal()!=null)return false;setActionDelay(p,0);return true;}
        public boolean process(Player p){return left>0&&flow.refusal()==null;}
        public int processWithDelay(Player p){if(!complete(flow,this))return p.getActionManager().getAction()==this?-1:0;
            if(--left==0){result(p,58144);return -1;}return 0;}
        public void stop(Player p){setActionDelay(p,1);}
    }
    public static void item(Player p,int slot,String option,Runnable cleanup){
        if(p==null||slot<0||slot>=28||p.getTemporaryAttributtes().containsKey(OPENING)||p.getTemporaryAttributtes().containsKey(FLOW))return;
        Item selected=p.getInventory().getItem(slot);if(selected==null||!handles(selected.getId(),option)||selected.getAmount()!=1||!Native950QuestExchange.ordinary(selected))return;
        verify();Claim claim=new Claim(p);Native950Production.Recipe r="Craft".equalsIgnoreCase(option)?recipe(selected.getId()+1):null;
        Flow flow=r==null?null:new Flow(p,r,slot);p.getTemporaryAttributtes().put(OPENING,Boolean.TRUE);
        try{if(cleanup!=null)cleanup.run();if(!claim.current()||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||p.getInterfaceManager().containsInterfaceAtParent(1477,736))return;
            if(r==null){empty(p,slot,claim);return;}
            if(flow.refusal()==null)start(flow,1);
            else p.getInterfaceManager().getNative950ProductionMenu().openChoices("Masterwork crafting",Collections.singletonList(choice(flow)));
        }finally{p.getTemporaryAttributtes().remove(OPENING);}
    }
    public static void use(Player p,int first,int second,Runnable cleanup){
        if(p==null||first<0||first>=28||second<0||second>=28||first==second||p.getTemporaryAttributtes().containsKey(OPENING)||p.getTemporaryAttributtes().containsKey(FLOW))return;
        Item a=p.getInventory().getItem(first),b=p.getInventory().getItem(second);if(!Native950QuestExchange.ordinary(a)||!Native950QuestExchange.ordinary(b))return;
        Native950Production.Recipe r=paired(a.getId(),b.getId());if(r==null)return;verify();int primary=r.produced()[0].getId()-1;
        Flow flow=new Flow(p,r,a.getId()==primary?first:b.getId()==primary?second:-1);p.getTemporaryAttributtes().put(OPENING,Boolean.TRUE);
        try{if(cleanup!=null)cleanup.run();if(!flow.claim.current()||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||p.getInterfaceManager().containsInterfaceAtParent(1477,736))return;
            p.getInterfaceManager().getNative950ProductionMenu().openChoices("Masterwork crafting",Collections.singletonList(choice(flow)));
        }finally{p.getTemporaryAttributtes().remove(OPENING);}
    }
    private static void empty(Player p,int slot,Claim claim){Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return;
        Native950Containers.EquipmentChange plan=c.prepareItemExchange(new int[]{slot},new int[]{58142},new int[]{1},new Item[]{new Item(1925)});
        if(plan.result.moved>0&&p.getControlerManager().canDeleteInventoryItem(58142,1)&&p.getControlerManager().canAddInventoryItem(1925,1)
                &&claim.current()&&p.getActionManager().getAction()==null&&!p.getDialogueManager().hasDialogue()&&plan.commit().moved>0)p.sendMessage("You empty the contents of the container on the floor.");}
    private static void result(Player p,int id){p.getDialogueManager().startDialogue(new Dialogue(){
        public void start(){Native950QuestPresentation.itemDialogue(player,id,TEXT[id-58142]);}
        public void run(int face,int component){if(face==1189&&component==20)end();}
        public void finish(){} });}
}
