package com.rs.tools.instancing;
import com.rs.cache.Cache;import com.rs.game.WorldTile;import com.rs.game.player.Player;import com.rs.game.player.Skills;import com.rs.game.player.client.*;import io.netty.channel.embedded.EmbeddedChannel;import java.nio.file.*;import java.util.*;
/** Explicit new-account QA fixture. Refuses every existing account; no credentials or binary editing. */
public final class HousingFixtureAccount {
 public static void main(String[] args)throws Exception{
  if(args.length!=3)throw new IllegalArgumentException("Usage: HousingFixtureAccount <950-cache> <profile-directory> <new-username>");
  String username=Native950Save.canonicalUsername(args[2]);Path directory=Paths.get(args[1]).toAbsolutePath().normalize();
  Native950SaveStore store=new Native950SaveStore(directory);if(store.load(username)!=null)throw new IllegalStateException("Account already exists; nothing changed: "+username);
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950HousingCatalog.verifyCacheBindings();
  Native950HousingState house=Native950HousingState.EMPTY.withOwned(true).withTutorial(7)
   .putRoom(new Native950HousingState.Room(1,1,20,20,0,0,0,false,new int[4]))
   .withStored(Native950HousingTutorial.CHAIR,1).withStored(61929,2).withStored(61957,2);
  for(int item:house.storage().keySet())if(Native950HousingCatalog.furniture(item)==null)throw new IllegalStateException("Missing paired furniture "+item);
  EmbeddedChannel channel=new EmbeddedChannel();Player p=Player.createNative950(username,new WorldTile(2939,3223,0),channel);house.commit(p);
  int[] inventory=new int[28],amounts=new int[28],equipment=new int[19];Arrays.fill(inventory,-1);Arrays.fill(equipment,-1);
  int[] items={2347,8794,995,61929,61957,960,960,960,960,1539};int[] counts={1,1,10000000,1,1,1,1,1,1,100};
  for(int i=0;i<items.length;i++){inventory[i]=items[i];amounts[i]=counts[i];}
  Native950Save.Skills original=Native950Save.Skills.fresh();short[] levels=original.levels();double[] xp=original.xp();levels[Skills.CONSTRUCTION]=99;xp[Skills.CONSTRUCTION]=Skills.getXPForLevel(Skills.CONSTRUCTION,99);
  Native950Save save=new Native950Save(username,2939,3223,0,inventory,amounts,new int[0],new int[0],equipment,new int[19],false,new Native950Save.Skills(levels,xp),null,null,null,null,Native950SkillProgress.capture(p));
  if(store.load(username)!=null)throw new IllegalStateException("Account appeared during preparation; nothing changed: "+username);
  store.save(save);Native950Save loaded=store.load(username);Native950HousingState restored=Native950HousingState.decode(loaded.skillProgress().features().get(Native950HousingState.TAG));
  if(restored.tutorialStage!=7||restored.stored(61880)!=1||loaded.x()!=2939||loaded.skills().levels()[Skills.CONSTRUCTION]!=99)throw new IllegalStateException("Fixture round-trip failed");
  channel.finishAndReleaseAll();System.out.println("CREATED new disposable housing account "+username+" in "+directory+"; stage7, Construction99,10m coins, tools/materials, stored tutorialchair+2chairs+2tables. Existing profiles unchanged.");System.exit(0);
 }
}
