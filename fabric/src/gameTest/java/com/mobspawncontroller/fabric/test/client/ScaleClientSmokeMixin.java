package com.mobspawncontroller.fabric.test.client;

import com.mobspawncontroller.behavior.BehaviorBridge;
import com.mobspawncontroller.client.gui.MobSpawnControllerScreen;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dev-only: run real Fabric's CLIENT transformer, stop before opening a window or any world. */
@Mixin(targets="net.minecraft.client.main.Main", remap=false)
abstract class ScaleClientSmokeMixin {
    @Inject(method="main",at=@At("HEAD"),cancellable=true,remap=false)
    private static void mobspawncontroller$smoke(String[] args, CallbackInfo ci) throws Exception {
        ClassLoader cl=Thread.currentThread().getContextClassLoader();
        String[][] tests={{"net.minecraft.client.renderer.entity.LivingEntityRenderer","mobspawncontroller$scaleModel"},
                          {"net.minecraft.client.renderer.entity.EntityRenderDispatcher","mobspawncontroller$scaleRadius"}};
        for (String[] test:tests) {
            Class<?> cls=Class.forName(test[0],false,cl);
            if (Arrays.stream(cls.getDeclaredMethods()).noneMatch(m->m.getName().contains(test[1])))
                throw new AssertionError("Missing transformed client hook "+test[1]);
        }
        Class<?> screen=Class.forName("com.mobspawncontroller.client.gui.MobSpawnEditScreen",false,cl);
        Class<?> nav=Class.forName("com.mobspawncontroller.client.gui.MobSpawnEditScreen$DetailTab",false,cl);
        if (Arrays.stream(nav.getEnumConstants()).noneMatch(t->t.toString().equals("BEHAVIOR"))) throw new AssertionError("Missing behavior navigation");
        screen.getDeclaredMethod("onBehaviorReceived",net.minecraft.resources.ResourceLocation.class,int.class,int.class);
        System.out.println("MOBSPAWNCONTROLLER_BEHAVIOR_CLIENT_TAB_OK");
        mobspawncontroller$checkBehaviorFilters();
        System.out.println("MOBSPAWNCONTROLLER_FABRIC_SCALE_CLIENT_TRANSFORMS_OK");
        ci.cancel();
    }

