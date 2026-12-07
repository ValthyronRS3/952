package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.Channel;
import java.util.*;

/** Wiki37000810/37012511/37178708: owned shield charges and the final KBD breath receipt. */
final class Native950MoleShield {
    static final int BASE=1540,MOLE=30779,NEW=30780,USED=30781,FULL=500,TASK=1340,BIT=37121;
    private Native950MoleShield(){}
    static boolean shield(int id){return id==NEW||id==USED;}
    static boolean pair(int a,int b){return a==MOLE&&(b==BASE||shield(b))||b==MOLE&&(a==BASE||shield(a));}
    static boolean handles(int id,String option){return shield(id)&&("Check charges".equalsIgnoreCase(option)||"Detach".equalsIgnoreCase(option))
        ||id==MOLE&&"Recharge shield".equalsIgnoreCase(option);}
    static int left(Item item){
        if(item==null||item.getAmount()!=1||!shield(item.getId())||!Native950ItemState.supported(item)
            ||item.getInventionData()!=null||item.getChargesData()!=null)return 0;
        int count=item.getCharges();return item.getId()==NEW?(count==0?FULL:0):(count>0&&count<FULL?count:0);
    }
    static Item charged(Item original,int count){
        if(count==0)return new Item(BASE);if(count==FULL)return new Item(NEW);if(count<0||count>=FULL)return null;
        Item result=Native950ItemState.capture(original).materialize(USED,1);result.setCharges(count);result.generateUUID();return result;
    }
    static void verify(){
        Native950QuestPinFile.verify("/native950/mole-shield-950.properties");
        if(!"Anti-dragon shield".equals(Native950Production.name(BASE))||!"Clingy mole".equals(Native950Production.name(MOLE)))throw new IllegalStateException("Changed mole shield materials");
        for(int id:new int[]{NEW,USED}){
            ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
            if(!d.getName().startsWith("Anti-dragon shield (mole)")||!Arrays.asList(d.inventoryOptions).contains("Check charges")
                ||!Arrays.asList(d.inventoryOptions).contains("Detach")||!Arrays.asList(d.getEquipmentOptions()).contains("Check charges"))throw new IllegalStateException("Changed mole shield menu");
        }
        Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(TASK);
        if(d==null||d.completion.size()!=1||d.completion.get(0).kind!=Native950AchievementDefinitions.Kind.VARBIT
            ||d.completion.get(0).target!=1||!Arrays.equals(d.completion.get(0).ids,new int[]{BIT}))throw new IllegalStateException("Changed Loyal Subject binding");
    }
    private static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()
        &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Native950Skilling.containers(p)!=null;}
    private static int owned(Player p,Item except){
        int count=0;for(Item[] row:new Item[][]{p.getInventory().items.getItems(),p.getEquipment().getItems().getItems()})for(Item item:row)
            if(item!=null&&item!=except&&shield(item.getId()))count+=item.getAmount();
        if(p.getBank()!=null&&p.getBank().bankTabs!=null)for(Item[] row:p.getBank().bankTabs)if(row!=null)for(Item item:row)
            if(item!=null&&item!=except&&shield(item.getId()))count+=item.getAmount();return count;
    }
    private static Item at(Player p,int slot,boolean worn){return worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot);}
    private static final class Claim {
        final Player p;final Channel channel;final Object controller;final WorldTile tile;final Native950Containers containers;
        final int[] slots;final boolean[] worn;final Item[] items,copies;
        Claim(Player p,int[] slots,boolean[] worn){this.p=p;this.slots=slots;this.worn=worn;channel=p.getRealChannel();controller=p.getControlerManager().getControler();tile=new WorldTile(p);containers=Native950Skilling.containers(p);
            items=new Item[slots.length];copies=new Item[slots.length];for(int i=0;i<slots.length;i++){items[i]=at(p,slots[i],worn[i]);copies[i]=items[i]==null?null:Native950ItemState.capture(items[i]).materialize(items[i].getId(),items[i].getAmount());}}
        boolean current(){return current(true);}
        boolean current(boolean sameTile){if(!live(p)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||Native950Skilling.containers(p)!=containers||sameTile&&!tile.matches(p))return false;
            for(int i=0;i<slots.length;i++)if(at(p,slots[i],worn[i])!=items[i]||!Native950ItemState.same(items[i],copies[i]))return false;return true;}
    }
    static boolean combine(Player p,int source,int target,Runnable stop){
        if(!live(p)||source<0||source>=28||target<0||target>=28||source==target)return false;
        Item a=p.getInventory().getItem(source),b=p.getInventory().getItem(target);if(a==null||b==null||!pair(a.getId(),b.getId()))return false;
        return attach(p,a.getId()==MOLE?source:target,a.getId()==MOLE?target:source,false,stop);
    }
    private static boolean attach(Player p,int moleSlot,int shieldSlot,boolean worn,Runnable stop){
        Item mole=at(p,moleSlot,false),old=at(p,shieldSlot,worn);
        if(mole==null||mole.getId()!=MOLE||mole.getAmount()<1||!Native950ItemState.supported(mole)||!Native950ItemState.capture(mole).isEmpty()
            ||old==null||old.getAmount()!=1||old.getId()!=BASE&&!shield(old.getId())||!Native950ItemState.supported(old))return false;
        if(old.getId()==BASE&&!Native950ItemState.capture(old).isEmpty()||shield(old.getId())&&left(old)==0)return false;
        Claim claim=new Claim(p,new int[]{moleSlot,shieldSlot},new boolean[]{false,worn});verify();stop.run();
        if(!claim.current()||!Native950Production.Recipe.ready(p))return false;
        if(old.getId()==BASE&&p.getSkills().getLevelForXp(Skills.CRAFTING)<45){p.sendMessage("You need level 45 Crafting to attach a clingy mole.");return false;}
        if(owned(p,old)!=0){p.sendMessage("You can only own one anti-dragon shield with a clingy mole attached.");return false;}
        Native950Containers.EquipmentChange plan=worn?claim.containers.prepareItemExchange(new int[]{moleSlot},new int[]{MOLE},new int[]{1},new Item[0])
            :claim.containers.prepareItemExchange(new int[]{moleSlot,shieldSlot},new int[]{MOLE,old.getId()},new int[]{1,1},new Item[]{new Item(NEW)});
        if(worn)plan.nextEquipment[shieldSlot]=new Item(NEW);
        if(!p.getControlerManager().canDeleteInventoryItem(MOLE,1)||!worn&&!p.getControlerManager().canDeleteInventoryItem(old.getId(),1)
            ||!worn&&!p.getControlerManager().canAddInventoryItem(NEW,1))return false;
        if(!claim.current()||!Native950Production.Recipe.ready(p)||owned(p,old)!=0||plan.commit().moved==0)return false;
        if(worn)refresh(p);p.sendMessage("You attach a clingy mole to your shield. It has 500 charges.");return true;
    }
    static boolean item(Player p,int slot,boolean worn,String option,Runnable stop){
        if(!live(p)||slot<0||slot>=(worn?19:28))return false;Item old=at(p,slot,worn);if(old==null||!handles(old.getId(),option)||!Native950ItemState.supported(old))return false;
        verify();
        if("Check charges".equalsIgnoreCase(option)){int count=left(old);if(count>0)p.sendMessage("Your clingy mole has "+count+" charge"+(count==1?"":"s")+" remaining.");return count>0;}
        if(worn)return false;
        if(old.getId()==MOLE){
            int found=-1;boolean equipped=false;
            for(int i=0;i<28;i++){Item item=at(p,i,false);if(item!=null&&shield(item.getId())){if(found!=-1){p.sendMessage("Choose a shield by using the clingy mole on it.");return false;}found=i;}}
            Item item=at(p,Equipment.SLOT_SHIELD,true);if(item!=null&&shield(item.getId())){if(found!=-1)return false;found=Equipment.SLOT_SHIELD;equipped=true;}
            if(found<0){p.sendMessage("Use the clingy mole on an anti-dragon shield to attach it.");return false;}return attach(p,slot,found,equipped,stop);
        }
        if(!"Detach".equalsIgnoreCase(option)||left(old)<1)return false;
        Claim claim=new Claim(p,new int[]{slot},new boolean[]{false});stop.run();if(!claim.current()||!Native950Production.Recipe.ready(p))return false;
        Native950Containers.EquipmentChange plan=claim.containers.prepareItemExchange(new int[]{slot},new int[]{old.getId()},new int[]{1},new Item[]{new Item(BASE)});
        if(!p.getControlerManager().canDeleteInventoryItem(old.getId(),1)||!p.getControlerManager().canAddInventoryItem(BASE,1)
            ||!claim.current()||!Native950Production.Recipe.ready(p)||plan.commit().moved==0)return false;
        p.sendMessage("You detach the clingy mole from your shield, destroying the mole.");return true;
    }
    static final class Impact {
        final Claim claim;final Native950BossFight fight;final Native950BossBattle battle;final int charges;final boolean kbd;boolean consumed;
        private Impact(Native950BossFight f,Player p,boolean kbd){claim=new Claim(p,new int[]{Equipment.SLOT_SHIELD},new boolean[]{true});fight=f;battle=f.battle();charges=left(claim.items[0]);this.kbd=kbd;}
    }
    static Impact capture(Native950BossFight f,Player p,Native950BossAttack attack){
        if(!live(p)||f==null||attack==null||!attack.dragonfire()||f.npc().isDead()||f.npc().hasFinished()||left(p.getEquipment().getItem(Equipment.SLOT_SHIELD))<1)return null;
        Native950BossBattle b=f.battle();if(b==null||b.closed()||Native950BossBattle.of(f.npc())!=b||b.fight(f.npc())!=f)return null;
        boolean kbd=f.npc().getId()==50&&f.encounter() instanceof Native950BKingBlackDragonEncounter
            &&b.key()!=null&&Native950BKingBlackDragon.KEY.equals(b.key().key)&&("KBD_FIRE".equals(attack.dragonfireTier())||"KBD_SPECIAL".equals(attack.dragonfireTier()));
        if(!kbd&&Native950Dragonfire.protection(p)!=Native950Dragonfire.NONE)return null;
        return new Impact(f,p,kbd);
    }
    private static boolean loyal(Impact impact){
        Player p=impact.claim.p;Native950BossBattle b=impact.battle;Native950BossInstances.Session s=Native950BossInstances.of(p);
        return impact.kbd&&!b.practice()&&s!=null&&s==b.session()&&s.battle()==b&&s.settings().maxPlayers==1&&s.members().size()==1
            &&s.members().contains(p)&&Native950Instances.of(p)==s.instance()&&!s.instance().released()&&b.arena()!=null&&b.arena().contains(p);
    }
    static void landed(Impact impact,Native950BossFight.Result result){
        if(impact==null||impact.consumed)return;impact.consumed=true;
        Runnable committed=()->commit(impact,result);
        // Only the real damage resolver supplies an active impact scope. Also wait for an outer hit's callbacks.
        Native950AchievementImpact.afterReceipts(impact.battle,committed);
    }
    private static void commit(Impact impact,Native950BossFight.Result result){
        if(result==null||!result.applied()||result.missed()||!impact.claim.current(false)||impact.battle.closed()
            ||Native950BossBattle.of(impact.fight.npc())!=impact.battle||impact.battle.fight(impact.fight.npc())!=impact.fight||Native950AchievementImpact.failed(impact.fight))return;
        Player p=impact.claim.p;Item old=impact.claim.items[0];if(left(old)!=impact.charges)return;verify();
        Native950FeatureState before=Native950FeatureState.stored(p),after=before;boolean award=impact.charges==1&&loyal(impact);
        try{
            if(award){TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(before.get(Native950AchievementEvents.TAG));journal.put(TASK<<16,1);
                after=before.with(Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));
                if(!Native950FarmingPlanterPurchase.saveFits(p,after,Native950AchievementEvents.TAG))return;}
            Native950Containers.EquipmentChange plan=impact.claim.containers.prepareStateCheck();Item replacement=charged(old,impact.charges-1);plan.nextEquipment[Equipment.SLOT_SHIELD]=replacement;
            if(plan.previewSave(impact.claim.containers.saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane()))==null)return;
            // Exact one-slot publication and journal commit contain no callbacks. Equipment notifications run only afterwards.
            if(!impact.claim.current(false)||Native950FeatureState.stored(p)!=before)return;
            p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,replacement);if(award)after.commit(p);
        }catch(IllegalArgumentException|IllegalStateException refused){return;}
        refresh(p);if(award)Native950Achievements.refresh(p);
        int remaining=impact.charges-1;
        if(remaining==499)p.sendFilteredMessage("Your clingy mole squeals as it absorbs the dragonfire.");
        if(remaining==15||remaining==5)p.sendFilteredMessage("Your clingy mole has only "+remaining+" charges remaining.");
        if(remaining==0)p.sendMessage("Your clingy mole has fully degraded and falls to the floor. Your anti-dragon shield remains.");
    }
    private static void refresh(Player p){Native950CombatPreferences.equipmentChanged(p,false);p.getEquipment().refresh(Equipment.SLOT_SHIELD);if(p.getAppearence()!=null)p.getAppearence().generateAppearenceData();}
}
