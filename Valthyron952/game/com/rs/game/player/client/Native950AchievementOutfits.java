package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.cache.loaders.ItemDefinitions;
import java.util.*;

/** Reconstructs permanent outfit acquisition checklists from real items in player custody. */
final class Native950AchievementOutfits {
    static final int[][] SETS={
        {2275,49942,49945,49944,49941,49943},
        {2546,35978,35979,35981,35980,35982},
        {2568,38541,38542,38544,38543,38545},
        {2680,34215,34216,34218,34217,34219},
        {2790,31590,31591,31593,31592,31594},
        {2828,32357,32358,32360,32359,32361},
        {2915,37358,37359,37361,37360,37362}
    };
    static final String[] NAMES={"Master archaeologist's","Elder divination","Warped gorajan trailblazer","Fury shark","Magic golem","Infinity ethereal","Master camouflage"};
    private static Map<Integer,int[]> bindings;
    static Map<Integer,int[]> bindings(){
        if(bindings!=null)return bindings;
        Map<Integer,int[]> rows=new HashMap<Integer,int[]>();
        for(int set=0;set<SETS.length;set++){
            int[] ids=SETS[set];
            for(int step=0;step<5;step++){
                ItemDefinitions item=ItemDefinitions.getItemDefinitions(ids[step+1]);
                if(!item.getName().startsWith(NAMES[set]+" ")||item.getEquipSlot()<0
                        ||Native950AchievementDefinitions.get(ids[0]).completion.size()!=5)
                    throw new IllegalStateException("Changed achievement outfit "+ids[step+1]);
                rows.put(ids[step+1],new int[]{ids[0],step});
            }
        }
        // The charged ethereal body and legs retain ownership of their base pieces.
        for(int[] row:new int[][]{{32581,32358},{32582,32359}}){
            if(!ItemDefinitions.getItemDefinitions(row[0]).getName().equals(ItemDefinitions.getItemDefinitions(row[1]).getName()))throw new IllegalStateException("Changed ethereal outfit variant");
            rows.put(row[0],rows.get(row[1]));
        }
        bindings=Collections.unmodifiableMap(rows);return bindings;
    }
    static void publish(Player p){
        Set<Integer> held=new HashSet<Integer>();
        collect(held,p.getInventory().items.getItems());collect(held,p.getEquipment().getItems().getItems());
        for(Item[] tab:p.getBank().bankTabs)collect(held,tab);
        for(int id:held){int[] row=bindings().get(id);if(row!=null)Native950AchievementEvents.mark(p,row[0],row[1]);}
    }
    private static void collect(Set<Integer> held,Item[] items){
        if(items!=null)for(Item item:items)if(item!=null&&item.getAmount()>0&&bindings().containsKey(item.getId()))held.add(item.getId());
    }
    private Native950AchievementOutfits(){}
}
