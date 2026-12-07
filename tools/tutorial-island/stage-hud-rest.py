from pathlib import Path
root=Path(__file__).resolve().parents[2]; base=root/'tools/tutorial-island/admission-stage/Valthyron952/game/com/rs/game/player/client'
def edit(name, pairs):
 p=base/name;s=p.read_bytes().decode('latin1').replace('\r\n','\n')
 for a,b in pairs:
  assert s.count(a)==1,(name,a[:90],s.count(a));s=s.replace(a,b)
 p.write_bytes(s.replace('\n','\r\n').encode('latin1'))
edit('Native950World.java',[
('''            session.attachSocial(social);''','''            session.tutorialBootstrap(effectiveBootstrap);
            session.attachSocial(social);'''),
('''        populate("tutorial", regionId.intValue(), () -> Native950Tutorial.populateRegion(regionId.intValue()));''','''        populate("tutorial", regionId.intValue(), () -> Native950Tutorial.populateRegion(regionId.intValue()));
        populate("tutorial-island", regionId.intValue(), () -> Native950TutorialIsland.populateRegion(regionId.intValue()));''')])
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

