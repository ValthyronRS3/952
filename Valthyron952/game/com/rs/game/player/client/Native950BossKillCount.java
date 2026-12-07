package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.nio.ByteBuffer;

/** KC and personal bests: normal Beasts records remain in tag 26; mode records use reserved boss slot 15. */
final class Native950BossKillCount {
    static final boolean MESSAGE_VERIFIED=false;
    // BOSSAUTH sanctum: bosses whose module sends the transcript's own kill-count line, so the generic (unverified) one would
    // be a second, invented line: Nakatra ("You have killed [number] Nakatra, Devourer Eternal in normal mode.", Transcript:
    // Nakatra, Devourer Eternal rev 37033700 "Finishing the encounter"). Every other boss keeps the generic message.
    static final java.util.Set<String> OWN_KILL_LINE=java.util.Collections.singleton("nakatra");
    private Native950BossKillCount() { }
    static int kills(Player p,String key) {
        Native950BossKey identity=Native950BossKey.of(key);
        return p==null?0:identity!=null&&identity.beastsStruct>=0?Native950BossRecords.kills(p,identity.beastsStruct):Native950BossState.getInt(p,key,15,0);
    }
    private static Native950BossKey canonical(Native950BossKey key){if(key!=null&&key.beastsStruct>=0)for(String other:key.alsoCredits.values()){Native950BossKey target=Native950BossKey.of(other);if(target!=null&&target.beastsStruct==key.beastsStruct)return target;}return key;}
    private static String stateKey(String key){Native950BossKey identity=canonical(Native950BossKey.of(key));return identity==null?key:identity.key;}
    static int hardModeKills(Player p,String key){return p==null?0:Native950BossState.getInt(p,stateKey(key),15,1);}
    static long bestTicks(Player p,String key,boolean hard){int stored=p==null?0:Native950BossState.getInt(p,stateKey(key),15,hard?3:2);return stored==0?-1L:(long)stored-1L;}
    static void record(Player p,Native950BossKey key,boolean hard,long fightTicks) {
        if(p==null||key==null||!p.isNative950())return;
        key=canonical(key);
        int[] fields=new int[4];for(int i=0;i<4;i++)fields[i]=Native950BossState.getInt(p,key.key,15,i);
        int count=hard?1:0,best=hard?3:2;
        if(hard||key.beastsStruct<0)fields[count]=(int)Math.min(Integer.MAX_VALUE,(long)fields[count]+1L);
        if(fightTicks>=0&&fightTicks<Integer.MAX_VALUE){int value=(int)fightTicks+1;if(fields[best]==0||value<fields[best])fields[best]=value;}
        ByteBuffer bytes=ByteBuffer.allocate(16);for(int value:fields)bytes.putInt(value);
        try {
            Native950BossState.Prepared progress=Native950BossState.prepare(p,key.key,15,bytes.array());
            Native950FeatureState next=progress.next;
            Native950BossRecords.Boss beasts=null;int normalCount=0;
            if(!hard&&key.beastsStruct>=0){
                beasts=Native950BossRecords.BOSSES.get(key.beastsStruct);
                if(beasts==null)throw new IllegalStateException("Unbound Beasts structure "+key.beastsStruct);
                Native950BossRecords.State records=Native950BossRecords.read(p);
                normalCount=(int)Math.min(Integer.MAX_VALUE,(long)Native950BossRecords.kills(p,key.beastsStruct)+1L);
                records.kills.put(key.beastsStruct,normalCount);next=next.with(Native950BossRecords.TAG,Native950BossRecords.encode(records));
            }
            next.commit(p);
            Native950WarsRetreat.awardMarks(p,key,hard);
            if("giant-mole".equals(key.key))Native950LeaguesGlobal.giantMole(p);
            if("vorago".equals(key.key))Native950LeaguesGlobal.vorago(p);
            Native950LeaguesGlobal.godWars(p, key.key);
            Native950LeaguesGlobal.morytaniaBoss(p, key.key);
            Native950LeaguesGlobal.wildernessBoss(p, key.key);
            Native950LeaguesGlobal.recordedBoss(p, key.key);
            if(beasts!=null&&p.getRealChannel()!=null&&p.getRealChannel().isActive())Native950BossRecords.publishBit(p,p.getRealChannel(),beasts.killsBit,normalCount);
            int shown=hard?fields[1]:beasts==null?fields[0]:normalCount;
            Native950BossModule owner=Native950BossRegistry.module(key.key); // BOSSAUTH zamorak: a module's transcript KC line (null = generic, "" = none)
            String custom=OWN_KILL_LINE.contains(key.key)?"":owner==null?null:owner.killCountMessage(p,shown,hard); // BOSSAUTH sanctum: OWN_KILL_LINE bosses print their own line
            if(custom==null)p.sendMessage(message(key,shown,hard));else if(!custom.isEmpty())p.sendMessage(custom);
        }catch(IllegalArgumentException full){p.sendMessage("Your boss kill record could not be saved because your character's optional storage is full.");}
    }
    static String message(Native950BossKey key,int count,boolean hardMode){
        if(key==null)throw new IllegalArgumentException("null key");
        String custom=hardMode?null:customMessage(key.key);if(custom!=null)return custom.replace("{n}",String.valueOf(count)); // BOSSAUTH solak
        // BOSSAUTH fronts: a boss whose transcript gives its own kill-count line names it in identity.properties
        // (killMessage / killMessageHard, one %d); every other boss keeps the generic APPROXIMATED line.
        String own=ownMessage(key.key,hardMode?"killMessageHard":"killMessage");
        if(own!=null)return String.format(java.util.Locale.ROOT,own,count);
        return "Your "+key.name+" kill count is: "+count+".";
    }
    // BOSSAUTH solak: a boss whose transcript gives its own kill-count line names it in identity.properties as kcMessage
    // ({n} = the count; e.g. Flesh-hatcher Mhekarnahz "You have killed [number] Flesh-hatcher Mhekarnahz."). Bosses without
    // the property keep the generic line above.
    private static final java.util.Map<String,String> CUSTOM=new java.util.concurrent.ConcurrentHashMap<String,String>();
    static String customMessage(String key){
        String v=CUSTOM.get(key);
        if(v==null){v="";try(java.io.InputStream in=Native950BossKillCount.class.getResourceAsStream(Native950BossKey.resource(key))){if(in!=null){java.util.Properties p=new java.util.Properties();p.load(in);String m=p.getProperty("kcMessage");if(m!=null&&m.trim().contains("{n}"))v=m.trim();}}catch(java.io.IOException e){throw new IllegalStateException(e);}CUSTOM.put(key,v);}
        return v.isEmpty()?null:v;
    }
    private static final java.util.Map<String,java.util.Properties> IDENTITY=new java.util.concurrent.ConcurrentHashMap<String,java.util.Properties>();
    private static String ownMessage(String key,String property){
        java.util.Properties p=IDENTITY.computeIfAbsent(key,k->{java.util.Properties out=new java.util.Properties();
            try(java.io.InputStream in=Native950BossKillCount.class.getResourceAsStream(Native950BossKey.resource(k))){if(in!=null)out.load(in);}catch(java.io.IOException failure){throw new IllegalStateException(failure);}
            return out;});
        String v=p.getProperty(property);return v==null||v.trim().isEmpty()?null:v.trim();
    }
}