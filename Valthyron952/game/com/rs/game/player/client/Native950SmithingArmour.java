package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;

/** The two Wiki armour plates already authored in native Forge37, with existing earned323/324 permissions. */
final class Native950SmithingArmour {
    private Native950SmithingArmour() { }
    static boolean owns(int id){return id==59086||id==60539;}
    static String refusal(Player p,int id){return Native950CraftingMasterwork.refusal(p,id==59086?323:id==60539?324:0);}
    static boolean valid(Native950SmithingAssets.Row row){
        boolean magic=row.id==59086;if(!owns(row.id)||row.gate!=(magic?5:6)||row.level!=(magic?104:99)||row.tier!=row.level
                ||row.bar!=(magic?59210:45991)||!row.masterwork||!row.single||!row.metalBank||row.xp!=10||row.progress!=2000
                ||row.quantity!=1||row.upgrade!=0||row.station!=187||row.tool!=2347||row.burial||row.set)return false;
        Map<Integer,Integer> wanted=new TreeMap<>(),actual=new TreeMap<>(),cache=new TreeMap<>();
        if(magic){wanted.put(59085,1);wanted.put(59210,10);}else{wanted.put(45991,1);wanted.put(50347,1);wanted.put(60807,1);}
        for(Native950SmithingAssets.Ingredient in:row.inputs)actual.merge(in.id,in.amount,Integer::sum);
        if(!actual.equals(wanted))return false;
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(row.id);
        if(d.getCSOpcode(2641,0)!=62||d.getCSOpcode(2646,0)!=(magic?323:324)||d.getCSOpcode(2642,0)!=62
                ||d.getCSOpcode(2647,0)!=187||d.getCSOpcode(2643,0)!=62||d.getCSOpcode(2648,0)!=186)return false;
        for(int n=0;n<10;n++){
            int id=d.getCSOpcode(2655+n,0),amount=d.getCSOpcode(2665+n,0);
            if(id>0){if(amount<1)return false;cache.merge(id==47066?row.bar:id,amount,Integer::sum);}
            if(d.getCSOpcode(2675+n,0)>0)return false;
        }
        return cache.equals(wanted);
    }
    static int begin(Player p,Native950Production.Recipe recipe,Native950SmithingAssets.Row row,int amount,boolean forge,BooleanSupplier source){
        if(amount!=1||source==null||!source.getAsBoolean())return 0;
        String why=recipe.refusal(p);if(why!=null){p.sendMessage(why);return 0;}
        WorldTile origin=new WorldTile(p);Object channel=p.getChannel(),controller=p.getControlerManager().getControler(),action=p.getActionManager().getAction();
        BooleanSupplier current=()->p.matches(origin)&&p.getChannel()==channel&&p.getControlerManager().getControler()==controller
                &&p.getActionManager().getAction()==action&&source.getAsBoolean()&&recipe.refusal(p)==null;
        Item project=Native950SmithingUnfinished.create(row.id,Native950SmithingProject.initialHeat(p,row.bar,forge));
        return Native950MetalBank.produceGuarded(p,recipe.consumed(p),new Item[]{project},current)?1:0;
    }
}
