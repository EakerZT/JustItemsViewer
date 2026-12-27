package eakerzt.jiv.hud.client;

import eakerzt.jiv.config.api.schema.builder.IConfigCategoryBuilder;
import eakerzt.jiv.config.api.schema.builder.IConfigSchemaBuilder;
import eakerzt.jiv.config.api.value.IConfigValue;
import org.jspecify.annotations.Nullable;

public final class HudClientConfig {
	public enum HudAnchor {
		TOP_CENTER,
		TOP_LEFT,
		TOP_RIGHT,
		BOTTOM_LEFT,
		BOTTOM_RIGHT
	}

	public enum HudTheme {
		DARK,
		MINIMAL,
		CLASSIC
	}

	public enum DebugInfoMode {
		OFF,
		ADVANCED_TOOLTIPS,
		ALWAYS
	}

	@Nullable
	private static HudClientConfig instance;

	public static void create(IConfigSchemaBuilder schema) {
		instance = new HudClientConfig(schema);
	}

	private final IConfigValue<Boolean> enabled;
	private final IConfigValue<Boolean> showFluids;
	private final IConfigValue<Boolean> showHarvestInfo;
	private final IConfigValue<Boolean> showBreakingProgress;
	private final IConfigValue<Boolean> showModName;
	private final IConfigValue<Boolean> showItemModNameTooltip;
	private final IConfigValue<Boolean> hideWithBossBar;
	private final IConfigValue<HudAnchor> anchor;
	private final IConfigValue<HudTheme> theme;
	private final IConfigValue<Integer> scalePercent;
	private final IConfigValue<Integer> backgroundAlphaPercent;
	private final IConfigValue<Integer> offsetX;
	private final IConfigValue<Integer> offsetY;
	private final IConfigValue<Integer> refreshIntervalTicks;
	private final IConfigValue<Boolean> enableAnimation;
	private final IConfigValue<Integer> lingerTicks;
	private final IConfigValue<DebugInfoMode> debugInfoMode;

	private HudClientConfig(IConfigSchemaBuilder schema) {
		IConfigCategoryBuilder general = schema.addCategory("hud");
		enabled = general.addBoolean("enabled", true).build();
		showFluids = general.addBoolean("showFluids", false).build();
		showHarvestInfo = general.addBoolean("showHarvestInfo", true).build();
		showBreakingProgress = general.addBoolean("showBreakingProgress", true).build();
		showModName = general.addBoolean("showModName", true).build();
		showItemModNameTooltip = general.addBoolean("showItemModNameTooltip", true).build();
		hideWithBossBar = general.addBoolean("hideWithBossBar", false).build();
		anchor = general.addEnum("anchor", HudAnchor.TOP_CENTER).build();
		theme = general.addEnum("theme", HudTheme.DARK).build();
		scalePercent = general.addInteger("scalePercent", 100, 50, 200).build();
		backgroundAlphaPercent = general.addInteger("backgroundAlphaPercent", 90, 0, 100).build();
		offsetX = general.addInteger("offsetX", 0, -2000, 2000).build();
		offsetY = general.addInteger("offsetY", 8, 0, 2000).build();
		refreshIntervalTicks = general.addInteger("refreshIntervalTicks", 5, 1, 40).build();
		enableAnimation = general.addBoolean("enableAnimation", true).build();
		lingerTicks = general.addInteger("lingerTicks", 4, 0, 40).build();
		debugInfoMode = general.addEnum("debugInfoMode", DebugInfoMode.ADVANCED_TOOLTIPS).build();
	}

	public static boolean isEnabled() {
		return instance == null || instance.enabled.get();
	}

	public static void setEnabled(boolean value) {
		if (instance != null) {
			instance.enabled.set(value);
		}
	}

	public static boolean isShowFluids() {
		return instance != null && instance.showFluids.get();
	}

	public static void setShowFluids(boolean value) {
		if (instance != null) {
			instance.showFluids.set(value);
		}
	}

	public static boolean isShowHarvestInfo() {
		return instance == null || instance.showHarvestInfo.get();
	}

	public static boolean isShowBreakingProgress() {
		return instance == null || instance.showBreakingProgress.get();
	}

	public static boolean isShowModName() {
		return instance == null || instance.showModName.get();
	}

	public static boolean isShowItemModNameTooltip() {
		return instance == null || instance.showItemModNameTooltip.get();
	}

	public static boolean isHideWithBossBar() {
		return instance != null && instance.hideWithBossBar.get();
	}

	public static HudAnchor getAnchor() {
		return instance == null ? HudAnchor.TOP_CENTER : instance.anchor.get();
	}

	public static HudTheme getTheme() {
		return instance == null ? HudTheme.DARK : instance.theme.get();
	}

	public static float getScale() {
		return (instance == null ? 100 : instance.scalePercent.get()) / 100.0F;
	}

	public static float getBackgroundAlpha() {
		return (instance == null ? 90 : instance.backgroundAlphaPercent.get()) / 100.0F;
	}

	public static int getOffsetX() {
		return instance == null ? 0 : instance.offsetX.get();
	}

	public static int getOffsetY() {
		return instance == null ? 8 : instance.offsetY.get();
	}

	public static int getRefreshIntervalTicks() {
		return instance == null ? 5 : instance.refreshIntervalTicks.get();
	}

	public static boolean isAnimationEnabled() {
		return instance == null || instance.enableAnimation.get();
	}

	public static int getLingerTicks() {
		return instance == null ? 4 : instance.lingerTicks.get();
	}

	public static DebugInfoMode getDebugInfoMode() {
		return instance == null ? DebugInfoMode.ADVANCED_TOOLTIPS : instance.debugInfoMode.get();
	}
}
