package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import java.util.*;
/** Discord rolls its damage type at impact; Confusion interrupts the target's attack; Madness respects inventory space. */
final class Native950BChaosElementalEncounter implements Native950BossEncounter {
    private static final Native950BossAttacks ATTACKS=Native950BossAttacks.load(Native950BChaosElemental.KEY);
    private static final String[] TYPES={"Discord melee","Discord ranged","Discord magic"};
    public void attached(Native950BossFight f){f.setDefences(Native950BossProfiles.defences(Native950BChaosElemental.KEY,3200));f.setRespawn(Native950BossFight.Respawn.ENGINE);Native950BossHud.track(f.battle(),f.npc(),4928);}
    public void died(Native950BossFight f,Player credited){Native950BossHud.untrack(f.battle(),f.npc());}
    public void respawned(Native950BossFight f){Native950BossHud.track(f.battle(),f.npc(),4928);}
    public Native950BossAreas.Area arena(Native950BossFight f){return Native950BChaosElemental.ARENA;}
    public boolean tick(Native950BossFight f){
        final Player p=f.target();if(p==null||f.npc().isDead()||f.now()<f.nextAttackTick()||!f.lineOfSight(p,16))return false;
        f.setNextAttack(4);f.animate(5443);int chosen=f.random().weighted(Arrays.asList(0,1,2),new double[]{2,1,1});
        // The three projectile colour mappings are unverified. Do not invent presentation IDs.
        f.battle().after(2,"Chaos Elemental attack",b->{
            if(chosen==0){f.hit(p,ATTACKS.attack(TYPES[f.random().between(0,2)]));return;}
            if(f.npc().isDead()||p.isDead()||p.hasFinished()||!b.arena().contains(p))return;
            if(chosen==1)confuse(f,p);else madness(f,p);
        });return false;
    }
    private void confuse(Native950BossFight f,Player p){
        if(f.distance(p)>20)return;List<WorldTile> destinations=new ArrayList<WorldTile>();
        for(int x=f.npc().getX()-20;x<=f.npc().getX()+20;x++)for(int y=Math.max(3905,f.npc().getY()-20);y<=f.npc().getY()+20;y++){
            WorldTile tile=new WorldTile(x,y,0);if(Native950BChaosElemental.ARENA.contains(tile)&&Native950BossAreas.floorFree(tile,1)&&!(x>=f.npc().getX()&&x<f.npc().getX()+3&&y>=f.npc().getY()&&y<f.npc().getY()+3))destinations.add(tile);
        }
        if(destinations.isEmpty())return;f.relocate(p,f.random().pick(destinations),Native950BossFight.Relocate.TELEPORT);f.owner().cancelAttack(p);
    }
    static int madness(Native950BossFight f,Player p){
        boolean wearing=false;for(int slot=0;slot<Native950Containers.EQUIPMENT_SIZE;slot++)if(p.getEquipment().getItem(slot)!=null)wearing=true;
        int removed=0;
        if(remove(p,Equipment.SLOT_WEAPON))removed++;
        List<Integer> slots=new ArrayList<Integer>();for(int slot=0;slot<Native950Containers.EQUIPMENT_SIZE;slot++)if(slot!=Equipment.SLOT_WEAPON&&p.getEquipment().getItem(slot)!=null)slots.add(slot);
        for(int tries=0;tries<3&&!slots.isEmpty();tries++){int at=f.random().between(0,slots.size()-1);if(remove(p,slots.remove(at)))removed++;}
        if(!f.battle().practice()){if(removed>0)Native950AchievementEvents.add(p,1267,0,1);else if(wearing)Native950AchievementEvents.mark(p,3642,0);}
        return removed;
    }
    private static boolean remove(Player p,int slot){Item item=p.getEquipment().getItem(slot);return item!=null&&Native950EquipmentActions.remove(p,Native950Skilling.containers(p),slot,item.getId()).accepted;}
}
