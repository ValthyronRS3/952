package com.rs.game.player.client;

import com.rs.game.player.Skills;
import java.util.*;
import java.util.function.Consumer;

/** Immutable cited attack tables; invalid or unsupported mechanics fail at load, never silently disappear. */
final class Native950BossAttacks {
    private static final Map<String,Native950BossAttacks> CACHE=new HashMap<String,Native950BossAttacks>();
    private final Map<String,Native950BossAttack> attacks=new LinkedHashMap<String,Native950BossAttack>();
    private final Map<String,Integer> telegraphs=new HashMap<String,Integer>(),cooldowns=new HashMap<String,Integer>(),constants=new HashMap<String,Integer>();
    private final Map<String,LinkedHashMap<String,Double>> pools=new HashMap<String,LinkedHashMap<String,Double>>();
    private Native950BossAttacks() { }
    static synchronized Native950BossAttacks load(String key) {
        Native950BossAttacks a=CACHE.get(key);
        if(a==null){a=parse(Native950BossDataTable.load(key,"attacks.tsv"));CACHE.put(key,a);}return a;
    }
    static Native950BossAttacks parse(List<Map<String,String>> rows) {
        Native950BossAttacks table=new Native950BossAttacks(); Set<String> seen=new HashSet<String>();
        for(Map<String,String> m:rows){
            String name=v(m,"attack"),quote=v(m,"quote"),approx=v(m,"approx");
            if(!seen.add(name))throw new IllegalArgumentException("Duplicate attack " + name);
            v(m,"page");v(m,"section");
            if(Long.parseLong(v(m,"revid"))<=0||"-".equals(quote))throw new IllegalArgumentException("Attack needs wiki revision and quote: "+name);
            if(!"-".equals(approx)&&!approx.matches("APX-[a-zA-Z0-9-]+"))throw new IllegalArgumentException("Bad approximation approval: "+approx);
            int min=i(m,"minLp"),max=i(m,"maxLp"),telegraph=i(m,"telegraphTicks"),cooldown=i(m,"cooldownTicks");
            if(telegraph<0||cooldown<0)throw new IllegalArgumentException("Negative attack timing "+name);
            if(name.startsWith("const:")){
                if(name.length()==6||min!=max)throw new IllegalArgumentException("Invalid constant "+name);
                table.constants.put(name.substring(6),min);continue;
            }
            Native950BossAttack.Builder b=Native950BossAttack.of(Native950BossAttack.Type.valueOf(v(m,"type"))).name(name).range(min,max).telegraphTicks(telegraph)
                    .accuracy(Native950BossAttack.Accuracy.valueOf(v(m,"accuracy"))).resolveAt(Native950BossAttack.Resolve.valueOf(v(m,"resolve")));
            if(max>Native950BossAttack.DISPLAY_MAX)b.oversized();
            if(m.containsKey("landsAfterDeath"))b.landsAfterDeath(Native950BossDataTable.bool(m,"landsAfterDeath"));
            String hardness=v(m,"hardness"),prayer=v(m,"prayer"),splash=v(m,"splash");
            if(!"-".equals(hardness))b.hardness(Native950BossAttack.Hardness.valueOf(hardness));
            if(prayer.startsWith("TIER:"))b.dragonfire(prayer.substring(5));else b.prayer(Double.parseDouble(prayer));
            if(!"-".equals(splash)){
                String[] f=splash.split(":",-1);if(f.length<2||f.length>3)throw new IllegalArgumentException("Bad splash "+splash);
                b.splash(Integer.parseInt(f[0]),Native950BossAttack.Splash.valueOf(f[1]),f.length==3?Double.parseDouble(f[2]):0);
            }
            String effects=v(m,"effects");if(!"-".equals(effects))for(String effect:effects.split(";",-1))effect(b,effect);
            table.attacks.put(name,b.build());table.telegraphs.put(name,telegraph);table.cooldowns.put(name,cooldown);
            String weights=v(m,"weights");if(!"-".equals(weights))for(String part:weights.split(",",-1)){
                String[] f=part.split(":",-1);if(f.length!=2||f[0].isEmpty())throw new IllegalArgumentException("Bad weight "+part);
                double w=Double.parseDouble(f[1]);if(!(w>0)||Double.isInfinite(w))throw new IllegalArgumentException("Nonpositive/nonfinite weight "+part);
                LinkedHashMap<String,Double> pool=table.pools.get(f[0]);if(pool==null){pool=new LinkedHashMap<String,Double>();table.pools.put(f[0],pool);}
                if(pool.put(name,w)!=null)throw new IllegalArgumentException("Duplicate pool member "+name);
            }
        }
        return table;
    }
    private static void effect(Native950BossAttack.Builder b,String text){
        String[] chanceParts=text.split("@",-1);if(chanceParts.length>2)throw new IllegalArgumentException("Bad effect "+text);
        final double chance=chanceParts.length==2?Double.parseDouble(chanceParts[1]):1;
        if(!(chance>=0&&chance<=1))throw new IllegalArgumentException("Bad effect probability "+text);
        String[] f=chanceParts[0].split(":",-1);if(f.length<2)throw new IllegalArgumentException("Bad effect "+text);
        final int amount=Integer.parseInt(f[f.length-1]);
        if(amount<=0&&!"adrenaline".equals(f[0]))throw new IllegalArgumentException("Nonpositive effect "+text);
        if("poison".equals(f[0])){
            if(f.length!=2||chance!=1)throw new IllegalArgumentException("Probabilistic poison requires an explicit cadence/decay in the encounter: "+text);
            b.poisons(amount);return;
        }
        final Consumer<Native950BossFight.Landing> apply;
        switch(f[0]){
            case "graphic": requireArity(f,2); apply=l->l.fight().graphic(l.target(),amount);break;
            case "bind": requireArity(f,2); apply=l->l.fight().bind(l.target(),amount);break;
            case "stun": requireArity(f,2); apply=l->l.fight().stun(l.target(),amount);break;
            case "prayerDrain": requireArity(f,2); apply=l->l.fight().drainPrayer(l.target(),amount);break;
            case "summoningDrain": requireArity(f,2); apply=l->l.fight().drainSummoning(l.target(),amount);break;
            case "adrenaline": requireArity(f,2); if(amount==0)throw new IllegalArgumentException("Zero adrenaline effect");apply=l->Native950BossPlayer.addAdrenaline(l.target(),amount);break;
            case "defensiveReset": requireArity(f,2);apply=l->l.fight().defensiveReset(l.target(),amount);break;
            case "drain":
                final List<Integer> skills=new ArrayList<Integer>();
                if(f.length==4&&"all-but".equals(f[1])){
                    Set<Integer> excluded=new HashSet<Integer>();for(String skill:f[2].split(","))excluded.add(skill(skill));
                    for(int n=0;n<Skills.SKILL_NAME.length;n++)if(!excluded.contains(n))skills.add(n);
                }else{requireArity(f,3);skills.add(skill(f[1]));}
                apply=l->{for(int skill:skills)l.fight().drainSkill(l.target(),skill,amount);};break;
            default: throw new IllegalArgumentException("Unsupported boss effect "+text);
        }
        b.onLand(l->{if(l.fight()!=null&&l.target()!=null&&(chance==1||l.fight().random().chance(chance)))apply.accept(l);});
    }
    private static int skill(String value){int s=Integer.parseInt(value);if(s<0||s>=Skills.SKILL_NAME.length)throw new IllegalArgumentException("Bad skill "+value);return s;}
    private static void requireArity(String[] f,int n){if(f.length!=n)throw new IllegalArgumentException("Bad effect arity "+Arrays.toString(f));}
    Native950BossAttack attack(String name){Native950BossAttack a=attacks.get(name);if(a==null)throw new IllegalArgumentException("Unknown attack "+name);return a;}
    String pick(Native950BossRandom random,String pool){LinkedHashMap<String,Double> p=pools.get(pool);if(p==null)throw new IllegalArgumentException("Unknown attack pool "+pool);List<String> names=new ArrayList<String>(p.keySet());double[] w=new double[names.size()];for(int i=0;i<w.length;i++)w[i]=p.get(names.get(i));return random.weighted(names,w);}
    int telegraphTicks(String name){attack(name);return telegraphs.get(name);}
    int cooldownTicks(String name){attack(name);return cooldowns.get(name);}
    int constant(String name){Integer n=constants.get(name);if(n==null)throw new IllegalArgumentException("Unknown attack constant "+name);return n;}
    List<String> names(){return Collections.unmodifiableList(new ArrayList<String>(attacks.keySet()));}
    private static String v(Map<String,String> m,String k){return Native950BossDataTable.required(m,k);}
    private static int i(Map<String,String> m,String k){return Native950BossDataTable.integer(m,k);}
}