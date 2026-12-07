package modern947;
import com.rs.game.player.client.*;import com.rs.game.player.Player;import com.rs.game.WorldTile;import io.netty.channel.embedded.EmbeddedChannel;import java.io.*;import java.nio.*;import java.nio.file.*;import java.security.*;import java.util.*;
import org.junit.*;import org.junit.rules.TemporaryFolder;import static org.junit.Assert.*;
public class Native950SkillProgressTest {
 /** Bytes the version-5 Firemaking block appends after the toolbelt: long expiry + two shorts. */
 private static final int VERSION_5_TAIL=12;
 @Rule public TemporaryFolder temp=new TemporaryFolder();
 /** Offset of the version-3 research byte in an EMPTY encoding: version(4)+invention(512)+archaeology(256)
  * +excavation(8)+tokens(4)+completions(4)+interrupted(1)+plotCount(4). Counting from the END instead breaks
  * every time a later version appends a block, which is exactly what version5 does. */
 private static final int V3_TAIL=4+128*4+64*4+2*4+4+4+1+4;
 Native950Save sample(){int[] ids=new int[28];Arrays.fill(ids,-1);return new Native950Save("skills",3217,3258,0,ids,new int[28],new int[0],new int[0]);}
 @Test public void allNewProgressSurvivesAtomicSaveAndIsDefensivelyCopied()throws Exception{
  int[] invention=new int[128],arch=new int[64];invention[11]=42;arch[3]=150;
  Native950SkillProgress progress=new Native950SkillProgress(invention,arch,Collections.emptyList(),123,8,true);
  invention[11]=0;arch[3]=0;Native950Save save=sample().withSkillProgress(progress);Native950SaveStore store=new Native950SaveStore(temp.newFolder().toPath());store.save(save);
  Native950Save restored=store.load("skills");assertEquals(42,restored.skillProgress().invention()[11]);assertEquals(150,restored.skillProgress().archaeology()[3]);
  assertEquals(123,restored.skillProgress().dungeonTokens);assertEquals(8,restored.skillProgress().dungeonCompletions);assertTrue(restored.skillProgress().interruptedDungeon);
  assertEquals(EnumSet.of(Native950Save.Section.SKILL_PROGRESS),save.changedSections(sample()));assertTrue(save.changedSections(restored).isEmpty());
 }
 @Test public void realSchemaThreeLoadsAndUpgradesWithoutLosingItemsOrXp()throws Exception{
  Path dir=temp.newFolder().toPath();Native950SaveStore store=new Native950SaveStore(dir);Native950Save save=sample();store.save(save);
  Path file=Files.list(dir).findFirst().get();byte[] bytes=Files.readAllBytes(file);ByteBuffer b=ByteBuffer.wrap(bytes);
  int cursor=20+6+12;for(int container=0;container<3;container++){int count=b.getInt(cursor);cursor+=4+count*8;}cursor++;int sectionCount=cursor;cursor+=4;
  for(int i=0;i<5;i++){int len=b.getInt(cursor+4);cursor+=8+len;}
  byte[] body=Arrays.copyOf(bytes,cursor);ByteBuffer legacy=ByteBuffer.wrap(body);legacy.putInt(8,3);legacy.putInt(sectionCount,5);
  ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(body);out.write(MessageDigest.getInstance("SHA-256").digest(body));Files.write(file,out.toByteArray());
  Native950Save restored=store.load("skills");assertEquals(Native950SkillProgress.EMPTY,restored.skillProgress());assertArrayEquals(save.inventoryIds(),restored.inventoryIds());
  store.save(restored);assertEquals(5,ByteBuffer.wrap(Files.readAllBytes(file)).getInt(8));
 }
 @Test public void actualExcavationCountersSurviveCharacterSaveAndRestore()throws Exception{
  EmbeddedChannel firstChannel=new EmbeddedChannel(),secondChannel=new EmbeddedChannel();
  try{
   Player first=Player.createNative950("skills",new WorldTile(3217,3258,0),firstChannel),second=Player.createNative950("skills",new WorldTile(3217,3258,0),secondChannel);
   first.getTemporaryAttributtes().put("native950.archaeology.progress.CENTURION",7);
   first.getTemporaryAttributtes().put("native950.archaeology.progress.VENATOR",31);
   Native950SkillProgress progress=Native950SkillProgress.capture(first);int[] snapshot=progress.excavation();snapshot[0]=0;
   Native950SaveStore store=new Native950SaveStore(temp.newFolder().toPath());store.save(sample().withSkillProgress(progress));
   Native950SkillProgress restored=store.load("skills").skillProgress();restored.restore(second);
   assertArrayEquals(new int[]{7,31},restored.excavation());assertArrayEquals(new int[]{7,31},Native950Archaeology.excavationProgress(second));
   assertEquals(7,second.getTemporaryAttributtes().get("native950.archaeology.progress.CENTURION"));
   assertEquals(31,second.getTemporaryAttributtes().get("native950.archaeology.progress.VENATOR"));
   int[] detached=Native950Archaeology.excavationProgress(second);detached[1]=0;assertArrayEquals(new int[]{7,31},Native950Archaeology.excavationProgress(second));
   assertEquals(progress,Native950SkillProgress.capture(second));
  }finally{firstChannel.finishAndReleaseAll();secondChannel.finishAndReleaseAll();}
 }
 @Test public void excavationBoundaryAndInvalidRestoreAreAtomic(){
  EmbeddedChannel channel=new EmbeddedChannel();try{
   Player p=Player.createNative950("skills",new WorldTile(3217,3258,0),channel);int[] counters={10,32};Native950Archaeology.restoreExcavationProgress(p,counters);counters[0]=0;
   assertArrayEquals(new int[]{10,32},Native950Archaeology.excavationProgress(p));
   for(int[] bad:new int[][]{{11,32},{1,33},{-1,0},{1}}){try{Native950Archaeology.restoreExcavationProgress(p,bad);fail("Invalid excavation accepted");}catch(IllegalArgumentException expected){}}
   assertArrayEquals(new int[]{10,32},Native950Archaeology.excavationProgress(p));
  }finally{channel.finishAndReleaseAll();}
 }
 @Test public void nestedVersionOneDefaultsOnlyExcavationCounters()throws Exception{
  int[] inv=new int[128],arch=new int[64];inv[1]=12;arch[2]=34;Native950SkillProgress expected=new Native950SkillProgress(inv,arch,Collections.emptyList(),45,6,false);
  byte[] old=legacyEncoding(1,expected);
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(old));Native950SkillProgress restored=Native950SkillProgress.decode(in);assertEquals(0,in.available());assertEquals(expected,restored);assertArrayEquals(new int[2],restored.excavation());
 }
 @Test public void thirdPassProgressRoundTripsAndDefaultsOlderVersionTwo()throws Exception{
  boolean[] boons=new boolean[12];boons[0]=boons[7]=true;int[] familiar={12047,200};
  Native950SkillProgress progress=new Native950SkillProgress(new int[128],new int[64],Collections.emptyList(),13,2,false,new int[]{4,9},5,boons,familiar);
  boons[7]=false;familiar[1]=1;assertTrue(progress.boons()[7]);assertArrayEquals(new int[]{12047,200},progress.familiar());
  Native950SaveStore store=new Native950SaveStore(temp.newFolder().toPath());store.save(sample().withSkillProgress(progress));
  Native950SkillProgress actual=store.load("skills").skillProgress();assertEquals(progress,actual);assertEquals(5,actual.inventionResearch);
  byte[] old=legacyEncoding(2,progress);
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(old));Native950SkillProgress migrated=Native950SkillProgress.decode(in);
  assertEquals(0,in.available());assertEquals(0,migrated.inventionResearch);assertArrayEquals(new boolean[Native950Divination.BOON_SLOTS],migrated.boons());assertArrayEquals(new int[2],migrated.familiar());
  assertEquals(13,migrated.dungeonTokens);assertArrayEquals(new int[]{4,9},migrated.excavation());
 }
 /** Offsets from the START of an EMPTY (no plots) encoding, so appended version-5 blocks cannot move them:
  * version 4 + invention 512 + archaeology 256 + excavation 8 + tokens 4 + completions 4 + interrupted 1 + plot count 4. */
 private static final int RESEARCH=4+512+256+8+4+4+1+4,TOOLBELT_LENGTH=RESEARCH+1+2+8;
 @Test public void rejectsUnknownBoonBitsAndResearchWithoutDroppingOldFields()throws Exception{
  byte[] bytes=Native950SkillProgress.EMPTY.encode();int tail=RESEARCH;bytes[tail+1]=(byte)0x80;
  try{Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));fail("Unknown boon accepted");}catch(IOException expected){}
  bytes=Native950SkillProgress.EMPTY.encode();bytes[tail]=10;
  try{Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));fail("Unknown research accepted");}catch(IllegalArgumentException expected){}
 }
 /** Offset of the saved invention-research byte: the one byte two otherwise equal profiles differ in. */
 private static int researchOffset(){
  byte[] base=Native950SkillProgress.EMPTY.encode();
  byte[] other=new Native950SkillProgress(new int[128],new int[64],Collections.emptyList(),0,0,false,
    new int[2],7,new boolean[12],new int[2]).encode();
  assertEquals("Changing the research tier must not change the encoded length",base.length,other.length);
  for(int at=0;at<base.length;at++)if(base[at]!=other[at])return at;
  throw new AssertionError("The saved invention research field is no longer encoded");
 }
 @Test public void toolbeltSurvivesSaveAndLegacyVersionThreeDefaultsOnlyTheBelt()throws Exception{
  int[] tools={946,1267};boolean[] boons=new boolean[12];boons[7]=true;
  Native950SkillProgress progress=new Native950SkillProgress(new int[128],new int[64],Collections.emptyList(),13,2,false,new int[]{4,9},5,boons,new int[]{12047,200},tools);
  tools[0]=1;assertArrayEquals(new int[]{946,1267},progress.toolbelt());
  int[] detached=progress.toolbelt();detached[0]=1;assertArrayEquals(new int[]{946,1267},progress.toolbelt());
  Native950SaveStore store=new Native950SaveStore(temp.newFolder().toPath());store.save(sample().withSkillProgress(progress));
  assertEquals(progress,store.load("skills").skillProgress());
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(legacyEncoding(3,progress)));
  Native950SkillProgress migrated=Native950SkillProgress.decode(in);
  assertEquals(0,in.available());assertArrayEquals(new int[0],migrated.toolbelt());
  assertEquals(5,migrated.inventionResearch);assertTrue(migrated.boons()[7]);assertArrayEquals(new int[]{12047,200},migrated.familiar());
  assertArrayEquals(new int[]{4,9},migrated.excavation());assertEquals(13,migrated.dungeonTokens);
 }
 @Test public void malformedToolbeltCannotOverwriteAValidProfile()throws Exception{
  Native950SaveStore store=new Native950SaveStore(temp.newFolder().toPath());Native950Save save=sample();store.save(save);
  for(int[] tools:new int[][]{{-1},{946,946},{1267,946},new int[257]}){
   try{new Native950SkillProgress(new int[128],new int[64],Collections.emptyList(),0,0,false,new int[2],0,new boolean[12],new int[2],tools);fail("Invalid toolbelt accepted");}catch(IllegalArgumentException expected){}
  }
  assertEquals(save.skillProgress(),store.load("skills").skillProgress());
  byte[] bytes=Native950SkillProgress.EMPTY.encode();bytes[TOOLBELT_LENGTH]=1;bytes[TOOLBELT_LENGTH+1]=1;
  try{Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));fail("Oversized toolbelt accepted");}catch(IOException expected){}
  // Merge round 2 policy: a bad version-5 field never fails the profile. A Farming extension whose
  // count does not match the saved patch list is dropped whole - the patches then resume growth from
  // plantedAt exactly as a version 1-4 save does - and every other field survives.
  bytes=Native950SkillProgress.EMPTY.encode();ByteBuffer.wrap(bytes).putInt(V5_FARMING,7);
  Native950SkillProgress salvaged=Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
  assertTrue("A mismatched Farming extension must not invent patches",salvaged.plots().isEmpty());
  assertEquals("The rest of the profile must survive a bad Farming extension",
    Native950CombatSettings.DEFAULT,salvaged.combatSettings);
 }
 // ---- consolidated version-5 layout (fourth skill pass) ----------------------------------------
 /** Start of the version-5 section in an EMPTY encoding: the version-4 toolbelt is empty, so it is
  * the toolbelt length short plus its zero items. Every offset below is forward-computed for the
  * same reason RESEARCH is: appended blocks must never move a field that precedes them. */
 private static final int V5=TOOLBELT_LENGTH+2;
 private static final int V5_FLETCHING=V5,V5_MELEE=V5+1,V5_PRAYER=V5+2,
   V5_RUNECRAFTING=V5_PRAYER+12,
   V5_DUNGEONEERING=V5_RUNECRAFTING+Native950SkillProgress.RUNECRAFTING_BLOCK_BYTES,
   V5_MINING=V5_DUNGEONEERING+2,V5_SUMMONING=V5_MINING+2,V5_WOODCUTTING=V5_SUMMONING+2,
   V5_ROUND2=V5_WOODCUTTING+2,
   /* merge round 2, appended AFTER V4 Woodcutting in the order declared on Native950SkillProgress.V5,
      alphabetical by owning skill. */
   V5_AGILITY=V5_ROUND2,
   V5_ARCHAEOLOGY=V5_AGILITY+4+18,
   V5_CONSTRUCTION=V5_ARCHAEOLOGY+2+1+2,
   V5_DIVINATION=V5_CONSTRUCTION+2,
   V5_FARMING=V5_DIVINATION+1,
   V5_FIREMAKING=V5_FARMING+4,
   V5_FISHING=V5_FIREMAKING+12,
   V5_INVENTION=V5_FISHING+1,
   V5_MAGIC=V5_INVENTION+2+20+1,
   V5_NECROMANCY=V5_MAGIC+4,
   /* Necromancy: 4+4+1+4+4 fixed bytes, then one byte per glyph/light slot and durability. */
   V5_SLAYER=V5_NECROMANCY+17+(Native950SkillProgress.NECROMANCY_SLOT_BYTES),
   /* feature/money-pouch appended one s32 after Slayer, then quest/cooks-assistant appended
      the quest rows after that; the money pouch is the earlier of the two on the wire. */
   V5_MONEY_POUCH=V5_SLAYER+5,
   /* Quests (Cook's Assistant): u8 row count, then rows x {u16 key, s32 stage, u8 flags}. */
   V5_QUESTS=V5_MONEY_POUCH+4,
   V5_MUSIC=V5_QUESTS+1,
   V5_EMPTY_LENGTH=V5_MUSIC+2;
 /** V5_FLETCHING..V5_DUNGEONEERING hold in ANY encoding because the fixed-width blocks come first;
  * V5_MINING and later are EMPTY-relative, so a populated fixture must add each earlier block's payload. */
 private static int miningOffsetOf(Native950SkillProgress progress){return V5_DUNGEONEERING+2+progress.dungeon().length*4;}
 private static int[] samplePrayer(){
  long expiry=System.currentTimeMillis()+600000L;
  return new int[]{3,1234,(int)(expiry>>>32),(int)expiry,4};
 }
 private static int[] sampleDungeon(){
  return new int[]{5,15,0,2,1,0,0,5,Native950DungeoneeringRewards.COMPLEXITY_HIGH,Native950DungeoneeringRewards.SMALL};
 }
 private static int[] sampleWoodBoxes(){
  Native950WoodcuttingTables.Box box=Native950WoodcuttingTables.boxes().get(0);
  assertTrue("The first wood box must accept its own named log",Native950WoodcuttingItems.storable(box,box.namedLog));
  return new int[]{box.itemId,1,box.namedLog,5};
 }
 private static int[] sampleOreBox(){
  return new int[]{Native950MiningData.boxItems().get(0).itemId,7};
 }
 private static int[] samplePouches(){
  int[] pouches=Native950RunecraftingPouches.defaults();
  int large=Native950RunecraftingPouches.Pouch.LARGE.ordinal()*Native950RunecraftingPouches.FIELDS;
  pouches[large]=7936;pouches[large+1]=9;pouches[large+2]=7;pouches[large+3]=1436;
  return pouches;
 }
 /** Every merged branch's version-5 field, all non-default at once, in one progress object. */
 private static Native950SkillProgress everyVersionFiveField(){
  return new Native950SkillProgress(new int[128],new int[64],Collections.<Native950Farming.Plot>emptyList(),0,0,false,
    new int[2],0,new boolean[12],new int[2],new int[0],
    Native950FletchingGates.BROAD_AMMUNITION,
    Native950CombatSettings.ATTACK_XP|Native950CombatSettings.STRENGTH_XP,
    samplePrayer(),
    samplePouches(),new int[]{97,63},4,Native950RunecraftingHood.ALL_UNLOCKS,
    sampleDungeon(),sampleOreBox(),new int[]{12,1000,5},sampleWoodBoxes());
 }
 @Test public void everyMergedBranchVersionFiveFieldRoundTrips()throws Exception{
  Native950SkillProgress progress=everyVersionFiveField();
  byte[] encoded=progress.encode();
  assertEquals("Schema version",5,ByteBuffer.wrap(encoded).getInt());
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(encoded));
  Native950SkillProgress decoded=Native950SkillProgress.decode(in);
  assertEquals("decode() must consume exactly what encode() wrote",0,in.available());
  assertEquals(Native950FletchingGates.BROAD_AMMUNITION,decoded.fletchingUnlocks);
  /* Merge round 2: Ranged widened the settings byte, and validate() never lets a per-style selection become empty, so the saved melee-only pair comes back with the Ranged defaults added. */assertEquals(Native950CombatSettings.validate(Native950CombatSettings.ATTACK_XP|Native950CombatSettings.STRENGTH_XP),decoded.combatSettings);
  assertEquals(3,decoded.prayer()[0]);assertEquals(1234,decoded.prayer()[1]);assertEquals(4,decoded.prayer()[4]);
  assertArrayEquals(samplePouches(),decoded.runecraftingPouches());
  assertArrayEquals(new int[]{97,63},decoded.runecraftingSoul());
  assertEquals(4,decoded.bindingNecklaceCharges);
  assertEquals(Native950RunecraftingHood.ALL_UNLOCKS,decoded.wickedHoodUnlocks);
  assertArrayEquals(sampleDungeon(),decoded.dungeon());
  assertArrayEquals(sampleOreBox(),decoded.oreBox());
  assertArrayEquals(new int[]{12,1000,5},decoded.familiarStorage());
  assertArrayEquals(sampleWoodBoxes(),decoded.woodBoxes());
  assertEquals(progress,decoded);
  // ...and the same through the real atomic save store, not only through encode/decode.
  Native950SaveStore store=new Native950SaveStore(temp.newFolder().toPath());
  store.save(sample().withSkillProgress(progress));
  assertEquals(progress,store.load("skills").skillProgress());
 }
 /** The documented field order is a contract: assert the fixed-width blocks sit where SCHEMA-V5.md says. */
 @Test public void versionFiveBlocksSitAtTheDocumentedOffsets()throws Exception{
  byte[] empty=Native950SkillProgress.EMPTY.encode();
  assertEquals("EMPTY version-5 size",V5_EMPTY_LENGTH,empty.length);
  assertEquals("F1 Fletching",0,empty[V5_FLETCHING]);
  assertEquals("F2 melee",Native950CombatSettings.DEFAULT,empty[V5_MELEE]);
  assertEquals("F3 Prayer flags",0,empty[V5_PRAYER]);
  assertEquals("F4 Runecrafting magic",Native950SkillProgress.RUNECRAFTING_MAGIC,
    ByteBuffer.wrap(empty).getInt(V5_RUNECRAFTING));
  assertEquals("V1 Dungeoneering length",0,ByteBuffer.wrap(empty).getShort(V5_DUNGEONEERING));
  assertEquals("V2 Mining pair count",0,ByteBuffer.wrap(empty).getShort(V5_MINING));
  assertEquals("V3 Summoning points",0,empty[V5_SUMMONING]);
  assertEquals("V4 Woodcutting length",0,ByteBuffer.wrap(empty).getShort(V5_WOODCUTTING));
  assertEquals("Agility block length",18,ByteBuffer.wrap(empty).getInt(V5_AGILITY));
  assertEquals("Archaeology hotspot count",0,ByteBuffer.wrap(empty).getShort(V5_ARCHAEOLOGY));
  assertEquals("Construction plan count",0,ByteBuffer.wrap(empty).getShort(V5_CONSTRUCTION));
  assertEquals("Divination Elder boon",0,empty[V5_DIVINATION]);
  assertEquals("Farming plot count",0,ByteBuffer.wrap(empty).getInt(V5_FARMING));
  assertEquals("Firemaking bonfire expiry",0L,ByteBuffer.wrap(empty).getLong(V5_FIREMAKING));
  assertEquals("Fishing flags",0,empty[V5_FISHING]);
  assertEquals("Invention blueprint byte count",20,ByteBuffer.wrap(empty).getShort(V5_INVENTION));
  assertEquals("Magic autocast spell",Native950MagicProgress.NONE,ByteBuffer.wrap(empty).getInt(V5_MAGIC));
  assertEquals("Necromancy souls",0,ByteBuffer.wrap(empty).getInt(V5_NECROMANCY));
  assertEquals("Slayer blocked count",0,empty[V5_SLAYER]);
  assertEquals("Slayer preferred count",0,empty[V5_SLAYER+1]);
  assertEquals("Money pouch total",0,ByteBuffer.wrap(empty).getInt(V5_MONEY_POUCH));
  assertEquals("Quest row count",0,empty[V5_QUESTS]);
  byte[] full=everyVersionFiveField().encode();
  assertEquals("F1 Fletching",Native950FletchingGates.BROAD_AMMUNITION,full[V5_FLETCHING]);
  assertEquals("F4 Runecrafting magic keeps its place",Native950SkillProgress.RUNECRAFTING_MAGIC,
    ByteBuffer.wrap(full).getInt(V5_RUNECRAFTING));
 }
 @Test public void versionFourSavesStillDecodeWithEveryVersionFiveFieldDefaulted()throws Exception{
  int[] tools={946,1267};
  Native950SkillProgress progress=new Native950SkillProgress(new int[128],new int[64],Collections.emptyList(),13,2,false,new int[]{4,9},5,new boolean[12],new int[]{12047,200},tools);
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(legacyEncoding(4,progress)));
  Native950SkillProgress migrated=Native950SkillProgress.decode(in);
  assertEquals(0,in.available());
  assertArrayEquals(new int[]{946,1267},migrated.toolbelt());
  assertEquals(13,migrated.dungeonTokens);assertArrayEquals(new int[]{4,9},migrated.excavation());
  assertEquals(0,migrated.fletchingUnlocks);
  assertEquals(Native950CombatSettings.DEFAULT,migrated.combatSettings);
  assertArrayEquals(new int[5],migrated.prayer());
  assertArrayEquals(Native950RunecraftingPouches.defaults(),migrated.runecraftingPouches());
  assertArrayEquals(new int[2],migrated.runecraftingSoul());
  assertEquals(Native950RunecraftingCombination.NECKLACE_CHARGES,migrated.bindingNecklaceCharges);
  assertEquals(Native950RunecraftingHood.DEFAULT_UNLOCKS,migrated.wickedHoodUnlocks);
  assertArrayEquals(new int[0],migrated.dungeon());assertArrayEquals(new int[0],migrated.oreBox());
  assertArrayEquals(new int[]{0},migrated.familiarStorage());assertArrayEquals(new int[0],migrated.woodBoxes());
 }
 /**
  * The merge policy: Native950SaveStore.decode has no per-section fallback, so a version-5 field that
  * threw would make the whole character unloadable. Each field must fall back on its own.
  */
 @Test public void oneBadVersionFiveFieldNeverCostsTheRestOfTheProfile()throws Exception{
  Native950SkillProgress progress=everyVersionFiveField();
  // Prayer: an impossible ecto-token count zeroes the Prayer block and nothing else.
  byte[] bytes=progress.encode();
  bytes[V5_PRAYER+1]=(byte)0xff;bytes[V5_PRAYER+2]=(byte)0xff;
  Native950SkillProgress decoded=Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
  assertArrayEquals("Out-of-range Prayer state defaults",new int[5],decoded.prayer());
  assertEquals(Native950FletchingGates.BROAD_AMMUNITION,decoded.fletchingUnlocks);
  assertArrayEquals(samplePouches(),decoded.runecraftingPouches());
  assertArrayEquals(sampleOreBox(),decoded.oreBox());
  assertArrayEquals(sampleWoodBoxes(),decoded.woodBoxes());
  // Mining: an ore-box row count past the cap drops only the ore box.
  bytes=progress.encode();
  int mining=miningOffsetOf(progress);
  bytes[mining]=0;bytes[mining+1]=(byte)(Native950OreBox.MAX_ROWS+1);
  decoded=Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
  assertArrayEquals("Oversized ore box defaults",new int[0],decoded.oreBox());
  assertEquals(Native950FletchingGates.BROAD_AMMUNITION,decoded.fletchingUnlocks);
  assertArrayEquals(sampleDungeon(),decoded.dungeon());
  // Runecrafting: a broken magic abandons the rest of the version-5 tail but keeps what came before,
  // and still leaves a loadable profile.
  bytes=progress.encode();
  bytes[V5_RUNECRAFTING]=0x00;
  decoded=Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
  assertEquals(Native950FletchingGates.BROAD_AMMUNITION,decoded.fletchingUnlocks);
  /* Merge round 2: Ranged widened the settings byte, and validate() never lets a per-style selection become empty, so the saved melee-only pair comes back with the Ranged defaults added. */assertEquals(Native950CombatSettings.validate(Native950CombatSettings.ATTACK_XP|Native950CombatSettings.STRENGTH_XP),decoded.combatSettings);
  assertEquals(1234,decoded.prayer()[1]);
  assertArrayEquals(Native950RunecraftingPouches.defaults(),decoded.runecraftingPouches());
  assertArrayEquals(new int[0],decoded.woodBoxes());
  // A truncated version-5 tail keeps every field that was readable instead of failing the profile.
  bytes=progress.encode();
  byte[] cut=Arrays.copyOf(bytes,V5_PRAYER+4);
  decoded=Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(cut)));
  assertEquals(Native950FletchingGates.BROAD_AMMUNITION,decoded.fletchingUnlocks);
  /* Merge round 2: Ranged widened the settings byte, and validate() never lets a per-style selection become empty, so the saved melee-only pair comes back with the Ranged defaults added. */assertEquals(Native950CombatSettings.validate(Native950CombatSettings.ATTACK_XP|Native950CombatSettings.STRENGTH_XP),decoded.combatSettings);
 }
 /**
  * Prayer refinement: the powder expiry is the only version-5 field bounded by the wall clock, so a
  * backwards clock step must cost the timer alone, not the banked ecto-tokens, the cremation unlock
  * or the Wilderness tier.
  */
 @Test public void aBackwardsClockStepClearsThePowderTimerAndKeepsTheRestOfThePrayerBlock()throws Exception{
  byte[] bytes=everyVersionFiveField().encode();
  ByteBuffer.wrap(bytes).putLong(V5_PRAYER+3,System.currentTimeMillis()+86400000L);
  Native950SkillProgress decoded=Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
  int[] prayer=decoded.prayer();
  assertEquals("grinder/cremation flags survive",3,prayer[0]);
  assertEquals("banked ecto-tokens survive",1234,prayer[1]);
  assertEquals("the impossible timer alone is cleared",0L,((long)prayer[2]<<32)|(prayer[3]&0xffffffffL));
  assertEquals("Wilderness tier survives",4,prayer[4]);
 }
 /**
  * Byte offsets inside an EMPTY (no Farming patch, no toolbelt) encoding, measured from the FRONT so
  * that a later version tail appended at the end cannot silently move them: version int, 128 invention
  * ints, 64 archaeology ints, 2 excavation ints, dungeon tokens, dungeon completions, the interrupted
  * flag and the patch count, then the invention-research byte, the 12 legacy boon bits (short), the
  * two familiar ints and the toolbelt length (short).
  */
 private static final int RESEARCH_OFFSET=4+128*4+64*4+2*4+4+4+1+4;
 private static final int TOOLBELT_OFFSET=RESEARCH_OFFSET+1+2+4+4;
 /** Independent previous-format writer: migration fixtures do not depend on today's encoder tail size. */
 private static byte[] legacyEncoding(int version,Native950SkillProgress progress)throws IOException{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
  out.writeInt(version);for(int value:progress.invention())out.writeInt(value);for(int value:progress.archaeology())out.writeInt(value);
  if(version>=2)for(int value:progress.excavation())out.writeInt(value);
  out.writeInt(progress.dungeonTokens);out.writeInt(progress.dungeonCompletions);out.writeBoolean(progress.interruptedDungeon);
  assertTrue("Fixture intentionally has no Farming patches",progress.plots().isEmpty());out.writeInt(0);
  if(version>=3){out.writeByte(progress.inventionResearch);int bits=0;boolean[] boons=progress.boons();for(int i=0;i<boons.length;i++)if(boons[i])bits|=1<<i;out.writeShort(bits);for(int value:progress.familiar())out.writeInt(value);}
  if(version>=4){int[] belt=progress.toolbelt();out.writeShort(belt.length);for(int id:belt)out.writeInt(id);}
  out.flush();return bytes.toByteArray();
 }
 @Test(expected=IllegalArgumentException.class)public void negativeMaterialCountsAreRejected(){int[] inv=new int[128];inv[5]=-1;new Native950SkillProgress(inv,new int[64],Collections.emptyList(),0,0,false);}
 @Test(expected=IOException.class)public void truncatedProgressIsRejected()throws Exception{Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(new byte[10])));}
}
