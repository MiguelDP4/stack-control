package com.dubois.stackcontrol.client.mixin;

import com.dubois.stackcontrol.client.StackCountFormatter;
import com.dubois.stackcontrol.config.StackControlConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin {
	@Inject(
			method = "itemCount(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
			at = @At("HEAD"),
			cancellable = true
	)
	private void stackcontrol$renderScaledItemCount(Font font, ItemStack stack, int x, int y, String countString, CallbackInfo ci) {
		int count = stack.getCount();
		if (count == 1 && countString == null) {
			return;
		}

		String text = countString;
		if (text == null) {
			StackControlConfig cfg = StackControlConfig.get();
			if (cfg.formatLargeNumbersInGui && count >= 1_000) {
				text = StackCountFormatter.formatSlotCount(count);
			} else {
				text = Integer.toString(count);
			}
		}

		int textWidth = font.width(text);
		GuiGraphicsExtractor self = (GuiGraphicsExtractor) (Object) this;

		// 1-2 character counts (e.g. 64, 1K, 1M) fit cleanly at vanilla 1.0x scale
		if (text.length() <= 2 && textWidth <= 14) {
			if (countString == null && !text.equals(Integer.toString(count))) {
				self.text(font, text, x + 17 - textWidth, y + 9, 0xFFFFFFFF, true);
				ci.cancel();
			}
			return;
		}

		// Scale down 3-character (e.g. 128, 999, 10K) and 4+ character (e.g. 901K, 1.2K) counts
		// so they always stay cleanly inside the 16x16 item slot.
		float scale = (text.length() == 3)
				? Math.min(0.75f, 15.0f / textWidth)
				: Math.min(0.62f, 15.0f / textWidth);
		scale = Math.max(0.45f, scale);

		var pose = self.pose();
		pose.pushMatrix();
		pose.translate(x + 17.0f, y + 17.0f);
		pose.scale(scale, scale);
		self.text(font, text, -textWidth, -font.lineHeight + 1, 0xFFFFFFFF, true);
		pose.popMatrix();
		ci.cancel();
	}
}
