package com.mobspawncontroller.fabric.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(Fox.class)
abstract class FoxDeathItemMixin {
    // Fox releases the held stack before calling LivingEntity.dropAllDeathLoot.
    @Redirect(method="dropAllDeathLoot",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/animal/Fox;spawnAtLocation(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private ItemEntity msc$heldDrop(Fox fox,ItemStack held) {
        return BehaviorStore.blocks(fox,BehaviorRule.ITEM_DROPS) ? null : fox.spawnAtLocation(held);
    }
}
