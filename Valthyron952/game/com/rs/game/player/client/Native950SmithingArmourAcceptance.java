package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
/** Native Forge37 admission, exact costs, existing saved heat/progress, and earned armour permissions. */
public final class Native950SmithingArmourAcceptance {
    static int checks;
    static void check(boolean b,String text){checks++;if(!b)throw new AssertionError(text);}
    static void reset(Native950ProductionUiAcceptance.Fixture f,WorldTile origin){Native950SmithingBowAcceptance.reset(f,origin);f.level(Skills.SMITHING,104);}
    static void supplies(Native950ProductionUiAcceptance.Fixture f,Native950Production.Recipe r,int n){Native950SmithingBowAcceptance.supplies(f,r,n);}
    static void open(Native950ProductionUiAcceptance.Fixture f,WorldObject anvil,int product){
        f.object(anvil,1);f.run(2);Native950ForgeUi ui=Native950SmithingBowAcceptance.view(f);check(ui.isOpen(),"Native Forge37 open");
        int[] path=Native950ForgeUi.pathForProduct(product,false),material=Native950ForgeUi.materialPath(path[0],false);
        f.nativeButton(37,material[0],material[1],material[2]);f.nativeButton(37,path[1],path[2],path[3]);
        check(ui.selectedProduct()==product&&ui.maximumQuantity()==1,"Authored card and one-project bound "+product);
    }
    static void untouched(Native950ProductionUiAcceptance.Fixture f,Native950Production.Recipe r,double xp,String label){
        check(f.amount(47068)==0&&f.xp(Skills.SMITHING)==xp,"No project or XP "+label);
        for(Item i:r.consumed())check(f.amount(i.getId())+Native950MetalBank.amount(f.player,i.getId())==i.getAmount(),"Exact input conserved "+label+":"+i.getId());
    }
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{Native950Smithing.verifyCacheBindings();try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            WorldObject anvil=f.station(11497);WorldTile origin=new WorldTile(f.player);
            check(Native950Smithing.recipes().size()==928+Native950SmithingAssets.SKILLS15_ROWS,"Full previous926 and two exact armour recipes"); // SKILLS15 smithing: +43 special rows
            for(int id:new int[]{59086,60539}){reset(f,origin);Native950Production.Recipe r=Native950Smithing.recipeFor(id);supplies(f,r,1);double xp=f.xp(Skills.SMITHING);
                check(r.refusal(f.player)!=null&&!Native950Smithing.startStation(f.player,anvil,r,1),"Unearned gate refuses "+id);untouched(f,r,xp,"unearned");}
            Native950CraftingMasterworkAcceptance.earned(f);byte[] earned=Native950FeatureState.stored(f.player).get(212);
            for(int id:new int[]{59086,60539}){
                reset(f,origin);Native950Production.Recipe r=Native950Smithing.recipeFor(id);Native950SmithingAssets.Row row=Native950Smithing.row(id);
                check(row.progress==2000&&row.xp==10&&row.level==(id==59086?104:99),"Wiki progress/XP/level "+id);supplies(f,r,2);double xp=f.xp(Skills.SMITHING);open(f,anvil,id);
                check(f.player.getVarsManager().getBitValue(58098)==1&&f.player.getVarsManager().getBitValue(60844)==1,"Forge opening publishes actual earned native requirement flags");
                f.nativeButton(37,163,-1,-1);Native950SmithingProject project=Native950SmithingProject.of(f.player);
                check(project!=null&&project.productId==id&&project.progress()==0,"Exact typed project created from real native Start "+id);
                check(r.refusal(f.player)!=null,"Cannot create a simultaneous single masterwork project");f.run(2);
                project=Native950SmithingProject.of(f.player);check(project!=null&&project.progress()==10,"First cold strike two ticks/ten progress");f.input.walking();
                Item copy=Native950ItemState.decode(Native950ItemState.capture(project.item).encode()).materialize(47068,1);int slot=project.slot();f.player.getInventory().items.set(slot,copy);
                check(Native950SmithingUnfinished.product(copy)==id&&Native950SmithingUnfinished.progress(copy)==10,"Saved codec retains exact row and progress");
                Native950Containers c=Native950Skilling.containers(f.player);check(c.deposit(slot,47068,1).moved==1,"Typed project banks");int bankSlot=-1;
                Native950Containers.Snapshot bank=c.bankSnapshot();for(int n=0;n<bank.ids.length;n++)if(bank.ids[n]==47068){bankSlot=n;break;}
                check(bankSlot>=0&&c.withdraw(bankSlot,47068,1).moved==1,"Typed project withdraws");f.run(2);f.object(anvil,1);f.run(2);
                int remaining=5000;while(f.player.getActionManager().hasSkillWorking()&&remaining-->0)f.run(1);
                check(remaining>0&&f.amount(id)==1&&f.amount(47068)==0,"Native anvil completes saved project "+id);
                check(Math.abs(f.xp(Skills.SMITHING)-xp-10)<0.0001,"Exactly ten total base XP "+id);
                for(Item input:r.consumed())check(f.amount(input.getId())+Native950MetalBank.amount(f.player,input.getId())==input.getAmount(),"Only one recipe debit "+input.getId());
            }
            for(int id:new int[]{59086,60539}){reset(f,origin);Native950Production.Recipe r=Native950Smithing.recipeFor(id);supplies(f,r,1);
                for(int n=f.player.getInventory().getFreeSlots();n>0;n--)f.give(1511,1);check(Native950Smithing.startStation(f.player,anvil,r,1),"Full backpack exchanges freed input slots "+id);check(Native950SmithingUnfinished.count(f.player)==1,"Full backpack contains typed project only");f.input.walking();}
            Native950Production.Recipe magic=Native950Smithing.recipeFor(59086),range=Native950Smithing.recipeFor(60539);
            for(int bitmask:new int[]{31,992}){reset(f,origin);Native950FeatureState.put(f.player,212,Native950CraftingMasterwork.encode(bitmask));
                check((Native950SmithingArmour.refusal(f.player,59086)==null)==(bitmask==31),"Magic independently requires all five starbloom upgrades");
                check((Native950SmithingArmour.refusal(f.player,60539)==null)==(bitmask==992),"Ranged independently requires all five apex upgrades");}
            Native950FeatureState.put(f.player,212,earned);reset(f,origin);supplies(f,magic,1);f.level(Skills.SMITHING,99);f.player.getSkills().setLevelWithoutRefresh(Skills.SMITHING,104);
            check(Native950Smithing.startStation(f.player,anvil,magic,1),"Temporary boost admits level104 plate");f.player.getSkills().setLevelWithoutRefresh(Skills.SMITHING,99);double drainXp=f.xp(Skills.SMITHING);f.run(2);
            check(Native950SmithingProject.of(f.player).progress()==5&&f.xp(Skills.SMITHING)==drainXp,"Expired boost follows existing half-progress/no-XP policy");f.input.walking();
            reset(f,origin);supplies(f,range,1);check(Native950Smithing.startStation(f.player,anvil,range,1),"Earned project begins before revocation");Native950FeatureState.put(f.player,212,null);f.run(4);
            check(Native950SmithingProject.of(f.player).progress()==0&&!f.player.getActionManager().hasSkillWorking(),"Revoked gate pauses before progress");Native950FeatureState.put(f.player,212,earned);f.object(anvil,1);f.run(4);check(Native950SmithingProject.of(f.player).progress()>0,"Restored genuine saved permission can resume");f.input.walking();
            for(int mode=0;mode<7;mode++){
                reset(f,origin);Native950FeatureState.put(f.player,212,earned);supplies(f,magic,1);final int m=mode;double xp=f.xp(Skills.SMITHING);final int source=f.slot(59085);
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){
                    if(m==0)return false;if(m==1)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));
                    if(m==2)player.getSkills().setLevelWithoutRefresh(Skills.SMITHING,103);if(m==3)Native950FeatureState.put(player,212,null);
                    if(m==4)Native950MetalBank.credit(player,2357,1);if(m==5)player.getActionManager().setAction(new Native950CraftingBowProjectsAcceptance.Replacement());
                    if(m==6)player.getInventory().items.set(source,new Item(59085,1));return true;}});
                check(!Native950Smithing.startStation(f.player,anvil,magic,1),"Callback stale/refusal rejects "+mode);untouched(f,magic,xp,"callback"+mode);
                if(mode==5)check(f.player.getActionManager().getAction() instanceof Native950CraftingBowProjectsAcceptance.Replacement,"Replacement action survives refused start");f.player.getControlerManager().removeControlerWithoutCheck();
            }
            Native950FeatureState.put(f.player,212,earned);reset(f,origin);supplies(f,magic,1);WorldObject forge=f.station(113259);
            check(Native950Smithing.startStation(f.player,forge,magic,1),"Actual forge admits guarded plate");Native950SmithingProject hot=Native950SmithingProject.of(f.player);
            check(hot!=null&&hot.productId==59086&&hot.heat()==hot.maximumHeat(),"Forge begins at full native heat");
        }return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS: native masterwork armour Smithing "+checks+" checks");
    }
}
