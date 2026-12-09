package com.dubois.stackcontrol.mixin;

import com.dubois.stackcontrol.config.StackControlConfig;
import net.minecraft.core.component.DataComponents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(DataComponents.class)
public abstract class DataComponentsMixin {
	@ModifyConstant(method = "lambda$static$1", constant = @Constant(intValue = 99))
	private static int stackcontrol$raiseMaxStackSizeCodecLimit(int original) {
		return StackControlConfig.HARD_LIMIT;
	}
}