    @Unique
    private static void mobspawncontroller$checkBehaviorFilters() throws ReflectiveOperationException {
        String configured = "gui.mobspawncontroller.filter.behavior_modified";
        String unconfigured = "gui.mobspawncontroller.filter.behavior_unmodified";
        var options = MobSpawnControllerScreen.class.getDeclaredField("attributeStatusOptions");
        var selected = MobSpawnControllerScreen.class.getDeclaredField("selectedAttributeStatus");
        var matches = MobSpawnControllerScreen.class.getDeclaredMethod("matchesAttributeFilter", ResourceLocation.class);
        options.setAccessible(true);
        selected.setAccessible(true);
        matches.setAccessible(true);

        var disabledOptions = (List<?>) options.get(new MobSpawnControllerScreen());
        if (disabledOptions.contains(configured) || disabledOptions.contains(unconfigured)) {
            throw new AssertionError("Behavior filters require behavior support");
        }
        BehaviorBridge.enable();
        var screen = new MobSpawnControllerScreen();
        if (!((List<?>) options.get(screen)).containsAll(List.of(configured, unconfigured))) {
            throw new AssertionError("Missing behavior filters");
        }

        var zombie = new ResourceLocation("minecraft", "zombie");
        var cow = new ResourceLocation("minecraft", "cow");
        selected.set(screen, unconfigured);
        if ((boolean) matches.invoke(screen, zombie)) throw new AssertionError("Classified a mob before rule sync");
        screen.onBehaviorMobsReceived(Set.of(zombie));
        if ((boolean) matches.invoke(screen, zombie) || !(boolean) matches.invoke(screen, cow)) {
            throw new AssertionError("Unconfigured behavior filter did not use the synced mob IDs");
        }
        selected.set(screen, configured);
        if (!(boolean) matches.invoke(screen, zombie) || (boolean) matches.invoke(screen, cow)) {
            throw new AssertionError("Configured behavior filter did not use the synced mob IDs");
        }
        screen.onBehaviorMobsReceived(Set.of());
        if ((boolean) matches.invoke(screen, zombie)) throw new AssertionError("Behavior filter kept a cleared mob");
        // Exercise all feature pairs against actual receiver updates before and after a snapshot arrives.
        screen = new MobSpawnControllerScreen();
        String prefix = "gui.mobspawncontroller.filter.";
        String[] categories={"spawn_rules","attributes","natural","active","loadout","behavior"};
        for (String key:categories) for(String suffix:List.of("_modified","_unmodified")) {
            if(!((List<?>)options.get(screen)).contains(prefix+key+suffix)) throw new AssertionError("Missing "+key+suffix);
            selected.set(screen,prefix+key+suffix);
            if((boolean)matches.invoke(screen,cow)) throw new AssertionError("Matched before sync: "+key);
        }
        var rules=new java.util.EnumMap<net.minecraft.world.entity.MobSpawnType,Boolean>(net.minecraft.world.entity.MobSpawnType.class);
        rules.put(net.minecraft.world.entity.MobSpawnType.NATURAL,true);
        screen.onRulesReceived(java.util.Map.of(zombie,rules));
        screen.onAttributeModifiedMobsReceived(Set.of(zombie));
        screen.onNaturalSpawnSettingsReceived(java.util.Map.of(zombie,com.mobspawncontroller.natural.NaturalSpawnSettings.defaults()));
        screen.onActiveSpawnSettingsReceived(java.util.Map.of(zombie,com.mobspawncontroller.active.ActiveSpawnSettings.defaults()));
        screen.onLoadoutMobsReceived(Set.of(zombie));screen.onBehaviorMobsReceived(Set.of(zombie));
        for(String key:categories) for(boolean positive:List.of(true,false)){
            selected.set(screen,prefix+key+(positive?"_modified":"_unmodified"));
            if((boolean)matches.invoke(screen,zombie)!=positive || (boolean)matches.invoke(screen,cow)==positive)
                throw new AssertionError("Wrong configured/unconfigured result: "+key);
        }
        System.out.println("MOBSPAWNCONTROLLER_ALL_FILTER_PAIRS_OK");
        // A short GUI opens the menu upward; all three dropdowns must reach their final row.
        screen.width=320;screen.height=85;
        for (var e:java.util.Map.of("panelLeft",0,"panelRight",320,"listLeft",8,"listRight",312,"panelTop",0,"listTop",78,"listBottom",84).entrySet()){
            var f=MobSpawnControllerScreen.class.getDeclaredField(e.getKey());f.setAccessible(true);f.setInt(screen,e.getValue());
        }
        var mods=MobSpawnControllerScreen.class.getDeclaredField("availableMods");mods.setAccessible(true);
        @SuppressWarnings("unchecked") List<String> modList=(List<String>)mods.get(screen);
        for(int i=0;i<100;i++) modList.add("testmod"+i);
        int[] xs={12,105,230}, rails={91,199,304};
        String[] fields={"selectedMod","selectedStatus","selectedAttributeStatus"};
        String[] expected={"testmod99",prefix+"disabled",prefix+"behavior_unmodified"};
        for(int i=0;i<3;i++) {
            screen.mouseClicked(xs[i],56,0);
            screen.mouseScrolled(xs[i],30,-1);
            screen.mouseClicked(rails[i],12,0);
            screen.mouseDragged(rails[i],100,0,0,88);
            screen.mouseReleased(rails[i],100,0);
            screen.mouseClicked(xs[i],45,0);
            var f=MobSpawnControllerScreen.class.getDeclaredField(fields[i]);f.setAccessible(true);
            if(!expected[i].equals(f.get(screen))) throw new AssertionError("Cannot reach final dropdown item "+i+" got "+f.get(screen));
        }
        System.out.println("MOBSPAWNCONTROLLER_FILTER_POINTERS_OK");
        System.out.println("MOBSPAWNCONTROLLER_BEHAVIOR_CLIENT_FILTERS_OK");
    }
}
