package com.mobspawncontroller.client.gui;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FeatureFiltersTest {
    @Test void eachPairTracksOnlyItsOwnEditorSection() {
        var menu=FeatureFilters.options(true);
        assertEquals(13,menu.size());
        for (int mask=0;mask<64;mask++) {
            boolean[] b=new boolean[6];for(int i=0;i<6;i++)b[i]=(mask&(1<<i))!=0;
            for(int i=0;i<6;i++) for(int opposite=0;opposite<2;opposite++)
                assertEquals(opposite==0?b[i]:!b[i],FeatureFilters.matches(menu.get(1+2*i+opposite),b[0],b[1],b[2],b[3],b[4],b[5]));
        }
    }
    @Test void missingBehaviorChannelOrPendingSnapshotIsNotAnEmptyBehaviorConfiguration() {
        var menu=FeatureFilters.options(false);
        assertEquals(11,menu.size());
        assertTrue(menu.stream().noneMatch(k->k.contains("behavior_")));
        for(String key:FeatureFilters.options(true).subList(11,13))
            assertFalse(FeatureFilters.matches(key,false,false,false,false,false,null));
    }
}
