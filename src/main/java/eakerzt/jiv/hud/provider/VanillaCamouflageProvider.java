package eakerzt.jiv.hud.provider;

import eakerzt.jiv.api.constants.ModIds;
import eakerzt.jiv.api.hud.HudBlockContext;
import eakerzt.jiv.api.hud.IBlockHudProvider;
import eakerzt.jiv.api.hud.IHudBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.TrappedChestBlock;
import org.jspecify.annotations.Nullable;

/**
 * Prevents spoiling disguised vanilla blocks (infested stone, trapped chests, powder snow)
 * for survival and adventure players.
 */
public final class VanillaCamouflageProvider implements IBlockHudProvider {
	public static final VanillaCamouflageProvider INSTANCE = new VanillaCamouflageProvider();
	private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_camouflage");

	private VanillaCamouflageProvider() {
	}

	@Override
	public Identifier getId() {
		return ID;
	}

	@Override
	public int getPriority() {
		return -1000;
	}

	@Override
	public void appendHud(HudBlockContext context, IHudBuilder builder) {
		// Header-only override.
	}

	@Override
	public @Nullable Component overrideTitle(HudBlockContext context) {
		Block disguised = getDisguisedBlock(context);
		return disguised != null ? disguised.getName() : null;
	}

	@Override
	public @Nullable ItemStack overrideIcon(HudBlockContext context) {
		Block disguised = getDisguisedBlock(context);
		return disguised != null ? new ItemStack(disguised.asItem()) : null;
	}

	private static @Nullable Block getDisguisedBlock(HudBlockContext context) {
		if (context.player().isCreative() || context.player().isSpectator()) {
			return null;
		}
		Block block = context.state().getBlock();
		if (block instanceof InfestedBlock infested) {
			return infested.getHostBlock();
		}
		if (block instanceof TrappedChestBlock) {
			return Blocks.CHEST;
		}
		if (block == Blocks.POWDER_SNOW) {
			ItemStack boots = context.player().getItemBySlot(EquipmentSlot.FEET);
			if (!boots.is(Items.LEATHER_BOOTS) && !context.player().isInPowderSnow) {
				return Blocks.SNOW_BLOCK;
			}
		}
		return null;
	}
}
