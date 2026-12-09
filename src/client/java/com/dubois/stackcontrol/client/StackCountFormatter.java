package com.dubois.stackcontrol.client;

import java.text.NumberFormat;
import java.util.Locale;

public final class StackCountFormatter {
	private StackCountFormatter() {
	}

	public static String formatSlotCount(int count) {
		if (count < 1_000) {
			return Integer.toString(count);
		}
		if (count < 10_000) {
			int tenths = count / 100;
			int whole = tenths / 10;
			int dec = tenths % 10;
			return dec == 0 ? whole + "K" : whole + "." + dec + "K";
		}
		if (count < 1_000_000) {
			return (count / 1_000) + "K";
		}
		int tenthsM = count / 100_000;
		int wholeM = tenthsM / 10;
		int decM = tenthsM % 10;
		return decM == 0 ? wholeM + "M" : wholeM + "." + decM + "M";
	}

	public static String formatExact(int count) {
		return NumberFormat.getIntegerInstance(Locale.US).format(count);
	}
}
