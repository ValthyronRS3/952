from pathlib import Path
r=Path(r'C:\Users\developer\Desktop\950RevTest');p=r/'Valthyron952/game/com/rs/game/player/client/Native950Session.java';t=p.read_text(encoding='latin1');a='        tutorialBootstrap = java.util.Collections.unmodifiableList(new java.util.ArrayList<>(packets));';assert t.count(a)==1;t=t.replace(a,a+'''
        if(Native950TutorialIsland.active(player)) for(Native950Packets.Packet packet:packets)
            if(packet.type()==com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.IF_OPENTOP
                    &&java.util.Arrays.equals(packet.payload(),Native950Packets.openTop(1477).payload()))
                player.getInterfaceManager().setWindowsPane(1477);''');b=t.replace('\r\n','\n').replace('\n','\r\n').encode('latin1');p.write_bytes(b);(r/'tools/tutorial-island/admission-stage/Valthyron952/game/com/rs/game/player/client/Native950Session.java').write_bytes(b)
a=r/'tools/tutorial-island/Native950TutorialAdmissionAcceptance.java';t=a.read_text();t=t.replace('ok(p.getInterfaceManager().getWindowsPane()==1477,"existing player bypasses appearance");','ok(!Native950TutorialAppearance.isOpen(p),"existing player bypasses appearance");');a.write_text(t)
