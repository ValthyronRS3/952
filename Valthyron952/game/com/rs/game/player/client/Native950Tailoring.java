package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import java.util.*;
import java.util.function.LongSupplier;

/**
 * Tailoring, the 110 Crafting activity (RS3 wiki "Tailoring", "Drafting table", "Tailor's dummy", "Pattern table",
 * "Repairs table", "Tailor's display", "Damaged unfinished draft"; Crafting wiki pass, 26 Sep 2026). The 950 records
 * carry the whole process: param9298 the progress target, 9299 the unfinished draft, 9300 the unfinished piece, 2697 the
 * experience pool, 2655.. the materials.
 * <ul>
 *   <li>Pattern table "Design": the materials become the draft ("unfinished starbloom draft").</li>
 *   <li>Drafting table "Draft" until 30% of the progress, when the draft becomes the unfinished piece; tailor's dummy
 *       "Craft" for the remaining 70%. "Progress is gained in increments of 20 every 2.4s (4 ticks)" with "an experience
 *       drop proportional to the amount of progress" - the pool scaled to the full process' target.</li>
 *   <li>Focus windows: "always occur on the 10th progress cycle since the last focus window was interacted with or
 *       missed"; interacting (clicking the facility during the window) gives 20/30/45 progress on the next tick by level
 *       and avoids a miscut; "clicking off the facility will also avoid a miscut"; a missed window is a miscut. At the
 *       level's maximum (5/6/7) the item becomes damaged: progress halved until the repairs table fixes it.</li>
 *   <li>"If the player is below the required level ... progress will be halved and focus windows will occur half as
 *       often."</li>
 *   <li>Thread: starbloom pieces and both adornments use the wiki's thread amounts, spent evenly over the progress; the
 *       Crafting cape removes the need (Template:Skill cape perks).</li>
 *   <li>Tailor's display "Adorn": a full + 5 set becomes the unfinished adornment, then "Craft" at the display; 5% more
 *       experience at 106 Crafting and 10% at 109.</li>
 * </ul>
 * The in-progress item keeps its product, miscuts and progress in its own item charges (persisted per-item state):
 * {@code ((product - 58000) << 19) | (miscuts << 16) | progress}.
 */
public final class Native950Tailoring {
    private Native950Tailoring(){}

    static final int PATTERN_TABLE=133391,REPAIRS_TABLE=133392,DRAFTING_TABLE=133393,DUMMY=133394,DISPLAY=133395;
    static final int DAMAGED_DRAFT=59002,DAMAGED_ARMOUR=59003,DAMAGED_ADORNMENT=59004,THREAD=1734;
    static final int CYCLE_TICKS=4,BASE_PROGRESS=20,WINDOW_EVERY=10,PRODUCT_BASE=58000;
    static final String DESIGN="Design",DRAFT="Draft",CRAFT="Craft",REPAIR="Repair",ADORN="Adorn";
    /** Test hook: the focus windows are measured in seconds. */
    static LongSupplier clock=System::currentTimeMillis;

    /** One tailored product and the wiki's thread for it (0 = none). */
    static final class Product {
        final int id,level,progress,draft,unfinished,thread;final double xp;final Item[] inputs;final boolean adornment;
        Product(int id,int level,double xp,int progress,int draft,int unfinished,Item[] inputs,int thread){
            this.id=id;this.level=level;this.xp=xp;this.progress=progress;this.draft=draft;this.unfinished=unfinished;this.inputs=inputs;this.thread=thread;
            adornment=draft<0;
        }
        String name(){return Native950Production.name(id);}
        int draftTarget(){return (progress*3+9)/10;}
    }

    private static Object store;
    private static Map<Integer,Product> products=Collections.emptyMap();

