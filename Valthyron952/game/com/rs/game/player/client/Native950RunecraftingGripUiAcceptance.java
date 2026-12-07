package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Native Make-X after the Wiki-authored staff choice, including bounded quantity and stale source refusal. */
public final class Native950RunecraftingGripUiAcceptance {
    static int checks;
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: Runecrafting staff grip native UI "+checks+" checks");
    }
    static void run(Native950ProductionUiAcceptance.Fixture f){
        f.level(Skills.RUNECRAFTING,110);WorldObject altar=f.station(2480);
        setup(f,altar,20);check(f.player.getDialogueManager().hasDialogue(),"Item-on-altar opens genuine Wiki choice");
        f.response(1188,13);check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==7925&&f.menu().selectedDisplayId()==58482,"Craft choice opens actual masterwork Runecrafting card");
        check(f.menu().maximumQuantity()==2,"Ten staves per requested grip");f.run(10);check(f.amount(58482)==0&&f.amount(58494)==20,"Opening Make-X does not start production");
        f.nativeButton(1371,20,0,-1);double before=f.xp(Skills.RUNECRAFTING);f.response(1370,30);
        f.run(4);check(f.amount(58482)==0,"No early grip before five ticks");f.run(1);check(f.amount(58482)==1&&f.amount(58494)==10,"One selected grip after five ticks");
        f.run(20);check(f.amount(58482)==1&&f.amount(58494)==10&&f.xp(Skills.RUNECRAFTING)>before,"Requested one stops despite ten spare staves");
        f.response(1370,30);f.run(10);check(f.amount(58482)==1,"Stale Make cannot restart production");
        setup(f,altar,20);f.response(1188,13);f.nativeButton(1371,20,1,-1);f.response(1370,30);f.run(20);check(f.amount(58482)==2&&f.amount(58494)==0,"Requested two produces exactly two grips");
        setup(f,altar,20);f.response(1188,13);f.nativeButton(1370,32,-1,-1);f.response(1370,30);f.run(10);check(f.amount(58482)==0&&f.amount(58494)==20,"Native close preserves materials");
        setup(f,altar,20);f.response(1188,13);f.input.walking();f.response(1370,30);f.run(10);check(f.amount(58482)==0,"Walking cancels pending Make");
        setup(f,altar,20);f.response(1188,13);int slot=f.slot(58494);f.player.getInventory().items.set(slot,new Item(58494,1));f.response(1370,30);f.run(10);check(f.amount(58482)==0&&f.amount(58494)==20,"Equal-copy input replacement invalidates pending source");
        setup(f,altar,20);f.response(1188,13);f.level(Skills.RUNECRAFTING,109);f.response(1370,30);f.run(10);check(f.amount(58482)==0,"Level drain before Make refuses");f.level(Skills.RUNECRAFTING,110);
        setup(f,altar,20);f.response(1188,13);f.nativeButton(1371,22,1,58476);check(f.menu().selectedDisplayId()==58482,"Unauthorised sibling recipe remains disabled");
        f.nativeButton(1371,20,999,-1);check(f.menu().selectedQuantity()==2,"Forged quantity remains bounded");
        World.removeObject(altar);WorldObject replacement=new WorldObject(altar);World.spawnObject(replacement);f.stations.add(replacement);f.response(1370,30);f.run(10);check(f.amount(58482)==0,"Replaced altar invalidates pending Make");altar=replacement;
        setup(f,altar,20);f.player.getInventory().items.set(f.slot(58494),new Item(58494,1));f.response(1188,13);check(!f.menu().isNativeOpen(),"Stale genuine-dialogue source cannot open Make-X");
        setup(f,altar,10);f.give(7936,10);f.run(2);f.useObject(58494,f.slot(58494),(1473<<16)|5,altar);f.run(2);f.response(1188,8);f.run(3);
        check(f.amount(58493)==1&&f.amount(58494)==9,"Genuine Imbue choice retains eternal weapon action");
        setup(f,altar,20);f.response(1188,13);f.response(1370,30);f.level(Skills.RUNECRAFTING,109);f.run(10);check(f.amount(58482)==0&&f.amount(58494)==20,"Level drain during the five-tick action preserves inputs");f.level(Skills.RUNECRAFTING,110);
        for(int mode=0;mode<6;mode++){
            f.clear();final int m=mode;
            f.player.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}
                public boolean canDeleteInventoryItem(int id,int n){if(id==58494&&m==4)player.getActionManager().forceStop();if(id==58494&&m==5)player.getActionManager().setAction(new Replacement());return true;}
                public boolean canAddInventoryItem(int id,int n){if(id!=58482)return true;if(m==0)return false;if(m==1)player.getInventory().items.set(f.slot(58494),new Item(58494,1));if(m==2)player.getSkills().setLevelWithoutRefresh(Skills.RUNECRAFTING,109);if(m==3)player.getActionManager().setAction(new Replacement());return true;}
            });
            setup(f,altar,20);f.response(1188,13);double xp=f.xp(Skills.RUNECRAFTING);f.response(1370,30);f.run(6);
            check(f.amount(58482)==0&&f.amount(58494)==20&&f.xp(Skills.RUNECRAFTING)==xp,"Controller callback refuses obsolete production "+mode);
            if(mode==3||mode==5)check(f.player.getActionManager().getAction() instanceof Replacement,"Old action preserves replacement action "+mode);
            f.player.getControlerManager().removeControlerWithoutCheck();f.level(Skills.RUNECRAFTING,110);
        }
    }
    static final class Replacement extends com.rs.game.player.actions.Action {
        public boolean start(com.rs.game.player.Player p){return true;}public boolean process(com.rs.game.player.Player p){return true;}
        public int processWithDelay(com.rs.game.player.Player p){return 100;}public void stop(com.rs.game.player.Player p){}
    }
    static void setup(Native950ProductionUiAcceptance.Fixture f,WorldObject altar,int count){f.clear();f.give(58494,count);f.run(2);f.useObject(58494,f.slot(58494),(1473<<16)|5,altar);f.run(2);}
    static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
}
