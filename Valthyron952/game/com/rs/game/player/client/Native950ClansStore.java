package com.rs.game.player.client;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Authoritative local clans, stored independently of character checkpoints so offline kicks persist.
 * One bounded checksummed snapshot, forced then atomically replaced. Corrupt/external state never resets. */
final class Native950ClansStore {
    static final int MAX_CLANS=500,MAX_MEMBERS=500,MAX_BYTES=2*1024*1024;
    private static final byte[] MAGIC={'N','9','5','0','C','L','1','\n'};
    static final class Clan {
        final long id,revision;final String title,owner,motto;final LinkedHashMap<String,Integer> members;final LinkedHashSet<String> bans;
        final boolean guestEnter,guestTalk;
        Clan(long id,long rev,String title,String owner,Map<String,Integer> members,Set<String>bans,boolean enter,boolean talk,String motto){
            if(id<1||rev<1||canonicalTitle(title)==null||!validName(owner)||members==null||members.isEmpty()||members.size()>MAX_MEMBERS||bans==null||bans.size()>100||!validMotto(motto))throw new IllegalArgumentException("Invalid clan");
            this.id=id;revision=rev;this.title=title;this.owner=owner;this.members=new LinkedHashMap<>(members);this.bans=new LinkedHashSet<>(bans);guestEnter=enter;guestTalk=talk;this.motto=motto;
            int owners=0;for(Map.Entry<String,Integer> row:members.entrySet()){if(!validName(row.getKey())||row.getValue()==null||!validRank(row.getValue()))throw new IllegalArgumentException("Invalid member");if(row.getValue()==126)owners++;}
            if(owners!=1||!Integer.valueOf(126).equals(members.get(owner)))throw new IllegalArgumentException("Missing clan owner");
            for(String banned:bans)if(!validName(banned)||members.containsKey(banned))throw new IllegalArgumentException("Invalid clan ban");
        }
        int rank(String name){Integer r=members.get(name);return r==null?-1:r;}
        Clan change(String owner,Map<String,Integer> members,Set<String>bans,boolean enter,boolean talk,String motto){return new Clan(id,revision+1,title,owner,members,bans,enter,talk,motto);}
    }
    static final class State {
        final long nextId;final LinkedHashMap<Long,Clan> clans;
        State(long nextId,Map<Long,Clan> clans){if(nextId<1||clans==null||clans.size()>MAX_CLANS)throw new IllegalArgumentException("Clan capacity");this.nextId=nextId;this.clans=new LinkedHashMap<>(clans);Set<String> names=new HashSet<>(),members=new HashSet<>();for(Map.Entry<Long,Clan> row:clans.entrySet()){Clan c=row.getValue();if(c==null||c.id!=row.getKey()||c.id>=nextId||!names.add(canonicalTitle(c.title)))throw new IllegalArgumentException("Duplicate clan");for(String member:c.members.keySet())if(!members.add(member))throw new IllegalArgumentException("Multiple clan membership");}}
    }
    private final Path directory;private byte[] expected;private boolean loaded;
    Native950ClansStore(Path directory){this.directory=directory==null?null:directory.toAbsolutePath().normalize();}
    static Native950ClansStore configured(){return configured(System.getenv("OPENNXT_PLAYER_SAVE_PATH"));}
    static Native950ClansStore configured(String value){if(value==null||value.trim().isEmpty())return new Native950ClansStore(null);Path path=Paths.get(value);if(!path.isAbsolute()||path.normalize().getParent()==null)throw new IllegalArgumentException("Clan persistence requires absolute modern player directory");return new Native950ClansStore(path.normalize().resolveSibling("clans"));}
    synchronized State load()throws IOException{if(directory==null){loaded=true;return new State(1,Collections.emptyMap());}Path file=directory.resolve("clans950.dat");if(!Files.exists(file)){loaded=true;expected=null;return new State(1,Collections.emptyMap());}byte[] bytes=read(file);State state=decode(bytes);expected=bytes;loaded=true;return state;}
    synchronized void save(State state)throws IOException{
        if(!loaded)throw new IOException("Clan store not loaded");byte[] bytes=encode(state);if(directory==null){expected=bytes;return;}
        Files.createDirectories(directory);Path file=directory.resolve("clans950.dat");byte[] current=Files.exists(file)?read(file):null;
        if(!Arrays.equals(current,expected))throw new IOException("Clan file changed externally; refusing stale replacement");
        if(current!=null)atomic(directory.resolve("clans950.dat.bak"),current);
        atomic(file,bytes);expected=bytes;
    }
    private void atomic(Path target,byte[] bytes)throws IOException{Path temporary=directory.resolve(".clans950-"+UUID.randomUUID()+".tmp");try{try(FileChannel channel=FileChannel.open(temporary,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE)){ByteBuffer b=ByteBuffer.wrap(bytes);while(b.hasRemaining())channel.write(b);channel.force(true);}Files.move(temporary,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}finally{Files.deleteIfExists(temporary);}}
    private static byte[] read(Path file)throws IOException{long size=Files.size(file);if(size<44||size>MAX_BYTES)throw new IOException("Invalid clan snapshot size");return Files.readAllBytes(file);}
    static byte[] encode(State state)throws IOException{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);out.write(MAGIC);out.writeInt(1);out.writeLong(state.nextId);out.writeInt(state.clans.size());for(Clan c:state.clans.values()){out.writeLong(c.id);out.writeLong(c.revision);out.writeUTF(c.title);out.writeUTF(c.owner);out.writeBoolean(c.guestEnter);out.writeBoolean(c.guestTalk);out.writeUTF(c.motto);out.writeShort(c.members.size());for(Map.Entry<String,Integer> row:c.members.entrySet()){out.writeUTF(row.getKey());out.writeByte(row.getValue());}out.writeShort(c.bans.size());for(String name:c.bans)out.writeUTF(name);}out.flush();byte[] body=bytes.toByteArray();bytes.write(digest(body));if(bytes.size()>MAX_BYTES)throw new IOException("Clan snapshot capacity");return bytes.toByteArray();}
    static State decode(byte[] bytes)throws IOException{try{if(bytes==null||bytes.length<56||bytes.length>MAX_BYTES)throw new IOException("Invalid clan snapshot");byte[] body=Arrays.copyOf(bytes,bytes.length-32);if(!MessageDigest.isEqual(digest(body),Arrays.copyOfRange(bytes,bytes.length-32,bytes.length)))throw new IOException("Clan snapshot checksum mismatch");DataInputStream in=new DataInputStream(new ByteArrayInputStream(body));byte[] magic=new byte[8];in.readFully(magic);if(!Arrays.equals(magic,MAGIC)||in.readInt()!=1)throw new IOException("Unknown clan snapshot");long next=in.readLong();int count=in.readInt();if(count<0||count>MAX_CLANS)throw new IOException("Clan count");Map<Long,Clan> clans=new LinkedHashMap<>();for(int i=0;i<count;i++){long id=in.readLong(),rev=in.readLong();String title=in.readUTF(),owner=in.readUTF();boolean enter=in.readBoolean(),talk=in.readBoolean();String motto=in.readUTF();int n=in.readUnsignedShort();if(n<1||n>MAX_MEMBERS)throw new IOException("Member count");Map<String,Integer> members=new LinkedHashMap<>();for(int k=0;k<n;k++){String name=in.readUTF();int rank=in.readUnsignedByte();if(members.put(name,rank)!=null)throw new IOException("Duplicate member");}n=in.readUnsignedShort();if(n>100)throw new IOException("Ban count");Set<String>bans=new LinkedHashSet<>();for(int k=0;k<n;k++)if(!bans.add(in.readUTF()))throw new IOException("Duplicate ban");Clan c=new Clan(id,rev,title,owner,members,bans,enter,talk,motto);if(clans.put(id,c)!=null)throw new IOException("Duplicate clan ID");}if(in.available()!=0)throw new IOException("Trailing clan bytes");return new State(next,clans);}catch(IllegalArgumentException bad){throw new IOException("Invalid clan state",bad);}}
    static boolean validName(String name){return name!=null&&name.equals(Native950SocialState.canonical(name));}
    static boolean validMotto(String text){if(text==null||text.length()>80||text.indexOf('<')>=0||text.indexOf('>')>=0)return false;for(char c:text.toCharArray())if(Character.isISOControl(c))return false;return java.nio.charset.Charset.forName("windows-1252").newEncoder().canEncode(text);}
    static boolean validRank(int rank){return rank>=0&&rank<=5||rank>=100&&rank<=103||rank==125||rank==126;}
    static String canonicalTitle(String value){if(value==null)return null;String s=value.trim().replace('_',' ').toLowerCase(Locale.ROOT);if(s.length()<1||s.length()>20||s.startsWith(" ")||s.endsWith(" ")||s.contains("  "))return null;for(char c:s.toCharArray())if(c!=' '&&(c<'a'||c>'z')&&(c<'0'||c>'9'))return null;return s;}
    private static byte[] digest(byte[] bytes){try{return MessageDigest.getInstance("SHA-256").digest(bytes);}catch(Exception impossible){throw new AssertionError(impossible);}}
}
