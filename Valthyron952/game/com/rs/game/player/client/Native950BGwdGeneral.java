package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Shared native room lifecycle; individual classes supply their registered boss identity. */
abstract class Native950BGwdGeneral implements Native950BossModule {
    final Native950Gwd1Room room;final Native950BossInstanceSpec spec;final Native950BossEntrances.Entrance[] entrances;
    private Native950BossBattle publicBattle;
    Native950BGwdGeneral(int faction){
        Native950BGwdGeneralPreview.register(); // BOSSAUTH gwd1: ;;nxt boss gwdfx (live preview of the generals' effects)
        room=Native950Gwd1Room.ALL[faction];
        entrances=new Native950BossEntrances.Entrance[]{new Native950BossEntrances.Entrance(room.door,room.doorTile,
            new String[]{"Open","Public encounter","Private encounter","Join private encounter","Rejoin last private encounter"},
            new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.ENTER_PUBLIC,Native950BossEntrances.Kind.ENTER_PUBLIC,Native950BossEntrances.Kind.START_PRIVATE,Native950BossEntrances.Kind.JOIN_PRIVATE,Native950BossEntrances.Kind.REJOIN_PRIVATE})};
        spec=Native950BossInstanceSpec.builder(room.key).template(Native950Instances.Template.timed(room.key,new WorldTile(room.entry.getX()-room.baseX,room.entry.getY()-room.baseY,0),new Native950Instances.Copy(room.baseX>>3,room.baseY>>3,room.copySize>>3,room.copySize>>3,0,0,0,0,0)))
            .arrival(room.entry).exit(room.lobby).grave(room.lobby).maxPlayers(200).timerMaxPlayers(1).hardMode(true,false).practice(true).spawnSpeeds(true).instanceStruct(room.normalStruct,room.hardStruct)
            .entryRefusal(p->Native950BSysGwd1Dungeon.entryRefusal(p,room.faction)).onEntered(p->Native950BSysGwd1Dungeon.spend(p,room.faction))
            .onBuilt(s->spawn(s.open(room.area,Native950BossRandom.live()))).build();
    }
    public String key(){return room.key;}
    public int[] npcIds(){return bossKey().forms.clone();}
    public int[] objectIds(){return Native950BGwdGeneralJournal.handles(room.faction)?new int[]{room.door,room.altar,Native950BGwdGeneralJournal.BOOKS[room.faction][0]}:new int[]{room.door,room.altar};} /* BOSSAUTH gwd1: the lore-book scenery */
    public List<Native950BossStanding.Row> standing(){List<Native950BossStanding.Row> result=new ArrayList<>();for(int[] spawn:Native950Gwd1Spawns.rows(room.faction))result.add(new Native950BossStanding.Row(spawn[0],spawn[1],spawn[2],spawn[3],Native950BossStanding.Action.SUPPRESS,key(),"Encounter owns boss and bodyguard lifecycle"));return result;}
    public int populateRegion(int region){if(region!=room.entry.getRegionId()||publicBattle!=null&&!publicBattle.closed())return 0;publicBattle=Native950BossBattle.open(this,bossKey(),null,room.area,Native950BossRandom.live());spawn(publicBattle);return 4;}
    private void spawn(Native950BossBattle battle){battle.setLootPolicy(Native950Gwd1Loot.policy(room));Native950Gwd1Encounter.Family family=new Native950Gwd1Encounter.Family(room,battle);for(int i=0;i<room.spawns.length;i++){int[] s=room.spawns[i];NPC n=battle.spawn(s[0],Native950Gwd1Room.tile(s[1],s[2]),Native950BGwdGeneralEncounter.create(family,i)); /* BOSSAUTH gwd1: own generals */family.npcs[i]=n;}}
    public void afterMovement(Player p,int x,int y,int plane){if(publicBattle!=null){if(room.area.contains(p))publicBattle.roster().admit(p);else publicBattle.roster().release(p);}}
    public void onLogout(Player p){if(publicBattle!=null)publicBattle.roster().release(p);}
    public void worldCleared(){publicBattle=null;}
    public boolean isAuthoredRow(int id,int x,int y,int plane){for(int[] s:room.spawns)if(id==s[0]&&x==s[1]&&y==s[2]&&plane==0)return true;return false;}
    private WorldTile source(Player p,WorldObject o){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&key().equals(s.key())?Native950BossAreas.sourceOf(s.instance(),o):o;}
    private boolean at(Player p,WorldObject o,int id,WorldTile tile){WorldTile t=source(p,o);return o!=null&&o.getId()==id&&t!=null&&t.matches(tile);}
    public boolean acceptsObject(Player p,WorldObject o,int option){return at(p,o,room.altar,room.altarTile)&&option>=1&&option<=3||at(p,o,room.door,room.doorTile)&&option>=1&&option<=5||Native950BGwdGeneralJournal.handles(room.faction)&&o!=null&&o.getId()==Native950BGwdGeneralJournal.BOOKS[room.faction][0]&&Native950BGwdGeneralJournal.accepts(p,o,option);}
    public void useObject(Player p,WorldObject o,int option){if(Native950BGwdGeneralJournal.handles(room.faction)&&o!=null&&o.getId()==Native950BGwdGeneralJournal.BOOKS[room.faction][0]){Native950BGwdGeneralJournal.take(p,o);return;} /* BOSSAUTH gwd1 */
        if(at(p,o,room.altar,room.altarTile)){if(option==3){if(!Native950BossInstances.leave(p)){if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);p.setNextWorldTile(room.lobby);}}else if(option==1)Native950BSysGwd1Dungeon.pray(p,room.faction);else p.sendMessage("There is nothing to offer at this altar.");return;}
        Native950BossInstances.Session session=Native950BossInstances.of(p);WorldTile playerSource=session!=null&&key().equals(session.key())?Native950BossAreas.sourceOf(session.instance(),p):p;
        if(playerSource!=null&&room.area.contains(playerSource)){p.sendMessage("You cannot leave through this door. Use the altar's Teleport option.");return;}
        if(option==3){String refusal=Native950BSysGwd1Dungeon.entryRefusal(p,room.faction);if(refusal!=null)p.sendMessage(refusal);else if(!Native950BossInstanceWindow.open(p,spec,()->p.withinDistance(room.doorTile,5),settings->Native950BossInstanceUi.start(p,spec,null,settings)))p.getDialogueManager().startDialogue(new Native950Gwd1InstanceDialogue(this));return;}
        Native950BossEntrances.use(this,entrances,p,o,option,spec,(who,kind)->Native950BSysGwd1Dungeon.entryRefusal(who,room.faction),(who,via)->{Native950BSysGwd1Dungeon.spend(who,room.faction);if(who.getNative950Combat()!=null)who.getNative950Combat().stop(who);who.setNextWorldTile(room.entry);if(publicBattle!=null)publicBattle.roster().admit(who);});
    }
    public WorldTile graveTile(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&key().equals(s.key())?room.lobby:room.area.contains(p)?room.entry:null;}
    public WorldTile portalDestination(){return room.lobby;}public WorldTile devTile(){return room.lobby;}
    Native950BossInstanceSpec instanceSpec(){return spec;}
    public String describe(Player p){return room.name+": public and private room with three bodyguards; "+Native950BSysGwd1Dungeon.count(p,room.faction)+" faction kills.";}
    public void verifyCacheBindings(){Native950BossDropTables.verify(key());Native950BossProfiles.verify(key());Native950BossPresentation.verify(key());Native950BossEntrances.verify(entrances);for(int[] s:room.spawns)if(!Native950BossAreas.floorFree(Native950Gwd1Room.tile(s[1],s[2]),Native950BossProfiles.profile(key(),s[0]).size))throw new IllegalStateException("Blocked GWD home "+s[0]);}
}
