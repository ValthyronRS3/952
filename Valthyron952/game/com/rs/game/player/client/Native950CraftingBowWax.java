package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.Collections;

/** Current refined wax recipe: March2026 Wiki timing/XP overrides older cache data. */
public final class Native950CraftingBowWax {
    static final int WAX=30,WATER=1929,REFINED=60292,BUCKET=1925;
    private static Object verified;private static final Object OPENING=new Object();
    private Native950CraftingBowWax() { }
    public static boolean pair(int a,int b){return a==WAX&&b==WATER||a==WATER&&b==WAX;}
    public static boolean handles(int id,String option){return id==REFINED&&"Empty".equalsIgnoreCase(option);}
    static synchronized void verify(){if(verified!=null&&verified==Cache.STORE)return;Native950QuestPinFile.verify("/native950/crafting-bow-wax-950.properties");
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(REFINED);if(d.isStackable()||d.getCSOpcode(2640,0)!=11||d.getCSOpcode(2645,0)!=90||d.getCSOpcode(2655,0)!=WAX||d.getCSOpcode(2656,0)!=WATER||d.getCSOpcode(2665,0)!=1||d.getCSOpcode(2666,0)!=1||!"Empty".equals(d.inventoryOptions[3]))throw new IllegalStateException("Changed refined wax recipe");verified=Cache.STORE;}
    static final class Claim {
        final Player p;final WorldTile origin;final Object channel,controller;final Item[] refs=new Item[28];final int[] ids=new int[28],amounts=new int[28];final Native950ItemState[] state=new Native950ItemState[28];boolean valid=true;
        Claim(Player p){this.p=p;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();for(int i=0;i<28;i++){Item item=refs[i]=p.getInventory().getItem(i);ids[i]=item==null?-1:item.getId();amounts[i]=item==null?0:item.getAmount();try{state[i]=Native950ItemState.capture(item);}catch(IllegalArgumentException bad){valid=false;}}}
        boolean current(){if(!valid||!Native950Production.Recipe.ready(p)||p.isStunned()||p.getRealChannel()==null||!p.getRealChannel().isActive()||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!p.matches(origin))return false;
            for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);try{if(item!=refs[i]||(item==null?-1:item.getId())!=ids[i]||(item==null?0:item.getAmount())!=amounts[i]||!state[i].equals(Native950ItemState.capture(item)))return false;}catch(IllegalArgumentException bad){return false;}}return true;}
    }
    static String refusal(Claim c){Player p=c.p;if(!c.current())return "Your selected materials have changed.";if(!Native950FletchingMasterwork.unlocked(p))return Native950FletchingMasterwork.refusal(p);if(p.getSkills().getLevel(Skills.CRAFTING)<90)return "You need level 90 Crafting to refine wax.";
        if(!Native950QuestExchange.ordinaryHeld(p,WAX,1)||!Native950QuestExchange.ordinaryHeld(p,WATER,1))return "You need a bucket of wax and a bucket of water.";
        for(Item i:p.getInventory().items.getItems())if(i!=null&&(i.getId()==WAX||i.getId()==WATER)&&i.getAmount()!=1)return "Those materials are unavailable.";return null;}
    static int maximum(Claim c){return refusal(c)==null?Math.min(60,Math.min(c.p.getInventory().getAmountOf(WAX),c.p.getInventory().getAmountOf(WATER))):0;}
    public static void use(Player p,int first,int second,Runnable cleanup){if(p==null||first<0||first>=28||second<0||second>=28||first==second||p.getTemporaryAttributtes().containsKey(OPENING))return;Item a=p.getInventory().getItem(first),b=p.getInventory().getItem(second);if(a==null||b==null||!pair(a.getId(),b.getId()))return;verify();Claim claim=new Claim(p);p.getTemporaryAttributtes().put(OPENING,Boolean.TRUE);
        try{if(cleanup!=null)cleanup.run();if(!claim.current()||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||p.getInterfaceManager().containsInterfaceAtParent(1477,736))return;
            Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();menu.openChoices("Masterwork bow materials",Collections.singletonList(Native950ProductionMenu.Choice.nativeProduct("Bucket of refined wax",REFINED,()->maximum(claim),()->refusal(claim),n->{if(n>0&&n<=maximum(claim))p.getActionManager().setAction(new Work(claim,n));})));
        }finally{p.getTemporaryAttributtes().remove(OPENING);}}
    static final class Work extends Action {
        Claim claim;int left;Work(Claim c,int n){claim=c;left=n;}
        public boolean start(Player p){if(refusal(claim)!=null)return false;setActionDelay(p,3);return true;}
        public boolean process(Player p){return p==claim.p&&left>0&&refusal(claim)==null;}
        public int processWithDelay(Player p){if(!process(p))return -1;boolean done=Native950QuestExchange.exchange(p,new Item[]{new Item(WAX),new Item(WATER)},new Item[]{new Item(REFINED)},(java.util.function.IntSupplier)()->left,()->p.getActionManager().getAction()==this&&process(p),()->{});if(!done)return p.getActionManager().getAction()==this?-1:0;
            p.getSkills().addXp(Skills.CRAFTING,10);Native950SkillingPets.experience(p,Skills.CRAFTING,10);left--;claim=new Claim(p);return left>0?3:-1;}
        public void stop(Player p){setActionDelay(p,1);}
    }
    public static void empty(Player p,int slot,Runnable cleanup){if(p==null||slot<0||slot>=28)return;Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=REFINED||Native950MasterworkBowProjects.progress(item)<0)return;verify();Claim claim=new Claim(p);if(cleanup!=null)cleanup.run();if(!claim.current()||p.getActionManager().getAction()!=null)return;
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return;Native950Containers.EquipmentChange change=containers.prepareItemExchange(new int[]{slot},new int[]{REFINED},new int[]{1},new Item[]{new Item(BUCKET)});
        if(change.result.moved>0&&p.getControlerManager().canDeleteInventoryItem(REFINED,1)&&p.getControlerManager().canAddInventoryItem(BUCKET,1)&&claim.current()&&p.getActionManager().getAction()==null&&change.commit().moved>0)p.sendMessage("You empty out the bucket.");
    }
}
