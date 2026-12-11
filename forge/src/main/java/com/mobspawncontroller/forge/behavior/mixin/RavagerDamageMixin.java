package com.mobspawncontroller.forge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ForgeEventFactory;
@Mixin(net.minecraft.world.entity.monster.Ravager.class)
abstract class RavagerDamageMixin {
    @Redirect(method="aiStep",at=@At(value="INVOKE",target="Lnet/minecraftforge/event/ForgeEventFactory;getMobGriefingEvent(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;)Z",remap=false))
    private boolean mobspawncontroller$terrain(Level level,Entity actor) {
        return !BehaviorStore.blocks(actor,BehaviorRule.TERRAIN_DAMAGE) && ForgeEventFactory.getMobGriefingEvent(level,actor);
    }
}
