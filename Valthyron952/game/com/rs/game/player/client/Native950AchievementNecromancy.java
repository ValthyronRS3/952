package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.Player;
import java.util.*;
import static com.rs.game.player.client.Native950AchievementDefinitions.*;

/** Necromancy achievement inputs owned by completed rituals and saved forge upgrades. */
final class Native950AchievementNecromancy {
    static void crafted(Player p) {
        if(Native950NecromancyStorage.mothsCaught(p)>0)Native950AchievementSources.publishAtLeast(p,get(3318).completion.get(0),1);
        Set<Integer> saved=Native950NecromancyStorage.progress(p).crafted;
        for(int item:Native950NecromancyCrafted.gated()) {
            if(!saved.contains(item))continue;
            int tier=Native950NecromancyKili.tier(item);
            String line=Native950NecromancyKili.line(item);
            int task=tier>=20&&tier<=60?3357+(tier-20)/10:
                    tier>=70&&tier<=90?("skull".equals(line)?3362:"tank".equals(line)?3365:3368)+(tier-70)/10:-1;
            if(task<0)continue;
            String name=ItemDefinitions.getItemDefinitions(item).getName();
            boolean found=false;
            for(Condition c:get(task).completion)if(c.text.equalsIgnoreCase(name)) {
                Native950AchievementSources.publishAtLeast(p,c,1);found=true;
            }
            if(!found)throw new IllegalStateException("Unbound Necromancy upgrade "+item+" / "+name);
            if(tier==20)Native950AchievementSources.publishAtLeast(p,get(3388).completion.get(0),1);
            if(tier==50)Native950AchievementSources.publishAtLeast(p,get(3398).completion.get(0),1);
        }
    }
    static void started(Player p,Native950Rituals.State state) {
        state.achievementDisturbances=0;
        int alterations=0;
        for(String key:new String[]{"duration","output","attraction","disturbance"})
            if(Native950Rituals.effect(p,state,key)>0)alterations++;
        if(alterations>0)Native950AchievementEvents.mark(p,3394,0);
        if(alterations==4)Native950AchievementEvents.mark(p,3374,0);
    }
    static void completed(Player p,Native950Rituals.Ritual ritual) {
        List<Condition> steps=get(3373).completion;
        for(int i=0;i<steps.size();i++)if(steps.get(i).text.equalsIgnoreCase(ritual.name))
            Native950AchievementEvents.mark(p,3373,i);
        if(ritual.souls>0&&ritual.focusItem>=55623&&ritual.focusItem<=55631&&(ritual.focusItem&1)==1)
            Native950AchievementEvents.mark(p,3389,0);
    }
    static void disturbance(Player p) {
        Native950Rituals.State state=Native950Rituals.state(p);
        if(state.active==null)return;
        Native950AchievementEvents.mark(p,3381,0);
        if(++state.achievementDisturbances>=6)Native950AchievementEvents.mark(p,3461,0);
    }
    // Surface map footprint occupied by the City of Um, including its ritual site and chapel.
    static boolean inUm(Player p){return p!=null&&p.getPlane()==1&&p.getX()>=1024&&p.getX()<1216&&p.getY()>=1664&&p.getY()<1856;}
    static void produced(Player p,int skill,int item){
        if(!inUm(p))return;
        if(skill==com.rs.game.player.Skills.NECROMANCY&&item==55595)Native950AchievementEvents.mark(p,3386,0);
        if(skill==com.rs.game.player.Skills.HERBLORE&&(item==55308||item==55310||item==55312||item==55314))Native950AchievementEvents.mark(p,3390,0);
    }
    static void killed(Player p,com.rs.game.npc.NPC npc,int damage,int style){
        if(npc==null||damage<=0||style!=Native950CombatStyles.NECROMANCY)return;
        if((npc.getId()==30425||npc.getId()==30426)&&npc.getPlane()==0&&npc.getX()>=1152&&npc.getX()<1216&&npc.getY()>=1984&&npc.getY()<2048)
            Native950AchievementEvents.mark(p,3382,0);
    }
    static void conjureFighting(Player p,int kind,com.rs.game.npc.NPC target){
        if(target==null||target.isDead()||target.hasFinished()||p.isDead()||p.getPlane()!=target.getPlane())return;
        String name=com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(target.getId()).getName();
        if(kind==0&&"Skeleton".equalsIgnoreCase(name))Native950AchievementEvents.mark(p,3383,0);
        if(kind==1&&"Zombie".equalsIgnoreCase(name)||kind==2&&"Ghost".equalsIgnoreCase(name))Native950AchievementEvents.mark(p,3396,0);
    }
    private Native950AchievementNecromancy(){}
}
