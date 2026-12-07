package com.rs.game.player.client;
import java.io.*;import org.junit.Test;import static org.junit.Assert.*;
public final class Native950CombatPreferencesTest {
 @Test public void everyBindingAndTenPresetChoicesRoundTripIndependently(){
  Native950CombatPreferences.State s=Native950CombatPreferences.decode(null);assertEquals(2,s.numeric);assertTrue(s.shiftDrop);assertFalse(s.enabled);assertTrue(s.presetSwitch);
  s.numeric=1;s.shiftDrop=false;s.enabled=true;s.presetSwitch=false;for(int i=0;i<18;i++){s.styles[i]=i%13;s.presets[i]=i%11;}
  byte[] bytes=Native950CombatPreferences.encode(s);Native950CombatPreferences.State restored=Native950CombatPreferences.decode(bytes);assertArrayEquals(s.styles,restored.styles);assertArrayEquals(s.presets,restored.presets);assertEquals(1,restored.numeric);assertFalse(restored.shiftDrop);assertTrue(restored.enabled);assertFalse(restored.presetSwitch);
  bytes[4]=127;assertEquals(0,restored.styles[0]);
 }
 @Test public void malformedOrFutureValuesAreNotInterpretedAsDefaults(){
  byte[] good=Native950CombatPreferences.encode(new Native950CombatPreferences.State());for(int[] mutation:new int[][]{{0,2},{1,17},{2,3},{3,8},{4,13},{5,11}}){byte[] bad=good.clone();bad[mutation[0]]=(byte)mutation[1];assertFalse(Native950CombatPreferences.validSaved(bad));}
  assertFalse(Native950CombatPreferences.validSaved(new byte[]{1}));assertFalse(Native950CombatPreferences.validSaved(java.util.Arrays.copyOf(good,good.length+1)));
 }
 @Test public void featureEnvelopeRetainsUnknownVersionAndOtherFields()throws Exception{
  byte[] future={2,3,4,5};Native950FeatureState state=Native950FeatureState.EMPTY.with(42,future).with(99,new byte[]{8,9});ByteArrayOutputStream bytes=new ByteArrayOutputStream();state.encode(new DataOutputStream(bytes));Native950FeatureState back=Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));assertArrayEquals(future,back.get(42));assertArrayEquals(new byte[]{8,9},back.get(99));
 }
 @Test public void matchingHonoursExplicitRowOrderAndTenthPreset(){
  Native950CombatPreferences.State s=new Native950CombatPreferences.State();s.enabled=true;s.styles[0]=10;s.presets[0]=10;s.styles[1]=11;s.presets[1]=3;
  assertEquals(9,Native950CombatPreferences.boundPreset(s,3,false,true));assertEquals(-1,Native950CombatPreferences.boundPreset(s,0,false,true));s.presets[0]=0;assertEquals(2,Native950CombatPreferences.boundPreset(s,3,false,true));assertEquals(-1,Native950CombatPreferences.boundPreset(s,3,true,false));s.enabled=false;assertEquals(-1,Native950CombatPreferences.boundPreset(s,3,false,true));
 }
 @Test public void nativeRowsExcludeHeadersAndFourthSeparatorSlot(){
  for(int i=0;i<18;i++){for(int k=0;k<3;k++)assertEquals(i*3+k,Native950CombatPreferences.field(10756+i*4+k));assertEquals(-1,Native950CombatPreferences.field(10759+i*4));}assertEquals(-1,Native950CombatPreferences.field(10755));assertEquals(-1,Native950CombatPreferences.field(10828));
 }
}
