from pathlib import Path
root=Path(__file__).resolve().parents[2]
base=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/dg-recess-stage'
stage.mkdir(exist_ok=True)
def read(n):return (base/n).read_bytes().decode('latin1').replace('\r\n','\n')
def save(n,s):(stage/n).write_bytes(s.replace('\n','\r\n').encode('latin1'))
s=read('Native950DgPuzzleColouredRecess.java')
s=s.replace('start on free tiles of (4..11, 4..11).','start on their recess (25%) or a cardinally adjacent free tile (May 2026 remaster).')
start=s.index('    @Override void open() {');end=s.index('    boolean occupied(',start)
s=s[:start]+'''    @Override void open() {
        final int[][] directions={{-1,0},{0,1},{1,0},{0,-1}};
        for (int i=0;i<4;i++) {
            int tx=RECESS[i][0],ty=RECESS[i][1];
            if (random().nextInt(4)!=0) {
                int first=random().nextInt(4);boolean found=false;
                for(int n=0;n<4;n++) {
                    int[] d=directions[(first+n)%4];WorldTile t=tile(tx+d[0],ty+d[1]);
                    if(!World.isFloorFree(0,t.getX(),t.getY())||occupied(t))continue;
                    tx+=d[0];ty+=d[1];found=true;break;
                }
                if(!found)throw new IllegalStateException("No adjacent recess tile in the verified room");
            }
            blocks[i]=spawnNpc(BLOCK[theme],tx,ty);
        }
    }
'''+s[end:]
start=s.index('    @Override boolean claimsObject(');end=s.index('    @Override boolean claimsNpc(',start)
s=s[:start]+'''    @Override boolean claimsObject(WorldObject o, int option) { return o.getId()==SHELVES[theme]&&option>=1&&option<=5; }
    final class Source {
        final Player player;final WorldObject shelves;final WorldTile origin;final Object channel,controller,action;
        Source(Player p,WorldObject o){player=p;shelves=o;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();action=p.getActionManager().getAction();}
        boolean current(){Player p=player;return Native950QuestExchange.ready(p)&&!f.ended&&Native950DgFloor.of(p)==f&&inRoom(p)
                &&origin.matches(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()
                &&action==p.getActionManager().getAction()&&World.getObjectWithType(shelves,shelves.getType())==shelves
                &&Native950Mining.inReach(p,shelves)&&!p.getInterfaceManager().containsInterfaceAtParent(1477,736);}
    }
    @Override void object(Player p,WorldObject o,int option) {
        final Source source=new Source(p,o);if(!source.current())return;
        if(option>=2&&option<=5){mix(source,option-2);return;}
        p.getDialogueManager().startDialogue(new Dialogue(){
            @Override public void start(){sendOptionsDialogue("Mix which liquid?","Blue.","Green.","Yellow.","Violet.","All.");}
            @Override public void run(int face,int button){
                if(p.getDialogueManager().getDialogue()!=this)return;
                end();if(face!=1188||!source.current())return;
                int row=button==OPTION_1?0:button==OPTION_2?1:button==OPTION_3?2:button==OPTION_4?3:button==OPTION_5?4:-1;
                if(row==4){for(int c=0;c<VIALS.length&&source.current();c++)if(!p.getInventory().containsItem(VIALS[c],1))mix(source,c);}
                else if(row>=0)mix(source,row);
            }
            @Override public void finish(){}
        });
    }
    void mix(Source source,int colour){
        if(colour<0||colour>=VIALS.length||!source.current())return;Player p=source.player;
        String need=need(p,Skills.HERBLORE,"mix this liquid");
        if(need!=null){p.sendMessage(need);return;}
        if(!p.getInventory().hasFreeSlots()){p.sendMessage("You need a free backpack slot for the vial.");return;}
        p.setNextAnimation(new Animation(832));
        if(random().nextInt(5)==0){p.sendMessage("The vial reacts explosively as you pick it up.");hurt(p,0.25);return;}
        Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(VIALS[colour],1)},
                (java.util.function.IntSupplier)()->0,()->source.current()&&has(p,Skills.HERBLORE),()->xp(p,Skills.HERBLORE));
    }

'''+s[end:]
save('Native950DgPuzzleColouredRecess.java',s)
s=read('Native950DgPuzzleSolvers.java')
anchor='''        for (int k = 0; k < 4; k++) {
            final int kk = k;
            WorldTile target = z.tile(Native950DgPuzzleColouredRecess.RECESS[k][0], Native950DgPuzzleColouredRecess.RECESS[k][1]);'''
