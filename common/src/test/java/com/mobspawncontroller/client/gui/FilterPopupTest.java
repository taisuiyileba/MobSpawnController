package com.mobspawncontroller.client.gui;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FilterPopupTest {
    @Test void normalAndShortWindows() {
        var fits=FilterPopup.place(320,66,18,13,14,18);
        assertEquals(84,fits.top());assertEquals(13,fits.visible());assertFalse(fits.scrollable());
        var shortWindow=FilterPopup.place(144,50,18,13,14,18);
        assertTrue(shortWindow.scrollable());assertTrue(shortWindow.bottom()<=142);
        var above=FilterPopup.place(144,100,18,70,14,18);
        assertEquals(100,above.bottom());assertTrue(above.top()>=2);assertTrue(above.scrollable());
        assertFalse(FilterPopup.place(60,24,18,0,14,18).scrollable());
    }
    @Test void trackAndThumbCoverEntireRangeWithoutJumping() {
        var p=FilterPopup.place(180,60,18,90,14,18);
        assertTrue(p.scrollable());
        assertEquals(0,p.drag(-100,3));
        assertEquals(p.max(),p.drag(10000,3));
        assertEquals(p.trackTop()+p.trackHeight(),p.thumbTop(p.max())+p.thumb());
        int halfway=p.drag(p.trackTop()+p.trackHeight()/2.0,p.thumb()/2.0);
        assertTrue(Math.abs(halfway-p.max()/2.0)<=1);
        assertEquals(0,p.clamp(-100));assertEquals(p.max(),p.clamp(1000));
    }
}
