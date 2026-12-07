package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.*;
import java.nio.charset.Charset;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;
public final class Native950NotesUiTest {
 private Player p;private EmbeddedChannel ch;private Native950NotesUi ui;private long now;private boolean available;
 @Before public void start(){ch=new EmbeddedChannel();p=Player.createNative950("notes-test",new WorldTile(3222,3222,0),ch);p.setActive(true);p.getInterfaceManager().registerNativeOpen(34,1448,11);available=true;ui=new Native950NotesUi(p,ch,()->available,()->{},()->now);}
 @After public void stop(){ch.finishAndReleaseAll();}
 @Test public void currentEmptyUiUnlocksRowsAndAddToolbar(){ui.opened(34);List<Native950Packets.Packet> out=packets();has(out,Native950Packets.varp(97,1));for(int i=0;i<30;i++)has(out,Native950Packets.interfaceEvents(34,12,Native950NotesUi.rowSlot(i),Native950NotesUi.rowSlot(i),30));has(out,Native950Packets.interfaceEvents(34,16,1,1,2));has(out,Native950Packets.runClientScript(2443,34));assertNull(raw());}
 @Test public void addEditDeletePersistsAndRepublishesCurrentRows(){
  assertTrue(ui.handle(button(34,16,1,1)));assertTrue(ui.active());has(packets(),Native950Packets.runClientScript(110,"Enter a new note (up to 50 characters):"));
  assertTrue(ui.handle(text("Gather copper ore",false)));assertFalse(ui.active());assertEquals("Gather copper ore",notes().get(0).text);has(packets(),Native950Packets.varcString(2254,"Gather copper ore"));
  ui.handle(button(34,12,0,2));has(packets(),Native950Packets.varcString(2510,"Gather copper ore"));ui.handle(text("Meet friends",false));assertEquals("Meet friends",notes().get(0).text);
  ui.handle(button(34,12,0,4));assertTrue(notes().isEmpty());assertNull(raw());
 }
 @Test public void hud1417UsesDifferentCurrentContainers(){p.getInterfaceManager().registerNativeOpen(1417,1477,546);ui.opened(1417);has(packets(),Native950Packets.interfaceEvents(1417,13,1,1,2));ui.handle(button(1417,13,1,1));ui.handle(text("Hud note",false));assertEquals("Hud note",notes().get(0).text);}
 @Test public void allThirtyGroupedRowsUseNativeSlotsAndWrappersCannotMutate(){
  List<Native950NotesUi.Note> all=new ArrayList<>();for(int n=0;n<30;n++)all.add(new Native950NotesUi.Note("Note "+n,0));Native950FeatureState.put(p,25,Native950NotesUi.encode(all));
  for(int n=0;n<30;n++){int slot=n==0?0:(n+15)*256;assertEquals(n,Native950NotesUi.noteIndex(slot));ui.handle(button(34,12,slot,2));assertTrue(ui.active());ui.handle(text("Edited "+n,false));assertEquals("Edited "+n,notes().get(n).text);}
  byte[] before=raw();for(int slot:new int[]{1,2,29,4095,4097,4353,11520,65535}){ui.handle(button(34,12,slot,4));assertArrayEquals(before,raw());}
  for(int n=29;n>=0;n--){ui.handle(button(34,12,n==0?0:(n+15)*256,4));assertEquals(n,notes().size());}
 }
 @Test public void colourReplacesTheSameSpinnerHostThatCurrentCacheOpens(){
  put("Palette");ui.handle(button(34,12,0,3));List<Native950Packets.Packet> opened=packets();
  has(opened,Native950Packets.openSub(1477,789,975,true));
  has(opened,Native950Packets.runClientScript(13536,218,80,(34<<16)|12,0,1,0,0,140,40));
  assertEquals((1477<<16)|789,p.getInterfaceManager().getInterfaceParentId(975));
  ui.handle(button(975,11,-1,1));has(packets(),Native950Packets.closeSub(1477,789));
  assertEquals(1,notes().get(0).colour);assertEquals(-1,p.getInterfaceManager().getInterfaceParentId(975));
 }
 @Test public void allFourNativeColoursRoundTrip(){put("My note");for(int component:new int[]{13,11,6,9}){ui.handle(button(34,12,0,3));ui.handle(button(975,component,-1,1));}assertEquals(3,notes().get(0).colour);has(packets(),Native950Packets.varp(99,3));}
 @Test public void staleRepliesWrongTypeChangedStateAndExpiredRequestsDoNotMutate(){
  for(int variant=0;variant<5;variant++){
   p.getInterfaceManager().registerNativeOpen(34,1448,11);ui.handle(button(34,16,1,1));assertTrue(ui.active());
   if(variant==0)p.getInterfaceManager().registerNativeOpen(34,1477,546);
   if(variant==1)Native950FeatureState.put(p,25,Native950NotesUi.encode(Arrays.asList(new Native950NotesUi.Note("Other",0))));
   if(variant==2)now+=120000000001L;
   if(variant==3)available=false;
   byte[] before=raw();ui.handle(text("Stale",variant==4));assertArrayEquals(before,raw());available=true;Native950FeatureState.put(p,25,null);
  }
 }
 @Test public void inputOwnershipAndEscapeDoNotCloseAnotherAdapter(){
  p.getInterfaceManager().registerNativeOpen(1469,1418,2);ui.handle(button(34,16,1,1));assertFalse(ui.active());p.getInterfaceManager().unregisterNativeOpen(1469);
  ui.handle(button(34,16,1,1));packets();assertTrue(ui.closeModal());assertTrue(ui.active());assertTrue(ui.cancelInput());assertFalse(ui.active());
  ui.handle(button(34,16,1,1));packets();p.getInterfaceManager().registerNativeOpen(1469,1418,3);ui.cancelInput();assertTrue(packets().isEmpty());assertEquals((1418<<16)|3,p.getInterfaceManager().getInterfaceParentId(1469));
 }
 @Test public void fullThirtyRowsMaximumTextAndMalformedSaveAreBounded()throws Exception{
  List<Native950NotesUi.Note> all=new ArrayList<>();for(int n=0;n<30;n++)all.add(new Native950NotesUi.Note(String.format("%050d",n),n%4));
  byte[] value=Native950NotesUi.encode(all);assertEquals(1592,value.length);assertEquals(30,Native950NotesUi.decode(value).size());
  for(int cut=0;cut<value.length;cut++)assertTrue(Native950NotesUi.decode(Arrays.copyOf(value,cut)).isEmpty());
  Native950FeatureState.put(p,25,value);ui.handle(button(34,16,1,1));assertFalse(ui.active());assertArrayEquals(value,raw());
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.stored(p).with(31,new byte[]{1,2,3}).encode(new DataOutputStream(bytes));
  Native950FeatureState recovered=Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));assertArrayEquals(value,recovered.get(25));assertArrayEquals(new byte[]{1,2,3},recovered.get(31));
 }
 @Test public void textMarkupControlsUnmappableAndOversizeAreRejected(){for(String bad:Arrays.asList("","<img=1>","x\ny",String.format("%051d",0))){ui.handle(button(34,16,1,1));ui.handle(text(bad,false));assertNull(raw());}assertFalse(Native950NotesUi.validText("\uD83D\uDE00"));}
 @Test public void capacityFailureDoesNotChangeStoredNotes(){Native950FeatureCapacityTestSupport.fill(p,0);byte[] before=raw();ui.handle(button(34,16,1,1));ui.handle(text("x",false));assertArrayEquals(before,raw());}
 private void put(String text){Native950FeatureState.put(p,25,Native950NotesUi.encode(Arrays.asList(new Native950NotesUi.Note(text,0))));}
 private byte[] raw(){return Native950FeatureState.stored(p).get(25);}private List<Native950NotesUi.Note> notes(){return Native950NotesUi.decode(raw());}
 private List<Native950Packets.Packet> packets(){ch.flush();List<Native950Packets.Packet> out=new ArrayList<>();Object v;while((v=ch.readOutbound())!=null)out.add((Native950Packets.Packet)v);return out;}
 private static void has(List<Native950Packets.Packet> out,Native950Packets.Packet expected){for(Native950Packets.Packet v:out)if(v.type()==expected.type()&&Arrays.equals(v.payload(),expected.payload()))return;fail("Missing "+expected.type());}
 private static Native950Actions.StringDialogueAction text(String text,boolean name){byte[] raw=(text+"\0").getBytes(Charset.forName("windows-1252"));return (Native950Actions.StringDialogueAction)Native950Actions.decode(name?53:17,raw);}
 private static Native950Actions.InterfaceAction button(int face,int component,int slot,int op){int hash=face<<16|component;int[] opcodes={18,122,89,100};return (Native950Actions.InterfaceAction)Native950Actions.decode(opcodes[op-1],new byte[]{-1,-1,-1,(byte)(hash>>>16),(byte)(hash>>>24),(byte)hash,(byte)(hash>>>8),(byte)(slot>>>8),(byte)slot});}
}
