package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.*;import java.util.*;
/** Nomad's Requiem final confrontation. Separate custody from unimplemented quest completion. */
final class Native950BNomad implements Native950BossModule {
 static final String KEY="nomad";
 static final WorldTile GUIDE=new WorldTile(1888,3178,0),OUTSIDE=new WorldTile(1889,3178,0),HOME=new WorldTile(3360,5860,0),ARRIVAL=new WorldTile(3360,5843,0),DOOR=new WorldTile(3359,5841,0),CENTRE=new WorldTile(3360,5852,0);
 static final Native950BossAreas.Area AREA=Native950BossAreas.rect(3346,5842,3374,5862,0);
 final Map<Integer,NPC> guides=new HashMap<Integer,NPC>();
 final Native950BossInstanceSpec spec=Native950BossInstanceSpec.builder(KEY).localSolo().timerMaxPlayers(0)
  .template(Native950Instances.Template.local(KEY,new WorldTile(16,3,0),new Native950Instances.Copy(418,730,5,5,0,0,0,0,0)))
  .arrival(ARRIVAL).exit(OUTSIDE).grave(OUTSIDE).entryRefusal(Native950BNomad::refusal)
  .onBuilt(s->{Native950BossBattle b=s.open(AREA,Native950BossRandom.live());b.setManualCredit(true);b.setAddRewards(8528,Native950BossBattle.AddRewards.TASKS_ONLY);b.setAddRewards(8529,Native950BossBattle.AddRewards.NONE);b.place(8531,HOME);}).build();
 public String key(){return KEY;}public int[] npcIds(){return new int[]{8528,8529,8531,8592,9441};}public int[] objectIds(){return new int[]{47976};}
 static boolean defeated(Player p){return Native950BossState.getInt(p,KEY,0,0)!=0;}
 static Native950BossInstances.Session session(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&KEY.equals(s.key())?s:null;}
 static String refusal(Player p){if(defeated(p))return "You have already defeated Nomad here. The Dominion Tower offers another challenge.";
  for(int[] r:new int[][]{{Skills.CONSTRUCTION,60},{Skills.HUNTER,65},{Skills.MAGIC,75},{Skills.MINING,66},{Skills.PRAYER,70}})if(p.getSkills().getLevelForXp(r[0])<r[1])return "You need level "+r[1]+" "+Skills.SKILL_NAME[r[0]]+" to confront Nomad.";
  for(int id:Native950QuestCatalog.get(162).prerequisites){Native950QuestCatalog.Quest q=Native950QuestCatalog.byDefinition(id);if(q!=null&&Native950QuestRegistry.implemented(q.key)&&Native950QuestRegistry.status(p,q.key)!=2)return "You must complete "+q.name+" first.";}return null;}
 public boolean handlesNpc(Player p,NPC n,int option){if(n==null||option!=1)return false;if(n==guides.get(n.getRegionId()))return true;Native950BossInstances.Session s=session(p);return s!=null&&n.getId()==8531&&Native950BossBattle.of(n)==s.battle();}
 public void interactNpc(Player p,NPC n,int option){if(!handlesNpc(p,n,option))return;if(n.getId()==8592){if(defeated(p)){p.sendMessage("You have defeated Nomad in his temple.");return;}p.getDialogueManager().startDialogue(new Native950NomadDialogue(this,n));return;}Native950BossInstances.Session s=session(p);String no=refusal(p);if(no!=null){p.sendMessage(no);return;}s.battle().remove(n);NPC boss=s.battle().spawn(8528,HOME,new Native950BNomadEncounter());s.battle().fight(boss).setTarget(p);p.sendMessage("Nomad: I can't have you telling others of what you've learnt!");}
 public boolean acceptsObject(Player p,WorldObject o,int option){Native950BossInstances.Session s=session(p);return option==1&&s!=null&&o!=null&&o.getId()==47976&&Native950BBarrelchest.same(o,s.instance().tileOf(DOOR));}
 public WorldTile approach(Player p,WorldObject o,int option){return acceptsObject(p,o,option)?session(p).instance().tileOf(ARRIVAL):null;}
 public void useObject(Player p,WorldObject o,int option){if(!acceptsObject(p,o,option))return;if(Native950BossStatus.stacks(p,"nomad-disintegrate")>0){p.sendMessage("Nomad: And where do you think you are going?");return;}Native950BossInstances.leave(p);}
 public String teleportRefusal(Player p,WorldTile to){return session(p)!=null&&Native950BossStatus.stacks(p,"nomad-disintegrate")>0?"You cannot escape while Nomad is charging Disintegrate.":null;}
 public String safeDeath(Player p){return session(p)!=null?"Nomad's final confrontation is a safe death. You keep your belongings.":null;}
 public WorldTile graveTile(Player p){return session(p)==null?null:new WorldTile(OUTSIDE);}public WorldTile respawnTile(Player p){return graveTile(p);}
 public int populateRegion(int region){if(region!=GUIDE.getRegionId()||guides.containsKey(region))return 0;NPC n=NPC.createNative950Diagnostic(8592,GUIDE);Native950World.getInstance().addAuthoredNpc(n,null,0);guides.put(region,n);return 1;}
 public boolean isAuthoredRow(int id,int x,int y,int z){return id==8592&&x==GUIDE.getX()&&y==GUIDE.getY()&&z==0;}public void worldCleared(){guides.clear();}
 public WorldTile devTile(){return new WorldTile(OUTSIDE);}
 public void verifyCacheBindings(){Native950QuestPinFile.verify("/native950/bosses/nomad/pins.properties");Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);if(!Native950BossAreas.floorFree(HOME,2)||!Native950BossAreas.floorFree(ARRIVAL,1)||!Native950BossAreas.floorFree(GUIDE,1))throw new IllegalStateException("Nomad map changed");}
}
