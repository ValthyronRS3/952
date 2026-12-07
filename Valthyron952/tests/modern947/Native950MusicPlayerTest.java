package modern947;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950MusicPlayer;
import com.rs.game.player.client.Native950SkillProgress;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;

import static org.junit.Assert.*;

/** Music unlocks: the first region track heard unlocks, and the version-5 block round-trips it. */
public final class Native950MusicPlayerTest {

    @Test
    public void theSameTrackOnlyUnlocksOnce() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("music", new WorldTile(3217, 3258, 0), channel);
            assertTrue(Native950MusicPlayer.unlock(player, 151, "Harmony"));
            assertFalse(Native950MusicPlayer.unlock(player, 151, "Harmony"));
            assertTrue(Native950MusicPlayer.isUnlocked(player, 151));
            assertEquals(1, Native950MusicPlayer.count(player));
            assertArrayEquals(new int[] { 151 }, Native950MusicPlayer.snapshot(player));
        } finally { channel.finishAndReleaseAll(); }
    }

    @Test
    public void snapshotValidationSortsDedupesAndDropsOutOfRangeIds() {
        assertArrayEquals(new int[] { 1, 2, 3 },
                Native950MusicPlayer.validateSnapshot(new int[] { 3, 1, 2, 1, 3 }));
        assertArrayEquals(new int[] { 0, 32767 },
                Native950MusicPlayer.validateSnapshot(new int[] { 32767, 0 }));
        assertArrayEquals(new int[0], Native950MusicPlayer.validateSnapshot(new int[] { -1, 40000 }));
        assertArrayEquals(new int[0], Native950MusicPlayer.validateSnapshot(null));
    }

    @Test
    public void unlockedTracksSurviveTheVersionFiveSaveRoundTrip() throws Exception {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("music-save", new WorldTile(3217, 3258, 0), channel);
            Native950MusicPlayer.unlock(player, 62, "Newbie Melody");
            Native950MusicPlayer.unlock(player, 400, "Autumn Voyage");
            byte[] encoded = Native950SkillProgress.capture(player).encode();
            Native950SkillProgress restored = Native950SkillProgress.decode(
                    new DataInputStream(new ByteArrayInputStream(encoded)));
            assertArrayEquals(new int[] { 62, 400 }, restored.musicTracks());
        } finally { channel.finishAndReleaseAll(); }
    }

    @Test
    public void restoreRehydratesUnlocksAndMalformedMusicPreservesEarlierProgress() throws Exception {
        Native950SkillProgress base = new Native950SkillProgress(new int[128],new int[64],
                java.util.Collections.emptyList(),0,0,false,new int[2],0,new boolean[13],new int[2],new int[0],
                Native950SkillProgress.V5.create().moneyPouch(123).quests(new int[]{1,1,2}).musicTracks(new int[]{62,400}));
        byte[] bytes=base.encode();
        // Music is last: its count and two four-byte ids occupy ten bytes.
        bytes[bytes.length-10]=(byte)0x7f; bytes[bytes.length-9]=(byte)0xff;
        Native950SkillProgress restored=Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
        assertArrayEquals(new int[]{1,1,2},restored.quests());
        assertEquals(123,restored.moneyPouch());
        assertEquals(0,restored.musicTracks().length);
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player=Player.createNative950("music-load",new WorldTile(3217,3258,0),channel);
            Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(base.encode()))).restore(player);
            assertArrayEquals(new int[]{62,400},Native950MusicPlayer.snapshot(player));
            assertFalse(Native950MusicPlayer.unlock(player,62,"Newbie Melody"));
        } finally {channel.finishAndReleaseAll();}
    }

    @Test
    public void aSaveWithoutTheMusicBlockReadsAsNoUnlocks() throws Exception {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("music-legacy", new WorldTile(3217, 3258, 0), channel);
            byte[] current = Native950SkillProgress.capture(player).encode();
            byte[] older = java.util.Arrays.copyOfRange(current, 0, current.length - 2);
            Native950SkillProgress restored = Native950SkillProgress.decode(
                    new DataInputStream(new ByteArrayInputStream(older)));
            assertEquals(0, restored.musicTracks().length);
        } finally { channel.finishAndReleaseAll(); }
    }
}
