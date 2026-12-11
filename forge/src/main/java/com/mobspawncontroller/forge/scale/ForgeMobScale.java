package com.mobspawncontroller.forge.scale;

import com.mobspawncontroller.MobSpawnController;
import com.mobspawncontroller.command.MobSpawnManager;
import com.mobspawncontroller.platform.SpawnScaleBridge;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Attribute value, not the age scale returned by LivingEntity#getScale in 1.20.1. */
public final class ForgeMobScale {
    private static final DeferredRegister<Attribute> REGISTRY = DeferredRegister.create(ForgeRegistries.ATTRIBUTES, MobSpawnController.MOD_ID);
    public static final RegistryObject<Attribute> SCALE = REGISTRY.register("generic.scale", () ->
            new RangedAttribute("attribute.mobspawncontroller.generic.scale", 1.0, 0.0625, 16.0).setSyncable(true));

    private ForgeMobScale() {}
    public static void register(IEventBus modBus) {
        REGISTRY.register(modBus);
        modBus.addListener(ForgeMobScale::attachAttributes);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, ForgeMobScale::onDimensions);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ForgeMobScale::onJoin);
        SpawnScaleBridge.install(ForgeMobScale::prepareActiveSpawn);
    }
    private static void attachAttributes(EntityAttributeModificationEvent event) {
        for (var type : event.getTypes()) {
            if (!event.has(type, SCALE.get())) event.add(type, SCALE.get());
        }
    }
    public static float of(Entity entity) {
        if (!(entity instanceof LivingEntity living) || living instanceof EnderDragon || !SCALE.isPresent()) return 1.0F;
        AttributeMap map = living.getAttributes(); // null in the superclass constructor
        Attribute scale = SCALE.get();
        if (map == null || !map.hasAttribute(scale)) return 1.0F;
        float value = (float)map.getValue(scale);
        return Float.isFinite(value) ? (living instanceof Shulker ? Math.min(3.0F, value) : value) : 1.0F;
    }
    private static void onDimensions(EntityEvent.Size event) {
        var dimensions = event.getNewSize();
        if (event.getPose() == Pose.SLEEPING || dimensions.fixed || dimensions instanceof ScaledDimensions) return;
        float scale = of(event.getEntity());
        if (scale != 1.0F) {
            // Fallback for modded dimensions that completely bypass the vanilla getters.
            if (event.getEntity().getDimensions(event.getPose()) instanceof ScaledDimensions) return;
            float eye = event.getNewEyeHeight();
            event.setNewSize(dimensions.scale(scale));
            event.setNewEyeHeight(eye * scale);
        }
    }
    private static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ScaleRefresh refresh) refresh.mobspawncontroller$refreshScale();
    }
    private static boolean prepareActiveSpawn(Mob mob) {
        Double value = MobSpawnManager.getAttributeOverride(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()), SCALE.getId());
        if (value != null && Double.isFinite(value)) {
            AttributeInstance instance = mob.getAttribute(SCALE.get());
            if (instance != null) instance.setBaseValue(SCALE.get().sanitizeValue(value));
        }
        ((ScaleRefresh)mob).mobspawncontroller$refreshScale();
        return of(mob) != 1.0F;
    }
}
