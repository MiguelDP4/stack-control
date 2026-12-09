package com.dubois.stackcontrol.mixin;

import com.dubois.stackcontrol.config.StackControlConfig;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
	@ModifyConstant(method = "lambda$static$1", constant = @Constant(intValue = 99))
	private static int stackcontrol$raiseItemStackCountCodecLimit(int original) {
		return StackControlConfig.HARD_LIMIT;
	}
}
