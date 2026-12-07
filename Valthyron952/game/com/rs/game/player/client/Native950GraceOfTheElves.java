package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Wiki Grace of the elves37148450: per-necklace porter charges, account enchantment and settings. */
public final class Native950GraceOfTheElves {
    static final int NEW=44548, WORN=44550, FACET=53921, TAG=223;
    private static final Object SENT=new Object(), BUSY=new Object(), EQUIP_APPROVAL=new Object();
    private static Object verified;
    private Native950GraceOfTheElves() { }
    static boolean necklace(int id) { return id==NEW||id==WORN; }
    static boolean validSaved(byte[] bytes) {return bytes==null||bytes.length==3&&bytes[0]==1&&(bytes[1]&~3)==0&&bytes[2]>=0&&bytes[2]<=2;}
    static byte[] settings(Player p) {
        byte[] bytes=Native950FeatureState.stored(p).get(TAG);
        if(!validSaved(bytes))throw new IllegalArgumentException("Invalid Grace of the Elves settings");
        return bytes==null?new byte[]{1,0,0}:bytes;
    }
    public static boolean imbued(Player p) {return p!=null&&(settings(p)[1]&1)!=0;}
    static boolean enabled(Player p) {return (settings(p)[1]&2)==0;}
    static int capacity(Player p) {return imbued(p)?2000:500;}
    static int charges(Item item) {
        if(item==null||item.getAmount()!=1||!necklace(item.getId())||!Native950ItemState.supported(item))return -1;
        int n=item.getCharges();if(n<0||n>2000||item.getId()==NEW&&n!=0)return -1;
        Map<Key,Object> attributes=item.getAttributes();
        if(attributes!=null)for(Key key:attributes.keySet())if(key!=Key.ITEM_UUID)return -1;
        return n;
    }
    static Item withCharges(Item original,int charges) {
        if(charges(original)<0||charges<0||charges>2000)throw new IllegalArgumentException("Invalid Grace porter charges");
        Item result=new Item(WORN,1,charges);
        UUID instance=Native950ItemState.capture(original).instanceId();
        if(charges>0&&instance!=null)result.getAttributes().put(Key.ITEM_UUID,instance);
        return result;
    }
    static Item worn(Player p) {
        Item item=p==null||p.getEquipment()==null?null:p.getEquipment().getItem(Equipment.SLOT_AMULET);
        return item!=null&&necklace(item.getId())&&charges(item)>=0?item:null;
    }
    static int[] variables(Item item) {return item!=null&&item.getId()==WORN&&charges(item)>=0?new int[]{0,charges(item)}:new int[0];}
    public static synchronized void verify() {
        if(Cache.STORE==null||!Cache.isFlatReadOnly()||verified==Cache.STORE)return;
        Native950QuestPinFile.verify("/native950/grace-of-the-elves-950.properties");
        for(int[] row:new int[][]{{30214,5,0,0,20},{35985,0,8176,20,20},{52157,0,10709,0,0}}) {
            VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(row[0]);
            if(d.varDomain!=row[1]||d.baseVar!=row[2]||d.startBit!=row[3]||d.endBit!=row[4])throw new IllegalStateException("Changed Grace field "+row[0]);
        }
        verified=Cache.STORE;
    }
    static void tick(Player p) {
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly()||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        byte[] current=settings(p);Object sent=p.getTemporaryAttributtes().get(SENT);
        if(sent instanceof byte[]&&Arrays.equals(current,(byte[])sent))return;
        verify();p.getVarsManager().sendVarBit(35985,enabled(p)?0:1);p.getVarsManager().sendVarBit(52157,imbued(p)?1:0);
        p.getTemporaryAttributtes().put(SENT,current.clone());
    }
    static void refresh(Player p) {
        tick(p);if(Cache.STORE==null||!Cache.isFlatReadOnly())return;
        p.getInventory().refresh();p.getPackets().sendUpdateItems(94,p.getEquipment().getItems(),Equipment.SLOT_AMULET,Equipment.SLOT_POCKET);
    }
    /** Starts the irreversible first-equip warning before an ordinary equipment exchange is attempted. */
    static boolean requestEquip(Player p,int slot,int id,int option) {
        if(id!=NEW)return false;
        if(p==null||slot<0||slot>=28)return true;
        Item expected=p.getInventory().getItem(slot);
        if(!Native950RunePouches.live(p)||charges(expected)!=0)return true;
        WorldTile origin=new WorldTile(p);Object channel=p.getRealChannel();
        p.getDialogueManager().startDialogue(new Confirm("Wearing this necklace will make it permanently untradeable.",()->{
            if(!origin.matches(p)||p.getRealChannel()!=channel||p.getInventory().getItem(slot)!=expected)return;
            p.getTemporaryAttributtes().put(EQUIP_APPROVAL,expected);
            try {Native950EquipmentActions.Result result=Native950EquipmentActions.equip(p,Native950Skilling.containers(p),slot,id,option);
                if(!result.accepted&&result.reason!=null)p.sendMessage(result.reason);else refresh(p);
            }finally{p.getTemporaryAttributtes().remove(EQUIP_APPROVAL);}
        }));return true;
    }
    static boolean approved(Player p,Item item) {return item.getId()!=NEW||p.getTemporaryAttributtes().get(EQUIP_APPROVAL)==item;}

