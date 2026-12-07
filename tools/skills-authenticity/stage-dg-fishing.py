from pathlib import Path
root=Path(__file__).resolve().parents[2]
base=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/dg-fishing-stage'
stage.mkdir(exist_ok=True)
def read(n):return (base/n).read_bytes().decode('latin1').replace('\r\n','\n')
def save(n,s):(stage/n).write_bytes(s.replace('\n','\r\n').encode('latin1'))
s=read('Native950DgPuzzleFishingFerret.java')
s=s.replace('import com.rs.game.player.Skills;','import com.rs.game.player.Skills;\nimport com.rs.game.player.actions.Action;')
s=s.replace('"Only the first three vile fish give Fishing experience";', 'the May 2026 patch limits Fishing XP to the first catch and makes fishing repeat;')
s=s.replace('    int falling, catches;','''    int falling, catches;
    final java.util.Map<Player,Boolean> rewarded=new java.util.IdentityHashMap<Player,Boolean>();''')
start=s.index('    @Override void object(Player p, WorldObject o, int option) {');end=s.index('    @Override boolean claimsItemOnObject(',start)
s=s[:start]+'''    final class Source {
        final Player player;final WorldObject object;final WorldTile origin;final Object channel,controller;final Native950Containers containers;
        Source(Player p,WorldObject o){player=p;object=o;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();containers=Native950Skilling.containers(p);}
        boolean current(){Player p=player;return Native950QuestExchange.ready(p)&&!f.ended&&Native950DgFloor.of(p)==f&&inRoom(p)
                &&origin.matches(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()
                &&containers!=null&&containers==Native950Skilling.containers(p)&&containers.ownsInventory(p)
                &&World.getObjectWithType(object,object.getType())==object&&Native950Mining.inReach(p,object)
                &&!p.getDialogueManager().hasDialogue()&&!p.getInterfaceManager().containsInterfaceAtParent(1477,736);}
    }
    @Override void object(Player p,WorldObject o,int option){
        if(o.getId()==FIRE){cook(p,o,p.getInventory().getItems().getThisItemSlot(RAW));return;}
        Source source=new Source(p,o);if(!source.current())return;
        p.getActionManager().setAction(new Fishing(source));
    }
    final class Fishing extends Action {
        final Source source;
        Fishing(Source source){this.source=source;}
        boolean eligible(Player p,boolean feedback){
            if(p!=source.player||!source.current())return false;
            String refusal=need(p,Skills.FISHING,"catch a raw vile fish");
            if(refusal==null&&!Native950QuestExchange.ordinaryHeld(p,FEATHER,1))refusal="You need some feathers to fish here.";
            if(refusal==null&&!p.getInventory().hasFreeSlots())refusal="You need a free backpack slot for the fish.";
            if(refusal!=null&&feedback)p.sendMessage(refusal);
            return refusal==null;
        }
        @Override public boolean start(Player p){if(!eligible(p,true))return false;p.setNextAnimation(new Animation(622));setActionDelay(p,1);return true;}
        @Override public boolean process(Player p){return eligible(p,false);}
        @Override public int processWithDelay(Player p){
            if(!process(p))return -1;
            p.setNextAnimation(new Animation(622));
            if(random().nextInt(8)==0){p.sendMessage("You have a hilarious fishing accident that one day you'll tell your grandchildren about.");hurt(p,0.3);return 1;}
            boolean success=Native950QuestExchange.exchange(p,new Item[]{new Item(FEATHER,1)},new Item[]{new Item(RAW,1)},
                    (java.util.function.IntSupplier)()->catches,()->p.getActionManager().getAction()==this&&process(p),()->{
                        catches++;
                        if(rewarded.put(p,Boolean.TRUE)==null){double experience=requirement(Skills.FISHING)*5+10;p.getSkills().addXp(Skills.FISHING,experience);p.getSkills().addXp(Skills.DUNGEONEERING,experience*0.1);}
                    });
            if(!success)return p.getActionManager().getAction()==this?-1:0;
            p.sendMessage("You catch a fish. By Jove, it smells bad!");return 1;
        }
        @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));}
    }
'''+s[end:]
s=s.replace('if (itemId == RAW) cook(p, slot);','if (itemId == RAW) cook(p, o, slot);')
start=s.index('    void cook(Player p, int slot) {');end=s.index('    // ------------------------------------------------------------------ throwing',start)
s=s[:start]+'''    void cook(Player p,WorldObject fire,int slot){
        Item raw=slot<0?null:p.getInventory().getItem(slot);
        if(raw==null||raw.getId()!=RAW){p.sendMessage("You have no raw vile fish to cook.");return;}
        Source source=new Source(p,fire);Object action=p.getActionManager().getAction();if(!source.current())return;
        String refusal=need(p,Skills.COOKING,"cook a raw vile fish");if(refusal!=null){p.sendMessage(refusal);return;}
        int shortfall=Math.max(0,requirement(Skills.COOKING)+20-p.getSkills().getLevel(Skills.COOKING));
        boolean burned=shortfall>0&&random().nextInt(100)>=55-shortfall;
        if(!Native950QuestExchange.exchangeSlot(p,slot,RAW,burned?new Item[0]:new Item[]{new Item(VILE,1)},
                (java.util.function.IntSupplier)()->0,()->source.current()&&p.getActionManager().getAction()==action&&has(p,Skills.COOKING),()->{
                    if(!burned){p.getSkills().addXp(Skills.COOKING,1);p.getSkills().addXp(Skills.DUNGEONEERING,0.1);}
                }))return;
        p.setNextAnimation(new Animation(897));p.lock(2);
        p.sendMessage(burned?"You burn the fish so spectacularly there is nothing left of it.":"You successfully cook the vile fish.");
    }

'''+s[end:]
save('Native950DgPuzzleFishingFerret.java',s)
s=read('Native950DgPuzzleSolvers.java')
anchor='''        for (int i = 0; i < 12 && a.amount(Native950DgPuzzleFishingFerret.RAW) < 4; i++) click(a, f, spot, 1);
        check(a.amount(Native950DgPuzzleFishingFerret.RAW) >= 4 && p.getSkills().getXp(Skills.FISHING) > fishing, "raw vile fish are caught at the fishing spot");'''
