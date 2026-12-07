package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.Skills;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** Real cache-mapped workshop parent objects, native37 and orange/blue child resolution. */
public final class Native950SmithingWorkshopFormsAcceptance {
 static int checks,inputs;static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static Native950ForgeUi ui(Native950QuestTestFixture f)throws Exception{java.lang.reflect.Field fld=Native950Interactions.class.getDeclaredField("forgeUi");fld.setAccessible(true);return (Native950ForgeUi)fld.get(f.input);}
 static void select(Native950QuestTestFixture f,int id,boolean smelt)throws Exception{int[] p=Native950ForgeUi.pathForProduct(id,smelt),m=Native950ForgeUi.materialPath(p[0],smelt);f.button(37,m[0],1,m[1],m[2]);f.button(37,p[1],1,p[2],p[3]);check(ui(f).selectedProduct()==id,"Exact native37 product selected");}
 static void open(Native950QuestTestFixture f,WorldObject o,int op,int child)throws Exception{f.input.walking();f.approach(o);f.run(2);f.objectClick(o,op,child);f.run(5);}
 public static void main(String[]a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS actual workshop furnace/forge forms: "+checks+" checks, "+inputs+" encrypted inputs");}
 static void run()throws Exception{Native950SmithingWorkshop.resetInjector();Native950SmithingWorkshopEffects.verify();try(Native950QuestTestFixture f=new Native950QuestTestFixture("forge-forms",new WorldTile(3040,3339,0))){
  f.level(Skills.SMITHING,99);f.level(Skills.FIREMAKING,99);f.level(Skills.CRAFTING,99);Map<Integer,List<WorldObject>> map=new HashMap<>();
  for(int x=3035;x<=3063;x++)for(int y=3332;y<=3348;y++)for(int slot=0;slot<4;slot++){WorldTile t=new WorldTile(x,y,0);WorldObject o=World.getRegion(t.getRegionId()).getObjectWithSlot(0,x&63,y&63,slot);if(Native950SmithingWorkshopEffects.station(o))map.computeIfAbsent(o.getId(),k->new ArrayList<>()).add(o);}
  check(map.containsKey(120048)&&map.containsKey(120049)&&map.containsKey(120050),"Real cache map has ordinary/burial forges and furnace parents: "+map.keySet());
  check(map.get(120048).size()==6&&map.get(120050).size()==2,"Actual workshop has six ordinary forges and two furnaces");
  WorldObject forge=map.get(120048).get(0),burial=map.get(120049).get(0),furnace=map.get(120050).get(0);
  for(boolean active:new boolean[]{false,true}){
   Native950SmithingWorkshop.resetInjector();if(active)Native950SmithingWorkshop.extendInjector();f.run(1);check(((f.varps.get(5730)>>22)&1)==(active?1:0),"Authored colour bit30934 reaches actual native channel");
   int forgeId=active?113264:113263,burialId=active?120051:113267,furnaceId=active?113266:113265;
   for(List<WorldObject> list:map.values())for(WorldObject o:list){check(Native950Mining.current(o),"Authored world parent identity preserved");check(o.getDefinitions().configFileId==30934,"Actual parent binds exact colour varbit");check(Native950SmithingWorkshopEffects.definition(o).id==(o.getId()==120048?forgeId:o.getId()==120049?burialId:furnaceId),"Every mapped parent exposes matching authored colour child");}
   f.clearInventory();for(Item in:Native950Smithing.recipeFor(1205).consumed())f.give(in.getId(),in.getAmount());f.give(2347,1);open(f,forge,4,forgeId);check(ui(f).isOpen()&&f.opened(1477,727,37),"Actual ordinary forge child opens native37");select(f,1205,false);f.button(37,163,1,-1,-1);f.run(5);check(Native950SmithingProject.of(f.player)!=null&&Native950SmithingProject.of(f.player).productId==1205&&f.amount(2349)==0,"Native forge starts exact heated dagger project; refusal="+Native950Smithing.recipeFor(1205).refusal(f.player)+" bars="+f.amount(2349));
   Native950SmithingProject project=Native950SmithingProject.of(f.player);project.heat=0;project.save(f.player);open(f,forge,1,forgeId);f.run(30);check(Native950SmithingProject.of(f.player).heat()>0,"Actual orange/blue Heat route restores project heat");
   f.clearInventory();open(f,burial,4,burialId);check(ui(f).isOpen(),"Actual burial forge child opens native37");check(Native950Smithing.forgeKind(burial)==188,"Burial parent retains distinct recipe station");
   f.clearInventory();f.give(436,2);f.give(438,2);open(f,furnace,1,furnaceId);check(ui(f).isOpen()&&Native950Crafting.isStation(furnace),"Actual furnace opens native37 including Crafting station support");select(f,2349,true);f.button(37,35,1,1,-1);f.button(37,163,1,-1,-1);f.run(20);check(f.amount(2349)==2&&f.amount(436)==0&&f.amount(438)==0,"Native parent smelts selected two bars");
   int before=Native950MetalBank.amount(f.player,2349);open(f,furnace,2,furnaceId);check(f.amount(2349)==0&&Native950MetalBank.amount(f.player,2349)==before+2,"Parent furnace direct Deposit-all retains metal-bank transaction");
   f.input.walking();f.objectClick(furnace,1,active?113265:113266);f.run(3);check(!ui(f).isOpen(),"Forged inactive child cannot open menu");
  }
  Native950SmithingWorkshop.resetInjector();f.run(1);check(((f.varps.get(5730)>>22)&1)==0,"Expiry clears blue forge/furnace colour bit");check(!Native950SmithingWorkshopEffects.station(new WorldObject(120048,10,0,3200,3200,0)),"Special parent admission remains local to real workshop");inputs=f.inputs;
 }finally{Native950SmithingWorkshop.resetInjector();}}
}



