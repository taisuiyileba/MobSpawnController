package com.mobspawncontroller.client.gui;

import com.mobspawncontroller.behavior.BehaviorBridge;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobSpawnType;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FilterScreenInputTest {
    private static Field field(String key) throws Exception {
        Field f=MobSpawnControllerScreen.class.getDeclaredField(key);f.setAccessible(true);return f;
    }
    private static boolean matches(MobSpawnControllerScreen screen,String method,ResourceLocation id) throws Exception {
        var m=MobSpawnControllerScreen.class.getDeclaredMethod(method,ResourceLocation.class);m.setAccessible(true);
        return (boolean)m.invoke(screen,id);
    }
    @Test void independentlyDragEveryMenuAndNeverClickThrough() throws Exception {
        var s=new MobSpawnControllerScreen();s.width=360;s.height=106;
        field("panelLeft").setInt(s,16);field("panelRight").setInt(s,344);field("panelTop").setInt(s,0);
        field("listLeft").setInt(s,24);field("listRight").setInt(s,336);field("listTop").setInt(s,78);field("listBottom").setInt(s,100);
        field("contentHeight").setInt(s,6000);
        var mods=(List<?>)field("availableMods").get(s);for(int i=0;i<60;i++) add(mods,"sample"+i);
        // At this fixed size, each button has more choices than can fit either above or below.
        for(int i=0;i<3;i++) {
            int[] headerX={27,118,225},gutter={107,214,328};
            String[] names={"mod","status","attribute"};
            String name=names[i];
            assertTrue(s.mouseClicked(headerX[i],55,0));assertTrue(field(name+"DropdownOpen").getBoolean(s));
            var pop=FilterPopup.place(106,50,18,((List<?>)field(i==0?"availableMods":i==1?"statusOptions":"attributeStatusOptions").get(s)).size(),14,18);
            assertTrue(pop.scrollable());
            assertTrue(s.mouseScrolled(headerX[i],pop.top()+3,0,-1));assertEquals(1,field(name+"DropdownScrollOffset").getInt(s));
            assertTrue(s.mouseClicked(gutter[i],pop.bottom()-2,0));assertTrue(field(name+"DropdownOpen").getBoolean(s));
            assertTrue(s.mouseDragged(-100,1000,0,0,990));assertTrue(s.mouseReleased(-100,1000,0));
            assertEquals(pop.max(),field(name+"DropdownScrollOffset").getInt(s));
            assertEquals(0.0,field("scrollOffset").getDouble(s));
            assertTrue(s.mouseClicked(15,101,0));assertFalse(field(name+"DropdownOpen").getBoolean(s));
        }
    }
    @SuppressWarnings("unchecked") private static void add(List<?> list,String item){((List<String>)list).add(item);}
    @Test void pendingConfiguredAndUnconfiguredSourceRulesAreDistinctFromEnabled() throws Exception {
        var s=new MobSpawnControllerScreen();
        var cow=ResourceLocation.fromNamespaceAndPath("minecraft","cow");
        var pig=ResourceLocation.fromNamespaceAndPath("minecraft","pig");
        for(String key:List.of("attributes","natural","active","loadout","spawn_rules","behavior")){
            for(String state:List.of("_modified","_unmodified")){
                field("selectedAttributeStatus").set(s,"gui.mobspawncontroller.filter."+key+state);
                assertFalse(matches(s,"matchesAttributeFilter",cow),"must wait for "+key);
            }
        }
        field("selectedStatus").set(s,"gui.mobspawncontroller.filter.enabled");
        assertFalse(matches(s,"matchesStatusFilter",pig));
        var rules=new EnumMap<MobSpawnType,Boolean>(MobSpawnType.class);rules.put(MobSpawnType.NATURAL,true);
        s.onRulesReceived(Map.of(cow,rules));
        field("selectedAttributeStatus").set(s,"gui.mobspawncontroller.filter.spawn_rules_modified");
        assertTrue(matches(s,"matchesAttributeFilter",cow));assertFalse(matches(s,"matchesAttributeFilter",pig));
        assertTrue(matches(s,"matchesStatusFilter",cow));assertTrue(matches(s,"matchesStatusFilter",pig));
        field("selectedAttributeStatus").set(s,"gui.mobspawncontroller.filter.spawn_rules_unmodified");
        assertFalse(matches(s,"matchesAttributeFilter",cow));assertTrue(matches(s,"matchesAttributeFilter",pig));
    }
}
