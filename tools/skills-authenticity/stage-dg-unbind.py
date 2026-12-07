from pathlib import Path
root=Path(__file__).resolve().parents[2]
base=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/dg-unbind-stage'
stage.mkdir(exist_ok=True)
def read(name):return (base/name).read_bytes().decode('latin1').replace('\r\n','\n')
def save(name,s):(stage/name).write_bytes(s.replace('\n','\r\n').encode('latin1'))
s=read('Native950DestroyPrompt.java')
s=s.replace('    private static volatile boolean verified;','''    private static volatile boolean verified;
    private java.util.function.BooleanSupplier customGuard;
    private Runnable customCommit;
    static Native950DestroyPrompt shared(Player p) {
        return p==null||p.getInterfaceManager()==null?null:p.getInterfaceManager().getNative950DestroyPrompt();
    }''',1)
s=s.replace('        this.verifier = Objects.requireNonNull(verifier, "verifier");','''        this.verifier = Objects.requireNonNull(verifier, "verifier");
        if(player.getInterfaceManager()!=null)player.getInterfaceManager().setNative950DestroyPrompt(this);''',1)
anchor='    /** Render the confirmation. A cache mismatch must refuse before anything is written. */'
s=s.replace(anchor,'''    /** Reuse the original destroy presentation for a saved bind, with a separate guarded commit. */
    void openGuarded(int id, String name, String message, java.util.function.BooleanSupplier guard, Runnable commit) {
        Objects.requireNonNull(guard); Objects.requireNonNull(commit);
        if (!guard.getAsBoolean()) return;
        open(new Native950InventoryDestroy.Plan(-1,id,name,message,1,false,null));
        customGuard=guard; customCommit=commit;
    }

'''+anchor,1)
s=s.replace('''        close();
        if (component == NO) return true;
        committer.commit(plan, component == ALL);''','''        java.util.function.BooleanSupplier guard=customGuard; Runnable commit=customCommit;
        boolean current=guard==null||guard.getAsBoolean();
        close();
        if (component == NO) return true;
        if (commit!=null) { if(current&&guard.getAsBoolean())commit.run(); }
        else committer.commit(plan, component == ALL);''',1)
s=s.replace('''        if (pending == null) return;
        if (!player.isActive()''','''        if (pending == null) return;
        if (customGuard!=null&&!customGuard.getAsBoolean()) { close();return; }
        if (!player.isActive()''',1)
s=s.replace('''        pending = null;
        if (player.getInterfaceManager() == null) return;''','''        pending = null; customGuard=null; customCommit=null;
        if (player.getInterfaceManager() == null) return;''',1)
save('Native950DestroyPrompt.java',s)
s=(root/'Valthyron952/content/com/rs/game/player/content/InterfaceManager.java').read_bytes().decode('latin1').replace('\r\n','\n')
anchor='    private com.rs.game.player.client.Native950ProductionMenu native950ProductionMenu;'
assert s.count(anchor)==1
s=s.replace(anchor,anchor+'''
    private com.rs.game.player.client.Native950DestroyPrompt native950DestroyPrompt;
    public void setNative950DestroyPrompt(com.rs.game.player.client.Native950DestroyPrompt prompt) {
        native950DestroyPrompt=java.util.Objects.requireNonNull(prompt,"prompt");
    }
    public com.rs.game.player.client.Native950DestroyPrompt getNative950DestroyPrompt() { return native950DestroyPrompt; }
''',1)
save('InterfaceManager.java',s)
s=read('Native950DgBinds.java')
start=s.index(' static void confirmDestroy(');end=s.index('\n static boolean destroy(',start)
s=s[:start]+' static void confirmDestroy(Player p,int id){Native950DgUnbindUi.open(p,id);}\n'+s[end:]
save('Native950DgBinds.java',s)
s=read('Native950DgRewardsAcceptance.java')
s=s.replace('static void reply(Native950BossSeamAcceptance.Client a,int c){Native950BAraxxorAcceptance.reply(a,c);tick(1);}',
'''static void reply(Native950BossSeamAcceptance.Client a,int c){io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(6);b.writeInt((1183<<16)|c);b.writeByte(255);b.writeByte(127);a.send(101,b);tick(1);}''',1)
s=s.replace('trash(a,61177);reply(a,13);','trash(a,61177);reply(a,8);',1)
s=s.replace('trash(a,61177);reply(a,8);check(Native950DgRewardState.read(p).pool[0]==0',
'''Native950DgUnbindUiAcceptance.cases(a,61177);trash(a,61177);reply(a,7);check(Native950DgRewardState.read(p).pool[0]==0''',1)
s=s.replace('check(a.player.getDialogueManager().hasDialogue(),"encrypted pool-to-bin drag opens permanent-destroy confirmation");',
'''check(Native950DestroyPrompt.shared(a.player).isOpen()&&a.player.getInterfaceManager().getInterfaceParentId(1183)==((1477<<16)|751)&&!a.player.getDialogueManager().hasDialogue(),"encrypted pool-to-bin drag opens original1183 destroy prompt");''',1)
save('Native950DgRewardsAcceptance.java',s)
print('Staged original destroy prompt reuse and bound-item confirmation delegation')
