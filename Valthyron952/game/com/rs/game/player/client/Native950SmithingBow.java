package com.rs.game.player.client;
import com.rs.cache.loaders.ItemDefinitions;
import java.util.*;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.function.BooleanSupplier;
/** The seven bow forge products, verified against Wiki ingredients and actual native15070 ordinals. */
final class Native950SmithingBow {
    private Native950SmithingBow() { }
    static final int[][] ROWS={
        {58112,10000,58150,2,58115,2,58129,1},{58115,5000,45991,1,2357,2},
        {58118,5000,45991,1,2357,2},{58127,7500,45991,1,2357,2},
        {58129,5000,58128,1,58122,1,58126,1},{58146,7500,45991,1,2357,2},
        {58150,5000,58149,1,58146,1,46003,10}};
    static boolean valid(Native950SmithingAssets.Row row){
        int[] expected=null;for(int[] r:ROWS)if(r[0]==row.id)expected=r;
        if(expected==null||row.gate!=4||!row.masterwork||!row.single||row.bar!=45991||row.tier!=99||row.level!=99
                ||row.xp!=10||row.progress!=expected[1]||row.quantity!=1||row.tool!=2347||row.upgrade!=0)return false;
        Map<Integer,Integer> actual=new TreeMap<>(),wanted=new TreeMap<>();
        for(Native950SmithingAssets.Ingredient i:row.inputs)actual.merge(i.id,i.amount,Integer::sum);
        for(int n=2;n<expected.length;n+=2)wanted.put(expected[n],expected[n+1]);if(!actual.equals(wanted))return false;
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(row.id);
        if(d.getCSOpcode(2641,0)!=62||d.getCSOpcode(2646,0)!=321||d.getCSOpcode(2642,0)!=62||d.getCSOpcode(2647,0)!=187||d.getCSOpcode(2643,0)!=62||d.getCSOpcode(2648,0)!=186)return false;
        int anonymous=0;
        for(int n=0;n<10;n++){
            int id=d.getCSOpcode(2655+n,0),amount=d.getCSOpcode(2665+n,0);
            if(id==47066)anonymous+=amount;else if(id>0){Integer value=wanted.remove(id);if(value==null||value!=amount)return false;}
            if(d.getCSOpcode(2675+n,0)>0)return false;
        }
        int remaining=0;for(int n:wanted.values())remaining+=n;
        return remaining==anonymous&&row.metalBank==(anonymous>0);
    }
    static int begin(Player p,Native950Production.Recipe recipe,Native950SmithingAssets.Row row,int amount,boolean forge,BooleanSupplier source){
        if(amount!=1||source==null||!source.getAsBoolean())return 0;
        String refusal=recipe.refusal(p);if(refusal!=null){p.sendMessage(refusal);return 0;}
        final WorldTile origin=new WorldTile(p);final Object channel=p.getChannel(),controller=p.getControlerManager().getControler(),action=p.getActionManager().getAction();
        BooleanSupplier current=()->p.matches(origin)&&p.getChannel()==channel&&p.getControlerManager().getControler()==controller
                &&p.getActionManager().getAction()==action&&source.getAsBoolean()&&recipe.refusal(p)==null;
        Item output=new Item(Native950SmithingUnfinished.ID,1);
        Native950SmithingUnfinished.stamp(output,row.id,Native950SmithingProject.initialHeat(p,row.bar,forge));
        return Native950MetalBank.produceGuarded(p,recipe.consumed(p),new Item[]{output},current)?1:0;
    }

}
