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
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Saved bow, armour and chaos moonstone Fletching/Magic stages, using each exact earned requirement. */
public final class Native950MasterworkBowProjects {
    private static final int MARKER=0x21000000;
    private static final long UUID_MARKER=0xCL<<60;
    static final class Row {
        final int source,product,extra,skill,level,points,ticks,xp,tool,requirement;final String option;
        Row(int source,int product,int extra,int skill,int level,int points,int ticks,int xp,int tool,String option){
            this(source,product,extra,skill,level,points,ticks,xp,tool,option,source==57459?0:321);
        }
        Row(int source,int product,int extra,int skill,int level,int points,int ticks,int xp,int tool,String option,int requirement){
            this.source=source;this.product=product;this.extra=extra;this.skill=skill;this.level=level;this.points=points;this.ticks=ticks;this.xp=xp;this.tool=tool;this.option=option;this.requirement=requirement;
        }
    }
    static final Row[] ROWS={
        new Row(58144,58145,0,Skills.FLETCHING,110,75,7,10,946,"Fletch"),
        new Row(58147,58148,0,Skills.FLETCHING,110,150,7,10,946,"Hollow"),
        new Row(58148,58149,58145,Skills.FLETCHING,110,75,7,10,946,"Strengthen"),
        new Row(60292,58117,6038,Skills.FLETCHING,110,125,4,10,0,"Wax"),
        new Row(58112,58113,58117,Skills.FLETCHING,110,85,6,10,0,"String"),
        new Row(58113,58114,0,Skills.FLETCHING,110,160,6,10,0,"Tighten"),
        new Row(58114,58223,0,Skills.FLETCHING,110,160,6,1,0,"Tiller"),
        new Row(58119,58120,0,Skills.MAGIC,90,200,5,10,0,"Imbue"),
        new Row(58123,58124,0,Skills.MAGIC,90,200,5,10,0,"Imbue"),
        new Row(57459,57460,0,Skills.MAGIC,90,200,5,1,0,"Imbue"),
        new Row(59084,59085,0,Skills.MAGIC,90,125,4,10,0,"Imbue",323),
        new Row(59088,59089,0,Skills.MAGIC,90,125,4,10,0,"Imbue",323),
        new Row(60542,60543,0,Skills.MAGIC,90,125,4,10,0,"Imbue",324)};
    private static Object verified;
    private static final Object OPENING=new Object();
    private Native950MasterworkBowProjects() { }
    static Row row(int source){for(Row r:ROWS)if(r.source==source)return r;return null;}
    static boolean supports(int id){return row(id)!=null;}
    public static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        Native950QuestPinFile.verify("/native950/masterwork-bow-projects-950.properties");
        VarBitDefinitions bit=VarBitDefinitions.getClientVarpBitDefinitions(55926);
        if(bit.varDomain!=5||bit.baseVar!=0||bit.startBit!=0||bit.endBit!=10)throw new IllegalStateException("Changed masterwork progress variable");
        for(Row r:ROWS){ItemDefinitions in=ItemDefinitions.getItemDefinitions(r.source),out=ItemDefinitions.getItemDefinitions(r.product);
            if(in.isStackable()||out.isStackable()||!r.option.equals(in.inventoryOptions[0])||in.getCSOpcode(9122,0)!=r.points||in.getCSOpcode(9123,0)!=r.product
                    ||out.getCSOpcode(2640,0)!=(r.skill==Skills.MAGIC?4:19)||out.getCSOpcode(2645,0)!=r.level||out.getCSOpcode(2697,0)!=r.xp*10
                    ||out.getCSOpcode(2641,0)!=(r.requirement==0?0:62)||out.getCSOpcode(2646,0)!=r.requirement||out.getCSOpcode(5446,0)!=r.ticks
                    ||out.getCSOpcode(2655,0)!=r.source||out.getCSOpcode(2665,0)!=1||out.getCSOpcode(2656,0)!=r.extra
                    ||r.extra!=0&&out.getCSOpcode(2666,0)!=1)throw new IllegalStateException("Changed bow stage "+r.product);
        }
        verified=Cache.STORE;
    }
    static int progress(Item item){
        Row r=item==null?null:row(item.getId());if(r==null||item.getAmount()!=1||item.getInventionData()!=null||item.getChargesData()!=null)return -1;
        if(item.getCharges()==0&&item.getAttributes()==null)return 0;
        int progress=item.getCharges()&255;
        if(progress<1||progress>=r.points||item.getCharges()!=(MARKER|progress)||item.getAttributes()==null||item.getAttributes().size()!=1)return -1;
        Object value=item.getAttributes().get(Key.ITEM_UUID);return value instanceof UUID&&((UUID)value).getLeastSignificantBits()==UUID_MARKER?progress:-1;
    }
    static int[] variables(Item item){verify();int n=progress(item);return n<0?new int[0]:new int[]{0,n};}
    private static Item advanced(Item item,int progress){
        Item next=new Item(item.getId());ConcurrentHashMap<Key,Object> attributes=new ConcurrentHashMap<>();Object old=item.getAttributes()==null?null:item.getAttributes().get(Key.ITEM_UUID);
        long identity=old instanceof UUID?((UUID)old).getMostSignificantBits():UUID.randomUUID().getMostSignificantBits();attributes.put(Key.ITEM_UUID,new UUID(identity,UUID_MARKER));
        next.setCharges(MARKER|progress);next.setAttributes(attributes);return next;
    }
    private static final class Selected {
        final Player p;final Row row;final int slot;final Item item;final Native950ItemState state;final WorldTile origin;final Object controller,channel;
        Selected(Player p,int slot,Row row){this.p=p;this.slot=slot;this.row=row;origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();item=slot<0||slot>=28?null:p.getInventory().getItem(slot);Native950ItemState copy=null;try{if(item!=null)copy=Native950ItemState.capture(item);}catch(IllegalArgumentException invalid){}state=copy;}
        boolean current(){try{return p.getRealChannel()!=null&&p.getRealChannel().isActive()&&p.getRealChannel()==channel&&p.matches(origin)&&p.getControlerManager().getControler()==controller&&item!=null&&state!=null&&p.getInventory().getItem(slot)==item&&state.equals(Native950ItemState.capture(item));}catch(IllegalArgumentException invalid){return false;}}
    }
    private static int extra(Player p,int id){if(id==0)return -1;for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);if(item!=null&&item.getId()==id&&item.getAmount()>=1&&Native950ItemState.supported(item)&&Native950ItemState.capture(item).isEmpty())return slot;}return -1;}
    private static boolean knife(Player p){return p.getInventory().containsItem(946,1)||Native950Toolbelt.has(p,946)||Native950FletchingPerks.substitutes(p,946);}
    private static String refusal(Selected s){
        Player p=s.p;Row r=s.row;
        if(!Native950Production.Recipe.ready(p))return "Finish moving before working on this item.";
        if(r.requirement==321&&!Native950FletchingMasterwork.unlocked(p))return Native950FletchingMasterwork.refusal(p);
        if(r.requirement==323||r.requirement==324){String why=Native950CraftingMasterwork.refusal(p,r.requirement);if(why!=null)return why;}
        if(p.getSkills().getLevel(r.skill)<r.level)return "You need level "+r.level+" "+Skills.SKILL_NAME[r.skill]+" to continue.";
        if(r.tool==946&&!knife(p))return "You need a knife in your backpack or tool belt.";
        if(!s.current()||s.item.getId()!=r.source)return "The selected masterwork material has changed.";
        int progress=progress(s.item);if(progress<0)return "This item's saved masterwork progress is unavailable.";
        if(progress==0&&r.extra!=0&&extra(p,r.extra)<0)return "You need "+Native950Production.name(r.extra)+" to begin this item.";
        return null;
    }
    public static boolean handles(int id,String option){Row r=row(id);return r!=null&&r.option.equalsIgnoreCase(option);}
    public static boolean pair(int a,int b){for(Row r:ROWS)if((a==r.source&&(b==r.extra&&b!=0||r.tool==946&&(b==946||Native950FletchingPerks.alias(946,b))))||(b==r.source&&(a==r.extra&&a!=0||r.tool==946&&(a==946||Native950FletchingPerks.alias(946,a)))))return true;return false;}
    public static void use(Player p,int firstSlot,int secondSlot,Runnable cleanup){
        if(p==null||firstSlot<0||firstSlot>=28||secondSlot<0||secondSlot>=28||firstSlot==secondSlot)return;
        Item a=p.getInventory().getItem(firstSlot),b=p.getInventory().getItem(secondSlot);if(a==null||b==null||!pair(a.getId(),b.getId()))return;
        Native950ItemState sa,sb;try{sa=Native950ItemState.capture(a);sb=Native950ItemState.capture(b);}catch(IllegalArgumentException bad){return;}
        int slot=row(a.getId())!=null?firstSlot:secondSlot;
        open(p,slot,cleanup,()->{try{return p.getInventory().getItem(firstSlot)==a&&p.getInventory().getItem(secondSlot)==b&&sa.equals(Native950ItemState.capture(a))&&sb.equals(Native950ItemState.capture(b));}catch(IllegalArgumentException bad){return false;}});
    }
    public static void open(Player p,int slot,Runnable cleanup){open(p,slot,cleanup,()->true);}
    private static void open(Player p,int slot,Runnable cleanup,java.util.function.BooleanSupplier pairCurrent){
        if(p==null||slot<0||slot>=28||p.getTemporaryAttributtes().containsKey(OPENING))return;Item item=p.getInventory().getItem(slot);Row r=item==null?null:row(item.getId());if(r==null)return;verify();
        Selected selected=new Selected(p,slot,r);if(!selected.current())return;
        p.getTemporaryAttributtes().put(OPENING,Boolean.TRUE);
        try{if(cleanup!=null)cleanup.run();if(!selected.current()||!pairCurrent.getAsBoolean()||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||p.getInterfaceManager().containsInterfaceAtParent(1477,736))return;
            Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return;
            menu.openChoices(r.requirement>=323?"Masterwork armour":r.requirement==0?"Moonstone":"Masterwork bow",Collections.singletonList(Native950ProductionMenu.Choice.nativeProduct(Native950Production.name(r.product),r.product,
                    ()->refusal(selected)==null?1:0,()->refusal(selected),n->{if(n==1)start(selected);}))); 
        }finally{p.getTemporaryAttributtes().remove(OPENING);}
    }
    static boolean start(Player p,int slot){Item item=p==null?null:p.getInventory().getItem(slot);Row r=item==null?null:row(item.getId());return r!=null&&start(new Selected(p,slot,r));}
    private static boolean start(Selected selected){String refusal=refusal(selected);if(refusal!=null){selected.p.sendMessage(refusal);return false;}return selected.p.getActionManager().setAction(new Work(selected));}
    private static final class Work extends Action {
        Selected selected;boolean committing;final WorldTile origin;final Object controller,channel;
        Work(Selected s){selected=s;origin=new WorldTile(s.p);controller=s.p.getControlerManager().getControler();channel=s.p.getChannel();}
        boolean current(Player p){return p==selected.p&&p.matches(origin)&&p.getControlerManager().getControler()==controller&&p.getChannel()==channel&&refusal(selected)==null;}
        @Override public boolean start(Player p){if(!current(p))return false;String text=ItemDefinitions.getItemDefinitions(selected.row.product).getStringOpcode(8318,"");if(selected.row.requirement>=323&&!text.isEmpty())p.sendMessage(text);setActionDelay(p,selected.row.ticks-1);return true;}
        @Override public boolean process(Player p){return current(p);}
        int abort(Player p){return p.getActionManager().getAction()==this?-1:0;}
        @Override public int processWithDelay(Player p){
            if(committing)return 0;if(!current(p)||p.getActionManager().getAction()!=this)return abort(p);committing=true;
            try {
            Row r=selected.row;int before=progress(selected.item),after=before+1,extra=before==0?extra(p,r.extra):-1;
            if(before==0&&r.extra!=0&&extra<0)return -1;
            int[] slots=extra<0?new int[]{selected.slot}:new int[]{selected.slot,extra};int[] ids=extra<0?new int[]{r.source}:new int[]{r.source,r.extra};int[] amounts=extra<0?new int[]{1}:new int[]{1,1};
            Item output=after==r.points?new Item(r.product):advanced(selected.item,after);Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return -1;
            Native950Containers.EquipmentChange change=containers.prepareItemExchange(slots,ids,amounts,new Item[]{output});if(change.result.moved<1)return -1;
            Object dialogue=p.getDialogueManager().getDialogue();
            for(int id:ids)if(!p.getControlerManager().canDeleteInventoryItem(id,1)||p.getActionManager().getAction()!=this)return abort(p);
            if(!p.getControlerManager().canAddInventoryItem(output.getId(),1)||p.getActionManager().getAction()!=this||!current(p)||dialogue!=p.getDialogueManager().getDialogue()||!Native950RunecraftingBow.free(p)||change.commit().moved<1)return abort(p);
            p.getSkills().addXp(r.skill,r.xp);if(r.skill==Skills.FLETCHING){Native950SkillingPets.experience(p,r.skill,r.xp);Native950PortableFletcher.projectExperience(p,r.xp);if(Native950ConstructionFortBenefits.inWorkroom(p)&&Native950ConstructionFortBenefits.tier(p,"ranger")>=3)p.getSkills().addXp(r.skill,r.xp*Native950ConstructionFortBenefits.XP_BONUS);}
            if(after==r.points)return -1;selected=new Selected(p,selected.slot,r);return r.ticks-1;
            }finally{committing=false;}
        }
        @Override public void stop(Player p){setActionDelay(p,1);}
    }
}
