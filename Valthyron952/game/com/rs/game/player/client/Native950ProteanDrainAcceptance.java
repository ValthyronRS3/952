package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class Native950ProteanDrainAcceptance {
 static int checks;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 public static void main(String[]args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){WorldObject range=f.station(9682),anvil=f.station(113262);for(int[] row:new int[][]{{53120,Skills.COOKING,99,93,53127},{56691,Skills.COOKING,99,93,56698},{53129,Skills.HERBLORE,99,99,53139},{56678,Skills.HERBLORE,99,99,56688},{33740,Skills.CRAFTING,79,57,33744},{56644,Skills.CRAFTING,79,57,56648},{31350,Skills.SMITHING,99,90,44706},{56652,Skills.SMITHING,99,90,56662}}){run(f,range,anvil,row);}}return null;}).get(120,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" protean drain checks: base-tier stays selected, current-level gate, forged lower tiers rejected, restoration and mid-action drain");}
 static void open(Native950ProductionUiAcceptance.Fixture f,WorldObject range,WorldObject anvil,int id,int skill){
  if(skill==Skills.COOKING){Native950ProteanBoosts.State s=Native950ProteanBoosts.state(f.player);s.skipProtein=true;Native950ProteanBoosts.save(f.player,s);f.useObject(id,f.slot(id),(1473<<16)|5,range);f.run(2);}
  else if(skill==Skills.SMITHING){f.useObject(id,f.slot(id),(1473<<16)|5,anvil);f.run(2);}else f.button(id,1);
 }
 static void run(Native950ProductionUiAcceptance.Fixture f,WorldObject range,WorldObject anvil,int[] row){
  Native950ProductionGlovesAcceptance.reset(f);int id=row[0],skill=row[1],base=row[2],required=row[3];f.level(skill,base);Native950ProductionProteansAcceptance.near(f,skill==Skills.SMITHING?anvil:range);f.player.getSkills().setLevelWithoutRefresh(skill,required-1);f.give(id,2);f.give(2347,1);f.run(2);double xp=f.xp(skill);open(f,range,anvil,id,skill);check(f.menu().isNativeOpen()&&f.menu().selectedDisplayId()==row[4],"Drained current level keeps highest base-level proxy "+id);int lower=id==53120?53121:id==56691?56692:id==53129?53130:id==56678?56679:id==33740?33741:id==56644?56645:id==31350?31351:56653;f.nativeButton(1371,22,1,lower);check(f.menu().selectedDisplayId()==row[4],"Forged lower-tier proxy is rejected "+id);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(9);check(f.amount(id)==2&&f.xp(skill)==xp&&!f.player.getActionManager().hasSkillWorking(),"Drained level cannot consume or award "+id);
  f.input.walking();f.player.getSkills().setLevelWithoutRefresh(skill,required);f.run(1);open(f,range,anvil,id,skill);f.nativeButton(1371,20,0,-1);f.response(1370,30);check(f.player.getActionManager().hasSkillWorking(),"Restored threshold admits same highest proxy "+id);f.run(skill==Skills.CRAFTING?5:8);check(f.amount(id)==1&&f.xp(skill)>xp,"Restoring current level resumes real award "+id);
  f.input.walking();f.run(1);open(f,range,anvil,id,skill);f.nativeButton(1371,20,0,-1);f.response(1370,30);xp=f.xp(skill);f.player.getSkills().setLevelWithoutRefresh(skill,required-1);f.run(9);check(f.amount(id)==1&&f.xp(skill)==xp,"Current-level drain during action stops before next commit "+id);
 }
}
