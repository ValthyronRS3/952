from pathlib import Path
p=Path('Valthyron952/game/com/rs/game/player/client/Native950ActionBar.java');s=p.read_text();s=s.replace('public static int visualStructure(Player p,Ability a){return a.book==Native950AbilityBook.NECROMANCY?Native950NecromancyAbilityExpansion.visualStructure(p,a):a.struct;}', '''/** CS2 8247/8248 selects these structures from saved unlocks while keeping the same book row. */
    public static int visualStructure(Player p,Ability a){
        if(a.book==Native950AbilityBook.NECROMANCY)return Native950NecromancyAbilityExpansion.visualStructure(p,a);
        if(a.book==1){
            if(a.row==1&&Native950AbilityUnlocks.has(p,"greater_barge"))return 40935;
            if(a.row==4&&Native950AbilityUnlocks.has(p,"greater_flurry"))return 40936;
            if(a.row==10&&Native950AbilityUnlocks.has(p,"greater_fury"))return 40941;
        }else if(a.book==5){
            if(a.row==5&&Native950AbilityUnlocks.has(p,"greater_ricochet"))return 45048;
            if(a.row==10&&Native950AbilityUnlocks.has(p,"greater_deaths_swiftness"))return 46276;
        }else if(a.book==6){
            if(a.row==4&&Native950AbilityUnlocks.has(p,"greater_chain"))return 45046;
            if(a.row==164&&Native950AbilityUnlocks.has(p,"greater_sunshine"))return 46275;
            if(a.row==165&&Native950AbilityUnlocks.has(p,"greater_sonic_wave"))return 47221;
            if(a.row==166&&Native950AbilityUnlocks.has(p,"greater_concentrated_blast"))return 45450;
        }
        return a.struct;
    }''')
s=s.replace('if(a.struct==struct)return remaining(p,a);','if(a.struct==struct||visualStructure(p,a)==struct)return remaining(p,a);')
s=s.replace('if(target>=0&&d.targetSlot()!=-1||source>=0&&(d.sourceSlot()!=-1||slotOfUse(d.sourceComponentId())<0))','if((target>=0&&d.targetSlot()!=-1)||(source>=0&&(d.sourceSlot()!=-1||slotOfUse(d.sourceComponentId())<0)))')
p.write_text(s)
p=Path('Valthyron952/game/com/rs/game/player/client/Native950AbilityBarAcceptance.java');s=p.read_text().replace('"Sanguine offering codex".equals','"Sanguine offering ability codex".equals')
s=s.replace('f.output.clear();Native950AbilityUnlocks.grant(p,"sanguine_offering");Native950AbilityUnlocks.refresh(p);f.drain();', '''check(Native950AbilityUnlocks.handlesItem(63964,"Read"),"codex Read route exists");
            p.getInventory().getItems().set(0,new Item(63964,2));f.output.clear();Native950AbilityUnlocks.read(p,0,63964);f.drain();
            check(Native950AbilityUnlocks.has(p,"sanguine_offering")&&p.getInventory().getItems().get(0).getAmount()==1,"codex consumes exactly one and persists unlock");''')
s=s.replace('f.output.clear();Native950PowersUi.bootstrap(p);f.drain();', '''f.output.clear();Native950AbilityUnlocks.read(p,0,63964);f.drain();
            check(p.getInventory().getItems().get(0).getAmount()==1,"duplicate codex leaves inventory untouched");
            f.output.clear();Native950PowersUi.bootstrap(p);f.drain();''',1)
s=s.replace('check(Native950AbilityBook.byRow(6,265)!=null,"new utility row265 is registered");','''check(Native950AbilityBook.byRow(6,265)!=null,"new utility row265 is registered");
            int[][] variants={{1,1,40935},{1,4,40936},{1,10,40941},{5,5,45048},{5,10,46276},{6,4,45046},{6,164,46275},{6,165,47221},{6,166,45450}};
            String[] unlocks={"greater_barge","greater_flurry","greater_fury","greater_ricochet","greater_deaths_swiftness","greater_chain","greater_sunshine","greater_sonic_wave","greater_concentrated_blast"};
            for(int i=0;i<variants.length;i++){
                int[] v=variants[i];Ability a=Native950AbilityBook.byRow(v[0],v[1]);
                check(Native950ActionBar.visualStructure(p,a)==a.struct,"base icon before codex: "+a.name);
                Native950AbilityUnlocks.grant(p,unlocks[i]);
                check(Native950ActionBar.visualStructure(p,a)==v[2],"upgraded cooldown/queue structure follows client selector: "+a.name);
                route(f,a,v[0]==1?1460:v[0]==5?1452:1461,1,0);
                check(Native950ActionBar.ability(p,0)==a,"upgraded icon retains stable saved book row");
            }''')
# Keep route-only output truthful and useful when independent style work is still in progress.
s=s.replace('System.out.println("PASS ability bar:', 'if(args.length==2){System.out.println("PASS all-book actionbar acceptance: "+checks+" checks, "+actions+" encrypted inputs, "+frames+" decoded frames; all-row drag, codex, greater-icon mapping and full-save relogin.");return;}\n        System.out.println("PASS ability bar:')
p.write_text(s)
