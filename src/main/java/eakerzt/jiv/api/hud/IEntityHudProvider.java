package eakerzt.jiv.api.hud;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Server-side provider that appends HUD elements for a targeted entity.
 */
public interface IEntityHudProvider {
	Identifier getId();

	/**
	 * Lower priority values are evaluated earlier.
	 */
	default int getPriority() {
		return 0;
	}

	void appendHud(HudEntityContext context, IHudBuilder builder);

	default @Nullable Component overrideTitle(HudEntityContext context) {
		return null;
	}
}
