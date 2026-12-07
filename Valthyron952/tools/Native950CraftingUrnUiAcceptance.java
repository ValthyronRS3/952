package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
/** Exquisite urn gem steps through real paired950 cards and encrypted backpack inputs. */
public final class Native950CraftingUrnUiAcceptance {
 private static int checks;
 private static final int[][] ROWS={{8411,59124},{8412,59153},{8413,59172},{8414,59191},{8415,59200},{8416,59133},{8417,59143},{8418,59162},{8419,59181}};
 public static void main(String[]args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(120,TimeUnit.SECONDS);
  System.out.println("PASS: native exquisite urn gem UI "+checks+" checks");
 }
 private static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception{
  Native950ProductionUiCatalog.verify();f.level(Skills.CRAFTING,120);
  for(int[] row:ROWS){
   Native950Production.Recipe r=recipe(row[1]);Item[] in=r.consumed();check(in.length==2,"Exact gem step has two materials");
   Native950ProductionUiCatalog.Category cat=Native950ProductionUiCatalog.byId(row[0]);check(cat.displayIds.length==1&&cat.displayIds[0]==row[1]&&RS3ClientScriptMap.getMap(row[0]).getIntValue(0)==row[1],"Exact native single-product enum");
   f.clear();for(Item item:in)f.give(item.getId(),item.getAmount()*2);f.run(2);double xp=f.xp(Skills.CRAFTING);f.use(in[0].getId(),in[1].getId());nativeOpen(f,row);
   f.nativeButton(1371,22,1,59174);check(f.menu().selectedDisplayId()==row[1],"Forged card cannot select activated urn");
   f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(6);
   check(f.amount(row[1])==1,"Native Make creates one gemmed urn");for(Item item:in)check(f.amount(item.getId())==item.getAmount(),"Requested one preserves remaining material");check(Math.abs(f.xp(Skills.CRAFTING)-xp-r.xp)<.01,"Existing Wiki Crafting XP retained");
   f.response(1370,30);f.run(4);check(f.amount(row[1])==1,"Stale Make cannot repeat committed urn");
   int option=addOption(in[0].getId());f.button(in[0].getId(),option);nativeOpen(f,row);f.input.walking();f.response(1370,30);f.run(4);check(f.amount(row[1])==1&&f.amount(in[0].getId())==1,"Walking retires Add-gem Make");
  }
  Native950Production.Recipe r=recipe(59172);Item[] in=r.consumed();f.clear();f.give(in[0].getId(),1);f.run(2);f.button(in[0].getId(),addOption(in[0].getId()));nativeOpen(f,ROWS[2]);check(f.menu().maximumQuantity()==0,"Missing jade keeps real native card unavailable");f.response(1370,30);f.run(4);check(f.amount(59172)==0&&f.amount(in[0].getId())==1,"Missing gem refuses without debit");
  f.clear();f.level(Skills.CRAFTING,101);for(Item item:in)f.give(item.getId(),item.getAmount());f.run(2);f.use(in[1].getId(),in[0].getId());nativeOpen(f,ROWS[2]);f.response(1370,30);f.run(4);check(f.amount(59172)==0&&f.amount(in[0].getId())==1&&f.amount(in[1].getId())==1,"Level102 restriction preserved in native Make");
 }
 private static void nativeOpen(Native950ProductionUiAcceptance.Fixture f,int[]row){check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==row[0]&&f.menu().selectedDisplayId()==row[1],"Real item route opens native1370/1371 urn card "+row[1]);f.nativeButton(1371,22,1,row[1]);check(f.menu().selectedDisplayId()==row[1],"Cache ordinal card selects exact urn");}
 private static int addOption(int item){String[]ops=ItemDefinitions.getItemDefinitions(item).inventoryOptions;for(int i=0;i<ops.length;i++)if(ops[i]!=null&&ops[i].startsWith("Add "))return i+1;throw new AssertionError("No actual Add gem option "+item);}
 private static Native950Production.Recipe recipe(int output){for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.label.startsWith("Urn gem:")&&r.produced()[0].getId()==output)return r;throw new AssertionError("No urn recipe");}
 private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
}
