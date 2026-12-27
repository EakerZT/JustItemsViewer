package eakerzt.jiv.api.hud;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Server-side inspection context for a targeted entity.
 */
public record HudEntityContext(
	ServerLevel level,
	ServerPlayer player,
	Entity entity,
	boolean showDetails
) {
}
