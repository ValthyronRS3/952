package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.nio.ByteBuffer;

/** Native persisted Araxxor daily enrage and Telos enrage/streak/best; tag40 system allocation. */
final class Native950BossEnrage {
    static final String OWNER="sys:rotations-enrage";
    private static final int BYTES=20;
    static int get(Player p,String key){return read(p,key)[0];}
    static void set(Player p,String key,int percent){
        bound(percent,0,maximum(key),"enrage"); int[] state=read(p,key);state[0]=percent;write(p,key,state);
    }
    static int add(Player p,String key,int delta){
        int value=(int)Math.max(0L,Math.min(maximum(key),(long)get(p,key)+delta));set(p,key,value);return value;
    }
    static int streak(Player p,String key){requireTelos(key);return read(p,key)[1];}
    static void setStreak(Player p,String key,int streak){
        requireTelos(key);bound(streak,0,200,"streak");int[] state=read(p,key);state[1]=streak;write(p,key,state);
    }
    static int best(Player p,String key){return read(p,key)[2];}
    /** Called only on an actual completed encounter, never merely by selecting an enrage. */
    static void completed(Player p,String key,int percent){
        bound(percent,0,maximum(key),"completed enrage");int[] state=read(p,key);state[2]=Math.max(state[2],percent);write(p,key,state);
    }
    /** Araxxor's daily reset is soft: only login/lobby, never while a player remains logged in. */
    static void onLogin(Player p){onLogin(p,Native950BossClock.utcMillis());}
    static void onLogin(Player p,long millis){
        int[] state=read(p,"araxxor");long day=Math.floorDiv(millis,Native950BossRotations.DAY);
        long saved=((long)state[3]<<32)|(state[4]&0xffffffffL);
        if(saved==day)return;
        state[0]=0;state[3]=(int)(day>>>32);state[4]=(int)day;write(p,"araxxor",state);
    }
    /** Compose a Telos choice and its reward custody before committing either side. */
    static Native950FeatureState planTelos(Player p,Native950FeatureState base,int enrage,int streak,int completed){bound(enrage,0,4000,"enrage");bound(streak,0,200,"streak");int[] state=read(p,"telos");state[0]=enrage;state[1]=streak;if(completed>=0){bound(completed,0,4000,"completed enrage");state[2]=Math.max(state[2],completed);}ByteBuffer out=ByteBuffer.allocate(BYTES);for(int v:state)out.putInt(v);return Native950BossState.apply(base,OWNER,1,out.array());}
    private static int[] read(Player p,String key){
        byte[] bytes=Native950BossState.get(p,OWNER,slot(key));
        int[] state=new int[5];
        if(bytes==null)return state;
        if(bytes.length!=BYTES)throw new IllegalStateException("Unrecognised saved boss enrage record");
        ByteBuffer in=ByteBuffer.wrap(bytes);for(int i=0;i<state.length;i++)state[i]=in.getInt();
        bound(state[0],0,maximum(key),"saved enrage");bound(state[1],0,200,"saved streak");bound(state[2],0,maximum(key),"saved best");
        return state;
    }
    private static void write(Player p,String key,int[] state){
        ByteBuffer out=ByteBuffer.allocate(BYTES);for(int value:state)out.putInt(value);
        if(!Native950BossState.set(p,OWNER,slot(key),out.array()))throw new IllegalStateException("Boss enrage could not be saved");
    }
    private static int slot(String key){if("araxxor".equals(key))return 0;if("telos".equals(key))return 1;throw new IllegalArgumentException("No saved enrage for boss: "+key);}
    private static int maximum(String key){return slot(key)==0?300:4000;}
    private static void requireTelos(String key){if(!"telos".equals(key))throw new IllegalArgumentException("Only Telos has an enrage streak");}
    private static void bound(int value,int min,int max,String label){if(value<min||value>max)throw new IllegalArgumentException(label+" must fit "+min+".."+max);}
    private Native950BossEnrage() { }
}
