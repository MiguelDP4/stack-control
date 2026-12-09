package com.dubois.stackcontrol.mixin;

import com.dubois.stackcontrol.config.StackControlConfig;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ItemStackTemplate.class)
public abstract class ItemStackTemplateMixin {
	@ModifyConstant(method = "lambda$static$0", constant = @Constant(intValue = 99))
	private static int stackcontrol$raiseTemplateCountCodecLimit(int original) {
		return StackControlConfig.HARD_LIMIT;
	}
}
