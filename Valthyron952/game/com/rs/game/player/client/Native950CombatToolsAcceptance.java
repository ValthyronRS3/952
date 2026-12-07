package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.player.Player;import com.rs.utils.Utils;
import io.netty.channel.embedded.EmbeddedChannel;import java.io.*;import java.nio.file.*;import java.util.*;import java.util.concurrent.TimeUnit;
/** Paired-cache synthetic-player checks; no sockets, existing player files, live screenshots or cache writes. */
public final class Native950CombatToolsAcceptance {
 private static int checks;
 private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{try{
  System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950Abilities.verify();Native950CombatPreferences.verifyCacheBindings();
  com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
  Native950World world=Native950World.getInstance();world.manualTicksForTest(true);world.execute(()->{Native950BossHooks.preload();run();return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS Native950CombatToolsAcceptance: "+checks+" checks; real-cache boss/ordinary/passive inspection, ten-preset equipment transaction switching, guarded row input, opaque preference preservation, atomic profile roundtrip, opt-in bounded recorder and observational state comparison. No client rendering.");System.exit(0);
 }catch(Throwable failure){failure.printStackTrace();System.exit(1);}}
 private static byte[] feature(Player p)throws Exception{ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.stored(p).encode(new DataOutputStream(bytes));return bytes.toByteArray();}
 private static Player player(String name,EmbeddedChannel channel){Player p=Player.createNative950(name,new WorldTile(3217,3258,0),channel);p.setActive(true);Native950World.installVarpSink(p);Native950ActionBar.attach(p);return p;}
 private static void run()throws Exception{
  EmbeddedChannel a=new EmbeddedChannel(),b=new EmbeddedChannel();Player p=player("combattools-a",a),other=player("combattools-b",b);
  try{
   byte[] before=feature(p);int live=Native950BossBattle.live().size();
   String boss=String.join("\n",Native950CombatInspector.npc(50));check(boss.contains("boss module king-black-dragon"),"boss owner");check(boss.contains("Authored base profile"),"boss source profile");check(boss.contains("Life points="),"exact source LP");
   String passive=String.join("\n",Native950CombatInspector.npc(24003));check(passive.contains("without an authored combat profile"),"passive owner without fabricated profile");
   String ordinary=String.join("\n",Native950CombatInspector.npc(12353));check(ordinary.contains("ordinary-creature resolver"),"ordinary owner");check(ordinary.contains("profile admitted"),"ordinary admitted");
   check(String.join(" ",Native950CombatInspector.npc(-1)).contains("invalid NPC"),"invalid ID refusal");check(Arrays.equals(before,feature(p))&&live==Native950BossBattle.live().size(),"inspection leaves saved features and battles unchanged");
   Native950ActionBar.command(p,new String[]{"1","Punish"});check(Native950AbilityPresets.save(p,9).startsWith("Saved"),"save tenth preset");byte[] tenth=Native950ActionBar.snapshot(p);
   Native950ActionBar.command(p,new String[]{"1","Backhand"});check(!Arrays.equals(tenth,Native950ActionBar.snapshot(p)),"distinct bar fixture");
   check(Native950CombatPreferences.command(p,"bind 1 1 10").contains("saved"),"bind tenth preset");check(Native950CombatPreferences.command(p,"enabled on").contains("saved"),"enable binding");
   p.getInventory().items.set(0,new Item(1277,1));Native950Containers containers=new Native950Containers(p,new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops());
   check(containers.equip(0,1277).moved==1,"actual equipment transaction");check(Arrays.equals(tenth,Native950ActionBar.snapshot(p)),"successful equip switches tenth preset");
   Native950ActionBar.command(p,new String[]{"1","Backhand"});byte[] different=Native950ActionBar.snapshot(p);check(containers.equip(0,1277).moved==0,"stale equipment refused");check(Arrays.equals(different,Native950ActionBar.snapshot(p)),"refused transaction does not switch");
   Native950CombatPreferences.command(p,"preset-switch off");Native950CombatPreferences.equipmentChanged(p,true);check(Arrays.equals(different,Native950ActionBar.snapshot(p)),"bank preset switch preference respected");
   Native950CombatPreferences.command(p,"preset-switch on");Native950CombatPreferences.equipmentChanged(p,true);check(Arrays.equals(tenth,Native950ActionBar.snapshot(p)),"bank preset switch enabled");
   Native950ActionBar.command(p,new String[]{"1","Backhand"});Native950CombatPreferences.command(p,"bind 1 1 9");Native950CombatPreferences.equipmentChanged(p,false);check(Arrays.equals(different,Native950ActionBar.snapshot(p)),"empty preset does not clear bar");
   check(Native950CombatPreferences.select(p,10496),"numeric selection");check(!Native950CombatPreferences.value(other,0),"other player lacks selection");check(Native950CombatPreferences.value(p,1)&&Native950CombatPreferences.numeric(p)==1,"owner selection consumed");check(!Native950CombatPreferences.value(p,0),"selection replay refused");
   Native950CombatPreferences.select(p,10496);Native950CombatPreferences.command(p,"shift off");check(!Native950CombatPreferences.value(p,0),"intervening edit revokes selection");check(!Native950CombatPreferences.shiftDrop(p),"shift saved");
   Native950CombatPreferences.select(p,10496);Native950CombatPreferences.close(p);check(!Native950CombatPreferences.value(p,0),"close revokes selection");
   byte[] progress=Native950SkillProgress.capture(p).encode();Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(progress))).restore(other);Native950ActionBar.attach(other);
   check(Arrays.equals(Native950CombatPreferences.raw(p),Native950CombatPreferences.raw(other)),"preferences survive profile roundtrip");check(Native950AbilityPresets.decode(Native950FeatureState.stored(other).get(35))[9].bar!=null,"tenth named preset preserved");
   byte[] opaque={99,1,2,3};Native950FeatureState.put(p,42,opaque);check(!Native950CombatPreferences.command(p,"numeric 0").equals("Combat preferences saved."),"unknown-version edit refused");check(Arrays.equals(opaque,Native950CombatPreferences.raw(p)),"unknown bytes retained");Native950CombatPreferences.equipmentChanged(p,false);check(Arrays.equals(different,Native950ActionBar.snapshot(p)),"unknown bytes cannot switch bar");
   Native950FeatureState.put(p,42,Native950CombatPreferences.raw(other));
   Path evidence=Files.createTempDirectory("combattools-evidence-");System.setProperty("valthyron952.combatQaRoot",evidence.toString());
   byte[] saved=Native950SkillProgress.capture(p).encode(),bar=Native950ActionBar.snapshot(p);int hp=p.getHitpoints(),adrenaline=p.getCombatDefinitions().getSpecialAttackPercentage(),x=p.getX(),y=p.getY();Item worn=p.getEquipment().getItem(3);
   check(!Native950CombatQa.enabled(p),"recorder default off");Native950CombatQa.event(p,"combat.hit","damage",123);check(!Files.list(evidence).findAny().isPresent(),"off records nothing");
   check(Native950CombatQa.command(p,"start").startsWith("Combat QA started"),"opt-in start");check(Native950CombatQa.enabled(p)&&!Native950CombatQa.enabled(other),"player isolation");
   Native950CombatQa.event(p,"ability.request","struct",14730,"source","test");Native950CombatQa.event(p,"ability.accepted","struct",14730);Native950CombatQa.event(p,"combat.hit","damage",10);Native950CombatQa.command(p,"mark tab\tline\nmarker");
   check(Native950CombatQa.coverage(p).contains("ability.request=1"),"event coverage reports observations");Native950CombatQa.close(p,"test");
   long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);while(Native950CombatQa.status(p).contains("finalizing")&&System.nanoTime()<deadline)Thread.sleep(10);
   check(Native950CombatQa.status(p).startsWith("Combat QA completed:"),"durable completion");check(!Native950CombatQa.enabled(p),"stop disables hooks");
   check(Arrays.equals(saved,Native950SkillProgress.capture(p).encode())&&Arrays.equals(bar,Native950ActionBar.snapshot(p)),"recording preserves encoded character progression/features and action bar");
   check(hp==p.getHitpoints()&&adrenaline==p.getCombatDefinitions().getSpecialAttackPercentage()&&x==p.getX()&&y==p.getY()&&worn==p.getEquipment().getItem(3),"recording preserves vitals/tile/equipment identity");
  }finally{Native950CombatQa.close(p,"cleanup");Native950CombatQa.close(other,"cleanup");Native950ActionBar.close(p);Native950ActionBar.close(other);a.finishAndReleaseAll();b.finishAndReleaseAll();System.clearProperty("valthyron952.combatQaRoot");}
 }
}
