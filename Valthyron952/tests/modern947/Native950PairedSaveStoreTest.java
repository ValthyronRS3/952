package com.rs.game.player.client;
import java.io.*;import java.nio.*;import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.util.*;import java.util.stream.*;import org.junit.*;import org.junit.rules.TemporaryFolder;import static org.junit.Assert.*;
/** Only disposable profiles: interrupt every durable boundary and reopen an independent store. */
public class Native950PairedSaveStoreTest {
 @Rule public TemporaryFolder temporary=new TemporaryFolder();
 private Native950Save sample(String name,int coins){int[] ids=new int[28],amounts=new int[28];Arrays.fill(ids,-1);ids[0]=995;amounts[0]=coins;return new Native950Save(name,3222,3222,0,ids,amounts,new int[0],new int[0]);}
 private Path file(Path dir,String name)throws Exception{byte[] hash=MessageDigest.getInstance("SHA-256").digest(name.getBytes(StandardCharsets.US_ASCII));StringBuilder value=new StringBuilder();for(byte b:hash)value.append(String.format("%02x",b&255));return dir.resolve(value+".950");}
 private Path intent(Path dir){return dir.resolve(".native950-pair.intent");}
 private void seed(Path dir)throws Exception{Native950SaveStore s=new Native950SaveStore(dir);s.save(sample("alice",10));s.save(sample("bob",20));}
 private void equal(Native950Save expected,Native950Save actual){assertTrue(actual.changedSections(expected).toString(),actual.changedSections(expected).isEmpty());}
 private interface Io{void run()throws Exception;}
 private IOException fails(Io work)throws Exception{try{work.run();fail("Expected failure");return null;}catch(IOException expected){return expected;}}
 private void checksum(byte[] data)throws Exception{byte[] hash=MessageDigest.getInstance("SHA-256").digest(Arrays.copyOf(data,data.length-32));System.arraycopy(hash,0,data,data.length-32,32);}
 @Test public void successAndIdempotentRecoveryPreserveBothSnapshots()throws Exception{
  Path dir=temporary.newFolder().toPath();seed(dir);Native950SaveStore s=new Native950SaveStore(dir);
  Native950Save a=sample("alice",25),b=sample("bob",5);s.savePair(a,b);assertFalse(Files.exists(intent(dir)));s.recoverPendingPair();s.recoverPendingPair();equal(a,s.load("alice"));equal(b,s.load("bob"));
  assertTrue(s.sameDirectory(new Native950SaveStore(dir.resolve("."))));assertFalse(s.sameDirectory(new Native950SaveStore(temporary.newFolder().toPath())));
 }
 @Test public void everyInterruptionRecoversBothOrLeavesBothBeforeIntent()throws Exception{
  for(String stage:new String[]{"before-intent","after-intent","before-first","after-first","before-second","after-second","before-retire"}){
   Path dir=temporary.newFolder().toPath();seed(dir);byte[] oldA=Files.readAllBytes(file(dir,"alice")),oldB=Files.readAllBytes(file(dir,"bob"));
   Native950SaveStore failing=new Native950SaveStore(dir,at->{if(stage.equals(at))throw new IOException(stage);});
   IOException error=fails(()->failing.savePair(sample("alice",25),sample("bob",5)));assertTrue(error instanceof Native950SaveStore.PairSaveException);
   boolean committed=!stage.equals("before-intent");assertEquals(committed,((Native950SaveStore.PairSaveException)error).durableIntent);
   if(!committed){assertArrayEquals(oldA,Files.readAllBytes(file(dir,"alice")));assertArrayEquals(oldB,Files.readAllBytes(file(dir,"bob")));assertFalse(Files.exists(intent(dir)));}
   Native950SaveStore fresh=new Native950SaveStore(dir);equal(sample("alice",committed?25:10),fresh.load("alice"));equal(sample("bob",committed?5:20),fresh.load("bob"));
   fresh.recoverPendingPair();assertFalse(Files.exists(intent(dir)));
  }
 }
 @Test public void loadEitherParticipantAndOrdinarySaveRecoverBeforeTheyProceed()throws Exception{
  Path dir=temporary.newFolder().toPath();seed(dir);Native950SaveStore failing=new Native950SaveStore(dir,at->{if(at.equals("after-first"))throw new IOException("crash");});
  fails(()->failing.savePair(sample("alice",25),sample("bob",5)));
  Native950SaveStore reopened=new Native950SaveStore(dir);reopened.save(sample("charlie",7));equal(sample("alice",25),reopened.load("alice"));equal(sample("bob",5),reopened.load("bob"));assertFalse(Files.exists(intent(dir)));
 }
 @Test public void corruptedIntentBlocksAllReadsAndWritesWithoutTouchingProfiles()throws Exception{
  Path dir=temporary.newFolder().toPath();seed(dir);Native950SaveStore failing=new Native950SaveStore(dir,at->{if(at.equals("after-intent"))throw new IOException("crash");});
  fails(()->failing.savePair(sample("alice",25),sample("bob",5)));byte[] bytes=Files.readAllBytes(intent(dir));bytes[15]^=1;Files.write(intent(dir),bytes);
  byte[] a=Files.readAllBytes(file(dir,"alice")),b=Files.readAllBytes(file(dir,"bob"));Native950SaveStore reopened=new Native950SaveStore(dir);
  fails(()->reopened.load("alice"));fails(()->reopened.save(sample("charlie",1)));fails(()->reopened.savePair(sample("alice",1),sample("bob",29)));
  assertArrayEquals(a,Files.readAllBytes(file(dir,"alice")));assertArrayEquals(b,Files.readAllBytes(file(dir,"bob")));assertArrayEquals(bytes,Files.readAllBytes(intent(dir)));
 }
 @Test public void validChecksumStillRejectsUnsafeNamesHugeLengthsAndTrailingBytes()throws Exception{
  for(int variant=0;variant<3;variant++){
   Path dir=temporary.newFolder().toPath();seed(dir);Native950SaveStore s=new Native950SaveStore(dir,at->{if(at.equals("after-intent"))throw new IOException("crash");});fails(()->s.savePair(sample("alice",25),sample("bob",5)));
   byte[] original=Files.readAllBytes(intent(dir)),bad=original.clone();
   if(variant==0){bad[16]='.';bad[17]='/';}
   if(variant==1)ByteBuffer.wrap(bad).putInt(12,Integer.MAX_VALUE);
   if(variant==2){bad=Arrays.copyOf(original,original.length+1);System.arraycopy(original,original.length-32,bad,original.length-31,32);}
   checksum(bad);Files.write(intent(dir),bad);fails(()->new Native950SaveStore(dir).load("alice"));
   assertArrayEquals(Native950SaveStore.encode(sample("alice",10)),Files.readAllBytes(file(dir,"alice")));
  }
 }
 @Test public void changedSecondTargetBlocksRecoveryBeforeFirstReplacement()throws Exception{
  Path dir=temporary.newFolder().toPath();seed(dir);Native950SaveStore s=new Native950SaveStore(dir,at->{if(at.equals("after-intent"))throw new IOException("crash");});fails(()->s.savePair(sample("alice",25),sample("bob",5)));
  byte[] changed=Native950SaveStore.encode(sample("bob",999));Files.write(file(dir,"bob"),changed);fails(()->new Native950SaveStore(dir).recoverPendingPair());
  assertArrayEquals(Native950SaveStore.encode(sample("alice",10)),Files.readAllBytes(file(dir,"alice")));assertArrayEquals(changed,Files.readAllBytes(file(dir,"bob")));assertTrue(Files.exists(intent(dir)));
 }
 @Test public void corruptOriginalOrSameParticipantNeverCreatesIntent()throws Exception{
  Path dir=temporary.newFolder().toPath();seed(dir);byte[] corrupt=Files.readAllBytes(file(dir,"bob"));corrupt[0]^=1;Files.write(file(dir,"bob"),corrupt);
  fails(()->new Native950SaveStore(dir).savePair(sample("alice",25),sample("bob",5)));assertFalse(Files.exists(intent(dir)));assertArrayEquals(Native950SaveStore.encode(sample("alice",10)),Files.readAllBytes(file(dir,"alice")));
  try{new Native950SaveStore(dir).savePair(sample("alice",1),sample("ALICE",2));fail();}catch(IllegalArgumentException expected){}
 }
 @Test public void missingPriorProfilesCanRecoverAnInterruptedFirstCheckpoint()throws Exception{
  Path dir=temporary.newFolder().toPath();Native950SaveStore s=new Native950SaveStore(dir,at->{if(at.equals("after-first"))throw new IOException("crash");});
  fails(()->s.savePair(sample("alice",25),sample("bob",5)));Native950SaveStore fresh=new Native950SaveStore(dir);equal(sample("bob",5),fresh.load("bob"));equal(sample("alice",25),fresh.load("alice"));
 }
 @Test public void recoveredOriginalBytesAreBackedUpBeforeIntent()throws Exception{
  Path dir=temporary.newFolder().toPath();seed(dir);Path path=file(dir,"bob");byte[] bytes=Files.readAllBytes(path);
  ByteBuffer in=ByteBuffer.wrap(bytes);in.position(16);int name=in.getInt();in.position(in.position()+name+12);
  for(int i=0;i<3;i++){int n=in.getInt();in.position(in.position()+n*8);}in.get();int count=in.getInt();
  for(int i=0;i<count;i++){int tag=in.getInt(),length=in.getInt();if(tag==2){in.putInt(in.position()+8,101);break;}in.position(in.position()+length);}
  checksum(bytes);Files.write(path,bytes);
  Native950SaveStore s=new Native950SaveStore(dir,at->{if(at.equals("after-intent"))throw new IOException("crash");});fails(()->s.savePair(sample("alice",25),sample("bob",5)));
  try(Stream<Path> paths=Files.list(dir)){Path backup=paths.filter(p->p.toString().contains(".recovered-")).findFirst().get();assertArrayEquals(bytes,Files.readAllBytes(backup));}
  Native950SaveStore fresh=new Native950SaveStore(dir);equal(sample("bob",5),fresh.load("bob"));
 }
 @Test public void typedItemStateAndNonContainerSectionsSurviveHalfWrittenPair()throws Exception{
  Path dir=temporary.newFolder().toPath();seed(dir);
  com.rs.game.item.Item item=Native950ItemStateTest.modified(1277,456.75);
  int[] ids=new int[28],amounts=new int[28],equipment=new int[19];Arrays.fill(ids,-1);Arrays.fill(equipment,-1);ids[9]=1277;amounts[9]=1;
  com.rs.game.item.Item[] items=new com.rs.game.item.Item[28];items[9]=item;
  Map<String,Integer> settings=new LinkedHashMap<>();settings.put("music",125);
  Native950Save next=new Native950Save("bob",3200,3201,2,ids,amounts,new int[]{1511},new int[]{0},equipment,new int[19],true,
   null,new Native950Save.Vitals(750,320,61,true),settings,null,new Native950Save.Identity("Bob",100,200),Native950SkillProgress.EMPTY,
   Native950ItemStates.capture(items,new com.rs.game.item.Item[]{new com.rs.game.item.Item(1511,0)},new com.rs.game.item.Item[19]));
  Native950SaveStore s=new Native950SaveStore(dir,at->{if(at.equals("after-first"))throw new IOException("crash");});
  fails(()->s.savePair(sample("alice",30),next));Native950Save loaded=new Native950SaveStore(dir).load("bob");equal(next,loaded);
  assertEquals(Native950ItemState.capture(item),loaded.itemStates().at(Native950ItemStates.INVENTORY,9));assertEquals(0,loaded.bankAmounts()[0]);
 }
 @Test public void truncatedOrOversizedIntentFailsClosed()throws Exception{
  for(int size:new int[]{0,39,Native950SaveStore.MAX_PAIR_SIZE+1}){
   Path dir=temporary.newFolder().toPath();seed(dir);Files.write(intent(dir),new byte[size]);
   fails(()->new Native950SaveStore(dir).recoverPendingPair());assertArrayEquals(Native950SaveStore.encode(sample("alice",10)),Files.readAllBytes(file(dir,"alice")));
  }
 }
 @Test public void replayOfCompletedIntentCannotUndoSubsequentProfileChanges()throws Exception{
  Path dir=temporary.newFolder().toPath();seed(dir);Native950SaveStore s=new Native950SaveStore(dir,at->{if(at.equals("before-retire"))throw new IOException("crash");});
  fails(()->s.savePair(sample("alice",25),sample("bob",5)));byte[] journal=Files.readAllBytes(intent(dir));
  Native950SaveStore fresh=new Native950SaveStore(dir);fresh.recoverPendingPair();fresh.save(sample("alice",24));Files.write(intent(dir),journal);
  fails(()->fresh.load("bob"));assertArrayEquals(Native950SaveStore.encode(sample("alice",24)),Files.readAllBytes(file(dir,"alice")));assertArrayEquals(Native950SaveStore.encode(sample("bob",5)),Files.readAllBytes(file(dir,"bob")));
 }
 @Test public void directoryJournalAndProfileTargetsAreRefusedWithoutReplacement()throws Exception{
  Path dir=temporary.newFolder().toPath();seed(dir);Files.createDirectory(intent(dir));fails(()->new Native950SaveStore(dir).load("alice"));
  Path dir2=temporary.newFolder().toPath();Files.createDirectory(file(dir2,"bob"));fails(()->new Native950SaveStore(dir2).savePair(sample("alice",25),sample("bob",5)));assertFalse(Files.exists(file(dir2,"alice")));
 }
}
