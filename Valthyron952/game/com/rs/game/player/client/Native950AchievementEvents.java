package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.content.Pots;
import java.io.*;
import java.util.*;
import static com.rs.game.player.client.Native950AchievementDefinitions.*;

/** Successful gameplay commits write this journal; interface packets have no award entry point. */
public final class Native950AchievementEvents {
    static final int TAG=301, MAX_ENTRIES=16384, MAX_BYTES=131075;
    private static final Object LAST_FOOD=new Object(), SURGE_PLAN=new Object();
    enum Event { EAT, COOK, CUT, BURN, BURY, RUNE, MINE, HARVEST, SUMMON }
    static final class Rule {
        final Event event;final int item,input,task,step;final String label;
        Rule(String[] row){event=Event.valueOf(row[0]);item=Integer.parseInt(row[1]);input=Integer.parseInt(row[2]);
            task=Integer.parseInt(row[3]);step=Integer.parseInt(row[4]);label=row[5];}
        int key(){return task<<16|step;}
    }
    private static Object store;
    private static Map<Event,Map<Integer,List<Rule>>> rules;
    private static Collection<Rule> allRules=Collections.emptyList();
    static synchronized Collection<Rule> rules(){
        if(store!=Cache.STORE||rules==null){
            Map<Event,Map<Integer,List<Rule>>> next=new EnumMap<>(Event.class);
            for(String[] row:Native950CookingAssets.table("achievement-events-950.tsv")){
                Rule r=new Rule(row);Definition d=get(r.task);
                if(d==null||r.step<0||r.step>=d.completion.size()||!d.completion.get(r.step).text.equals(r.label))
                    throw new IllegalStateException("Changed achievement event binding: "+r.task+":"+r.step);
                next.computeIfAbsent(r.event,k->new HashMap<>()).computeIfAbsent(r.item,k->new ArrayList<>()).add(r);
            }
            if(next.isEmpty())throw new IllegalStateException("Missing achievement event bindings");
            List<Rule> all=new ArrayList<>();for(Map<Integer,List<Rule>> family:next.values())for(List<Rule> list:family.values())all.addAll(list);
            rules=next;allRules=Collections.unmodifiableList(all);store=Cache.STORE;
        }
        return allRules;
    }
    static TreeMap<Integer,Integer> decode(byte[] bytes){
        TreeMap<Integer,Integer> state=new TreeMap<>();if(bytes==null)return state;
        try {
            if(bytes.length>MAX_BYTES)throw new IOException("Journal too large");
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes));
            int version=in.readUnsignedByte();if(version!=1&&version!=2)throw new IOException("Unknown journal version");
            int count=in.readUnsignedShort();if(count>MAX_ENTRIES)throw new IOException("Invalid journal size");
            int previous=-1;for(int i=0;i<count;i++){
                long key=version==1?in.readInt():(long)previous+readCompact(in);
                long value=version==1?in.readInt():readCompact(in);
                if(key<=previous||key<0||key>Integer.MAX_VALUE||value<=0||value>Integer.MAX_VALUE)throw new IOException("Invalid journal row");
                state.put((int)key,(int)value);previous=(int)key;
            }
            if(in.available()!=0)throw new IOException("Trailing journal bytes");
            return state;
        }catch(IOException bad){throw new IllegalArgumentException("Invalid saved achievement events",bad);}
    }
    private static long readCompact(DataInputStream in)throws IOException{
        long value=0;for(int shift=0;shift<=28;shift+=7){
            int b=in.readUnsignedByte();value|=(long)(b&127)<<shift;
            if((b&128)==0){if(shift>0&&(b&127)==0)throw new IOException("Noncanonical journal integer");return value;}
        }
        throw new IOException("Oversized journal integer");
    }
    private static void writeCompact(DataOutputStream out,long value)throws IOException{
        while(value>=128){out.writeByte((int)value&127|128);value>>>=7;}out.writeByte((int)value);
    }
    static byte[] encode(SortedMap<Integer,Integer> state){
        if(state.isEmpty())return null;
        if(state.size()>MAX_ENTRIES)throw new IllegalArgumentException("Achievement journal full");
        try {
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
            out.writeByte(2);out.writeShort(state.size());int previous=-1;
            for(Map.Entry<Integer,Integer> e:state.entrySet()){
                if(e.getKey()<=previous||e.getKey()<0||e.getValue()<=0)throw new IllegalArgumentException("Invalid event value");
                writeCompact(out,(long)e.getKey()-previous);writeCompact(out,e.getValue());previous=e.getKey();
            }
            if(bytes.size()>MAX_BYTES)throw new IllegalArgumentException("Achievement journal full");
            return bytes.toByteArray();
        }catch(IOException impossible){throw new AssertionError(impossible);}
    }
    static void validateSaved(byte[] bytes){decode(bytes);}
    private static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&Cache.isFlatReadOnly();}
    public static void woodcut(Player p,com.rs.game.WorldObject tree,int log,int quantity){
        woodcut(p,log,quantity);Native950AchievementForestry.chopped(p,tree,log,quantity);
        if(quantity>0)Native950LeaguesEdgeville.elder(p,tree,log);
    }
    public static void woodcut(Player p,int log,int quantity){
        if(!ready(p)||quantity<=0)return;
        if(log>0)resources(p,quantity);
        Native950AchievementResourceBoxes.woodcut(p,log,quantity);
        if(log==6333)mark(p,752,0);
        if(log==6332)mark(p,753,0);
        if(log==1515)add(p,920,0,quantity);
        Native950LeaguesGlobal.chopped(p,log,quantity);
    }
    static void fished(Player p,int fish,boolean barehand){
        fished(p,fish,barehand,1);
    }
    static void fished(Player p,int fish,boolean barehand,int quantity){
        if(!ready(p)||quantity<=0)return;
        resources(p,quantity);
        if(fish==3142)mark(p,754,0);
        if(fish==353)mark(p,906,0);
        if(fish==359&&barehand)mark(p,722,0);
        Native950AchievementFishing.caught(p,fish,barehand,quantity);
        Native950LeaguesGlobal.fished(p,fish,quantity);
    }
    static void mark(Player p,int task,int step){
        if(!ready(p))return;Definition d=get(task);
        if(d==null||step<0||step>=d.completion.size())throw new IllegalArgumentException("Unknown achievement step");
        TreeMap<Integer,Integer> state=decode(Native950FeatureState.stored(p).get(TAG));int key=task<<16|step;
        if(state.getOrDefault(key,0)>0)return;state.put(key,1);save(p,state);
        Native950Leagues.progressed(p,task,1,d.completion.get(step).target);
    }
    static void add(Player p,int task,int step,int quantity){
        if(!ready(p)||quantity<=0)return;Definition d=get(task);Condition c=d.completion.get(step);
        TreeMap<Integer,Integer> state=decode(Native950FeatureState.stored(p).get(TAG));int key=task<<16|step;
        int previous=state.getOrDefault(key,0),next=(int)Math.min(c.target,(long)previous+quantity);
        if(next!=previous){state.put(key,next);save(p,state);Native950Leagues.progressed(p,task,next,c.target);}
    }
    static void atLeast(Player p,int task,int step,int amount){
        if(!ready(p)||amount<=0)return;
        int previous=decode(Native950FeatureState.stored(p).get(TAG)).getOrDefault(task<<16|step,0);
        if(amount>previous)add(p,task,step,amount-previous);
    }
    private static void save(Player p,TreeMap<Integer,Integer> state){
        try{Native950FeatureState.put(p,TAG,encode(state));}
        catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not be saved. Please try again later.");return;}
        publish(p,state);
    }
    private static void event(Player p,Event event,int item,Item[] inputs){
        if(!ready(p))return;rules();Map<Integer,List<Rule>> family=rules.get(event);
        List<Rule> matches=family==null?null:family.get(item);if(matches==null)return;
        TreeMap<Integer,Integer> state=decode(Native950FeatureState.stored(p).get(TAG));boolean changed=false;
        for(Rule rule:matches){
            boolean eligible=rule.input==0;
            if(inputs!=null)for(Item input:inputs)if(input!=null&&input.getAmount()>0&&input.getId()==rule.input)eligible=true;
            if(eligible&&state.getOrDefault(rule.key(),0)==0){
                state.put(rule.key(),1);changed=true;
                Definition d=get(rule.task);
                if(d!=null&&rule.step<d.completion.size())
                    Native950Leagues.progressed(p,rule.task,1,d.completion.get(rule.step).target);
            }
        }
        if(!changed)return;
        save(p,state);
    }
    static void publish(Player p){publish(p,decode(Native950FeatureState.stored(p).get(TAG)));}
    private static void publish(Player p,Map<Integer,Integer> state){
        Integer order=state.get(2852<<16|65535);
        if(order!=null){int count=Math.max(0,Math.min(11,order-1));Native950AchievementSources.bit(p,37142,(1<<count)-1);}
        Integer legiones=state.get(1348<<16|65535);
        if(legiones!=null)Native950AchievementSources.bit(p,37117,Math.max(0,Math.min(63,legiones-1)));

        // Claim before the completion varbit is written. Several league tasks use that same bit as
        // their only condition, and a later write would make the claim look already finished.
        if (Native950Leagues.enabled()) {
            boolean claimed = false;
            for (Map.Entry<Integer, Integer> e : state.entrySet()) {
                int task = e.getKey() >>> 16, step = e.getKey() & 65535;
                Definition d = get(task);
                if (d == null || step >= d.completion.size()) continue;
                if (e.getValue() >= d.completion.get(step).target && Native950Leagues.claimAchievement(p, task))
                    claimed = true;
            }
            if (claimed) Native950Leagues.recount(p);
        }
        for(Map.Entry<Integer,Integer> e:state.entrySet()){
            int task=e.getKey()>>>16,step=e.getKey()&65535;Definition d=get(task);
            if(d==null||step>=d.completion.size())continue; // Retain unknown rows for forwards-compatible saves.
            Condition c=d.completion.get(step);Native950AchievementSources.publishAtLeast(p,c,e.getValue());
        }
    }
    public static void eaten(Player p,int item){
        if(!ready(p))return;p.getTemporaryAttributtes().put(LAST_FOOD,com.rs.utils.Utils.currentTimeMillis());
        event(p,Event.EAT,item,null);Native950AchievementEveryday.eaten(p,item);Native950LeaguesGlobal.eaten(p,item);if(item==2343)mark(p,766,0);if(item==52491)mark(p,3079,0);
    }
    static boolean quickBrew(Object foodTime,long now){return foodTime instanceof Long&&now>=(Long)foodTime&&now-(Long)foodTime<1000;}
    static void drank(Player p,Pots.Pot potion){
        if(!ready(p))return;
        Native950AchievementRegionalChains.drank(p,potion);
        if(potion==Pots.Pot.SARADOMIN_BREW||potion==Pots.Pot.SARADOMIN_BREW_FLASK)
            if(quickBrew(p.getTemporaryAttributtes().get(LAST_FOOD),com.rs.utils.Utils.currentTimeMillis()))mark(p,343,0);
        if(potion==Pots.Pot.SUPER_INVENTION||potion==Pots.Pot.SUPER_INVENTION_FLASK)mark(p,2617,0);
        Native950LeaguesGlobal.drank(p,potion);
    }
    public static void burned(Player p,int item){event(p,Event.BURN,item,null);Native950LeaguesGlobal.burnedLog(p,item);}
    public static void buried(Player p,int item){
        event(p,Event.BURY,item,null);
        Native950PrayerRemains.Row row=Native950PrayerRemains.offering(item);
        if(row!=null&&row.ash){Native950LeaguesGlobal.scattered(p);if(item==34159)Native950LeaguesGlobal.searingAshes(p);}
        else if(row!=null)Native950LeaguesGlobal.buried(p,item);
    }
    public static void harvested(Player p,int item){event(p,Event.HARVEST,item,null);}
    /** Final damage from one successful Mining swing, including its critical and rockertunity bonuses. */
    public static void miningSwing(Player p,int damage,boolean dwarvenRamhammer){if(!dwarvenRamhammer&&damage>=2475)mark(p,2792,0);}
    static void surged(Player p,com.rs.game.WorldTile origin){
        Native950ForceMovement.Plan plan=p.getNextNative950ForceMovement();
        p.getTemporaryAttributtes().remove(SURGE_PLAN);
        if(plan==null||origin.getPlane()!=plan.finalTile().getPlane())return;
        com.rs.game.WorldTile end=plan.finalTile();
        if(Math.max(Math.abs(origin.getX()-end.getX()),Math.abs(origin.getY()-end.getY()))==1)p.getTemporaryAttributtes().put(SURGE_PLAN,plan);
    }
    /** Called only by the scheduler's current-plan completion guard, never by a cancelled movement. */
    public static void forceArrived(Player p,Native950ForceMovement.Plan plan){
        Native950AchievementShootingStar.arrived(p,plan);
        Native950AchievementGwd1.forceArrived(p,plan);
        Native950AchievementNex.forceArrived(p,plan);
        Native950AchievementKalphiteWalls.arrived(p,plan);
        Object expected=p.getTemporaryAttributtes().remove(SURGE_PLAN);
        if(expected==plan&&plan!=null&&!p.isDead()&&(plan.finalTile().matches(p)||p.getNextWorldTile()!=null&&plan.finalTile().matches(p.getNextWorldTile())))mark(p,2762,0);
    }
    static int slayerSequence(int previous,String master){
        if(previous>=11)return 11;
        String[][] order={{"Turael","Spria"},{"Jacquelyn"},{"Vannaka"},{"Mazchna","Achtryn"},{"Chaeldar"},{"Sumona"},{"Duradel","Lapalok"},{"Kuradal"},{"Morvran"},{"Mandrith"},{"Laniakea"}};
        for(int i=0;i<order.length;i++)for(String alias:order[i])if(alias.equals(master))return i==0?1:i==previous?previous+1:0;
        return 0;
    }
    static void slayerTaskCompleted(Player p,int masterNpc){
        if(!ready(p))return;Native950SlayerAssets.Master master=Native950Slayer.master(masterNpc);
        TreeMap<Integer,Integer> state=decode(Native950FeatureState.stored(p).get(TAG));int key=2852<<16|65535;
        int previous=state.getOrDefault(key,1)-1,next=slayerSequence(previous,master==null?"":master.name);
        if(next!=previous){state.put(key,next+1);save(p,state);}
    }
    static void legioTrip(Player p,int lab){
        if(!ready(p)||lab<-1||lab>5)return;
        TreeMap<Integer,Integer> state=decode(Native950FeatureState.stored(p).get(TAG));int key=1348<<16|65535;
        int before=Math.max(0,Math.min(63,state.getOrDefault(key,1)-1));
        if(before==63)return;int next=lab<0?0:before|(1<<lab);if(next==before)return;
        state.put(key,next+1);
        if(next==63)for(int step=0;step<6;step++)state.put(1348<<16|step,1);
        save(p,state);
    }
    static void runespanNode(Player p,String kind){
        if(!ready(p))return;Definition d=get(2825);
        for(int i=0;i<d.completion.size();i++)if(d.completion.get(i).text.equalsIgnoreCase(kind.replace('_',' ')))mark(p,2825,i);
    }
    static void jadinko(Player p,String kind){
        Definition d=get(2723);for(int i=0;i<d.completion.size();i++)if(d.completion.get(i).text.equalsIgnoreCase(kind))mark(p,2723,i);
    }
    static void stall(Player p,String table){
        String[] tables={"veg|vegetables|fruit","bakery","crafting|toy_dragon","tea","silk|silk_menaphos","wine","seed|seed_draynor|stall_zanaris_seed",
            "fur","fish","lamp","crossbow","silver|silver_keldagrim","spice","magic|stall_darkmeyer_magic","scimitar","gem",
            "stall_zanaris_spirit","trinket","stall_darkmeyer_meat","stall_darkmeyer_potion"};
        for(int i=0;i<tables.length;i++)for(String name:tables[i].split("\\|"))if(name.equals(table))mark(p,2908,i);
    }
    private static final int[] ORESOME={436,438,440,453,447,449,44820,451,44822,44824,44826,44828,21778,44830,44832};
    /** The mining action supplies the pickaxe actually used, after ore delivery succeeds. */
    public static void mined(Player p,int item,int quantity,int pickaxeLevel){
        mined(p,item,quantity);
        Native950Mining.PickaxeDef pick=p==null?null:Native950Mining.bestPickaxe(p);
        if(pick!=null)Native950LeaguesGlobal.runePick(p,item,pick.familyBase==45548?45548:pick.itemId);
        Native950MiningData.OreBoxItem ore=Native950MiningData.boxItem(item);
        if(quantity>0&&pickaxeLevel>=20&&(ore!=null&&!ore.spirit||item==32262))mark(p,2793,0);
    }
    public static void mined(Player p,int item){mined(p,item,1);}
    public static void mined(Player p,int item,int quantity){
        if(quantity<=0)return;
        Native950LeaguesLumbridge.mined(p,item);
        Native950AchievementRegionalChains.mined(p,item);
        resources(p,quantity);
        Native950AchievementResourceBoxes.mined(p,item,quantity);
        event(p,Event.MINE,item,null);
        for(int i=0;i<ORESOME.length;i++)if(item==ORESOME[i])add(p,2783,i,quantity);
        if(item==3211&&p!=null&&p.getPlane()==0){
            if(p.getX()>=3300&&p.getX()<=3450&&p.getY()>=3400&&p.getY()<=3550)mark(p,950,0);
            if(p.getX()>=2200&&p.getX()<=2400&&p.getY()>=3200&&p.getY()<=3450)mark(p,604,0);
        }
        if(ready(p)&&(item==436||item==438)){
            TreeMap<Integer,Integer> state=decode(Native950FeatureState.stored(p).get(TAG));int key=2787<<16|65535;
            int previous=state.getOrDefault(key,0),next=previous|(item==436?1:2);
            if(next!=previous){state.put(key,next);if(next==3)state.put(2787<<16,1);save(p,state);}
        }
        Native950LeaguesGlobal.mined(p,item,quantity);
    }
    static boolean oresome(Player p){
        Map<Integer,Integer> state=decode(Native950FeatureState.stored(p).get(TAG));
        for(int i=0;i<ORESOME.length;i++)if(state.getOrDefault(2783<<16|i,0)<100)return false;
        return true;
    }
    /** All six Provisions Officer tiers read the same durable total; the highest tier owns its cap. */
    static void resources(Player p,int quantity){add(p,3609,0,quantity);}
    static void excavatedResources(Player p,Item[] delivered){
        long quantity=0;
        for(Item item:delivered)if(item!=null&&item.getAmount()>0&&Native950Archaeology.materialSlot(item.getId())>=0)quantity+=item.getAmount();
        resources(p,(int)Math.min(Integer.MAX_VALUE,quantity));
    }
    public static void runes(Player p,Item[] produced){if(produced!=null)for(Item item:produced)if(item!=null&&item.getAmount()>0){
        event(p,Event.RUNE,item.getId(),null);
        switch(item.getId()){case 554:mark(p,515,0);break;case 555:Native950LeaguesLumbridge.runes(p,555,item.getAmount());break;
            case 564:Native950LeaguesLumbridge.runes(p,564,item.getAmount());break;
            case 561:mark(p,767,0);break;case 565:mark(p,887,0);break;
            case 55337:case 55338:mark(p,3387,0);break;case 55339:mark(p,3395,0);break;case 55340:mark(p,3457,0);break;
            case 566:Item cape=p.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_CAPE);
                if(cape!=null&&(cape.getId()>=38456&&cape.getId()<=38461||cape.getId()==39761))mark(p,3464,0);break;}
        Native950LeaguesGlobal.crafted(p,item.getId(),item.getAmount());
    }}
    static void runeBatch(Player p,int rune,int baseOutput,boolean backpackOnly){
        if(!backpackOnly)return;
        if(rune==558&&baseOutput>=140)mark(p,681,0);
        if(rune==9075&&baseOutput>=56)mark(p,728,0);
        if(rune==561&&baseOutput>=56)mark(p,774,0);
        if(rune==555&&baseOutput>=100)mark(p,842,0);
        if(rune==557&&baseOutput>=100)mark(p,996,0);
    }
    public static void produced(Player p,int skill,Item[] inputs,Item[] outputs){
        Event event=skill==Skills.CRAFTING?Event.CUT:skill==Skills.COOKING?Event.COOK:skill==Skills.SUMMONING?Event.SUMMON:null;
        if(outputs!=null)for(Item item:outputs)if(item!=null&&item.getAmount()>0){
            if(event!=null)event(p,event,item.getId(),inputs);
            Native950AchievementNecromancy.produced(p,skill,item.getId());
            Native950AchievementCrafting.produced(p,skill,item);
            Native950AchievementRegionalChains.made(p,skill,inputs,item);
            if(skill==Skills.MAGIC)Native950AchievementMagic.enchanted(p,inputs,item.getId());
            if(skill==Skills.FLETCHING){Native950AchievementRunecrafting.fletched(p,inputs,item.getId());Native950LeaguesGlobal.fletched(p,item.getId(),item.getAmount());}
            if(skill==Skills.CRAFTING){Native950LeaguesGlobal.spun(p,item.getId(),item.getAmount());if(item.getId()==1397)mark(p,981,0);if(item.getId()==1787)mark(p,792,0);if(item.getId()==1761)mark(p,791,0);}
            if(skill==Skills.COOKING){
                if(item.getId()==3144)mark(p,768,0);
                if(ready(p))Native950AchievementFishing.cooked(p,item.getId());
            }
            if(skill==Skills.HERBLORE){Native950LeaguesGlobal.brewed(p,item.getId(),item.getAmount());Native950LeaguesGlobal.potion(p,item.getId(),item.getAmount());}
            if(skill==Skills.DIVINATION){
                for(int id:TRANSMUTATIONS)if(item.getId()==id){mark(p,2530,0);break;}
                String name=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(item.getId()).getName().toLowerCase(Locale.ROOT);
                if(name.startsWith("sign of "))mark(p,2526,0);
                if(name.startsWith("portent of ")||name.startsWith("attuned portent of "))mark(p,2527,0);
            }
        }
        if(skill==Skills.HERBLORE&&inputs!=null&&inputs.length>=1&&inputs[0]!=null){
            Native950Production.Recipe clean=Native950Production.cleaning(inputs[0].getId());
            if(clean!=null&&clean.produced().length>0&&outputs!=null){
                int product=clean.produced()[0].getId();
                for(Item out:outputs)if(out!=null&&out.getId()==product&&out.getAmount()>0)
                    Native950LeaguesGlobal.cleaned(p,inputs[0].getId(),out.getAmount());
            }
        }
    }
    // Cache weave-grid outputs for resource, charm, memento and god-remnant transmutations.
    private static final int[] TRANSMUTATIONS={1521,335,440,442,1621,453,1519,1619,359,447,444,1617,44820,449,363,1517,451,1631,44822,44824,12159,7944,1515,12160,44826,44828,383,395,12163,21778,15264,1513,389,56398,44832,44830,15270,6571,55623,55625,55627,55629,55631,31421,31420,31419,31418};
    private Native950AchievementEvents(){}
}
