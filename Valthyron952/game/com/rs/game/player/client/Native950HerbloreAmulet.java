package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;

/** Botanist's amulet: a successful extra dose and its charge are one inventory/equipment transaction. */
public final class Native950HerbloreAmulet {
    static final int NEW=39373,USED=39375,FULL=5;
    static IntSupplier rolls=()->com.rs.utils.Utils.random(10000);
    private Native950HerbloreAmulet() { }
    static boolean amulet(int id){return id==NEW||id==USED;}
    public static boolean handles(int id,String option){return amulet(id)&&"Check charges".equalsIgnoreCase(option);}
    public static boolean pair(int a,int b){return amulet(a)&&amulet(b)&&(a==USED||b==USED);}
    static int left(Item item){
        if(item==null||item.getAmount()!=1||!amulet(item.getId())||!Native950ItemState.supported(item)
            ||item.getInventionData()!=null||item.getChargesData()!=null)return 0;
        int n=item.getCharges();return item.getId()==NEW?(n==0?FULL:0):(n>=1&&n<FULL?n:0);
    }
    static Item charged(Item original,int count){
        if(count==FULL)return new Item(NEW);if(count<1||count>=FULL)return null;
        Item next=Native950ItemState.capture(original).materialize(USED,1);next.setCharges(count);next.generateUUID();return next;
    }
    public static void verify(){
        Native950QuestPinFile.verify("/native950/herblore-amulet-950.properties");
        if(!"Botanist's amulet (new)".equals(Native950Production.name(NEW))||!"Botanist's amulet".equals(Native950Production.name(USED)))throw new IllegalStateException("Changed botanist amulet");
        for(int id:new int[]{NEW,USED})if(!"Check charges".equals(ItemDefinitions.getItemDefinitions(id).inventoryOptions[2])
            ||!"Check charges".equalsIgnoreCase(ItemDefinitions.getItemDefinitions(id).getEquipmentOptions()[1]))throw new IllegalStateException("Changed botanist amulet menu");
    }
    public static void check(Player p,Item item){if(!Native950ProteanBoosts.live(p)||item==null||!amulet(item.getId()))return;verify();int count=left(item);p.sendMessage("Your Botanist's amulet has "+count+" charge"+(count==1?"":"s")+" remaining.");}
    static int upgraded(Native950Production.Recipe recipe,Item[] outputs){
        if(recipe==null||recipe.skill!=Skills.HERBLORE||!Native950HerbloreBoosts.potion(recipe)||outputs==null||outputs.length<1||outputs[0].getAmount()!=1)return -1;
        int id=outputs[0].getId();String name=Native950Production.name(id).toLowerCase(java.util.Locale.ROOT);
        if(name.contains("unfinished")||name.contains("(unf)")||name.startsWith("mixture -"))return -1;
        Native950HerbloreDoses.Chain chain=Native950HerbloreDoses.chain(id);
        return chain!=null&&chain.vial()&&chain.cap==4&&Native950HerbloreDoses.doses(id)==3?chain.at(4):Native950HerbloreFactory.jujuFour(id);
    }
    /** -1 means ordinary mixing; 0 means refused; a positive value is the committed four-dose product. */
    static int exchange(Player p,Native950Production.Recipe recipe,Item[] inputs,Item[] outputs){
        Item worn=p.getEquipment().getItem(Equipment.SLOT_AMULET);int charges=left(worn);
        if(charges<1&&Native950HerbloreFactory.pieces(p)<3&&!Native950HerbloreSkills15Doses.any(p))return -1; // SKILLS15 herblore: regional/perk sources
        int product=upgraded(recipe,outputs);if(product<1)return -1;
        if(Native950HerbloreSkills15.bench(recipe))return -1; // SKILLS15 herblore: "The botanist's amulet and factory outfit's three-piece bonus have no effect" (Overload (3) (unfinished))
        boolean factory=Native950HerbloreFactory.pieces(p)>=3&&Native950HerbloreFactory.extraDose(p);
        // SKILLS15 herblore (Factory outfit notes): "the outfit will trigger first and the amulet will trigger last".
        boolean regional=!factory&&Native950HerbloreSkills15Doses.extraDose(p,product);
        if(!factory&&!regional&&(charges<1||rolls.getAsInt()>=500))return -1;
        verify();Native950HerbloreDoses.verifyCacheBindings();Native950Containers c=Native950Skilling.containers(p);if(c==null)return 0;
        Item[] made=outputs.clone();made[0]=new Item(product);
        Native950Containers.EquipmentChange plan=plan(c,p,inputs,expand(made));if(plan==null||plan.result.moved==0)return 0;
        if(!factory&&!regional)plan.nextEquipment[Equipment.SLOT_AMULET]=charged(worn,charges-1);
        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile tile=new WorldTile(p);
        for(Item input:inputs)if(!p.getControlerManager().canDeleteInventoryItem(input.getId(),input.getAmount()))return 0;
        for(Item output:made)if(!p.getControlerManager().canAddInventoryItem(output.getId(),output.getAmount()))return 0;
        if(!Native950ProteanBoosts.live(p)
            ||p.getControlerManager().getControler()!=controller||p.getRealChannel()!=channel||!tile.matches(p)||plan.commit().moved==0)return 0;
        p.getEquipment().refresh(Equipment.SLOT_AMULET);if(p.getAppearence()!=null)p.getAppearence().generateAppearenceData();
        if(factory||regional)p.sendFilteredMessage("You create a larger dose of potion."); // SKILLS15 herblore: APPROX (wiki silent) regional sources reuse the outfit's message
        else if(charges==1)p.sendFilteredMessage("<col=ff0000>Your Botanist's amulet crumbles to dust.</col>");
        else p.sendFilteredMessage("Your Botanist's amulet has "+(charges-1)+" charge"+(charges==2?"":"s")+" remaining.");
        return product;
    }
    private static Native950Containers.EquipmentChange plan(Native950Containers c,Player p,Item[] inputs,Item[] outputs){
        if(outputs==null)return null;Map<Integer,Integer> needed=new LinkedHashMap<>();for(Item input:inputs){long n=(long)needed.getOrDefault(input.getId(),0)+input.getAmount();if(n>Integer.MAX_VALUE)return null;needed.put(input.getId(),(int)n);}
        List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
        for(Map.Entry<Integer,Integer> entry:needed.entrySet()){int remaining=entry.getValue();for(int slot=0;slot<28&&remaining>0;slot++){
            Item held=p.getInventory().getItem(slot);if(held==null||held.getId()!=entry.getKey())continue;
            if(!Native950ItemState.supported(held)||!Native950ItemState.capture(held).isEmpty())return null;
            int n=Math.min(held.getAmount(),remaining);slots.add(slot);ids.add(held.getId());amounts.add(n);remaining-=n;
        }if(remaining!=0)return null;}
        return c.prepareItemExchange(ints(slots),ints(ids),ints(amounts),outputs);
    }
    private static Item[] expand(Item[] items){List<Item> result=new ArrayList<>();for(Item item:items){if(ItemDefinitions.getItemDefinitions(item.getId()).isStackable())result.add(item);else for(int i=0;i<item.getAmount();i++){if(result.size()>=28)return null;result.add(new Item(item.getId()));}}return result.toArray(new Item[0]);}
    private static int[] ints(List<Integer> values){int[] result=new int[values.size()];for(int i=0;i<result.length;i++)result[i]=values.get(i);return result;}
    public static boolean combine(Player p,int source,int target){
        if(!Native950ProteanBoosts.live(p)||source<0||source>=28||target<0||target>=28||source==target)return false;
        Item a=p.getInventory().getItem(source),b=p.getInventory().getItem(target);
        if(a==null||b==null||!pair(a.getId(),b.getId())||left(a)<1||left(b)<1)return false;verify();
        int total=left(a)+left(b);List<Item> outputs=new ArrayList<>();
        if(total>=FULL){outputs.add(new Item(NEW));total-=FULL;}if(total>0)outputs.add(charged(b,total));
        Native950Containers.EquipmentChange plan=Native950Skilling.containers(p).prepareItemExchange(new int[]{source,target},new int[]{a.getId(),b.getId()},new int[]{1,1},outputs.toArray(new Item[0]));
        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile tile=new WorldTile(p);
        if(!p.getControlerManager().canDeleteInventoryItem(a.getId(),1)||!p.getControlerManager().canDeleteInventoryItem(b.getId(),1))return false;
        for(Item output:outputs)if(!p.getControlerManager().canAddInventoryItem(output.getId(),1))return false;
        if(!Native950ProteanBoosts.live(p)||p.getControlerManager().getControler()!=controller||p.getRealChannel()!=channel||!tile.matches(p)||plan.commit().moved==0)return false;
        p.sendMessage("You combine the charges in your botanist's amulets.");return true;
    }
}
