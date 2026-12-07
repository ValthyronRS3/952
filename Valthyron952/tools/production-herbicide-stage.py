from pathlib import Path
p=Path('game/com/rs/game/player/client/Native950HerbloreBag.java');s=p.read_text(encoding='latin1')
s=s.replace('    public static boolean receiveHarvest(Player p,int herb,int eligible,Item[] allOutput){','''    public static boolean receiveHarvest(Player p,int herb,int eligible,Item[] allOutput){return receiveHarvest(p,herb,eligible,allOutput,null);}
    /** Collector callers can require their settings and source item to remain current after controller callbacks. */
    static boolean receiveHarvest(Player p,int herb,int eligible,Item[] allOutput,java.util.function.BooleanSupplier guard){''')
s=s.replace('if(a==null)return Native950Skilling.giveItems(p,allOutput);','if(a==null)return receiveBackpack(p,allOutput,guard);')
s=s.replace('if(store==0)return Native950Skilling.giveItems(p,allOutput);','if(store==0)return receiveBackpack(p,allOutput,guard);')
before='        save(p,s);return true;\n    }\n    static Native950Containers.Result pickup'
assert before in s
# Scope the new guard to the harvest commit only, without changing fill/withdraw transactions.
a=s.index('    static boolean receiveHarvest(');b=s.index('    static Native950Containers.Result pickup',a)
part=s[a:b].replace('if(!a.current()||!s.unchanged(p)||change.commit().moved==0)','if(!a.current()||!s.unchanged(p)||guard!=null&&!guard.getAsBoolean()||change.commit().moved==0)')
s=s[:a]+part+s[b:]
s=s.replace('    static Native950Containers.Result pickup','''    private static boolean receiveBackpack(Player p,Item[] output,java.util.function.BooleanSupplier guard){
        if(guard==null)return Native950Skilling.giveItems(p,output);
        if(!live(p)||!guard.getAsBoolean())return false;Item[] actual=expanded(Arrays.asList(output));if(actual==null)return false;
        Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(new int[0],new int[0],new int[0],actual);
        for(Item item:output)if(!p.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount()))return false;
        return live(p)&&guard.getAsBoolean()&&change.commit().moved>0;
    }
    static Native950Containers.Result pickup''')
p.write_bytes(s.replace('\n','\r\n').encode('latin1'))
p=Path('tools/production-staged/Native950Herbicide.java');s=p.read_text(encoding='latin1')
s=s.replace('        if(!Native950HerbloreBag.receiveHarvest(p,item.getId(),item.getAmount(),new Item[]{item}))return false;','''        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
        if(!Native950HerbloreBag.receiveHarvest(p,item.getId(),item.getAmount(),new Item[]{item},()->s.unchanged(p)&&origin.matches(p)
                &&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel()
                &&Native950DropCleaners.carried(p,Native950DropCleaners.Kind.HERB)))return false;''')
p.write_bytes(s.replace('\n','\r\n').encode('latin1'))
# Stage the shared cleaner and Farmers' Market modifications from current source.
p=Path('game/com/rs/game/player/client/Native950DropCleaners.java');s=p.read_text(encoding='latin1')
s=s.replace('if (raw == null || raw.length != BYTES || raw[0] != VERSION) return s;','if (raw == null || !Native950Herbicide.validSaved(raw)) return s;')
s=s.replace('    static void store(Player p, int[] s) {','    static void store(Player p, int[] s) {\n        if (Native950Herbicide.saveLegacy(p, s)) return;')
s=s.replace('    static void setSelection(Player p, Kind k, int mask) {','    static void setSelection(Player p, Kind k, int mask) {\n        if (k == Kind.HERB && Native950Herbicide.selectBands(p, mask)) return;')
s=s.replace('        Row r = ROWS.get(item.getId());','        if (Native950HerbloreBag.index(item.getId()) >= 0) return Native950Herbicide.consume(p, item);\n        Row r = ROWS.get(item.getId());')
s=s.replace('        p.getDialogueManager().startDialogue(new Native950DropCleanerDialogue(k));','        if (k == Kind.HERB) { Native950HerbicideUi.open(p); return; }\n        p.getDialogueManager().startDialogue(new Native950DropCleanerDialogue(k));')
s=s.replace('the retail drop-cleaner interface is not bound in this revision, so settings are chosen','bonecrusher/seedicide settings are chosen').replace('per wiki table section (herbs in level bands) through chatbox pages instead of per item.','per wiki table section through chatbox pages. Herbicide now uses native1006 individual choices.')
Path('tools/production-staged/Native950DropCleaners.java').write_bytes(s.replace('\n','\r\n').encode('latin1'))
p=Path('game/com/rs/game/player/client/Native950PofMarket.java');s=p.read_text(encoding='latin1')
s=s.replace('the\r\n * herbicide/seedicide collector upgrades','the\r\n * seedicide collector upgrade').replace('the\n * herbicide/seedicide collector upgrades','the\n * seedicide collector upgrade')
old='        out.add(new Entry("Seedicide", 10000,';assert old in s
s=s.replace(old,'        out.add(new Entry(Native950Herbicide.UPGRADE_NAME, Native950Herbicide.COST, (p, s) -> Native950Herbicide.upgradeRefusal(p), (p, s) -> false));\n'+old)
s=s.replace('    public static String buy(Player p, Native950PofState s, Entry e) {','    public static String buy(Player p, Native950PofState s, Entry e) {\n        if (Native950Herbicide.UPGRADE_NAME.equals(e.label)) return Native950Herbicide.buyUpgrade(p, s);')
Path('tools/production-staged/Native950PofMarket.java').write_bytes(s.replace('\n','\r\n').encode('latin1'))
