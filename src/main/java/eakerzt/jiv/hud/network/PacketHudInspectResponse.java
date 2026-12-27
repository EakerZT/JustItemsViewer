package eakerzt.jiv.hud.network;

import eakerzt.jiv.api.constants.ModIds;
import eakerzt.jiv.common.network.ClientPacketContext;
import eakerzt.jiv.common.network.packets.PlayToClientPacket;
import eakerzt.jiv.hud.HudInspectResult;
import eakerzt.jiv.hud.client.HudClientController;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/**
 * Server -> Client response carrying the inspected HUD elements.
 */
public final class PacketHudInspectResponse extends PlayToClientPacket<PacketHudInspectResponse> {
	public static final Type<PacketHudInspectResponse> TYPE = new Type<>(
		Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "hud_inspect_response")
	);

	public static final StreamCodec<RegistryFriendlyByteBuf, PacketHudInspectResponse> STREAM_CODEC =
		HudInspectResult.STREAM_CODEC.map(PacketHudInspectResponse::new, PacketHudInspectResponse::result);

	private final HudInspectResult result;

	public PacketHudInspectResponse(HudInspectResult result) {
		this.result = result;
	}

	public HudInspectResult result() {
		return result;
	}

	@Override
	public Type<PacketHudInspectResponse> type() {
		return TYPE;
	}

	@Override
	public StreamCodec<RegistryFriendlyByteBuf, PacketHudInspectResponse> streamCodec() {
		return STREAM_CODEC;
	}

	@Override
	public void process(ClientPacketContext context) {
		HudClientController.getInstance().onServerResult(result);
	}
}
