package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

/** Real atomic character files, including typed inventory state and the economic feature envelope. */
public class Native950HousingSaveTest {
    @Rule public final TemporaryFolder temp=new TemporaryFolder();
    private static Native950HousingState fullHouse(){
        Native950HousingState s=Native950HousingState.EMPTY.withOwned(true).withTutorial(11).withStyle(3,2).withAccess(1);
        // Codec capacity fixture: 750 distinct bounded IDs exceed the current608-item placement catalogue.
        for(int n=0;n<750;n++)s=s.withStored(61000+n,n==749?Integer.MAX_VALUE:n+1);
        for(int n=0;n<25;n++)s=s.putRoom(new Native950HousingState.Room(s.nextId(),1,(n%5)*8,(n/5)*8,0,n%4,n%2,false,new int[]{0,1,2,0}));
        for(int n=0;n<500;n++)s=s.putFurniture(new Native950HousingState.Furniture(s.nextId(),61929,n%40,n/40,0,n%4));
        for(int n=0;n<128;n++){String key=String.format(Locale.ROOT,"service_%03d",n);StringBuilder padded=new StringBuilder(key);while(padded.length()<64)padded.append('x');s=s.withCounter(padded.toString(),Long.MAX_VALUE-n);}
        return s;
    }
    private static Native950FeatureState features(){
        Native950FeatureState f=Native950FeatureState.EMPTY.with(1,new byte[]{1,17}).with(3,new byte[]{1}).with(Native950HousingState.TAG,fullHouse().encode());
        f=f.with(2,Native950DeathLedger.encode(new Native950DeathLedger.State(true,Arrays.asList(new Native950DeathLedger.Row(1511,73,1500),new Native950DeathLedger.Row(58486,1,100000000)))));
        List<Native950NotesUi.Note> notes=new ArrayList<>();for(int n=0;n<30;n++)notes.add(new Native950NotesUi.Note(String.format(Locale.ROOT,"%050d",n),n%4));f=f.with(25,Native950NotesUi.encode(notes));
        // Existing/future independently owned features must remain byte-identical beside the large housing field.
        for(int tag=50001;tag<=50004;tag++){byte[] bytes=new byte[Native950FeatureState.MAX_FIELD_BYTES];new Random(tag).nextBytes(bytes);f=f.with(tag,bytes);}
        return f;
    }
    private static Native950Save save(){
        int[] ids=new int[28],amounts=new int[28],bank=new int[600],bankAmounts=new int[600],equipment=new int[19],equipmentAmounts=new int[19];Arrays.fill(ids,-1);Arrays.fill(equipment,-1);ids[0]=995;amounts[0]=Integer.MAX_VALUE;ids[27]=1277;amounts[27]=1;equipment[0]=1155;equipmentAmounts[0]=1;for(int n=0;n<600;n++){bank[n]=1000+n;bankAmounts[n]=n==1?0:n+1;}
        Item charged=new Item(1277,1);charged.setChargesData(new ChargesData(1277,1277,-1,1000,777));charged.generateUUID();Item[] inv=new Item[28];inv[27]=charged;Native950ItemStates states=Native950ItemStates.capture(inv,new Item[600],new Item[19]);
        int[] invention=new int[128],arch=new int[64];invention[11]=4242;arch[3]=150;boolean[] boons=new boolean[Native950Divination.BOON_SLOTS];boons[0]=boons[7]=true;
        Native950SkillProgress.V5 v=Native950SkillProgress.V5.create().moneyPouch(123456789).quests(new int[]{370,100,1}).musicTracks(new int[]{62,400}).features(features());
        Native950SkillProgress progress=new Native950SkillProgress(invention,arch,Collections.emptyList(),1234,56,false,new int[]{4,9},5,boons,new int[]{12047,200},new int[]{946,1267},v);
        short[] levels=Native950Save.Skills.fresh().levels();double[] xp=Native950Save.Skills.fresh().xp();levels[6]=99;xp[6]=13034431;levels[22]=120;xp[22]=104273167;
        return new Native950Save("house-save",3217,3258,0,ids,amounts,bank,bankAmounts,equipment,equipmentAmounts,true,new Native950Save.Skills(levels,xp),new Native950Save.Vitals(970,810,75,true),Collections.singletonMap("ui.layout",2),null,new Native950Save.Identity("House Save",1700000000000L,1800000000000L),progress,states);
    }
    private Path profile(Path dir)throws IOException{try(Stream<Path> files=Files.list(dir)){return files.filter(p->p.getFileName().toString().endsWith(".950")).findFirst().get();}}
    private static byte[] extension(Native950FeatureState f)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();f.encode(new DataOutputStream(out));return out.toByteArray();}
    private static int envelope(byte[] bytes){for(int n=0;n<=bytes.length-4;n++)if(ByteBuffer.wrap(bytes,n,4).getInt()==0x4e393546)return n;throw new AssertionError("Missing real feature envelope");}
    private static int field(byte[] bytes,int tag){int at=envelope(bytes),count=ByteBuffer.wrap(bytes).getShort(at+6)&65535;at+=8;for(int n=0;n<count;n++){int key=ByteBuffer.wrap(bytes).getShort(at)&65535,len=ByteBuffer.wrap(bytes).getInt(at+2);if(key==tag)return at;at+=6+len;}throw new AssertionError("Missing feature "+tag);}
    private static void checksum(byte[] bytes)throws Exception{byte[] digest=MessageDigest.getInstance("SHA-256").digest(Arrays.copyOf(bytes,bytes.length-32));System.arraycopy(digest,0,bytes,bytes.length-32,32);}
    @Test public void maximumHouseAndExistingCharacterFeaturesSurviveTwoAtomicWrites()throws Exception{
        Native950Save wanted=save();byte[] house=wanted.skillProgress().features().get(33);assertTrue("128maximum-length keys exercise the enlarged house field",house.length>Native950FeatureState.MAX_FIELD_BYTES);assertTrue(house.length<=32768);assertTrue(extension(wanted.skillProgress().features()).length>85000);assertTrue(wanted.skillProgress().encode().length<Native950SkillProgress.MAX_BYTES);
        Path dir=temp.newFolder().toPath();Native950SaveStore store=new Native950SaveStore(dir);store.save(wanted);Path file=profile(dir);byte[] original=Files.readAllBytes(file);assertTrue(original.length<Native950SaveStore.MAX_FILE_SIZE);System.out.println("Housing capacity proof: house="+house.length+", features="+extension(wanted.skillProgress().features()).length+", progress="+wanted.skillProgress().encode().length+", wholeProfile="+original.length+" bytes");
        Native950Save loaded=new Native950SaveStore(dir).load(wanted.username());assertTrue(wanted.changedSections(loaded).toString(),wanted.changedSections(loaded).isEmpty());assertArrayEquals(house,loaded.skillProgress().features().get(33));assertArrayEquals(wanted.itemStates().encode(),loaded.itemStates().encode());assertArrayEquals(extension(wanted.skillProgress().features()),extension(loaded.skillProgress().features()));
        Native950HousingState restored=Native950HousingState.decode(loaded.skillProgress().features().get(33));assertEquals(750,restored.storage().size());assertEquals(25,restored.rooms().size());assertEquals(500,restored.furniture().size());assertEquals(128,restored.counters().size());assertEquals(Integer.MAX_VALUE,restored.stored(61749));assertEquals(123456789,loaded.skillProgress().moneyPouch());assertEquals(4242,loaded.skillProgress().invention()[11]);assertEquals(30,Native950NotesUi.decode(loaded.skillProgress().features().get(25)).size());assertEquals(2,Native950DeathLedger.decode(loaded.skillProgress().features().get(2)).rows.size());
        store.save(loaded);assertArrayEquals("Canonical round-trip must not rewrite or lose any bytes",original,Files.readAllBytes(file));
    }
    private void rejectsWithoutOverwrite(Consumer<byte[]> damage)throws Exception{
        Path dir=temp.newFolder().toPath();Native950SaveStore store=new Native950SaveStore(dir);Native950Save valid=save();store.save(valid);Path file=profile(dir);byte[] corrupt=Files.readAllBytes(file);damage.accept(corrupt);checksum(corrupt);Files.write(file,corrupt);
        try{store.load(valid.username());fail("Corrupt housing custody was silently loaded");}catch(IOException expected){}
        assertArrayEquals("Failed load never changes the original file",corrupt,Files.readAllBytes(file));
        try{store.save(valid);fail("A valid in-memory profile overwrote corrupt economic custody");}catch(IOException expected){}
        assertArrayEquals("Protective load blocks replacement; bytes remain recoverable",corrupt,Files.readAllBytes(file));
    }
    @Test public void corruptHouseVersionRefusesWholeLoadAndProtectiveOverwrite()throws Exception{rejectsWithoutOverwrite(b->b[field(b,33)+6]=99);}
    @Test public void corruptHouseCoordinatesRefuseWholeLoadAndProtectiveOverwrite()throws Exception{rejectsWithoutOverwrite(b->{int payload=field(b,33)+6;int firstRoom=payload+20+2+750*8+1;b[firstRoom+6]=48;});}
    @Test public void truncatedHousePayloadRefusesWholeLoadAndProtectiveOverwrite()throws Exception{rejectsWithoutOverwrite(b->{int row=field(b,33);ByteBuffer.wrap(b).putInt(row+2,ByteBuffer.wrap(b).getInt(row+2)-1);});}
    @Test public void impossibleHouseLengthRefusesWholeLoadAndProtectiveOverwrite()throws Exception{rejectsWithoutOverwrite(b->ByteBuffer.wrap(b).putInt(field(b,33)+2,32769));}
    @Test public void badEarlierFieldLengthCannotHideHousingAndEraseIt()throws Exception{rejectsWithoutOverwrite(b->ByteBuffer.wrap(b).putInt(field(b,1)+2,Integer.MAX_VALUE));}
    @Test public void damagedFeatureEnvelopeCannotDefaultHousingAway()throws Exception{rejectsWithoutOverwrite(b->b[envelope(b)]=0);}
    @Test public void duplicateHousingTagRefusesInsteadOfDroppingEitherClaim()throws Exception{rejectsWithoutOverwrite(b->ByteBuffer.wrap(b).putShort(field(b,50001),(short)33));}
    @Test public void incompleteDeclaredFeatureListRefusesWholeLoadAndOverwrite()throws Exception{rejectsWithoutOverwrite(b->{int start=envelope(b);ByteBuffer.wrap(b).putShort(start+6,(short)((ByteBuffer.wrap(b).getShort(start+6)&65535)+1));});}
    @Test public void featureEnvelopeFutureVersionCannotBeMistakenForEmpty()throws Exception{rejectsWithoutOverwrite(b->ByteBuffer.wrap(b).putShort(envelope(b)+4,(short)99));}
}
