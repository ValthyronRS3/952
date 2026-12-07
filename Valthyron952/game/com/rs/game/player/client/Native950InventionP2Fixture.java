package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.charset.Charset;
import java.util.*;

/**
 * BIG8P2 invention: a headless native session for the pass-2 Invention acceptances. Client input is ISAAC-encrypted
 * 950 frames decoded by the real transport and routed by the real {@link Native950Interactions}; ticks are the real
 * session tick order; the server's output is decrypted and parsed (client scripts, varps, interface mounts).
 */
final class Native950InventionP2Fixture implements AutoCloseable {
    static final int[] BUTTON_OPCODES = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};
    final int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
    final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
    final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
    final EmbeddedChannel channel = new EmbeddedChannel(transport);
    final Player player;
    final Native950Interactions input;
    int ticks, frames;

    /** One decoded RUNCLIENTSCRIPT. */
    static final class Script {
        final int id; final Object[] args;
        Script(int id, Object[] args) { this.id = id; this.args = args; }
        int i(int n) { return (Integer) args[n]; }
        String s(int n) { return (String) args[n]; }
        @Override public String toString() { return id + Arrays.toString(args); }
    }

    final List<Script> scripts = new ArrayList<>();
    final Map<Integer, Integer> varps = new HashMap<>(), varbits = new HashMap<>();
    final List<byte[]> opens = new ArrayList<>(), closes = new ArrayList<>(), events = new ArrayList<>();
    final List<String> messages = new ArrayList<>();

    Native950InventionP2Fixture(String name) {
        player = Player.createNative950(name, new WorldTile(3217, 3258, 0), channel);
        player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
        World.addNative950Player(player, 1); World.updateEntityRegion(player); player.loadMapRegions(); player.setClientHasLoadedMapRegion();
        Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
        Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
        input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
        for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
        input.bootstrap(); drain(); reset();
    }

    void reset() { scripts.clear(); varps.clear(); varbits.clear(); opens.clear(); closes.clear(); events.clear(); messages.clear(); }

    void level(int skill, int level) { player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level)); player.getSkills().setLevelWithoutRefresh(skill, level); }
    void inventor() { level(Skills.CRAFTING, 99); level(Skills.DIVINATION, 99); level(Skills.SMITHING, 99); level(Skills.INVENTION, 120); }
    void give(int id, int amount) { require(Native950Skilling.giveItem(player, id, amount), "Fixture cannot give 950 item " + id); }
    int amount(int id) { return player.getInventory().items.getNumberOf(id); }
    int slot(int id) { int s = player.getInventory().items.lookupSlot(id); require(s >= 0, "Missing inventory item " + id); return s; }
    void clearInventory() { for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null); player.getInventory().refresh(); }

    void run(int count) {
        for (int i = 0; i < count; i++) {
            // Native950Session.tickInput order: the charge-pack tick (and world tasks) run before the router's beginTick.
            ticks++; Native950ChargePack.tick(player); com.rs.game.tasks.WorldTasksManager.processTasks(); input.beginTick(); player.processEntity(); player.processEntityUpdate(); input.afterMovement();
            channel.write(Native950Packets.tickEnd()); drain(); player.resetMasks();
        }
    }

    // ------------------------------------------------------------------ encrypted client input

    void send(ByteBuf bytes) {
        channel.writeInbound(bytes); channel.runPendingTasks();
        require(transport.drainActions(input::handle) == 1, "Encrypted client frame failed to reach the router");
        drain();
    }

    /** IF_BUTTON option 1..10 on any component (item -1 when the component has no object). */
    void button(int iface, int component, int slot, int item, int option) {
        int hash = (iface << 16) | component;
        ByteBuf b = Unpooled.buffer(10);
        b.writeByte((BUTTON_OPCODES[option - 1] + clientCipher.getAsInt()) & 255);
        b.writeMedium(item);
        b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8);
        b.writeShort(slot);
        send(b);
    }

    /** A backpack item's one-based CACHE option through the backpack grid 1473:5 (ui ops 1,2,3,7,8 = cache 1..5). */
    void item(int id, int option) { button(1473, 5, slot(id), id, option <= 3 ? option : option == 4 ? 7 : 8); }

    /** Which one-based cache option carries this label on this item, or -1. */
    int option(int id, String label) {
        for (int op = 1; op <= 5; op++) if (label.equalsIgnoreCase(Native950Skilling.itemType(player, id).option(op))) return op;
        return -1;
    }

    /** Client opcode 12: a completed drag (source intv1/LE24, target intv2/[i>>>16,i,i>>>8]). */
    void drag(int srcIface, int srcComp, int srcSlot, int srcItem, int dstIface, int dstComp, int dstSlot, int dstItem) {
        int source = (srcIface << 16) | srcComp, target = (dstIface << 16) | dstComp;
        ByteBuf b = Unpooled.buffer(19);
        b.writeByte((12 + clientCipher.getAsInt()) & 255);
        b.writeShortLE(srcSlot);
        b.writeByte(source >>> 8); b.writeByte(source); b.writeByte(source >>> 24); b.writeByte(source >>> 16);
        b.writeMediumLE(srcItem & 0xffffff);
        b.writeShortLE(dstSlot);
        b.writeByte(target >>> 16); b.writeByte(target >>> 24); b.writeByte(target); b.writeByte(target >>> 8);
        b.writeByte(dstItem >>> 16); b.writeByte(dstItem); b.writeByte(dstItem >>> 8);
        send(b);
    }

    /** Object option 1..5 (opcodes 34, 48, 24, 41, 73) on a world object, as the client sends it. */
    void object(com.rs.game.WorldObject o, int option) {
        int[] opcodes = {34, 48, 24, 41, 73};
        ByteBuf b = Unpooled.buffer(10);
        b.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
        b.writeByte(o.getY() + 128); b.writeByte(o.getY() >>> 8); b.writeInt(o.getId()); b.writeByte(o.getX() >>> 8); b.writeByte(o.getX() + 128); b.writeByte(0);
        send(b);
    }

    /** Stand on {@code tile} (region loaded, masks reset). */
    void place(WorldTile tile) {
        World.getRegion(tile.getRegionId(), true);
        player.setLocation(tile); World.updateEntityRegion(player); player.loadMapRegions(); player.resetMasks(); run(2);
    }

    /** The world object with this id at this tile, or null. */
    com.rs.game.WorldObject objectAt(int id, int x, int y, int plane) {
        com.rs.game.Region r = World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
        r.checkLoadMap();
        for (com.rs.game.WorldObject o : r.getAllObjects()) if (o.getId() == id && o.getX() == x && o.getY() == y && o.getPlane() == plane) return o;
        return null;
    }

    /** Client opcode 69: backpack item {@code sourceId} used on backpack item {@code targetId} (both on 1473:5). */
    void itemOnItem(int sourceId, int targetId) {
        int sourceSlot = slot(sourceId), targetSlot = slot(targetId), hash = (1473 << 16) | 5;
        ByteBuf b = Unpooled.buffer(19);
        b.writeByte((69 + clientCipher.getAsInt()) & 255);
        b.writeByte(sourceSlot >>> 8); b.writeByte(sourceSlot + 128);
        b.writeByte(sourceId >>> 16); b.writeByte(sourceId); b.writeByte(sourceId >>> 8);
        b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16);
        b.writeByte(targetSlot >>> 8); b.writeByte(targetSlot);
        b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16);
        b.writeByte(targetId); b.writeByte(targetId >>> 8); b.writeByte(targetId >>> 16);
        send(b);
    }

    /** Client opcode 5: the client closed its own modal. */
    void closeModal() { ByteBuf b = Unpooled.buffer(1); b.writeByte((5 + clientCipher.getAsInt()) & 255); send(b); }

    /** Client opcode 120: a typed amount. */
    void count(long amount) { ByteBuf b = Unpooled.buffer(9); b.writeByte((120 + clientCipher.getAsInt()) & 255); b.writeLong(amount); send(b); }

    // ------------------------------------------------------------------ server output

    void drain() {
        channel.flush(); channel.runPendingTasks();
        Object message;
        while ((message = channel.readOutbound()) != null) try {
            require(message instanceof ByteBuf, "Transport emitted non-bytes");
            ByteBuf bytes = (ByteBuf) message;
            while (bytes.isReadable()) {
                int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                ServerPacket kind = null;
                for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                require(kind != null, "Unrecognized 950 opcode " + opcode);
                int length = kind.size();
                if (length == -1) length = bytes.readUnsignedByte(); else if (length == -2) length = bytes.readUnsignedShort();
                require(length >= 0 && length <= bytes.readableBytes(), "Bad 950 frame length " + kind);
                byte[] payload = new byte[length];
                bytes.readBytes(payload);
                frames++;
                parse(kind, payload);
            }
        } finally { ReferenceCountUtil.release(message); }
        channel.checkException();
        require(channel.isActive() && transport.terminalFailure() == null, "Transport failed: " + transport.terminalFailure());
    }

    private void parse(ServerPacket kind, byte[] p) {
        switch (kind) {
            case MESSAGE_GAME: {
                int at=(p[0]&255)<128?1:2;at+=4;int flags=p[at++]&255;
                if((flags&1)!=0){while(p[at]!=0)at++;at++;}
                if((flags&2)!=0){while(p[at]!=0)at++;at++;}
                int end=at;while(end<p.length&&p[end]!=0)end++;
                messages.add(new String(p,at,end-at,Charset.forName("windows-1252")));break;
            }
            case RUNCLIENTSCRIPT: scripts.add(script(p)); break;
            case VARP_LARGE: varps.put((p[0] - 128 & 255) | (p[1] & 255) << 8, (p[2] & 255) << 8 | (p[3] & 255) | (p[4] & 255) << 24 | (p[5] & 255) << 16); break;
            case VARBIT_SMALL: varbits.put((p[1] & 255) | (p[2] & 255) << 8, (p[0] - 128) & 255); break;
            case VARBIT_LARGE: varbits.put((p[4] & 255) | (p[5] & 255) << 8, (p[0] & 255) << 24 | (p[1] & 255) << 16 | (p[2] & 255) << 8 | (p[3] & 255)); break;
            case IF_OPENSUB: opens.add(p); break;
            case IF_CLOSESUB: closes.add(p); break;
            case IF_SETEVENTS: events.add(p); break;
            default: break;
        }
    }

    static Script script(byte[] p) {
        int at = 0; StringBuilder types = new StringBuilder();
        while (p[at] != 0) types.append((char) p[at++]);
        at++;
        Object[] args = new Object[types.length()];
        for (int i = types.length() - 1; i >= 0; i--) {
            char t = types.charAt(i);
            if (t == 's') { int end = at; while (p[end] != 0) end++; args[i] = new String(p, at, end - at, Charset.forName("windows-1252")); at = end + 1; }
            else if (t == 'l') { long v = 0; for (int k = 0; k < 8; k++) v = v << 8 | (p[at++] & 255); args[i] = v; }
            else { args[i] = (p[at] & 255) << 24 | (p[at + 1] & 255) << 16 | (p[at + 2] & 255) << 8 | (p[at + 3] & 255); at += 4; }
        }
        int id = (p[at] & 255) << 24 | (p[at + 1] & 255) << 16 | (p[at + 2] & 255) << 8 | (p[at + 3] & 255);
        return new Script(id, args);
    }

    /** The last run of this client script since the last reset, or null. */
    Script last(int id) { for (int i = scripts.size() - 1; i >= 0; i--) if (scripts.get(i).id == id) return scripts.get(i); return null; }
    int count(int scriptId) { int n = 0; for (Script s : scripts) if (s.id == scriptId) n++; return n; }

    /** Was {@code iface} mounted at root 1477 central host 735 since the last reset. */
    boolean opened(int iface) {
        byte[] want = Native950Packets.openSub(1477, 736, iface, false).payload();
        for (byte[] o : opens) if (Arrays.equals(o, want)) return true;
        return false;
    }

    public void close() {
        Native950Familiars.onLogout(player);
        input.close();
        World.removeNative950Player(player);
        channel.finishAndReleaseAll();
    }

    static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
