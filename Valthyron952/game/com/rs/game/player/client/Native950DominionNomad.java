package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import java.util.*;
/** Current Special 4: two consecutive real Nomad fights, one Tower victory, no quest reward callback. */
final class Native950DominionNomad {
 static final WorldTile HOME=new WorldTile(3685,6239,2),CENTRE=new WorldTile(3679,6239,2),ARRIVAL=new WorldTile(3673,6240,2);
 static final WorldTile[] MIRRORS={new WorldTile(3677,6236,2),new WorldTile(3682,6236,2),new WorldTile(3677,6242,2),new WorldTile(3682,6242,2)};
 static final Native950BossAreas.Area AREA=Native950BossAreas.rect(3665,6224,3694,6255,2);
 final Native950BDominionTower module;final Native950BossInstances.Session session;final Native950BossBattle battle;final Player player;
 NPC npc;Native950BNomadEncounter encounter;int defeated;boolean complete,transition;
 Native950DominionNomad(Native950BDominionTower m,Native950BossInstances.Session s,Native950BossBattle b,Player p){module=m;session=s;battle=b;player=p;}
 static String refusal(Player p){String no=Native950BDominionTower.towerRefusal(p);return no!=null?no:Native950QuestRegistry.status(p,162)!=2?"Complete Nomad's Requiem before this Dominion Tower match.":null;}
 void spawn(){transition=false;encounter=new Native950BNomadEncounter(HOME,CENTRE,MIRRORS,14499,9441,q->won());npc=battle.spawn(14498,HOME,encounter);battle.after(1,"target-dominion-nomad",b->{if(!complete&&encounter.fight!=null)encounter.fight.setTarget(player);});}
 void won(){if(complete||transition||npc==null||!npc.isDead())return;transition=true;defeated++;if(defeated==2){complete=true;module.wonSpecial(player,4,2930);player.sendMessage("You have defeated both Nomads. You earn 2,930 Dominion Factor.");return;}player.sendMessage("A second Nomad enters the arena. The match continues!");battle.after(5,"second-dominion-nomad",b->{if(complete||player.isDead()||session.members().isEmpty())return;if(Native950BossBattle.of(npc)==battle)battle.remove(npc);spawn();});}
 void died(){complete=true;transition=false;if(encounter!=null)encounter.clearSpecials();}
 static void verify(){for(WorldTile t:MIRRORS)if(!Native950BossAreas.floorFree(t,2))throw new IllegalStateException("Dominion Nomad mirror footprint blocked "+t);if(!Native950BossAreas.floorFree(HOME,2)||!Native950BossAreas.floorFree(ARRIVAL,1))throw new IllegalStateException("Dominion Nomad source map blocked");}
}

