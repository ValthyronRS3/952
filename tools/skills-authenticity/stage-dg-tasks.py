from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2];base=root/'Valthyron952/game/com/rs/game/player/client';stage=root/'tools/skills-authenticity/dg-tasks-stage';stage.mkdir(exist_ok=True)
def read(n):return (base/n).read_bytes().decode('latin1').replace('\r\n','\n')
def save(n,s):(stage/n).write_bytes(s.replace('\n','\r\n').encode('latin1'))
def patch(s,old,new):assert s.count(old)==1,(old,s.count(old));return s.replace(old,new)
s=read('Native950Dungeoneering.java')
s=patch(s,'        Native950DgResourceDungeons.tick(p);','        Native950DgResourceDungeons.tick(p);\n        Native950DgTasks.tick(p);')
s=patch(s,'        int floor = run.floor;','        int floor = run.floor, actualDeaths = run.deaths;')
s=patch(s,'        Reward reward = allowReward ? s.claim() : null;','        Reward reward = allowReward ? s.claim() : null;\n        if(reward!=null)Native950DgTasks.completedFloor(p,run,actualDeaths);')
s=patch(s,'        int partySize = 1;','        int partySize = 1;\n        final long taskStartMillis=com.rs.utils.Utils.currentTimeMillis();\n        int taskStartingCoins,taskLastLoadout=-1;int[] taskLastBindings;boolean taskCoinsPaid,taskAmmo225;')
s=patch(s,'                run.generated = f; run.partySize = party.size();','                run.generated = f; run.partySize = party.size();\n                run.taskStartingCoins=Native950DgTasks.completedTasks(m)*100;')
s=patch(s,'            if (m.getNative950Combat() == null) return "Dungeoneering combat is not available yet.";','            if (m.getNative950Combat() == null) return "Dungeoneering combat is not available yet.";\n            if(!Native950DgTasks.prepare(m))return "Your Daemonheim task progress cannot be saved right now.";')
save('Native950Dungeoneering.java',s)
s=read('Native950DgBossEncounter.java');s=patch(s,'run.bossDefeated=true;if(run.generated!=null)','run.bossDefeated=true;Native950DgTasks.bossDefeated(player,run);if(run.generated!=null)');save('Native950DgBossEncounter.java',s)
s=read('Native950DgBinds.java')
s=patch(s,'p.getTemporaryAttributtes().put(ACTIVE,s.selected);return true;}','p.getTemporaryAttributtes().put(ACTIVE,s.selected);Native950DgTasks.boundAtStart(p);return true;}')
s=patch(s,'if(!apply(p,s,set,false))return false;p.getTemporaryAttributtes().put(ACTIVE,set);return true;}','if(!apply(p,s,set,false))return false;p.getTemporaryAttributtes().put(ACTIVE,set);Native950DgTasks.switched(p,s,set);return true;}')
save('Native950DgBinds.java',s)
s=read('Native950AchievementsUi.java');s=patch(s,'        Native950FletchingMasterwork.publish(player);','        Native950FletchingMasterwork.publish(player);\n        Native950DgTasks.publish(player);');save('Native950AchievementsUi.java',s)
s=read('Native950DaemonheimResources.java')
s=patch(s,'            r=FLOOR_FACILITIES.computeIfAbsent(floor,f->new Resources(f,0,0,0));','''            if(object.getId()>=49971&&object.getId()<=49991){
                if(World.getObjectWithType(object,object.getType())!=object)return;
                r=new Resources(floor,0,0,0);r.range=object;
                r.rangeTier=object.getId()==49971?-1:(object.getId()-(object.getId()>=49982?49982:49972));
                FLOOR_NODES.put(object,r);
            }else r=FLOOR_FACILITIES.computeIfAbsent(floor,f->new Resources(f,0,0,0));''')
s=patch(s,'        World.spawnObject(next);r.objects.remove(old);r.objects.add(next);','        World.spawnObject(next);r.objects.remove(old);r.objects.add(next);\n        if(r.floor!=null&&FLOOR_NODES.remove(old)==r)FLOOR_NODES.put(next,r);')
s=patch(s,'                if(!Native950Skilling.consumeItem(p,17682+2*tier,1))return;\n                r.rangeTier=tier;replace(r,r.range,49972+tier);r.range=World.getObjectWithSlot(r.range,2);return;','''                final Resources range=r;final int rangeType=object.getType(),rotation=object.getRotation();final WorldTile source=new WorldTile(object);
                Native950QuestExchange.exchange(p,new Item[]{new Item(17682+2*tier,1)},new Item[0],()->range.rangeTier,
                    ()->usable(p,range)&&range.range==object&&object.getId()==49971&&object.getType()==rangeType&&object.getRotation()==rotation&&object.matches(source)
                        &&World.getObjectWithType(source,rangeType)==object&&Native950Mining.inReach(p,object)&&p.getSkills().getLevel(Skills.FIREMAKING)>=required(tier),
                    ()->{range.rangeTier=tier;replace(range,object,49972+tier);range.range=World.getObjectWithSlot(source,2);});return;''')
