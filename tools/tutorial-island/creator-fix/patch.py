from pathlib import Path
import json,hashlib
r=Path(r'C:\Users\developer\Desktop\950RevTest');base=r/'Valthyron952/game/com/rs/game/player/client';back=r/'backups/skills-authenticity-20260929/support/Valthyron952/game/com/rs/game/player/client';rows=[]
for name in ('Native950Session.java','Native950TutorialIsland.java'):
 p=base/name;b=p.read_bytes();back.mkdir(parents=True,exist_ok=True)
 if not (back/name).exists():(back/name).write_bytes(b)
 (r/'tools/tutorial-island/creator-fix'/('before-'+name)).write_bytes(b)
 t=b.decode('latin1')
 if name=='Native950Session.java':
  a='    private void route(WalkRequest request) {';assert t.count(a)==1;t=t.replace(a,a+'\r\n        // Ground and minimap packets bypass Interactions.handle; the appearance owner must gate them here.\r\n        if(Native950TutorialIsland.phase(player)==Native950TutorialIsland.APPEARANCE){rejectedWalks++;return;}')
 else:
  a='  if(phase(p)==APPEARANCE){if(!Native950TutorialAppearance.isOpen(p))';assert t.count(a)==1;t=t.replace(a,'  if(phase(p)==APPEARANCE){p.setRouteEvent(null);p.resetWalkSteps();Native950TutorialAppearance.tick(p);if(!Native950TutorialAppearance.isOpen(p))')
 out=t.replace('\r\n','\n').replace('\n','\r\n').encode('latin1');p.write_bytes(out);rows.append({'file':str(p.relative_to(r)),'before':hashlib.sha256(b).hexdigest(),'after':hashlib.sha256(out).hexdigest()})
p=base/'Native950TutorialAdmissionAcceptance.java';b=p.read_bytes();out=(r/'tools/tutorial-island/Native950TutorialAdmissionAcceptance.java').read_bytes();p.write_bytes(out);rows.append({'file':str(p.relative_to(r)),'before':hashlib.sha256(b).hexdigest(),'after':hashlib.sha256(out).hexdigest()});(r/'tools/tutorial-island/creator-fix/manifest.json').write_text(json.dumps(rows,indent=2))
print('published Session walk gate and Island stale creator recovery')
