package com.dubois.stackcontrol.mixin;

import com.dubois.stackcontrol.core.StackSizeResolver;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemInstance.class)
public interface ItemInstanceMixin {
	@Inject(method = "getMaxStackSize", at = @At("HEAD"), cancellable = true)
	private void stackcontrol$overrideItemInstanceMaxStackSize(CallbackInfoReturnable<Integer> cir) {
		ItemInstance self = (ItemInstance) this;
		if (self instanceof ItemStack stack) {
			if (stack.isEmpty()) {
				cir.setReturnValue(1);
				return;
			}
			// Respect explicit per-stack max_stack_size component patches (e.g. from /give)
			if (stack.getComponentsPatch().get(DataComponentMap.EMPTY, DataComponents.MAX_STACK_SIZE) != null) {
				return;
			}
			cir.setReturnValue(StackSizeResolver.getMaxStackSize(stack.typeHolder()));
			return;
		}
		cir.setReturnValue(StackSizeResolver.getMaxStackSize(self.typeHolder()));
	}
}
