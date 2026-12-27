package eakerzt.jiv.api.hud;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Server-side inspection context for a targeted block.
 */
public record HudBlockContext(
	ServerLevel level,
	ServerPlayer player,
	BlockPos pos,
	BlockState state,
	@Nullable BlockEntity blockEntity,
	Direction hitFace,
	boolean showDetails
) {
}