s=patch(s,'new ResourceAction(r,object,npc,mode,tier,new WorldTile(p))','new ResourceAction(p,r,object,npc,mode,tier,new WorldTile(p))')
s=patch(s,'        ResourceAction(Resources r,WorldObject object,NPC npc,int mode,int tier,WorldTile origin){','        final Object controller,channel;\n        ResourceAction(Player p,Resources r,WorldObject object,NPC npc,int mode,int tier,WorldTile origin){\n            controller=p.getControlerManager().getControler();channel=p.getRealChannel();')
s=patch(s,'        final Object controller,channel;','        final Object controller,channel;final int objectId,objectType,objectRotation,npcId,rangeTier;final WorldTile sourceTile;')
s=patch(s,'            controller=p.getControlerManager().getControler();channel=p.getRealChannel();','''            controller=p.getControlerManager().getControler();channel=p.getRealChannel();
            objectId=object==null?-1:object.getId();objectType=object==null?-1:object.getType();objectRotation=object==null?-1:object.getRotation();
            npcId=npc==null?-1:npc.getId();sourceTile=object==null?(npc==null?null:new WorldTile(npc)):new WorldTile(object);rangeTier=r.rangeTier;''')
s=patch(s,'            if(!usable(p,r)||!p.matches(origin)','            if(controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||!usable(p,r)||!p.matches(origin)')
s=patch(s,'if(object!=null&&(!Native950Mining.current(object)||!Native950Mining.inReach(p,object)))','if(object!=null&&(World.getObjectWithType(object,object.getType())!=object||!Native950Mining.current(object)||!Native950Mining.inReach(p,object)))')
s=patch(s,'            if(object!=null&&(World.getObjectWithType','            if(object!=null&&(object.getId()!=objectId||object.getType()!=objectType||object.getRotation()!=objectRotation||!object.matches(sourceTile)))return false;\n            if(mode==4&&r.rangeTier!=rangeTier)return false;\n            if(npc!=null&&(npc.getId()!=npcId||!npc.matches(sourceTile)))return false;\n            if(object!=null&&(World.getObjectWithType')
s=patch(s,'            return mode!=0||r.branches>0;','            return mode==0?r.branches>0:mode==1?r.ores>0:mode==2?r.fishes>0:true;')
s=patch(s,'        @Override public int processWithDelay(Player p){','        int stock(){return mode==0?r.branches:mode==1?r.ores:mode==2?r.fishes:0;}\n        @Override public int processWithDelay(Player p){')
s=patch(s,'            if(!(used.length==0?Native950Skilling.giveItems(p,made):Native950Skilling.exchange(p,used,made))){p.sendMessage("You need the ingredients and enough backpack space.");return -1;}','''            if(mode==4&&!Native950DgTasks.prepare(p))return -1;
            final byte[] taskBytes=Native950DgTasks.bytes(p);final int supply=stock();
            if(!Native950QuestExchange.exchange(p,used,made,()->mode,
                    ()->p.getActionManager().getAction()==this&&process(p)&&stock()==supply&&java.util.Arrays.equals(taskBytes,Native950DgTasks.bytes(p)),()->{})){
                p.sendMessage("You need the ingredients and enough backpack space.");return p.getActionManager().getAction()==this?-1:0;}
            if(mode==4&&xp>0)Native950DgTasks.cooked(p,made[0].getId());''')
save('Native950DaemonheimResources.java',s)
s=read('Native950DgPass2Acceptance.java');s=patch(s,'            if (only.contains("remaster"))','            if (only.equals("tasks")) Native950DgTasksAcceptance.run(w,a,b);\n            if (only.contains("remaster"))');save('Native950DgPass2Acceptance.java',s)
resources=stage/'resources/native950';resources.mkdir(parents=True,exist_ok=True)
shutil.copy2(root/'Valthyron952/temp/authenticity-support/dg-task-bindings/dg-task-bindings-950.properties',resources/'dg-task-bindings-950.properties')
print('Staged earned Daemonheim task ledger, native projection and actual floor/bind/cooking events')
