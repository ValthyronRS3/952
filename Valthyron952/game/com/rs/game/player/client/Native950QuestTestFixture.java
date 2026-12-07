package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.util.*;

/**
 * Round-6 quest acceptance fixture: one native player on an embedded channel behind the real
 * {@link Native950GameTransport} (ISAAC both ways), the real {@link Native950Interactions} router and a
 * real {@link Native950NpcView}. Every client input is an encrypted packet; every server frame is
 * decrypted and kept (kind + body) so tests can read varps, varbits, chat lines, interface text,
 * interface mounts and audio. No listener, account or save file is touched: {@link #relog} runs the real
 * save codec in memory.
 */
final class Native950QuestTestFixture implements AutoCloseable {
    static final class Frame {
        final ServerPacket kind; final byte[] body;
        Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; }
    }
    private static final Charset CP1252 = Charset.forName("windows-1252");
    final int[] incoming = {17, 5, 9, 2}, outgoing = {67, 55, 59, 52};
    final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
    final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
    final EmbeddedChannel channel = new EmbeddedChannel(transport);
    final List<Frame> frames = new ArrayList<>();
    final Map<Integer, Integer> varps = new HashMap<>(), varbits = new HashMap<>();
    final Player player;
    final Native950Interactions input;
    final Native950NpcView view;
    /** PLAYER_INFO slot; a second viewer in the same world needs its own (see Native950QuestAcceptanceKit#viewer). */
    final int index;
    int inputs, decoded;

    Native950QuestTestFixture(String name, WorldTile start) throws Exception { this(name, start, 1); }
    Native950QuestTestFixture(String name, WorldTile start, int index) throws Exception {
        this.index = index;
        player = Player.createNative950(name, start, channel);
        player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
        World.addNative950Player(player, index); World.updateEntityRegion(player); player.loadMapRegions(); player.setClientHasLoadedMapRegion();
        Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
        Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
        input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
        view = new Native950NpcView(null, null);
        Field field = Native950Interactions.class.getDeclaredField("npcView"); field.setAccessible(true); field.set(input, view);
        for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
        input.bootstrap(); drain(); frames.clear();
    }

    // ---- engine ------------------------------------------------------------------------------
    void run(int ticks) {
        for (int i = 0; i < ticks; i++) {
            input.beginTick(); player.processEntity(); player.processEntityUpdate(); input.afterMovement();
            WorldTasksManager.processTasks(); Native950QuestNpcs.worldTick();
            channel.write(Native950Packets.tickEnd()); drain(); player.resetMasks();
        }
    }
    /**
     * One tick in {@code Native950World.worldTick}'s phase order (for combat): the schedulers and quest-NPC tick, input,
     * {@code beforeMovement} (the combat owner's phase), the player moves, {@code afterPlayerMovement} (world NPCs move,
     * the combat owner resolves), frame end. {@link #run} keeps its historical order for every existing caller.
     */
    void worldTick(Runnable beforeMovement, Runnable afterPlayerMovement) {
        WorldTasksManager.processTasks(); Native950QuestNpcs.worldTick();
        input.beginTick(); beforeMovement.run();
        player.processEntity(); player.processEntityUpdate(); input.afterMovement();
        afterPlayerMovement.run();
        channel.write(Native950Packets.tickEnd()); drain(); player.resetMasks();
    }
    /** The action the transport decoded from the last {@link #send}, as the router received it. */
    com.rs.network.protocol.modern950.Native950Actions.Action lastAction;
    void send(ByteBuf bytes) {
        channel.writeInbound(bytes); channel.runPendingTasks(); inputs++;
        if (transport.drainActions(a -> { lastAction = a; input.handle(a); }) != 1) throw new AssertionError("Encrypted input failed to reach the router");
        drain();
    }
    void drain() {
        channel.flush(); channel.runPendingTasks(); Object message;
        while ((message = channel.readOutbound()) != null) try {
            ByteBuf b = (ByteBuf) message;
            while (b.isReadable()) {
                int opcode = (b.readUnsignedByte() - cipher.getAsInt()) & 255;
                if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((b.readUnsignedByte() - cipher.getAsInt()) & 255);
                ServerPacket kind = null; for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                if (kind == null) throw new AssertionError("Unrecognized 950 opcode " + opcode);
                int length = kind.size(); if (length == -1) length = b.readUnsignedByte(); else if (length == -2) length = b.readUnsignedShort();
                if (length < 0 || length > b.readableBytes()) throw new AssertionError("Bad 950 frame length " + kind);
                byte[] body = new byte[length]; b.readBytes(body); frames.add(new Frame(kind, body)); decoded++;
                if (kind == ServerPacket.VARP_LARGE && length == 6) varps.put(((u(body[0]) - 128) & 255) | (u(body[1]) << 8), (u(body[2]) << 8) | u(body[3]) | (u(body[4]) << 24) | (u(body[5]) << 16));
                if (kind == ServerPacket.VARP_SMALL && length == 3) varps.put(((u(body[2]) - 128) & 255) | (u(body[1]) << 8), (int) body[0]);
                if (kind == ServerPacket.VARBIT_SMALL && length == 3) varbits.put(u(body[1]) | (u(body[2]) << 8), (u(body[0]) - 128) & 255);
                if (kind == ServerPacket.VARBIT_LARGE && length == 6) varbits.put(u(body[4]) | (u(body[5]) << 8), (u(body[0]) << 24) | (u(body[1]) << 16) | (u(body[2]) << 8) | u(body[3]));
            }
        } finally { ReferenceCountUtil.release(message); }
        channel.checkException();
        if (!channel.isActive() || transport.terminalFailure() != null) throw new AssertionError("Transport failed: " + transport.terminalFailure());
    }
    @Override public void close() {
        view.close(); input.close(); World.removeNative950Player(player); channel.finishAndReleaseAll();
    }

    // ---- decoded output ------------------------------------------------------------------------
    List<String> messages() {
        List<String> out = new ArrayList<>();
        for (Frame f : frames) if (f.kind == ServerPacket.MESSAGE_GAME) {
            int at = u(f.body[0]) < 128 ? 1 : 2; at += 4; int flags = u(f.body[at++]);
            if ((flags & 1) != 0) { while (f.body[at] != 0) at++; at++; }
            if ((flags & 2) != 0) { while (f.body[at] != 0) at++; at++; }
            int end = at; while (end < f.body.length && f.body[end] != 0) end++;
            out.add(new String(f.body, at, end - at, CP1252));
        }
        return out;
    }
    boolean said(String text) { for (String m : messages()) if (m.contains(text)) return true; return false; }
    /** Index-40 archives sent as MUSIC or MUSIC_JINGLE. */
    List<Integer> audio() {
        List<Integer> out = new ArrayList<>();
        for (Frame f : frames) {
            if (f.kind == ServerPacket.MUSIC && f.body.length == 5) out.add((u(f.body[0]) << 24) | (u(f.body[1]) << 16) | (u(f.body[2]) << 8) | u(f.body[3]));
            if (f.kind == ServerPacket.MUSIC_JINGLE && f.body.length == 5) out.add((u(f.body[0]) << 8) | u(f.body[1]) | (u(f.body[2]) << 24) | (u(f.body[3]) << 16));
        }
        return out;
    }
    /** Latest IF_SETTEXT for iface:component, or null. */
    String text(int iface, int component) {
        int hash = (iface << 16) | component; String found = null;
        for (Frame f : frames) if (f.kind == ServerPacket.IF_SETTEXT && be(f.body, 0) == hash) found = new String(f.body, 4, f.body.length - 5, CP1252);
        return found;
    }
    /** True when an IF_OPENSUB mounted {@code iface} into root:host. */
    boolean opened(int root, int host, int iface) {
        for (Frame f : frames) if (f.kind == ServerPacket.IF_OPENSUB) {
            byte[] b = f.body;
            if (b.length >= 19 && be(b, 0) == ((root << 16) | host) && (((u(b[16]) - 128) & 255) | (u(b[17]) << 8)) == iface) return true;
        }
        return false;
    }
    int count(ServerPacket kind) { int n = 0; for (Frame f : frames) if (f.kind == kind) n++; return n; }

    // ---- world placement ------------------------------------------------------------------------
    void move(int x, int y, int plane) {
        input.walking(); player.resetWalkSteps(); player.unlock(); player.setNextWorldTile(null); player.setLocation(new WorldTile(x, y, plane));
        World.updateEntityRegion(player); player.loadMapRegions(); player.setClientHasLoadedMapRegion(); player.resetMasks(); run(2); sync();
    }
    void sync() { view.synchronize(player, channel, 15, true); drain(); }
    /**
     * Stand on a free tile orthogonally beside {@code n} from which the router's own route is empty; when no free tile
     * touches it, across its counter ({@link #approachAcross}).
     */
    void approachNpc(NPC n) {
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            if (Math.abs(dx) + Math.abs(dy) != 1 || !World.isFloorFree(n.getPlane(), n.getX() + dx, n.getY() + dy, 1)) continue;
            move(n.getX() + dx, n.getY() + dy, n.getPlane());
            if (view.canInteract(player, n.getIndex()) && com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(), player.getPlane(), 1,
                    new com.rs.game.route.strategy.EntityStrategy(n), false) == 0 && !com.rs.game.route.RouteFinder.lastIsAlternative()) return;
        }
        approachAcross(n); // QUESTS100: no free tile touches it (a clerk inside a ring of desks)
    }
    /**
     * QUESTS100: stand across one counter or booth tile from {@code n} (the bartender, shopkeepers, bankers), where the
     * router's counter-aware reach ({@link Native950NpcReach#canInteract}) serves it without a walk and nothing touches it.
     */
    void approachAcross(NPC n) {
        int size = Math.max(1, n.getSize());
        for (int dx = -2; dx <= size + 1; dx++) for (int dy = -2; dy <= size + 1; dy++) {
            int x = n.getX() + dx, y = n.getY() + dy;
            if (dx >= -1 && dx <= size && dy >= -1 && dy <= size || !World.isFloorFree(n.getPlane(), x, y, 1) || !Native950NpcReach.acrossCounter(n.getPlane(), x, y, 1, n.getX(), n.getY(), size)) continue;
            move(x, y, n.getPlane());
            if (view.canInteract(player, n.getIndex()) && Native950NpcReach.canInteract(player, n)) return;
        }
        throw new AssertionError("No approach to NPC " + n.getId() + " at " + n);
    }
    /** Stand on a free tile from which the router can use {@code o} without walking. */
    void approach(WorldObject o) {
        if (o.getType() >= 4 && o.getType() <= 8 && World.isFloorFree(o.getPlane(), o.getX(), o.getY(), 1)) {
            move(o.getX(), o.getY(), o.getPlane());
            if (com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(), player.getPlane(), 1,
                    new com.rs.game.route.strategy.ObjectStrategy(o), false) == 0) return;
        }
        for (int r = 1; r <= 3; r++) for (int dx = -r; dx <= o.getDefinitions().sizeX - 1 + r; dx++) for (int dy = -r; dy <= o.getDefinitions().sizeY - 1 + r; dy++) {
            int x = o.getX() + dx, y = o.getY() + dy;
            if (!World.isFloorFree(o.getPlane(), x, y, 1)) continue;
            move(x, y, o.getPlane());
            if (Native950Mining.inReach(player, o)) return;
        }
        throw new AssertionError("No approach for " + o);
    }

    // ---- encrypted client inputs ----------------------------------------------------------------
    void npcClick(NPC n, int option) {
        int[] codes = {60, 92, 27, 107, 13, 36}; ByteBuf b = Unpooled.buffer(4);
        b.writeByte((codes[option - 1] + clientCipher.getAsInt()) & 255); b.writeByte(0); b.writeByte(n.getIndex() >>> 8); b.writeByte(n.getIndex() + 128); send(b);
    }
    /** Object option as the client sends it: {@code clickedId} is the id the client draws (a multiloc's current form). */
    void objectClick(WorldObject o, int option, int clickedId) {
        int[] codes = {34, 48, 24, 41, 73, 79}; ByteBuf b = Unpooled.buffer(10);
        b.writeByte((codes[option - 1] + clientCipher.getAsInt()) & 255); b.writeByte(o.getY() + 128); b.writeByte(o.getY() >>> 8); b.writeInt(clickedId);
        b.writeByte(o.getX() >>> 8); b.writeByte(o.getX() + 128); b.writeByte(0); send(b);
    }
    void response(int face, int component) {
        ByteBuf b = Unpooled.buffer(7); b.writeByte((101 + clientCipher.getAsInt()) & 255); b.writeInt((face << 16) | component); b.writeByte(255); b.writeByte(127); send(b);
    }
    void button(int face, int component, int option, int slot, int item) {
        int[] codes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59}; int h = (face << 16) | component; ByteBuf b = Unpooled.buffer(10);
        b.writeByte((codes[option - 1] + clientCipher.getAsInt()) & 255); b.writeMedium(item); b.writeByte(h >>> 16); b.writeByte(h >>> 24); b.writeByte(h); b.writeByte(h >>> 8); b.writeShort(slot); send(b);
    }
    /** Backpack item option (1-based) on the item in {@code slot}. */
    void itemOption(int slot, int option) { button(1473, 5, option, slot, player.getInventory().getItem(slot).getId()); }
    void closeModal() { ByteBuf b = Unpooled.buffer(1); b.writeByte((5 + clientCipher.getAsInt()) & 255); send(b); }
    /** A typed chatbox number (opcode 120, the signed big-endian long the 950 client sends). */
    void count(long value) { ByteBuf b = Unpooled.buffer(9); b.writeByte((120 + clientCipher.getAsInt()) & 255); b.writeLong(value); send(b); }
    void useItemOnItem(int source, int target) {
        int src = slot(source), dst = slot(target), hash = (1473 << 16) | 5; ByteBuf b = Unpooled.buffer(19);
        b.writeByte((69 + clientCipher.getAsInt()) & 255);
        b.writeByte(src >>> 8); b.writeByte(src + 128); b.writeByte(source >>> 16); b.writeByte(source); b.writeByte(source >>> 8);
        b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16); b.writeShort(dst);
        b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16); b.writeMediumLE(target); send(b);
    }
    void useItemOnObject(int source, WorldObject object) {
        int slot = slot(source), hash = (1473 << 16) | 5; ByteBuf b = Unpooled.buffer(19); b.writeByte((90 + clientCipher.getAsInt()) & 255);
        b.writeByte(0); b.writeByte(object.getX() >>> 8); b.writeByte(object.getX() + 128); b.writeShort(slot);
        b.writeByte(object.getY() + 128); b.writeByte(object.getY() >>> 8); b.writeMediumLE(source); b.writeIntLE(object.getId());
        b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16); send(b);
    }
    /** Client opcode 19: NPC index BE, item LE24, modifier, slot LE, backpack hash BE32. */
    void useItemOnNpc(int id, NPC n) {
        int slot = slot(id), hash = (1473 << 16) | 5; ByteBuf b = Unpooled.buffer(13); b.writeByte((19 + clientCipher.getAsInt()) & 255);
        b.writeByte(n.getIndex() >>> 8); b.writeByte(n.getIndex()); b.writeByte(id); b.writeByte(id >>> 8); b.writeByte(id >>> 16); b.writeByte(0);
        b.writeByte(slot); b.writeByte(slot >>> 8); b.writeInt(hash); send(b);
    }
    /** Ground-item Take (opcode 22) after publishing the ground view. */
    void pickup(FloorItem floor) {
        Native950GroundItemsView ground = new Native950GroundItemsView(Thread.currentThread(), p -> channel.write(p));
        input.attachGroundItems(ground); ground.refresh(player); drain();
        ByteBuf b = Unpooled.buffer(9); b.writeByte((22 + clientCipher.getAsInt()) & 255); b.writeByte(128);
        b.writeShort(floor.getTile().getX()); b.writeShort(floor.getTile().getY()); b.writeMedium(floor.getId()); send(b);
        run(4);
    }

    // ---- dialogue helpers -------------------------------------------------------------------------
    /**
     * The chatbox page on screen. DIALOGUE-UI: a quest offer is the Quest Overview's accept bar, not a chatbox menu; it is
     * reported as the option face 1188 so conversation drivers answer it like the menu it replaces ({@link #choose} and
     * the kit send the overview's buttons 1500:410 / 1500:407).
     */
    int dialogue() { return Native950QuestOffer.isOpen(player) ? 1188 : player.getNative950Dialogues().interfaceId(); }
    /** Continue on whatever chat box is up (1184 NPC, 1191 player, 1186 message, 1189 item box). */
    void cont() {
        int face = dialogue();
        if (face != 1184 && face != 1191 && face != 1186 && face != 1189) throw new AssertionError("expected a continue box, got " + face);
        response(face, face == 1186 ? 8 : face == 1189 ? 20 : 15);
    }
    void choose(int row) {
        // DIALOGUE-UI: a quest offer is the Quest Overview's accept bar: row 1 = Accept Quest (1500:410), 2 = Not Right Now (1500:407).
        if (Native950QuestOffer.isOpen(player)) { if (row != 1 && row != 2) throw new AssertionError("the quest accept screen has two rows"); button(1500, row == 1 ? 410 : 407, 1, -1, -1); return; }
        if (dialogue() != 1188) throw new AssertionError("expected options, got " + dialogue());
        response(1188, 8 + 5 * (row - 1));
    }
    /** DIALOGUE-UI: row {@code row} (1-based) of the 720 "Select an option" window ({@link Native950OptionSelector}). */
    void select(int row) {
        if (!Native950OptionSelector.isOpen(player)) throw new AssertionError("expected the 720 option window, chat shows " + dialogue());
        response(Native950OptionSelector.FACE, Native950OptionSelector.BUTTONS[row - 1]);
    }
    void talk(NPC n) { approachNpc(n); npcClick(n, 1); run(3); }

    // ---- state ------------------------------------------------------------------------------------
    void give(int id, int amount) { if (!Native950Skilling.giveItem(player, id, amount)) throw new AssertionError("cannot give " + id); }
    int amount(int id) { return player.getInventory().items.getNumberOf(id); }
    int slot(int id) { int s = player.getInventory().items.lookupSlot(id); if (s < 0) throw new AssertionError("missing " + id); return s; }
    void clearInventory() { for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null); player.getInventory().refresh(); }
    void level(int skill, int level) { player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level)); player.getSkills().setLevelWithoutRefresh(skill, level); }
    double xp(int skill) { return player.getSkills().getXp(skill); }

    /** Full in-memory save/relogin through the real codec; returns the new fixture on the saved tile. */
    Native950QuestTestFixture relog(String name) throws Exception {
        Native950Save base = Native950Skilling.containers(player).saveSnapshot(player.getUsername(), player.getX(), player.getY(), player.getPlane());
        Native950Save saved = Native950PlayerBinder.capture(player, base, 1234);
        byte[] encoded = Native950SaveStore.encode(saved);
        Method decode = Native950SaveStore.class.getDeclaredMethod("decode", byte[].class, String.class); decode.setAccessible(true);
        Native950Save loaded = (Native950Save) decode.invoke(null, encoded, saved.username());
        if (!Arrays.equals(saved.inventoryIds(), loaded.inventoryIds()) || !Arrays.equals(saved.inventoryAmounts(), loaded.inventoryAmounts()))
            throw new AssertionError("save codec lost the backpack");
        close();
        Native950QuestTestFixture next = new Native950QuestTestFixture(name, new WorldTile(loaded.x(), loaded.y(), loaded.plane()), index);
        Native950Skilling.containers(next.player).restore(loaded); Native950PlayerBinder.restore(next.player, loaded);
        next.move(loaded.x(), loaded.y(), loaded.plane()); next.frames.clear();
        Native950QuestRegistry.publish(next.player); next.drain();
        return next;
    }

    static int u(byte b) { return b & 255; }
    static int be(byte[] b, int o) { return (u(b[o]) << 24) | (u(b[o + 1]) << 16) | (u(b[o + 2]) << 8) | u(b[o + 3]); }
    static Item item(int id) { return new Item(id); }
}