    /** Every "tailor" row of crafting-wikipass-950.tsv, decoded from its record. */
    static synchronized Map<Integer,Product> products(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return Collections.emptyMap();
        if(store==Cache.STORE)return products;
        Map<Integer,Product> built=new LinkedHashMap<>();
        for(int[] row:Native950CraftingWikiPass.tailorRows()){
            int id=row[0];
            if(!Native950CraftingAssets.item(id))throw new IllegalStateException("Tailoring product not pinned: "+id);
            ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
            int level=d.getCSOpcode(2645,0),progress=d.getCSOpcode(9298,0),draft=d.getCSOpcode(9299,-1),unfinished=d.getCSOpcode(9300,-1),xp=d.getCSOpcode(2697,-1);
            if(d.getCSOpcode(2640,0)!=11||level<1||level>120||progress<1||progress>65535||xp<0||unfinished<1||id-PRODUCT_BASE<1||id-PRODUCT_BASE>4095)
                throw new IllegalStateException("Changed Tailoring record "+id);
            if(!Native950CraftingAssets.item(unfinished)||(draft>0&&!Native950CraftingAssets.item(draft)))throw new IllegalStateException("Tailoring stage items not pinned: "+id);
            List<Item> inputs=new ArrayList<>();
            for(int i=0;i<10;i++){int x=d.getCSOpcode(2655+i,0),n=d.getCSOpcode(2665+i,0);if(x==0)continue;
                if(!Native950CraftingWikiPass.material(x)||n<1||n>100000)throw new IllegalStateException("Tailoring input "+x+" for "+id);inputs.add(new Item(x,n));}
            built.put(id,new Product(id,level,row[2]>0?row[2]/10.0:xp/10.0,progress,draft,unfinished,inputs.toArray(new Item[0]),row[1]));
        }
        store=Cache.STORE;products=Collections.unmodifiableMap(built);
        return products;
    }

    // ---------------------------------------------------------------- per-item state

    static int pack(int product,int miscuts,int progress){return ((product-PRODUCT_BASE)<<19)|(miscuts<<16)|progress;}
    static Product product(Item item){return item==null||item.getCharges()<=0?null:products().get((item.getCharges()>>>19)+PRODUCT_BASE);}
    static int miscuts(Item item){return (item.getCharges()>>>16)&7;}
    static int progress(Item item){return item.getCharges()&0xFFFF;}
    static boolean damaged(int id){return id==DAMAGED_DRAFT||id==DAMAGED_ARMOUR||id==DAMAGED_ADORNMENT;}

    // ---------------------------------------------------------------- level milestones (Tailoring, focus windows table)

    static int maxMiscuts(int level){return level>=108?7:level>=104?6:5;}
    static long windowMillis(int level){return level>=107?9000:level>=103?7200:5400;}
    static int focusProgress(int level){return level>=107?45:level>=103?30:20;}

    // ---------------------------------------------------------------- stations

    static String station(WorldObject o){
        if(o==null||!Native950CraftingAssets.pin("object",o.getId(),16,8))return null;
        ObjectDefinitions d=o.getDefinitions();if(d==null||!d.loaded||d.name==null)return null;
        switch(d.name){
            case "Pattern table":return "pattern";case "Drafting table":return "draft";case "Tailor's dummy":return "dummy";
            case "Repairs table":return "repair";case "Tailor's display":return "display";default:return null;
        }
    }
    static boolean inReach(Player p,WorldObject o){
        return p!=null&&station(o)!=null&&p.getNextWalkDirection()==-1&&!p.hasTeleported()&&Native950Mining.current(o)&&Native950Mining.inReach(p,o);
    }
    public static boolean accepts(WorldObject o,int option){
        String kind=station(o);String[] ops=o==null?null:o.getDefinitions().options;
        if(kind==null||ops==null||option<1||option>ops.length||ops[option-1]==null)return false;
        String op=ops[option-1];
        switch(kind){
            case "pattern":return DESIGN.equalsIgnoreCase(op);case "draft":return DRAFT.equalsIgnoreCase(op);case "dummy":return CRAFT.equalsIgnoreCase(op);
            case "repair":return REPAIR.equalsIgnoreCase(op);default:return CRAFT.equalsIgnoreCase(op)||DESIGN.equalsIgnoreCase(op)||ADORN.equalsIgnoreCase(op);
        }
    }

    /** The station click: a menu (pattern table, display design), work on the carried item, or a focus-window hit. */
    public static void use(Player p,WorldObject o,int option,Native950ProductionMenu menu){
        if(!accepts(o,option)||!inReach(p,o))return;
        String kind=station(o),op=o.getDefinitions().options[option-1];
        if(kind.equals("pattern")){Native950TailoringUi.open(p,o,false,menu);return;}
        if(kind.equals("display")&&!CRAFT.equalsIgnoreCase(op)){Native950TailoringUi.open(p,o,true,menu);return;}
        if(kind.equals("repair")){repair(p);return;}
        boolean hit=focusHit(p,o);
        int slot=workSlot(p,kind);
        if(slot<0){p.sendMessage(kind.equals("draft")?"You need an unfinished draft to work on at the drafting table."
                :kind.equals("dummy")?"You need an unfinished piece of armour to work on at the tailor's dummy.":"You need an unfinished adornment to work on here.");return;}
        p.setNextFaceWorldTile(o);
        p.getActionManager().setAction(new Work(o,kind,hit));
    }

