package eakerzt.jiv.common.config;

import eakerzt.jiv.api.gui.placement.HorizontalAlignment;
import eakerzt.jiv.api.gui.placement.VerticalAlignment;
import eakerzt.jiv.config.api.value.IConfigValue;

public interface IIngredientGridConfig {
	IConfigValue<Integer> maxColumns();

	IConfigValue<Integer> minColumns();

	int getMinColumns();

	/** Sidebars use all available rows. Bounded auxiliary grids may supply a smaller limit. */
	default int getRowLimit() { return Integer.MAX_VALUE; }

	int getMinRows();

	IConfigValue<Boolean> drawBackground();

	IConfigValue<IngredientGridLayoutMode> layoutMode();

	IConfigValue<HorizontalAlignment> horizontalAlignment();

	IConfigValue<VerticalAlignment> verticalAlignment();

	IConfigValue<NavigationVisibility> navigationVisibility();

	IConfigValue<IngredientGridNavigationMode> navigationMode();
}
