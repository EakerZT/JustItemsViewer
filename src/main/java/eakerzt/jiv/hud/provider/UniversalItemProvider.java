package eakerzt.jiv.hud.provider;

import eakerzt.jiv.api.constants.ModIds;
import eakerzt.jiv.api.hud.HudBlockContext;
import eakerzt.jiv.api.hud.HudEntityContext;
import eakerzt.jiv.api.hud.IBlockHudProvider;
import eakerzt.jiv.api.hud.IEntityHudProvider;
import eakerzt.jiv.api.hud.IHudBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class UniversalItemProvider {
	private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "universal_items");
	private static final int MAX_COLUMNS = 9;
	private static final int MAX_ROWS_DEFAULT = 2;
	private static final int MAX_ROWS_DETAILED = 4;

	public static final IBlockHudProvider BLOCK = new IBlockHudProvider() {
		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public int getPriority() {
			return 520;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			BlockEntity be = context.blockEntity();
			if (be instanceof AbstractFurnaceBlockEntity || be instanceof BrewingStandBlockEntity) {
				return;
			}

			List<ItemStack> merged = new ArrayList<>();
			if (be instanceof ChestBlockEntity && context.state().getBlock() instanceof ChestBlock chestBlock) {
				Container compound = ChestBlock.getContainer(chestBlock, context.state(), context.level(), context.pos(), true);
				if (compound != null) {
					collectFromContainer(compound, merged);
				}
			} else {
				ResourceHandler<ItemResource> handler = context.level().getCapability(Capabilities.Item.BLOCK, context.pos(), context.state(), be, null);
				if (handler == null) {
					handler = context.level().getCapability(Capabilities.Item.BLOCK, context.pos(), context.state(), be, context.hitFace());
				}
				if (handler != null) {
					collectFromHandler(handler, merged);
				} else if (be instanceof Container container) {
					collectFromContainer(container, merged);
				}
			}

			emitGrid(merged, context.showDetails(), builder);
		}
	};

	public static final IEntityHudProvider ENTITY = new IEntityHudProvider() {
		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public int getPriority() {
			return 520;
		}

		@Override
		public void appendHud(HudEntityContext context, IHudBuilder builder) {
			if (context.entity() instanceof Player) {
				return;
			}
			List<ItemStack> merged = new ArrayList<>();
			ResourceHandler<ItemResource> handler = context.entity().getCapability(Capabilities.Item.ENTITY);
			if (handler != null) {
				collectFromHandler(handler, merged);
			} else if (context.entity() instanceof Container container) {
				collectFromContainer(container, merged);
			}
			emitGrid(merged, context.showDetails(), builder);
		}
	};

	private UniversalItemProvider() {
	}

	private static void collectFromHandler(ResourceHandler<ItemResource> handler, List<ItemStack> merged) {
		int size = handler.size();
		for (int i = 0; i < size; i++) {
			ItemResource resource = handler.getResource(i);
			int amount = handler.getAmountAsInt(i);
			if (!resource.isEmpty() && amount > 0) {
				mergeStack(merged, resource.toStack(amount));
			}
		}
	}

	private static void collectFromContainer(Container container, List<ItemStack> merged) {
		int size = container.getContainerSize();
		for (int i = 0; i < size; i++) {
			ItemStack stack = container.getItem(i);
			if (!stack.isEmpty()) {
				mergeStack(merged, stack.copy());
			}
		}
	}

	private static void mergeStack(List<ItemStack> merged, ItemStack incoming) {
		for (ItemStack existing : merged) {
			if (ItemStack.isSameItemSameComponents(existing, incoming)) {
				long total = (long) existing.getCount() + incoming.getCount();
				existing.setCount((int) Math.min(total, Integer.MAX_VALUE));
				return;
			}
		}
		merged.add(incoming);
	}

	private static void emitGrid(List<ItemStack> merged, boolean showDetails, IHudBuilder builder) {
		if (merged.isEmpty()) {
			return;
		}
		merged.sort(Comparator.comparingInt(ItemStack::getCount).reversed());
		int maxRows = showDetails ? MAX_ROWS_DETAILED : MAX_ROWS_DEFAULT;
		int maxShown = MAX_COLUMNS * maxRows;
		int extra = Math.max(0, merged.size() - maxShown);
		List<ItemStack> slice = merged.size() > maxShown ? merged.subList(0, maxShown) : merged;
		builder.itemGrid(slice, MAX_COLUMNS, maxRows, extra);
	}
}
