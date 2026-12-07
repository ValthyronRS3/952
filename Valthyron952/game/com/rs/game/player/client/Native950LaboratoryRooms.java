package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Persistent room actors and exact cache barrier slots; linkage limitations are in the data dossier. */
final class Native950LaboratoryRooms {
    final Native950LaboratoryRun run;
    final Map<Integer,NPC> actors=new LinkedHashMap<>();
    final Set<NPC> owned=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
    final List<Gate> gates=new ArrayList<>();
    final Map<Player,Long> adrenalineDebuff=new IdentityHashMap<>();
    static final int[][] MINIS={{25697,5074,9029},{25693,4985,9170},{25689,5026,9122},{25695,5009,9120},{25696,5102,9106},{25698,5094,9235},{25694,5090,9104},{25690,5046,9146},{25699,4988,9213},{25691,5061,9118},{25692,5035,9111},{25688,5102,9262},{25700,4973,8996}};
    Native950LaboratoryRooms(Native950LaboratoryRun run) {
        this.run=run;Native950AchievementLaboratoryMinis.verify();
        if(run.progress.minibosses==0){List<Integer> chosen=new ArrayList<>();for(int i=0;i<13;i++)chosen.add(i);Native950BossRandom random=Native950BossRandom.seeded(run.progress.seed);for(int i=chosen.size()-1;i>0;i--)Collections.swap(chosen,i,random.between(0,i));for(int i=0;i<(Native950EliteDungeonSpotlight.active(2)?5:4);i++)run.progress.minibosses|=1<<chosen.get(i);}
        for(Map<String,String> row:Native950BossDataTable.load(run.KEY,"rooms.tsv")) {
            int index=n(row,"index");if(!run.progress.done(index))spawn(index,n(row,"npcId"),new WorldTile(n(row,"x"),n(row,"y"),0),false);
        }
        for(int i=0;i<MINIS.length;i++)if((run.progress.minibosses&(1<<i))!=0&&!run.progress.done(200+i))spawnMini(i);
        for(Map<String,String> row:Native950BossDataTable.load(run.KEY,"barriers.tsv"))gates.add(new Gate(row));
        update();
    }
    NPC spawn(int index,int id,WorldTile at,boolean mini) {
        run.battle.setAddRewards(id,Native950BossBattle.AddRewards.TASKS_ONLY);
        Native950LaboratoryMob script=new Native950LaboratoryMob(this,index,mini);
        NPC npc=run.battle.spawn(id,at,run.profile(id),script);if(npc!=null)owned.add(npc);if(index>=0)actors.put(index,npc);return npc;
    }
    NPC spawnMini(int mini) {int[] n=MINIS[mini];return spawn(200+mini,n[0],new WorldTile(n[1],n[2],0),true);}
    void defeated(int index,NPC npc,boolean mini) {
        if(index<0||run.progress.done(index))return;
        run.progress.mark(index);update();run.save();
        for(Player p:Native950BossLoot.ranking(run.battle,npc).keySet()){
            Native950AchievementEliteDungeonKills.laboratory(run,p,npc,index,mini);
            if(mini)Native950BSysEliteDungeons.tokens(p,run.progress.story?500:5000);
            Native950LaboratoryLoot.mob(run,npc,p,mini);
        }
    }
    void update(){for(Gate gate:gates)gate.update();}
    int adrenalineGain(Player p,int amount){return adrenalineDebuff.getOrDefault(p,0L)>Native950BossClock.now()?amount/2:amount;}
    static int n(Map<String,String> row,String key){return Integer.parseInt(row.get(key));}
    final class Gate {
        final int id,type,rotation,openId,needed;final int[] links;final WorldTile source;boolean opened;Native950BossObjects.Handle handle;
        Gate(Map<String,String> row){
            id=n(row,"id");type=n(row,"type");rotation=n(row,"rotation");openId=n(row,"openId");needed=n(row,"needed");source=new WorldTile(n(row,"x"),n(row,"y"),0);
            String[] raw=row.get("links").split(",");links=new int[raw.length];for(int i=0;i<raw.length;i++)links[i]=Integer.parseInt(raw[i]);
            WorldObject o=World.getObjectWithSlot(run.tile(source),Region.OBJECT_SLOTS[type]);
            if(o==null||o.getId()!=id||o.getType()!=type||o.getRotation()!=rotation)throw new IllegalStateException("Changed Laboratory barrier slot "+source+" expected "+id);
        }
        void update(){if(opened)return;int count=0;for(int link:links)if(link>=277&&link<=279?(run.progress.bosses&(1<<(link-277)))!=0:run.progress.done(link))count++;if(count<needed)return;opened=true;if(openId>=0)handle=run.battle.placeObject(openId,type,rotation,source,0);else handle=Native950BossObjects.hide(run.battle,id,type,source);}
    }
}
