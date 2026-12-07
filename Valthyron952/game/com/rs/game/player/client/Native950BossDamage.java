package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.Utils;
import java.util.*;

/** Native boss damage. Timers are world ticks; target validity and prayers are resolved at landing. */
final class Native950BossDamage {
    static final boolean ORDINARY_ARMOUR_DR = false;
    private static final List<PendingHit> PENDING = new ArrayList<>();
    private static final List<Dot> DOTS = new ArrayList<>();
    private Native950BossDamage() { }

    static Native950BossFight.Result hit(Native950BossFight f, Player p, Native950BossAttack a) {
        return impact(f, f == null ? null : f.battle(), p, a, Native950BossClock.now());
    }
    private static boolean valid(Native950BossFight f, Native950BossBattle b, Player p, Native950BossAttack a) {
        if (p == null || !p.isNative950() || p.isDead() || p.hasFinished() || !p.isActive()) return false;
        if (b != null) {
            if (b.closed()) return false;
            if (b.instance() != null && (b.instance().released() || Native950Instances.of(p) != b.instance()
                    || !b.instance().containsTile(p))) return false;
            if (b.session() != null && !b.session().members().contains(p)) return false;
            if (b.arena() != null && !b.arena().contains(p)) {
                Native950BossInstances.Session session=b.session();
                if (!a.allowLobby() || session==null || session.instance().released()
                        || !session.members().contains(p) || Native950Instances.of(p)!=session.instance()
                        || !session.instance().containsTile(p)) return false;
            }
        }
        if (f != null && (f.npc().hasFinished() || !a.landsAfterDeath() && f.npc().isDead()
                || p.getPlane() != f.npc().getPlane() || !Native950QuestNpcs.visible(p, f.npc()))) return false;
        return f == null || b != null || f.distance(p) <= 16;
    }
    private static Native950BossFight.Result resolve(Native950BossFight f, Native950BossBattle b, Player p,
            Native950BossAttack a, double factor, long launch) {
        return resolveRolled(f,b,p,a,factor,launch,null);
    }
    private static Native950BossFight.Result resolveRolled(Native950BossFight f,Native950BossBattle b,Player p,
            Native950BossAttack a,double factor,long launch,Double rolled) {
        final boolean spire=f!=null&&f.encounter() instanceof Native950LaboratoryVerak&&a!=null&&"Magma spire".equals(a.name());
        final boolean protectedAtImpact=spire&&p!=null&&Native950CombatPrayer.protecting(p,Native950CombatStyles.MELEE);
        return Native950AchievementImpact.resolve(f,()->{
            Native950MoleShield.Impact moleShield=Native950MoleShield.capture(f,p,a);
            Native950DragonfireShield.Impact dragonfireShield=Native950DragonfireShield.capture(f,p,a);
            Native950BossFight.Result result=resolveRolledBody(f,b,p,a,factor,launch,rolled);
            if(spire)Native950AchievementLaboratory.spireLanded(f,p,a.name(),result,protectedAtImpact);
            Native950AchievementKalphiteKing.landed(f,p,a,result);
            Native950AchievementAminishiMinis.landed(f,p,a,result);
            Native950MoleShield.landed(moleShield,result);Native950DragonfireShield.landed(dragonfireShield,result);return result;
        });
    }
    private static Native950BossFight.Result resolveRolledBody(Native950BossFight f,Native950BossBattle b,Player p,
            Native950BossAttack a,double factor,long launch,Double rolled){
        if (a == null) throw new IllegalArgumentException("attack required");
        if (!valid(f,b,p,a)) return Native950BossFight.Result.refused(Native950BossFight.Result.INVALID_TARGET);
        Native950BossRandom random = f != null ? f.random() : b.random();
        Native950BossFight.Landing landing = new Native950BossFight.Landing(f,p,p,Native950BossClock.now(),launch);
        int style = a.type() == Native950BossAttack.Type.TYPELESS ? a.defenceType() : a.type().ordinal();
        boolean missed = false;
        if (a.accuracy() == Native950BossAttack.Accuracy.ROLL) {
            int accuracy = a.accuracyValue();
            if (accuracy < 0 && f != null) {
                accuracy = Native950BossProfiles.accuracy(f.profile(),style);
                if (accuracy < 0) accuracy = Native950CombatUnits.npcAccuracy(f.npc(),f.profile());
            }
            if (accuracy < 0) throw new IllegalStateException("Rolled hazard needs explicit accuracy: " + a.name());
            double[] armour = Native950CombatUnits.wornArmour(p);
            double total = 0; for (double piece : armour) total += piece;
            int rating = (int)Math.floor(Native950CombatPrayer.armourRating(p,total)*Native950BossStatus.armourFactor(p));
            double chance=Native950CombatUnits.hitChance(Native950CombatUnits.playerAffinity(armour,style),accuracy,rating);
            missed = !random.chance(f==null?chance:Native950TargetModifiers.hitChance(f.npc(),chance));
        }
        // A successful dodge has precedence over a normal miss and never consumes a defensive.
        // Attacks with an unavoidable on-miss hit (for example Vorago blue bombs) cannot be dodged.
        if(a.accuracy()==Native950BossAttack.Accuracy.ROLL&&a.onMiss()==null&&!a.instakill()
                &&Native950NecromancyAbilityExpansion.dodgeChance(p)>0&&Native950NecromancyAbilityExpansion.dodge(p,true,random.unit())){
            Native950MeleeCombat owner=f==null?Native950BossCombat.worldCombat():f.owner();
            int actual=owner.dodgedHit(f==null?null:f.npc(),p);
            if(actual<0)return Native950BossFight.Result.refused(Native950BossFight.Result.INVALID_TARGET);
            if(a.blockAnimation()&&f!=null)Native950SmithingSpikes.attacked(owner,p,f.npc(),style);
            if(a.blockAnimation())Native950BossCombat.autoRetaliate(owner,f==null?null:f.npc(),p);
            return new Native950BossFight.Result(true,true,0,false,false,Native950BossFight.Result.OK);
        }
        double lp = missed ? 0 : rolled != null ? rolled : a.lifePointsFunction() != null ? a.lifePointsFunction().applyAsDouble(landing,random)
                : random.between(a.minLifePoints(),a.maxLifePoints());
        if (!Double.isFinite(lp) || lp < 0) throw new IllegalStateException("Invalid boss damage for " + a.name());
        lp *= factor;
        if (a.instakill()) lp = p.getHitpoints() * 10.0;
        boolean hard = a.type() == Native950BossAttack.Type.TYPELESS && a.hardness() == Native950BossAttack.Hardness.HARD;
        if(missed)Native950DefensiveAbilities.received(p,hard);
        int reflect = 0;
        double prayerOnly=lp;
        if (!hard && !missed) {
            if(f!=null&&!a.instakill())lp*=Native950EkZekKil.incomingMultiplier(p,f.npc());
            if(f!=null)lp*=Native950TargetModifiers.factor(f.npc(),Native950TargetModifiers.Stat.DAMAGE_DEALT);
            if (f != null && style >= 0) lp *= Native950CombatPrayer.npcDamage(f.npc(),style,1000000) / 1000000.0;
            if (a.deflectable() && style >= 0) reflect = Native950CombatPrayer.reflected(p,style,(int)Math.floor(lp),random.unit());
            if (a.dragonfireTier() != null) {
                Native950Dragonfire.Resolution fire = Native950Dragonfire.resolve(p,a,lp);
                lp = fire.lifePoints;
                if (fire.message != null && !fire.message.isEmpty()) p.sendMessage(fire.message);
            } else if (style >= 0 && Native950CombatPrayer.protecting(p,style))
                lp *= 1.0-Native950PrayerCombatEquipment.protectionReduction(p,a.prayer(),a.prayerModifiers());
            prayerOnly=lp;
            // Wiki Defence: each level reduces typed damage by 0.1%, capped at 9.9%.
            if (a.type() != Native950BossAttack.Type.TYPELESS)
                lp *= Native950TankArmour.primaryMultiplier(p,style);
            lp = Native950PlayerDefensives.active().incoming(p,f==null?null:f.npc(),a,lp,prayerOnly);
        }
        if(hard&&!missed)lp=Native950PlayerDefensives.active().incoming(p,f==null?null:f.npc(),a,lp,prayerOnly);
        if (!Double.isFinite(lp) || lp < 0) throw new IllegalStateException("Invalid reduced boss damage");
        int damage = Native950CombatUnits.engine(lp,random.round());
        if (!hard) {
            damage=Native950DgRingCombat.reduce(p,Native950Fortitude.reduce(p,damage));
            if (f != null) damage=Native950MeleeAbilityExpansion.incoming(p,f.npc(),damage);
            damage=Native950NecromancyAbilityExpansion.incoming(p,damage,true,1);
            damage=Native950Abilities.incoming(p,damage);
            damage=Native950SerenSpells.incoming(p,damage);
            double spirit=Native950SpiritShields.incoming(p,damage*10.0,false);
            if(spirit!=damage*10.0)damage=Native950CombatUnits.engine(spirit,random.round());
        }
        Native950MeleeCombat owner=f==null?Native950BossCombat.worldCombat():f.owner();
        int before=p.getHitpoints(), hitIndex=p.getNextHits().size();
        int animateDeadStyle=a.type()==Native950BossAttack.Type.TYPELESS||a.instakill()||a.look()==Hit.HitLook.POISON_DAMAGE||a.look()==Hit.HitLook.REFLECTED_DAMAGE?-1:a.type().ordinal();
        int actual=owner.bossPlayerHit(f==null?null:f.npc(),p,damage,a.look(),a.blockAnimation(),a.bypasses(Native950BossAttack.Bypass.IMMORTALITY),a.bypasses(Native950BossAttack.Bypass.LIFE_SIGNS),animateDeadStyle);
        if(actual<0)return Native950BossFight.Result.refused(Native950BossFight.Result.INVALID_TARGET);
        // The legacy HitLook has no Necromancy member; native display uses the real attack type.
        if(a.type()==Native950BossAttack.Type.NECROMANCY&&p.getNextHits().size()>hitIndex)Native950BossHitDisplay.mark(p.getNextHits().get(hitIndex),actual==0?Native950BossHitDisplay.Kind.BLOCKED:Native950BossHitDisplay.of(a.type()));
        Native950BossFight.Result result=new Native950BossFight.Result(true,missed,actual*10,p.isDead(),
                damage>=before&&!p.isDead(),Native950BossFight.Result.OK);
        landing.setResult(result);
        Native950AchievementGwd1.landed(b,f,p,a.name(),missed,actual);
        Native950AchievementHeart.landed(b,p,a.name(),missed);
        Native950AchievementCombat.landed(b,f,p,a,missed);
        Native950AchievementSolak.landed(b,a.name(),missed);
        Native950AchievementAraxxor.landed(b,p,a,missed);
        if(reflect>0&&f!=null&&!f.npc().isDead()&&!f.defences().deflectImmune())
            Native950BossCombat.reflected(f,p,reflect);
        if(!missed&&!p.isDead()) {
            for(Native950BossAttack.Effect e:a.effects())switch(e.kind){
                case BIND: Native950BossStatus.bind(p,e.value);break;
                case STUN: Native950BossStatus.stun(p,e.value);break;
                case DRAIN: Native950BossPlayer.drainSkill(p,e.skill,e.value);break;
                case POISON: if(f!=null)poison(f,p,e.value,17,Native950BossDot.Decay.LINEAR);break;
                case ADRENALINE: Native950BossPlayer.addAdrenaline(p,e.value);break;
                case DEFENSIVE_RESET: Native950BossPlayer.defensiveReset(p,e.value);break;
            }
            for(java.util.function.Consumer<Native950BossFight.Landing> effect:a.onLand())effect.accept(landing);
        }
        if(missed&&a.onMiss()!=null)resolve(f,b,p,a.onMiss(),factor,launch);
        return result;
    }
    static Native950BossFight.Pending hitLater(Native950BossFight f,Player p,Native950BossAttack a,int ticks){
        return schedule(f,f==null?null:f.battle(),p,null,a,ticks);
    }
    static Native950BossFight.Pending projectileHit(Native950BossFight f,Player p,Native950BossAttack a,int graphic,Native950BossPresentation.Geometry g){
        int ticks=Native950BossPresentation.projectile(f.npc(),p,graphic,g);
        return hitLater(f,p,a,Math.max(ticks,a.telegraphTicks()));
    }
    static Native950BossFight.Pending tileHit(Native950BossFight f,Collection<WorldTile> tiles,Native950BossAttack a,int ticks){
        return schedule(f,f==null?null:f.battle(),null,tiles,a,ticks);
    }
    static Native950BossFight.Pending areaHit(Native950BossFight f,WorldTile centre,int radius,Native950BossAttack a,int ticks){
        return tileHit(f,tiles(centre,radius),a,ticks);
    }
    private static List<WorldTile> tiles(WorldTile c,int radius){
        if(c==null||radius<0||radius>64)throw new IllegalArgumentException("invalid hazard area");
        List<WorldTile> out=new ArrayList<>();
        for(int x=-radius;x<=radius;x++)for(int y=-radius;y<=radius;y++)out.add(new WorldTile(c.getX()+x,c.getY()+y,c.getPlane()));
        return out;
    }
    private static Native950BossFight.Pending schedule(Native950BossFight f,Native950BossBattle b,Player p,Collection<WorldTile> tiles,Native950BossAttack a,int ticks){
        if(ticks<0||a==null||f==null&&b==null)throw new IllegalArgumentException("invalid delayed hit");
        if(a.resolve()!=Native950BossAttack.Resolve.LANDING)throw new UnsupportedOperationException("Launch-resolved attacks need explicit snapshots");
        PendingHit hit=new PendingHit(f,b,p,tiles,a,ticks);PENDING.add(hit);return hit;
    }
    static List<Native950BossFight.Result> splitHit(Native950BossFight f,Collection<Player> players,Native950BossAttack a){
        List<Player> targets=new ArrayList<>();
        if(players!=null)for(Player p:players)if(!targets.contains(p)&&valid(f,f.battle(),p,a))targets.add(p);
        List<Native950BossFight.Result> results=new ArrayList<>();
        if(targets.isEmpty())return results;
        // One shared roll is divided between players actually present at impact.
        Native950BossFight.Landing landing=new Native950BossFight.Landing(f,targets.get(0),targets.get(0),f.now(),f.now());
        double rolled=a.lifePointsFunction()!=null?a.lifePointsFunction().applyAsDouble(landing,f.random()):f.random().between(a.minLifePoints(),a.maxLifePoints());
        for(Player p:targets)results.add(resolveFixed(f,p,a,rolled/targets.size()));
        return results;
    }
    private static Native950BossFight.Result resolveFixed(Native950BossFight f,Player p,Native950BossAttack a,double lp){
        return resolveRolled(f,f.battle(),p,a,1,f.now(),lp);
    }
    private static Native950BossFight.Result impact(Native950BossFight f,Native950BossBattle b,Player p,Native950BossAttack a,long launch){
        if(a.splash()==Native950BossAttack.Splash.NONE||!valid(f,b,p,a))return resolve(f,b,p,a,1,launch);
        WorldTile centre=new WorldTile(p);List<Player> targets=new ArrayList<>();targets.add(p);
        for(Player other:candidates(f,b))if(other!=p&&valid(f,b,other,a)&&other.getPlane()==centre.getPlane()
                &&Math.max(Math.abs(other.getX()-centre.getX()),Math.abs(other.getY()-centre.getY()))<=a.splashRadius())targets.add(other);
        Native950BossRandom random=f==null?b.random():f.random();
        Native950BossFight.Landing landing=new Native950BossFight.Landing(f,p,p,Native950BossClock.now(),launch);
        double roll=a.lifePointsFunction()==null?random.between(a.minLifePoints(),a.maxLifePoints()):a.lifePointsFunction().applyAsDouble(landing,random);
        Native950BossFight.Result primary=null;
        for(Player target:targets){double factor=a.splash()==Native950BossAttack.Splash.SPLIT_EVENLY?1.0/targets.size():1;
            if(a.splash()==Native950BossAttack.Splash.FALLOFF)factor=Math.max(0,1-a.falloffPerTile()*Math.max(Math.abs(target.getX()-centre.getX()),Math.abs(target.getY()-centre.getY())));
            Native950BossFight.Result result=resolveRolled(f,b,target,a,factor,launch,roll);if(target==p)primary=result;}
        return primary;
    }
    private static final class PendingHit implements Native950BossFight.Pending {
        final Native950BossFight f;final Native950BossBattle b;Player p;final Set<WorldTile> tiles;final Native950BossAttack a;
        final long due,launch;boolean cancelled,landed;
        PendingHit(Native950BossFight f,Native950BossBattle b,Player p,Collection<WorldTile> tiles,Native950BossAttack a,int delay){
            this.f=f;this.b=b;this.p=p;this.a=a;this.launch=Native950BossClock.now();this.due=launch+delay;
            this.tiles=tiles==null?null:new HashSet<WorldTile>();if(tiles!=null)for(WorldTile tile:tiles)this.tiles.add(new WorldTile(tile));
        }
        public void cancel(){cancelled=true;}
        public void retarget(Player target){if(!cancelled&&!landed&&tiles==null)p=target;}
        public boolean landed(){return landed;}
        public long dueTick(){return due;}
        void step(){
            if(cancelled||landed)return;
            if(tiles==null){Native950BossFight.Result result=impact(f,b,p,a,launch);landed=result.applied();cancelled=!landed;}
            else{for(Player target:candidates(f,b))if(tiles.contains(new WorldTile(target)))resolve(f,b,target,a,1,launch);landed=true;}
        }
    }
    private static List<Player> candidates(Native950BossFight f,Native950BossBattle b){
        LinkedHashSet<Player> result=new LinkedHashSet<>();
        if(f!=null)result.addAll(f.eligible());
        if(b!=null){result.addAll(b.roster().members());result.addAll(b.participants().keySet());}
        return new ArrayList<>(result);
    }
    static void tickPending(Native950BossFight f){
        for(PendingHit p:new ArrayList<>(PENDING))if(p.f==f&&p.due<=Native950BossClock.now()){PENDING.remove(p);p.step();}
        for(Dot d:new ArrayList<>(DOTS))if(d.f==f)d.step();
        PENDING.removeIf(p->p.cancelled);DOTS.removeIf(d->!d.active);
    }
    static void cancel(Native950BossFight f,Player p){
        for(PendingHit h:PENDING)if(h.f==f&&(p==null||h.p==p))h.cancel();
        for(Dot d:DOTS)if(d.f==f&&(p==null||d.p==p))d.cancel();
        PENDING.removeIf(h->h.cancelled);DOTS.removeIf(d->!d.active);
    }
    static void cancelAll(Native950BossFight f){cancel(f,null);}
    /** Already launched projectiles explicitly marked by the encounter can survive source death. */
    static void cancelOnSourceDeath(Native950BossFight f){cancelOnSourceDeath(f,null);}
    static void cancelOnSourceDeath(Native950BossFight f,Player p){
        for(PendingHit h:PENDING)if(h.f==f&&(p==null||h.p==p)&&!h.a.landsAfterDeath())h.cancel();
        for(Dot d:DOTS)if(d.f==f&&(p==null||d.p==p))d.cancel();
        PENDING.removeIf(h->h.cancelled);DOTS.removeIf(d->!d.active);
    }
    static Native950BossFight.Dot dot(Native950BossFight f,Player p,Native950BossDot spec){
        if(f==null||p==null||spec==null)throw new IllegalArgumentException("invalid DoT");
        Dot old=find(f,p,spec.key());
        if(old!=null){if(spec.stacking()==Native950BossDot.Stacking.REFRESH){old.spec=spec;old.count=0;old.next=f.now()+spec.interval();return old;}
            if(spec.stacking()==Native950BossDot.Stacking.REPLACE)old.cancel();}
        Dot d=new Dot(f,p,spec);DOTS.add(d);return d;
    }
    private static Dot find(Native950BossFight f,Player p,String key){for(Dot d:DOTS)if(d.active&&d.f==f&&d.p==p&&d.spec.key().equals(key))return d;return null;}
    static Native950BossFight.Dot dot(Native950BossFight f,Player p,String key){Dot d=find(f,p,key);return d==null?INERT_DOT:d;}
    static void freedom(Player p){for(Dot d:DOTS)if(d.p==p&&d.spec.freedomClears())d.cancel();}
    static void clearDot(Native950BossFight f,Player p,String key){for(Dot d:DOTS)if(d.f==f&&d.p==p&&d.spec.key().equals(key))d.cancel();}
    static Native950BossFight.Dot poison(Native950BossFight f,Player p,int start,int cadence,Native950BossDot.Decay decay){
        if(start<=0||cadence<=0||decay==null)throw new IllegalArgumentException("invalid poison");
        if(decay==Native950BossDot.Decay.WIKI_WEAPON_POISON)throw new UnsupportedOperationException("Weapon poison requires its ability-damage range; use an explicit DoT specification");
        if(p.getPoisonImmune()>Utils.currentTimeMillis()||Native950InventionCombatPerks.venomblood(p))return INERT_DOT; // BIG8 invention: Venomblood
        Dot existing=find(f,p,"poison");
        if(existing!=null&&existing.poisonStrength!=null){existing.poisonStrength[0]=Math.max(start,existing.poisonStrength[0]);return existing;}
        final int[] strength={start};
        Native950BossDot spec=Native950BossDot.builder("poison").interval(cadence).maxHits(0)
                .type(Native950BossAttack.Type.TYPELESS,Native950BossAttack.Hardness.SOFT)
                .lifePoints((l,r)->strength[0]).onTick(l->{if(decay!=Native950BossDot.Decay.NONE)strength[0]=Math.max(0,strength[0]-10);})
                .clearWhen(target->target.getPoisonImmune()>Utils.currentTimeMillis()||strength[0]<=0).build();
        Dot active=(Dot)dot(f,p,spec);active.poisonStrength=strength;return active;
    }
    private static final class Dot implements Native950BossFight.Dot{
        final Native950BossFight f;final Player p;Native950BossDot spec;int count;long next;boolean active=true;int[] poisonStrength;
        Dot(Native950BossFight f,Player p,Native950BossDot spec){this.f=f;this.p=p;this.spec=spec;next=f.now()+spec.interval();}
        public void cancel(){active=false;}
        public int hitsLanded(){return count;}
        public boolean active(){return active;}
        void step(){
            if(!active)return;
            if(p.isDead()||p.hasFinished()||f.battle()!=null&&f.battle().closed()||spec.clearWhen()!=null&&spec.clearWhen().test(p)){cancel();return;}
            if(spec.untilTick()>0&&f.now()>=spec.untilTick()){expire();return;}
            if(f.now()<next)return;next=f.now()+spec.interval();
            Native950BossAttack.Builder attack=Native950BossAttack.of(spec.type()).name(spec.key()).lifePoints(spec.lifePoints())
                    .accuracy(Native950BossAttack.Accuracy.ALWAYS).prayer(0).deflectable(false).blockAnimation(false);
            if(spec.hardness()!=null)attack.hardness(spec.hardness());
            Native950BossFight.Result result=hit(f,p,attack.build());
            if(!result.applied()){cancel();return;}count++;
            Native950BossFight.Landing landing=new Native950BossFight.Landing(f,p,p,f.now(),f.now());landing.setResult(result);
            if(spec.onTick()!=null)spec.onTick().accept(landing);
            if(spec.maxHits()>0&&count>=spec.maxHits())expire();
        }
        void expire(){active=false;if(spec.onExpire()!=null&&!p.isDead())spec.onExpire().accept(new Native950BossFight.Landing(f,p,p,f.now(),f.now()));}
    }
    private static final Native950BossFight.Dot INERT_DOT=new Native950BossFight.Dot(){public void cancel(){}public int hitsLanded(){return 0;}public boolean active(){return false;}};
    static int damageNpc(Native950BossFight f,NPC other,double lp,Hit.HitLook look){return Native950BossCombat.damageNpc(f,other,lp,look);}
    static void heal(Native950BossFight f,NPC npc,int lp){
        if(f==null||npc==null||lp<=0||npc.isDead()||npc.hasFinished()||Native950BossBattle.of(npc)!=f.battle())return;
        npc.heal(Native950CombatUnits.engine(lp,f.random().round()));
    }
    static Native950BossFight.Result hazardHit(Native950BossBattle b,Player p,Native950BossAttack a){return resolve(null,b,p,a,1,Native950BossClock.now());}
    static Native950BossFight.Pending hazardTiles(Native950BossBattle b,Collection<WorldTile> tiles,Native950BossAttack a,int ticks){return schedule(null,b,null,tiles,a,ticks);}
    static Native950BossFight.Pending hazardArea(Native950BossBattle b,WorldTile c,int r,Native950BossAttack a,int ticks){return hazardTiles(b,tiles(c,r),a,ticks);}
    static void battleStep(Native950BossBattle b){for(PendingHit h:new ArrayList<>(PENDING))if(h.f==null&&h.b==b&&h.due<=Native950BossClock.now()){PENDING.remove(h);h.step();}}
    static void battleClosed(Native950BossBattle b){for(PendingHit h:PENDING)if(h.b==b)h.cancel();for(Dot d:DOTS)if(d.f.battle()==b)d.cancel();PENDING.removeIf(h->h.cancelled);DOTS.removeIf(d->!d.active);}
}

