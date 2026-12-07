from pathlib import Path
p=Path('tools/tutorial-island/Native950TutorialAdmissionAcceptance.java');t=p.read_text();a='  Native950Save old;';assert t.count(a)==1;t=t.replace(a,'''  try(Login interrupted=new Login(saves,"ti_stuck",true)){on(()->{Player p=player();p.setLocation(new WorldTile(3799,4259,0));World.updateEntityRegion(p);ok(Native950TutorialIsland.phase(p)==0,"interrupted creator stays pending");return null;});}
  Native950Save pending=saves.load("ti_stuck");ok(pending.x()==3799&&pending.skillProgress().features().get(221)[1]==0,"old stuck location and pending phase saved");
  try(Login recovered=new Login(saves,"ti_stuck",false)){on(()->{Player p=player();Native950TutorialAppearance.State s=Native950TutorialAppearance.view(p);ok(p.getX()==3799&&s!=null&&s.origin.matches(p)&&Native950TutorialIsland.phase(p)==0,"pending creator resumes at saved location without reset");ok(p.getBank().bankTabs[0][0].getAmount()==25,"pending relog preserves original bank25");return null;});
   recovered.button(58);recovered.until(()->player().getInterfaceManager().getInterfaceParentId(798)==((1420<<16)|186),10);recovered.button(798,6);recovered.until(()->player().getInterfaceManager().getInterfaceParentId(798)!=((1420<<16)|186),10);recovered.button(51);recovered.until(()->Native950TutorialIsland.phase(player())==1,15);
  }
'''+a);p.write_text(t);Path('tools/tutorial-island/creator-fix/Native950TutorialAdmissionAcceptance.java').write_text(t);Path('Valthyron952/game/com/rs/game/player/client/Native950TutorialAdmissionAcceptance.java').write_bytes(t.replace('\r\n','\n').replace('\n','\r\n').encode('latin1'))
import json
p=Path('protocol-analysis/950-native.json');j=json.loads(p.read_text());print('950 keys',list(j)[:12]);
