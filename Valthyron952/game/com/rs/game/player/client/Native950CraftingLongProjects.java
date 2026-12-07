package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.player.actions.Action;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Actual unfinished cloth/leather and plate identities: 125/250 saved four-tick Crafting steps. */
public final class Native950CraftingLongProjects {
    private static final int MARKER=0x22000000;private static final long UUID_MARKER=0xDL<<60;
    private static final int[][] ROWS={{59074,59075,125,323,1},{59077,59078,125,323,1},{59080,59081,250,323,1},
        {60528,60529,125,324,0},{60531,60532,125,324,0},{60534,60535,250,324,0},
        {59086,59087,125,323,0},{60539,60540,125,324,0},{60540,60541,125,324,0}};
    private static Object verified;private static final Object OPENING=new Object();
    private Native950CraftingLongProjects(){ }
    private static int[] row(int product){for(int[] row:ROWS)if(row[1]==product)return row;return null;}
    private static int[] source(int id){for(int[] row:ROWS)if(row[0]==id)return row;return null;}
    static boolean supports(int id){return source(id)!=null;}
    static boolean handles(Native950Production.Recipe recipe){return recipe!=null&&recipe.skill==Skills.CRAFTING&&recipe.produced().length==1&&row(recipe.produced()[0].getId())!=null;}
    static boolean uses(Native950Production.Recipe recipe,int item){return handles(recipe)&&(recipe.usesInput(item)||row(recipe.produced()[0].getId())[0]==item);}
    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/crafting-long-projects-950.properties");
        VarBitDefinitions bit=VarBitDefinitions.getClientVarpBitDefinitions(55926);
        if(bit.varDomain!=5||bit.baseVar!=0||bit.startBit!=0||bit.endBit!=10)throw new IllegalStateException("Changed long Crafting item progress field");
        for(int[] row:ROWS){ItemDefinitions s=ItemDefinitions.getItemDefinitions(row[0]),p=ItemDefinitions.getItemDefinitions(row[1]);
            if(s.isStackable()||p.isStackable()||s.getCSOpcode(9122,0)!=row[2]||s.getCSOpcode(9123,0)!=row[1]
                    ||p.getCSOpcode(2640,0)!=11||p.getCSOpcode(2645,0)!=110||p.getCSOpcode(2641,0)!=62||p.getCSOpcode(2646,0)!=row[3]
                    ||p.getCSOpcode(5446,0)!=4||p.getCSOpcode(2697,0)!=100||Native950ProductionUiCatalog.forProduct(row[1]).isEmpty())throw new IllegalStateException("Changed long Crafting row "+row[1]);}
        verified=Cache.STORE;
    }
    static int progress(Item item){
        if(item==null||!supports(item.getId())||item.getAmount()!=1||item.getInventionData()!=null||item.getChargesData()!=null)return -1;
        if(item.getCharges()==0&&item.getAttributes()==null)return 0;
        int progress=item.getCharges()&255;int[] row=source(item.getId());
        if(progress<1||progress>=row[2]||item.getCharges()!=(MARKER|progress)||item.getAttributes()==null||item.getAttributes().size()!=1)return -1;
        Object uuid=item.getAttributes().get(Key.ITEM_UUID);return uuid instanceof UUID&&((UUID)uuid).getLeastSignificantBits()==UUID_MARKER?progress:-1;
    }
    private static Item advanced(int[] row,Item before,int progress){
        ConcurrentHashMap<Key,Object> data=new ConcurrentHashMap<>();Object old=before==null||before.getAttributes()==null?null:before.getAttributes().get(Key.ITEM_UUID);
        long identity=old instanceof UUID?((UUID)old).getMostSignificantBits():UUID.randomUUID().getMostSignificantBits();data.put(Key.ITEM_UUID,new UUID(identity,UUID_MARKER));
        return new Item(row[0],1,false,MARKER|progress).setAttributes(data);
    }
    static int[] variables(Item item){verify();int progress=progress(item);return progress<0?new int[0]:new int[]{0,progress};}
    private static Native950Production.Recipe recipe(int product){for(Native950Production.Recipe r:Native950Crafting.recipes())if(handles(r)&&r.produced()[0].getId()==product)return r;return null;}
    private static int find(Player p,int[] row){int fresh=-1;for(int slot=0;slot<28;slot++){Item held=p.getInventory().getItem(slot);if(held==null||held.getId()!=row[0])continue;
        if(progress(held)>0)return slot;if(fresh<0)fresh=slot;}return fresh;}
    static boolean held(Player p,Native950Production.Recipe recipe){return handles(recipe)&&find(p,row(recipe.produced()[0].getId()))>=0;}
    private static final class Selection {
        final Player p;final Native950Production.Recipe recipe;final int[] row;final WorldObject station;final WorldTile origin;final Object controller,channel;
        final int slot;final Item item;final Item[] inventory;final int[] ids=new int[28],amounts=new int[28];final Native950ItemState[] states=new Native950ItemState[28];boolean valid=true;
        Selection(Player p,Native950Production.Recipe recipe,WorldObject station,int exactSlot){this.p=p;this.recipe=recipe;row=row(recipe.produced()[0].getId());this.station=station;
            origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();slot=exactSlot>=0?exactSlot:find(p,row);item=slot<0?null:p.getInventory().getItem(slot);
            inventory=p.getInventory().items.getItems().clone();try{for(int n=0;n<28;n++)if(inventory[n]!=null){ids[n]=inventory[n].getId();amounts[n]=inventory[n].getAmount();states[n]=Native950ItemState.capture(inventory[n]);}}catch(IllegalArgumentException invalid){valid=false;}}
        boolean current(){if(!valid||!Native950Production.Recipe.ready(p)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!origin.matches(p))return false;
            if(station!=null&&(World.getObjectWithType(station,station.getType())!=station||!Native950Mining.inReach(p,station)))return false;
            if(row[4]==1&&(station==null||!Native950Crafting.inReach(p,station)||!"Loom".equalsIgnoreCase(station.getDefinitions().name)))return false;
            try{for(int n=0;n<28;n++)if(p.getInventory().getItem(n)!=inventory[n]||inventory[n]!=null&&(ids[n]!=inventory[n].getId()||amounts[n]!=inventory[n].getAmount()||!states[n].equals(Native950ItemState.capture(inventory[n]))))return false;}catch(IllegalArgumentException invalid){return false;}return true;}
        boolean resume(){return item!=null&&item.getId()==row[0]&&(progress(item)>0||!recipe.usesInput(row[0]));}
        String refusal(){if(!current())return "The selected materials or crafting station have changed.";
            String gate=Native950CraftingMasterwork.refusal(p,row[3]);if(gate!=null)return gate;
            if(p.getSkills().getLevel(Skills.CRAFTING)<110)return "You need level 110 Crafting to work on this item.";
            if(item!=null&&progress(item)<0)return "This item's saved Crafting progress is unavailable.";
            if(resume())return null;return recipe.refusal(p);}
        int maximum(){return refusal()!=null?0:resume()?1:Math.min(60,Native950FletchingProjects.maximum(p,recipe));}
    }
    static Native950ProductionMenu.Choice choice(Player p,Native950Production.Recipe recipe,WorldObject station){verify();Selection selected=new Selection(p,recipe,station,-1);
        return Native950ProductionMenu.Choice.nativeRecipe(recipe.productName()+" (level 110)",recipe,selected.row[1],selected::maximum,selected::refusal,n->start(selected,n));}
    static boolean start(Player p,Native950Production.Recipe recipe,WorldObject station,int count){verify();return start(new Selection(p,recipe,station,-1),count);}
    private static boolean start(Selection s,int count){String refusal=s.refusal();if(count<1||count>s.maximum()||refusal!=null){if(refusal!=null)s.p.sendMessage(refusal);return false;}return s.p.getActionManager().setAction(new Work(s,count));}
    public static boolean handles(int id,String option){int[] row=source(id);return row!=null&&row[4]==0&&(id==59086||id==60540?"Line".equalsIgnoreCase(option):id==60539?"Inlay".equalsIgnoreCase(option):"Craft".equalsIgnoreCase(option));}
    public static void open(Player p,int slot,Runnable cleanup){
        if(p==null||slot<0||slot>=28||p.getTemporaryAttributtes().containsKey(OPENING))return;Item item=p.getInventory().getItem(slot);int[] row=item==null?null:source(item.getId());if(row==null||row[4]!=0)return;verify();
        Selection selected=new Selection(p,recipe(row[1]),null,slot);if(!selected.current())return;p.getTemporaryAttributtes().put(OPENING,Boolean.TRUE);
        try{if(cleanup!=null)cleanup.run();if(!selected.current()||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue())return;
            p.getInterfaceManager().getNative950ProductionMenu().openChoices("Masterwork crafting",Collections.singletonList(Native950ProductionMenu.Choice.nativeRecipe(selected.recipe.productName()+" (level 110)",selected.recipe,row[1],selected::maximum,selected::refusal,n->start(selected,n))));
        }finally{p.getTemporaryAttributtes().remove(OPENING);}
    }
    private static final class Work extends Action {
        Selection selected;int remaining;boolean committing;
        Work(Selection selected,int count){this.selected=selected;remaining=count;}
        @Override public boolean start(Player p){if(!process(p))return false;setActionDelay(p,3);return true;}
        @Override public boolean process(Player p){return p==selected.p&&remaining>0&&selected.refusal()==null;}
        private int abort(Player p){return p.getActionManager().getAction()==this?-1:0;}
        @Override public int processWithDelay(Player p){
            if(committing)return 0;if(!process(p))return abort(p);committing=true;
            try {boolean resume=selected.resume();int before=resume?progress(selected.item):0,after=before+1;boolean done=after==selected.row[2];
                Item output=done?new Item(selected.row[1],1):advanced(selected.row,resume?selected.item:null,after);
                List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
                if(resume){slots.add(selected.slot);ids.add(selected.row[0]);amounts.add(1);}else for(Item input:selected.recipe.consumed()){
                    int needed=input.getAmount();for(int slot=0;slot<28&&needed>0;slot++){Item held=p.getInventory().getItem(slot);if(held==null||held.getId()!=input.getId())continue;
                        if(!Native950QuestExchange.ordinary(held))return abort(p);int n=Math.min(needed,held.getAmount());slots.add(slot);ids.add(held.getId());amounts.add(n);needed-=n;}if(needed>0)return abort(p);}
                Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return abort(p);
                Native950Containers.EquipmentChange plan=c.prepareItemExchange(ints(slots),ints(ids),ints(amounts),new Item[]{output});if(plan.result.moved<1)return abort(p);
                for(int n=0;n<ids.size();n++)if(!p.getControlerManager().canDeleteInventoryItem(ids.get(n),amounts.get(n)))return abort(p);
                if(!p.getControlerManager().canAddInventoryItem(output.getId(),1)||p.getActionManager().getAction()!=this||!process(p)||Native950Skilling.containers(p)!=c||plan.commit().moved<1)return abort(p);
                p.getSkills().addXp(Skills.CRAFTING,10);Native950CraftingBoosts.experience(p,10);Native950SkillingPets.experience(p,Skills.CRAFTING,10);
                if(Native950PortableCrafter.attuned(p)!=null&&Native950PortableCrafter.eligible(selected.recipe))p.getSkills().addXp(Skills.CRAFTING,1);
                if(selected.recipe.animation>=0)p.setNextAnimation(new Animation(selected.recipe.animation));
                if(done){Native950Production.Recipe zero=selected.recipe.withXp(0);Native950CraftingBoosts.completed(p,zero,selected.recipe.consumed());Native950PortableCrafter.completed(p,zero);remaining--;
                    if(remaining<1)return -1;selected=new Selection(p,selected.recipe,selected.station,-1);return 3;}
                int slot=-1;Native950ItemState state=Native950ItemState.capture(output);for(int n=0;n<28;n++){Item held=p.getInventory().getItem(n);if(held!=null&&held.getId()==output.getId()&&state.equals(Native950ItemState.capture(held))){slot=n;break;}}
                if(slot<0)return -1;selected=new Selection(p,selected.recipe,selected.station,slot);return 3;
            }finally{committing=false;}
        }
        @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
    }
    private static int[] ints(List<Integer> source){int[] result=new int[source.size()];for(int n=0;n<result.length;n++)result[n]=source.get(n);return result;}
}