    /** Pattern table (or the display's adornment): actual cache product cards with live material limits. */
    static List<Native950ProductionMenu.Choice> designChoices(Player p,WorldObject o,boolean adornment){
        return Native950TailoringUi.choices(p,o,adornment);
    }
    static String designRefusal(Player p,Product product){
        String earned=Native950CraftingMasterwork.refusal(p,Native950CraftingMasterwork.requirement(product.id));if(earned!=null)return earned;
        if(p.getSkills().getLevel(Skills.CRAFTING)<product.level)return "You need level "+product.level+" Crafting to make "+product.name()+".";
        for(Item i:product.inputs)if(p.getInventory().getAmountOf(i.getId())<i.getAmount())return "You need "+i.getAmount()+" x "+Native950Production.name(i.getId())+" to design this.";
        for(Item i:p.getInventory().items.getItems())if(i!=null&&(i.getCharges()!=0||i.getAttributes()!=null))for(Item in:product.inputs)if(in.getId()==i.getId())
            return "Bank the charged or customised "+Native950Production.name(i.getId())+" first.";
        return null;
    }
    /** Consumes the materials of up to {@code quantity} designs, one per tick. */
    static boolean design(Player p,WorldObject o,Product product,int quantity){
        return Native950TailoringUi.start(p,o,product,quantity);
    }
    private static int freshSlot(Player p,int id){for(int s=0;s<28;s++){Item i=p.getInventory().getItem(s);if(i!=null&&i.getId()==id&&i.getCharges()==0)return s;}return -1;}

    /** The first carried item this station works on: drafts at the table, pieces at the dummy, adornments at the display. */
    static int workSlot(Player p,String kind){
        for(int s=0;s<28;s++){
            Item i=p.getInventory().getItem(s);Product product=product(i);
            if(product==null)continue;
            boolean draftStage=!product.adornment&&progress(i)<product.draftTarget();
            if(kind.equals("draft")&&draftStage&&(i.getId()==product.draft||i.getId()==DAMAGED_DRAFT))return s;
            if(kind.equals("dummy")&&!product.adornment&&!draftStage&&(i.getId()==product.unfinished||i.getId()==DAMAGED_ARMOUR))return s;
            if(kind.equals("display")&&product.adornment&&(i.getId()==product.unfinished||i.getId()==DAMAGED_ADORNMENT))return s;
        }
        return -1;
    }

    /** Repairs table: every damaged item carried returns to its working form with no miscuts ("costing no additional materials"). */
    static int repair(Player p){
        int fixed=0;
        for(int slot=0;slot<28;slot++){
            Item item=p.getInventory().getItem(slot);Product product=product(item);
            if(product==null||!damaged(item.getId())||!validProject(item,product))continue;
            int to=product.adornment?product.unfinished:progress(item)<product.draftTarget()?product.draft:product.unfinished;
            Item output=projectItem(item,to,product,progress(item),0);
            if(exchangeProject(p,slot,item,output,0,()->true))fixed++;
        }
        p.sendMessage(fixed==0?"You have nothing that needs repairing.":"You repair your damaged work.");return fixed;
    }

