package modern947;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.client.*;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import java.io.*;
import static org.junit.Assert.*;
public final class Native950FeatureStateTest {
    private static byte[] bytes(Native950FeatureState value)throws Exception {
        ByteArrayOutputStream data=new ByteArrayOutputStream();value.encode(new DataOutputStream(data));return data.toByteArray();
    }
    private static Native950FeatureState read(byte[] bytes)throws Exception {
        return Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
    }
    @Test public void unknownFieldsRoundTripAndInputsCannotMutateSnapshots()throws Exception {
        byte[] raw={7,8,9};
        Native950FeatureState value=Native950FeatureState.EMPTY.with(99,raw).with(1,new byte[]{1,2});
        raw[0]=0; value.get(99)[1]=0;
        assertArrayEquals(new byte[]{7,8,9},read(bytes(value)).get(99));
        assertArrayEquals(bytes(value),bytes(read(bytes(value))));
        assertEquals(0,bytes(Native950FeatureState.EMPTY).length);
    }
    @Test public void invalidMillOnlyDropsItsOwnLengthDelimitedField()throws Exception {
        Native950FeatureState value=Native950FeatureState.EMPTY.with(1,new byte[]{1,31}).with(99,new byte[]{7});
        Native950FeatureState loaded=read(bytes(value));
        assertNull(loaded.get(1));assertArrayEquals(new byte[]{7},loaded.get(99));
    }
    @Test public void truncatedLastFieldKeepsTheAlreadyDecodedFields()throws Exception {
        byte[] all=bytes(Native950FeatureState.EMPTY.with(1,new byte[]{1,5}).with(99,new byte[]{4,5,6}));
        Native950FeatureState loaded=read(java.util.Arrays.copyOf(all,all.length-1));
        assertArrayEquals(new byte[]{1,5},loaded.get(1));assertNull(loaded.get(99));
    }
    @Test public void boundsRejectOversizedStateBeforeAnySave() {
        try {Native950FeatureState.EMPTY.with(1,new byte[Native950FeatureState.MAX_FIELD_BYTES+1]);fail();}
        catch(IllegalArgumentException expected){}
        try {Native950FeatureState.EMPTY.with(0,new byte[0]);fail();}
        catch(IllegalArgumentException expected){}
    }
    @Test public void millMusicAndFutureFieldsShareOneCharacterCheckpoint()throws Exception {
        EmbeddedChannel a=new EmbeddedChannel(),b=new EmbeddedChannel();
        try {
            Player original=Player.createNative950("mill-save",new WorldTile(3166,3306,0),a);
            Player loaded=Player.createNative950("mill-load",new WorldTile(3166,3306,0),b);
            Native950QuestIngredients.restore(original,new int[]{1,17});
            Native950MusicPlayer.restore(original,new int[]{62,400});
            original.getBank().restoreNativePlaceholders(true);
            Native950FeatureState.put(original,99,new byte[]{9,8});
            byte[] snapshot=Native950SkillProgress.capture(original).encode();
            Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(snapshot))).restore(loaded);
            assertArrayEquals(new int[]{1,17},Native950QuestIngredients.snapshot(loaded));
            assertArrayEquals(new int[]{62,400},Native950MusicPlayer.snapshot(loaded));
            assertTrue(loaded.getBank().isLeavePlaceHolders());
            assertArrayEquals(new byte[]{9,8},Native950FeatureState.stored(loaded).get(99));
            assertArrayEquals(snapshot,Native950SkillProgress.capture(loaded).encode());
        }finally {a.finishAndReleaseAll();b.finishAndReleaseAll();}
    }
}
