package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementSuperheatAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static boolean done(Native950QuestTestFixture f){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,2870);}
    private static void cast(Native950QuestTestFixture f){
        if(!Native950PowersUi.mounted(f.player,1461)){Native950Abilities.attach(f.player);f.player.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950Abilities.bootstrap(f.player);Native950PowersUi.bootstrap(f.player);f.drain();}
        int src=Native950MagicSkills11Acceptance.slot(14762),dst=f.slot(47068),bag=(1473<<16)|5,hud=(1461<<16)|1;
        ByteBuf b=Unpooled.buffer(19);b.writeByte((69+f.clientCipher.getAsInt())&255);
        b.writeByte(src>>>8);b.writeByte(src+128);b.writeByte(255);b.writeByte(255);b.writeByte(255);
        b.writeByte(bag>>>8);b.writeByte(bag);b.writeByte(bag>>>24);b.writeByte(bag>>>16);b.writeShort(dst);
        b.writeByte(hud>>>8);b.writeByte(hud);b.writeByte(hud>>>24);b.writeByte(hud>>>16);b.writeMediumLE(47068);f.send(b);
        for(int i=0;i<4;i++){Native950Abilities.tick(f.player);f.run(1);}
    }
    private static WorldObject forge(){
        for(WorldObject o:World.getRegion(new WorldTile(3049,3340,0).getRegionId(),true).getAllObjects())if(Native950Smithing.forgeKind(o)==187)return o;
        throw new AssertionError("Missing native Workshop forge");
    }
    private static void run()throws Exception{
        // Six accepted boot upgrades, unrelated item, unexplained partial heat, forge mixed in, autoheater mixed in.
        for(int mode=0;mode<10;mode++){
            int product=mode<6?45779+5*mode:mode==6?45543:45779;
            Native950QuestTestFixture f=new Native950QuestTestFixture("heat-spell",new WorldTile(3040,3340,0));
            try{
                f.level(Skills.SMITHING,90);f.level(Skills.FIREMAKING,90);f.level(Skills.MAGIC,99);Native950MagicBooks.setBook(f.player,0);
                if(mode==0){
                    WorldObject anvil=null;for(WorldObject o:World.getRegion(new WorldTile(3049,3340,0).getRegionId(),true).getAllObjects())if(Native950Smithing.stationKind(o)==187){anvil=o;break;}
                    check(anvil!=null,"Actual anvil exists");f.approach(anvil);f.give(2347,1);
                    Native950Production.Recipe recipe=Native950Smithing.recipeFor(product);for(Item i:recipe.consumed())f.give(i.getId(),i.getAmount());
                    check(Native950Smithing.startStation(f.player,anvil,recipe,1),"Create boots from actual recipe materials");f.player.getActionManager().forceStop();
                }else f.player.getInventory().addItem(Native950SmithingUnfinished.create(product,mode==7?100:0));
                Native950SmithingProject project=Native950SmithingProject.of(f.player);check(project!=null,"Correct native unfinished project, mode "+mode+", product "+product);
                check(mode==7||project.heat==0,"Attempt begins cold");
                cast(f);check(project.heat==Native950SmithingProject.of(f.player).heat&&!done(f),"Missing runes leave heat and achievement unchanged");
                f.give(554,40);f.give(561,10);
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});
                cast(f);check(project.heat==Native950SmithingProject.of(f.player).heat&&!done(f),"Refused rune exchange cannot progress");f.player.getControlerManager().removeControlerWithoutCheck();
                cast(f);check(!done(f),"First spell alone cannot award");
                if(mode==8){
                    WorldObject o=forge();f.approach(o);check(f.player.getActionManager().setAction(new Native950SmithingReheat(o,187)),"Real forge starts during spell cycle");
                    f.run(1);f.player.getActionManager().forceStop();
                }
                if(mode==9){
                    project=Native950SmithingProject.of(f.player);project.heat=0;project.save(f.player);f.give(47069,1);f.give(453,5);
                    check(Native950SmithingBoosts.autoheat(f.player,project),"Actual automatic heater spends coal");project.save(f.player);
                }
                if(mode<6){f=f.relog("heat-relog");Native950MagicBooks.setBook(f.player,0);}
                for(int i=0;i<4&&Native950SmithingProject.of(f.player).heat<Native950SmithingProject.of(f.player).maximumHeat;i++)cast(f);
                project=Native950SmithingProject.of(f.player);check(project.heat==project.maximumHeat,"Actual spell heating reaches full cap, mode "+mode+", heat "+project.heat+"/"+project.maximumHeat+", "+f.messages());
                check(done(f)==(mode<6),"Only cold-to-full spell-only boots count, mode "+mode);
                if(mode==8||mode==9){
                    project.heat=0;project.save(f.player);for(int i=0;i<4;i++)cast(f);
                    check(done(f),"A later clean cycle can recover from mixed heating");
                }
                f=f.relog("heat-done");check(done(f)==(mode<6||mode>=8),"Award and denial persist correctly");
            }finally{f.close();}
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: Superheat-only boots achievement, "+checks+" paid spell, heating-history and relog checks");System.exit(0);
    }
}
