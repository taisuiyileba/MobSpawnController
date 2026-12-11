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
@Mixin(Explosion.class)
abstract class ExplosionMixin {
    @Inject(method="finalizeExplosion", at=@At("HEAD"))
    private void msc$protectBlocks(boolean particles,CallbackInfo ci) {
        Explosion explosion=(Explosion)(Object)this;
        if (BehaviorStore.blocks(explosion.getIndirectSourceEntity(),BehaviorRule.TERRAIN_DAMAGE)) explosion.clearToBlow();
    }
}
