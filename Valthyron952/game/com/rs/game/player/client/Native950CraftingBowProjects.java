package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.player.actions.Action;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Six saved Crafting projects: five masterwork bow steps and the 250-point chaos moonstone facet. */
public final class Native950CraftingBowProjects {
    private static final int MARKER=0x20000000, TOTAL=250, TICKS=4;
    private static final long UUID_MARKER=0xBL<<60;
    private static final int[][] ROWS={{58120,58121,0},{58124,58125,0},{58121,58122,58118},{58125,58126,58118},{58127,58128,57456},{57460,57461,0}};
    private static Object verified;
    private Native950CraftingBowProjects() { }
    private static int[] row(int product){for(int[] row:ROWS)if(row[1]==product)return row;return null;}
    private static int[] source(int id){for(int[] row:ROWS)if(row[0]==id)return row;return null;}
    static boolean supports(int id){return source(id)!=null;}
    static boolean handles(Native950Production.Recipe r){return r!=null&&r.skill==Skills.CRAFTING&&r.produced().length==1&&row(r.produced()[0].getId())!=null;}
    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        Native950QuestPinFile.verify("/native950/crafting-bow-projects-950.properties");
        VarBitDefinitions bit=VarBitDefinitions.getClientVarpBitDefinitions(55926);
        if(bit.varDomain!=5||bit.baseVar!=0||bit.startBit!=0||bit.endBit!=10)throw new IllegalStateException("Changed masterwork item progress field");
        for(int[] row:ROWS){
            ItemDefinitions before=ItemDefinitions.getItemDefinitions(row[0]),after=ItemDefinitions.getItemDefinitions(row[1]);
            if(before.isStackable()||after.isStackable()||before.getCSOpcode(9122,0)!=TOTAL||after.getCSOpcode(5446,0)!=TICKS||after.getCSOpcode(2697,0)!=(row[1]==57461?10:100)
                    ||after.getCSOpcode(2640,0)!=11||after.getCSOpcode(2645,0)!=90||after.getCSOpcode(2641,0)!=(row[1]==57461?0:62)||after.getCSOpcode(2646,0)!=(row[1]==57461?0:321)
                    ||after.getCSOpcode(2655,0)!=row[0]||after.getCSOpcode(2665,0)!=1||after.getCSOpcode(2656,0)!=row[2]
                    ||row[2]!=0&&after.getCSOpcode(2666,0)!=1)throw new IllegalStateException("Changed masterwork Crafting row "+row[1]);
        }
        verified=Cache.STORE;
    }
    /** -1 is malformed/customized and never treated as a fresh ordinary item. */
    static int progress(Item item){
        if(item==null||!supports(item.getId())||item.getAmount()!=1||item.getInventionData()!=null)return -1;
        if(item.getCharges()==0&&item.getAttributes()==null)return 0;
        int progress=item.getCharges()&255;
        if(progress<1||progress>=TOTAL||item.getCharges()!=(MARKER|progress)||item.getAttributes()==null||item.getAttributes().size()!=1)return -1;
        Object id=item.getAttributes().get(Key.ITEM_UUID);
        return id instanceof UUID&&((UUID)id).getLeastSignificantBits()==UUID_MARKER?progress:-1;
    }
    private static Item advanced(Item source,int progress){
        Item next=new Item(source.getId(),1);ConcurrentHashMap<Key,Object> data=new ConcurrentHashMap<>();
        Object old=source.getAttributes()==null?null:source.getAttributes().get(Key.ITEM_UUID);
        long identity=old instanceof UUID?((UUID)old).getMostSignificantBits():UUID.randomUUID().getMostSignificantBits();
        data.put(Key.ITEM_UUID,new UUID(identity,UUID_MARKER));next.setCharges(MARKER|progress);next.setAttributes(data);return next;
    }
    static int[] variables(Item item){verify();int progress=progress(item);return progress<0?new int[0]:new int[]{0,progress};}
    private static final class Selection {
        final Player player;final int[] row;final int slot;final Item item;final Native950ItemState state;final WorldTile origin;final Object channel,controller;
        Selection(Player p,int[] row,int slot){this.player=p;this.row=row;this.slot=slot;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();item=slot<0?null:p.getInventory().getItem(slot);
            Native950ItemState captured=null;try{if(item!=null)captured=Native950ItemState.capture(item);}catch(IllegalArgumentException invalid){ }state=captured;}
        boolean current(){try{return slot>=0&&item!=null&&item.getId()==row[0]&&state!=null&&player.getRealChannel()!=null&&player.getRealChannel().isActive()&&player.getRealChannel()==channel&&player.getControlerManager().getControler()==controller&&origin.matches(player)&&player.getInventory().getItem(slot)==item&&state.equals(Native950ItemState.capture(item));}catch(IllegalArgumentException invalid){return false;}}
    }
    private static Selection select(Player p,int[] row){
        int plain=-1,invalid=-1;
        for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=row[0])continue;
            int progress=progress(item);if(progress>0)return new Selection(p,row,slot);if(progress==0&&plain<0)plain=slot;else if(invalid<0)invalid=slot;}
        return new Selection(p,row,plain>=0?plain:invalid);
    }
    private static int extra(Player p,int id){
        if(id==0)return -1;
        for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);if(item!=null&&item.getId()==id&&item.getAmount()>=1&&item.getCharges()==0&&item.getAttributes()==null)return slot;}
        return -1;
    }
    private static String refusal(Selection s){
        Player p=s.player;
        if(!Native950Production.Recipe.ready(p))return "Finish moving before working on this item.";
        if(s.row[1]!=57461&&!Native950FletchingMasterwork.unlocked(p))return Native950FletchingMasterwork.refusal(p);
        if(p.getSkills().getLevel(Skills.CRAFTING)<90)return "You need level 90 Crafting to work on this item.";
        if(!s.current())return "The selected masterwork material has changed.";
        int progress=progress(s.item);if(progress<0)return "This masterwork item's saved progress is unavailable.";
        if(progress==0&&s.row[2]!=0&&extra(p,s.row[2])<0)return "You need "+Native950Production.name(s.row[2])+" to begin this item.";
        return null;
    }
    static Native950ProductionMenu.Choice choice(Player p,Native950Production.Recipe recipe){
        verify();Selection s=select(p,row(recipe.produced()[0].getId()));
        return Native950ProductionMenu.Choice.nativeProduct(recipe.productName()+" (level 90)",s.row[1],()->refusal(s)==null?1:0,
                ()->refusal(s),n->start(s,n));
    }
    static boolean start(Player p,Native950Production.Recipe recipe,int amount){verify();return start(select(p,row(recipe.produced()[0].getId())),amount);}
    private static boolean start(Selection selected,int amount){
        if(amount!=1)return false;String refusal=refusal(selected);
        if(refusal!=null){selected.player.sendMessage(refusal);return false;}
        return selected.player.getActionManager().setAction(new Work(selected));
    }
    public static boolean handles(int id,String option){return id==57460&&"Facet".equalsIgnoreCase(option);}
    private static final Object OPENING=new Object();
    /** The moonstone inventory operation owns the exact clicked item before route cleanup. */
    public static void open(Player p,int slot,Runnable cleanup){
        if(p==null||slot<0||slot>=28||p.getTemporaryAttributtes().containsKey(OPENING))return;verify();
        Selection selected=new Selection(p,row(57461),slot);if(!selected.current())return;
        p.getTemporaryAttributtes().put(OPENING,Boolean.TRUE);
        try{if(cleanup!=null)cleanup.run();if(!selected.current()||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||p.getInterfaceManager().containsInterfaceAtParent(1477,736))return;
            p.getInterfaceManager().getNative950ProductionMenu().openChoices("Masterwork crafting",java.util.Collections.singletonList(
                Native950ProductionMenu.Choice.nativeProduct("Faceted chaos-infused moonstone",57461,()->refusal(selected)==null?1:0,()->refusal(selected),n->start(selected,n))));
        }finally{p.getTemporaryAttributtes().remove(OPENING);}
    }
    private static final class Work extends Action {
        Selection selected;final WorldTile origin;final Object controller,channel;
        Work(Selection s){selected=s;origin=new WorldTile(s.player);controller=s.player.getControlerManager().getControler();channel=s.player.getChannel();}
        private boolean environment(Player p){return p==selected.player&&p.getChannel()==channel&&p.getControlerManager().getControler()==controller&&p.matches(origin)&&refusal(selected)==null;}
        @Override public boolean start(Player p){if(!environment(p))return false;setActionDelay(p,TICKS-1);return true;}
        @Override public boolean process(Player p){return environment(p);}
        /** The manager must not stop a replacement action when an old callback returns. */
        private int aborted(Player p){return p.getActionManager().getAction()==this?-1:0;}
        @Override public int processWithDelay(Player p){
            if(!environment(p))return -1;
            int before=progress(selected.item),after=before+1,extra=before==0?extra(p,selected.row[2]):-1;
            if(before==0&&selected.row[2]!=0&&extra<0)return -1;
            int[] slots=extra<0?new int[]{selected.slot}:new int[]{selected.slot,extra};
            int[] ids=extra<0?new int[]{selected.row[0]}:new int[]{selected.row[0],selected.row[2]};
            int[] amounts=extra<0?new int[]{1}:new int[]{1,1};
            Item output=after==TOTAL?new Item(selected.row[1],1):advanced(selected.item,after);
            Native950Containers containers=Native950Skilling.containers(p);
            if(containers==null||!containers.ownsInventory(p))return -1;
            Native950Containers.EquipmentChange change=containers.prepareItemExchange(slots,ids,amounts,new Item[]{output});
            if(change.result.moved<1)return -1;
            for(int id:ids)if(!p.getControlerManager().canDeleteInventoryItem(id,1)||p.getActionManager().getAction()!=this)return aborted(p);
            if(!p.getControlerManager().canAddInventoryItem(output.getId(),1)||p.getActionManager().getAction()!=this||!environment(p)||change.commit().moved<1)return aborted(p);
            double xp=selected.row[1]==57461?1:10;
            p.getSkills().addXp(Skills.CRAFTING,xp);Native950CraftingBoosts.experience(p,xp);Native950SkillingPets.experience(p,Skills.CRAFTING,xp);
            if(after==TOTAL){
                // Preserve the existing modified-bandana completion benefit without repeating its material roll per step.
                if(selected.row[2]==57456)Native950CraftingBoosts.tailored(p,new Item[]{new Item(57456,1)});
                return -1;
            }
            selected=new Selection(p,selected.row,selected.slot);
            return TICKS-1;
        }
        @Override public void stop(Player p){setActionDelay(p,1);}
    }
}
