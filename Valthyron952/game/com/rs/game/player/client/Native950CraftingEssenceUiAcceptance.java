package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.item.Item;import com.rs.game.player.Skills;import java.nio.file.Paths;import java.util.concurrent.TimeUnit;
/** Actual chisel pair/native1370 requests for the two essence Crafting steps. */
public final class Native950CraftingEssenceUiAcceptance {
 static int checks;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 public static void main(String[]a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS native essence Crafting: "+checks+" checks");}
 static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception{
  Native950ProductionUiCatalog.verify();int[][] rows={{7936,58471,7918,1,0},{58893,58894,8368,80,200}};
  for(int[]r:rows){f.clear();f.level(Skills.CRAFTING,r[3]);f.give(1755,1);f.give(r[0],3);f.run(2);double xp=f.xp(Skills.CRAFTING);if(r[0]==58893)f.button(r[0],1);else f.use(1755,r[0]);check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==r[2],"Actual chisel pair opens authored native category "+r[2]);check(f.menu().selectedDisplayId()==r[1]&&f.menu().maximumQuantity()==3,"Native card and live material capacity");f.nativeButton(1371,20,1,-1);f.response(1370,30);f.run(12);check(f.amount(r[1])==2&&f.amount(r[0])==1&&f.amount(1755)==1,"Requested quantity consumes exact essence with reusable chisel");check(Math.abs(f.xp(Skills.CRAFTING)-xp-2*r[4])<.001,"Actual Wiki Crafting XP (fragments0 despite cache0.1)");f.response(1370,30);f.run(4);check(f.amount(r[1])==2,"Stale native Make cannot repeat");}
  f.clear();f.level(Skills.CRAFTING,79);f.give(1755,1);f.give(58893,1);f.run(2);double xp=f.xp(Skills.CRAFTING);f.use(1755,58893);f.response(1370,30);f.run(8);check(f.amount(58893)==1&&f.amount(58894)==0&&f.xp(Skills.CRAFTING)==xp,"Rod requires boostable80 Crafting");f.player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,80);f.response(1370,30);f.run(8);check(f.amount(58894)==1&&f.amount(58893)==0,"Current80 boost admits existing earned recipe");
  f.clear();f.level(Skills.CRAFTING,80);f.give(1755,1);f.give(58893,1);f.run(2);f.use(1755,58893);f.player.getInventory().deleteItem(1755,1);Native950Toolbelt.state(f.player).remove(1755);f.response(1370,30);f.run(8);check(f.amount(58894)==0&&f.amount(58893)==1,"Missing chisel at commit preserves essence");
  Native950Toolbelt.restore(f.player,new int[0]);f.give(1755,1);f.use(1755,58893);f.input.walking();f.response(1370,30);f.run(6);check(f.amount(58894)==0&&f.amount(58893)==1,"Walking cancels pending native Crafting");
 }
}

