package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual Craft/item-on-item and native Make-X packets, bounded five-tick exchanges and hostile callback checks. */
public final class Native950RunecraftingBowAcceptance {
    static int checks;
    static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    static void earned(Player p,boolean yes){Native950FeatureState.put(p,205,Native950FletchingMasterwork.encode(yes?Native950FletchingMasterwork.ALL:0));}
    static void setup(Native950ProductionUiAcceptance.Fixture f,int essence,int count){
        f.player.getControlerManager().removeControlerWithoutCheck();f.clear();earned(f.player,true);f.level(Skills.RUNECRAFTING,90);
        f.give(essence,count*2);f.give(1607,count);f.run(2);
    }
    static void opened(Native950ProductionUiAcceptance.Fixture f,int output,int maximum){
        check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==6539,"Actual masterwork component Make-X category");
        check(f.menu().selectedDisplayId()==output&&f.menu().maximumQuantity()==maximum,"Exact selected Runecrafting card and quantity");
        check(!f.player.getDialogueManager().hasDialogue(),"No skill-choice dialogue substitute");
    }
    static void make(Native950ProductionUiAcceptance.Fixture f,int amount){f.nativeButton(1371,20,amount-1,-1);f.response(1370,30);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: masterwork bow Runecrafting native UI "+checks+" checks");
    }
    static void run(Native950ProductionUiAcceptance.Fixture f){
        Native950RunecraftingBow.verify();
        for(int[] row:Native950RunecraftingBow.ROWS){int essence=row[0],output=row[1];
            setup(f,essence,3);double before=f.xp(Skills.RUNECRAFTING),magic=f.xp(Skills.MAGIC);f.button(essence,1);opened(f,output,3);
            f.run(10);check(f.amount(output)==0&&f.amount(essence)==6,"Opening Craft does not consume or produce");
            f.nativeButton(1370,30,-1,-1);check(f.menu().isNativeOpen(),"Wrong ordinary button cannot activate Make");
            f.response(1188,8);check(f.menu().isNativeOpen(),"Legacy dialogue response cannot activate Make");
            make(f,2);f.run(4);check(f.amount(output)==0&&f.xp(Skills.RUNECRAFTING)==before,"No output/XP before fifth tick");
            f.run(1);check(f.amount(output)==1&&f.amount(essence)==4&&f.amount(1607)==2,"Fifth tick consumes exact two essence plus sapphire");
            double one=f.xp(Skills.RUNECRAFTING)-before;check(one==10&&f.xp(Skills.MAGIC)==magic,"Creation awards exactly10 Runecrafting XP, not later Magic XP");
            check(Native950ItemState.capture(f.player.getInventory().getItem(f.slot(output))).isEmpty(),"Ordinary unimbued output has no Magic-stage progress");
            f.run(4);check(f.amount(output)==1,"Second output waits another full five ticks");f.run(1);
            check(f.amount(output)==2&&f.amount(essence)==2&&f.amount(1607)==1,"Second requested product consumes exact materials");
            check(Math.abs((f.xp(Skills.RUNECRAFTING)-before)-2*one)<0.001,"Each product gives one equal XP award");
            f.run(15);f.response(1370,30);f.run(10);check(f.amount(output)==2&&f.amount(essence)==2,"Bounded quantity and stale Make cannot consume spare materials");
            setup(f,essence,1);f.use(essence,1607);opened(f,output,1);make(f,1);f.run(5);check(f.amount(output)==1,"Essence used on sapphire works without an altar");
            setup(f,essence,1);f.use(1607,essence);opened(f,output,1);make(f,1);f.run(5);check(f.amount(output)==1,"Reverse item-on-item route works");
            setup(f,essence,1);f.button(essence,1);f.nativeButton(1370,32,-1,-1);make(f,1);f.run(7);check(f.amount(output)==0&&f.amount(essence)==2,"Native close preserves materials");
            setup(f,essence,1);f.button(essence,1);f.input.walking();make(f,1);f.run(7);check(f.amount(output)==0,"Walking cancels selection");
            setup(f,essence,1);f.button(essence,1);f.player.getInventory().items.set(f.slot(essence),new Item(essence));make(f,1);f.run(7);check(f.amount(output)==0&&f.amount(essence)==2,"Equal-copy replacement invalidates selected materials");
            setup(f,essence,1);f.level(Skills.RUNECRAFTING,89);f.button(essence,1);check(f.menu().maximumQuantity()==0,"Below level90 card disabled");make(f,1);f.run(7);check(f.amount(output)==0,"Low level cannot produce");
            setup(f,essence,1);f.level(Skills.RUNECRAFTING,89);f.player.getSkills().setLevelWithoutRefresh(Skills.RUNECRAFTING,90);f.button(essence,1);opened(f,output,1);make(f,1);f.run(5);check(f.amount(output)==1,"Temporary Runecrafting boost meets requirement");
            setup(f,essence,1);earned(f.player,false);f.button(essence,1);check(f.menu().maximumQuantity()==0,"Unfinished earned Fletch Quest disables production");make(f,1);f.run(7);check(f.amount(output)==0,"Possession cannot bypass Fletch Quest");
            setup(f,essence,1);Native950FeatureState.put(f.player,205,new byte[]{2,3,-1});f.button(essence,1);make(f,1);f.run(7);check(f.amount(output)==0&&Native950FeatureState.stored(f.player).get(205)[0]==2,"Future achievement save preserved/refused");
            setup(f,essence,1);f.button(essence,1);make(f,1);f.run(2);f.level(Skills.RUNECRAFTING,89);f.run(5);check(f.amount(output)==0&&f.amount(essence)==2,"Level drain during creation preserves materials");
            setup(f,essence,1);f.give(1511,25);f.run(2);f.button(essence,1);opened(f,output,1);make(f,1);f.run(5);check(f.amount(output)==1&&f.amount(1511)==25,"Full backpack uses consumed slots for output");
        }
        setup(f,58219,1);f.give(58221,2);f.give(1607,1);f.run(2);f.player.getVarsManager().sendVar(11997,0x40000000);f.button(58219,1);
        check(f.player.getVarsManager().getValue(11997)==0x400003ff,"Actual Make-X publishes all earned achievement flags and preserves parent siblings");
        f.nativeButton(1371,22,17,58123);opened(f,58123,1);make(f,1);f.run(5);
        check(f.amount(58123)==1&&f.amount(58221)==0&&f.amount(58219)==2&&f.amount(58119)==0,"Selecting other actual Runecrafting card uses only its materials");
        setup(f,58219,2);f.button(58219,1);f.nativeButton(1371,22,9,58120);check(f.menu().selectedDisplayId()==58119,"Later Magic card cannot start through Runecrafting selection");
        f.nativeButton(1371,20,999,-1);check(f.menu().selectedQuantity()==2,"Forged slider quantity remains bounded");
        for(int mode=0;mode<8;mode++){
            setup(f,58219,2);final int m=mode;
            f.player.getControlerManager().startControler(new Controller(){public void start(){}
                public boolean canDeleteInventoryItem(int id,int amount){if(id==58219&&m==4)player.getActionManager().forceStop();return true;}
                public boolean canAddInventoryItem(int id,int amount){if(id!=58119)return true;
                    if(m==0)return false;
                    if(m==1)player.getInventory().items.set(f.slot(58219),new Item(58219));
                    if(m==2)player.getSkills().setLevelWithoutRefresh(Skills.RUNECRAFTING,89);
                    if(m==3)player.getActionManager().setAction(new Replacement());
                    if(m==5)earned(player,false);
                    if(m==6)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));
                    if(m==7){Native950RunecraftingBow.open(player,f.slot(58219),58219,null);return false;}
                    return true;
                }
            });
            f.button(58219,1);opened(f,58119,2);double xp=f.xp(Skills.RUNECRAFTING);make(f,1);f.run(7);
            check(f.amount(58119)==0&&f.amount(58219)==4&&f.amount(1607)==2&&f.xp(Skills.RUNECRAFTING)==xp,"Controller callback prevents obsolete output/debit/XP mode"+mode);
            if(mode==3)check(f.player.getActionManager().getAction() instanceof Replacement,"Failed old action preserves replacement");
        }
        setup(f,58219,1);check(!Native950RunecraftingBow.use(f.player,-1,58219,29,1607,null),"Invalid public slots refuse safely");
        int slot=f.slot(58219);check(!Native950RunecraftingBow.open(f.player,slot,58219,()->f.player.getInventory().items.set(slot,new Item(58219))),"Cleanup source replacement cannot open screen");
        setup(f,58219,1);check(!Native950RunecraftingBow.open(f.player,f.slot(58219),58219,()->Native950InventionScreens.openCentral(f.player,848,480,280)),"Cleanup-created foreign screen preserved");
        check(Native950InventionScreens.isOpen(f.player,848),"Foreign native screen remains mounted");Native950InventionScreens.closeCentral(f.player,848);
        setup(f,58219,1);f.player.getInventory().getItem(f.slot(58219)).setAmount(2);f.button(58219,1);make(f,1);f.run(7);check(f.amount(58119)==0,"Malformed nonstackable amount cannot become extra materials");
    }
    static final class Replacement extends Action {
        public boolean start(Player p){return true;}public boolean process(Player p){return true;}
        public int processWithDelay(Player p){return 100;}public void stop(Player p){}
    }
}
