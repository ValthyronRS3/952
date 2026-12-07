package com.rs.game.player.client;
import com.google.gson.*;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.util.*;import org.junit.Test;import static org.junit.Assert.*;
public final class Native950CombatQaTest {
 private Native950CombatQa.Session session()throws Exception{return new Native950CombatQa.Session(Files.createTempDirectory("combatqa-test-"),"synthetic",Collections.singletonMap("scope","test"));}
 private JsonObject manifest(Native950CombatQa.Session s)throws Exception{return new JsonParser().parse(new String(Files.readAllBytes(s.directory.resolve("session-index.json")),StandardCharsets.UTF_8)).getAsJsonObject();}
 @Test public void jsonRoundTripsEveryControlCharacterAndUnicode()throws Exception{
  Native950CombatQa.Session s=session();StringBuilder value=new StringBuilder();for(int i=0;i<32;i++)value.append((char)i);value.append("\\\"\u2603");
  s.accept("marker",Collections.singletonMap("description",value.toString()));s.stop("test");s.run();
  java.util.List<String> lines=Files.readAllLines(s.directory.resolve("timeline.jsonl"),StandardCharsets.UTF_8);assertEquals(2,lines.size());
  assertEquals(value.toString(),new JsonParser().parse(lines.get(0)).getAsJsonObject().getAsJsonObject("fields").get("description").getAsString());
  assertEquals("completed",manifest(s).get("status").getAsString());assertEquals(2,manifest(s).get("written").getAsInt());assertFalse(Files.exists(s.directory.resolve("session-index.json.tmp")));
 }
 @Test public void saturationIsReportedAndFinalizationCannotBeRejected()throws Exception{
  Native950CombatQa.Session s=session();for(int i=0;i<Native950CombatQa.QUEUE_LIMIT+20;i++)s.accept("combat.hit",Collections.singletonMap("damage",i));s.stop("test");s.run();
  JsonObject m=manifest(s);assertEquals(Native950CombatQa.QUEUE_LIMIT,m.get("written").getAsInt());assertEquals(21,m.get("dropped").getAsInt());assertEquals("completed-with-loss",m.get("status").getAsString());
 }
 @Test public void timelineIoFailurePublishesFailedManifestAndStatus()throws Exception{
  Native950CombatQa.Session s=session();Files.createDirectory(s.directory.resolve("timeline.jsonl"));s.accept("marker",Collections.singletonMap("description","test"));s.stop("test");s.run();
  assertTrue(s.status(),s.status().contains("failed"));assertFalse(manifest(s).get("ioError").getAsString().isEmpty());assertEquals(0,manifest(s).get("written").getAsInt());assertEquals(2,manifest(s).get("dropped").getAsInt());
 }
 @Test public void manifestFailureNeverClaimsCompletion()throws Exception{
  Native950CombatQa.Session s=session();Files.createDirectory(s.directory.resolve("session-index.json"));s.stop("test");s.run();assertTrue(s.finished);assertTrue(s.status(),s.status().contains("failed"));assertFalse(s.ioError.isEmpty());
 }
 @Test public void vocabularyAndByteBoundsRefuseWithoutGrowingQueue()throws Exception{
  Native950CombatQa.Session s=session();s.accept("invented.event",Collections.emptyMap());assertEquals(1,s.rejected);assertTrue(s.queue.isEmpty());
  s.bytes=Native950CombatQa.MAX_BYTES;s.accept("marker",Collections.emptyMap());assertTrue(s.closing);assertTrue(s.queue.isEmpty());assertEquals("evidence-limit",s.reason);s.run();
 }
 @Test public void provenanceNamesActualLoadedCodeAndExplicitEvidenceScope(){
  Map<String,Object> p=Native950CombatQa.provenance();assertTrue(String.valueOf(p.get("Native950CombatQa.sha256")).matches("[a-f0-9]{64}"));assertTrue(p.containsKey("Native950CombatQa.location"));assertTrue(String.valueOf(p.get("scope")).contains("not whole-release"));
 }
}
