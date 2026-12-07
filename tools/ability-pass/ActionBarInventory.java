package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeSet;

/** Read-only inventory of the three current-cache style books, including spell exclusions. */
public final class ActionBarInventory {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950AbilityBook.verify();
        System.out.println("book\trow\tstruct\tname\tkind\tregistered\tclassification");
        for (int book : new int[]{1,5,6}) {
            Map<Long,Object> rows = RS3ClientScriptMap.getMap(Native950AbilityBook.enumOf(book)).getValues();
            for (Long row : new TreeSet<Long>(rows.keySet())) {
                Object value = rows.get(row);
                if (!(value instanceof Integer) || (Integer)value <= 0) continue;
                int id = (Integer)value;
                GeneralRequirementMap def = GeneralRequirementMap.getMap(id);
                Native950AbilityBook.Ability ability = Native950AbilityBook.byRow(book,row.intValue());
                int kind = def.getIntValue(2799);
                String name = def.getStringValue(2794).replace("<nbsp>"," ");
                String classification = ability != null ? "ability" : book == 6 && kind == 0 ? "spell" : "UNMAPPED";
                System.out.println(book+"\t"+row+"\t"+id+"\t"+name+"\t"+kind+"\t"+(ability!=null)+"\t"+classification);
            }
        }
        System.exit(0);
    }
}
