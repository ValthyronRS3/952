package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Read-only current-cache skill object admission audit, without accounts or a listener. */
public final class Native950WorldSkillObjectProbe {
    private static final Set<String> STATIONS = new HashSet<>(Arrays.asList("Spinning wheel", "Pottery wheel",
            "Potter's wheel", "Pottery oven", "Furnace", "Loom", "Sand pit", "Sandpit", "Robust glass machine",
            "Anvil", "Forge", "Burial anvil", "Burial forge"));
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        List<String> lines = new ArrayList<>();
        lines.add("id\tname\toptions\ttransforms\twoodcutting\tmining\tcrafting\tsmelting\tsmithing");
        Set<Integer> candidates = new HashSet<>();
        Index index = Cache.STORE.getIndexes()[16];
        for (int a=0;a<=index.getLastArchiveId();a++) if(index.archiveExists(a)) for(int f=0;f<256;f++) {
            if(!index.fileExists(a,f))continue;
            int id=(a<<8)|f;
            ObjectDefinitions d;
            try { d=ObjectDefinitions.getObjectDefinitions(id); } catch(RuntimeException unavailable){continue;}
            if(d==null||!d.loaded||d.options==null)continue;
            boolean resource=false;
            for(String op:d.options)resource|="Mine".equalsIgnoreCase(op)||"Chop down".equalsIgnoreCase(op)||"Chop".equalsIgnoreCase(op)||"Identify".equalsIgnoreCase(op);
            if(!resource&&!STATIONS.contains(d.name))continue;
            WorldObject o=new WorldObject(id,10,0,3200,3200,0);
            boolean wc=Native950Woodcutting.isTree(o), mine=Native950Mining.isRock(o), craft=Native950Crafting.isStation(o), smelt=Native950Smelting.isFurnace(o), smith=false;
            for(int op=1;op<=5;op++)smith|=Native950Smithing.accepts(o,op);
            lines.add(id+"\t"+d.name+"\t"+Arrays.toString(d.options)+"\t"+Arrays.toString(d.transforms)+"\t"+wc+"\t"+mine+"\t"+craft+"\t"+smelt+"\t"+smith);
            if(!wc&&!mine&&!craft&&!smelt&&!smith || STATIONS.contains(d.name) || "Eternal magic tree".equals(d.name))candidates.add(id);
        }
        Files.write(Paths.get(args[1]),lines,StandardCharsets.UTF_8);
        if(args.length>2){
            List<String> placed=new ArrayList<>();placed.add("id\tname\toptions\tx\ty\tplane\ttype\trotation");
            Native950World.getInstance().execute(()->{
                Set<Integer> regions=new TreeSet<>();
                for(int i=3;i+3<args.length;i+=4) {
                    int minX=Integer.parseInt(args[i])>>6,maxX=Integer.parseInt(args[i+1])>>6;
                    int minY=Integer.parseInt(args[i+2])>>6,maxY=Integer.parseInt(args[i+3])>>6;
                    for(int rx=minX;rx<=maxX;rx++)for(int ry=minY;ry<=maxY;ry++)regions.add((rx<<8)|ry);
                }
                if(regions.isEmpty())throw new IllegalArgumentException("Supply minX maxX minY maxY region bounds after placement output");
                for(int regionId:regions) {
                    Map<Short,WorldObject> objects;
                    try{objects=World.getRegion(regionId,true).getObjects();}catch(RuntimeException unavailable){continue;}
                    if(objects==null)continue;
                    for(WorldObject o:objects.values())if(candidates.contains(o.getId())){
                        ObjectDefinitions d=o.getDefinitions();
                        placed.add(o.getId()+"\t"+d.name+"\t"+Arrays.toString(d.options)+"\t"+o.getX()+"\t"+o.getY()+"\t"+o.getPlane()+"\t"+o.getType()+"\t"+o.getRotation());
                    }
                }
                return null;
            }).get(900,TimeUnit.SECONDS);
            Files.write(Paths.get(args[2]),placed,StandardCharsets.UTF_8);
        }
        System.out.println("PASS: "+(lines.size()-1)+" skill resource/station definitions inspected; "+candidates.size()+" selected for placement evidence.");
        System.exit(0);
    }
}
