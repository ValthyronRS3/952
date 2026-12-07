package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.*;
import java.util.*;
import static com.rs.game.player.client.Native950AchievementDefinitions.*;

/** Evaluates cache conditions against server progress. UI requests cannot award an achievement. */
public final class Native950Achievements {
    static final int TAG=300;
    private static final Object TICK=new Object();
    interface Progress {
        int skill(int id);
        int varp(int id);
        int varbit(int id);
        boolean quest(int id);
        default boolean ceremony(int id){return true;}
    }
    static final class Evaluation {
        final Map<Integer,Definition> definitions;
        final Progress source;
        final Map<Integer,Boolean> completed=new HashMap<>();
        final Set<Integer> visiting=new HashSet<>();
        Evaluation(Map<Integer,Definition> definitions,Progress source){this.definitions=definitions;this.source=source;}
        boolean done(int id){
            Boolean cached=completed.get(id);if(cached!=null)return cached;
            Definition d=definitions.get(id);
            if(d==null||d.removed||!visiting.add(id))return false;
            boolean value=groups(d.completion,d.completedCounts,d.completedGroups)&&source.ceremony(id);
            visiting.remove(id);completed.put(id,value);return value;
        }
        boolean eligible(int id){Definition d=definitions.get(id);return d!=null&&!d.removed&&
                (d.requirements.isEmpty()||groups(d.requirements,d.requiredCounts,d.requiredGroups));}
        private boolean groups(List<Condition> conditions,int[] targets,int groupsRequired){
            if(conditions.isEmpty()||targets.length==0)return false;
            int[] counts=new int[targets.length];
            for(Condition c:conditions)if(c.group<counts.length&&satisfied(c))counts[c.group]++;
            int fulfilled=0;for(int i=0;i<counts.length;i++)if(targets[i]>0&&counts[i]>=targets[i])fulfilled++;
            return fulfilled>=(groupsRequired<0?targets.length:Math.max(1,groupsRequired));
        }
        boolean satisfied(Condition c){
            if(c.ids.length==0)return false;
            if(c.kind==Kind.ACHIEVEMENT)return done(c.ids[0]);
            if(c.kind==Kind.QUEST)return source.quest(c.ids[0]);
            long value=0;
            for(int id:c.ids){
                int raw=c.kind==Kind.SKILL?source.skill(id):c.kind==Kind.VARP||c.kind==Kind.VARP_BITS?source.varp(id):source.varbit(id);
                if(c.kind==Kind.VARP_BITS||c.kind==Kind.VARBIT_BITS)
                    value+=(Integer.toUnsignedLong(raw)>>>c.shift)&(c.width==32?0xffffffffL:(1L<<c.width)-1);
                else value+=Math.max(0,raw);
            }
            return value>=c.target;
        }
    }
    static Evaluation evaluate(final Player p){
        final Map<Integer,Integer> questKeys=new HashMap<>();
        for(Native950QuestCatalog.Quest q:Native950QuestCatalog.all())questKeys.put(q.id,q.key);
        return new Evaluation(Native950AchievementDefinitions.all(),new Progress(){
            public int skill(int id){return id>=0&&id<p.getSkills().getLevels().length?p.getSkills().getLevelForXp(id):0;}
            public int varp(int id){return p.getVarsManager().getValue(id);}
            public int varbit(int id){return p.getVarsManager().getBitValue(id);}
            public boolean quest(int id){Integer key=questKeys.get(id);return key!=null&&Native950QuestRegistry.status(p,key)==2;}
            public boolean ceremony(int id){return Native950ArchaeologyTutorial.qualification(p,id);}
        });
    }
    public static boolean complete(Player p,int id){return p!=null&&p.isNative950()&&Cache.isFlatReadOnly()&&evaluate(p).done(id);}
    public static boolean eligible(Player p,int id){return p!=null&&p.isNative950()&&Cache.isFlatReadOnly()&&evaluate(p).eligible(id);}
    public static int runeScore(Player p){Evaluation e=evaluate(p);int score=0;for(Definition d:e.definitions.values())if(d.visible()&&e.done(d.id))score+=d.points;return score;}
    static final class History {
        final BitSet seen=new BitSet();
        final int[] recent={-1,-1,-1,-1};
        boolean initialized;
    }
    static History decode(byte[] bytes){
        History state=new History();if(bytes==null)return state;
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes))){
            if(in.readUnsignedByte()!=1)throw new IOException("Unknown achievement history version");
            int init=in.readUnsignedByte();if(init>1)throw new IOException("Invalid history flag");state.initialized=init==1;
            int count=in.readUnsignedShort(),previous=-1;
            if(count>8192)throw new IOException("Too many achievements");
            for(int i=0;i<count;i++){int id=in.readUnsignedShort();if(id<=previous||id==65535)throw new IOException("Invalid achievement history id");state.seen.set(id);previous=id;}
            Set<Integer> unique=new HashSet<>();boolean empty=false;
            for(int i=0;i<4;i++){int id=in.readUnsignedShort();if(id==65535){empty=true;continue;}
                if(empty||!state.seen.get(id)||!unique.add(id))throw new IOException("Invalid recent achievements");state.recent[i]=id;}
            if(in.available()!=0)throw new IOException("Trailing achievement history");return state;
        }catch(IOException invalid){throw new IllegalArgumentException("Invalid saved achievement history",invalid);}
    }
    static byte[] encode(History state){
        try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
            out.writeByte(1);out.writeByte(state.initialized?1:0);out.writeShort(state.seen.cardinality());
            for(int id=state.seen.nextSetBit(0);id>=0;id=state.seen.nextSetBit(id+1))out.writeShort(id);
            for(int id:state.recent)out.writeShort(id<0?65535:id);return bytes.toByteArray();
        }catch(IOException impossible){throw new AssertionError(impossible);}
    }
    static void validateSaved(byte[] bytes){decode(bytes);}
    /** Backfill already-earned progress silently; subsequent transitions enter saved recent history once. */
    static void refresh(Player p){
        if(!ready(p))return;
        Native950AchievementSources.publish(p);
        Native950AchievementCombat.checkLocation(p);
        Evaluation e=evaluate(p);History history=decode(Native950FeatureState.stored(p).get(TAG));
        List<Definition> earned=new ArrayList<>();boolean changed=!history.initialized;
        for(Definition d:e.definitions.values())if(d.visible()&&!history.seen.get(d.id)&&e.done(d.id)){
            history.seen.set(d.id);changed=true;
            if(history.initialized){earned.add(d);System.arraycopy(history.recent,0,history.recent,1,3);history.recent[0]=d.id;}
        }
        history.initialized=true;
        if(changed){
            try{Native950FeatureState.put(p,TAG,encode(history));}
            catch(IllegalArgumentException full){return;}
            for(Definition d:earned){
                // QuestRegistry already owns the quest completion screen and the same chat message.
                boolean quest=false;for(Condition c:d.completion)if(c.kind==Kind.QUEST)quest=true;
                if(!quest)p.sendMessage("Congratulations! You have completed: '"+d.name+"' - "+d.description);
                Native950AchievementPopup.earned(p,d);
            }
        }
        publishHistory(p,history);
    }
    static void publishHistory(Player p){if(ready(p))publishHistory(p,decode(Native950FeatureState.stored(p).get(TAG)));}
    private static void publishHistory(Player p,History history){
        for(int i=0;i<4;i++)if(p.getVarsManager().getValue(9612+i)!=history.recent[i]){
            p.getVarsManager().setVar(9612+i,history.recent[i]);p.getRealChannel().write(Native950Packets.varp(9612+i,history.recent[i]));
        }
    }
    static void tick(Player p){
        Native950AchievementPopup.tick(p);
        if(!ready(p))return;Native950AchievementCanoes.arrived(p);Native950AchievementCarpet.arrived(p);Native950RingDuelling.arrived(p);Native950AchievementMoleEntry.arrived(p);Native950AchievementEarthAltar.arrived(p);Native950AchievementFaladorClimbs.arrived(p);Native950AchievementKaramjaFerry.arrived(p);Native950AchievementCamelot.arrived(p);Native950AchievementFaladorEasy.arrived(p);Object previous=p.getTemporaryAttributtes().get(TICK);int tick=previous instanceof Integer?(Integer)previous:0;
        p.getTemporaryAttributtes().put(TICK,(tick+1)%10);if(tick==0)refresh(p);
    }
    private static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&Cache.isFlatReadOnly()&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private Native950Achievements(){}
}
