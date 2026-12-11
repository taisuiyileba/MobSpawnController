package com.mobspawncontroller.fabric.scale;

import com.mobspawncontroller.MobSpawnController;
import com.mobspawncontroller.command.MobSpawnManager;
import com.mobspawncontroller.platform.SpawnScaleBridge;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;

/** Backported attribute, distinct from vanilla's age scale. */
public final class FabricMobScale {
    public static final ResourceLocation ID = new ResourceLocation(MobSpawnController.MOD_ID, "generic.scale");
    public static final Attribute SCALE = new RangedAttribute("attribute.mobspawncontroller.generic.scale", 1.0, 0.0625, 16.0).setSyncable(true);

    private FabricMobScale() {}
    public static void register() {
        Registry.register(BuiltInRegistries.ATTRIBUTE, ID, SCALE);
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof ScaleRefresh refresh) refresh.mobspawncontroller$refreshScale();
        });
        SpawnScaleBridge.install(FabricMobScale::prepareActiveSpawn);
    }
    public static float of(Entity entity) {
        if (!(entity instanceof LivingEntity living) || living instanceof EnderDragon) return 1.0F;
        AttributeMap map = living.getAttributes(); // null in the superclass constructor
        Attribute scale = SCALE;
        if (map == null || !map.hasAttribute(scale)) return 1.0F;
        float value = (float)map.getValue(scale);
        return Float.isFinite(value) ? (living instanceof Shulker ? Math.min(3.0F, value) : value) : 1.0F;
    }
    private static boolean prepareActiveSpawn(Mob mob) {
        Double value = MobSpawnManager.getAttributeOverride(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()), ID);
        if (value != null && Double.isFinite(value)) {
            AttributeInstance instance = mob.getAttribute(SCALE);
            if (instance != null) instance.setBaseValue(SCALE.sanitizeValue(value));
        }
        ((ScaleRefresh)mob).mobspawncontroller$refreshScale();
        return of(mob) != 1.0F;
    }
}
