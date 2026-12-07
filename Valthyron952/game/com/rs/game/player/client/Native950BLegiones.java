package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;

/** Six key-funded laboratories. Each key pays for exactly one spawn, including an abandoned attempt. */
final class Native950BLegiones implements Native950BossModule {
    static final int KEY=28445;
    // door, arrival, wiki spawn, copy origin and dimensions, room bounds (all source plane 1)
    static final int[][] LABS={
        {1025,632,1023,632,1016,641,125,78,4,5,1003,631,1028,660},
        {1106,671,1106,673,1107,682,136,83,4,4,1095,673,1118,692},
        {1099,665,1099,663,1108,649,136,80,4,4,1096,643,1119,663},
        {1175,633,1174,633,1163,626,144,77,4,3,1153,618,1174,634},
        {1191,634,1193,634,1203,630,148,77,4,4,1192,620,1212,639},
        {1184,621,1184,620,1183,606,145,74,5,4,1168,598,1197,620}
    };
    final Native950BossInstanceSpec[] specs=new Native950BossInstanceSpec[6];
    final Map<Native950BossInstances.Session,Integer> rooms=new IdentityHashMap<>();
    Native950BLegiones(){for(int index=0;index<6;index++){
        final int lab=index;int[] a=LABS[index];WorldTile entry=tile(a[2],a[3]);
        specs[index]=Native950BossInstanceSpec.builder(key()).localSolo()
            .template(Native950Instances.Template.local(key()+"-"+index,new WorldTile(a[2]-a[6]*8,a[3]-a[7]*8,0),new Native950Instances.Copy(a[6],a[7],a[8],a[9],1,0,0,0,0)))
            .arrival(entry).exit(outside(index)).grave(outside(index)).entryRefusal(this::entryRefusal)
            .onBuilt(s->{rooms.put(s,lab);build(s,lab);}).onEntered(p->p.getInventory().deleteItem(KEY,1)).build();
    }}
    public String key(){return "legiones";}
    static WorldTile tile(int x,int y){return new WorldTile(x,y,1);}
    static WorldTile outside(int lab){int[] a=LABS[lab];return tile(a[0]+(lab==3?1:0),a[1]+(lab==5?1:0));}
    static Native950BossAreas.Area arena(int lab){int[] a=LABS[lab];return Native950BossAreas.rect(a[10],a[11],a[12],a[13],1);}
    public int[] objectIds(){return new int[]{84726,84727,84728,84729,84730,84731,84732,84733,84734,84735,84736,84737};}
    public int[] itemIds(){return new int[]{KEY};}
    private String entryRefusal(Player p){if(p.getSkills().getLevel(Skills.SLAYER)<95)return "You need level 95 Slayer to enter this laboratory.";return p.getInventory().containsItem(KEY,1)?null:"You need an Ascension Keystone to summon a Legio.";}
    private int entry(WorldObject o){int lab=o.getId()-84726;if(lab<0||lab>5||o.getPlane()!=1)return -1;int[] a=LABS[lab];return o.getX()==a[0]&&Math.abs(o.getY()-a[1])<=(lab==3?1:0)||lab==5&&o.getY()==621&&o.getX()==1183?lab:-1;}
    private int exit(Player p,WorldObject o){Native950BossInstances.Session s=Native950BossInstances.of(p);Integer lab=rooms.get(s);if(lab==null||o.getId()!=84732+lab)return -1;WorldTile t=s.instance().tileOf(tile(lab==4?1192:LABS[lab][2],LABS[lab][3]));return t!=null&&o.getPlane()==t.getPlane()&&Math.abs(o.getX()-t.getX())<=(lab==5?1:0)&&Math.abs(o.getY()-t.getY())<=(lab==3?1:0)?lab:-1;}
    public boolean acceptsObject(Player p,WorldObject o,int option){return p!=null&&o!=null&&(option==1&&entry(o)>=0||(option==1||option==2)&&exit(p,o)>=0);}
    public void useObject(Player p,WorldObject o,int option){
        if(!acceptsObject(p,o,option))return;int lab=entry(o);
        if(lab>=0){if(Native950Instances.of(p)!=null){p.sendMessage("Leave your current instance first.");return;}Native950BossInstances.create(p,specs[lab],new Native950BossInstances.Settings());return;}
        Native950BossInstances.Session s=Native950BossInstances.of(p);Integer current=rooms.get(s);
        if(current==null)return;if(option==2){Native950BossInstances.leave(p);return;}
        final int chosen=current;
        p.getDialogueManager().startDialogue(new Dialogue(){
            public void start(){sendOptionsDialogue("Laboratory exit","Summon another Legio (one keystone).","Leave the laboratory.","Stay here.");}
            public void run(int face,int component){if(face!=1188||component!=OPTION_1&&component!=OPTION_2&&component!=OPTION_3)return;
                end();if(Native950BossInstances.of(p)!=s)return;if(component==OPTION_2)Native950BossInstances.leave(p);else if(component==OPTION_1)restart(p,s,chosen);}
            public void finish(){}
        });
    }
    boolean restart(Player p,Native950BossInstances.Session s,int lab){
        if(s==null||s!=Native950BossInstances.of(p)||!Objects.equals(rooms.get(s),lab))return false;
        for(NPC n:s.battle().npcs())if(n.getId()>=17149&&n.getId()<=17154&&!n.isDead()&&!n.hasFinished()){p.sendMessage("Defeat the current Legio before summoning another.");return false;}
        String why=entryRefusal(p);if(why!=null){p.sendMessage(why);return false;}
        build(s,lab);p.getInventory().deleteItem(KEY,1);return true;
    }
    public boolean acceptsItemOnObject(Player p,WorldObject o,int item){return p!=null&&o!=null&&item==KEY&&entry(o)>=0;}
    public void useItemOnObject(Player p,WorldObject o,int slot,int item){if(acceptsItemOnObject(p,o,item)&&p.getInventory().getItem(slot)!=null&&p.getInventory().getItem(slot).getId()==KEY)useObject(p,o,1);}
    private void build(Native950BossInstances.Session session,int lab){
        Native950BossBattle b=session.open(arena(lab),Native950BossRandom.live());for(int id:new int[]{17144,17145,17146})b.setAddRewards(id,Native950BossBattle.AddRewards.TASKS_ONLY);
        int[] a=LABS[lab];b.spawn(17149+lab,tile(a[4],a[5]),new Native950BLegionesEncounter(lab));
    }
    public void worldTick(){rooms.keySet().removeIf(s->s.instance().released());}
    public void worldCleared(){rooms.clear();}
    public WorldTile portalDestination(){return outside(0);}
    public WorldTile devTile(){return outside(0);}
    public void verifyCacheBindings(){Native950BossProfiles.verify(key());Native950BossPresentation.verify(key());for(int[] a:LABS)if(!Native950BossAreas.floorFree(tile(a[4],a[5]),1))throw new IllegalStateException("Legio spawn is blocked");}
}
