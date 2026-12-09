package com.dubois.stackcontrol.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
	@ModifyConstant(
			method = "merge(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V",
			constant = @Constant(intValue = 64)
	)
	private static int stackcontrol$raiseDroppedItemMergeLimit(int original, ItemEntity target, ItemStack targetStack, ItemStack sourceStack) {
		return targetStack.getMaxStackSize();
	}
}
