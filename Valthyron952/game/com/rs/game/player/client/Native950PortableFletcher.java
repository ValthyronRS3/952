package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Bank;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;
import java.util.function.IntSupplier;

/** Portable fletcher's native options, five-minute lifecycle and Wiki production effects. */
public final class Native950PortableFletcher {
    static final int ITEM=35227, FIRST=106598, LAST=106600, USE_MODE=182;
    private static final Object ATTUNED=new Object(), DELIVERY=new Object();
    static IntSupplier rolls=()->com.rs.utils.Utils.random(100);
    private static Object verified;
    private Native950PortableFletcher() { }
    public static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        Native950QuestPinFile.verify("/native950/portable-fletcher-950.properties");verified=Cache.STORE;
    }
    public static boolean isFletcher(WorldObject o){return o!=null&&o.getId()>=FIRST&&o.getId()<=LAST;}
    public static boolean deployOption(int id,String option){return id==ITEM&&"Deploy".equalsIgnoreCase(option);}
    private static boolean current(WorldObject o){return isFletcher(o)&&World.getObjectWithType(o,o.getType())==o;}
    private static boolean reachable(Player p,WorldObject o){return Native950Production.Recipe.ready(p)&&current(o)&&Native950Mining.inReach(p,o);}
    public static WorldObject deploy(Player p,int slot){
        if(!Native950HerbloreBag.live(p)||!Native950Production.Recipe.ready(p)||slot<0||slot>=28)return null;verify();
        Item held=p.getInventory().getItem(slot);if(held==null||held.getId()!=ITEM||!Native950ItemState.capture(held).isEmpty())return null;
        WorldTile tile=new WorldTile(p);Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();
        if(!free(tile))return null;
        Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(new int[]{slot},new int[]{ITEM},new int[]{1},new Item[0]);
        if(!p.getControlerManager().canDeleteInventoryItem(ITEM,1)||!Native950HerbloreBag.live(p)||!Native950Production.Recipe.ready(p)
                ||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||!tile.matches(p)||!free(tile)||change.commit().moved==0)return null;
        WorldObject object=new WorldObject(FIRST,10,0,tile);Native950ProductionPortables.spawn(object);
        if(!p.addWalkSteps(p.getX()-1,p.getY(),1))if(!p.addWalkSteps(p.getX()+1,p.getY(),1))if(!p.addWalkSteps(p.getX(),p.getY()+1,1))p.addWalkSteps(p.getX(),p.getY()-1,1);
        p.sendMessage("You deploy a portable fletcher.");return object;
    }
    private static boolean free(WorldTile tile){return World.canMoveNPC(tile.getPlane(),tile.getX(),tile.getY(),1)
            &&World.getObjectWithSlot(tile,com.rs.game.Region.OBJECT_SLOT_FLOOR)==null&&World.getObjectWithType(tile,10)==null;}
    static void attune(Player p,WorldObject o){if(current(o)){p.getTemporaryAttributtes().put(ATTUNED,o);Native950ProductionPortables.attune(p,o);}}
    static WorldObject attuned(Player p){
        Object value=p==null?null:p.getTemporaryAttributtes().get(ATTUNED);if(!(value instanceof WorldObject))return null;
        WorldObject o=(WorldObject)value;if(!current(o)||!Native950ProductionPortables.attuned(p,o)){p.getTemporaryAttributtes().remove(ATTUNED);return null;}
        return p.getPlane()==o.getPlane()&&Math.abs(p.getX()-o.getX())<=1&&Math.abs(p.getY()-o.getY())<=1?o:null;
    }
    private static String option(WorldObject o,int n){String[] ops=o.getDefinitions().options;return ops!=null&&n>0&&n<=ops.length?ops[n-1]:null;}
    public static boolean accepts(WorldObject o,int n){return isFletcher(o)&&n>=1&&n<=4;}
    static boolean excluded(Native950Production.Recipe r){
        if(r==null||r.skill!=Skills.FLETCHING||r.produced().length!=1)return true;
        String name=r.productName().toLowerCase(Locale.ROOT);
        return name.contains("bolas")||name.contains("brutal")||name.contains("kebbit bolt")||name.contains("sagaie")||r.produced()[0].getId()==53088;
    }
    private static boolean stringing(Native950Production.Recipe r){return r.usesInput(1777)||r.usesInput(9438);}
    private static boolean crossbow(Native950Production.Recipe r){String name=r.productName().toLowerCase(Locale.ROOT);return name.contains("crossbow")&&name.endsWith("(unstrung)");}
    static boolean doubleable(Native950Production.Recipe r){return !excluded(r)&&(crossbow(r)||r.usesInput(1777));}
    static boolean saveable(Native950Production.Recipe r){
        if(excluded(r))return false;
        if(crossbow(r)||Native950FletchingPerks.ammunition(r))return true;
        int out=r.produced()[0].getId();if(out==37744)return true;
        if(Native950FletchingPerks.unstrungBow(r))for(Item input:r.consumed())if(Native950FletchingPerks.isLogs(input.getId())&&input.getId()!=58250)return true;
        return false;
    }
    private static boolean family(Native950Production.Recipe r,String op){
        if(excluded(r))return false;if("String".equalsIgnoreCase(op))return stringing(r);
        if("Ammo".equalsIgnoreCase(op))return ammo(r);
        if(stringing(r))return false;for(int tool:r.tools())if(tool==946)return true;
        return crossbow(r)||r.produced()[0].getId()==37744;
    }
    /** The workstation Ammo screen includes intermediate ammunition, unlike the finished-ammo perk predicate. */
    static boolean ammo(Native950Production.Recipe r){
        String n=r.productName().toLowerCase(Locale.ROOT);
        return Native950FletchingPerks.ammunition(r)||n.contains("shaft")||n.contains("headless")||n.endsWith("tips")||n.endsWith("arrowheads")||n.endsWith("dinarrow");
    }
    /** Wiki's 22 January 2024 change: ordinary logs take precedence over protean logs on Fletch. */
    static boolean ordinaryLogs(Player p){
        for(Native950Production.Recipe r:Native950FletchingRecipes.rows())if(family(r,"Fletch")&&r.maximumByMaterials(p)>0)
            for(Item input:r.consumed())if(Native950FletchingPerks.isLogs(input.getId())&&!Native950FletchingProtean.logs(input.getId()))return true;
        return false;
    }
    static void prioritizeAmmo(List<Native950Production.Recipe> rows){
        rows.sort(Comparator.comparingInt(r->priority(r,"Ammo")));
        if(!rows.isEmpty()){int best=priority(rows.get(0),"Ammo");rows.removeIf(r->priority(r,"Ammo")!=best);}
    }
    public static boolean interact(Player p,WorldObject o,int n){
        if(!accepts(o,n)||!reachable(p,o))return false;verify();attune(p,o);
        Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return false;
        String op=option(o,n);if("Configure".equalsIgnoreCase(op)){
            List<Native950ProductionMenu.Choice> choices=new ArrayList<>();Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
            for(int i=0;i<3;i++){final int variant=FIRST+i;final String label=new String[]{"Fletch","Ammo","String"}[i];choices.add(new Native950ProductionMenu.Choice(label,()->{
                if(!reachable(p,o)||p.getControlerManager().getControler()!=controller||p.getRealChannel()!=channel||!origin.matches(p))return;
                World.removeObject(o);o.setId(variant);World.spawnObject(o);p.sendMessage("The portable fletcher's left-click option is now "+label+".");
            }));}menu.openChoices("Portable fletcher: left-click option",choices);return true;
        }
        return open(p,o,op,-1);
    }
    public static boolean use(Player p,WorldObject o,int item){if(!reachable(p,o))return false;verify();attune(p,o);return open(p,o,null,item);}
    private static boolean open(Player p,WorldObject o,String op,int item){
        if(op==null&&Native950FletchingProtean.logs(item))return Native950FletchingProtean.open(p,p.getInventory().items.lookupSlot(item),o);
        if("Fletch".equalsIgnoreCase(op)&&!ordinaryLogs(p))for(Item held:p.getInventory().items.getItems())if(held!=null&&Native950FletchingProtean.logs(held.getId()))return Native950FletchingProtean.open(p,p.getInventory().items.lookupSlot(held.getId()),o);
        List<Native950Production.Recipe> rows=new ArrayList<>();
        for(Native950Production.Recipe r:Native950FletchingRecipes.rows())if(!excluded(r)&&(op==null?r.usesInput(item):family(r,op))&&r.maximumByMaterials(p)>0)rows.add(r);
        // Cache rows list shafts before tipped ammunition; prefer the more finished product when both can be made.
        rows.sort(Comparator.comparingInt(r->priority(r,op)));
        if("Ammo".equalsIgnoreCase(op))prioritizeAmmo(rows);
        List<Native950ProductionMenu.Choice> choices=new ArrayList<>();for(Native950Production.Recipe r:rows)choices.add(new Native950ProductionMenu.Choice(r,count->{
            if(!reachable(p,o))return;attune(p,o);p.setNextFaceWorldTile(o);
            p.getActionManager().setAction(new Native950ProductionAction(r,count){@Override protected boolean environment(Player player){return attuned(player)==o;}});
        }));
        Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return false;p.setNextFaceWorldTile(o);menu.openChoices("Portable fletcher",choices);return true;
    }
    private static int priority(Native950Production.Recipe r,String op){
        if("Ammo".equalsIgnoreCase(op)){if(r.usesInput(53038))return 0;if(Native950FletchingPerks.ammunition(r))return 1;if(r.productName().toLowerCase(Locale.ROOT).contains("headless"))return 2;return 3;}return 0;
    }
    private static final class Delivery {final Native950Production.Recipe recipe;final int place;boolean converted;Delivery(Native950Production.Recipe r,int place){recipe=r;this.place=place;}}
    /** -1 means ordinary exchange; zero refusal; one or two counts the actually committed batches. */
    static int exchange(Player p,Native950Production.Recipe r,Item[] inputs,Item[] outputs){
        p.getTemporaryAttributtes().remove(DELIVERY);WorldObject station=attuned(p);if(station==null||excluded(r))return -1;
        int chance=Native950HerbloreSkills11P2.broochOfTheGods(p)?20:10;
        boolean save=saveable(r)&&rolls.getAsInt()<chance;
        int batches=doubleable(r)&&twiceAvailable(p,inputs)&&rolls.getAsInt()<chance?2:1;
        Item[] consumed=scaled(inputs,batches-(save?1:0)),made=scaled(outputs,batches);if(consumed==null||made==null)return 0;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return 0;
        List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),counts=new ArrayList<>();
        for(Item wanted:consumed){int remaining=wanted.getAmount();for(int slot=0;slot<28&&remaining>0;slot++){Item held=p.getInventory().getItem(slot);if(held==null||held.getId()!=wanted.getId())continue;if(!Native950ItemState.capture(held).isEmpty())return 0;int n=Math.min(remaining,held.getAmount());slots.add(slot);ids.add(held.getId());counts.add(n);remaining-=n;}if(remaining!=0)return 0;}
        Item[] carried=expand(made);if(carried==null)return 0;
        Native950Containers.EquipmentChange change=c.prepareItemExchange(ints(slots),ints(ids),ints(counts),carried);
        boolean banked=save&&change.result.moved==0;
        if(banked)change=slots.isEmpty()?c.prepareStateCheck():c.prepareItemExchange(ints(slots),ints(ids),ints(counts),new Item[0]);
        if(change.result.moved==0)return 0;
        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile origin=new WorldTile(p);Object action=p.getActionManager().getAction();
        for(Item wanted:consumed)if(!p.getControlerManager().canDeleteInventoryItem(wanted.getId(),wanted.getAmount()))return 0;
        for(Item product:made)if(!p.getControlerManager().canAddInventoryItem(product.getId(),product.getAmount()))return 0;
        if(!Native950Production.Recipe.ready(p)||!Native950HerbloreBag.live(p)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||!origin.matches(p)||attuned(p)!=station||action!=p.getActionManager().getAction()||r.refusal(p)!=null||change.commit().moved==0)return 0;
        int place=banked?1:0;
        if(banked)for(Item product:made)if(c.receiveBankItem(product).moved!=product.getAmount()){World.addGroundItem(new Item(product),new WorldTile(p),p,true,60);place=2;}
        p.getTemporaryAttributtes().put(DELIVERY,new Delivery(r,place));
        if(save)p.sendFilteredMessage("The portable fletcher saves you "+(Native950FletchingPerks.unstrungBow(r)?"a log.":"some resources."));
        if(batches==2)p.sendFilteredMessage("The portable fletcher helps you "+(crossbow(r)?"fletch":"string")+" 2 items at once.");
        return batches;
    }
    static void bonus(Player p,Native950Production.Recipe r,int batches){if(batches>0&&r.xp>0)p.getSkills().addXp(Skills.FLETCHING,r.xp*batches*.10);if(batches==2)Native950FletchingPerks.produced(p,r);}
    public static void extraExperience(Player p,Native950Production.Recipe r,double base){if(base>0&&!excluded(r)&&attuned(p)!=null)p.getSkills().addXp(Skills.FLETCHING,base*.10);}
    static void projectExperience(Player p,double base){if(base>0&&attuned(p)!=null)p.getSkills().addXp(Skills.FLETCHING,base*.10);}
    private static boolean twiceAvailable(Player p,Item[] inputs){for(Item input:inputs){long count=0;for(Item held:p.getInventory().items.getItems())if(held!=null&&held.getId()==input.getId()&&Native950ItemState.capture(held).isEmpty())count+=held.getAmount();if(count<(long)input.getAmount()*2)return false;}return true;}
    private static Item[] scaled(Item[] rows,int n){if(n==0)return new Item[0];Item[] out=new Item[rows.length];for(int i=0;i<rows.length;i++){long amount=(long)rows[i].getAmount()*n;if(amount>Integer.MAX_VALUE)return null;out[i]=new Item(rows[i].getId(),(int)amount);}return out;}
    private static Item[] expand(Item[] rows){List<Item> out=new ArrayList<>();for(Item item:rows){if(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(item.getId()).isStackable())out.add(item);else for(int i=0;i<item.getAmount();i++){if(out.size()>=28)return null;out.add(new Item(item.getId()));}}return out.toArray(new Item[0]);}
    private static int[] ints(List<Integer> values){int[] out=new int[values.size()];for(int i=0;i<out.length;i++)out[i]=values.get(i);return out;}
    /** Crystal knife conversion follows the newly banked bow instead of replacing an older backpack bow. */
    public static Boolean convertBanked(Player p,Native950Production.Recipe r,int from,int to){
        Object value=p.getTemporaryAttributtes().get(DELIVERY);if(!(value instanceof Delivery))return null;Delivery d=(Delivery)value;if(d.recipe!=r)return null;if(d.converted||d.place==2)return false;if(d.place==0)return null;
        Item[] before=p.getBank().bankTabs[0],next=before.clone(),values=new Item[before.length];for(int i=0;i<before.length;i++)values[i]=before[i]==null?null:Native950ItemState.copy(before[i]);int source=-1,target=-1;
        for(int i=0;i<before.length;i++){Item item=before[i];if(item==null)continue;if(item.getId()==from&&item.getAmount()>0&&Native950ItemState.capture(item).isEmpty())source=i;if(item.getId()==to)target=i;}
        if(source<0||target>=0&&(!Native950ItemState.capture(before[target]).isEmpty()||before[target].getAmount()==Integer.MAX_VALUE)||target<0&&before.length>=Bank.MAX_BANK_SIZE&&before[source].getAmount()>1)return false;
        next[source]=new Item(from,before[source].getAmount()-1);int existing=target<0?0:before[target].getAmount();if(target<0&&before[source].getAmount()==1)target=source;if(target<0){target=next.length;next=Arrays.copyOf(next,target+1);}next[target]=new Item(to,existing+1);
        Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareStateCheck();
        if(!p.getControlerManager().canDeleteInventoryItem(from,1)||!p.getControlerManager().canAddInventoryItem(to,1)||p.getBank().bankTabs[0]!=before||!same(before,values)||change.commit().moved==0)return false;
        p.getBank().bankTabs=new Item[][]{next};d.converted=true;return true;
    }
    public static void converted(Player p,Native950Production.Recipe r){Object value=p.getTemporaryAttributtes().get(DELIVERY);if(value instanceof Delivery&&((Delivery)value).recipe==r)((Delivery)value).converted=true;}
    private static boolean same(Item[] actual,Item[] expected){if(actual.length!=expected.length)return false;for(int i=0;i<actual.length;i++)if(!Native950ItemState.same(actual[i],expected[i]))return false;return true;}
}
