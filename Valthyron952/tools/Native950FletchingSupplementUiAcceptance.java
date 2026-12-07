package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Remaining native Fletching cards through their actual backpack menu operations. */
public final class Native950FletchingSupplementUiAcceptance {
    private static int checks;
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: native Fletching supplemental UI "+checks+" checks");
    }
    private static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception {
        java.lang.reflect.Method match=Native950ProductionMenu.class.getDeclaredMethod("match",Native950ProductionMenu.Choice.class,int.class);match.setAccessible(true);
        for(Native950Production.Recipe r:Native950FletchingRecipes.rows()){boolean found=false;for(Native950ProductionUiCatalog.Category c:Native950ProductionUiCatalog.forProduct(r.produced()[0].getId()))for(int display:c.displayIds)if((Integer)match.invoke(null,new Native950ProductionMenu.Choice(r,n->{}),display)>=0)found=true;check(found,"Native category admits Fletching recipe "+r.label);}
        f.level(Skills.FLETCHING,99);
        for(int[] row:new int[][]{{52497,52495,6561,100,1000},{53332,53338,6627,1,2000},{53306,53357,11981,15,2000}}) {
            f.clear();Native950Production.Recipe recipe=recipe(row[1]);for(Item input:recipe.consumed())f.give(input.getId(),input.getAmount());f.run(2);
            double before=f.xp(Skills.FLETCHING);f.button(row[0],1);
            check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==row[2],"Actual cache backpack option opens genuine category "+row[0]);
            int ordinal=ordinal(row[2],row[1]);f.nativeButton(1371,22,1+4*ordinal,row[1]);
            check(f.menu().selectedDisplayId()==row[1]&&f.menu().maximumQuantity()==1,"Native product selected with exact material bound");
            f.nativeButton(1371,22,1+4*ordinal,59038);check(f.menu().selectedDisplayId()==row[1],"Forged item claim cannot change offered product");
            f.response(1370,30);f.run(12);
            check(f.amount(row[1])==1&&f.amount(row[0])==0,"Native Make commits exact recipe inputs and real output");
            check(f.xp(Skills.FLETCHING)-before==row[4],"Original Fletching experience unchanged");
            f.response(1370,30);f.run(8);check(f.amount(row[1])==1,"Stale native Make cannot duplicate product");
        }
        f.clear();f.give(52497,200);f.run(2);f.button(52497,1);check(f.menu().maximumQuantity()==2,"Fragment Repair exposes two exact quivers");
        f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(12);check(f.amount(52495)==1&&f.amount(52497)==100,"Requested one quiver retains remaining100 fragments");
        f.clear();f.give(52497,100);f.run(2);f.button(52497,1);f.input.walking();f.response(1370,30);f.run(12);
        check(f.amount(52497)==100&&f.amount(52495)==0,"Cancelled Repair cannot submit stale Make");
        f.clear();f.give(53306,15);f.give(29863,10);f.run(2);f.button(53306,1);check(f.menu().isNativeOpen()&&f.menu().maximumQuantity()==0,"Missing chaos stars keep real Combine card unavailable");
        f.response(1370,30);f.run(10);check(f.amount(53306)==15&&f.amount(29863)==10&&f.amount(53357)==0,"Missing material refusal preserves other components");
        f.clear();f.level(Skills.FLETCHING,98);f.give(52497,100);f.run(2);f.button(52497,1);f.response(1370,30);f.run(10);
        check(f.amount(52497)==100&&f.amount(52495)==0,"Native preview and execution preserve level99 requirement");
        f.clear();f.level(Skills.FLETCHING,1);f.give(47942,1);f.give(946,1);f.run(2);
        f.menu().open("Wooden spears",Collections.singletonList(recipe(47944)));
        check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==15266,"Existing generic wooden-spear recipe has exact native category");
        f.input.walking();
        check(Native950Production.inventoryRecipes(52497,"Combine").isEmpty()&&Native950Production.inventoryRecipes(53306,"Repair").isEmpty(),"Admissions are limited to exact cache options");
    }
    private static Native950Production.Recipe recipe(int output){for(Native950Production.Recipe r:Native950FletchingRecipes.rows())if(r.produced()[0].getId()==output)return r;throw new AssertionError("No existing recipe "+output);}
    private static int ordinal(int category,int product){int[] ids=Native950ProductionUiCatalog.byId(category).displayIds;for(int i=0;i<ids.length;i++)if(ids[i]==product)return i;throw new AssertionError("No native card");}
    private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
}
