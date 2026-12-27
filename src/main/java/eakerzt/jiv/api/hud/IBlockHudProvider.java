package eakerzt.jiv.api.hud;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Server-side provider that appends HUD elements for a targeted block.
 */
public interface IBlockHudProvider {
	Identifier getId();

	/**
	 * Lower priority values are evaluated earlier.
	 */
	default int getPriority() {
		return 0;
	}

	void appendHud(HudBlockContext context, IHudBuilder builder);

	default @Nullable Component overrideTitle(HudBlockContext context) {
		return null;
	}

	default @Nullable ItemStack overrideIcon(HudBlockContext context) {
		return null;
	}
}
