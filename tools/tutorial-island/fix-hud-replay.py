from pathlib import Path
root=Path(r'C:\Users\developer\Desktop\950RevTest'); p=root/'Valthyron952/game/com/rs/game/player/client/Native950Session.java';t=p.read_text(encoding='latin1')
t=t.replace('    private Object tutorialHudToken;','    private Object tutorialHudToken;\n    private final java.util.List<Native950Packets.Packet> tutorialHudPackets = new java.util.ArrayList<>();')
a=t.index('        for (Native950Packets.Packet packet : tutorialBootstrap) channel.write(packet);');b=t.index('        return true;',a)
t=t[:a]+'''        java.util.List<Native950Packets.Packet> restored = new java.util.ArrayList<>(tutorialBootstrap);
        restored.addAll(tutorialHudPackets);
        for (Native950Packets.Packet packet : restored) channel.write(packet);
        Native950World.mirrorBootstrapInterfaces(player, restored);
        // Replay the original HUD mounts, listeners and initializers, including owners whose
        // bootstrap() deliberately runs only once. No gameplay login callbacks run a second time.
        sendNative950LoginState();
'''+t[b:]
a='        if (interactions != null) { interactions.attachTrade(encoder);';assert t.count(a)==1
t=t.replace(a,'''        final String hudCapture = "native950-tutorial-hud-capture";
        channel.pipeline().addLast(hudCapture,new io.netty.channel.ChannelOutboundHandlerAdapter(){
            @Override public void write(io.netty.channel.ChannelHandlerContext ctx,Object message,
                    io.netty.channel.ChannelPromise promise) throws Exception {
                if(message instanceof Native950Packets.Packet) tutorialHudPackets.add((Native950Packets.Packet)message);
                ctx.write(message,promise);
            }
        });
        try {
'''+a)
a='        tutorialHudToken = Native950TutorialAdmission.bindHud(player, this::restoreTutorialHud);';assert t.count(a)==1
t=t.replace(a,'''        } finally { channel.pipeline().remove(hudCapture); }
'''+a)
b=t.replace('\r\n','\n').replace('\n','\r\n').encode('latin1');p.write_bytes(b);(root/'tools/tutorial-island/admission-stage/Valthyron952/game/com/rs/game/player/client/Native950Session.java').write_bytes(b)
print('Session exact initial HUD capture/replay updated')
