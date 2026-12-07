package com.rs.game.player.client;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Durable homestead membership authority, independent of character checkpoints.
 * A forced checksummed snapshot is atomically replaced; stale/corrupt state never resets.
 * Personal house layouts remain exclusively in each character's existing housing feature. */
final class Native950HomesteadsStore {
    static final int MAX_ESTATES=2000,MAX_BYTES=2*1024*1024;
    private static final byte[] MAGIC={'N','9','5','0','H','S','1','\n'};
    static final class Estate {
        final long id,revision;final String title,founder;final boolean publicAccess,finalised;
        final Map<String,Integer> plots;
        Estate(long id,long revision,String title,String founder,boolean publicAccess,boolean finalised,Map<String,Integer> plots){
            if(id<1||revision<1||!validUser(founder)||plots==null||plots.isEmpty()||plots.size()>5||title==null||!title.isEmpty()&&canonicalTitle(title)==null||finalised&&title.isEmpty())throw new IllegalArgumentException("Invalid homestead");
            Set<Integer> assigned=new HashSet<Integer>();
            for(Map.Entry<String,Integer> e:plots.entrySet())if(!validUser(e.getKey())||e.getValue()==null||e.getValue()<0||e.getValue()>4||!assigned.add(e.getValue()))throw new IllegalArgumentException("Invalid plot membership");
            if(!plots.containsKey(founder))throw new IllegalArgumentException("Founder must be a member");
            this.id=id;this.revision=revision;this.title=title;this.founder=founder;this.publicAccess=publicAccess;this.finalised=finalised;this.plots=Collections.unmodifiableMap(new LinkedHashMap<String,Integer>(plots));
        }
        Estate change(String title,String founder,boolean publicAccess,boolean finalised,Map<String,Integer> plots){return new Estate(id,revision+1,title,founder,publicAccess,finalised,plots);}
    }
    static final class State {
        final long nextId;final Map<Long,Estate> estates;
        State(long nextId,Map<Long,Estate> estates){
            if(nextId<1||estates==null||estates.size()>MAX_ESTATES)throw new IllegalArgumentException("Homestead capacity");
            Set<String> users=new HashSet<String>(),titles=new HashSet<String>();
            for(Map.Entry<Long,Estate> e:estates.entrySet()){Estate h=e.getValue();if(h==null||e.getKey()!=h.id||h.id>=nextId||!h.title.isEmpty()&&!titles.add(canonicalTitle(h.title)))throw new IllegalArgumentException("Duplicate homestead");for(String n:h.plots.keySet())if(!users.add(n))throw new IllegalArgumentException("Multiple homestead membership");}
            this.nextId=nextId;this.estates=Collections.unmodifiableMap(new LinkedHashMap<Long,Estate>(estates));
        }
    }
    private final Path directory;private byte[] expected;private boolean loaded;
    Native950HomesteadsStore(Path directory){this.directory=directory==null?null:directory.toAbsolutePath().normalize();}
    static Native950HomesteadsStore configured(){String s=System.getenv("OPENNXT_PLAYER_SAVE_PATH");if(s==null||s.trim().isEmpty())return new Native950HomesteadsStore(null);Path p=Paths.get(s);if(!p.isAbsolute()||p.normalize().getParent()==null)throw new IllegalArgumentException("Absolute player save directory required");return new Native950HomesteadsStore(p.normalize().resolveSibling("homesteads"));}
    synchronized State load()throws IOException{if(directory==null){loaded=true;return new State(1,Collections.<Long,Estate>emptyMap());}Path file=directory.resolve("homesteads950.dat");if(!Files.exists(file)){loaded=true;expected=null;return new State(1,Collections.<Long,Estate>emptyMap());}byte[] bytes=read(file);State result=decode(bytes);expected=bytes;loaded=true;return result;}
    synchronized void save(State state)throws IOException{
        if(!loaded)throw new IOException("Homestead store is not loaded");byte[] bytes=encode(state);if(directory==null){expected=bytes;return;}
        Files.createDirectories(directory);Path file=directory.resolve("homesteads950.dat");byte[] current=Files.exists(file)?read(file):null;
        if(!Arrays.equals(current,expected))throw new IOException("Homestead file changed externally; refusing stale replacement");
        if(current!=null)atomic(directory.resolve("homesteads950.dat.bak"),current);atomic(file,bytes);expected=bytes;
    }
    private void atomic(Path target,byte[] bytes)throws IOException{Path temporary=directory.resolve(".homesteads950-"+UUID.randomUUID()+".tmp");try{try(FileChannel c=FileChannel.open(temporary,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE)){ByteBuffer b=ByteBuffer.wrap(bytes);while(b.hasRemaining())c.write(b);c.force(true);}Files.move(temporary,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}finally{Files.deleteIfExists(temporary);}}
    private static byte[] read(Path file)throws IOException{if(Files.isSymbolicLink(file))throw new IOException("Homestead snapshot must be a regular file");long n=Files.size(file);if(n<56||n>MAX_BYTES)throw new IOException("Invalid homestead snapshot size");return Files.readAllBytes(file);}
    static byte[] encode(State s)throws IOException{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream o=new DataOutputStream(bytes);o.write(MAGIC);o.writeInt(1);o.writeLong(s.nextId);o.writeInt(s.estates.size());for(Estate e:s.estates.values()){o.writeLong(e.id);o.writeLong(e.revision);o.writeUTF(e.title);o.writeUTF(e.founder);o.writeBoolean(e.publicAccess);o.writeBoolean(e.finalised);o.writeByte(e.plots.size());for(Map.Entry<String,Integer> p:e.plots.entrySet()){o.writeUTF(p.getKey());o.writeByte(p.getValue());}}o.flush();bytes.write(digest(bytes.toByteArray()));if(bytes.size()>MAX_BYTES)throw new IOException("Homestead snapshot capacity");return bytes.toByteArray();}
    static State decode(byte[] bytes)throws IOException{try{
        if(bytes==null||bytes.length<56||bytes.length>MAX_BYTES)throw new IOException("Invalid homestead snapshot");byte[] body=Arrays.copyOf(bytes,bytes.length-32);if(!MessageDigest.isEqual(digest(body),Arrays.copyOfRange(bytes,bytes.length-32,bytes.length)))throw new IOException("Homestead checksum mismatch");
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(body));byte[] magic=new byte[8];in.readFully(magic);if(!Arrays.equals(magic,MAGIC)||in.readInt()!=1)throw new IOException("Unknown homestead snapshot");long next=in.readLong();int count=in.readInt();if(count<0||count>MAX_ESTATES)throw new IOException("Homestead count");Map<Long,Estate> estates=new LinkedHashMap<Long,Estate>();
        for(int i=0;i<count;i++){long id=in.readLong(),revision=in.readLong();String title=in.readUTF(),founder=in.readUTF();boolean access=in.readBoolean(),finalised=in.readBoolean();int n=in.readUnsignedByte();if(n<1||n>5)throw new IOException("Homestead member count");Map<String,Integer> plots=new LinkedHashMap<String,Integer>();for(int j=0;j<n;j++){String name=in.readUTF();int plot=in.readUnsignedByte();if(plots.put(name,plot)!=null)throw new IOException("Duplicate member");}Estate e=new Estate(id,revision,title,founder,access,finalised,plots);if(estates.put(id,e)!=null)throw new IOException("Duplicate estate");}
        if(in.available()!=0)throw new IOException("Trailing homestead state");return new State(next,estates);
    }catch(IllegalArgumentException bad){throw new IOException("Invalid homestead state",bad);}}
    static boolean validUser(String s){return s!=null&&s.equals(Native950SocialState.canonical(s));}
    static String canonicalTitle(String s){return Native950ClansStore.canonicalTitle(s);}
    private static byte[] digest(byte[] b){try{return MessageDigest.getInstance("SHA-256").digest(b);}catch(Exception e){throw new AssertionError(e);}}
}
