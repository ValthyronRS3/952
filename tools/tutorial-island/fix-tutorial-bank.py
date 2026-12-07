from pathlib import Path
r=Path(r'C:\Users\developer\Desktop\950RevTest');base=r/'Valthyron952/game/com/rs/game/player/client'
def w(p,t):p.write_bytes(t.replace('\r\n','\n').replace('\n','\r\n').encode('latin1'))
p=base/'Native950Session.java';t=p.read_text(encoding='latin1');a='    void ready(Native950Frames encoder) {';assert t.count(a)==1;t=t.replace(a,'''    /** Called only for the authenticated saved-null Tutorial Island admission, before its first checkpoint. */
    void initializeTutorialBank() {
        if(ready||closed||lastSaved!=null||saveStore==null||interactions==null
                ||Native950TutorialIsland.phase(player)!=Native950TutorialIsland.APPEARANCE
                ||player.getBank().bankTabs.length!=1||player.getBank().bankTabs[0].length!=0)
            throw new IllegalStateException("Tutorial bank requires a fresh, empty persistent profile");
        player.getBank().bankTabs=new com.rs.game.item.Item[][]{{new com.rs.game.item.Item(995,25)}};
    }

'''+a);w(p,t)
p=base/'Native950World.java';t=p.read_text(encoding='latin1');a='            attached = session;';assert t.count(a)==1;t=t.replace(a,'            if (newTutorialAccount) session.initializeTutorialBank();\n'+a);w(p,t)
p=r/'tools/tutorial-island/Native950TutorialAdmissionAcceptance.java';t=p.read_text();a='ok(p.getMoneyPouchValue()==0,"zero money pouch");';assert t.count(a)==1;t=t.replace(a,a+'ok(p.getBank().bankTabs.length==1&&p.getBank().bankTabs[0].length==1&&p.getBank().bankTabs[0][0].getId()==995&&p.getBank().bankTabs[0][0].getAmount()==25,"authentic25 banked coins");');t=t.replace('"first durable checkpoint enrolls before client control");','"first durable checkpoint enrolls before client control");ok(Arrays.equals(initial.bankIds(),new int[]{995})&&Arrays.equals(initial.bankAmounts(),new int[]{25}),"25 bank coins saved before first control");');t=t.replace('"tagged profile resumes through ordinary attach");','"tagged profile resumes through ordinary attach");ok(p.getBank().bankTabs[0].length==1&&p.getBank().bankTabs[0][0].getAmount()==25,"resume does not duplicate bank grant");');w(p,t);w(base/p.name,t)
for name in ('Native950Session.java','Native950World.java'):(r/'tools/tutorial-island/admission-stage/Valthyron952/game/com/rs/game/player/client'/name).write_bytes((base/name).read_bytes())
print('published scoped fresh-only bank25 grant and three actual admission assertions')
