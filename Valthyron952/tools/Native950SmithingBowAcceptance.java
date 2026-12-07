package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Actual seven bow Forge cards, economic custody, earned gate and persisted unfinished projects. */
public final class Native950SmithingBowAcceptance {
    static int checks;
    static void check(boolean b,String text){checks++;if(!b)throw new AssertionError(text);}
    static Native950ForgeUi view(Native950ProductionUiAcceptance.Fixture f){try{java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("forgeUi");field.setAccessible(true);return (Native950ForgeUi)field.get(f.input);}catch(Exception e){throw new AssertionError(e);}}
    static void reset(Native950ProductionUiAcceptance.Fixture f,WorldTile origin){f.clear();f.player.setLocation(origin);f.player.resetMasks();Native950FeatureState.put(f.player,Native950MetalBank.TAG,null);f.level(Skills.SMITHING,99);f.level(Skills.FIREMAKING,99);}
    static void supplies(Native950ProductionUiAcceptance.Fixture f,Native950Production.Recipe recipe,int n){for(Item i:recipe.consumed()){if(Native950MetalBank.material(i.getId()))check(Native950MetalBank.credit(f.player,i.getId(),i.getAmount()*n),"Credit exact bank materials");else f.give(i.getId(),i.getAmount()*n);}f.give(2347,1);f.run(2);}
    static void open(Native950ProductionUiAcceptance.Fixture f,WorldObject anvil,int product){f.object(anvil,1);f.run(2);check(view(f).isOpen(),"Actual native Forge37 opened");int[] path=Native950ForgeUi.pathForProduct(product,false);check(path!=null,"Actual cached product path "+product);int[] material=Native950ForgeUi.materialPath(path[0],false);f.nativeButton(37,material[0],material[1],material[2]);f.nativeButton(37,path[1],path[2],path[3]);check(view(f).selectedProduct()==product,"Exact authored card ordinal "+product);check(view(f).maximumQuantity()==1,"One masterwork project maximum");}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{Native950Smithing.verifyCacheBindings();try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            WorldObject anvil=f.station(11497);WorldTile origin=new WorldTile(f.player);Native950Production.Recipe first=Native950Smithing.recipeFor(58115);
            reset(f,origin);supplies(f,first,1);check(first.refusal(f.player)!=null,"Unearned Fletch Quest blocked");check(!Native950Smithing.startStation(f.player,anvil,first,1),"Unearned begin refuses without debit");check(Native950MetalBank.amount(f.player,45991)==1,"Unearned conserves metal");
            Native950FletchQuestAcceptance.earned(f);
            for(int[] row:Native950SmithingBow.ROWS){reset(f,origin);Native950Production.Recipe recipe=Native950Smithing.recipeFor(row[0]);supplies(f,recipe,2);double before=f.xp(Skills.SMITHING);open(f,anvil,row[0]);f.nativeButton(37,163,-1,-1);
                Native950SmithingProject project=Native950SmithingProject.of(f.player);check(project!=null&&project.productId==row[0]&&project.progress()==0,"Exact typed project atomically created");
                check(recipe.refusal(f.player)!=null,"Second simultaneous masterwork piece refuses");
                f.run(2);project=Native950SmithingProject.of(f.player);check(project!=null&&project.progress()==10,"Cold masterwork starts with10progress");
                f.input.walking();int slot=project.slot();Item copy=Native950ItemState.decode(Native950ItemState.capture(project.item).encode()).materialize(47068,1);check(Native950SmithingUnfinished.product(copy)==row[0]&&Native950SmithingUnfinished.progress(copy)==10,"Partial project persists exact row/progress");f.player.getInventory().items.set(slot,copy);
                f.run(2);f.object(anvil,1);f.run(2);int remaining=5000;while(f.player.getActionManager().hasSkillWorking()&&remaining-->0)f.run(1);check(remaining>0&&f.amount(row[0])==1,"Actual anvil completes "+row[0]);check(Math.abs(f.xp(Skills.SMITHING)-before-10)<0.0001,"Total10baseXP "+row[0]);
                check(f.amount(47068)==0,"No unmarked leftover project");for(Item i:recipe.consumed())check(f.amount(i.getId())+Native950MetalBank.amount(f.player,i.getId())==i.getAmount(),"Exactly one recipe consumed "+i.getId());
            }
            reset(f,origin);supplies(f,first,1);f.give(47068,1);Item inert=f.player.getInventory().getItem(f.slot(47068));check(Native950Smithing.startStation(f.player,anvil,first,1),"Unmarked unrelated project does not hijack begin");check(!Native950SmithingUnfinished.marked(inert)&&Native950SmithingUnfinished.count(f.player)==1,"Only newly delivered object stamped");f.input.walking();
            reset(f,origin);Native950Production.Recipe component=Native950Smithing.recipeFor(58129);supplies(f,component,1);for(int n=f.player.getInventory().getFreeSlots();n>0;n--)f.give(1511,1);check(Native950Smithing.startStation(f.player,anvil,component,1),"Full backpack consumes components into typed project");check(Native950SmithingUnfinished.count(f.player)==1&&f.amount(58128)==0,"Full backpack exact project/output custody");f.input.walking();
            reset(f,origin);supplies(f,component,1);int selected=f.slot(58128);Item original=f.player.getInventory().getItem(selected);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(id==58128)player.getInventory().items.set(selected,new Item(58128,1));return true;}});check(!Native950Smithing.startStation(f.player,anvil,component,1),"Lookalike input replacement cannot commit");check(f.amount(47068)==0&&f.amount(58122)==1&&f.amount(58126)==1&&f.player.getInventory().getItem(selected)!=original,"Replacement preserves other exact components");f.player.getControlerManager().removeControlerWithoutCheck();
            reset(f,origin);supplies(f,first,1);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){player.getActionManager().setAction(new Native950CraftingBowProjectsAcceptance.Replacement());return true;}});check(!Native950Smithing.startStation(f.player,anvil,first,1),"Replacement action aborts pending project start");check(f.player.getActionManager().getAction() instanceof Native950CraftingBowProjectsAcceptance.Replacement&&f.amount(47068)==0&&Native950MetalBank.amount(f.player,45991)==1,"Replacement action survives with no debit");f.player.getControlerManager().removeControlerWithoutCheck();
            for(int mode=0;mode<5;mode++){reset(f,origin);supplies(f,first,1);final int m=mode;double before=f.xp(Skills.SMITHING);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){if(m==0)return false;if(m==1)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));if(m==2)player.getSkills().setLevelWithoutRefresh(Skills.SMITHING,98);if(m==3)Native950FeatureState.put(player,205,null);if(m==4)Native950MetalBank.credit(player,2357,1);return true;}});
                check(!Native950Smithing.startStation(f.player,anvil,first,1),"Callback stale/refusal abort "+mode);check(f.amount(47068)==0&&Native950MetalBank.amount(f.player,45991)==1&&f.xp(Skills.SMITHING)==before,"No item/debit/XP on stale callback "+mode);f.player.getControlerManager().removeControlerWithoutCheck();if(mode==3)Native950FletchQuestAcceptance.earned(f);
            }
            reset(f,origin);supplies(f,first,1);WorldObject forge=f.station(113259);check(Native950Smithing.startStation(f.player,forge,first,1),"Actual forge starts guarded bow project");Native950SmithingProject hot=Native950SmithingProject.of(f.player);check(hot!=null&&hot.productId==58115&&hot.heat()==hot.maximumHeat(),"Forge typed output keeps initial full heat");
        }return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" native masterwork bow Smithing checks; seven real Forge cards, exact ingredients, progress, XP, saved projects and guarded material-bank transactions");
    }
}
