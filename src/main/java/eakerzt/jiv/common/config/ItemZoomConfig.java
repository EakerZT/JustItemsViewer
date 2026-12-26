package eakerzt.jiv.common.config;

import eakerzt.jiv.config.api.schema.builder.IConfigCategoryBuilder;
import eakerzt.jiv.config.api.value.IConfigValue;
import eakerzt.jiv.config.api.value.color.PackedColor;
import eakerzt.jiv.config.api.value.editor.ConfigValueEditMode;

public record ItemZoomConfig(
	IConfigValue<Boolean> enabled,
	IConfigValue<Integer> zoom,
	IConfigValue<Side> preferredSide,
	IConfigValue<Boolean> jivOnly,
	IConfigValue<Boolean> onlySolid,
	IConfigValue<Boolean> showName,
	IConfigValue<PackedColor> nameColor,
	IConfigValue<Boolean> helpText
) {
	public enum Side { AUTO, LEFT, RIGHT }

	public static final int MAX_ZOOM = 1000;

	public int nameArgb() {
		PackedColor color = nameColor.get();
		return switch (color.format()) {
			case RGB -> color.packedValue() | 0xFF000000;
			case ARGB -> color.packedValue();
		};
	}

	static ItemZoomConfig create(IConfigCategoryBuilder category) {
		return new ItemZoomConfig(
			category.addBoolean("enabled", true).setEditMode(ConfigValueEditMode.IMMEDIATE).build(),
			category.addInteger("zoom", 500, 0, MAX_ZOOM).setEditMode(ConfigValueEditMode.IMMEDIATE).build(),
			category.addEnum("preferredSide", Side.AUTO).setEditMode(ConfigValueEditMode.IMMEDIATE).build(),
			category.addBoolean("jivOnly", false).setEditMode(ConfigValueEditMode.IMMEDIATE).build(),
			category.addBoolean("onlySolid", false).setEditMode(ConfigValueEditMode.IMMEDIATE).build(),
			category.addBoolean("showName", true).setEditMode(ConfigValueEditMode.IMMEDIATE).build(),
			category.addColor("nameColor", PackedColor.argb(0xFFFFFFFF)).setEditMode(ConfigValueEditMode.IMMEDIATE).build(),
			category.addBoolean("helpText", true).setEditMode(ConfigValueEditMode.IMMEDIATE).build()
		);
	}
}
