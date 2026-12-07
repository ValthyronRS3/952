package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual spell routing, equipment values and ordinary/boss final incoming damage. */
public final class Native950AnimateDeadAcceptance {
    private static int checks;
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    private static void near(double a,double b,String why){check(Math.abs(a-b)<1e-8,why+" = "+a);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950AnimateDeadAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){Native950AnimateDead.verify();try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill=0;skill<Skills.SKILL_COUNT;skill++)f.level(skill,99);for(int slot=0;slot<19;slot++)p.getEquipment().getItems().set(slot,null);
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}public double round(){return 1;}},new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);p.setHitpoints(p.getMaxHitpoints());p.getCombatDefinitions().setAutoRetaliate(false);
            c.attach(p);c.register(n,profile(),true);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);Native950PowersUi.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,72);
            Native950MagicBooks.setBook(p,Native950MagicBooks.ANCIENT);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));
            gear(p);admission(f);damage(f,c,p,n);lifecycle(f);
            f.drain();check(f.transport.terminalFailure()==null,"Animate Dead native transport remains healthy");
        }finally{Native950Familiars.clear(p);Native950BossRandom.overrideForTests(null);Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(n);Native950BossHitDisplay.clear();}
    }}
    private static void gear(Player p){
        int[] slots={0,4,7,9,10},ids={22482,22490,22486,25978,25980};
        for(int i=0;i<slots.length;i++)p.getEquipment().getItems().set(slots[i],new Item(ids[i]));
        check(Native950AnimateDead.reduction(p)==247,"five cache-proven Ganodermic pieces give247LP at99Defence");
        p.getSkills().setLevelWithoutRefresh(Skills.DEFENCE,103);check(Native950AnimateDead.reduction(p)==252,"boosted current Defence floors once per piece");p.getSkills().setLevelWithoutRefresh(Skills.DEFENCE,99);
        p.getEquipment().getItems().set(5,new Item(13738));check(Native950AnimateDead.reduction(p)==304,"Magic physical shield adds exact armour and Defence contribution");
        p.getEquipment().getItems().set(1,new Item(19372));check(Native950AnimateDead.reduction(p)==330,"explicit Ancient cloak is the seventh eligible slot");
        p.getEquipment().getItems().set(1,new Item(19311));check(Native950AnimateDead.reduction(p)==332,"explicit Third age druidic cloak uses its own armour");
        p.getEquipment().getItems().set(1,null);p.getEquipment().getItems().set(5,new Item(13744));check(Native950AnimateDead.reduction(p)==247,"Necromancy Spectral shield does not count as Magic tank gear");p.getEquipment().getItems().set(5,null);
        p.getEquipment().getItems().set(5,new Item(36173));check(Native950AnimateDead.reduction(p)==295,"typed Kalphite rebounder uses its already-halved armour");
        p.getEquipment().getItems().set(5,new Item(36175));check(Native950AnimateDead.reduction(p)==247,"broken rebounder contributes no reduction");p.getEquipment().getItems().set(5,null);
        p.getEquipment().getItems().set(4,new Item(28611));check(Native950AnimateDead.reduction(p)==184,"Magic power armour is excluded");
        p.getEquipment().getItems().set(4,new Item(37064));check(Native950AnimateDead.reduction(p)==184,"hybrid armour is excluded");
        p.getEquipment().getItems().set(4,new Item(22490,2));check(Native950AnimateDead.reduction(p)==184,"stacked invalid worn item is excluded");p.getEquipment().getItems().set(4,new Item(22490));
        p.getEquipment().getItems().set(0,new Item(22483));check(Native950AnimateDead.reduction(p)==189,"noted tank item is excluded");p.getEquipment().getItems().set(0,new Item(22482));
        Item augmented=Native950InventionPerksAcceptance.augmented(22490,0);p.getEquipment().getItems().set(4,augmented);
        Native950FeatureState.put(p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());check(Native950AnimateDead.reduction(p)==247,"properly saved and powered augmented tank piece qualifies");
        Native950FeatureState.put(p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,0).encode());check(Native950AnimateDead.reduction(p)==184,"unpowered augmented piece cannot retain full reduction");p.getEquipment().getItems().set(4,new Item(22490));
    }
    private static void admission(Native950ProductionUiAcceptance.Fixture f){Player p=f.player;Native950Magic.Spell spell=Native950MagicBooks.spell(Native950AnimateDead.SPELL);
        check(Native950MagicBooks.slot(spell.struct)==213&&spell.level==84,"exact Ancient spell row213 and level84 verified");
        check(!Native950MagicBooks.cast(p,spell,1)&&!Native950AnimateDead.active(p),"missing runes refuses activation");
        for(int i=0;i<spell.runes().length;i++)if(spell.runes()[i]>0)f.give(Native950Magic.RUNE_IDS[i],spell.runes()[i]*20);f.drain();
        int earth=f.amount(557);f.level(Skills.MAGIC,83);check(!Native950MagicBooks.cast(p,spell,1)&&f.amount(557)==earth,"level83 refusal pays no runes");f.level(Skills.MAGIC,99);
        Native950MagicBooks.setBook(p,0);check(!Native950MagicBooks.cast(p,spell,1)&&f.amount(557)==earth,"wrong spellbook refusal pays no runes");Native950MagicBooks.setBook(p,1);
        int soulSlot=f.slot(566);p.getInventory().items.set(soulSlot,new Item(566,29));check(!Native950MagicBooks.cast(p,spell,2)&&f.amount(557)==earth&&!Native950AnimateDead.active(p),"unaffordable fifth bill refuses multicast atomically");p.getInventory().items.set(soulSlot,new Item(566,120));
        Native950Abilities.startGlobal(p);double xp=p.getSkills().getXp(Skills.MAGIC);
        f.input.beginTick();f.nativeButton(1461,1,213,-1);f.drain();
        check(Native950AnimateDead.active(p)&&Native950AnimateDead.remaining(p)==1200,"encrypted real spell row starts1200tick effect despite global cooldown");
        check(f.amount(557)==earth-30&&f.amount(560)==285&&f.amount(565)==285&&f.amount(566)==114,"one cast pays exact30Earth15Death15Blood6Soul");
        check(p.getSkills().getXp(Skills.MAGIC)>xp&&Native950Abilities.globalBlocked(p),"cast grants experience and preserves existing global cooldown");
        check(p.getVarsManager().getValue(9911)==247,"native buff reduction counter uses modern life points");
        check(Native950MagicBooks.cast(p,spell,1)&&Native950AnimateDead.remaining(p)==2400,"repeat cast extends active duration");
        earth=f.amount(557);multicast(f);check(Native950AnimateDead.remaining(p)==6000&&f.amount(557)==earth-150,"encrypted op2 multicast pays five bills atomically and sets one-hour cap");
        earth=f.amount(557);check(!Native950MagicBooks.cast(p,spell,1)&&f.amount(557)==earth,"already capped duration cannot spend another bill");
        Native950AbilityBook.Ability darkness=Native950AbilityBook.byName("Darkness");check(Native950NecromancyAbilityExpansion.refusal(p,darkness)!=null,"Darkness admission refuses another active aspect before payment");
        Native950AnimateDead.reset(p);Native950NecromancyAbilityExpansion.self(p,darkness);check(Native950NecromancyAbilityExpansion.darknessActive(p),"real Darkness effect active for reciprocal refusal");
        check(!Native950MagicBooks.cast(p,spell,1)&&f.amount(557)==earth,"active Darkness refuses Animate Dead without rune loss");Native950NecromancyAbilityExpansion.reset(p);
        check(Native950MagicBooks.cast(p,spell,1),"Animate Dead can activate after other aspect ends");
    }
    private static void damage(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,Player p,NPC n){
        p.getPrayer().closeAllPrayers();p.getPrayer().setPrayerpoints(0);check(c.attack(p,n)==null,"ordinary combat target admitted for final-reduction test");
        for(int i=0;i<3;i++){World.currentTime++;Native950Abilities.tick(p);}Native950Abilities.setAdrenaline(p,1000);
        Native950AbilityBook.Ability assault=Native950AbilityBook.byName("Assault");f.input.beginTick();f.nativeButton(1460,1,assault.row,-1);f.drain();c.beforeMovement();c.afterMovement();check(Native950OffensiveAbilities.channelling(p),"real Assault channel started before spell cast");
        check(Native950MagicBooks.cast(p,Native950MagicBooks.spell(44946),1)&&Native950OffensiveAbilities.channelling(p),"Animate Dead extends without interrupting an actual channel");Native950OffensiveAbilities.cancel(p);
        for(int style=0;style<4;style++){p.setHitpoints(p.getMaxHitpoints());int hp=p.getHitpoints();int actual=c.scriptedNpcHit(n,p,100,style,false,style==0?Hit.HitLook.MELEE_DAMAGE:style==1?Hit.HitLook.RANGE_DAMAGE:Hit.HitLook.MAGIC_DAMAGE,true);check(actual==57&&hp-p.getHitpoints()==57,"ordinary core style"+style+" final247LP reduction follows tank and Defence");}
        p.setHitpoints(p.getMaxHitpoints());int hp=p.getHitpoints();c.scriptedNpcHit(n,p,100,-1,false,Hit.HitLook.REGULAR_DAMAGE,false);check(hp-p.getHitpoints()==100,"ordinary soft typeless excludes Animate Dead");
        p.setHitpoints(p.getMaxHitpoints());hp=p.getHitpoints();c.abilitySelfHit(p,100);check(hp-p.getHitpoints()==100,"actual ability self damage excludes Animate Dead");
        p.setHitpoints(p.getMaxHitpoints());hp=p.getHitpoints();c.scriptedNpcHit(n,p,100,0,false,Hit.HitLook.REFLECTED_DAMAGE,false);check(hp-p.getHitpoints()==82,"reflected style label cannot trigger Animate Dead");
        Native950BossFight fight=c.attachEncounter(n,profile(),new Native950BossEncounter(){},null);check(c.attack(p,n)==null,"real boss encounter target admitted");Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.5));
        p.setHitpoints(p.getMaxHitpoints());hp=p.getHitpoints();fight.hit(p,attack(Native950BossAttack.Type.MELEE,1000,false));check(hp-p.getHitpoints()==57,"boss core damage matches ordinary final reduction");
        for(boolean hard:new boolean[]{false,true}){p.setHitpoints(p.getMaxHitpoints());hp=p.getHitpoints();fight.hit(p,attack(Native950BossAttack.Type.TYPELESS,1000,hard));check(hp-p.getHitpoints()==100,"boss typeless hardness"+hard+" excludes Animate Dead");}
        p.getInventory().items.set(27,new Item(Native950Hellhound.POUCH));String refusal=Native950Familiars.summon(p,27,Native950Familiars.profile(Native950Hellhound.POUCH));check(refusal==null,"actual Hellhound summoned for mitigation order");NPC h=Native950Familiars.current(p);h.setLocation(new WorldTile(p.getX()+1,p.getY(),p.getPlane()));
        p.setHitpoints(p.getMaxHitpoints());hp=p.getHitpoints();int familiarHp=h.getHitpoints();fight.hit(p,attack(Native950BossAttack.Type.MELEE,1000,false));check(familiarHp-h.getHitpoints()==16&&hp-p.getHitpoints()==41,"Hellhound receives its share before Animate Dead subtracts247LP");Native950Familiars.clear(p);
    }
    private static void lifecycle(Native950ProductionUiAcceptance.Fixture f){Player p=f.player;Native950AnimateDead.reset(p);check(p.getVarsManager().getValue(9911)==0,"effect end clears reduction counter");check(Native950MagicBooks.cast(p,Native950MagicBooks.spell(44946),1),"fresh effect for expiry");for(int i=0;i<1200;i++){World.currentTime++;Native950Abilities.tick(p);}check(!Native950AnimateDead.active(p)&&p.getVarsManager().getValue(9911)==0,"real1200tick expiry clears effect and counter");check(Native950MagicBooks.cast(p,Native950MagicBooks.spell(44946),1),"fresh effect for death lifecycle");Native950Abilities.resurrect(p);check(!Native950AnimateDead.active(p),"actual life-sign resurrection clears death-lost aspect");}
    private static void multicast(Native950ProductionUiAcceptance.Fixture f){f.input.beginTick();int hash=(1461<<16)|1;io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((122+f.clientCipher.getAsInt())&255);b.writeMedium(-1);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(213);f.send(b);f.drain();}
    private static Native950BossAttack attack(Native950BossAttack.Type type,int lp,boolean hard){Native950BossAttack.Builder b=Native950BossAttack.of(type).name("Animate Dead order").accuracy(Native950BossAttack.Accuracy.ALWAYS).range(lp,lp).prayer(type==Native950BossAttack.Type.TYPELESS?0:.5).deflectable(false);if(type==Native950BossAttack.Type.TYPELESS)b.hardness(hard?Native950BossAttack.Hardness.HARD:Native950BossAttack.Hardness.SOFT);return b.build();}
    private static Native950NpcCombatProfile profile(){return new Native950NpcCombatProfile(12353,1,126,10000,99,99,0,10,3,3,-1,-1,-1,0,0,"Animate Dead target",false,false,false,3,1000,1200,1,-1,new int[]{50,50,50,50},0,1,false);}
}
