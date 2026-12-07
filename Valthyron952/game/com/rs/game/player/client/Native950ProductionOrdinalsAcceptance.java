package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Cache-derived click ordinals, including cards after inserted products and fail-closed catalogue drift. */
public final class Native950ProductionOrdinalsAcceptance {
    private static int checks;
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: exact native production ordinals "+checks+" checks");
    }
    private static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception {
        Native950ProductionUiCatalog.verify();
        for(Native950ProductionUiCatalog.Category c:Native950ProductionUiCatalog.categories()) {
            RS3ClientScriptMap map=RS3ClientScriptMap.getMap(c.id);check(map.getSize()==c.displayIds.length,"Actual row count "+c.id);
            for(int i=0;i<c.displayIds.length;i++)check(c.displayIds[i]==map.getIntValue(i),"Actual native ordinal "+c.id+":"+i);
        }
        f.clear();f.level(Skills.COOKING,120);f.give(317,2);f.give(383,2);f.give(15270,2);WorldObject range=f.station(9682);f.object(range,1);f.run(2);
        check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==6797,"Actual range opens native fish category");
        check(f.menu().selectedDisplayId()!=385,"Shark selection begins from a different card");
        select(f,6797,385);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(8);
        check(f.amount(383)==1&&f.amount(317)==2&&f.amount(15270)==2,"Correct raw shark consumed after two inserted native fish cards");
        f.object(range,1);f.run(2);select(f,6797,15272);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(8);
        check(f.amount(15270)==1&&f.amount(317)==2,"Later native rocktail card also selects exact row");
        f.clear();f.level(Skills.HERBLORE,120);
        List<Native950Production.Recipe> offered=new ArrayList<>();for(int id:new int[]{145,157,15309}){Native950Production.Recipe recipe=recipe(id);offered.add(recipe);for(Item item:recipe.consumed())f.give(item.getId(),item.getAmount());}
        f.run(2);f.menu().open("Mix potions",offered);check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==6843,"Actual native potions category");
        select(f,6843,157);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(8);check(f.amount(157)==1,"Super strength native ordinal32 insertion does not reject valid click");
        f.menu().open("Mix potions",offered);select(f,6843,15309);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(8);check(f.amount(15309)==1,"Extreme attack after both native potion insertions is selectable");
        for(int[] row:new int[][]{{64021,63938},{64029,63992}}){f.clear();Native950Production.Recipe recipe=recipe(row[0]);for(Item item:recipe.consumed())f.give(item.getId(),item.getAmount());f.run(2);f.use(recipe.consumed()[0].getId(),row[1]);check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==6843,"Previously omitted potion still opens actual item-pair native grid");select(f,6843,row[0]);f.input.walking();}
        // Corrupt the in-memory presentation copy only: raw cache bytes remain unchanged.
        Native950ProductionUiCatalog.Category c=Native950ProductionUiCatalog.byId(6843);int old=c.displayIds[33];java.lang.reflect.Field verified=Native950ProductionUiCatalog.class.getDeclaredField("verifiedStore");verified.setAccessible(true);
        try {c.displayIds[33]=121;verified.set(null,null);boolean refused=false;try{Native950ProductionUiCatalog.verify();}catch(IllegalStateException expected){refused=expected.getMessage().contains("ordinal");}check(refused,"Exact pinned bytes cannot conceal a shifted presentation array");}
        finally {c.displayIds[33]=old;verified.set(null,null);Native950ProductionUiCatalog.verify();}
    }
    private static Native950Production.Recipe recipe(int product){for(Native950Production.Recipe r:Native950Production.recipes())if(r.skill==Skills.HERBLORE&&r.produced().length>0&&r.produced()[0].getId()==product)return r;throw new AssertionError("No potion recipe "+product);}
    private static void select(Native950ProductionUiAcceptance.Fixture f,int category,int product){RS3ClientScriptMap actual=RS3ClientScriptMap.getMap(category);int ordinal=-1;for(int i=0;i<actual.getSize();i++)if(actual.getIntValue(i)==product)ordinal=i;check(ordinal>=0,"Native enum contains product");f.nativeButton(1371,22,1+4*ordinal,product);check(f.menu().selectedDisplayId()==product,"Encrypted native card selects actual product at original ordinal");}
    private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
}
