package com.dubois.stackcontrol.mixin;

import com.dubois.stackcontrol.config.StackControlConfig;
import net.minecraft.world.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(Container.class)
public interface ContainerMixin {
	@ModifyConstant(method = "getMaxStackSize()I", constant = @Constant(intValue = 99))
	private int stackcontrol$raiseContainerMaxStackSize(int original) {
		return StackControlConfig.HARD_LIMIT;
	}
}
