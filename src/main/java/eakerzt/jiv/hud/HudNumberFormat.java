package eakerzt.jiv.hud;

import java.text.DecimalFormat;

public final class HudNumberFormat {
	private static final DecimalFormat ONE_DECIMAL = new DecimalFormat("0.#");

	private HudNumberFormat() {
	}

	public static String formatCompact(long value) {
		long abs = Math.abs(value);
		if (abs >= 1_000_000_000_000L) {
			return ONE_DECIMAL.format(value / 1_000_000_000_000.0) + "T";
		}
		if (abs >= 1_000_000_000L) {
			return ONE_DECIMAL.format(value / 1_000_000_000.0) + "G";
		}
		if (abs >= 1_000_000L) {
			return ONE_DECIMAL.format(value / 1_000_000.0) + "M";
		}
		if (abs >= 10_000L) {
			return ONE_DECIMAL.format(value / 1_000.0) + "k";
		}
		return Long.toString(value);
	}

	public static String formatFluid(long milliBuckets) {
		long abs = Math.abs(milliBuckets);
		if (abs >= 1_000_000L) {
			return ONE_DECIMAL.format(milliBuckets / 1_000_000.0) + " kB";
		}
		if (abs >= 10_000L) {
			return ONE_DECIMAL.format(milliBuckets / 1_000.0) + " B";
		}
		return milliBuckets + " mB";
	}
}
