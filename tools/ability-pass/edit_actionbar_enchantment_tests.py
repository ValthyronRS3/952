from pathlib import Path
p=Path('Valthyron952/game/com/rs/game/player/client/Native950AbilityBarAcceptance.java');s=p.read_text().replace('allBookRoutes();persistence();','allBookRoutes();enchantments();persistence();').replace('registry();allBookRoutes();bar();persistence();','registry();allBookRoutes();enchantments();bar();persistence();')
s=s.replace('            int[][] variants={{1,1,40935}', '''            p.getSkills().setXp(Skills.ATTACK,Skills.getXPForLevel(Skills.ATTACK,99));p.getSkills().set(Skills.ATTACK,99);
            f.equip(3,1277);for(int i=0;i<4;i++)Native950OffensiveAbilities.basicAttackBloodlust(p);
            check(Native950ActionBar.visualStructure(p,Native950AbilityBook.byRow(1,4))==52782,"base Flurry selects its empowered cache structure at four Bloodlust");
            Native950OffensiveAbilities.reset(p,true);
            int[][] variants={{1,1,40935}''')
s=s.replace('            System.out.println("PASS all book routes:', '''            for(int i=0;i<4;i++)Native950OffensiveAbilities.basicAttackBloodlust(p);
            check(Native950ActionBar.visualStructure(p,Native950AbilityBook.byRow(1,4))==52785,"Greater Flurry selects its empowered cache structure at four Bloodlust");
            f.equip(3,-1);check(Native950ActionBar.visualStructure(p,Native950AbilityBook.byRow(1,4))==40936,"Flurry empowerment preview requires a melee weapon");
            System.out.println("PASS all book routes:''')
marker='    private static void route(Fixture f,Ability a,int face,int grid,int slot){'
method='''    private static void enchantments(){
        try(Fixture f=new Fixture()){
            Player p=f.player;Native950Abilities.bootstrap(p);
            int[] ids={53363,53365,53367};String[] names={"flames","agony","dread"};
            for(int i=0;i<ids.length;i++){
                int id=ids[i];String key="enchantment_of_"+names[i];
                check(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).containsOption("Imbue")&&Native950AbilityUnlocks.handlesItem(id,"Imbue"),"verified Imbue route: "+id);
                check(!Native950AbilityUnlocks.handlesItem(id,"Read"),"enchantment does not claim a codex option");
                p.getInventory().getItems().set(0,new Item(id));p.getInventory().getItems().set(1,new Item(id));
                f.click(1473,5,0,id,1);check(p.getNative950Dialogues().interfaceId()==1189,"Imbue opens its item warning");
                f.response(1189,20);check(p.getNative950Dialogues().interfaceId()==1188,"item Continue opens Yes/No");
                f.response(1188,13);check(!Native950AbilityUnlocks.has(p,key)&&p.getInventory().getItems().get(0)!=null,"No keeps item and unlock unchanged");
                f.click(1473,5,0,id,1);f.response(1189,20);p.getInventory().getItems().set(0,null);f.response(1188,8);
                check(!Native950AbilityUnlocks.has(p,key)&&p.getInventory().getItems().get(1)!=null,"changed original slot cannot consume another copy or grant unlock");
                p.getInventory().getItems().set(0,new Item(id));f.click(1473,5,0,id,1);f.response(1189,20);f.response(1188,8);
                check(Native950AbilityUnlocks.has(p,key)&&p.getInventory().getItems().get(0)==null&&p.getInventory().getItems().get(1)!=null,"Yes consumes exactly one and saves permanent unlock");
                f.click(1473,5,1,id,1);f.response(1189,20);check(p.getInventory().getItems().get(1)!=null,"duplicate Imbue preserves item");
                p.getInventory().getItems().set(1,null);
            }
        }
    }
'''
s=s.replace(marker,method+marker)
s=s.replace('        void send(ByteBuf b){','''        void response(int face,int component){
            output.clear();ByteBuf b=Unpooled.buffer(7);b.writeByte((101+client.getAsInt())&255);b.writeInt((face<<16)|component);b.writeByte(255);b.writeByte(127);send(b);
        }
        void send(ByteBuf b){''')
s=s.replace('Native950AbilityUnlocks.grant(p,"sanguine_offering");Native950AbilityUnlocks.grant(p,"greater_chain");','Native950AbilityUnlocks.grant(p,"sanguine_offering");Native950AbilityUnlocks.grant(p,"greater_chain");for(String name:new String[]{"flames","agony","dread"})Native950AbilityUnlocks.grant(p,"enchantment_of_"+name);')
s=s.replace('"full-save relogin preserves newest and upgraded ability unlocks");','"full-save relogin preserves newest and upgraded ability unlocks");\n                for(String name:new String[]{"flames","agony","dread"})check(Native950AbilityUnlocks.has(p,"enchantment_of_"+name),"full-save relogin preserves "+name+" enchantment");')
p.write_text(s)
# Pin both additional client selectors before using them.
import sys
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path('tools').resolve()))
import cache950 as c,hashlib
p=Path('Valthyron952/resources/native950/ability-unlock-bindings-950.properties');s=p.read_text()
for sid in (7495,8744):
 key='script.'+str(sid)+'='
 if key not in s:s+='\n'+key+hashlib.sha256(c.archive(12,sid)[0]).hexdigest()+'\n'
p.write_text(s)
p=Path('Valthyron952/game/com/rs/game/player/client/Native950AbilityUnlockBindings.java');s=p.read_text().replace('scripts!=4','scripts!=6');p.write_text(s)
