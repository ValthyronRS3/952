package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
/** Saved125-step armour Imbue and connected native multi-skill plate chains. */
public final class Native950MagicArmourAcceptance {
    static int checks;static byte[] earned;
    static void check(boolean b,String text){checks++;if(!b)throw new AssertionError(text);}
    static void setup(Native950ProductionUiAcceptance.Fixture f,int source){f.player.getControlerManager().removeControlerWithoutCheck();f.clear();Native950FeatureState.put(f.player,212,earned);f.level(Skills.MAGIC,90);f.give(source,1);f.run(2);}
    static void make(Native950ProductionUiAcceptance.Fixture f,int source,int output){f.button(source,1);check(f.menu().isNativeOpen()&&f.menu().selectedDisplayId()==output,"Actual Imbue/Craft opens correct native card "+output);f.nativeButton(1371,20,0,-1);f.response(1370,30);}
    static Item held(Native950ProductionUiAcceptance.Fixture f,int id){return f.player.getInventory().getItem(f.slot(id));}
    static int progress(Native950ProductionUiAcceptance.Fixture f,int id){return Native950MasterworkBowProjects.progress(held(f,id));}
    static void complete(Native950ProductionUiAcceptance.Fixture f,int source,int product,int ticks){make(f,source,product);f.run(ticks);check(f.amount(product)==1&&f.amount(source)==0,"Connected exact product "+product);f.run(2);}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{Native950MasterworkBowProjects.verify();try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Native950CraftingMasterworkAcceptance.earned(f);earned=Native950FeatureState.stored(f.player).get(212);
            for(int[] row:new int[][]{{59084,59085,323},{59088,59089,323},{60542,60543,324}}){int source=row[0],product=row[1];setup(f,source);double xp=f.xp(Skills.MAGIC);make(f,source,product);
                f.run(3);check(progress(f,source)==0&&f.xp(Skills.MAGIC)==xp,"No early progress");f.run(1);check(progress(f,source)==1&&f.xp(Skills.MAGIC)==xp+10,"Fourth tick/ten XP");
                check(Arrays.equals(Native950ItemVariables.of(held(f,source)),new int[]{0,1}),"Actual generic55926 native tooltip progress");
                f.input.walking();int slot=f.slot(source);Item saved=Native950ItemState.decode(Native950ItemState.capture(held(f,source)).encode()).materialize(source,1);f.player.getInventory().items.set(slot,saved);
                check(progress(f,source)==1,"Saved exact stage progress");Native950Containers c=Native950Skilling.containers(f.player);check(c.deposit(slot,source,1).moved==1,"Partial banks");Native950Containers.Snapshot bank=c.bankSnapshot();int bankSlot=-1;for(int n=0;n<bank.ids.length;n++)if(bank.ids[n]==source){bankSlot=n;break;}
                check(bankSlot>=0&&c.withdraw(bankSlot,source,1).moved==1,"Bank resumes exact typed item");f.run(2);make(f,source,product);f.run(495);check(f.amount(product)==0&&progress(f,source)==124,"No early final receipt");f.run(1);
                check(f.amount(product)==1&&f.amount(source)==0&&f.xp(Skills.MAGIC)==xp+1250,"125 full four-tick steps and1250 totalXP");check(Native950ItemState.capture(held(f,product)).isEmpty(),"Next stage receives ordinary clean output");
                setup(f,source);for(int n=f.player.getInventory().getFreeSlots();n>0;n--)f.give(1511,1);f.run(2);complete(f,source,product,500);
                setup(f,source);f.level(Skills.MAGIC,89);f.player.getSkills().setLevelWithoutRefresh(Skills.MAGIC,90);make(f,source,product);f.run(4);check(progress(f,source)==1,"Current Magic boost permits work");f.player.getSkills().setLevelWithoutRefresh(Skills.MAGIC,89);f.run(8);check(progress(f,source)==1,"Expired boost preserves progress");
                setup(f,source);Native950FeatureState.put(f.player,212,Native950CraftingMasterwork.encode(row[2]==323?992:31));make(f,source,product);f.run(8);check(progress(f,source)==0&&f.amount(product)==0,"Opposite set achievement refuses");
                setup(f,source);Native950FeatureState.put(f.player,212,new byte[]{2,0,0});make(f,source,product);f.run(8);check(progress(f,source)==0&&Native950FeatureState.stored(f.player).get(212)[0]==2,"Future earned version preserved/refused");
                setup(f,source);held(f,source).setCharges(4);held(f,source).generateUUID();f.run(2);make(f,source,product);f.run(8);check(f.amount(product)==0&&Native950ItemVariables.of(held(f,source)).length==0,"Malformed saved progress is not reinterpreted");
                setup(f,source);f.give(source,1);f.run(2);Item original=held(f,source);int second=-1;for(int n=f.slot(source)+1;n<28;n++)if(f.player.getInventory().getItem(n)!=null&&f.player.getInventory().getItem(n).getId()==source)second=n;
                f.nativeButton(1473,5,second,source);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(4);check(f.player.getInventory().getItem(f.slot(source))==original&&Native950MasterworkBowProjects.progress(f.player.getInventory().getItem(second))==1,"Exact clicked second project receives progress");
            }
            for(int mode=0;mode<10;mode++){
                setup(f,59084);final int m=mode;double xp=f.xp(Skills.MAGIC);
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(m==4)player.getActionManager().forceStop();return true;}
                    public boolean canAddInventoryItem(int id,int n){if(m==0)return false;if(m==1)player.getInventory().items.set(f.slot(59084),new Item(59084,1));
                        if(m==2)player.getSkills().setLevelWithoutRefresh(Skills.MAGIC,89);if(m==3)player.getActionManager().setAction(new Native950RunecraftingBowAcceptance.Replacement());
                        if(m==5)Native950FeatureState.put(player,212,null);if(m==6)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));
                        if(m==7){player.getActionManager().getAction().processWithDelay(player);return false;}if(m==8)player.getControlerManager().removeControlerWithoutCheck();
                        if(m==9)Native950InventionScreens.openCentral(player,848,480,280);return true;}});
                make(f,59084,59085);f.run(4);check(f.amount(59085)==0&&progress(f,59084)==0&&f.xp(Skills.MAGIC)==xp,"Callback conserves source/progress/XP "+mode);
                if(mode==3)check(f.player.getActionManager().getAction() instanceof Native950RunecraftingBowAcceptance.Replacement,"Replacement action survives");
                if(mode==9){check(Native950InventionScreens.isOpen(f.player,848),"Foreign callback modal is preserved");Native950InventionScreens.closeCentral(f.player,848);}
            }
            // Complete both plate chains from their raw preparation/Smithing ingredients via actual native menus.
            setup(f,59212);f.level(Skills.RUNECRAFTING,90);f.level(Skills.SMITHING,104);f.level(Skills.FIREMAKING,99);f.level(Skills.CRAFTING,110);
            f.give(50345,1);f.give(30566,5);f.give(57456,1);f.give(2347,1);check(Native950MetalBank.credit(f.player,59210,10),"Exact ten platinum banked");f.run(2);
            double rc=f.xp(Skills.RUNECRAFTING),magic=f.xp(Skills.MAGIC),smith=f.xp(Skills.SMITHING),craft=f.xp(Skills.CRAFTING);
            complete(f,59212,59084,5);complete(f,59084,59085,500);WorldObject anvil=f.station(11497);Native950SmithingBowAcceptance.open(f,anvil,59086);f.nativeButton(37,163,-1,-1);int limit=5000;while(f.player.getActionManager().hasSkillWorking()&&limit-->0)f.run(1);check(limit>0&&f.amount(59086)==1,"Connected Smithing plate");f.run(2);
            complete(f,59086,59087,500);complete(f,59087,59088,5);complete(f,59088,59089,500);
            check(f.xp(Skills.RUNECRAFTING)==rc+20&&f.xp(Skills.MAGIC)==magic+2500&&Math.abs(f.xp(Skills.SMITHING)-smith-10)<0.001&&f.xp(Skills.CRAFTING)==craft+1250,"Connected magic armour chain exact independent XP pools");
            check(Native950MetalBank.amount(f.player,59210)==0&&f.amount(50345)==0&&f.amount(30566)==0&&f.amount(57456)==0,"Connected chain consumes all exact raw materials once");
            setup(f,50347);f.level(Skills.RUNECRAFTING,90);f.level(Skills.SMITHING,99);f.level(Skills.FIREMAKING,99);f.level(Skills.CRAFTING,110);
            f.give(60807,1);f.give(60538,10);f.give(26319,10);f.give(60778,10);f.give(2347,1);check(Native950MetalBank.credit(f.player,45991,1),"Exact glorious bar banked");f.run(2);
            rc=f.xp(Skills.RUNECRAFTING);magic=f.xp(Skills.MAGIC);smith=f.xp(Skills.SMITHING);craft=f.xp(Skills.CRAFTING);
            anvil=f.station(11497);Native950SmithingBowAcceptance.open(f,anvil,60539);f.nativeButton(37,163,-1,-1);limit=5000;while(f.player.getActionManager().hasSkillWorking()&&limit-->0)f.run(1);check(limit>0&&f.amount(60539)==1,"Connected ranged Smithing plate");f.run(2);
            complete(f,60539,60540,500);complete(f,60540,60541,500);complete(f,60541,60542,5);complete(f,60542,60543,500);
            check(f.xp(Skills.RUNECRAFTING)==rc+10&&f.xp(Skills.MAGIC)==magic+1250&&Math.abs(f.xp(Skills.SMITHING)-smith-10)<0.001&&f.xp(Skills.CRAFTING)==craft+2500,"Connected ranged armour chain exact independent XP pools");
            check(f.amount(50347)==0&&f.amount(60807)==0&&f.amount(60538)==0&&f.amount(26319)==0&&f.amount(60778)==0&&Native950MetalBank.amount(f.player,45991)==0,"Ranged chain consumes exact materials once");
        }return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS: native saved armour Magic and connected chains "+checks+" checks");
    }
}
