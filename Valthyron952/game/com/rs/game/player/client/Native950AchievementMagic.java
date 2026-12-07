package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;

/** Successful spell receipts: checklist order is pinned to the paired achievement cache. */
final class Native950AchievementMagic {
    static void teleported(Player p,int spell){
        int task;
        switch(spell){
            case 14768:task=476;break;
            case 14833:task=491;break;
            case 14773:task=497;break;
            case 14756:task=826;break;
            case 14753:task=967;break;
            default:return;
        }
        Native950AchievementEvents.mark(p,task,0);
    }
    /** Successful spell conversion beside the cache-950 Falador furnace, south of Cassie's shop. */
    static void strung(Player p){
        if(p.getPlane()!=0||!Native950AchievementCrafting.area(p,2972,3365,2981,3372,0))return;
        com.rs.game.WorldObject furnace=com.rs.game.World.getObject(new com.rs.game.WorldTile(2976,3368,0));
        if(furnace!=null&&furnace.getId()==113261&&Native950Smelting.inReach(p,furnace))Native950AchievementEvents.mark(p,694,0);
    }
    static final int[] PRODUCTS={9236,41623,9237,41625,9238,41626,9239,41628,9240,41624,9241,41627,9242,41629,9243,41630,9244,41631,9245,41632,31881,41633};
    static void enchanted(Player p,Item[] inputs,int product){
        if(inputs==null)return;
        for(int step=0;step<PRODUCTS.length;step++)if(PRODUCTS[step]==product){
            boolean base=false;
            for(Item input:inputs)if(input!=null&&input.getAmount()>0){
                Native950MagicUtility.BoltRow row=Native950MagicUtility.bolt(input.getId());
                if(row!=null&&row.product==product)base=true;
            }
            if(!base)return;
            Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(2693).completion.get(step);
            if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT_BITS||c.ids[0]!=42453||c.shift!=step)throw new IllegalStateException("Bolt achievement binding changed");
            Native950AchievementEvents.mark(p,2693,step);return;
        }
    }
    private Native950AchievementMagic(){}
}
