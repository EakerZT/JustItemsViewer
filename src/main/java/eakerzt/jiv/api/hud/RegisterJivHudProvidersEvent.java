package eakerzt.jiv.api.hud;

import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Fired on {@link net.neoforged.neoforge.common.NeoForge#EVENT_BUS} during mod load completion
 * so mods can register server-side HUD inspection providers and custom harvest tool icons
 * without loading client-only classes.
 */
public final class RegisterJivHudProvidersEvent extends Event {
	private final Consumer<IBlockHudProvider> globalBlockRegistrar;
	private final BiConsumer<Class<? extends Block>, IBlockHudProvider> blockRegistrar;
	private final BiConsumer<Class<? extends BlockEntity>, IBlockHudProvider> blockEntityRegistrar;
	private final BiConsumer<Class<? extends Entity>, IEntityHudProvider> entityRegistrar;
	private final BiConsumer<Integer, Function<BlockState, ItemStack>> harvestToolRegistrar;

	public RegisterJivHudProvidersEvent(
		Consumer<IBlockHudProvider> globalBlockRegistrar,
		BiConsumer<Class<? extends Block>, IBlockHudProvider> blockRegistrar,
		BiConsumer<Class<? extends BlockEntity>, IBlockHudProvider> blockEntityRegistrar,
		BiConsumer<Class<? extends Entity>, IEntityHudProvider> entityRegistrar,
		BiConsumer<Integer, Function<BlockState, ItemStack>> harvestToolRegistrar
	) {
		this.globalBlockRegistrar = globalBlockRegistrar;
		this.blockRegistrar = blockRegistrar;
		this.blockEntityRegistrar = blockEntityRegistrar;
		this.entityRegistrar = entityRegistrar;
		this.harvestToolRegistrar = harvestToolRegistrar;
	}

	public void registerBlockProvider(IBlockHudProvider provider) {
		globalBlockRegistrar.accept(provider);
	}

	public void registerBlockProvider(Class<? extends Block> blockClass, IBlockHudProvider provider) {
		blockRegistrar.accept(blockClass, provider);
	}

	public void registerBlockEntityProvider(Class<? extends BlockEntity> blockEntityClass, IBlockHudProvider provider) {
		blockEntityRegistrar.accept(blockEntityClass, provider);
	}

	public void registerEntityProvider(Class<? extends Entity> entityClass, IEntityHudProvider provider) {
		entityRegistrar.accept(entityClass, provider);
	}

	/**
	 * Registers a custom harvest tool icon for blocks matching the given tag (e.g. a modded wrench).
	 * Custom tools are evaluated before vanilla pickaxe/axe/shovel/hoe tags.
	 */
	public void registerHarvestTool(TagKey<Block> blockTag, Supplier<ItemStack> toolIconSupplier) {
		registerHarvestTool(0, blockTag, toolIconSupplier);
	}

	/**
	 * Registers a custom harvest tool icon for blocks matching the given tag with explicit priority (lower runs first).
	 */
	public void registerHarvestTool(int priority, TagKey<Block> blockTag, Supplier<ItemStack> toolIconSupplier) {
		harvestToolRegistrar.accept(priority, state -> state.is(blockTag) ? toolIconSupplier.get() : ItemStack.EMPTY);
	}

	/**
	 * Registers a dynamic harvest tool icon resolver (return {@link ItemStack#EMPTY} if not applicable).
	 */
	public void registerHarvestToolResolver(int priority, Function<BlockState, ItemStack> resolver) {
		harvestToolRegistrar.accept(priority, resolver);
	}
}
