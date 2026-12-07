package com.rs.game.player.client;
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
/** Forced write-ahead intent for one profile plus GE escrow. Invoked only under the native save-directory lock. */
final class Native950GrandExchangeJournal {
 static final String LEDGER=".native950-exchange.ledger",INTENT=".native950-exchange.intent";
 static final int MAX_INTENT=Native950GrandExchangeBook.MAX_BYTES+Native950SaveStore.MAX_FILE_SIZE+1024;
 private static final byte[] MAGIC={'A','N','X','T','G','E','1','\n'};
 interface Access {
  Path directory();Path profile(String name);void validateDirectory(boolean create)throws IOException;
  byte[] read(Path file,int max,boolean absent)throws IOException;void atomic(Path file,byte[] bytes)throws IOException;
  void prepareProfile(String name)throws IOException;void validateProfile(String name,byte[] bytes)throws IOException;void fault(String stage)throws IOException;
 }
 static final class Failure extends IOException {final boolean durableIntent;Failure(boolean durable,IOException why){super(durable?"Exchange has durable pending intent":"Exchange failed before durable intent",why);durableIntent=durable;}}
 static byte[] load(Access a)throws IOException{a.validateDirectory(false);recover(a);return a.read(a.directory().resolve(LEDGER),Native950GrandExchangeBook.MAX_BYTES,true);}
 static void save(Access a,Native950Save character,byte[] expected,byte[] future)throws IOException {
  a.validateDirectory(true);recover(a);Native950GrandExchangeBook.decode(future);
  byte[] current=a.read(a.directory().resolve(LEDGER),Native950GrandExchangeBook.MAX_BYTES,true);if(!Arrays.equals(current,expected))throw new IOException("Exchange ledger changed externally; refusing stale commit");
  Intent i=new Intent();i.beforeBook=current==null?null:hash(current);i.afterBook=future.clone();
  if(character!=null){i.name=character.username();i.afterPlayer=Native950SaveStore.encode(character);a.prepareProfile(i.name);byte[] prior=a.read(a.profile(i.name),Native950SaveStore.MAX_FILE_SIZE,true);i.beforePlayer=prior==null?null:hash(prior);}
  byte[] bytes=encode(i);boolean durable=false;
  try{a.fault("ge-before-intent");a.atomic(a.directory().resolve(INTENT),bytes);durable=true;a.fault("ge-after-intent");
   if(i.name!=null){a.fault("ge-before-profile");a.atomic(a.profile(i.name),i.afterPlayer);a.fault("ge-after-profile");}
   a.fault("ge-before-ledger");a.atomic(a.directory().resolve(LEDGER),i.afterBook);a.fault("ge-after-ledger");
   a.fault("ge-before-retire");Files.delete(a.directory().resolve(INTENT));
  }catch(IOException failure){throw new Failure(durable,failure);}
 }
 static void recover(Access a)throws IOException {
  a.validateDirectory(false);byte[] bytes=a.read(a.directory().resolve(INTENT),MAX_INTENT,true);if(bytes==null)return;
  if(Files.exists(a.directory().resolve(".native950-pair.intent"),LinkOption.NOFOLLOW_LINKS))throw new IOException("Overlapping economic intents; refusing ambiguous recovery");
  Intent i=decode(a,bytes);boolean book=replace(a.read(a.directory().resolve(LEDGER),Native950GrandExchangeBook.MAX_BYTES,true),i.beforeBook,i.afterBook),player=false;
  if(i.name!=null){player=replace(a.read(a.profile(i.name),Native950SaveStore.MAX_FILE_SIZE,true),i.beforePlayer,i.afterPlayer);if(player)a.prepareProfile(i.name);}
  // Check BOTH original/future fingerprints before changing either target.
  if(player)a.atomic(a.profile(i.name),i.afterPlayer);if(book)a.atomic(a.directory().resolve(LEDGER),i.afterBook);Files.delete(a.directory().resolve(INTENT));
 }
 private static boolean replace(byte[] current,byte[] prior,byte[] future)throws IOException{if(Arrays.equals(current,future))return false;if(current==null?prior!=null:prior==null||!MessageDigest.isEqual(hash(current),prior))throw new IOException("Pending exchange target diverged from its original or committed state");return true;}
 private static final class Intent {String name;byte[] beforePlayer,afterPlayer,beforeBook,afterBook;}
 private static byte[] encode(Intent i)throws IOException{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);out.write(MAGIC);out.writeInt(1);out.writeBoolean(i.name!=null);if(i.name!=null){out.writeUTF(i.name);prior(out,i.beforePlayer);out.writeInt(i.afterPlayer.length);out.write(i.afterPlayer);}prior(out,i.beforeBook);out.writeInt(i.afterBook.length);out.write(i.afterBook);out.flush();byte[] body=bytes.toByteArray();bytes.write(hash(body));if(bytes.size()>MAX_INTENT)throw new IOException("Exchange intent size");return bytes.toByteArray();}
 private static void prior(DataOutputStream out,byte[] hash)throws IOException{out.writeBoolean(hash!=null);if(hash!=null)out.write(hash);}
 private static byte[] prior(DataInputStream in)throws IOException{int present=in.readUnsignedByte();if(present>1)throw new IOException("Invalid prior fingerprint flag");if(present==0)return null;byte[] result=new byte[32];in.readFully(result);return result;}
 private static Intent decode(Access a,byte[] bytes)throws IOException{if(bytes.length<56||bytes.length>MAX_INTENT)throw new IOException("Exchange intent size");byte[] body=Arrays.copyOf(bytes,bytes.length-32);if(!MessageDigest.isEqual(hash(body),Arrays.copyOfRange(bytes,body.length,bytes.length)))throw new IOException("Exchange intent checksum mismatch");try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(body));byte[] magic=new byte[8];in.readFully(magic);if(!Arrays.equals(magic,MAGIC)||in.readInt()!=1)throw new IOException("Exchange intent format");Intent i=new Intent();int present=in.readUnsignedByte();if(present>1)throw new IOException("Exchange participant flag");if(present==1){i.name=in.readUTF();if(!i.name.equals(Native950Save.canonicalUsername(i.name)))throw new IOException("Exchange participant name");i.beforePlayer=prior(in);int n=in.readInt();if(n<1||n>Native950SaveStore.MAX_FILE_SIZE)throw new IOException("Exchange profile size");i.afterPlayer=new byte[n];in.readFully(i.afterPlayer);a.validateProfile(i.name,i.afterPlayer);}i.beforeBook=prior(in);int n=in.readInt();if(n<1||n>Native950GrandExchangeBook.MAX_BYTES)throw new IOException("Exchange ledger size");i.afterBook=new byte[n];in.readFully(i.afterBook);Native950GrandExchangeBook.decode(i.afterBook);if(in.available()!=0)throw new IOException("Trailing exchange intent bytes");return i;}catch(IllegalArgumentException invalid){throw new IOException("Invalid exchange intent",invalid);}}
 private static byte[] hash(byte[] b){try{return MessageDigest.getInstance("SHA-256").digest(b);}catch(Exception impossible){throw new AssertionError(impossible);}}
}
