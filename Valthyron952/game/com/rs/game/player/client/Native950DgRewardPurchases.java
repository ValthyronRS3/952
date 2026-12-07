package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.function.BooleanSupplier;

/** Earned Daemonheim blueprint purchases. Discovery is a separate Invention action. */
final class Native950DgRewardPurchases {
    static final int TAG=207;
    static final int[] PROJECTS={137,138,142,143,144}, ROWS={40516,40972,37198,37196,37197};
    static final int[] BITS={41043,41064,34064,34062,34063};
    private Native950DgRewardPurchases(){}
    static int index(int project){for(int i=0;i<PROJECTS.length;i++)if(PROJECTS[i]==project)return i;return -1;}
    static int project(int row){for(int i=0;i<ROWS.length;i++)if(ROWS[i]==row)return PROJECTS[i];return -1;}
    static int mask(Player p){byte[] b=Native950FeatureState.stored(p).get(TAG);return b==null?0:b.length==2&&b[0]==1&&(b[1]&~31)==0?b[1]:-1;}
    static boolean purchased(Player p,int project){int i=index(project),m=mask(p);return i>=0&&m>=0&&(m&(1<<i))!=0;}
    static boolean owned(Player p,int project){return purchased(p,project)||index(project)>=0&&Native950InventionDiscovery.discoveredId(p,project);}
    static boolean eligible(Player p,int project){return index(project)>=0&&(project==137||project==138
        ?project==137||p.getSkills().getLevelForXp(Skills.INVENTION)>=20&&p.getSkills().getLevelForXp(Skills.DUNGEONEERING)>=80
        :p.getSkills().getLevelForXp(Skills.INVENTION)>=88);}
    static int price(Player p,int project){int cost=project==137?200000:100000;return Native950DgRewardsShop.warpedDiscount(p)?cost*93/100:cost;}
    static boolean buy(Player p,int project,BooleanSupplier current){
        int i=index(project),m=mask(p);if(i<0||m<0||owned(p,project)||!eligible(p,project)||!current.getAsBoolean())return false;
        int tokens=Native950Dungeoneering.tokens(p),cost=price(p,project);if(tokens<cost)return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950Containers.EquipmentChange prepared=c.prepareStateCheck();if(prepared.result.moved==0)return false;
        Native950FeatureState before=Native950FeatureState.stored(p),after;
        try{after=before.with(TAG,new byte[]{1,(byte)(m|1<<i)});}catch(IllegalArgumentException full){p.sendMessage("Your saved reward data has no room for this unlock.");return false;}
        if(!current.getAsBoolean()||Native950FeatureState.stored(p)!=before||Native950Skilling.containers(p)!=c
            ||Native950Dungeoneering.tokens(p)!=tokens||price(p,project)!=cost||!eligible(p,project)||prepared.commit().moved==0)return false;
        if(!Native950Dungeoneering.changeTokens(p,-cost))throw new IllegalStateException("Validated blueprint token debit failed");
        after.commit(p);publish(p);p.sendMessage("You can now discover this blueprint at an inventor's workbench.");return true;
    }
    static void publish(Player p){for(int i=0;i<PROJECTS.length;i++)Native950ArchaeologyUi.varbit(p,BITS[i],owned(p,PROJECTS[i])?1:0);}
}
