package com.mobspawncontroller.forge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ForgeEventFactory;
@Mixin(targets={"net.minecraft.world.entity.monster.EnderMan$EndermanTakeBlockGoal","net.minecraft.world.entity.monster.EnderMan$EndermanLeaveBlockGoal"})
abstract class EndermanBlockGoalsMixin {
    @Redirect(method="canUse",at=@At(value="INVOKE",target="Lnet/minecraftforge/event/ForgeEventFactory;getMobGriefingEvent(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;)Z",remap=false))
    private boolean mobspawncontroller$carrying(Level level,Entity self) {
        return !BehaviorStore.blocks(self,BehaviorRule.ENDERMAN_BLOCKS) && ForgeEventFactory.getMobGriefingEvent(level,self);
    }
}
