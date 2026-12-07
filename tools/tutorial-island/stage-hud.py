from pathlib import Path
root=Path(__file__).resolve().parents[2]; base=root/'tools/tutorial-island/admission-stage/Valthyron952/game/com/rs/game/player/client'
def edit(name, pairs):
 p=base/name;s=p.read_bytes().decode('latin1').replace('\r\n','\n')
 for a,b in pairs:
  assert s.count(a)==1,(name,a[:90],s.count(a));s=s.replace(a,b)
 p.write_bytes(s.replace('\n','\r\n').encode('latin1'))
edit('Native950Session.java',[
('''    private Native950Frames frames;''','''    private Native950Frames frames;
    private java.util.List<Native950Packets.Packet> tutorialBootstrap = java.util.Collections.emptyList();
    private Object tutorialHudToken;
    void tutorialBootstrap(java.util.List<Native950Packets.Packet> packets) {
        if (ready || closed) throw new IllegalStateException("Tutorial bootstrap must precede admission");
        tutorialBootstrap = java.util.Collections.unmodifiableList(new java.util.ArrayList<>(packets));
    }
    private boolean restoreTutorialHud() {
        if (!ready || closed || !channel.isActive() || !player.isActive() || player.getRealChannel() != channel
                || player.getInterfaceManager().getWindowsPane() != 1420 || interactions == null) return false;
        boolean root = false;
        for (Native950Packets.Packet packet : tutorialBootstrap)
            if (packet.type() == com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.IF_OPENTOP
                    && java.util.Arrays.equals(packet.payload(), Native950Packets.openTop(1477).payload())) root = true;
        if (!root) return false;
        // IF_OPENTOP discarded all old mounts on the client. Remove their mirror so conditional
        // HUD publishers mount them again rather than merely refreshing invisible old actors.
        for (int face = 0; face <= com.rs.cache.Cache.STORE.getIndexes()[3].getLastArchiveId(); face++)
            player.getInterfaceManager().unregisterNativeOpen(face);
        player.getInterfaceManager().setWindowsPane(1477);
        for (Native950Packets.Packet packet : tutorialBootstrap) channel.write(packet);
        Native950World.mirrorBootstrapInterfaces(player, tutorialBootstrap);
        interactions.bootstrap();
        sendNative950LoginState();
        Native950PublicChatUi.bootstrap(player,channel);
        Native950Abilities.bootstrap(player); Native950CombatPreferences.bootstrap(player);
        Native950PowersUi.bootstrap(player); Native950MagicBooks.onLogin(player);
        Native950CustomizationsUi.bootstrap(player); Native950RuneMetrics.bootstrap(player);
        Native950GameSettings.bootstrap(player); Native950MusicUi.bootstrap(player);
        Native950PersistentHudLayouts.restore(player);
        return true;
    }'''),
('''        Native950TutorialIsland.afterLogin(player);''','''        tutorialHudToken = Native950TutorialAdmission.bindHud(player, this::restoreTutorialHud);
        Native950TutorialIsland.afterLogin(player);'''),
('''        Native950Tutorial.tick(player);''','''        Native950Tutorial.tick(player);
        Native950TutorialIsland.tick(player);'''),
('''        closed = true;
        ready = false;''','''        closed = true;
        ready = false;
        Native950TutorialAdmission.unbindHud(player, tutorialHudToken);''')])
edit('Native950World.java',[
('''            session.attachSocial(social);''','''            session.tutorialBootstrap(effectiveBootstrap);
            session.attachSocial(social);'''),
('''Native950Tutorial.populateRegion(regionId);''','''Native950Tutorial.populateRegion(regionId);
            Native950TutorialIsland.populateRegion(regionId);''')])
edit('Native950TutorialAdmission.java',[
('''    private Native950TutorialAdmission() { }''','''    private static final Object HUD = new Object();
    private Native950TutorialAdmission() { }
    private static final class Hud {
        final com.rs.game.player.Player player; final io.netty.channel.Channel channel;
        final Thread owner; final java.util.function.BooleanSupplier restore;
        Hud(com.rs.game.player.Player p, java.util.function.BooleanSupplier r) {
            player=p;channel=p.getRealChannel();owner=Thread.currentThread();restore=r;
        }
    }
    static Object bindHud(com.rs.game.player.Player p, java.util.function.BooleanSupplier restore) {
        Hud token=new Hud(p,restore);p.getTemporaryAttributtes().put(HUD,token);return token;
    }
    static void unbindHud(com.rs.game.player.Player p,Object token) {
        if(token!=null)p.getTemporaryAttributtes().remove(HUD,token);
    }
    static boolean restoreHud(com.rs.game.player.Player p) {
        Object value=p==null?null:p.getTemporaryAttributtes().get(HUD);
        if(!(value instanceof Hud))return false;Hud h=(Hud)value;
        return h.player==p&&h.owner==Thread.currentThread()&&p.getRealChannel()==h.channel
                &&h.channel!=null&&h.channel.isActive()&&h.restore.getAsBoolean();
    }''')])
print('HUD/session/world hooks staged')