    static boolean inventory(Player p,int slot,int id,String option) {
        if(id==Native950GraceFacet.CORE&&"Combine".equalsIgnoreCase(option))return Native950GraceFacet.open(p,slot);
        if(id==FACET&&"Imbue".equalsIgnoreCase(option)){imbue(p,slot);return true;}
        if(!necklace(id))return false;
        if("Max garden portal".equalsIgnoreCase(option)){Native950SkillPortals.necklace(p,slot,false,-1);return true;}
        if("Check items".equalsIgnoreCase(option)){Native950DivinationPorter.checkItems(p);return true;}
        return false;
    }
    static boolean equipped(Player p,int slot,int id,int operation) {
        if(id!=WORN||slot!=Equipment.SLOT_AMULET||worn(p)==null)return false;
        if(operation==2||operation==3){Native950SkillPortals.necklace(p,slot,true,operation-2);return true;}
        if(operation==4){Native950DivinationPorter.checkItems(p);return true;}
        if(operation==5||operation==6){charge(p,slot,true,-1,operation==6,false);return true;}
        // Native equipment params528..531,1211,6712,6713 are operations2..8; Examine is10.
        if(operation==7){toggle(p);return true;}
        if(operation==8){configure(p);return true;}
        return false;
    }

    static boolean handlesUse(int a,int b) {return necklace(a)&&porter(b)||necklace(b)&&porter(a);}
    static boolean porter(int id) {return Native950DivinationPorter.tierOfInactive(id)>=0||Native950DivinationPorter.tierOfActive(id)>=0;}
    static boolean use(Player p,int first,int second) {
        Item a=p.getInventory().getItem(first),b=p.getInventory().getItem(second);
        if(a==null||b==null||!handlesUse(a.getId(),b.getId()))return false;
        return charge(p,necklace(a.getId())?first:second,false,necklace(a.getId())?second:first,false,false);
    }
    static boolean charge(Player p,int neckSlot,boolean equipped,int porterSlot,boolean all,boolean approvedLoss) {
        if(!Native950RunePouches.live(p)||neckSlot<0||neckSlot>=(equipped?Native950Containers.EQUIPMENT_SIZE:28))return false;
        Item source=equipped?p.getEquipment().getItem(neckSlot):p.getInventory().getItem(neckSlot);int held=charges(source);
        if(held<0)return false;int room=capacity(p)-held;
        if(room<=0){p.sendMessage("Your necklace cannot hold any more porter charges.");return false;}
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950FeatureState before=Native950FeatureState.stored(p),after=before;
        Native950Containers.EquipmentChange plan=c.prepareStateCheck();List<Item> consumed=new ArrayList<Item>();
        int added=0;boolean activeUsed=false;int[] active=Native950DivinationPorter.state(p);int mode=settings(p)[2];
        for(int i=0;i<28&&added<room;i++) {
            if(porterSlot>=0&&i!=porterSlot)continue;Item sign=plan.nextInventory[i];
            if(sign==null||sign.getAmount()!=1||!Native950Nexus.ordinary(sign))continue;
            int tier=Native950DivinationPorter.tierOfInactive(sign.getId()),units=0;
            if(tier>=0)units=Native950DivinationPorter.TIERS[tier][2];
            else {tier=Native950DivinationPorter.tierOfActive(sign.getId());if(tier>=0&&!activeUsed&&tier==active[0])units=active[1];}
            if(units<=0)continue;
            if(units>room-added) {
                if(mode==2)continue;
                if(mode==0&&!approvedLoss) {
                    final Item expected=source;final Native950ItemState state=Native950ItemState.capture(source);
                    final int at=neckSlot,port=porterSlot;final WorldTile origin=new WorldTile(p);final byte[] quotedSettings=settings(p);
                    p.getDialogueManager().startDialogue(new Confirm("Some charges from the last porter will be lost. Continue?",()->{
                        Item current=equipped?p.getEquipment().getItem(at):p.getInventory().getItem(at);
                        if(origin.matches(p)&&current==expected&&Native950ItemState.capture(current).equals(state)&&Arrays.equals(settings(p),quotedSettings)&&Arrays.equals(Native950DivinationPorter.state(p),active)&&unchanged(p,plan))
                            charge(p,at,equipped,port,all,true);
                    }));return false;
                }
            }
            if(Native950DivinationPorter.tierOfActive(sign.getId())>=0)activeUsed=true;
            plan.nextInventory[i]=null;consumed.add(new Item(sign.getId()));added+=Math.min(units,room-added);
            if(!all)break;
        }
        if(added==0){p.sendMessage("You have no suitable porter that fits your necklace.");return false;}
        Item result=withCharges(source,held+added);
        if(equipped)plan.nextEquipment[neckSlot]=result;else plan.nextInventory[neckSlot]=result;
        if(activeUsed)after=after.with(Native950DivinationPorter.TAG,null);
        if(source.getId()==NEW)consumed.add(new Item(NEW));
        if(!commit(p,plan,before,after,consumed.toArray(new Item[0]),source.getId()==NEW?new Item[]{new Item(WORN)}:new Item[0],()->true,()->{}))return false;
        p.sendMessage("Your necklace now holds "+(held+added)+" porter charges.");return true;
    }
    static boolean unchanged(Player p,Native950Containers.EquipmentChange plan) {
        if(Native950Skilling.containers(p)!=plan.container)return false;
        for(int i=0;i<28;i++)if(p.getInventory().getItem(i)!=plan.originalInventory[i]||!Native950ItemState.same(p.getInventory().getItem(i),plan.beforeInventory[i]))return false;
        for(int i=0;i<Native950Containers.EQUIPMENT_SIZE;i++)if(p.getEquipment().getItem(i)!=plan.originalEquipment[i]||!Native950ItemState.same(p.getEquipment().getItem(i),plan.beforeEquipment[i]))return false;
        return true;
    }
    static boolean imbue(Player p,int slot) {
        if(!Native950RunePouches.live(p)||slot<0||slot>=28)return false;
        if(imbued(p)){p.sendMessage("You have already unlocked the Dark Facet of Grace.");return false;}
        Item item=p.getInventory().getItem(slot);if(!Native950Nexus.ordinary(item)||item.getId()!=FACET)return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950FeatureState before=Native950FeatureState.stored(p);byte[] next=settings(p);next[1]|=1;
        Native950Containers.EquipmentChange plan=c.prepareItemExchange(new int[]{slot},new int[]{FACET},new int[]{1},new Item[0]);
        if(!commit(p,plan,before,before.with(TAG,next),new Item[]{new Item(FACET)},new Item[0],()->true,()->{}))return false;
        p.sendMessage("You permanently unlock the Dark Facet of Grace: 2,000 porter charges and no drain from the three affected Seren prayers while wearing the necklace.");return true;
    }
    static void toggle(Player p) {if(!Native950RunePouches.live(p)||worn(p)==null)return;byte[] next=settings(p);next[1]^=2;Native950FeatureState.put(p,TAG,next);refresh(p);p.sendMessage("Grace of the Elves porter is now "+(enabled(p)?"enabled.":"disabled."));}
    static void configure(Player p) {
        final Item expected=worn(p);final WorldTile origin=new WorldTile(p);if(expected==null||!Native950RunePouches.live(p))return;
        p.getDialogueManager().startDialogue(new Dialogue(){
            public void start(){sendOptionsDialogue("When a porter would exceed capacity:","Always warn","Always consume","Never consume");}
            public void run(int face,int button){int mode=button==OPTION_1?0:button==OPTION_2?1:button==OPTION_3?2:-1;end();if(mode<0||!Native950RunePouches.live(player)||worn(player)!=expected||!origin.matches(player))return;byte[] next=settings(player);next[2]=(byte)mode;Native950FeatureState.put(player,TAG,next);}
            public void finish(){}
        });
    }
    static boolean commit(Player p,Native950Containers.EquipmentChange plan,Native950FeatureState before,Native950FeatureState after,Item[] inputs,Item[] outputs,BooleanSupplier valid,Runnable publish) {
        if(!Native950RunePouches.live(p)||plan==null||p.getTemporaryAttributtes().containsKey(BUSY))return false;
        verify();Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler(),action=p.getActionManager().getAction();
        WorldTile origin=new WorldTile(p),destination=p.getNextWorldTile();p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try {
            for(Item i:inputs)if(!p.getControlerManager().canDeleteInventoryItem(i.getId(),i.getAmount()))return false;
            for(Item i:outputs)if(!p.getControlerManager().canAddInventoryItem(i.getId(),i.getAmount()))return false;
            if(!Native950RunePouches.live(p)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||p.getActionManager().getAction()!=action
                    ||!origin.matches(p)||p.getNextWorldTile()!=destination||Native950Skilling.containers(p)!=plan.container||Native950FeatureState.stored(p)!=before||!valid.getAsBoolean()||plan.commit().moved==0)return false;
            after.commit(p);publish.run();refresh(p);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    private static final class Confirm extends Dialogue {
        final String question;final Runnable yes;
        Confirm(String question,Runnable yes){this.question=question;this.yes=yes;}
        public void start(){sendOptionsDialogue(question,"Continue","Cancel");}
        public void run(int face,int button){boolean accepted=button==OPTION_1;end();if(accepted)yes.run();}
        public void finish(){}
    }
}
