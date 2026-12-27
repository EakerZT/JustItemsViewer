package eakerzt.jiv.hud.network;

import eakerzt.jiv.api.constants.ModIds;
import eakerzt.jiv.api.hud.HudBlockContext;
import eakerzt.jiv.api.hud.HudEntityContext;
import eakerzt.jiv.common.network.ServerPacketContext;
import eakerzt.jiv.common.network.packets.PlayToServerPacket;
import eakerzt.jiv.hud.HudInspectResult;
import eakerzt.jiv.hud.HudProviderRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Client -> Server request for HUD inspection data on either a block or an entity.
 */
public final class PacketHudInspectRequest extends PlayToServerPacket<PacketHudInspectRequest> {
	public static final Type<PacketHudInspectRequest> TYPE = new Type<>(
		Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "hud_inspect_request")
	);

	private static final double MAX_INSPECT_DISTANCE_SQR = 48.0 * 48.0;

	public static final StreamCodec<RegistryFriendlyByteBuf, PacketHudInspectRequest> STREAM_CODEC = new StreamCodec<>() {
		@Override
		public PacketHudInspectRequest decode(RegistryFriendlyByteBuf buf) {
			int targetHash = buf.readInt();
			boolean isEntity = buf.readBoolean();
			boolean showDetails = buf.readBoolean();
			if (isEntity) {
				int entityId = buf.readVarInt();
				return new PacketHudInspectRequest(targetHash, true, BlockPos.ZERO, Direction.UP, entityId, showDetails);
			} else {
				BlockPos pos = buf.readBlockPos();
				Direction face = Direction.from3DDataValue(buf.readByte());
				return new PacketHudInspectRequest(targetHash, false, pos, face, -1, showDetails);
			}
		}

		@Override
		public void encode(RegistryFriendlyByteBuf buf, PacketHudInspectRequest packet) {
			buf.writeInt(packet.targetHash);
			buf.writeBoolean(packet.isEntity);
			buf.writeBoolean(packet.showDetails);
			if (packet.isEntity) {
				buf.writeVarInt(packet.entityId);
			} else {
				buf.writeBlockPos(packet.blockPos);
				buf.writeByte(packet.hitFace.get3DDataValue());
			}
		}
	};

	private final int targetHash;
	private final boolean isEntity;
	private final BlockPos blockPos;
	private final Direction hitFace;
	private final int entityId;
	private final boolean showDetails;

	private PacketHudInspectRequest(
		int targetHash,
		boolean isEntity,
		BlockPos blockPos,
		Direction hitFace,
		int entityId,
		boolean showDetails
	) {
		this.targetHash = targetHash;
		this.isEntity = isEntity;
		this.blockPos = blockPos;
		this.hitFace = hitFace;
		this.entityId = entityId;
		this.showDetails = showDetails;
	}

	public static PacketHudInspectRequest forBlock(int targetHash, BlockPos pos, Direction hitFace, boolean showDetails) {
		return new PacketHudInspectRequest(targetHash, false, pos.immutable(), hitFace, -1, showDetails);
	}

	public static PacketHudInspectRequest forEntity(int targetHash, int entityId, boolean showDetails) {
		return new PacketHudInspectRequest(targetHash, true, BlockPos.ZERO, Direction.UP, entityId, showDetails);
	}

	@Override
	public Type<PacketHudInspectRequest> type() {
		return TYPE;
	}

	@Override
	public StreamCodec<RegistryFriendlyByteBuf, PacketHudInspectRequest> streamCodec() {
		return STREAM_CODEC;
	}

	@Override
	public void process(ServerPacketContext context) {
		ServerPlayer player = context.player();
		ServerLevel level = player.level();
		HudProviderRegistry registry = HudProviderRegistry.getInstance();

		if (isEntity) {
			Entity entity = level.getEntity(entityId);
			if (entity == null || entity.distanceToSqr(player) > MAX_INSPECT_DISTANCE_SQR) {
				return;
			}
			HudEntityContext entityContext = new HudEntityContext(level, player, entity, showDetails);
			HudInspectResult result = registry.collectEntity(entityContext, targetHash);
			context.connection().sendPacketToClient(new PacketHudInspectResponse(result), player);
		} else {
			if (!level.isLoaded(blockPos)) {
				return;
			}
			if (blockPos.distToCenterSqr(player.position()) > MAX_INSPECT_DISTANCE_SQR) {
				return;
			}
			BlockState state = level.getBlockState(blockPos);
			if (state.isAir()) {
				return;
			}
			BlockEntity blockEntity = level.getBlockEntity(blockPos);
			HudBlockContext blockContext = new HudBlockContext(level, player, blockPos, state, blockEntity, hitFace, showDetails);
			HudInspectResult result = registry.collectBlock(blockContext, targetHash);
			context.connection().sendPacketToClient(new PacketHudInspectResponse(result), player);
		}
	}
}