assert s.count(anchor)==1
s=s.replace(anchor,'''        java.util.Random fishingRandom=z.random;z.random=new java.util.Random(){@Override public int nextInt(int bound){return bound==8?1:0;}};
        click(a,f,spot,1);
        for(int i=0;i<20&&a.amount(Native950DgPuzzleFishingFerret.RAW)<4;i++)safe(p,1);
        check(a.amount(Native950DgPuzzleFishingFerret.RAW)>=4,"One native Fish click repeats until at least four catches");
        check(p.getSkills().getXp(Skills.FISHING)==fishing+z.requirement(Skills.FISHING)*5+10,"Only the first successful catch pays Fishing XP (May11 original patch)");
        int caught=a.amount(Native950DgPuzzleFishingFerret.RAW),feathers=a.amount(Native950DgPuzzleFishingFerret.FEATHER);
        a.move(new WorldTile(p).transform(1,0,0));safe(p,5);
        check(a.amount(Native950DgPuzzleFishingFerret.RAW)==caught&&a.amount(Native950DgPuzzleFishingFerret.FEATHER)==feathers,"Walking stops the repeated action without an extra catch or feather debit");''')
anchor='''        check(a.amount(Native950DgPuzzleFishingFerret.VILE) >= 6 && p.getSkills().getXp(Skills.COOKING) > cooking, "the raw fish are cooked on the fire (burnt ones are lost)");'''
assert s.count(anchor)==1
s=s.replace(anchor,'''        check(a.amount(Native950DgPuzzleFishingFerret.VILE)>=6&&p.getSkills().getXp(Skills.COOKING)==cooking+a.amount(Native950DgPuzzleFishingFerret.VILE),"Each cooked vile fish pays exactly one Cooking XP, including after four successes");
        check(p.getSkills().getXp(Skills.FISHING)==fishing+z.requirement(Skills.FISHING)*5+10,"Stopping and restarting fishing cannot repeat its first-catch reward");
        z.random=fishingRandom;''')
save('Native950DgPuzzleSolvers.java',s)
s=read('Native950DgPass2Acceptance.java')
anchor='            if (only.isEmpty() || only.contains("drops")) drops();'
assert s.count(anchor)==1
s=s.replace(anchor,'            if (only.contains("fishingguard")) Native950DgFishingRemasterAcceptance.party(w,a,b);\n'+anchor)
save('Native950DgPass2Acceptance.java',s)
print('Staged repeated fishing, first-catch XP and one-XP atomic vile cooking')
