package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class Native950ProductionAliasAcceptance {
 private static int checks;
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(120,TimeUnit.SECONDS);
  System.out.println("PASS: native production aliases "+checks+" checks");
 }
 private static void run(Native950ProductionUiAcceptance.Fixture f){
  f.level(Skills.FLETCHING,99);f.level(Skills.COOKING,99);f.level(Skills.HERBLORE,99);
  int[] pearls={411,413},display={46,25480},yield={6,24};
  for(int i=0;i<pearls.length;i++){
   f.clear();f.give(1755,1);f.give(pearls[i],3);f.run(2);double xp=f.xp(Skills.FLETCHING);f.use(1755,pearls[i]);
   check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==6961,"Pearl variant opens native bolt-tip category");
   check(f.menu().selectedDisplayId()==display[i]&&f.menu().maximumQuantity()==3,"Pearl variant retains exact production proxy and bound");
   check(Native950ProductionUiCatalog.outputId(display[i])==46,"Proxy resolves real delivered pearl tips");
   f.response(1188,8);check(f.menu().isNativeOpen(),"Retired dialogue cannot submit pearl production");
   f.nativeButton(1371,20,1,-1);f.response(1370,30);f.run(15);
   check(f.amount(46)==yield[i]*2&&f.amount(pearls[i])==1&&f.amount(1755)==1,"Requested pearl batches retain correct yield and chisel");
   check(f.amount(25480)==0&&Math.abs(f.xp(Skills.FLETCHING)-xp-6.4)<0.001,"Proxy not delivered; real per-action pearl XP");
  }
  int[] fruit={48771,48773,48578,48580,48582,48584,48586,48588},pulp={7,8,5,6,7,4,6,5};
  for(int i=0;i<fruit.length;i++){
   f.clear();f.give(fruit[i],3);f.run(2);double h=f.xp(Skills.HERBLORE),c=f.xp(Skills.COOKING);f.button(fruit[i],1);
   check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==15761&&f.menu().selectedDisplayId()==48966,"Fruit Crush opens actual primal production category");
   check(f.menu().maximumQuantity()==3,"Fruit-specific quantity uses selected ingredient");
   f.nativeButton(1371,20,1,-1);f.response(1370,30);f.run(10);
   check(f.amount(48966)==pulp[i]*2&&f.amount(fruit[i])==1,"Native fruit batches deliver correct individual yield");
   check(Math.abs(f.xp(Skills.HERBLORE)-h-20)<0.001&&Math.abs(f.xp(Skills.COOKING)-c-50)<0.001,"Fruit action pays both actual skills once");
  }
  f.clear();f.give(48578,2);f.run(2);f.button(48578,1);f.player.getSkills().setLevelWithoutRefresh(Skills.COOKING,89);f.response(1370,30);f.run(8);
  check(f.amount(48578)==2&&f.amount(48966)==0,"Native secondary-skill display never bypasses drained Cooking requirement");
  f.level(Skills.COOKING,99);f.clear();f.give(48578,2);f.run(2);f.button(48578,1);f.input.walking();f.response(1370,30);f.run(8);
  check(f.amount(48578)==2&&f.amount(48966)==0&&!f.menu().isOpen(),"Cancelled native fruit selection refuses stale Make");
 }
 private static void check(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}
}
