package com.rs.game.player.client;

import java.nio.file.*;
import java.nio.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.stream.*;
import java.io.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

/** On-disk, checksummed fixtures: recovery must not reset unrelated character data. */
public class Native950SaveRecoveryTest {
    @Rule public TemporaryFolder temporary=new TemporaryFolder();
    private Native950Save sample() {
        int[] ids=new int[28], amounts=new int[28];Arrays.fill(ids,-1);ids[8]=995;amounts[8]=12345;
        Native950Save base=new Native950Save("recover",3217,3258,0,ids,amounts,new int[]{1511,249},new int[]{25,1});
        short[] levels=Native950Save.Skills.fresh().levels(); double[] xp=Native950Save.Skills.fresh().xp();
        levels[0]=40;xp[0]=37224;levels[26]=120;xp[26]=200000000;
        Map<String,Integer> settings=new LinkedHashMap<>();settings.put("bad",7);settings.put("music",125);
        return base.withSections(new Native950Save.Skills(levels,xp),new Native950Save.Vitals(990,450,73,true),settings,
                null,new Native950Save.Identity("Recover",100,200));
    }
    private Path write(Path dir,Native950Save value) throws Exception {
        new Native950SaveStore(dir).save(value);try(Stream<Path> files=Files.list(dir)){return files.findFirst().get();}
    }
    private int payload(byte[] bytes,int wanted) {
        ByteBuffer in=ByteBuffer.wrap(bytes);in.position(16);int name=in.getInt();in.position(in.position()+name+12);
        for(int i=0;i<3;i++){int count=in.getInt();in.position(in.position()+count*8);}in.get();int count=in.getInt();
        for(int i=0;i<count;i++){int tag=in.getInt(),length=in.getInt();if(tag==wanted)return in.position();in.position(in.position()+length);}
        throw new AssertionError("Missing tag "+wanted);
    }
    private void store(Path path,byte[] bytes)throws Exception {
        byte[] sha=MessageDigest.getInstance("SHA-256").digest(Arrays.copyOf(bytes,bytes.length-32));
        System.arraycopy(sha,0,bytes,bytes.length-32,32);Files.write(path,bytes);
    }
    private void unchangedAssets(Native950Save before,Native950Save after) {
        assertArrayEquals(before.inventoryIds(),after.inventoryIds());assertArrayEquals(before.inventoryAmounts(),after.inventoryAmounts());
        assertArrayEquals(before.bankIds(),after.bankIds());assertArrayEquals(before.bankAmounts(),after.bankAmounts());
        assertArrayEquals(before.equipmentIds(),after.equipmentIds());assertEquals(before.x(),after.x());assertEquals(before.y(),after.y());
    }
    @Test public void badSkillExperienceRecoversOnlyThatStatAndPreservesOriginalBeforeSaving() throws Exception {
        Path dir=temporary.newFolder().toPath();Native950Save before=sample();Path path=write(dir,before);
        byte[] bytes=Files.readAllBytes(path);ByteBuffer.wrap(bytes).putDouble(payload(bytes,1)+3,Double.NaN);store(path,bytes);
        Native950SaveStore persistence=new Native950SaveStore(dir);Native950Save after=persistence.load("recover");
        unchangedAssets(before,after);assertEquals(0,after.skills().xp(0),0);assertEquals(1,after.skills().level(0));
        assertEquals(before.skills().xp(26),after.skills().xp(26),0);assertEquals(before.vitals(),after.vitals());
        assertEquals(before.settings(),after.settings());assertEquals(before.identity(),after.identity());
        assertArrayEquals(bytes,Files.readAllBytes(path));persistence.save(after);
        List<Path> backups;try(Stream<Path> files=Files.list(dir)){backups=files.filter(p->p.toString().endsWith(".bak")).collect(Collectors.toList());}
        assertEquals(1,backups.size());assertArrayEquals(bytes,Files.readAllBytes(backups.get(0)));
        persistence.save(after);assertArrayEquals(bytes,Files.readAllBytes(backups.get(0)));assertEquals(0,persistence.load("recover").skills().xp(0),0);
    }
    @Test public void negativeCurrentLevelRecomputesFromUnchangedExperience() throws Exception {
        Path dir=temporary.newFolder().toPath();Native950Save before=sample();Path path=write(dir,before);
        byte[] bytes=Files.readAllBytes(path);ByteBuffer.wrap(bytes).putShort(payload(bytes,1)+1,(short)-1);store(path,bytes);
        Native950Save after=new Native950SaveStore(dir).load("recover");unchangedAssets(before,after);
        assertEquals(before.skills().xp(0),after.skills().xp(0),0);assertEquals(Native950Save.levelForXp(0,37224),after.skills().level(0));
        assertEquals(before.skills().level(26),after.skills().level(26));
    }
    @Test public void invalidRunEnergyDoesNotResetHealthPrayerOrRunning() throws Exception {
        Path dir=temporary.newFolder().toPath();Native950Save before=sample();Path path=write(dir,before);
        byte[] bytes=Files.readAllBytes(path);ByteBuffer.wrap(bytes).putInt(payload(bytes,2)+8,101);store(path,bytes);
        Native950Save after=new Native950SaveStore(dir).load("recover");unchangedAssets(before,after);
        assertEquals(100,after.vitals().runEnergy);assertEquals(990,after.vitals().hitpoints);assertEquals(450,after.vitals().prayerPoints);assertTrue(after.vitals().running);
        assertEquals(before.skills(),after.skills());
    }
    @Test public void invalidSettingKeyDoesNotEraseTheNextSetting() throws Exception {
        Path dir=temporary.newFolder().toPath();Native950Save before=sample();Path path=write(dir,before);
        byte[] bytes=Files.readAllBytes(path);bytes[payload(bytes,3)+5]=' ';store(path,bytes);
        Native950Save after=new Native950SaveStore(dir).load("recover");unchangedAssets(before,after);
        assertEquals(Collections.singletonMap("music",125),after.settings());assertEquals(before.skills(),after.skills());
    }
    @Test public void invalidBoundedSkillPayloadDoesNotPoisonLaterSections() throws Exception {
        Path dir=temporary.newFolder().toPath();Native950Save before=sample();Path path=write(dir,before);
        byte[] bytes=Files.readAllBytes(path);bytes[payload(bytes,1)]=28;store(path,bytes);
        Native950Save after=new Native950SaveStore(dir).load("recover");unchangedAssets(before,after);
        assertEquals(Native950Save.Skills.fresh(),after.skills());assertEquals(before.vitals(),after.vitals());
        assertEquals(before.settings(),after.settings());assertEquals(before.identity(),after.identity());
    }
    @Test public void failedRecoveryBackupCannotOverwriteTheOriginal() throws Exception {
        Path dir=temporary.newFolder().toPath();Native950Save before=sample();Path path=write(dir,before);
        byte[] bytes=Files.readAllBytes(path);ByteBuffer.wrap(bytes).putDouble(payload(bytes,1)+3,Double.NaN);store(path,bytes);
        StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format("%02x",b&255));
        Files.createDirectory(path.resolveSibling(path.getFileName()+".recovered-"+hash+".bak"));
        Native950SaveStore persistence=new Native950SaveStore(dir);Native950Save after=persistence.load("recover");
        try{persistence.save(after);fail("Unsafe overwrite without a recoverable original");}catch(IOException expected){}
        assertArrayEquals(bytes,Files.readAllBytes(path));
    }
}
