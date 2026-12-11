package com.mobspawncontroller.client.gui;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PopupScrollTest {
    private PopupScroll menu(int h,int y,int count,int offset) {
        return PopupScroll.layout(h,y,18,14,18,count,offset);
    }
    @Test void ordinaryScreenKeepsShortListsBelowWithoutOverflow() {
        var center=menu(320,66,4,99);
        assertEquals(4,center.rows()); assertEquals(0,center.max()); assertEquals(84,center.top()); assertEquals(0,center.offset());
    }
    @Test void leftCenterRightHaveIndependentRangesOnSmallScreens() {
        var mod=menu(93,50,100,62);var status=menu(93,50,4,1);var config=menu(93,50,13,10);
        assertEquals(3,mod.rows()); assertEquals(62,mod.offset());assertEquals(1,status.max());assertEquals(10,config.offset());
        assertEquals(8,config.top()); assertTrue(config.top()+config.height()<=50);
    }
    @Test void thumbDragAndTrackReachEveryExtremeWithoutChangingGrabPosition(){
        var bar=menu(160,66,95,45); double mouse=bar.thumbTop()+3;double grab=bar.grab(mouse);
        assertEquals(3,grab); assertTrue(Math.abs(bar.fromPointer(mouse,grab)-45)<=1);
        assertEquals(0,bar.fromPointer(-9999,grab));assertEquals(bar.max(),bar.fromPointer(9999,grab));
        assertEquals(bar.thumb()/2.0,bar.grab(9999));assertTrue(bar.thumb()>=8);
    }
    @Test void resizeAndChangingContentsClampOffsetsAndGeometry(){
        for(int h:new int[]{80,93,128,180,240,480}) for(int n:new int[]{0,1,4,13,200}) {
            var b=menu(h,50,n,999);assertEquals(b.max(),b.offset());assertTrue(b.rows()<=n);assertTrue(b.top()>=0);
            assertTrue(b.top()+b.height()<=h);assertTrue(b.thumb()<=Math.max(0,b.height()-2));
        }
    }
}
