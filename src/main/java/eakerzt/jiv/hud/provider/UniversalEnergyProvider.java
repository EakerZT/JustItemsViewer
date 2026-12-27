package eakerzt.jiv.hud.provider;

import eakerzt.jiv.api.constants.ModIds;
import eakerzt.jiv.api.hud.HudBlockContext;
import eakerzt.jiv.api.hud.HudEntityContext;
import eakerzt.jiv.api.hud.IBlockHudProvider;
import eakerzt.jiv.api.hud.IEntityHudProvider;
import eakerzt.jiv.api.hud.IHudBuilder;
import eakerzt.jiv.hud.HudNumberFormat;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import org.jspecify.annotations.Nullable;

public final class UniversalEnergyProvider {
	private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "universal_energy");

	public static final IBlockHudProvider BLOCK = new IBlockHudProvider() {
		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public int getPriority() {
			return 500;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			EnergyHandler handler = context.level().getCapability(Capabilities.Energy.BLOCK, context.pos(), context.state(), context.blockEntity(), null);
			if (handler == null) {
				handler = context.level().getCapability(Capabilities.Energy.BLOCK, context.pos(), context.state(), context.blockEntity(), context.hitFace());
			}
			appendEnergy(handler, builder);
		}
	};

	public static final IEntityHudProvider ENTITY = new IEntityHudProvider() {
		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public int getPriority() {
			return 500;
		}

		@Override
		public void appendHud(HudEntityContext context, IHudBuilder builder) {
			EnergyHandler handler = context.entity().getCapability(Capabilities.Energy.ENTITY, null);
			appendEnergy(handler, builder);
		}
	};

	private UniversalEnergyProvider() {
	}

	private static void appendEnergy(@Nullable EnergyHandler handler, IHudBuilder builder) {
		if (handler == null) {
			return;
		}
		long capacity = handler.getCapacityAsLong();
		if (capacity <= 0) {
			return;
		}
		long stored = handler.getAmountAsLong();
		Component label = Component.translatable(
			"jiv.hud.energy",
			HudNumberFormat.formatCompact(stored),
			HudNumberFormat.formatCompact(capacity)
		);
		builder.energyBar(stored, capacity, label);
	}
}
