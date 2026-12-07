package com.rs.game.player.client;

import java.io.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public final class Native950SocialStateTest {
    @Test public void absentStatePreservesHistoricalEmptyFeatureLayout(){assertNull(Native950SocialState.decode(null).encode());}
    @Test public void allFiltersAndMaximumListsRoundTrip() {
        List<String> friends=new ArrayList<>(),ignores=new ArrayList<>();
        for(int n=0;n<400;n++){friends.add(String.format("f%011d",n));ignores.add(String.format("i%011d",n));}
        for(int publicChat=0;publicChat<=3;publicChat++)for(int privateChat=0;privateChat<=2;privateChat++)for(int trade=0;trade<=2;trade++) {
            Native950SocialState state=new Native950SocialState(friends,ignores,privateChat,publicChat,trade);
            byte[] encoded=state.encode();assertEquals(11208,encoded.length);
            Native950SocialState restored=Native950SocialState.decode(encoded);assertEquals(friends,restored.friends);assertEquals(ignores,restored.ignores);
            assertEquals(publicChat,restored.publicChat);assertEquals(privateChat,restored.privacy);assertEquals(trade,restored.trade);assertArrayEquals(encoded,restored.encode());
        }
    }
    @Test public void malformedSocialCannotBreakOtherFeatureFields()throws Exception {
        Native950FeatureState source=Native950FeatureState.EMPTY.with(15,new byte[]{9}).with(30,new byte[]{12,3,4});
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();source.encode(new DataOutputStream(bytes));
        Native950FeatureState restored=Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        Native950SocialState recovered=Native950SocialState.decode(restored.get(15));assertEquals(2,recovered.privacy);assertEquals(2,recovered.trade);assertTrue(recovered.friends.isEmpty());
        assertArrayEquals(new byte[]{12,3,4},restored.get(30));
    }
    @Test public void everyTruncationAndTrailingByteRecoversPrivately() {
        byte[] raw=new Native950SocialState(Arrays.asList("alice","bob"),Arrays.asList("charlie"),1).encode();
        for(int n=0;n<raw.length;n++)assertEquals(2,Native950SocialState.decode(Arrays.copyOf(raw,n)).privacy);
        assertEquals(2,Native950SocialState.decode(Arrays.copyOf(raw,raw.length+1)).privacy);
    }
    @Test public void duplicatesOverlapBadNamesAndOversizeListsRefused() {
        for(List<String> bad:Arrays.asList(Arrays.asList("alice","alice"),Arrays.asList("ALICE"),Arrays.asList("../file"),Arrays.asList(" "),Collections.nCopies(401,"alice")))
            try{new Native950SocialState(bad,Collections.emptyList(),0);fail("Invalid social list accepted");}catch(IllegalArgumentException expected){}
        try{new Native950SocialState(Arrays.asList("alice"),Arrays.asList("alice"),0);fail("Overlapping lists");}catch(IllegalArgumentException expected){}
    }
    @Test public void listsAreDefensiveAndRemoveOnlySelf() {
        List<String> source=new ArrayList<>(Arrays.asList("alice","bob"));Native950SocialState state=new Native950SocialState(source,Arrays.asList("charlie"),1,3,2);
        source.clear();assertEquals(2,state.friends.size());try{state.friends.clear();fail("Mutable state");}catch(UnsupportedOperationException expected){}
        Native950SocialState clean=state.withoutSelf("alice");assertEquals(Arrays.asList("bob"),clean.friends);assertEquals(3,clean.publicChat);assertEquals(2,clean.trade);
    }
    @Test public void namesUseTheSameAliasesAsLogin(){assertEquals("a b",Native950SocialState.canonical("  A__B  "));assertNull(Native950SocialState.canonical("<img=1>"));assertNull(Native950SocialState.canonical(null));}
}
