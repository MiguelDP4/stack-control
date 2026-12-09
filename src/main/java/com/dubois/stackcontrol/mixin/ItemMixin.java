package com.dubois.stackcontrol.mixin;

import com.dubois.stackcontrol.core.StackSizeResolver;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class ItemMixin {
	@Inject(method = "getDefaultMaxStackSize", at = @At("HEAD"), cancellable = true)
	private void stackcontrol$overrideDefaultMaxStackSize(CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(StackSizeResolver.getMaxStackSize((Item) (Object) this));
	}
}