    private static final Object PROJECT_EXCHANGE=new Object();
    private static boolean validProject(Item item,Product product){
        if(item==null||product==null||item.getAmount()!=1||item.getInventionData()!=null||item.getChargesData()!=null||!Native950ItemState.supported(item))return false;
        return progress(item)<=product.progress&&(item.getId()==product.draft||item.getId()==product.unfinished
            ||item.getId()==DAMAGED_DRAFT&&!product.adornment||item.getId()==DAMAGED_ARMOUR&&!product.adornment||item.getId()==DAMAGED_ADORNMENT&&product.adornment);
    }
    private static Item projectItem(Item before,int id,Product product,int progress,int miscuts){
        Item copy=Native950ItemState.copy(before);
        Item output=new Item(id,1,false,pack(product.id,Math.min(7,miscuts),progress)).setAttributes(copy.getAttributes());
        if(output.getAttributes()==null)output.generateUUID();return output;
    }
    /** Exact project and thread are one prepared exchange; callbacks cannot award XP or clean a failed repair. */
    private static boolean exchangeProject(Player p,int slot,Item item,Item output,int thread,java.util.function.BooleanSupplier guard){
        if(!Native950Production.Recipe.ready(p)||p.getTemporaryAttributtes().containsKey(PROJECT_EXCHANGE)||!guard.getAsBoolean())return false;
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return false;
        List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();slots.add(slot);ids.add(item.getId());amounts.add(1);
        int left=thread;for(int n=0;n<28&&left>0;n++){Item held=p.getInventory().getItem(n);if(held==null||held.getId()!=THREAD)continue;
            if(!Native950QuestExchange.ordinary(held))return false;int take=Math.min(left,held.getAmount());slots.add(n);ids.add(THREAD);amounts.add(take);left-=take;}
        if(left>0)return false;int[] ss=new int[slots.size()],ii=new int[ss.length],nn=new int[ss.length];for(int n=0;n<ss.length;n++){ss[n]=slots.get(n);ii[n]=ids.get(n);nn[n]=amounts.get(n);}
        Native950Containers.EquipmentChange plan=containers.prepareItemExchange(ss,ii,nn,new Item[]{output});if(plan.result.moved<1)return false;
        Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel(),action=p.getActionManager().getAction(),dialogue=p.getDialogueManager().getDialogue();WorldTile origin=new WorldTile(p);
        p.getTemporaryAttributtes().put(PROJECT_EXCHANGE,Boolean.TRUE);
        try{
            for(int n=0;n<ss.length;n++)if(!p.getControlerManager().canDeleteInventoryItem(ii[n],nn[n]))return false;
            if(!p.getControlerManager().canAddInventoryItem(output.getId(),1))return false;
            return Native950Production.Recipe.ready(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&p.getActionManager().getAction()==action
                &&p.getDialogueManager().getDialogue()==dialogue&&origin.matches(p)&&Native950Skilling.containers(p)==containers&&guard.getAsBoolean()&&plan.commit().moved>0;
        }finally{p.getTemporaryAttributtes().remove(PROJECT_EXCHANGE);}
    }

    // ---------------------------------------------------------------- focus windows

    private static final String WINDOW="native950.tailoring.window";
    /** A focus opportunity belongs to the exact station instance, never another table with the same ID. */
    private static final class Focus {
        final WorldObject station; final long end;
        Focus(WorldObject station,long end){this.station=station;this.end=end;}
        boolean matches(WorldObject object){return station==object && com.rs.game.World.getObjectWithType(object,object.getType())==object;}
    }
    private static boolean focusHit(Player p,WorldObject o){
        Object saved=p.getTemporaryAttributtes().remove(WINDOW);
        Action action=p.getActionManager().getAction();
        if(action instanceof Work){
            Work work=(Work)action;
            if(work.windowEnds>=clock.getAsLong() && new Focus(work.station,work.windowEnds).matches(o)){
                work.windowEnds=-1; Native950TailoringGauge.clear(p); return true;
            }
        }
        return saved instanceof Focus && ((Focus)saved).end>=clock.getAsLong() && ((Focus)saved).matches(o);
    }

    /** The drafting table, the tailor's dummy or the display, one progress cycle every four ticks. */
    static final class Work extends Action {
        final WorldObject station;final String kind;boolean bonus,committing;int cycles;long windowEnds=-1,windowLength;
        Work(WorldObject station,String kind,boolean bonus){this.station=station;this.kind=kind;this.bonus=bonus;}
        @Override public boolean start(Player p){
            if(workSlot(p,kind)<0)return false;
            Native950TailoringGauge.clear(p);
            setActionDelay(p,CYCLE_TICKS-1);p.setNextAnimation(new Animation(25594));return true;
        }
        @Override public boolean process(Player p){
            if(!inReach(p,station)||workSlot(p,kind)<0||com.rs.game.World.getObjectWithType(station,station.getType())!=station)return false;
            if(windowEnds>=0)Native950TailoringGauge.focus(p,windowEnds-clock.getAsLong(),windowLength);
            return true;
        }
        @Override public int processWithDelay(Player p){
            if(committing)return 0;if(!process(p))return -1;committing=true;
            try {
            int slot=workSlot(p,kind);Item item=p.getInventory().getItem(slot);Product product=product(item);
            if(!validProject(item,product))return -1;
            String earned=Native950CraftingMasterwork.refusal(p,Native950CraftingMasterwork.requirement(product.id));if(earned!=null){p.sendMessage(earned);return -1;}
            int level=p.getSkills().getLevel(Skills.CRAFTING),before=progress(item),miscuts=miscuts(item);
            boolean below=level<product.level;
            // A missed window is a miscut; at the maximum the work becomes damaged.
            if(windowEnds>=0&&clock.getAsLong()>windowEnds){windowEnds=-1;cycles=0;miscuts=Math.min(7,miscuts+1);
                p.sendMessage("You make a miscut.");}
            boolean isDamaged=damaged(item.getId());
            int gained=BASE_PROGRESS;
            if(isDamaged)gained/=2;
            if(below)gained/=2;
            if(bonus){gained+=focusProgress(level);bonus=false;}
            int target=kind.equals("draft")?product.draftTarget():product.progress;
            int after=Math.min(product.progress,before+gained);
            // Thread spent evenly over the whole process; the Crafting cape removes the need.
            int thread=product.thread>0&&!Native950SkillcapePerks.crafting(p)?(int)((long)product.thread*after/product.progress-(long)product.thread*before/product.progress):0;
            if(thread>0&&p.getInventory().getAmountOf(THREAD)<thread){p.sendMessage("You need thread to continue.");return -1;}
            boolean nowDamaged=isDamaged||miscuts>=maxMiscuts(level),done=after>=product.progress,transition=after>=target;
            int to=done?product.id:transition?(nowDamaged?DAMAGED_ARMOUR:product.unfinished):nowDamaged?(product.adornment?DAMAGED_ADORNMENT:item.getId()==product.draft||item.getId()==DAMAGED_DRAFT?DAMAGED_DRAFT:DAMAGED_ARMOUR):item.getId();
            Item output=done?new Item(to,1):projectItem(item,to,product,after,miscuts);
            Native950CraftingMasterwork.Completion achievement=done?Native950CraftingMasterwork.prepare(p,product.id):null;
            if(done&&Native950CraftingMasterwork.bit(product.id)!=0&&achievement==null){p.sendMessage("Your Crafting achievement progress cannot be saved right now.");return -1;}
            boolean cape=Native950SkillcapePerks.crafting(p);
            if(!exchangeProject(p,slot,item,output,thread,()->p.getActionManager().getAction()==this&&process(p)&&p.getSkills().getLevel(Skills.CRAFTING)==level&&Native950SkillcapePerks.crafting(p)==cape&&Native950CraftingMasterwork.refusal(p,Native950CraftingMasterwork.requirement(product.id))==null&&(achievement==null||achievement.current())))
                return p.getActionManager().getAction()==this?-1:0;
            if(achievement!=null)achievement.commit();
            double xp=product.xp*(after-before)/product.progress;
            if(product.adornment){int bonusPct=level>=109?10:level>=106?5:0;xp*=1+bonusPct/100.0;}
            if(xp>0){p.getSkills().addXp(Skills.CRAFTING,xp);Native950CraftingBoosts.experience(p,xp);Native950SkillingPets.experience(p,Skills.CRAFTING,xp);}
            p.setNextAnimation(new Animation(25594));
            if(transition){if(done){Native950CraftingBoosts.tailored(p,product.inputs);p.sendMessage("You finish the "+product.name().toLowerCase()+".");}
                else p.sendMessage("The draft is ready: finish it on a tailor's dummy.");return -1;}
            if(!isDamaged&&nowDamaged)p.sendMessage("Your work is damaged: progress is halved until it is repaired at the repairs table.");
            // The focus window opens on the 10th cycle (20th below the level) since the last one resolved.
            if(windowEnds<0&&++cycles>=(below?WINDOW_EVERY*2:WINDOW_EVERY)){cycles=0;windowLength=windowMillis(level);windowEnds=clock.getAsLong()+windowLength;
                Native950TailoringGauge.focus(p,windowLength,windowLength);
                p.sendMessage("The "+(kind.equals("draft")?"drafting table":kind.equals("dummy")?"tailor's dummy":"display")+" glows: work on it now for extra progress.");}
            return CYCLE_TICKS-1;
            }finally{committing=false;}
        }
        @Override public void stop(Player p){
            // "Clicking off the facility will also avoid a miscut"; clicking the facility again inside the window is the hit.
            if(windowEnds>=clock.getAsLong())p.getTemporaryAttributtes().put(WINDOW,new Focus(station,windowEnds));
            Native950TailoringGauge.clear(p);
            p.setNextAnimation(new Animation(-1));setActionDelay(p,1);
        }
    }

}
