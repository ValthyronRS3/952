package com.rs.game.player.client;

import com.rs.cache.Cache;import com.rs.cache.loaders.ObjectDefinitions;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import com.rs.game.player.Skills;import com.rs.game.player.controllers.Controller;import io.netty.buffer.ByteBuf;import io.netty.buffer.Unpooled;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** Four actually planted trees, native health-check/Prif/Glouron/lamp controls and whole character saves. */
public final class Native950FarmingFamilyTreeAcceptance {
 static int checks;static NPC glouron;static WorldObject prif;static WorldObject[] plots=Native950FarmingSpiritTreesAcceptance.plots;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static void quest(Player p,int id,boolean done){Native950FarmingSpiritTreesAcceptance.quest(p,id,done);}
 static void treeTalk(Native950QuestTestFixture f,boolean continueGreeting){f.approach(prif);f.run(2);f.objectClick(prif,1,prif.getId());f.run(2);check(f.dialogue()==1186,"Real Prif tree greeting");if(continueGreeting){f.cont();check(f.dialogue()==1188,"Original travel/nothing options");f.choose(2);}}
 static void health(Native950QuestTestFixture f,WorldObject o){f.approach(o);f.run(2);ObjectDefinitions d=Native950Farming.definition(f.player,o);int option=0;for(int i=0;i<5;i++)if(d.options[i]!=null&&d.options[i].toLowerCase(Locale.ROOT).startsWith("check"))option=i+1;check(option!=0,"Authored check-health option");f.objectClick(o,option,d.id);f.run(6);check(Native950Farming.plot(f.player,o).checked(),"Encrypted health-check records ownership "+o.getId());}
 static void confirm(Native950QuestTestFixture f,int child){ByteBuf b=Unpooled.buffer(7);b.writeByte((101+f.clientCipher.getAsInt())&255);b.writeInt((1263<<16)|74);b.writeByte(child>>>8);b.writeByte(child+128);f.send(b);}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{Native950FarmingSpiritTrees.verify();Native950XpLamps.verify();
   for(int i=0;i<4;i++){for(int[] near:Native950FarmingSpiritTreesAcceptance.NEAR)for(int rx=(near[0]>>6)-1;rx<=(near[0]>>6)+1;rx++)for(int ry=(near[1]>>6)-1;ry<=(near[1]>>6)+1;ry++)for(WorldObject o:Native950FarmingSpiritTreesAcceptance.objects((rx<<8)|ry))if(o!=null&&o.getId()==Native950FarmingSpiritTreesAcceptance.IDS[i]&&o.getPlane()==0)plots[i]=o;check(plots[i]!=null,"Mapped owned patch "+i);}
   World.getRegion(new WorldTile(2267,3368,1).getRegionId(),true);prif=World.getObjectWithId(new WorldTile(2267,3368,1),92994);check(prif!=null,"Mapped Prif source");glouron=Native950FarmingSpiritTreesAcceptance.npc();
   try(Native950QuestTestFixture f=new Native950QuestTestFixture("family71",new WorldTile(2273,3372,1))){earned(f);callbacks(f);saving(f);}try(Native950QuestTestFixture f=new Native950QuestTestFixture("family71c",new WorldTile(2273,3372,1))){corrupt(f);}finally{glouron.finish();}return null;
  }).get(240,TimeUnit.SECONDS);System.out.println("PASS Native950FarmingFamilyTreeAcceptance: "+checks+" checks");
 }
 static List<Native950Farming.Plot> earned;
 static void earned(Native950QuestTestFixture f)throws Exception{
  Native950FarmingSpiritTreesAcceptance.reset(f);f.level(Skills.FARMING,109);
  for(WorldObject o:plots){f.player.getSkills().setLevelWithoutRefresh(Skills.FARMING,114);Native950FarmingSpiritTreesAcceptance.plant(f,o,true);f.give(44022,1);f.run(2);f.useItemOnObject(44022,o);f.run(6);check(Native950Farming.plot(f.player,o).grown()&&!Native950Farming.plot(f.player,o).checked(),"Real supreme potion grows planted tree, still needs check");}
  check(!Native950FarmingSpiritTrees.learned(f.player),"Four boost-supported trees need no obsolete lesson gate");
  for(int i=0;i<3;i++)health(f,plots[i]);quest(f.player,12,true);quest(f.player,204,true);treeTalk(f,true);
  check((Native950FarmingSpiritTrees.flags(f.player)&2)==0,"Three checked trees cannot earn referral");health(f,plots[3]);earned=new ArrayList<>(Native950Farming.snapshot(f.player));
  check(Native950FarmingSpiritTrees.familyGrown(f.player),"Four actual grown and checked trees counted");
  quest(f.player,204,false);treeTalk(f,true);check((Native950FarmingSpiritTrees.flags(f.player)&2)==0,"Uncompleted Plague's End cannot earn referral");quest(f.player,204,true);
  f.talk(glouron);check(f.amount(32282)==0&&!Native950FarmingSpiritTrees.familyAvailable(f.player),"Glouron without Prif conversation cannot grant lamp");f.input.walking();
  treeTalk(f,false);check((Native950FarmingSpiritTrees.flags(f.player)&2)==0,"Opening greeting does not pre-record referral");f.response(1188,8);check((Native950FarmingSpiritTrees.flags(f.player)&2)==0,"Wrong dialogue actor does not record referral");f.cont();f.choose(2);
  check(Native950FarmingSpiritTrees.familyAvailable(f.player)&&!Native950FarmingSpiritTrees.learned(f.player),"Native greeting Continue records entitlement without lesson");
  f.clearInventory();for(int i=0;i<28;i++)f.give(526,1);f.talk(glouron);check(f.dialogue()==1184&&((Native950FarmingSpiritTrees.Talk)f.player.getDialogueManager().getDialogue()).page==5,"Documented lamp introduction precedes delivery");f.cont();
  check(f.amount(32282)==0&&!Native950FarmingSpiritTrees.familyClaimed(f.player)&&Native950FarmingSpiritTrees.familyAvailable(f.player),"Full backpack keeps earned entitlement");
  f.clearInventory();f.player.getVarsManager().setVar(4778,0x600);f.talk(glouron);f.cont();check(f.amount(32282)==1&&Native950FarmingSpiritTrees.familyClaimed(f.player),"A fresh conversation after freeing space delivers exactly one lamp and claim");
  check(f.player.getVarsManager().getBitValue(25152)==1&&(f.player.getVarsManager().getValue(4778)&0x600)==0x600,"Earned achievement bit preserves siblings");check(!Native950FarmingSpiritTrees.learned(f.player),"Claim does not invent lesson");f.cont();check(f.dialogue()==1188,"Documented post-reward menu");f.choose(5);
  check(!Native950Banking.bankable(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(32282)),"Authored unbankable lamp retained");
  double before=f.xp(Skills.FARMING);f.run(2);f.itemOption(f.slot(32282),1);check(Native950XpLamps.isOpen(f.player),"Real Rub opens authored1263");confirm(f,13);check(f.amount(32282)==1&&f.xp(Skills.FARMING)==before,"Wrong skill cannot spend fixed Farming lamp");confirm(f,21);
  check(f.amount(32282)==0&&Math.abs(f.xp(Skills.FARMING)-before-50000)<1e-6,"Fixed 50,000 Farming XP, no multipliers");confirm(f,21);check(f.xp(Skills.FARMING)==before+50000,"Stale confirmation cannot repeat lamp reward");f.talk(glouron);check(f.amount(32282)==0,"Used lamp cannot be reclaimed");f.input.walking();
 }
 static void entitlement(Native950QuestTestFixture f){f.input.walking();f.player.getControlerManager().removeControlerWithoutCheck();f.player.getActionManager().forceStop();f.player.unlock();f.clearInventory();Native950Farming.restore(f.player,earned);quest(f.player,12,true);quest(f.player,204,true);Native950FeatureState.put(f.player,215,new byte[]{2,2});glouron.setLocation(new WorldTile(2274,3372,1));f.run(2);}
 static final class Change extends Controller{
  final int mode;boolean called;Change(int m){mode=m;}public void start(){}
  public boolean canAddInventoryItem(int id,int amount){if(id!=32282||called)return true;called=true;
   if(mode==0)quest(player,12,false);
   else if(mode==1)Native950Farming.restore(player,Collections.emptyList());
   else if(mode==2)glouron.setLocation(new WorldTile(2274,3373,1));
   else if(mode==3)Native950FeatureState.put(player,215,new byte[]{3,2});
   else if(mode==4)player.getActionManager().setAction(new Native950FarmingSpiritTreesAcceptance.Replacement());
   else if(mode==5)player.getDialogueManager().getDialogue().run(1184,15);
   else if(mode==6)Native950FeatureState.put(player,999,new byte[]{4});
   else if(mode==7)player.getInventory().items.set(0,new Item(526));
   else if(mode==8)player.getControlerManager().removeControlerWithoutCheck();
   else if(mode==9){List<Native950Farming.Plot> r=new ArrayList<>(Native950Farming.snapshot(player));Native950Farming.Plot old=r.remove(0);r.add(new Native950Farming.Plot(old.objectId,old.x,old.y,old.plane,old.seedId,old.plantedAt,old.cleared,old.compost,old.harvestRemaining,old.flags,old.cycleAt));Native950Farming.restore(player,r);}
   return mode!=10;
  }
 }
 static void callbacks(Native950QuestTestFixture f){
  for(int mode=0;mode<=10;mode++){entitlement(f);Change c=new Change(mode);f.player.getControlerManager().startControler(c);f.talk(glouron);f.cont();boolean ok=mode==5;
   check(c.called,"Lamp delivery invokes controller "+mode);check(f.amount(32282)==(ok?1:0),"Callback delivery custody mode"+mode);check(Native950FarmingSpiritTrees.familyClaimed(f.player)==ok,"Callback claim custody mode"+mode);
   if(mode==3)check(Arrays.equals(Native950FeatureState.stored(f.player).get(215),new byte[]{3,2}),"Future callback state remains opaque");if(mode==4)check(f.player.getActionManager().getAction() instanceof Native950FarmingSpiritTreesAcceptance.Replacement,"Replacement action survives refusal");
   if(mode==6){check(Arrays.equals(Native950FeatureState.stored(f.player).get(999),new byte[]{4}),"Unrelated callback state preserved");Native950FeatureState.put(f.player,999,null);}
  }
  entitlement(f);f.talk(glouron);f.input.walking();f.response(1184,15);check(f.amount(32282)==0&&!Native950FarmingSpiritTrees.familyClaimed(f.player),"Walked/stale Continue preserves entitlement");
  entitlement(f);f.talk(glouron);quest(f.player,12,false);f.cont();check(f.amount(32282)==0&&!Native950FarmingSpiritTrees.familyClaimed(f.player),"Revoked quest after introduction refuses reward");
 }
 static void saving(Native950QuestTestFixture f)throws Exception{
  entitlement(f);Native950FeatureState.put(f.player,215,new byte[]{1,1});check(Native950FarmingSpiritTrees.learned(f.player)&&!Native950FarmingSpiritTrees.familyClaimed(f.player),"Old v1 lesson reads without invented claim");treeTalk(f,true);check(Arrays.equals(Native950FeatureState.stored(f.player).get(215),new byte[]{2,3}),"Earned referral migrates old lesson to v2");
  Native950QuestTestFixture saved=f.relog("family71r");try{check(Native950FarmingSpiritTrees.familyAvailable(saved.player)&&Native950FarmingSpiritTrees.familyGrown(saved.player),"Full save restores checked tree provenance and pending referral");saved.talk(glouron);saved.cont();check(saved.amount(32282)==1&&Native950FarmingSpiritTrees.familyClaimed(saved.player),"Relog entitlement claims once");saved.cont();saved.choose(5);
   Native950QuestTestFixture again=saved.relog("family71r2");try{check(again.amount(32282)==1&&Native950FarmingSpiritTrees.familyClaimed(again.player),"Full save restores exact lamp custody and claimed flag");again.clearInventory();again.talk(glouron);check(again.amount(32282)==0,"Lost lamp cannot be reclaimed after relog");Native950FarmingSpiritTrees.publish(again.player);check(again.player.getVarsManager().getBitValue(25152)==1,"Relog native achievement projection");}finally{again.close();}
  }finally{saved.close();}
 }
 static void corrupt(Native950QuestTestFixture f)throws Exception{
  entitlement(f);for(byte[] bad:new byte[][]{{3,7},{2,8},{1,2},{2},{2,7,0},{2,4},{2,5}}){Native950FeatureState.put(f.player,215,bad);f.talk(glouron);check(Native950FarmingSpiritTrees.flags(f.player)<0&&f.amount(32282)==0&&Arrays.equals(bad,Native950FeatureState.stored(f.player).get(215)),"Malformed/future record refused unchanged");}
  entitlement(f);f.talk(glouron);for(int tag=1000;tag<1008;tag++)Native950FeatureState.put(f.player,tag,new byte[16384]);f.cont();check(f.amount(32282)==0&&!Native950FarmingSpiritTrees.familyClaimed(f.player),"Full saved-progress envelope refuses grant without consuming entitlement");for(int tag=1000;tag<1008;tag++)Native950FeatureState.put(f.player,tag,null);
  byte[] future={3,7};Native950FeatureState.put(f.player,215,future);Native950QuestTestFixture saved=f.relog("family71f");try{check(Arrays.equals(future,Native950FeatureState.stored(saved.player).get(215))&&Native950FarmingSpiritTrees.flags(saved.player)<0,"Actual character codec preserves future record");}finally{saved.close();}

 }
}
