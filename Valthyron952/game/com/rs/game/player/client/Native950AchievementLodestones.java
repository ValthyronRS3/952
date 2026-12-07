package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import static com.rs.game.player.client.Native950AchievementDefinitions.*;

/** Authored Activate stones. Built/quest stones keep their separate gameplay owners. */
final class Native950AchievementLodestones {
    // achievement, network component, placed multiloc, inactive child
    static final int[][] ROWS={
        {1951,10,69829,69846}, // Al Kharid
        {1962,11,69830,69848}, // Ardougne
        {1953,12,69831,69850}, // Burthorpe
        {1965,13,69832,69852}, // Catherby
        {1954,14,69833,69854}, // Draynor Village
        {1955,15,69834,69856}, // Edgeville
        {1956,16,69835,69858}, // Falador
        {1957,17,69836,69860}, // Lumbridge
        {1958,18,69837,69862}, // Port Sarim
        {1973,19,69838,69864}, // Seers' Village
        {1959,20,69839,69866}, // Taverley
        {1960,21,69840,69868}, // Varrock
        {1970,23,109414,109415}, // Menaphos
        {1976,25,69841,69870}, // Yanille
        {1964,26,84748,84755}, // Canifis
        {1966,27,84749,84757}, // Eagles' Peak
        {1967,28,84750,84759}, // Fremennik Province
        {1968,29,84751,84761}, // Karamja
        {1971,30,84752,84763}, // Oo'glog
        {1974,31,84753,84765}, // Tirannwn
        {1975,32,84754,84767}, // Wilderness Crater
        {1952,33,66532,66571}, // Ashdale
        {1972,34,93370,93371}, // Prifddinas
        {3328,35,127266,127267}, // City of Um
    };
    private static Object verified;
    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        for(int[] r:ROWS){
            Native950Lodestones.Destination d=Native950Lodestones.byComponent(r[1]);
            ObjectDefinitions parent=ObjectDefinitions.getObjectDefinitions(r[2]);
            Definition achievement=get(r[0]);Condition c=achievement.completion.get(0);
            if(achievement.completion.size()!=1||c.kind!=Kind.VARBIT||c.ids.length!=1||c.ids[0]!=d.unlockVarbit||c.target!=1
                    ||parent.configFileId!=d.unlockVarbit||parent.transforms==null||parent.transforms.length!=3
                    ||parent.transforms[0]!=r[3]||!"Activate".equals(ObjectDefinitions.getObjectDefinitions(r[3]).getFirstOption())
                    ||!"Info".equals(ObjectDefinitions.getObjectDefinitions(parent.transforms[1]).getOption(5)))
                throw new IllegalStateException("Changed lodestone activation binding: "+d.name);
        }
        verified=Cache.STORE;
    }
    static int[] row(WorldObject o){
        if(o==null)return null;
        for(int[] r:ROWS)if(o.getId()==r[2]){
            WorldTile a=Native950Lodestones.byComponent(r[1]).anchor();
            if(o.getPlane()==a.getPlane()&&o.getX()==a.getX()-1&&o.getY()==a.getY()-1)return r;
        }
        return null;
    }
    static boolean matches(WorldObject o,int id,Player p){
        int[] r=row(o);if(r==null)return false;verify();
        int[] forms=o.getDefinitions().transforms;
        int state=p.getVarsManager().getBitValue(Native950Lodestones.byComponent(r[1]).unlockVarbit);
        return id==forms[state>0?1:0];
    }
    static boolean accepts(Player p,WorldObject o,int option){
        int[] r=row(o);return r!=null&&(option==1||option==5);
    }
    static void use(Player p,WorldObject o,int option){
        int[] r=row(o);if(r==null||!accepts(p,o,option)||!p.withinDistance(o,4))return;verify();
        Native950Lodestones.Destination d=Native950Lodestones.byComponent(r[1]);
        if(option==5){p.sendMessage("The "+d.name+" lodestone is "+(Native950Achievements.complete(p,r[0])?"active.":"inactive. Activate it to record your discovery."));return;}
        if(Native950Achievements.complete(p,r[0]))return;
        if(!Native950Achievements.eligible(p,r[0])){p.sendMessage("You have not completed the requirements to activate this lodestone.");return;}
        Native950AchievementEvents.mark(p,r[0],0);
        p.sendMessage("You activate the "+d.name+" lodestone.");
        Native950LeaguesGlobal.lodestones(p);
    }
    private Native950AchievementLodestones(){}
}
