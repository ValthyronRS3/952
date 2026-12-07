package com.rs.game.player.client;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;

/** Called only after an unburnt recipe's inventory transaction commits. */
final class Native950AchievementCooking {
    static boolean area(WorldObject o,int x1,int y1,int x2,int y2){return o.getPlane()==0&&o.getX()>=x1&&o.getX()<=x2&&o.getY()>=y1&&o.getY()<=y2;}
    static void cooked(Player p,WorldObject o,int raw,int cooked){
        if(o==null||!Native950Cooking.isCookingObject(o))return;
        Native950AchievementRegionalChains.cooked(p,o,raw,cooked);
        if(raw==383&&cooked==385&&(o.getId()==9374||o.getId()==67992))Native950AchievementEvents.mark(p,778,0);
        boolean fire=Native950CookingTable.isFire(o);
        if(fire&&raw==6293&&cooked==6297)Native950AchievementEvents.mark(p,750,0);
        if(!fire){
            if(raw==317&&cooked==315&&area(o,3200,3200,3263,3263))Native950AchievementEvents.mark(p,2503,0);
            if(raw==377&&cooked==379&&o.getId()==114&&o.getX()==3212&&o.getY()==3215&&o.getPlane()==0)Native950AchievementEvents.mark(p,830,0);
            if(raw==15270&&cooked==15272&&area(o,2944,3264,3071,3391))Native950AchievementEvents.mark(p,690,0);
            if(raw==383&&cooked==385&&o.getId()==45319&&o.getX()==2796&&o.getY()==3451&&o.getPlane()==0&&Native950CookingTable.gauntlets(p))Native950AchievementEvents.add(p,927,0,1);
        }
        if(fire&&raw==2134&&cooked==2142&&area(o,3140,3140,3263,3198))Native950AchievementEvents.mark(p,816,0);
        if(cooked==1891&&o.getId()==114&&o.getX()==3212&&o.getY()==3215&&o.getPlane()==0)Native950LeaguesLumbridge.cake(p);
        if(raw==3363&&cooked==3369&&area(o,3400,3150,3839,3695))Native950AchievementEvents.mark(p,845,0);
        Native950LeaguesGlobal.cooked(p,raw,cooked);
    }
    private Native950AchievementCooking(){}
}
