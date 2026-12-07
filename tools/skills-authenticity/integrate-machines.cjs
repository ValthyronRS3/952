const fs=require('fs'),base='Valthyron952/game/com/rs/game/player/client/';
function edit(f,fn){let s=fs.readFileSync(base+f,'latin1'),crlf=s.includes('\r\n');s=fn(s.replace(/\r\n/g,'\n'));fs.writeFileSync(base+f,crlf?s.replace(/\n/g,'\r\n'):s,'latin1');}
function rep(s,a,b){if(!s.includes(a))throw Error('Missing '+a);return s.replace(a,b);}
edit('Native950InventionMachines.java',s=>{
 const start=s.indexOf(' * <p>APPROXIMATION:');const end=s.indexOf('\n */',start);
 s=s.slice(0,start)+' * <p>Build and Manage use the native1901/1902 interfaces. Fort workshop power is included.\n * Machine state is saved in feature tag78; interface quantities never own economic state.'+s.slice(end);
 s=rep(s,'    public static int deposit(Player p, int hotspot, int id) {','    public static int deposit(Player p, int hotspot, int id) { return deposit(p,hotspot,id,Integer.MAX_VALUE); }\n\n    public static int deposit(Player p, int hotspot, int id, int wanted) {\n        if(wanted<=0)return 0;');
 s=rep(s,'        int held = p.getInventory().getAmountOf(id);','        int held = Math.min(wanted,p.getInventory().getAmountOf(id));');
 const a=s.indexOf('        // Secondary ingredients share');const b=s.indexOf('        Item sample = null;',a);
 s=s.slice(0,a)+`        // A secondary has the machine's input capacity multiplied by its per-item requirement.
        int secondary=Native950Invention.baseItem(id),cap=secondaryCap(t,secondary);
        if(cap>0){
            int amount=Math.min(held,Math.max(0,cap-secondaryAmount(m,secondary)));
            if(amount<=0){p.sendMessage("The machine cannot hold any more of that ingredient.");return 0;}
            State next=decode(encode(s));setSecondary(next.hotspots[hotspot],secondary,secondaryAmount(m,secondary)+amount);
            return transfer(p,s,next,new Item[]{new Item(id,amount)},new Item[0])?amount:0;
        }
`+s.slice(b);
 s=rep(s,`        if (!Native950Skilling.exchange(p, new Item[]{new Item(id, amount)}, new Item[0])) return 0;
        m.inId[slot] = base; m.inAmount[slot] += amount; m.finishedNotified = false;
        save(p, s);
        return amount;`,`        State next=decode(encode(s));Machine target=next.hotspots[hotspot];
        target.inId[slot]=base;target.inAmount[slot]+=amount;target.finishedNotified=false;
        return transfer(p,s,next,new Item[]{new Item(id,amount)},new Item[0])?amount:0;`);
 const c=s.indexOf('    /** Withdraw the unprocessed inputs');const d=s.indexOf('    static int noted(',c);
 s=s.slice(0,c)+`    /** Native input grid quantities, returned as notes when possible. */
    public static int withdrawInput(Player p,int hotspot,int slot){return withdrawInput(p,hotspot,slot,Integer.MAX_VALUE);}
    static int withdrawInput(Player p,int hotspot,int slot,int wanted){
        State s=state(p);if(hotspot<0||hotspot>=6||slot<0||slot>=3||wanted<=0)return 0;
        Machine m=s.hotspots[hotspot];if(m.type==null||m.inAmount[slot]<=0)return 0;
        int amount=Math.min(wanted,m.inAmount[slot]),id=noted(m.inId[slot]);
        State next=decode(encode(s));Machine target=next.hotspots[hotspot];target.inAmount[slot]-=amount;
        if(target.inAmount[slot]==0)target.inId[slot]=-1;
        return transfer(p,s,next,new Item[0],new Item[]{new Item(id,amount)})?amount:0;
    }
    static int secondaryCap(Type t,int id){
        if(t==null)return 0;
        if(t.family==Family.POTION&&id==VIAL||t.family==Family.ALCH&&id==NATURE)return t.capacity;
        return t.family==Family.ALCH&&t.tier==1&&id==FIRE?t.capacity*5:0;
    }
    static int secondaryAmount(Machine m,int id){return id==VIAL?m.vials:id==NATURE?m.nature:id==FIRE?m.fire:0;}
    static void setSecondary(Machine m,int id,int n){if(id==VIAL)m.vials=n;else if(id==NATURE)m.nature=n;else if(id==FIRE)m.fire=n;}
    static int withdrawSecondary(Player p,int hotspot,int id,int wanted){
        State s=state(p);if(hotspot<0||hotspot>=6||wanted<=0)return 0;Machine m=s.hotspots[hotspot];
        if(m.type==null||secondaryCap(m.type,id)==0)return 0;
        int amount=Math.min(wanted,secondaryAmount(m,id));if(amount<=0)return 0;
        State next=decode(encode(s));setSecondary(next.hotspots[hotspot],id,secondaryAmount(m,id)-amount);
        return transfer(p,s,next,new Item[0],new Item[]{new Item(noted(id),amount)})?amount:0;
    }
    static int withdrawOutput(Player p,int hotspot,int slot,int wanted){
        State s=state(p);if(hotspot<0||hotspot>=6||slot<0||slot>=3||wanted<=0)return 0;
        Machine m=s.hotspots[hotspot];if(m.type==null)return 0;
        if(m.type.family==Family.DISASSEMBLER&&slot==0)return withdrawProducts(p,hotspot);
        int amount=Math.min(wanted,m.outAmount[slot]);if(amount<=0)return 0;
        int id=noted(m.outId[slot]);State next=decode(encode(s));Machine target=next.hotspots[hotspot];
        target.outAmount[slot]-=amount;if(target.outAmount[slot]==0)target.outId[slot]=-1;
        return transfer(p,s,next,new Item[0],new Item[]{new Item(id,amount)})?amount:0;
    }
    /** Preflight saved custody before moving physical items; preserve live state references after success. */
    static boolean transfer(Player p,State current,State next,Item[] take,Item[] give){
        Native950FeatureState saved;
        try{saved=Native950FeatureState.stored(p).with(TAG,encode(next));}
        catch(IllegalArgumentException full){p.sendMessage("Your machine contents could not be saved.");return false;}
        if(!Native950Skilling.exchange(p,take,give))return false;
        current.generator=next.generator;current.charge=next.charge;current.lastHour=next.lastHour;
        for(int h=0;h<6;h++){
            Machine m=current.hotspots[h],n=next.hotspots[h];m.type=n.type;m.vials=n.vials;m.fire=n.fire;m.nature=n.nature;
            m.finishedNotified=n.finishedNotified;
            System.arraycopy(n.inId,0,m.inId,0,3);System.arraycopy(n.inAmount,0,m.inAmount,0,3);
            System.arraycopy(n.outId,0,m.outId,0,3);System.arraycopy(n.outAmount,0,m.outAmount,0,3);
            System.arraycopy(n.materials,0,m.materials,0,m.materials.length);
        }
        saved.commit(p);return true;
    }

`+s.slice(d);
 s=rep(s,'            if (s.generator == 0) { buildGenerator(p); return; }','            if (s.generator == 0) { Native950InventionMachineUi.openBuild(p,o,-1); return; }');
 s=rep(s,'                case 4: buildGenerator(p); return;','                case 4: Native950InventionMachineUi.openBuild(p,o,-1); return;');
 s=rep(s,'        if (m.type == null) { openBuild(p, h); return; }','        if (m.type == null) { Native950InventionMachineUi.openBuild(p,o,h); return; }');
 s=rep(s,'            case 1: openManage(p, h); return;','            case 1: Native950InventionMachineUi.openManage(p,o,h); return;');
 s=rep(s,'            case 4: openModify(p, h); return;','            case 4: Native950InventionMachineUi.openBuild(p,o,h); return;');
 return s;
});
edit('Native950InventionScreens.java',s=>{
 s=rep(s,'        Native950InventionSiphonUi.close(p);','        Native950InventionMachineUi.close(p);\n        Native950InventionSiphonUi.close(p);');
 s=rep(s,'        return Native950InventionSiphonUi.handle(p,a)','        return Native950InventionMachineUi.handle(p,a) || Native950InventionSiphonUi.handle(p,a)');
 s=rep(s,'        Native950InventionMachines.tick(p);','        Native950InventionMachines.tick(p);\n        Native950InventionMachineUi.tick(p);');return s;
});
console.log('Machine quantity transactions and native screen routing integrated.');
