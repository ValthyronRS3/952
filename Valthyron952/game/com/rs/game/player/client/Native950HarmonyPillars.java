package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.nio.ByteBuffer;
import java.util.*;

/** Meilyr's four personal patches; base training XP drives growth, excluding silent lamp rewards. */
public final class Native950HarmonyPillars {
    static final int TAG=311, SEED=32665, MOSS=32947;
    static final int[][] SITES={{94324,2218,3400},{94325,2230,3395},{94326,2234,3400},{94327,2219,3393}};
    private static final Object VIEW=new Object();
    static final class Plot {int raked,skill=-1;boolean planted;double xp;int yield;long expires;}
    private Native950HarmonyPillars(){}
    static Plot[] read(Player p){Plot[] a={new Plot(),new Plot(),new Plot(),new Plot()};byte[] data=Native950FeatureState.stored(p).get(TAG);
        if(data==null||data.length!=113||data[0]!=1)return a;ByteBuffer b=ByteBuffer.wrap(data);b.get();
        for(Plot q:a){q.raked=b.get();q.skill=b.get();q.planted=b.get()!=0;b.get();q.xp=b.getDouble();q.yield=b.getInt();q.expires=b.getLong();b.getInt();
            if(q.raked<0||q.raked>3||q.skill< -1||q.skill>=29||q.raked==3&&q.skill<0||q.planted&&q.raked!=3||!Double.isFinite(q.xp)||q.xp<0||q.xp>200000||q.yield<0||q.yield>8||q.planted&&q.xp==200000&&q.yield==0)return new Plot[]{new Plot(),new Plot(),new Plot(),new Plot()};}
        return a;}
    static void save(Player p,Plot[] a){ByteBuffer b=ByteBuffer.allocate(113);b.put((byte)1);
        for(Plot q:a)b.put((byte)q.raked).put((byte)q.skill).put((byte)(q.planted?1:0)).put((byte)0).putDouble(q.xp).putInt(q.yield).putLong(q.expires).putInt(0);
        Native950FeatureState.put(p,TAG,b.array());publish(p,a);}
    static int site(WorldObject o){if(o==null||o.getPlane()!=1)return -1;for(int i=0;i<4;i++)if(o.getId()==SITES[i][0]&&o.getX()==SITES[i][1]&&o.getY()==SITES[i][2])return i;return -1;}
    static int value(Plot q){if(q.raked<3)return q.raked;if(q.skill<0)return 0;
        // Cache child names supply the skill ordering (Strength precedes Defence here).
        int[] children=ObjectDefinitions.getObjectDefinitions(94324).transforms;
        String expected="Harmony pillar ("+Skills.SKILL_NAME[q.skill]+")";
        int stage=q.planted?Math.min(5,1+(int)(q.xp/50000)):0;
        for(int i=3;i<children.length-1;i+=6)if(expected.equalsIgnoreCase(ObjectDefinitions.getObjectDefinitions(children[i]).name))return i+stage;
        return 0;}
    static void publish(Player p,Plot[] plots){if(com.rs.cache.Cache.STORE==null||!com.rs.cache.Cache.isFlatReadOnly())return;for(int i=0;i<4;i++)p.getVarsManager().sendVarBit(25981+i,value(plots[i]));}
    public static void tick(Player p){byte[] stored=Native950FeatureState.stored(p).get(TAG);if(stored==null)stored=new byte[0];Object prior=p.getTemporaryAttributtes().get(VIEW);
        if(stored.length>0){Plot[] plots=read(p);if(refreshEmpty(plots,System.currentTimeMillis())){save(p,plots);stored=Native950FeatureState.stored(p).get(TAG);}}
        if(!(prior instanceof byte[])||!Arrays.equals((byte[])prior,stored)){publish(p,read(p));p.getTemporaryAttributtes().put(VIEW,stored);}}
    // The farmer's transcript says a planted pillar retains its skill until harvested.
    static boolean refreshEmpty(Plot[] plots,long now){boolean changed=false;for(Plot q:plots)if(q.raked==3&&!q.planted&&q.expires<=now){q.skill=skill(plots);q.expires=(now/86400000L+1)*86400000L;changed=true;}return changed;}
    public static boolean matches(WorldObject o,int id,Player p){int i=site(o);return i>=0&&id==o.getDefinitions().transforms[value(read(p)[i])];}
    public static boolean handles(WorldObject o,int option){return site(o)>=0&&(option==1||option==2||option==3||option==4);}
    public static boolean acceptsItem(WorldObject o,int id){return site(o)>=0&&id==SEED;}
    static boolean beside(Player p,WorldObject o){return Native950Prifddinas.beside(p,o)&&site(o)>=0;}
    static int skill(Plot[] a){List<Integer> choices=new ArrayList<>();for(int s=0;s<29;s++){boolean used=false;for(Plot q:a)used|=q.skill==s;if(!used)choices.add(s);}return choices.get(Native950Prifddinas.roll.applyAsInt(choices.size()));}
    public static void interact(Player p,WorldObject o,int option){if(!beside(p,o))return;int index=site(o);Plot[] a=read(p);Plot q=a[index];
        if(option==4){p.sendMessage("Rake a pillar, then plant a harmony moss seed at 75 Farming. Earn 200,000 training XP in its attuned skill to grow moss; harvest all the moss together.");return;}
        if(option==2){p.sendMessage(q.raked<3?"This pillar needs raking.":"Attuned to "+Skills.SKILL_NAME[q.skill]+". "+(q.planted?(int)q.xp+" / 200,000 XP.":"Ready for a harmony moss seed."));return;}
        if(option==3){if(q.planted&&q.xp>=200000){a[index]=new Plot();save(p,a);p.sendMessage("You clear the harmony moss.");}return;}
        if(q.raked<3){rake(p,o);return;}
        if(!q.planted){plant(p,o);return;}
        if(q.xp<200000){interact(p,o,2);return;}
        if(!Native950Skilling.giveItem(p,MOSS,q.yield)){p.sendMessage("Make room for your harmony moss.");return;}
        int harvested=q.yield;a[index]=new Plot();save(p,a);p.getSkills().addXp(Skills.FARMING,1133.3*harvested);
        Native950Prifddinas.titleProgress(p,3,harvested,50,"Meilyr");
        p.sendMessage("You harvest "+harvested+" harmony moss.");
    }
    static void rake(Player p,WorldObject o){if(p.getSkills().getLevel(Skills.FARMING)<75||!Native950Farming.hasTool(p,5341)){
        p.sendMessage("You need 75 Farming and a rake in your backpack or tool belt.");return;}
        p.getActionManager().setAction(new Action(){
            public boolean start(Player player){setActionDelay(player,2);return process(player);}
            public boolean process(Player player){return beside(player,o)&&player.getSkills().getLevel(Skills.FARMING)>=75&&Native950Farming.hasTool(player,5341)&&read(player)[site(o)].raked<3;}
            public int processWithDelay(Player player){if(!process(player))return -1;Plot[] a=read(player);Plot q=a[site(o)];
                if(!Native950Skilling.giveItem(player,6055,1))return -1;q.raked++;if(q.raked==3){q.skill=skill(a);q.expires=(System.currentTimeMillis()/86400000L+1)*86400000L;}
                save(player,a);player.setNextAnimation(new Animation(2273));player.getSkills().addXp(Skills.FARMING,4);return Native950Skilling.cadence(3);}
            public void stop(Player player){player.setNextAnimation(new Animation(-1));setActionDelay(player,1);}
        });}
    public static boolean plant(Player p,WorldObject o){if(!beside(p,o))return false;Plot[] a=read(p);Plot q=a[site(o)];
        if(q.raked<3||q.planted){p.sendMessage("Rake and clear the pillar before planting.");return false;}
        if(p.getSkills().getLevel(Skills.FARMING)<75||!Native950Farming.hasTool(p,5343)){p.sendMessage("You need 75 Farming and a seed dibber.");return false;}
        if(!Native950Skilling.consumeItem(p,SEED,1)){p.sendMessage("You need a harmony moss seed.");return false;}
        q.planted=true;q.xp=0;save(p,a);p.getSkills().addXp(Skills.FARMING,165);p.sendMessage("You plant the harmony moss seed.");return true;}
    public static void xp(Player p,int skill,double amount){if(amount<=0||!Double.isFinite(amount)||Native950FeatureState.stored(p).get(TAG)==null)return;
        Plot[] a=read(p);boolean dirty=false;for(Plot q:a)if(q.planted&&q.skill==skill&&q.xp<200000){q.xp=Math.min(200000,q.xp+amount);dirty=true;
            if(q.xp==200000){q.yield=1+Native950Prifddinas.roll.applyAsInt(8);p.sendMessage("Your harmony moss is ready to harvest.");}}
        if(dirty)save(p,a);}
}
