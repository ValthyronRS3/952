from pathlib import Path
r=Path(r'C:\Users\developer\Desktop\950RevTest');p=r/'tools/tutorial-island/Native950TutorialAdmissionAcceptance.java';t=p.read_text();a='   fresh.button(51);fresh.until(()->Native950TutorialIsland.phase(player())==1,15);';assert t.count(a)==1
t=t.replace(a,'''   final Native950TutorialAppearance.State original=on(()->Native950TutorialAppearance.view(player()));
   fresh.walk(3799,4259,false);fresh.walk(3801,4259,true);Thread.sleep(1400);fresh.pump();
   on(()->{Player p=player();ok(p.getX()==3800&&p.getY()==4259&&!p.hasWalkSteps(),"ground/minimap input must not move while creator owns the screen");ok(Native950TutorialAppearance.view(p)==original,"blocked movement preserves valid preview");return null;});
   fresh.button(58);fresh.until(()->player().getInterfaceManager().getInterfaceParentId(798)==((1420<<16)|186),10);
   fresh.button(798,6);fresh.until(()->player().getInterfaceManager().getInterfaceParentId(798)!=((1420<<16)|186),10);
   // Recreate the already-stuck live state: an earlier route moved the character after the preview opened.
   on(()->{Player p=player();p.setLocation(new WorldTile(3799,4259,0));World.updateEntityRegion(p);Native950TutorialIsland.tick(p);
    Native950TutorialAppearance.State recovered=Native950TutorialAppearance.view(p);ok(recovered!=null&&recovered!=original&&recovered.origin.matches(p),"stale creator is retired and reopened at its authoritative location");ok(Native950TutorialIsland.phase(p)==0,"stale recovery preserves mandatory saved phase");return null;});
   fresh.button(58);fresh.until(()->player().getInterfaceManager().getInterfaceParentId(798)==((1420<<16)|186),10);
   fresh.button(798,6);fresh.until(()->player().getInterfaceManager().getInterfaceParentId(798)!=((1420<<16)|186),10);
   fresh.button(51);fresh.until(()->Native950TutorialIsland.phase(player())==1,15);''')
a='  void button(int c)throws Exception{int h=1420<<16|c;';assert t.count(a)==1;t=t.replace(a,'  void button(int c)throws Exception{button(1420,c);}\n  void button(int face,int c)throws Exception{int h=face<<16|c;')
a='  void npc(NPC n)throws Exception{';assert t.count(a)==1;t=t.replace(a,'''  void walk(int x,int y,boolean minimap)throws Exception{ByteBuf b=Unpooled.buffer(minimap?19:6);b.writeByte(((minimap?78:88)+in.getAsInt())&255);b.writeShort(y);b.writeByte(128);b.writeByte(x+128);b.writeByte(x>>>8);if(minimap)b.writeZero(13);on(()->{channel.writeInbound(b);channel.runPendingTasks();return null;});inputs++;}
'''+a)
p.write_text(t);(r/'tools/tutorial-island/creator-fix/Native950TutorialAdmissionAcceptance.java').write_text(t)
