package modern947;
import com.rs.game.player.client.*;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import java.io.*;
import java.util.*;
import static org.junit.Assert.*;

/** A valid maximum-sized feature envelope must fit the real enclosing character save. */
public final class Native950AchievementSaveCapacityTest {
 @Rule public TemporaryFolder temp=new TemporaryFolder();
 @Test public void fullFeatureEnvelopeAndBankSurviveAtomicCharacterSave()throws Exception {
  Native950FeatureState features=Native950FeatureState.EMPTY;int remaining=Native950FeatureState.MAX_BYTES-8,tag=1000;
  while(remaining>0){int size=Math.min(Native950FeatureState.MAX_FIELD_BYTES,remaining-6);byte[] data=new byte[size];Arrays.fill(data,(byte)tag);features=features.with(tag++,data);remaining-=6+size;}
  ByteArrayOutputStream envelope=new ByteArrayOutputStream();features.encode(new DataOutputStream(envelope));assertEquals(Native950FeatureState.MAX_BYTES,envelope.size());
  Native950SkillProgress progress=new Native950SkillProgress(new int[128],new int[64],Collections.emptyList(),0,0,false,new int[2],0,new boolean[Native950Divination.BOON_SLOTS],new int[2],new int[0],Native950SkillProgress.V5.create().features(features));
  assertTrue(progress.encode().length>Native950FeatureState.MAX_BYTES);
  int[] inventory=new int[28];Arrays.fill(inventory,-1);int[] bankIds=new int[Native950Save.BANK_CAPACITY],bankAmounts=new int[bankIds.length];for(int slot=0;slot<bankIds.length;slot++)bankIds[slot]=10000+slot;Arrays.fill(bankAmounts,1000);
  Native950Save save=new Native950Save("save-limit",3217,3258,0,inventory,new int[28],bankIds,bankAmounts).withSkillProgress(progress);
  Native950SaveStore store=new Native950SaveStore(temp.newFolder().toPath());store.save(save);Native950Save restored=store.load(save.username());assertNotNull(restored);
  assertArrayEquals(bankIds,restored.bankIds());assertArrayEquals(bankAmounts,restored.bankAmounts());assertArrayEquals(progress.encode(),restored.skillProgress().encode());
  try{features.with(2000,new byte[0]);fail("An overfull envelope must still fail closed");}catch(IllegalArgumentException expected){}
 }
}
