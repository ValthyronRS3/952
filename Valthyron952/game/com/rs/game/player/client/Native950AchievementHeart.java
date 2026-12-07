package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/** Heart challenge observations belong to one attempt; only accepted completion persists awards.
 * Conditions: paired wiki snapshots in temp/bosses/wiki (individual achievement pages). */
final class Native950AchievementHeart {
    static final int GLAIVES=1,THRASH=2,NATURE=4,MUSHROOM=8,SURGE=16,RAIN=32,EXPLOSION=64,LAVA=128;
    static final class Trace {
        int failed,alphas;
        boolean workerMissing,bladesMissing,moved,spiritDamaged,spiritAbsorbed,burnDamaged,blueBomb,rangedPrayer;
        WorldTile origin;
    }
    static Native950HeartRoom room(Native950BossBattle b){
        if(b!=null&&b.key()!=null)for(Native950HeartRoom r:Native950HeartRoom.ALL)if(r.key.equals(b.key().key))return r;
        return null;
    }
    static boolean startsClock(Native950BossBattle b,NPC n){
        Native950HeartRoom r=room(b);if(r==null||b.startTick()>=0)return true;
        return n!=null&&(n.getId()==r.id||n.getId()==b.key().hardModeForm(r.id)
                ||r.faction==2&&(n.getId()==22454||n.getId()==b.key().hardModeForm(22454)));
    }
    static void started(Native950BossBattle b){
        if(room(b)==null||b.achievementHeart!=null)return;
        b.achievementHeart=new Trace();
        for(Player p:b.roster().members())observe(b.achievementHeart,p);
        for(Player p:b.participants().keySet())observe(b.achievementHeart,p);
    }
    private static void observe(Trace t,Player p){
        if(t.origin==null)t.origin=new WorldTile(p);
        equipment(t,p);
    }
    static void equipment(Player p){
        if(p==null||!p.isNative950())return;
        for(Native950BossBattle b:Native950BossBattle.live())if(b.achievementHeart!=null
                &&(b.roster().contains(p)||b.participants().containsKey(p)))equipment(b.achievementHeart,p);
    }
    private static int id(Player p,int slot){Item item=p.getEquipment().getItem(slot);return item==null?-1:item.getId();}
    private static void equipment(Trace t,Player p){
        if(id(p,Equipment.SLOT_CHEST)!=32618||id(p,Equipment.SLOT_LEGS)!=32619
                ||id(p,Equipment.SLOT_HANDS)!=32620||id(p,Equipment.SLOT_FEET)!=32621)t.workerMissing=true;
        int main=id(p,Equipment.SLOT_WEAPON),off=id(p,Equipment.SLOT_SHIELD);
        if(!(main==37090||main==37093||main==37170||main==37171)
                ||!(off==37095||off==37098||off==37172||off==37173))t.bladesMissing=true;
    }
    static void moved(Player p){
        if(p==null||!p.isNative950())return;
        for(Native950BossBattle b:Native950BossBattle.live())if(b.achievementHeart!=null
                &&(b.roster().contains(p)||b.participants().containsKey(p))){
            Trace t=b.achievementHeart;if(t.origin==null||!t.origin.matches(p))t.moved=true;
        }
    }
    static void landed(Native950BossBattle b,Player p,String name,boolean missed){
        started(b);
        Trace t=b==null?null:b.achievementHeart;if(t==null||missed||name==null)return;
        switch(name){
            case "Glaive throw":t.failed|=GLAIVES;break;
            case "Thrash":t.failed|=THRASH;break;
            case "Mushroom gas":t.failed|=NATURE;break;
            case "Mushroom barrage":t.failed|=MUSHROOM;break;
            case "Avaryss' surge":t.failed|=SURGE;break;
            case "Rain Death":t.failed|=RAIN;break;
            case "Burn phase explosion":t.failed|=EXPLOSION;break;
            case "Lava bomb":case "Blue lava bomb":t.failed|=LAVA;break;
            case "Ranged spines":if(Native950CombatPrayer.protecting(p,1))t.rangedPrayer=true;break;
            default:break;
        }
    }
    static void damaged(Native950BossBattle b,NPC target,Player credited,Hit.HitLook look,int actual){
        if(actual>0)started(b);
        Trace t=b==null?null:b.achievementHeart;if(t==null||actual<=0)return;
        if(credited!=null&&target.getId()>=22450&&target.getId()<=22452)t.spiritDamaged=true;
        Object state=b.state(Object.class);
        if(state instanceof Native950BTwinFuries.Family){
            Native950BTwinFuries.Family family=(Native950BTwinFuries.Family)state;
            if(family.blueBomb)t.blueBomb=true;
            if(credited!=null&&family.burning&&look!=Hit.HitLook.POISON_DAMAGE)t.burnDamaged=true;
        }
    }
    static boolean dragonShield(Player p){
        // Charged and uncharged dragonfire forms are distinct cache IDs; replica shields never qualify.
        switch(id(p,Equipment.SLOT_SHIELD)){
            case 1540:case 16079:case 16933:case 30780:case 30781:
            case 11283:case 25558:case 25561:case 55211:
            case 36421:case 36422:case 36425:case 36426:case 36429:case 36430:case 55332:case 55333:return true;
            default:return false;
        }
    }
    static void completed(Player p,Native950BossBattle b){
        Trace t=b==null?null:b.achievementHeart;Native950HeartRoom r=room(b);
        if(t==null||r==null||b.closed()||b.practice()||!b.soloAttempt(p)||!Native950AchievementBossSpeed.privateSolo(b))return;
        equipment(t,p);
        switch(r.faction){
            case 0:if(dragonShield(p))award(p,1741);if(t.rangedPrayer)award(p,3984);break;
            case 1:
                if(!t.workerMissing)award(p,1711);if(t.alphas>=4)award(p,1712);
                clean(p,t,THRASH,3967);clean(p,t,NATURE,3968);
                if(!t.moved&&t.origin!=null&&t.origin.matches(p))award(p,3969);
                if(b.hardMode())clean(p,t,MUSHROOM,3970);break;
            case 2:
                if(!b.hardMode()&&!t.bladesMissing)award(p,1726);if(!t.burnDamaged)award(p,1727);
                clean(p,t,SURGE,3975);clean(p,t,RAIN,3976);clean(p,t,EXPLOSION,3977);
                if(b.hardMode()){clean(p,t,LAVA,3978);if(t.blueBomb)award(p,3979);}break;
            case 3:
                if(!t.spiritDamaged)award(p,1697);if(!t.spiritAbsorbed)award(p,3961);clean(p,t,GLAIVES,3962);break;
            default:break;
        }
    }
    private static void clean(Player p,Trace t,int flag,int task){if((t.failed&flag)==0)award(p,task);}
    private static void award(Player p,int task){Native950AchievementEvents.mark(p,task,0);}
    private Native950AchievementHeart(){}
}
