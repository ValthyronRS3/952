from pathlib import Path
import shutil,sys,hashlib
root=Path(__file__).resolve().parents[2];base=root/'Valthyron952/game/com/rs/game/player/client';stage=root/'tools/skills-authenticity/dg-reward-stage';stage.mkdir(exist_ok=True)
def read(p):return p.read_bytes().decode('latin1').replace('\r\n','\n')
def save(p,s):p.write_bytes(s.replace('\n','\r\n').encode('latin1'))
def patch(s,old,new):assert s.count(old)==1,(old,s.count(old));return s.replace(old,new)
s=read(base/'Native950DungeoneeringRewards.java')
a=s.index('/**');b=s.index('public final class',a)
s=s[:a]+'''/**
 * Pure floor reward arithmetic, shared with the original950 completion screen933.
 * Current Wiki Winterface describes successive complexity/death penalties. The main
 * Dungeoneering page still gives conflicting summed algebra. Paired scripts3267/3276
 * resolve this for our client: integer basis-point sum, complexity scale, death scale,
 * then base XP. The two scripts also apply the earned death-reduction stacks.
 * Server-supplied mob percentages use truncated basis points; no unbalanced-party
 * modifier is invented. Floor/level XP and token rates retain their Wiki sources.
 */
'''+s[b:]
a=s.index('        double rooms = 0.0;');b=s.index('\n    /** Complexity',a)
s=s[:a]+'''        return (sizeBasisPoints(size)+difficultyBasisPoints(size,1,1)+bonusRoomsBasisPoints(size,bonusRoomsOpened,bonusRoomsTotal)
                +mobsBasisPoints(size,mobsKilled,mobsSpawned)+floorBoostBasisPoints(floorXpStacks))/10000.0;
    }
    public static int sizeBasisPoints(int size){if(!validSize(size))throw new IllegalArgumentException("Unknown dungeon size "+size);return new int[]{0,25000,50000}[size];}
    public static int roomFraction(int opened,int total){return opened<=0||total<=0?0:(int)Math.min(10000L,(long)opened*10000/total);}
    public static int bonusRoomsBasisPoints(int size,int opened,int total){if(!validSize(size))throw new IllegalArgumentException("Unknown dungeon size "+size);return roomFraction(opened,total)*new int[]{6000,11000,36000}[size]/10000;}
    public static int mobsBasisPoints(int size,int killed,int spawned){if(!validSize(size))throw new IllegalArgumentException("Unknown dungeon size "+size);if(spawned<=0)return 0;
        long all=(long)spawned*4,done=Math.max(0,Math.min(all,(long)killed*5));return -1000+(int)(done*new int[]{2000,3000,4000}[size]/all);}
    public static int difficultyBasisPoints(int size,int players,int difficulty){return (int)Math.round(difficultyBonus(size,players,difficulty)*10000);}
    public static int floorBoostBasisPoints(int stacks){return Math.min(12,Math.max(0,stacks))*2500;}
    public static int deathBasisPoints(int deaths,int reductionStacks){return Math.min(10000,10000-Math.min(4,Math.max(0,deaths))*600+Math.min(12,Math.max(0,reductionStacks))*100);}
    public static int complexityBasisPoints(int complexity){if(!validComplexity(complexity))throw new IllegalArgumentException("Unknown complexity "+complexity);return complexity==COMPLEXITY_LOW?2500:10000;}
'''+s[b:]
a=s.index('    /** Penalty percentage');b=s.index('\n    public static int finalXp(',a)
s=s[:a]+'''    /** Effective fraction lost after both independent factors. */
    public static double penaltyPercent(int complexity,int deaths){return penaltyFactor(complexity,deaths)-1.0;}
    public static double penaltyFactor(int complexity,int deaths){return complexityFactor(complexity)*deathFactor(deaths);}
'''+s[b:]
a=s.index('        double total = 1.0 + bonusPercent(');b=s.index('\n    /**',a)
s=s[:a]+'''        return finalXp(floor,level,size,complexity,deaths,bonusRoomsOpened,bonusRoomsTotal,mobsKilled,mobsSpawned,floorXpStacks,1,1,0);
    }
'''+s[b:]
a=s.index('        double bonus = bonusPercent(');b=s.index('\n    /** The WINterface lines',a)
s=s[:a]+'''        return finalXp(floor,level,size,complexity,deaths,bonusRoomsOpened,bonusRoomsTotal,mobsKilled,mobsSpawned,floorXpStacks,players,difficulty,0);
    }
    /** Same ordered integer scales as933/3276; one source for earned and displayed rewards. */
    public static int finalXp(int floor,int level,int size,int complexity,int deaths,int bonusRoomsOpened,int bonusRoomsTotal,
                              int mobsKilled,int mobsSpawned,int floorXpStacks,int players,int difficulty,int deathReductionStacks){
        long modifier=10000L+sizeBasisPoints(size)+bonusRoomsBasisPoints(size,bonusRoomsOpened,bonusRoomsTotal)
                +difficultyBasisPoints(size,players,difficulty)+mobsBasisPoints(size,mobsKilled,mobsSpawned)+floorBoostBasisPoints(floorXpStacks);
        modifier=modifier*complexityBasisPoints(complexity)/10000;
        modifier=modifier*deathBasisPoints(deaths,deathReductionStacks)/10000;
        return (int)Math.max(0,Math.min(Integer.MAX_VALUE,(long)baseXp(floor,level)*modifier/10000));
    }
'''+s[b:]
save(stage/'Native950DungeoneeringRewards.java',s)
s=read(base/'Native950Dungeoneering.java')
s=patch(s,'        int partySize = 1;','        int partySize = 1, deathReductionStacks;')
s=patch(s,'        ROOM_OWNERS[room] = p; s.run = run;','        run.deathReductionStacks=s.progress.buffStacks(Native950DungeoneeringProgress.BUFF_DEATH_PENALTY);\n        ROOM_OWNERS[room] = p; s.run = run;')
s=patch(s,'                run.generated = f; run.partySize = party.size();','                run.generated = f; run.partySize = party.size();\n                run.deathReductionStacks=s.progress.buffStacks(Native950DungeoneeringProgress.BUFF_DEATH_PENALTY);')
s=patch(s,'                        floorXpStacks, partySize, generated.difficulty);','                        floorXpStacks, partySize, generated.difficulty, deathReductionStacks);')
s=patch(s,'                    0, 0, objectives.total - objectives.remaining(), objectives.total, floorXpStacks);','                    0, 0, objectives.total - objectives.remaining(), objectives.total, floorXpStacks,1,1,deathReductionStacks);')
save(stage/'Native950Dungeoneering.java',s)
s=read(base/'Native950DungeoneeringAcceptance.java')
s=s.replace('// Dungeoneering#Ending a dungeon: "Penalty percentage = Complexity + Deaths"; the two penalties are\n        // summed with each other and the sum is applied multiplicatively, so Low + four deaths leaves 1%.','// Original950 scripts3267/3276 apply complexity then deaths; the main Wiki summed algebra conflicts.\n        // Low plus four deaths therefore leaves 0.25 * 0.76 = 19%.')
s=s.replace('COMPLEXITY_LOW,4) - 0.01','COMPLEXITY_LOW,4) - 0.19').replace('must leave 1%','must leave 19%').replace('the summed -75% complexity / -6%-per-death penalty','successive -75% complexity / -6%-per-death penalties')
save(stage/'Native950DungeoneeringAcceptance.java',s)
s=read(root/'Valthyron952/tests/modern947/Native950DungeoneeringFourthPassTest.java')
s=s.replace('// Dungeoneering#Ending a dungeon states the combination as algebra: the two penalties are summed\n        // with each other ("Penalty percentage = Complexity + Deaths") and the sum multiplies the total.','// Current950 scripts3267/3276 apply separate scales; this resolves conflicting main-Wiki algebra.')
s=s.replace('assertEquals(-0.99, Native950DungeoneeringRewards.penaltyPercent','assertEquals(-0.81, Native950DungeoneeringRewards.penaltyPercent').replace('assertEquals(0.01, Native950DungeoneeringRewards.penaltyFactor','assertEquals(0.19, Native950DungeoneeringRewards.penaltyFactor')
s=s.replace('// A low-complexity floor with four deaths pays 1% of the total modifier, not 0.25 x 0.76 = 19%.','// Low complexity and four deaths preserve19% of the total modifier.').replace('164 * 1.85 * 0.01','164 * 1.85 * 0.19')
save(stage/'Native950DungeoneeringFourthPassTest.java',s)
sys.dont_write_bytecode=True;sys.path.insert(0,str(root/'tools'));from cache950 import archive
resources=stage/'resources/native950';resources.mkdir(parents=True,exist_ok=True)
pins=[]
for id in [3267,3273,3274,3276]:
 raw=archive(12,id)[0];pins.append('12.'+str(id)+'.0='+hashlib.sha256(raw).hexdigest())
(resources/'dg-reward-math-950.properties').write_text('count='+str(len(pins))+'\n'+'\n'.join(pins)+'\n')
print('Staged native933 ordered reward arithmetic and saved death-reduction snapshot')
