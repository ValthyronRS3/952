package com.rs.game.player.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

/** Opt-in observation only. No combat mutations, screenshots, player-save reads, or automatic deletion.
 * A completed manifest follows durable timeline close; failures remain visible in status and the manifest.
 */
public final class Native950CombatQa {
    private static final Gson JSON=new GsonBuilder().disableHtmlEscaping().create();
    static final int MAX_SESSIONS=4,QUEUE_LIMIT=256,MAX_EVENTS=20000,MAX_TEXT=512;
    static final long MAX_BYTES=8L*1024*1024,MAX_ROOT_BYTES=128L*1024*1024,MAX_AGE_MILLIS=2L*60*60*1000;
    private static final Map<Player,Session> ACTIVE=new IdentityHashMap<>();
    private static final Map<Player,Session> LAST=new WeakHashMap<>();
    private static final Set<Session> RUNNING=new HashSet<>();
    public static final Set<String> VOCABULARY=Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            "session.start","session.stop","marker","input.ability","ability.request","ability.accepted","ability.rejected",
            "ability.hit","ability.effect","ability.channel","ability.presentation","ability.cooldown","ability.adrenaline",
            "queue.set","queue.clear","revolution.select","bar.assign","bar.mode","bar.restore","preferences.change",
            "preferences.switch","npc.admission","combat.auto","combat.hit","combat.target","combat.detach","combat.error")));
    private Native950CombatQa() { }
    public static synchronized boolean enabled(Player p){Session s=ACTIVE.get(p);return s!=null&&!s.closing;}
    public static String command(Player p,String arguments){
        String args=arguments==null?"":arguments.trim();
        if(args.isEmpty()||args.equalsIgnoreCase("start"))return start(p);
        if(args.equalsIgnoreCase("stop")){close(p,"command");return status(p);}
        if(args.equalsIgnoreCase("status"))return status(p);
        if(args.equalsIgnoreCase("coverage"))return coverage(p);
        if(args.startsWith("mark ")){event(p,"marker","description",args.substring(5));return enabled(p)?"Combat QA marker recorded.":"Combat QA is not active.";}
        return "Usage: ;;nxt combatqa [start|stop|status|coverage|mark <description>]";
    }
    public static synchronized String start(Player p){
        if(p==null||!p.isNative950()||!p.isActive()||p.hasFinished()||p.getRealChannel()==null||!p.getRealChannel().isActive())return "Combat QA requires an active native session.";
        Session previous=ACTIVE.get(p);if(previous!=null&&previous.finished)ACTIVE.remove(p);
        if(ACTIVE.containsKey(p))return "Combat QA is already active. "+status(p);
        if(RUNNING.size()>=MAX_SESSIONS)return "Combat QA session limit reached; wait for another session to finish.";
        try{
            Path root=Paths.get(System.getProperty("valthyron952.combatQaRoot","logs/combatqa")).toAbsolutePath().normalize();
            checkQuota(root);Files.createDirectories(root);
            Path directory=Files.createDirectory(root.resolve("session-"+UUID.randomUUID()));
            Session s=new Session(directory,p.getUsername(),provenance());
            s.accept("session.start",fields("mode","observational","screenshots",false));
            Thread worker=new Thread(s,"native950-combatqa-"+directory.getFileName());worker.setDaemon(true);
            ACTIVE.put(p,s);LAST.put(p,s);RUNNING.add(s);
            try{worker.start();}catch(RuntimeException failure){ACTIVE.remove(p);LAST.remove(p);RUNNING.remove(s);throw failure;}
            return "Combat QA started: "+directory+". No screenshots are captured.";
        }catch(IOException|RuntimeException failure){return "Combat QA could not start: "+error(failure);}
    }
    public static void event(Player p,String event,Object... values){
        Session s;synchronized(Native950CombatQa.class){s=ACTIVE.get(p);}if(s==null)return;
        try{s.accept(event,fields(values));}catch(RuntimeException invalid){s.reject(error(invalid));}
    }
    public static synchronized void close(Player p,String reason){
        Session s=ACTIVE.remove(p);if(s!=null)s.stop(reason==null?"detach":reason);
    }
    public static synchronized String status(Player p){
        Session s=LAST.get(p);return s==null?"Combat QA has no session.":s.status();
    }
    public static synchronized String coverage(Player p){
        Session s=LAST.get(p);if(s==null)return "Combat QA has no session.";
        synchronized(s){Set<String> missing=new LinkedHashSet<>(VOCABULARY);missing.removeAll(s.counts.keySet());
            return "Observed event kinds: "+s.counts+"; not observed: "+missing+". Observation counts do not certify gameplay or visuals.";}
    }
    private static Map<String,Object> fields(Object... values){
        if(values==null||values.length%2!=0||values.length>32)throw new IllegalArgumentException("Event fields must be at most 16 key/value pairs");
        Map<String,Object> map=new LinkedHashMap<>();
        for(int i=0;i<values.length;i+=2){String key=String.valueOf(values[i]);if(!key.matches("[A-Za-z][A-Za-z0-9_.-]{0,47}")||map.containsKey(key))throw new IllegalArgumentException("Invalid/duplicate event field");
            Object value=values[i+1];if(value instanceof Double&&!Double.isFinite((Double)value)||value instanceof Float&&!Float.isFinite((Float)value))throw new IllegalArgumentException("Non-finite event number");
            if(value!=null&&!(value instanceof String)&&!(value instanceof Number)&&!(value instanceof Boolean))throw new IllegalArgumentException("Event values must be scalar");
            if(value instanceof String&&((String)value).length()>MAX_TEXT)value=((String)value).substring(0,MAX_TEXT);
            map.put(key,value);
        }return map;
    }
    static final class Session implements Runnable {
        final Path directory;final String player;final Map<String,Object> provenance;
        final ArrayBlockingQueue<byte[]> queue=new ArrayBlockingQueue<>(QUEUE_LIMIT);
        final Map<String,Integer> counts=new LinkedHashMap<>();
        final long started=System.currentTimeMillis();long bytes,events,written,dropped,rejected;
        volatile boolean closing,finished;volatile String ioError="";String lastRejected="",reason="";
        Session(Path directory,String player,Map<String,Object> provenance){this.directory=directory;this.player=player;this.provenance=provenance;}
        synchronized void accept(String event,Map<String,Object> data){
            if(closing)return;
            if(!VOCABULARY.contains(event)){reject("Unknown event kind: "+bounded(event));return;}
            if(System.currentTimeMillis()-started>MAX_AGE_MILLIS){closing=true;reason="age-limit";return;}
            Map<String,Object> row=new LinkedHashMap<>();row.put("sequence",events+1);row.put("timeMillis",System.currentTimeMillis());row.put("tick",Utils.currentWorldCycle());row.put("event",event);row.put("fields",data);
            byte[] line=(JSON.toJson(row)+"\n").getBytes(StandardCharsets.UTF_8);
            if(events>=MAX_EVENTS||bytes+line.length>MAX_BYTES){closing=true;reason="evidence-limit";return;}
            if(!queue.offer(line)){dropped++;return;}
            events++;bytes+=line.length;counts.put(event,counts.getOrDefault(event,0)+1);
        }
        synchronized void reject(String message){rejected++;lastRejected=bounded(message);}
        synchronized void stop(String why){if(closing)return;accept("session.stop",fields("reason",bounded(why)));reason=bounded(why);closing=true;}
        synchronized String status(){return "Combat QA "+(finished?completion():closing?"finalizing":"active")+": events="+events+", written="+written+", dropped="+dropped+", rejected="+rejected+", bytes="+bytes+", evidence="+directory+(ioError.isEmpty()?"":"; I/O error="+ioError)+(lastRejected.isEmpty()?"":"; rejected="+lastRejected);}
        private String completion(){return !ioError.isEmpty()?"failed":dropped>0||rejected>0?"completed-with-loss":"completed";}
        public void run(){
            try(FileOutputStream output=new FileOutputStream(directory.resolve("timeline.jsonl").toFile())){
                while(!closing||!queue.isEmpty()){
                    byte[] line=queue.poll(100,TimeUnit.MILLISECONDS);
                    if(line!=null){output.write(line);synchronized(this){written++;}}
                    else if(System.currentTimeMillis()-started>MAX_AGE_MILLIS){synchronized(this){closing=true;reason="age-limit";}}
                }output.flush();output.getFD().sync();
            }catch(IOException|InterruptedException failure){ioError=error(failure);closing=true;if(failure instanceof InterruptedException)Thread.currentThread().interrupt();}
            finally{
                synchronized(this){if(!queue.isEmpty()){dropped+=queue.size();queue.clear();}}
                try{writeManifest();}catch(IOException|RuntimeException failure){ioError=(ioError.isEmpty()?"":ioError+"; ")+error(failure);}
                finished=true;
                synchronized(Native950CombatQa.class){RUNNING.remove(this);}
            }
        }
        private synchronized void writeManifest()throws IOException{
            Map<String,Object> summary=new LinkedHashMap<>();summary.put("version",1);summary.put("player",player);summary.put("startedMillis",started);summary.put("endedMillis",System.currentTimeMillis());summary.put("reason",reason);
            summary.put("status",completion());summary.put("ioError",ioError);summary.put("events",events);summary.put("written",written);summary.put("dropped",dropped);summary.put("rejected",rejected);summary.put("lastRejected",lastRejected);summary.put("eventCounts",counts);summary.put("provenance",provenance);
            summary.put("evidenceScope","Observed server events only. No screenshots, rendered acceptance, gameplay-state comparison, or save-file access.");
            Path temporary=directory.resolve("session-index.json.tmp"),target=directory.resolve("session-index.json");
            try(FileOutputStream out=new FileOutputStream(temporary.toFile())){out.write(JSON.toJson(summary).getBytes(StandardCharsets.UTF_8));out.flush();out.getFD().sync();}
            Files.move(temporary,target,StandardCopyOption.ATOMIC_MOVE);
        }
    }
    private static void checkQuota(Path root)throws IOException{
        if(!Files.exists(root))return;long total=0;int sessions=0;
        try(DirectoryStream<Path> dirs=Files.newDirectoryStream(root,"session-*")){
            for(Path dir:dirs){if(++sessions>=64)throw new IOException("Evidence retention limit reached; archive reviewed sessions first");
                if(!Files.isDirectory(dir,LinkOption.NOFOLLOW_LINKS))continue;
                try(DirectoryStream<Path> files=Files.newDirectoryStream(dir)){for(Path file:files)if(Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS))total+=Files.size(file);}
                if(total>MAX_ROOT_BYTES-MAX_SESSIONS*MAX_BYTES)throw new IOException("Evidence byte quota reached; archive reviewed sessions first");
            }
        }
    }
    static Map<String,Object> provenance(){
        Map<String,Object> map=new LinkedHashMap<>();map.put("java",System.getProperty("java.version","unknown"));map.put("cacheReadOnly",Cache.isFlatReadOnly());map.put("dataRoot",Paths.get(System.getProperty("valthyron952.data","data")).toAbsolutePath().normalize().toString());
        for(Class<?> type:new Class<?>[]{Native950CombatQa.class,Native950Abilities.class,Native950ActionBar.class}){
            String key=type.getSimpleName();try{map.put(key+".location",type.getProtectionDomain().getCodeSource().getLocation().toExternalForm());
                try(InputStream in=type.getResourceAsStream("/"+type.getName().replace('.','/')+".class")){map.put(key+".sha256",hash(in));}
            }catch(IOException|RuntimeException failure){map.put(key+".error",error(failure));}
        }
        try{if(Cache.isFlatReadOnly()){byte[] raw=Cache.STORE.getIndexes()[18].getFile(0,50);map.put("cache.npc50.sha256",raw==null?"missing":hash(new ByteArrayInputStream(raw)));}}
        catch(IOException|RuntimeException failure){map.put("cache.error",error(failure));}
        map.put("scope","Loaded class locations/bytes and selected cache entry; not whole-release certification");return map;
    }
    private static String hash(InputStream in)throws IOException{
        if(in==null)return "missing";try{MessageDigest digest=MessageDigest.getInstance("SHA-256");byte[] bytes=new byte[32768];int n;while((n=in.read(bytes))!=-1)digest.update(bytes,0,n);StringBuilder out=new StringBuilder();for(byte b:digest.digest())out.append(String.format(Locale.ROOT,"%02x",b&255));return out.toString();}
        catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
    private static String bounded(String text){return text==null?"":text.length()>MAX_TEXT?text.substring(0,MAX_TEXT):text;}
    private static String error(Throwable failure){return failure.getClass().getSimpleName()+": "+bounded(failure.getMessage());}
}
