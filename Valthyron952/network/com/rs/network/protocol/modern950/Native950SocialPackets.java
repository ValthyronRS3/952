package com.rs.network.protocol.modern950;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.util.Collection;
import java.util.Collections;
import com.rs.network.protocol.modern950.Native950Packets.Packet;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

/** Native 950 friend/ignore deltas, privacy and ordinary private chat. No legacy wire IDs. */
public final class Native950SocialPackets {
    public static final int MAX_LIST_SIZE = 400;
    public static final int MAX_MESSAGE_CHARACTERS = 1536;

    public static final class Friend {
        private final String name;
        private final int world,rank;
        public Friend(String name,int world){this(name,world,0);}
        public Friend(String name, int world,int rank) {
            Native950SocialPackets.name(name);
            if (world < 0 || world > 65535) throw new IllegalArgumentException("Friend world must fit u16");
            if(rank<0||rank>6)throw new IllegalArgumentException("Friend rank");this.rank=rank;this.name = name; this.world = world;
        }
        public String name() { return name; }
        public int world() { return world; }
    }

    /** Delta rows. An empty packet also sets the native friend-list state to ready (2). */
    public static Packet friends(Collection<Friend> friends) {
        if (friends == null || friends.size() > MAX_LIST_SIZE) throw new IllegalArgumentException("Friend list");
        Writer out = new Writer();
        for (Friend friend : friends) {
            if (friend == null) throw new IllegalArgumentException("Friend row");
            // 0x1400f94f0..0x1400f9723: rename,current,previous,world,rank,flags,online extra,note.
            out.u8(0); out.string(friend.name); out.string(""); out.u16(friend.world);
            out.u8(friend.rank); out.u8(0);
            if (friend.world > 0) {
                out.string("World " + friend.world); out.u8(0); out.i32(0);
            }
            out.string("");
        }
        return Native950Packets.packet(ServerPacket.UPDATE_FRIENDLIST, out.bytes());
    }

    public static Packet friend(String name, int world) {
        return friends(Collections.singletonList(new Friend(name, world)));
    }

    /** Permanent rows on login. The native parser appends/updates; it does not replace the list. */
    public static Packet ignores(Collection<String> names) {
        if (names == null || names.size() > MAX_LIST_SIZE) throw new IllegalArgumentException("Ignore list");
        Writer out = new Writer();
        for (String name : names) ignoreRow(out, name, false);
        return Native950Packets.packet(ServerPacket.UPDATE_IGNORELIST, out.bytes());
    }

    public static Packet ignore(String name, boolean temporary) {
        Writer out = new Writer(); ignoreRow(out, name, temporary);
        return Native950Packets.packet(ServerPacket.UPDATE_IGNORELIST, out.bytes());
    }

    private static void ignoreRow(Writer out, String name, boolean temporary) {
        name(name);
        // 0x1400fa4c0..0x1400fa621: bit0 rename, bit1 temporary; current/previous/note strings.
        out.u8(temporary ? 2 : 0); out.string(name); out.string(""); out.string("");
    }

    public static Packet privateFilter(int privateChat) {
        filter(privateChat, 2);
        return Native950Packets.packet(ServerPacket.CHAT_FILTER_SETTINGS_PRIVATECHAT, new byte[] {(byte) privateChat});
    }

    public static Packet chatFilters(int publicChat, int trade) {
        filter(publicChat, 3); filter(trade, 2);
        return Native950Packets.packet(ServerPacket.CHAT_FILTER_SETTINGS,
                new byte[] {(byte) trade, (byte) (128 - publicChat)});
    }

    public static Packet privateEcho(String recipient, String text) {
        name(recipient); Writer out = new Writer(); out.string(recipient); out.raw(message(text));
        return Native950Packets.packet(ServerPacket.MESSAGE_PRIVATE_ECHO, out.bytes());
    }

    public static Packet privateReceived(String sender, long messageId, String text) {
        return privateReceived(sender, messageId, text, 0);
    }

    public static Packet privateReceived(String sender, long messageId, String text, int rights) {
        name(sender);
        if (messageId < 0 || messageId > 0xffffffffffL) throw new IllegalArgumentException("Message id must fit u40");
        if (rights != 0 && rights != 2) throw new IllegalArgumentException("Private rights");
        Writer out = new Writer();
        out.u8(0); out.string(sender); out.u16((int) (messageId >>> 24)); out.u24((int) messageId);
        out.u8(rights); // 0 ordinary, 2 the verified Jagex moderator crown row.
        out.raw(message(text));
        return Native950Packets.packet(ServerPacket.MESSAGE_PRIVATE, out.bytes());
    }

    private static byte[] message(String text) {
        if (text == null || text.length() > MAX_MESSAGE_CHARACTERS) throw new IllegalArgumentException("Message length");
        return Native950Actions.encodeHuffman(text);
    }
    private static void name(String name) {
        if (name == null || name.isEmpty() || name.length() > 12) throw new IllegalArgumentException("Social name length");
        encode(name);
    }
    private static void filter(int value, int maximum) {
        if (value < 0 || value > maximum) throw new IllegalArgumentException("Chat filter");
    }
    static byte[] encode(String text) {
        if (text == null || text.indexOf(0) >= 0) throw new IllegalArgumentException("NUL in social string");
        try {
            ByteBuffer encoded = Charset.forName("windows-1252").newEncoder()
                    .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                    .encode(CharBuffer.wrap(text));
            byte[] result = new byte[encoded.remaining()]; encoded.get(result); return result;
        } catch (java.nio.charset.CharacterCodingException invalid) {
            throw new IllegalArgumentException("Social string is not CP1252", invalid);
        }
    }
    private static final class Writer {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();
        void u8(int n) { out.write(n); }
        void u16(int n) { u8(n >>> 8); u8(n); }
        void u24(int n) { u8(n >>> 16); u8(n >>> 8); u8(n); }
        void i32(int n) { u8(n >>> 24); u8(n >>> 16); u8(n >>> 8); u8(n); }
        void raw(byte[] bytes) { out.write(bytes, 0, bytes.length); }
        void string(String text) { raw(encode(text)); u8(0); }
        byte[] bytes() { return out.toByteArray(); }
    }
    private Native950SocialPackets() { }
}
