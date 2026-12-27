package eakerzt.jiv.hud;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Common-safe registry for custom block harvest tool icon resolvers (e.g. modded wrenches).
 */
public final class HudHarvestRegistry {
	private static final HudHarvestRegistry INSTANCE = new HudHarvestRegistry();

	private record Entry(int priority, Function<BlockState, ItemStack> resolver) {
	}

	private final List<Entry> entries = new ArrayList<>();

	private HudHarvestRegistry() {
	}

	public static HudHarvestRegistry getInstance() {
		return INSTANCE;
	}

	public synchronized void clear() {
		entries.clear();
	}

	public synchronized void register(int priority, Function<BlockState, ItemStack> resolver) {
		entries.add(new Entry(priority, resolver));
		entries.sort(Comparator.comparingInt(Entry::priority));
	}

	public synchronized void register(int priority, TagKey<Block> blockTag, Supplier<ItemStack> toolIconSupplier) {
		register(priority, state -> state.is(blockTag) ? toolIconSupplier.get() : ItemStack.EMPTY);
	}

	public synchronized ItemStack resolveCustomTool(BlockState state) {
		for (Entry entry : entries) {
			ItemStack icon = entry.resolver().apply(state);
			if (icon != null && !icon.isEmpty()) {
				return icon;
			}
		}
		return ItemStack.EMPTY;
	}
}
