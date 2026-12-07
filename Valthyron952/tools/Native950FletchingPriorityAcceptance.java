package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Wiki's 22 January 2024 selection priorities through actual native workstation inputs. */
public final class Native950FletchingPriorityAcceptance {
    static int checks;
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: native Fletching selection priorities "+checks+" checks");
    }
    static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception{
        f.level(Skills.FLETCHING,110);f.level(Skills.FIREMAKING,99);
        Native950PortableFletcher.rolls=()->100;
        try{
            for(int stationId:new int[]{106598,125717,125718,131892,131893}){
                WorldObject station=f.station(stationId);boolean portable=stationId==106598;
                f.clear();f.give(946,1);f.give(34528,5);f.give(1511,3);f.run(2);f.object(station,portable?1:3);f.run(4);
                check(f.menu().isNativeOpen(),"Fletch opens native Make-X at "+stationId);
                check(f.menu().currentCategoryId()==6947,"Ordinary logs take precedence over protean logs at "+stationId);
                select(f,50);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(10);
                check(f.amount(50)==1&&f.amount(1511)==2&&f.amount(34528)==5,"Native ordinary card consumes only requested ordinary logs at "+stationId);
                if(!portable){
                    f.run(2);f.useObject(34528,f.slot(34528),(1473<<16)|5,station);f.run(5);
                    check(f.menu().isNativeOpen()&&f.menu().selectedDisplayId()==34529,"Explicit protean-on-workbench keeps its input even beside ordinary logs at "+stationId);
                }

                f.clear();f.give(946,1);f.give(34528,5);f.run(2);f.object(station,portable?1:3);f.run(4);
                check(f.menu().isNativeOpen()&&f.menu().selectedDisplayId()==34529,"Protean-only inventory opens exact stable native proxy at "+stationId);
                f.nativeButton(1371,20,0,-1);double before=f.xp(Skills.FLETCHING);f.response(1370,30);f.run(9);
                check(f.amount(34528)==4&&f.xp(Skills.FLETCHING)>before,"One native protean action completes at "+stationId);
                if(!portable){
                    f.clear();f.give(946,1);f.give(34528,2);f.run(2);f.object(station,1);f.run(4);
                    check(f.menu().isNativeOpen()&&f.menu().selectedDisplayId()==34529,"Use infers the protean screen from a protean-only inventory at "+stationId);
                }

                f.clear();f.give(52,60);f.give(314,60);f.run(2);f.object(station,2);f.run(4);
                check(f.menu().isNativeOpen()&&Native950ProductionUiCatalog.outputId(f.menu().selectedDisplayId())==53,"Ammo includes feathering headless shafts at "+stationId);
                f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(6);
                check(f.amount(53)==15&&f.amount(52)==45&&f.amount(314)==45,"Native headless-shaft batch commits original materials at "+stationId);

                f.clear();f.give(52,60);f.give(314,60);f.give(53,60);f.give(39,60);f.run(2);f.object(station,2);f.run(4);
                check(f.menu().isNativeOpen()&&Native950ProductionUiCatalog.outputId(f.menu().selectedDisplayId())==882,"Ammo prioritises tipping over feathering at "+stationId);
                f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(6);
                check(f.amount(882)==15&&f.amount(52)==60&&f.amount(314)==60&&f.amount(53)==45,"Tipping leaves shaft/feather materials untouched at "+stationId);
            }
            WorldObject station=f.station(131892);
            Native950Production.Recipe imbue=null,tip=null;
            for(Native950Production.Recipe r:Native950FletchingRecipes.rows()){
                if(r.usesInput(53038)&&imbue==null)imbue=r;
                if(r.produced().length==1&&r.produced()[0].getId()==53038)tip=r;
            }
            check(imbue!=null&&tip!=null,"Actual pinned recipes expose dinarrow tipping and anima infusion");
            f.clear();supply(f,tip,4);supply(f,imbue,4);f.run(2);f.object(station,2);f.run(4);
            check(f.menu().isNativeOpen()&&Native950ProductionUiCatalog.outputId(f.menu().selectedDisplayId())==imbue.produced()[0].getId(),"Workbench Ammo prioritises imbuing over tipping dinarrows");
            f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(12);
            check(f.amount(imbue.produced()[0].getId())==imbue.produced()[0].getAmount(),"Actual imbuing card completes one requested batch");
            for(Item material:tip.consumed())check(f.amount(material.getId())==material.getAmount()*4,"Imbuing does not consume tipping input "+material.getId());

            f.clear();f.give(946,1);f.give(56649,3);f.run(2);f.object(station,3);f.run(4);
            check(f.menu().isNativeOpen()&&f.menu().selectedDisplayId()==56650,"Workbench admits the actual unstable protean card");
            f.nativeButton(1371,20,1,-1);double xp=f.xp(Skills.FLETCHING);
            World.removeObject(station);WorldObject replacement=new WorldObject(station);World.spawnObject(replacement);f.stations.add(replacement);
            f.response(1370,30);f.run(10);
            check(f.amount(56649)==3&&f.xp(Skills.FLETCHING)==xp,"Replacing the station while native selector is open cancels without debit");
            f.object(replacement,3);f.run(4);f.nativeButton(1371,20,1,-1);f.response(1370,30);f.run(8);
            check(f.amount(56649)==2,"First unstable workbench action commits once");xp=f.xp(Skills.FLETCHING);
            World.removeObject(replacement);WorldObject third=new WorldObject(replacement);World.spawnObject(third);f.stations.add(third);f.run(12);
            check(f.amount(56649)==2&&f.xp(Skills.FLETCHING)==xp,"Replacing station during work stops the remaining queue without another award");
            f.clear();f.give(946,1);f.give(56649,2);f.run(2);f.object(third,3);f.run(4);f.nativeButton(1371,20,9999,-1);
            check(f.menu().selectedQuantity()==2,"Forged workbench quantity cannot exceed available proteans");
            f.input.walking();f.response(1370,30);f.run(12);check(f.amount(56649)==2,"Walking invalidates deferred native workbench Make");
        }finally{Native950PortableFletcher.rolls=()->com.rs.utils.Utils.random(100);}
    }
    static void supply(Native950ProductionUiAcceptance.Fixture f,Native950Production.Recipe r,int n){for(Item item:r.consumed())f.give(item.getId(),item.getAmount()*n);for(int tool:r.tools())if(f.amount(tool)==0)f.give(tool,1);}
    static void select(Native950ProductionUiAcceptance.Fixture f,int output){Native950ProductionUiCatalog.Category c=Native950ProductionUiCatalog.byId(f.menu().currentCategoryId());for(int i=0;i<c.displayIds.length;i++)if(Native950ProductionUiCatalog.outputId(c.displayIds[i])==output){f.nativeButton(1371,22,1+4*i,c.displayIds[i]);return;}throw new AssertionError("Missing native product "+output);}
    static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
}
