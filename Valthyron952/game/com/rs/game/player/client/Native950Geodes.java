package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.actions.Action;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;

/**
 * Geodes (RS3 wiki "Geode", "Sedimentary geode", "Igneous geode", "Metamorphic geode"). A geode may drop with each
 * ore gained; sedimentary below Mining 60 rocks, igneous at and above, with a 1 % metamorphic replacement.
 * Main contents follow wiki Metamorphic geode37173150; the host statue system is still absent.
 */
public final class Native950Geodes {

    private static final int METAMORPHIC = 44818;
    static IntUnaryOperator random=com.rs.utils.Utils::random;
    private static final Object PENDING=new Object();

    private Native950Geodes() { }

    public static boolean handles(int itemId, String option) {
        return option != null && Native950MiningData.isGeode(itemId)
                && ("Open".equalsIgnoreCase(option) || "Open-all".equalsIgnoreCase(option));
    }

    /** The insignia's bonus occupies its own slice of the roll, so only an additional geode spends a charge. */
    static final class Roll {
        final int item; final boolean insignia;
        Roll(int item,boolean insignia){this.item=item;this.insignia=insignia;}
    }
    static Roll result(Player player,Native950MiningData.Rock row,int sample,double metamorphicSample){
        int base=row.geodePercent(player.getSkills().getLevel(Skills.MINING));
        if(base<=0 || sample<0 || sample>=100 || metamorphicSample<0 || metamorphicSample>=100)return new Roll(-1,false);
        int insignia=Native950CollectorsInsignia.geodePercent(player);
        int ordinary=base+Native950MiningBoosts.geodePercent(player)-insignia+Native950PofPerks.livingMountain(player);
        if(sample>=ordinary+insignia)return new Roll(-1,false);
        int geode=row.geodeItem();
        if(geode==44817 && metamorphicSample<Native950MiningBoosts.metamorphicPercent(player))geode=METAMORPHIC;
        if(!Native950SkillSettings.geodeAllowed(player,geode)||Native950Mining.itemEntry(geode)==null)return new Roll(-1,false);
        return new Roll(geode,sample>=ordinary && Native950CollectorsInsignia.charged(player));
    }
    /** Pure outcome retained for callers that only inspect the roll. */
    public static int roll(Player player,Native950MiningData.Rock row){
        return result(player,row,random.applyAsInt(100),random.applyAsInt(200)/2D).item;
    }
    /** Commit a received geode before spending a charge; a full backpack cannot consume a benefit. */
    public static int award(Player player,Native950MiningData.Rock row){
        return award(player,result(player,row,random.applyAsInt(100),random.applyAsInt(200)/2D));
    }
    static int award(Player player,Roll roll){
        if(roll.item<0||!Native950Skilling.giveItem(player,roll.item,1))return -1;
        if(roll.insignia)Native950CollectorsInsignia.spend(player);
        return roll.item;
    }
    /** Open-all visits all three mining geode types, one every two ticks, replacing the mining action. */
    public static void item(Player player, int slot, int itemId, String option) {
        if (!handles(itemId, option) || player == null || !player.isNative950()) return;
        if(slot<0||slot>=28||player.getInventory().getItem(slot)==null||player.getInventory().getItem(slot).getId()!=itemId)return;
        if("Open".equalsIgnoreCase(option)){open(player,slot,itemId,()->true);return;}
        player.getActionManager().setAction(new Action(){
            final WorldTile origin=new WorldTile(player);final Object channel=player.getRealChannel();Native950Containers.Snapshot expected;
            public boolean start(Player p){expected=Native950Skilling.containers(p).inventorySnapshot().detachedCopy();return process(p);}
            public boolean process(Player p){return Native950RunePouches.live(p)&&p.getRealChannel()==channel&&origin.matches(p)&&expected.same(Native950Skilling.containers(p).inventorySnapshot());}
            public int processWithDelay(Player p){if(!process(p))return -1;int at=first(p);if(at<0)return -1;int id=p.getInventory().getItem(at).getId();if(!open(p,at,id,()->process(p)))return -1;expected=Native950Skilling.containers(p).inventorySnapshot().detachedCopy();return first(p)>=0?1:-1;}
            public void stop(Player p){}
        });
    }
    static int first(Player p){for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);if(item!=null&&Native950MiningData.isGeode(item.getId())&&Native950Nexus.ordinary(item))return i;}return -1;}
    static Native950MiningData.Drop row(int id,int sample){List<Native950MiningData.Drop> rows=Native950MiningData.geodeRows(id);int total=0;for(Native950MiningData.Drop d:rows)total+=d.weight;if(sample<0||sample>=total)throw new IllegalArgumentException("Geode roll");for(Native950MiningData.Drop d:rows){if(sample<d.weight)return d;sample-=d.weight;}throw new IllegalStateException();}
    static Item reward(Player p,int id){int total=0;for(Native950MiningData.Drop d:Native950MiningData.geodeRows(id))total+=d.weight;Native950MiningData.Drop d=row(id,random.applyAsInt(total));int out=d.itemId==28547?Native950CrystalGeodes.fragment(p):d.itemId;return new Item(out,d.minAmount+(d.maxAmount==d.minAmount?0:random.applyAsInt(d.maxAmount-d.minAmount+1)));}
    @SuppressWarnings("unchecked") static Map<Item,Item> pending(Player p){Object value=p.getTemporaryAttributtes().get(PENDING);if(value instanceof Map)return (Map<Item,Item>)value;Map<Item,Item> out=new IdentityHashMap<>();p.getTemporaryAttributtes().put(PENDING,out);return out;}
    /** One exact source and its cached reward commit together; a refused delivery cannot reroll. */
    static boolean open(Player p,int slot,int id,BooleanSupplier available){
        if(!Native950RunePouches.live(p)||slot<0||slot>=28||!available.getAsBoolean()||!Native950MiningData.isGeode(id))return false;
        Item source=p.getInventory().getItem(slot);if(source==null||source.getId()!=id||!Native950Nexus.ordinary(source))return false;
        Map<Item,Item> outcomes=pending(p);Set<Item> held=Collections.newSetFromMap(new IdentityHashMap<Item,Boolean>());Collections.addAll(held,p.getInventory().items.getItems());outcomes.keySet().retainAll(held);
        Item output=outcomes.get(source);if(output==null){output=reward(p,id);outcomes.put(source,output);}Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950Containers.EquipmentChange plan=c.prepareItemExchange(new int[]{slot},new int[]{id},new int[]{1},new Item[]{output});Native950FeatureState before=Native950FeatureState.stored(p);
        if(!Native950GraceOfTheElves.commit(p,plan,before,before,new Item[]{new Item(id)},new Item[]{output},()->available.getAsBoolean()&&p.getInventory().getItem(slot)==source,()->{})){p.sendMessage("You cannot receive that geode's contents right now.");return false;}
        outcomes.remove(source);Native950AncientEffigies.observe(p);Native950LeaguesGlobal.geode(p,id);p.sendMessage("You crack open the geode and find "+output.getAmount()+" x "+Native950Production.name(output.getId())+".");return true;
    }
}
