from pathlib import Path
r=Path(r'C:\Users\developer\Desktop\950RevTest');p=r/'Valthyron952/game/com/rs/game/player/client/Native950Session.java';t=p.read_text(encoding='latin1');t=t.replace('        channel.pipeline().addLast(hudCapture,new io.netty.channel.ChannelOutboundHandlerAdapter(){','        final boolean captureTutorialHud = Native950TutorialIsland.active(player);\n        if(captureTutorialHud) channel.pipeline().addLast(hudCapture,new io.netty.channel.ChannelOutboundHandlerAdapter(){');t=t.replace('                if(message instanceof Native950Packets.Packet) tutorialHudPackets.add((Native950Packets.Packet)message);','''                if(message instanceof Native950Packets.Packet) {
                    Native950Packets.Packet packet=(Native950Packets.Packet)message;
                    String type=packet.type().name();
                    if(type.startsWith("IF_")||type.startsWith("VARP_")||type.startsWith("VARBIT_")
                            ||type.startsWith("CLIENT_SETVARC")||type.equals("RUNCLIENTSCRIPT")
                            ||type.startsWith("UPDATE_INV_")||type.equals("UPDATE_STAT")) tutorialHudPackets.add(packet);
                }''');t=t.replace('        } finally { channel.pipeline().remove(hudCapture); }','        } finally { if(captureTutorialHud) channel.pipeline().remove(hudCapture); }');b=t.replace('\r\n','\n').replace('\n','\r\n').encode('latin1');p.write_bytes(b);(r/'tools/tutorial-island/admission-stage/Valthyron952/game/com/rs/game/player/client/Native950Session.java').write_bytes(b)
