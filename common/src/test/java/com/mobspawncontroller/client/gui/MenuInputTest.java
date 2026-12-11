package com.mobspawncontroller.client.gui;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.*;

/** Sends real 26.1.2 native mouse events through the screen without opening a game window. */
class MenuInputTest {
    private static void set(MobSpawnControllerScreen s,String name,Object v) throws Exception {
        var f=MobSpawnControllerScreen.class.getDeclaredField(name);f.setAccessible(true);f.set(s,v);
    }
    private static Object get(MobSpawnControllerScreen s,String name) throws Exception {
        var f=MobSpawnControllerScreen.class.getDeclaredField(name);f.setAccessible(true);return f.get(s);
    }
    private static MouseButtonEvent at(double x,double y){return new MouseButtonEvent(x,y,new MouseButtonInfo(0,0));}
    @SuppressWarnings("unchecked")
    private static MobSpawnControllerScreen screen(int height) throws Exception {
        var s=new MobSpawnControllerScreen(null,null);s.width=320;s.height=height;
        set(s,"panelTop",0); set(s,"listLeft",8);set(s,"listRight",312);set(s,"listTop",72);set(s,"listBottom",height-2);
        set(s,"contentHeight",2400);
        ((List<String>)get(s,"availableMods")).addAll(IntStream.range(0,100).mapToObj(i->"mod"+i).toList());
        set(s,"attributeStatusOptions",FeatureFilters.options(true));return s;
    }
    @Test void shortScreenDragsAllThreeMenusIndependentlyWithoutChoosingAnItem() throws Exception {
        var s=screen(93);
        // Total menu width 300; mod=86, status=100, feature=106. Body opens above (y=8..50).
        int[] headers={20,110,215},thumbs={90,194,303};String[] offsets={"modDropdownScrollOffset","statusDropdownScrollOffset","attributeDropdownScrollOffset"};
        int[] expected={97,1,10};
        for(int i=0;i<3;i++){
            assertTrue(s.mouseClicked(at(headers[i],55),false));
            assertTrue(s.mouseClicked(at(thumbs[i],10),false));
            assertTrue(s.mouseDragged(at(thumbs[i],120),0,110));
            assertTrue(s.mouseReleased(at(thumbs[i],120)));
            assertEquals(expected[i],get(s,offsets[i]));
            assertTrue(s.mouseScrolled(305,78,0,-1)); // underlying results must not scroll
            assertEquals(0.0,(double)get(s,"scrollOffset"));
            assertTrue(s.mouseClicked(at(headers[i],55),false));
        }
        assertEquals("gui.mobspawncontroller.filter.all_attributes",get(s,"selectedAttributeStatus"));
        for(int i=0;i<3;i++)assertEquals(expected[i],get(s,offsets[i]));
    }
    @Test void normalHeightTrackJumpAndReleaseNeverOpenAnEditor() throws Exception {
        var s=screen(320);
        assertTrue(s.mouseClicked(at(305,280),false));
        double jump=(double)get(s,"scrollOffset");assertTrue(jump>100);
        assertTrue(s.mouseDragged(at(305,999),0,719));assertTrue(s.mouseReleased(at(305,999)));
        assertEquals(2400-(318-72),(double)get(s,"scrollOffset"));
    }
}
