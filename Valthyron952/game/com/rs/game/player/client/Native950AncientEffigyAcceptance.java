package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
public final class Native950AncientEffigyAcceptance {
 static int checks;static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));try{Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);}catch(Throwable e){e.printStackTrace();System.exit(1);return;}System.out.println("PASS Native950AncientEffigyAcceptance: "+checks+" progression, skill pairs, boosts, lamps, banking, persistence and custody checks");System.exit(0);}
 static void run()throws Exception{try{
  Native950AncientEffigies.verify();Native950AncientEffigies.random=n->0;
  try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Player p=f.player;f.give(18778,1);f.run(2);Item held=p.getInventory().getItem(f.slot(18778));check(Native950AncientEffigies.pair(held)==0,"First observation chooses a persistent skill pair");f.button(18778,1);f.response(1188,8);check(f.amount(18778)==1,"Below level91 cannot feed effigy");
   int[] skills={Skills.CRAFTING,Skills.CONSTRUCTION,Skills.CRAFTING,Skills.CONSTRUCTION};for(int stage=0;stage<4;stage++){int id=18778+stage,skill=skills[stage];f.level(skill,90+2*stage);p.getSkills().setLevelWithoutRefresh(skill,91+2*stage);double before=f.xp(skill);f.run(2);f.button(id,1);f.response(1188,8);f.drain();check(f.amount(id)==0&&f.amount(id+1)==1&&f.xp(skill)==before+15000+5000*stage,"Encrypted Investigate accepts visible boost and grants exact stage reward "+stage);}
   f.level(Skills.ATTACK,1);double xp=f.xp(Skills.ATTACK);f.run(2);f.button(18782,1);check(Native950DndSkillChoice.isOpen(p),"Dragonkin Rub opens native skill selector");Native950DivinationChroniclesAcceptance.confirm(f,1);check(f.amount(18782)==0&&f.xp(Skills.ATTACK)==xp+83,"Native lamp confirmation uses level1 next-level difference (83 XP)");check(Native950Dnd.get(p,"effigy.effy")==0&&f.amount(42459)==0,"Effy cannot unlock without Rebuilding Edgeville");
   for(int level:new int[]{1,2,10,29,30,60,99,110,120})check(Native950AncientEffigies.lampXp(level)==(level<30?Skills.getXPForLevel(Skills.ATTACK,level+1)-Skills.getXPForLevel(Skills.ATTACK,level):Math.floor((level*(double)level*level-2D*level*level+100D*level)/20D)),"Dragonkin formula at level "+level);
   check(Native950AncientEffigies.lampXp(Skills.INVENTION,10)==Skills.getXPForLevel(Skills.INVENTION,11)-Skills.getXPForLevel(Skills.INVENTION,10),"Below30 respects Invention XP table");
   Native950QuestCatalog.Quest quest=Native950QuestCatalog.get(292);int completed=Integer.MAX_VALUE;for(int[] row:quest.varps)completed=Math.min(completed,row[2]);for(int[] row:quest.varbits)completed=Math.min(completed,row[2]);Native950QuestProgress.set(p,292,completed,0);check(Native950QuestRegistry.status(p,292)==2,"Verified Rebuilding Edgeville completion fixture");f.give(18782,1);check(Native950AncientEffigies.claimLamp(p,f.slot(18782),18782,Skills.ATTACK)&&Native950Dnd.get(p,"effigy.effy")==1&&f.amount(42459)==1,"Completed miniquest unlocks one Effy on successful1/100 roll");f.give(18782,1);Native950AncientEffigies.claimLamp(p,f.slot(18782),18782,Skills.ATTACK);check(f.amount(42459)==1,"Effy cannot be awarded twice");
   f.clear();f.give(18783,1);f.level(Skills.ATTACK,49);check(!Native950AncientEffigies.claimLamp(p,f.slot(18783),18783,Skills.ATTACK)&&f.amount(18783)==1,"Minas antique lamp refuses base level below50");f.level(Skills.ATTACK,50);xp=f.xp(Skills.ATTACK);check(Native950AncientEffigies.claimLamp(p,f.slot(18783),18783,Skills.ATTACK)&&f.xp(Skills.ATTACK)==xp+5000,"Minas antique lamp gives exact5000 XP");
   check(!Native950Banking.bankable(ItemDefinitions.getItemDefinitions(18782)),"Dragonkin lamp cannot be banked");
   for(int stage=0;stage<4;stage++)for(int pair=0;pair<8;pair++)for(int side=0;side<2;side++){f.clear();int id=18778+stage,skill=Native950AncientEffigies.PAIRS[pair][side];p.getInventory().items.set(0,Native950AncientEffigies.initialized(id,pair));f.level(skill,91+stage*2);xp=f.xp(skill);check(Native950AncientEffigies.nourish(p,0,skill)&&f.xp(skill)==xp+15000+5000*stage,"Every stage/pair/side "+stage+"/"+pair+"/"+side);if(stage<3)check(Native950AncientEffigies.pair(p.getInventory().getItem(0))!=pair,"Next stage cannot repeat previous pair");}
   f.clear();f.give(18778,2);Native950AncientEffigies.observe(p);Native950Containers c=Native950Skilling.containers(p);p.getBank().bankTabs=new Item[][]{new Item[0]};check(c.deposit(f.slot(18778),18778,1).moved==1&&c.deposit(f.slot(18778),18778,1).moved==1&&p.getBank().bankTabs[0].length==2,"Ancient effigies occupy separate bank rows");check(!Native950ItemState.capture(p.getBank().bankTabs[0][0]).equals(Native950ItemState.capture(p.getBank().bankTabs[0][1])),"Identical skill pairs retain separate item identities");
   Native950Save save=c.saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane()).withSkillProgress(Native950SkillProgress.capture(p));Path dir=Files.createTempDirectory(Paths.get("build"),"ancient-effigy-save-");Native950SaveStore store=new Native950SaveStore(dir);store.save(save);Native950Save loaded=store.load(p.getUsername());check(save.itemStates().at(Native950ItemStates.BANK,0).equals(loaded.itemStates().at(Native950ItemStates.BANK,0)),"Chosen pair and UUID survive disk save");check(c.withdraw(0,18778,1).moved==1&&Native950AncientEffigies.pair(p.getInventory().getItem(f.slot(18778)))==0,"Bank withdrawal retains pair");
   f.clear();p.getInventory().items.set(0,Native950AncientEffigies.initialized(18778,0));f.level(Skills.CRAFTING,99);p.setXpLocked(true);check(!Native950AncientEffigies.nourish(p,0,Skills.CRAFTING)&&f.amount(18778)==1,"Locked XP preserves effigy");p.setXpLocked(false);check(!Native950AncientEffigies.nourish(p,0,Skills.MINING),"Unselected skill cannot nourish");
   f.button(18778,1);p.getInventory().items.set(0,Native950AncientEffigies.initialized(18778,0));f.response(1188,8);check(f.amount(18778)==1,"Replaced item invalidates pending dialogue");
   f.drain();check(f.transport.terminalFailure()==null,"Native encrypted effigy transport remains healthy");
  }
  try(Native950BankAcceptance.Fixture f=new Native950BankAcceptance.Fixture()){
   f.seed(0);for(int i=0;i<3;i++)f.player.getInventory().items.set(i,Native950AncientEffigies.initialized(18778,i));f.player.getInventory().refresh();f.nextTick();f.nextTick();f.button(15,0,-1,7);check(f.amount(18778)==0&&f.bankAmount(18778)==3&&f.player.getBank().bankTabs[0].length==3,"Encrypted Deposit-All preserves three independent effigy rows");for(int i=0;i<3;i++)check(Native950AncientEffigies.pair(f.player.getBank().bankTabs[0][i])==i,"Deposit-All preserves each existing preference");
  }
  try(Native950QuestTestFixture f=new Native950QuestTestFixture("minas-effigy",new WorldTile(3263,3455,1))){NPC minas=NPC.createNative950Diagnostic(5931,new WorldTile(3264,3455,1));World.addNative950Npc(minas);World.updateEntityRegion(minas);Native950World.getInstance().nativeNpcs().add(minas);try{
   f.give(18781,1);f.give(18778,1);f.talk(minas);f.response(1188,13);check((f.amount(18781)==1)&&!(f.amount(18783)==1),"Minas confirmation cancel retains both effigies");f.run(2);f.talk(minas);f.response(1188,8);f.run(1);check(!(f.amount(18781)==1)&&(f.amount(18778)==1)&&(f.amount(18783)==1),"Encrypted Minas Talk-to donates first backpack effigy only");
  }finally{Native950World.getInstance().nativeNpcs().remove(minas);World.removeNative950Npc(minas);}}
  for(int mode=0;mode<4;mode++)try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Player p=f.player;p.getInventory().items.set(0,Native950AncientEffigies.initialized(18778,0));f.level(Skills.CRAFTING,99);double xp=f.xp(Skills.CRAFTING);final int m=mode;
   p.getControlerManager().startControler(new Controller(){boolean used;public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(!used){used=true;if(m==0)return false;if(m==1)p.getInventory().items.set(0,Native950AncientEffigies.initialized(18778,0));if(m==2)p.setXpLocked(true);if(m==3)Native950AncientEffigies.nourish(p,0,Skills.CRAFTING);}return true;}});
   boolean moved=Native950AncientEffigies.nourish(p,0,Skills.CRAFTING);check(mode==3?moved&&f.amount(18779)==1&&f.xp(Skills.CRAFTING)==xp+15000:!moved&&f.amount(18778)==1&&f.xp(Skills.CRAFTING)==xp,"Synchronous callback cannot duplicate XP or change source custody "+mode);
  }
 }finally{Native950AncientEffigies.random=com.rs.utils.Utils::random;}}
}


