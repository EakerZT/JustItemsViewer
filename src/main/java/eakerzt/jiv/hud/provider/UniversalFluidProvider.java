package eakerzt.jiv.hud.provider;

import eakerzt.jiv.api.constants.ModIds;
import eakerzt.jiv.api.hud.HudBlockContext;
import eakerzt.jiv.api.hud.HudEntityContext;
import eakerzt.jiv.api.hud.IBlockHudProvider;
import eakerzt.jiv.api.hud.IEntityHudProvider;
import eakerzt.jiv.api.hud.IHudBuilder;
import eakerzt.jiv.hud.HudNumberFormat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jspecify.annotations.Nullable;

public final class UniversalFluidProvider {
	private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "universal_fluid");
	private static final int MAX_TANKS_DEFAULT = 4;
	private static final int MAX_TANKS_DETAILED = 8;

	public static final IBlockHudProvider BLOCK = new IBlockHudProvider() {
		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public int getPriority() {
			return 510;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			ResourceHandler<FluidResource> handler = context.level().getCapability(Capabilities.Fluid.BLOCK, context.pos(), context.state(), context.blockEntity(), null);
			if (handler == null) {
				handler = context.level().getCapability(Capabilities.Fluid.BLOCK, context.pos(), context.state(), context.blockEntity(), context.hitFace());
			}
			appendFluids(handler, context.showDetails(), builder);
		}
	};

	public static final IEntityHudProvider ENTITY = new IEntityHudProvider() {
		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public int getPriority() {
			return 510;
		}

		@Override
		public void appendHud(HudEntityContext context, IHudBuilder builder) {
			ResourceHandler<FluidResource> handler = context.entity().getCapability(Capabilities.Fluid.ENTITY, null);
			appendFluids(handler, context.showDetails(), builder);
		}
	};

	private UniversalFluidProvider() {
	}

	private static void appendFluids(@Nullable ResourceHandler<FluidResource> handler, boolean showDetails, IHudBuilder builder) {
		if (handler == null) {
			return;
		}
		int maxTanks = showDetails ? MAX_TANKS_DETAILED : MAX_TANKS_DEFAULT;
		int shown = 0;
		int extra = 0;
		int size = handler.size();
		for (int i = 0; i < size; i++) {
			FluidResource resource = handler.getResource(i);
			long amount = handler.getAmountAsLong(i);
			long capacity = handler.getCapacityAsLong(i, resource);
			if (capacity <= 0) {
				continue;
			}
			if (resource.isEmpty() || amount <= 0) {
				if (!showDetails) {
					continue;
				}
				if (shown < maxTanks) {
					Component label = Component.translatable("jiv.hud.fluid.empty", HudNumberFormat.formatFluid(capacity))
						.withStyle(ChatFormatting.GRAY);
					builder.fluidBar(FluidStack.EMPTY, 0, capacity, label);
					shown++;
				} else {
					extra++;
				}
				continue;
			}
			if (shown < maxTanks) {
				FluidStack stack = resource.toStack((int) Math.min(amount, Integer.MAX_VALUE));
				Component label = showDetails
					? Component.translatable(
						"jiv.hud.fluid.detailed",
						stack.getHoverName(),
						HudNumberFormat.formatFluid(amount),
						HudNumberFormat.formatFluid(capacity)
					)
					: Component.translatable(
						"jiv.hud.fluid",
						stack.getHoverName(),
						HudNumberFormat.formatFluid(amount)
					);
				builder.fluidBar(stack, amount, capacity, label);
				shown++;
			} else {
				extra++;
			}
		}
		if (extra > 0) {
			builder.text(Component.translatable("jiv.hud.fluid.more", extra).withStyle(ChatFormatting.GRAY));
		}
	}
}
