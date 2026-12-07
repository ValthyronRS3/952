package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.game.WorldTile;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Read-only-cache, real-transport coverage for the native skilling audio facade. No listener or saves. */
public final class Native950SkillingAudioAcceptance {
    private static int checks;
    private static void check(boolean ok, String message) { checks++; if (!ok) throw new AssertionError(message); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { routed(); return null; }).get(180, TimeUnit.SECONDS);
        sequences();
        System.out.println("PASS native skilling audio: " + checks + " checks; native 32-bit sound/voice, delays, volume clamps, missing-archive/range/type guards and closed-transport fallback.");
        System.exit(0);
    }

    private static void routed() throws Exception {
        Native950QuestTestFixture f = new Native950QuestTestFixture("skill-audio", new WorldTile(3217, 3258, 0));
        Native950PacketDispatcher packets = (Native950PacketDispatcher) f.player.getPackets();
        try {
            // 4580 is the existing native potion-drink caller's archive, not a newly assigned effect.
            check(packets.canSendVorbisSoundArchive(4580), "Existing potion sound 4580 has no readable index-14 archive");
            check(packets.canSendVorbisSoundArchive(2986), "Pinned quest speech sample missing");
            check(!packets.canSendVorbisSoundArchive(-1) && !packets.canSendVorbisSoundArchive(Integer.MAX_VALUE), "Invalid sound admitted");
            packets.sendSound(4580, 513, 1); frame(f, ServerPacket.VORBIS_SOUND, 4580, 513, 255);
            packets.sendVorbisSound(4580, 0); frame(f, ServerPacket.VORBIS_SOUND, 4580, 0, 255);
            packets.sendVorbisSound(4580, 65535, -50); frame(f, ServerPacket.VORBIS_SOUND, 4580, 65535, 0);
            packets.sendVorbisSound(4580, 2, 999); frame(f, ServerPacket.VORBIS_SOUND, 4580, 2, 255);
            packets.sendSound(2986, 1025, 2); frame(f, ServerPacket.VORBIS_SPEECH_SOUND, 2986, 1025, 255);
            packets.sendVorbisSpeachSound(2986, 3); frame(f, ServerPacket.VORBIS_SPEECH_SOUND, 2986, 3, 255);
            packets.sendVoice(2986); frame(f, ServerPacket.VORBIS_SPEECH_SOUND, 2986, 0, 255);
            check(packets.sendNxtVorbisAudioFallback(4580, 12, 128, false), "Attached fallback refused");
            frame(f, ServerPacket.VORBIS_SOUND, 4580, 12, 128);
            packets.sendSound(4580, 0, 3);
            packets.sendVorbisSound(Integer.MAX_VALUE, 0);
            packets.sendVorbisSound(4580, -1);
            packets.sendVorbisSound(4580, 65536);
            packets.sendVorbisSpeachSound(2986, -1);
            check(!packets.sendNxtVorbisAudioFallback(-1, 0, 255, false), "Unverified reset claimed sent");
            packets.resetSounds(); packets.sendAudioVolumeBootstrap(); f.drain();
            check(f.frames.isEmpty(), "Invalid audio or unverified reset/volume bootstrap wrote frames");
        } finally { f.close(); }
        check(!packets.sendNxtVorbisAudioFallback(4580, 0, 255, false), "Closed transport claimed audio sent");
    }

    private static void frame(Native950QuestTestFixture f, ServerPacket kind, int id, int delay, int volume) {
        f.drain();
        check(f.frames.size() == 1, "Sound must produce exactly one frame without volume/reset side effects");
        Native950QuestTestFixture.Frame frame = f.frames.get(0); byte[] b = frame.body;
        check(frame.kind == kind && b.length == (kind == ServerPacket.VORBIS_SOUND ? 10 : 8), "Wrong native audio packet family/length");
        int received = ((b[0] & 255) << 24) | ((b[1] & 255) << 16) | ((b[2] & 255) << 8) | (b[3] & 255);
        check(received == id && (b[4] & 255) == 1, "Wrong native four-byte archive id/loops");
        check((((b[5] & 255) << 8) | (b[6] & 255)) == delay && (b[7] & 255) == volume, "Wrong delay/volume");
        if (b.length == 10) check((((b[8] & 255) << 8) | (b[9] & 255)) == 256, "Wrong native playback rate");
        f.frames.clear();
    }

    /** Audit the client-owned frame sounds; explicit server sound calls must not duplicate these. */
    private static void sequences() {
        for (int id : new int[]{881, 424, 24887, 5074, 5075, 5078, 3683, 21231, 21232, 21234, 827, 5208, 5209}) {
            AnimationDefinitions d = AnimationDefinitions.getAnimationDefinitions(id);
            check(d != null && d.decodeFailure == null, "Undecodable animation " + id);
            StringBuilder sounds = new StringBuilder();
            if (d.handledSounds != null) for (int frame = 0; frame < d.handledSounds.length; frame++) {
                int[] values = d.handledSounds[frame]; if (values == null || values.length == 0) continue;
                int sound = values[0] >>> 8;
                sounds.append(" frame=").append(frame).append(" sound=").append(sound)
                        .append(" index14=").append(Cache.STORE.getIndexes()[14].archiveExists(sound));
            }
            System.out.println("CLIENT_SEQUENCE_AUDIO " + id + (sounds.length() == 0 ? " none" : sounds.toString()));
        }
    }
}
