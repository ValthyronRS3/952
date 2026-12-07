package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
/** One real earned player, raw Wiki materials and native cards through a finished bow; no supplied intermediate products. */
public final class Native950MasterworkBowChainAcceptance {
 static int checks,stages;static Native950ProductionUiAcceptance.Fixture f;static Native950Containers c;
 static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static int bank(int id){for(int i=0;i<f.player.getBank().bankTabs[0].length;i++)if(f.player.getBank().bankTabs[0][i].getId()==id)return i;return -1;}
 static int held(int id){int slot=bank(id);return f.amount(id)+(slot<0?0:f.player.getBank().bankTabs[0][slot].getAmount());}
 static void raw(int id,int n){check(c.receiveBankItem(new Item(id,n)).moved==n,"Initial raw material admitted "+id);}
 static void take(int id,int n){int slot=bank(id);check(slot>=0&&c.withdraw(slot,id,n).moved==n,"Previously owned material available "+id+" x"+n);}
 static void store(){f.input.walking();for(int slot=0;slot<28;slot++){Item i=f.player.getInventory().getItem(slot);if(i!=null)check(c.deposit(slot,i.getId(),i.getAmount()).moved==i.getAmount(),"Bank exact completed output "+i.getId());}f.run(2);}
 static void make(int product,int n,int ticks){check(f.menu().isNativeOpen(),"Native Make-X opened for "+product);Native950ProductionUiCatalog.Category category=Native950ProductionUiCatalog.byId(f.menu().currentCategoryId());int slot=-1;for(int i=0;i<category.displayIds.length;i++)if(category.displayIds[i]==product)slot=i;check(slot>=0,"Authored product present "+product);f.nativeButton(1371,22,1+4*slot,product);check(f.menu().selectedDisplayId()==product&&f.menu().maximumQuantity()>=n,"Actual selected product quantity "+product);f.nativeButton(1371,20,n-1,-1);f.response(1370,30);f.run(ticks);check(f.amount(product)>=n,"Native completed product "+product);stages++;}
 static Native950Production.Recipe crafting(int product){return Native950MasterworkBowCorrectionsAcceptance.recipe(product);}
 static void craft(int product){Native950Production.Recipe r=crafting(product);for(Item i:r.consumed())take(i.getId(),i.getAmount());f.run(2);f.button(r.consumed()[0].getId(),1);if(Native950CraftingBowMaterials.owns(r)){if(product==58144)f.run(1);check(!f.menu().isNativeOpen()&&f.amount(product)==1&&f.player.getInterfaceManager().containsInterface(1189),"Transcript direct Craft result "+product);f.response(1189,20);stages++;}else make(product,1,Native950CraftingBowProjects.handles(r)?1000:4);store();}
 static void timed(int source){Native950MasterworkBowProjects.Row r=Native950MasterworkBowProjects.row(source);take(source,1);if(r.extra>0)take(r.extra,1);f.run(2);f.button(source,1);make(r.product,1,r.points*r.ticks);store();}
 static void smith(WorldObject anvil,int product){Native950Production.Recipe r=Native950Smithing.recipeFor(product);check(r!=null,"Smithing recipe exists "+product);for(Item i:r.consumed())if(!Native950MetalBank.material(i.getId()))take(i.getId(),i.getAmount());f.run(2);f.object(anvil,1);f.run(2);int[] path=Native950ForgeUi.pathForProduct(product,false),material=Native950ForgeUi.materialPath(path[0],false);f.nativeButton(37,material[0],material[1],material[2]);f.nativeButton(37,path[1],path[2],path[3]);check(Native950SmithingBowAcceptance.view(f).selectedProduct()==product,"Authored Forge product selected");f.nativeButton(37,35,0,-1);f.nativeButton(37,163,-1,-1);int remaining=15000;while(f.amount(product)<r.produced()[0].getAmount()&&remaining-->0)f.run(1);check(remaining>0&&f.amount(product)==r.produced()[0].getAmount(),"Exact heat/progress Smithing completion "+product);stages++;store();}
 public static void main(String[]args)throws Exception {System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
 Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture fixture=new Native950ProductionUiAcceptance.Fixture()){f=fixture;Native950FletchQuestAcceptance.earned(f);f.clear();c=Native950Skilling.containers(f.player);f.player.getBank().bankTabs=new Item[1][0];for(int skill:new int[]{Skills.CRAFTING,Skills.SMITHING,Skills.MAGIC,Skills.RUNECRAFTING,Skills.FIREMAKING})f.level(skill,99);f.level(Skills.FLETCHING,110);
  WorldObject anvil=f.station(11497),dragon=f.station(40200);WorldTile anvilTile=new WorldTile(anvil.getX()-1,anvil.getY()-1,0),dragonTile=new WorldTile(f.player);
  for(int log:Native950FletchingWoodShavings.LOGS)raw(log,200);raw(58147,2);raw(58141,2);Native950Production.Recipe glue=crafting(58142);for(Item i:glue.consumed())if(i.getId()!=58141)raw(i.getId(),i.getAmount()*2);
  raw(28437,1);raw(31725,1);raw(1607,2);raw(56075,1);raw(57170,1);raw(6038,1);raw(30,1);raw(1929,1);
  check(Native950MetalBank.credit(f.player,45991,7)&&Native950MetalBank.credit(f.player,2357,14)&&Native950MetalBank.credit(f.player,2353,2),"Exact seven glorious/fourteen gold/two steel bars credited");
  for(int weapon:new int[]{28437,31725}){take(weapon,1);f.run(2);f.useObject(weapon,f.slot(weapon),1473<<16|5,dragon);f.run(2);check(f.player.getInterfaceManager().containsInterface(1189),"Essence initial actual item question");f.response(1189,20);f.response(1188,8);check(f.amount(weapon)==0&&f.amount(weapon==28437?58221:58219)==2,"Exactly two upstream essence");stages++;store();}
  for(int index=0;index<11;index++){int log=Native950FletchingWoodShavings.LOGS[index],product=58130+index;for(int remaining=200;remaining>0;){int n=Math.min(28,remaining);take(log,n);f.run(2);f.button(log,1);Native950FletchingLogCardsAcceptance.knife(f);Native950FletchingWoodShavingsAcceptance.select(f,product);make(product,n,n*3);store();remaining-=n;}check(held(product)==200&&held(log)==0,"All two hundred earned shavings from exact raw logs "+log);}
  craft(58142);craft(58142);craft(58143);craft(58143);craft(58144);craft(58144);timed(58144);timed(58144);timed(58147);timed(58147);timed(58148);timed(58148);
  for(int essence:new int[]{58219,58221}){take(essence,2);take(1607,1);f.run(2);f.button(essence,1);make(essence==58219?58119:58123,1,5);store();}timed(58119);timed(58123);craft(58121);craft(58125);
  f.player.setLocation(anvilTile);f.player.resetMasks();f.run(2);for(int product:new int[]{58115,58115,58118,58118,58127,58146,58146,46003,46003})smith(anvil,product);
  take(56075,1);take(57170,1);f.run(2);f.use(56075,57170);f.run(6);check(f.amount(57456)==1&&f.amount(56075)==0&&f.amount(57170)==0,"Existing dyed leather route links actual raw materials");stages++;store();
  craft(58122);craft(58126);craft(58128);smith(anvil,58129);smith(anvil,58150);smith(anvil,58150);smith(anvil,58112);
  take(30,1);take(1929,1);f.run(2);f.use(30,1929);make(60292,1,4);store();timed(60292);timed(58112);timed(58113);timed(58114);
  check(held(58223)==1,"One finished actual masterwork bow from original materials");for(int id=58112;id<=58150;id++)if(id!=58116)check(held(id)==0,"No unexplained intermediate leftover "+id);
  for(int id:new int[]{58219,58221,60292,1607,6038,30,1929,56075,57170,57456,46003})check(held(id)==0,"Raw/intermediate cost accounted "+id);
  check(Native950MetalBank.amount(f.player,45991)==0&&Native950MetalBank.amount(f.player,2357)==0&&Native950MetalBank.amount(f.player,2353)==0,"All and only exact metal materials consumed");
  System.out.println("CHAIN native stages="+stages);
 }return null;}).get(600,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" whole masterwork bow chain checks from Wiki raw materials, earned achievement, exact native stages and bank custody");}
}
