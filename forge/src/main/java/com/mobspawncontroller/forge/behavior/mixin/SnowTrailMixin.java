package com.mobspawncontroller.forge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ForgeEventFactory;
@Mixin(SnowGolem.class)
abstract class SnowTrailMixin {
    @Redirect(method="aiStep",at=@At(value="INVOKE",target="Lnet/minecraftforge/event/ForgeEventFactory;getMobGriefingEvent(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;)Z",remap=false))
    private boolean mobspawncontroller$snow(Level level,Entity actor) {
        return !BehaviorStore.blocks(actor,BehaviorRule.SNOW_GOLEM_TRAIL) && ForgeEventFactory.getMobGriefingEvent(level,actor);
    }
}
