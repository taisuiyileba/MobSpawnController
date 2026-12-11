package com.mobspawncontroller.fabric.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(LivingEntity.class)
abstract class DeathDropsMixin {
    @Shadow protected abstract void dropExperience(Entity killer);
    @Inject(method="dropAllDeathLoot", at=@At("HEAD"),cancellable=true)
    private void msc$items(net.minecraft.server.level.ServerLevel level,net.minecraft.world.damagesource.DamageSource source,CallbackInfo info) {
        if (BehaviorStore.blocks((Entity)(Object)this,BehaviorRule.ITEM_DROPS)) {
            dropExperience(source.getEntity());
            info.cancel();
        }
    }
    @Inject(method="dropExperience",at=@At("HEAD"),cancellable=true)
    private void msc$experience(Entity killer,CallbackInfo ci) {
        if (BehaviorStore.blocks((Entity)(Object)this,BehaviorRule.XP_DROPS)) ci.cancel();
    }
}