assert s.count(anchor)==1
s=s.replace(anchor,'''        for(int k=0;k<4;k++){
            int[] at=z.template(z.blocks[k]);int[] target=Native950DgPuzzleColouredRecess.RECESS[k];
            check(Math.abs(at[0]-target[0])+Math.abs(at[1]-target[1])<=1,"Remastered block "+k+" starts on or directly beside its recess");
        }
'''+anchor)
anchor='''        for (int k = 0; k < 4; k++) for (int tries = 0; tries < 6 && a.amount(Native950DgPuzzleColouredRecess.VIALS[k]) == 0; tries++) click(a, f, shelves, 2 + k);'''
assert s.count(anchor)==1
s=s.replace(anchor,'''        java.util.Random previous=z.random;z.random=new java.util.Random(){@Override public int nextInt(int bound){return bound-1;}};
        click(a,f,shelves,2);
        check(a.amount(Native950DgPuzzleColouredRecess.VIALS[0])==1,"Original Mix Blue object option supplies one blue vial");
        int fillers=0;for(com.rs.game.item.Item item:p.getInventory().items.getItems())if(item==null)fillers++;
        fillers--;a.give(Native950DgPuzzleFishingFerret.RAW,fillers);
        click(a,f,shelves,1);reply(a,4);
        check(a.amount(19869)==1&&a.amount(19871)==1&&a.amount(19873)==0&&a.amount(19875)==0,"All fills the one remaining backpack slot without losing existing colours: "+a.amount(19869)+"/"+a.amount(19871)+"/"+a.amount(19873)+"/"+a.amount(19875)+" "+a.messages());
        p.getInventory().deleteItem(Native950DgPuzzleFishingFerret.RAW,fillers);
        click(a,f,shelves,1);check(p.getDialogueManager().hasDialogue(),"Original Mix Liquid option opens colour choices");
        reply(a,4);
        for(int k=0;k<4;k++)check(a.amount(Native950DgPuzzleColouredRecess.VIALS[k])==1,"All supplies missing colour "+k+" without duplicating the held blue vial");
        click(a,f,shelves,1);reply(a,4);
        check(a.amount(Native950DgPuzzleColouredRecess.VIALS[0])==1&&a.amount(Native950DgPuzzleColouredRecess.VIALS[3])==1,"Repeated All does not duplicate existing vials");
        int vialCount=p.getInventory().getItems().getNumberOf(19869);
        click(a,f,shelves,1);WorldTile old=new WorldTile(p);a.move(old.transform(1,0,0));safe(p,1);reply(a,0);
        check(a.amount(19869)==vialCount,"Moving after opening Mix Liquid cancels its shelf claim");
        for(int mode=0;mode<6;mode++){
            final int policy=mode;final WorldObject original=shelves;final WorldTile before=new WorldTile(old);
            int beforeXp=(int)p.getSkills().getXp(Skills.HERBLORE),beforeVials=a.amount(19869),beforeLevel=p.getSkills().getLevel(Skills.HERBLORE);
            p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){
                public void start(){}
                public boolean canAddInventoryItem(int id,int amount){
                    if(id!=19869)return true;
                    if(policy==0)return false;
                    if(policy==1)player.setLocation(before.transform(2,0,0));
                    if(policy==2)World.spawnObject(new WorldObject(original.getId(),original.getType(),original.getRotation(),original));
                    if(policy==3)player.getSkills().set(Skills.HERBLORE,0);
                    if(policy==4)player.getInterfaceManager().registerNativeOpen(1243,1477,736);
                    if(policy==5){int slot=player.getInventory().items.lookupSlot(19869);player.getInventory().items.set(slot,new com.rs.game.item.Item(19869));}
                    return true;
                }
            });
            click(a,f,shelves,2);
            check(a.amount(19869)==beforeVials&&(int)p.getSkills().getXp(Skills.HERBLORE)==beforeXp,"Mix callback refusal or context replacement preserves vial and XP mode"+mode);
            p.getControlerManager().removeControlerWithoutCheck();p.getSkills().set(Skills.HERBLORE,beforeLevel);
            p.getInterfaceManager().unregisterNativeOpen(1243);World.spawnObject(original);a.move(old);safe(p,2);
        }
        z.random=previous;''')
save('Native950DgPuzzleSolvers.java',s)
print('Staged remastered coloured recess placement, Mix All and exact shelf claims')
