package eakerzt.jiv.hud;

import eakerzt.jiv.api.hud.HudElement;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Snapshot returned by the server for a single HUD inspection target.
 */
public record HudInspectResult(
	int targetHash,
	@Nullable Component titleOverride,
	ItemStack iconOverride,
	List<HudElement> elements
) {
	public HudInspectResult {
		iconOverride = iconOverride == null ? ItemStack.EMPTY : iconOverride;
		elements = List.copyOf(elements);
	}

	public static final StreamCodec<RegistryFriendlyByteBuf, HudInspectResult> STREAM_CODEC = new StreamCodec<>() {
		@Override
		public HudInspectResult decode(RegistryFriendlyByteBuf buf) {
			int targetHash = buf.readInt();
			Component titleOverride = buf.readBoolean() ? ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf) : null;
			ItemStack iconOverride = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
			int count = buf.readVarInt();
			List<HudElement> elements = new ArrayList<>(count);
			for (int i = 0; i < count; i++) {
				elements.add(HudElement.STREAM_CODEC.decode(buf));
			}
			return new HudInspectResult(targetHash, titleOverride, iconOverride, elements);
		}

		@Override
		public void encode(RegistryFriendlyByteBuf buf, HudInspectResult result) {
			buf.writeInt(result.targetHash);
			buf.writeBoolean(result.titleOverride != null);
			if (result.titleOverride != null) {
				ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, result.titleOverride);
			}
			ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, result.iconOverride);
			buf.writeVarInt(result.elements.size());
			for (HudElement element : result.elements) {
				HudElement.STREAM_CODEC.encode(buf, element);
			}
		}
	};
}
