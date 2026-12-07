package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/**
 * Eternal magic/primal upgrade projects. RS3 Wiki pages fetched 30 Sep 2026 (UTC), retained under
 * protocol-analysis/production-wiki-20260929. Materials/levels/XP come from the pinned 950 records;
 * progress and timing come from the item pages and Unfinished fletching item.
 * These recipes deliberately stay outside the ordinary instant-production registry.
 */
public final class Native950FletchingProjects {
    public static final int LOGS = 58250, WORK_TICKS = 4, BEGIN_TICKS = 3, ANIMATION = 36442; // SKILLS15 fletching: knife + eternal magic logs held (was 24939, magic logs held); INFERRED for unfinished work
    private static final int[] BENCHES = {125717,125718,131891,131892,131893};
    private static Object store;
    private static Properties pins;
    private static final Map<String,Boolean> verified = new HashMap<>();
    private static List<Row> rows = Collections.emptyList();
    private Native950FletchingProjects() { }

    public static final class Row {
        public final int product, predecessor, logs, level, progress;
        public final double xp;
        public final boolean martial, crossbow;
        public final String name;
        public final Native950Production.Recipe recipe;
        private Row(int product, int progress, boolean martial, boolean crossbow) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(product);
            if (d.getCSOpcode(2640,0) != 19 || d.getCSOpcode(2641,0) != 64 || d.getCSOpcode(2646,0) != 25)
                throw new IllegalStateException("Changed Fletching project requirement " + product);
            this.product=product;this.progress=progress;this.martial=martial;this.crossbow=crossbow;
            name=d.name;level=d.getCSOpcode(2645,0);xp=d.getCSOpcode(2697,0)/10.0;
            predecessor=d.getCSOpcode(2655,0);logs=martial?0:d.getCSOpcode(2666,0);
            if (!pin("item",predecessor,19,8) || d.getCSOpcode(2665,0)!=1
                    || (!martial && (d.getCSOpcode(2656,0)!=LOGS || logs<2 || logs>32)))
                throw new IllegalStateException("Changed Fletching project materials " + product);
            Item[] inputs=martial?new Item[]{new Item(predecessor,1)}:new Item[]{new Item(predecessor,1),new Item(LOGS,logs)};
            recipe=new Native950Production.Recipe("Upgrade: "+name,Skills.FLETCHING,level,xp,ANIMATION,WORK_TICKS-1,inputs,new Item[]{new Item(product,1)});
        }
    }

    static synchronized boolean pin(String kind,int id,int index,int shift) {
        if (Cache.STORE==null || !Cache.isFlatReadOnly()) return false;
        if (pins==null) {
            pins=new Properties();
            try(InputStream in=Native950FletchingProjects.class.getResourceAsStream("/native950/fletching-projects-950.properties")) {
                if(in==null)throw new IllegalStateException("Missing Fletching project bindings");pins.load(in);
            }catch(java.io.IOException e){throw new IllegalStateException(e);}
        }
        if(store!=Cache.STORE){store=Cache.STORE;verified.clear();rows=Collections.emptyList();}
        String key=kind+"."+id;Boolean result=verified.get(key);
        if(result==null){
            result=false;
            try{
                byte[] raw=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
                if(raw!=null){StringBuilder hex=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hex.append(String.format("%02x",b&255));result=hex.toString().equals(pins.getProperty(key));}
            }catch(Exception unavailable){result=false;}
            verified.put(key,result);
        }
        return result;
    }
    public static synchronized void verifyCacheBindings() {
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return;
        pin("item",LOGS,19,8);
        for(String key:pins.stringPropertyNames()){
            String[] p=key.split("\\.");String kind=p[0];int id=Integer.parseInt(p[1]);
            int index=kind.equals("object")?16:kind.equals("sequence")?20:19,shift=kind.equals("sequence")?7:8;
            if(!pin(kind,id,index,shift))throw new IllegalStateException("Changed Fletching project asset "+key);
        }
        all();
    }
    public static synchronized List<Row> all() {
        if(!pin("item",Native950FletchingUnfinished.ID,19,8))return Collections.emptyList();
        if(!rows.isEmpty())return rows;
        List<Row> built=new ArrayList<>();
        int[][] families={{58066,58067,58068,58069,58070,58072},{58048,58049,58050,58051,58052,58054},{58057,58058,58059,58060,58061,58063}};
        for(int family=0;family<families.length;family++)for(int i=0;i<6;i++){
            int id=families[family][i];if(!pin("item",id,19,8))throw new IllegalStateException("Missing Fletching project "+id);
            int unit=family==0?500:600;built.add(new Row(id,unit*(i==5?2:i+1),i==5,family!=0));
        }
        rows=Collections.unmodifiableList(built);return rows;
    }
    public static Row row(int product){for(Row row:all())if(row.product==product)return row;return null;}
    static Row row(Native950Production.Recipe recipe){if(recipe==null)return null;for(Row row:all())if(row.recipe==recipe)return row;return null;}
    public static boolean isProject(Native950Production.Recipe recipe){return row(recipe)!=null;}

    /** The wood box must be carried. A banked box never supplies logs remotely. */
    static int storedLogs(Player p){
        if(p==null)return 0;
        for(int slot=0;slot<28;slot++){
            Item held=p.getInventory().getItem(slot);
            if(held==null||held.getAmount()!=1||Native950WoodcuttingTables.box(held.getId())==null)continue;
            try{if(Native950ItemState.capture(held).isEmpty())return Native950WoodcuttingItems.stored(p,held.getId(),LOGS);}
            catch(IllegalArgumentException invalid){ }
        }
        return 0;
    }
    public static int maximum(Player p,Native950Production.Recipe recipe){
        Row row=row(recipe);if(row==null)return recipe.maximumByMaterials(p);
        if(p==null)return 0;
        int count=p.getInventory().getAmountOf(row.predecessor);
        return row.logs==0?count:Math.min(count,(p.getInventory().getAmountOf(LOGS)+storedLogs(p))/row.logs);
    }
    private static Native950Production.Recipe backpackRecipe(Player p,Row row){
        int logs=Math.min(row.logs,p.getInventory().getAmountOf(LOGS));
        Item[] input=logs==0?new Item[]{new Item(row.predecessor,1)}:new Item[]{new Item(row.predecessor,1),new Item(LOGS,logs)};
        return new Native950Production.Recipe(row.recipe.label,Skills.FLETCHING,row.level,0,ANIMATION,BEGIN_TICKS-1,input,new Item[]{new Item(Native950FletchingUnfinished.ID,1)});
    }
    public static String refusal(Player p,Native950Production.Recipe recipe){
        Row row=row(recipe);if(row==null)return recipe.refusal(p);
        if(!Native950Production.Recipe.ready(p))return "Finish moving or your current interaction before making this.";
        if(p.getInventory().getAmountOf(LOGS)+storedLogs(p)<row.logs)return "You need "+row.logs+" eternal magic logs in your backpack or a carried wood box.";
        return backpackRecipe(p,row).refusal(p);
    }
    /** A validated future snapshot is built before touching the backpack; no partial log debit on refusal. */
    private static int[] debitBoxes(Player p,int[] before,int needed){
        before=Native950WoodcuttingItems.validateSnapshot(before);
        if(needed==0)return before;
        if(storedLogs(p)<needed)return null;
        // New shared stock is [-1, version, count, item, amount...], counted once across all boxes.
        if(before.length>0&&before[0]==-1){
            List<Integer> entries=new ArrayList<>();
            for(int i=3;i<before.length;i+=2){
                int id=before[i],amount=before[i+1];
                if(id==LOGS){int take=Math.min(amount,needed);amount-=take;needed-=take;}
                if(amount>0){entries.add(id);entries.add(amount);}
            }
            if(needed>0)return null;
            if(entries.isEmpty())return new int[0];
            int[] next=new int[entries.size()+3];next[0]=-1;next[1]=before[1];next[2]=entries.size()/2;
            for(int i=0;i<entries.size();i++)next[i+3]=entries.get(i);
            return Native950WoodcuttingItems.validateSnapshot(next);
        }
        List<Integer> result=new ArrayList<>();int index=0;
        while(index<before.length){
            int box=before[index++],count=before[index++];List<Integer> entries=new ArrayList<>();
            for(int i=0;i<count;i++){
                int id=before[index++],amount=before[index++];
                if(id==LOGS&&needed>0&&p.getInventory().containsItem(box,1)){int take=Math.min(amount,needed);amount-=take;needed-=take;}
                if(amount>0){entries.add(id);entries.add(amount);}
            }
            if(!entries.isEmpty()){result.add(box);result.add(entries.size()/2);result.addAll(entries);}
        }
        if(needed>0)return null;
        int[] next=new int[result.size()];for(int i=0;i<next.length;i++)next[i]=result.get(i);
        return Native950WoodcuttingItems.validateSnapshot(next);
    }
    static boolean beginOne(Player p,Row row){
        String refusal=refusal(p,row.recipe);if(refusal!=null){p.sendMessage(refusal);return false;}
        Native950Production.Recipe backpack=backpackRecipe(p,row);
        int missing=Math.max(0,row.logs-p.getInventory().getAmountOf(LOGS));
        int[] before=Native950WoodcuttingItems.snapshot(p),after=debitBoxes(p,before,missing);
        if(after==null)return false;
        Item project=Native950FletchingUnfinished.create(row.product);
        Native950Containers containers=Native950Skilling.containers(p);
        if(containers==null||!containers.ownsInventory(p))return false;
        List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
        for(Item input:backpack.consumed()){
            int needed=input.getAmount();
            for(int slot=0;slot<28&&needed>0;slot++){
                Item held=p.getInventory().getItem(slot);
                if(held==null||held.getId()!=input.getId())continue;
                int take=Math.min(held.getAmount(),needed);slots.add(slot);ids.add(held.getId());amounts.add(take);needed-=take;
            }
            if(needed!=0)return false;
        }
        Native950Containers.EquipmentChange change=containers.prepareItemExchange(ints(slots),ints(ids),ints(amounts),new Item[]{project});
        if(change.result.moved<1)return false;
        // Include stored logs in controller permission checks before either storage surface changes.
        for(Item input:row.recipe.consumed())if(!p.getControlerManager().canDeleteInventoryItem(input.getId(),input.getAmount()))return false;
        if(!p.getControlerManager().canAddInventoryItem(Native950FletchingUnfinished.ID,1))return false;
        if(!Arrays.equals(before,Native950WoodcuttingItems.snapshot(p))||change.commit().moved<1)return false;
        Native950WoodcuttingItems.restore(p,after);
        return true;
    }
    private static int[] ints(List<Integer> list){int[] values=new int[list.size()];for(int i=0;i<values.length;i++)values[i]=list.get(i);return values;}

    public static boolean isBench(WorldObject object){
        if(object==null)return false;
        for(int id:BENCHES)if(object.getId()==id)return pin("object",id,16,8);
        return false;
    }
    public static boolean handles(WorldObject object,int option){return option>=1&&option<=4&&isBench(object);}
    static boolean reachable(Player p,WorldObject bench){return isBench(bench)&&Native950Mining.current(bench)&&Native950Mining.inReach(p,bench);}
    /** Use infers a mode from held ingredients; protean-only inventories must not open an unrelated upgrade page. */
    private static boolean ordinaryAvailable(Player p){
        for(Row row:all())if(maximum(p,row.recipe)>0)return true;
        for(Native950Production.Recipe recipe:Native950FletchingRecipes.rows())
            if(recipe.produced().length>0&&recipe.produced()[0].getId()!=53088&&recipe.maximumByMaterials(p)>0)return true;
        return false;
    }
    public static boolean interact(Player p,WorldObject bench,int option){
        if(!handles(bench,option)||!reachable(p,bench))return false;
        if(option==1&&Native950FletchingUnfinished.first(p)>=0)return resume(p,bench);
        if((option==3&&!Native950PortableFletcher.ordinaryLogs(p)||option==1&&!ordinaryAvailable(p)))for(int slot=0;slot<28;slot++){
            Item held=p.getInventory().getItem(slot);
            if(held!=null&&Native950FletchingProtean.logs(held.getId()))return Native950FletchingProtean.open(p,slot,bench);
        }
        List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
        if(option==1||option==3)for(Row row:all()){
            String label=row.name+" (level "+row.level+")"+(row.martial?" - donated on completion":"");
            choices.add(new Native950ProductionMenu.Choice(label,row.recipe,n->start(p,bench,row,n)));
        }
        List<Native950Production.Recipe> available=new ArrayList<>();
        for(Native950Production.Recipe recipe:Native950FletchingRecipes.rows()){
            if(recipe.produced().length==0||recipe.produced()[0].getId()==53088)continue; // spinning wheel only
            if(option==2&&!Native950PortableFletcher.ammo(recipe))continue;
            if(option==3&&!usesKnife(recipe))continue;
            if(option==4&&!recipe.usesInput(1777)&&!recipe.usesInput(9438))continue;
            if(recipe.maximumByMaterials(p)>0)available.add(recipe);
        }
        if(option==2)Native950PortableFletcher.prioritizeAmmo(available);
        for(Native950Production.Recipe recipe:available)choices.add(new Native950ProductionMenu.Choice(recipe,n->p.getActionManager().setAction(new Native950ProductionAction(recipe,n){
            @Override protected boolean environment(Player player){return reachable(player,bench);}
        })));
        Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();
        if(menu==null)return false;p.setNextFaceWorldTile(bench);menu.openChoices("Fletching workbench",choices);return true;
    }
    public static boolean start(Player p,WorldObject bench,Row row,int count){
        if(p==null||row==null||count<1||count>10000||!reachable(p,bench))return false;
        return p.getActionManager().setAction(new ProjectAction(new WorldObject(bench),row,Math.min(count,maximum(p,row.recipe))));
    }
    private static boolean usesKnife(Native950Production.Recipe recipe){for(int tool:recipe.tools())if(tool==946)return true;return false;}
    public static boolean resume(Player p,WorldObject bench){return p!=null&&p.getActionManager().setAction(new ProjectAction(bench==null?null:new WorldObject(bench),null,0));}
    public static boolean handlesItem(int id,String option){return id==Native950FletchingUnfinished.ID&&("Fletch".equalsIgnoreCase(option)||"Examine".equalsIgnoreCase(option));}
    public static boolean item(Player p,int slot,int id,String option){
        if(!handlesItem(id,option)||slot<0||slot>=28)return false;
        Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=id)return false;
        if("Examine".equalsIgnoreCase(option)){p.sendMessage(Native950FletchingUnfinished.examine(item));return true;}
        resume(p,null);return true;
    }
    public static boolean useItem(Player p,WorldObject bench,int id){
        if(!isBench(bench))return false;
        if(id==Native950FletchingUnfinished.ID)return resume(p,bench);
        if(Native950FletchingProtean.logs(id))return Native950FletchingProtean.open(p,p.getInventory().items.lookupSlot(id),bench);
        return interact(p,bench,1);
    }
    public static int sessionProgress(int level){return level>=108?2000:level>=104?1600:1200;}
    public static double martialMultiplier(Row row,int level){
        if(!row.martial)return 1;
        return level>=(row.crossbow?109:108)?1.10:level>=(row.crossbow?106:105)?1.05:1;
    }
    static double xpBetween(Row row,int before,int after,int level){
        if(level<row.level)return 0;
        return row.xp*Math.max(0,Math.min(row.progress,after)-Math.min(row.progress,before))/row.progress*martialMultiplier(row,level);
    }
    private static final class ProjectAction extends Action {
        private final WorldObject bench;private final Row begin;private int toBegin,worked,limit;
        ProjectAction(WorldObject bench,Row begin,int count){this.bench=bench;this.begin=begin;toBegin=count;}
        private Row current(Player p){int slot=Native950FletchingUnfinished.first(p);return slot<0?null:row(Native950FletchingUnfinished.product(p.getInventory().getItem(slot)));}
        @Override public boolean start(Player p){
            if(!Native950Production.Recipe.ready(p))return false;
            if(begin!=null){String reason=refusal(p,begin.recipe);if(toBegin<1||reason!=null||!reachable(p,bench)){if(reason!=null)p.sendMessage(reason);return false;}}
            else{Row row=current(p);if(row==null){p.sendMessage("You have no unfinished fletching item to work on.");return false;}if(row.martial&&!reachable(p,bench)){p.sendMessage("You must use a fletching workbench to work on martial equipment.");return false;}}
            limit=sessionProgress(p.getSkills().getLevel(Skills.FLETCHING));
            p.setNextAnimation(new Animation(ANIMATION));if(bench!=null)p.setNextFaceWorldTile(bench);
            setActionDelay(p,(toBegin>0?BEGIN_TICKS:WORK_TICKS)-1);return true;
        }
        @Override public boolean process(Player p){
            if(!Native950Production.Recipe.ready(p)||worked>=limit)return false;
            if(toBegin>0)return reachable(p,bench);
            Row row=current(p);return row!=null&&(!row.martial||reachable(p,bench));
        }
        @Override public int processWithDelay(Player p){
            if(!process(p))return -1;
            if(toBegin>0){if(!beginOne(p,begin))return -1;toBegin--;return (toBegin>0?BEGIN_TICKS:WORK_TICKS)-1;}
            int slot=Native950FletchingUnfinished.first(p);Item item=p.getInventory().getItem(slot);Row row=current(p);
            int level=p.getSkills().getLevel(Skills.FLETCHING),before=Native950FletchingUnfinished.progress(item);
            int after=Math.min(row.progress,before+(level<row.level?10:20));
            if(after==row.progress){
                if(!Native950FletchingMasterwork.prepare(p,row.product))return -1;
                Item[] output=row.martial?new Item[0]:new Item[]{new Item(row.product,1)};
                Native950Containers containers=Native950Skilling.containers(p);
                if(containers==null||!containers.ownsInventory(p))return -1;
                Native950Containers.EquipmentChange change=containers.prepareItemExchange(new int[]{slot},new int[]{Native950FletchingUnfinished.ID},new int[]{1},output);
                if(change.result.moved<1||!p.getControlerManager().canDeleteInventoryItem(Native950FletchingUnfinished.ID,1))return -1;
                for(Item result:output)if(!p.getControlerManager().canAddInventoryItem(result.getId(),result.getAmount()))return -1;
                if(change.commit().moved<1)return -1;
                Native950FletchingMasterwork.completed(p,row.product);
                if(row.martial)p.sendMessage("You finish the "+row.name.toLowerCase(Locale.ROOT)+" and donate it to the local militia.");
            }else{Native950FletchingUnfinished.progress(item,after);p.getInventory().refresh(slot);}
            double xp=xpBetween(row,before,after,level);
            // Wiki documents a second final XP award when work continues onto another unfinished item.
            if(after==row.progress&&current(p)!=null)xp*=2;
            if(xp>0){p.getSkills().addXp(Skills.FLETCHING,xp*(1+Native950FletchingSkills15.passiveBonus(p)));Native950SkillingPets.experience(p,Skills.FLETCHING,xp); /* SKILLS15 fletching: outfit + Amulet of Offerings */Native950PortableFletcher.projectExperience(p,xp);}
            worked+=after-before;p.setNextAnimation(new Animation(ANIMATION));
            if(after==row.progress&&current(p)==null)return -1;
            if(worked>=limit){p.sendMessage("You pause work on your unfinished fletching item.");return -1;}
            return WORK_TICKS-1;
        }
        @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
    }
}
