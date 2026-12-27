package eakerzt.jiv.hud;

import eakerzt.jiv.api.hud.HudBlockContext;
import eakerzt.jiv.api.hud.HudEntityContext;
import eakerzt.jiv.api.hud.IBlockHudProvider;
import eakerzt.jiv.api.hud.IEntityHudProvider;
import eakerzt.jiv.api.hud.RegisterJivHudProvidersEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.NeoForge;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Server-side registry of all built-in and modded HUD inspection providers.
 */
public final class HudProviderRegistry {
	private static final Logger LOGGER = LogManager.getLogger();
	private static final HudProviderRegistry INSTANCE = new HudProviderRegistry();

	private record TypedBlockProvider(Class<? extends Block> type, IBlockHudProvider provider) {
	}

	private record TypedBlockEntityProvider(Class<? extends BlockEntity> type, IBlockHudProvider provider) {
	}

	private record TypedEntityProvider(Class<? extends Entity> type, IEntityHudProvider provider) {
	}

	private final List<IBlockHudProvider> globalBlockProviders = new ArrayList<>();
	private final List<TypedBlockProvider> blockProviders = new ArrayList<>();
	private final List<TypedBlockEntityProvider> blockEntityProviders = new ArrayList<>();
	private final List<TypedEntityProvider> entityProviders = new ArrayList<>();
	private volatile boolean initialized;

	private HudProviderRegistry() {
	}

	public static HudProviderRegistry getInstance() {
		return INSTANCE;
	}

	public synchronized void initialize() {
		if (initialized) {
			return;
		}
		clear();
		RegisterJivHudProvidersEvent event = new RegisterJivHudProvidersEvent(
			this::registerGlobalBlockProvider,
			this::registerBlockProvider,
			this::registerBlockEntityProvider,
			this::registerEntityProvider,
			HudHarvestRegistry.getInstance()::register
		);
		BuiltInHudProviders.register(event);
		NeoForge.EVENT_BUS.post(event);
		sortAll();
		initialized = true;
		LOGGER.info(
			"Registered JIV HUD providers: {} global block, {} block, {} blockEntity, {} entity",
			globalBlockProviders.size(),
			blockProviders.size(),
			blockEntityProviders.size(),
			entityProviders.size()
		);
	}

	public synchronized void clear() {
		globalBlockProviders.clear();
		blockProviders.clear();
		blockEntityProviders.clear();
		entityProviders.clear();
		HudHarvestRegistry.getInstance().clear();
		initialized = false;
	}

	public synchronized void registerGlobalBlockProvider(IBlockHudProvider provider) {
		globalBlockProviders.add(provider);
	}

	public synchronized void registerBlockProvider(Class<? extends Block> blockClass, IBlockHudProvider provider) {
		blockProviders.add(new TypedBlockProvider(blockClass, provider));
	}

	public synchronized void registerBlockEntityProvider(Class<? extends BlockEntity> blockEntityClass, IBlockHudProvider provider) {
		blockEntityProviders.add(new TypedBlockEntityProvider(blockEntityClass, provider));
	}

	public synchronized void registerEntityProvider(Class<? extends Entity> entityClass, IEntityHudProvider provider) {
		entityProviders.add(new TypedEntityProvider(entityClass, provider));
	}

	public synchronized void sortAll() {
		globalBlockProviders.sort(Comparator.comparingInt(IBlockHudProvider::getPriority));
		blockProviders.sort(Comparator.comparingInt(p -> p.provider().getPriority()));
		blockEntityProviders.sort(Comparator.comparingInt(p -> p.provider().getPriority()));
		entityProviders.sort(Comparator.comparingInt(p -> p.provider().getPriority()));
	}

	public HudInspectResult collectBlock(HudBlockContext context, int targetHash) {
		List<IBlockHudProvider> matched = new ArrayList<>();
		Block block = context.state().getBlock();
		BlockEntity blockEntity = context.blockEntity();

		matched.addAll(globalBlockProviders);
		for (TypedBlockProvider entry : blockProviders) {
			if (entry.type().isInstance(block)) {
				matched.add(entry.provider());
			}
		}
		if (blockEntity != null) {
			for (TypedBlockEntityProvider entry : blockEntityProviders) {
				if (entry.type().isInstance(blockEntity)) {
					matched.add(entry.provider());
				}
			}
		}
		matched.sort(Comparator.comparingInt(IBlockHudProvider::getPriority));

		HudBuilder builder = new HudBuilder();
		@Nullable Component titleOverride = null;
		ItemStack iconOverride = ItemStack.EMPTY;

		for (IBlockHudProvider provider : matched) {
			try {
				if (titleOverride == null) {
					titleOverride = provider.overrideTitle(context);
				}
				if (iconOverride.isEmpty()) {
					ItemStack icon = provider.overrideIcon(context);
					if (icon != null && !icon.isEmpty()) {
						iconOverride = icon.copy();
					}
				}
				provider.appendHud(context, builder);
			} catch (Throwable t) {
				LOGGER.error("Error running block HUD provider {}", provider.getId(), t);
			}
		}
		return new HudInspectResult(targetHash, titleOverride, iconOverride, builder.build());
	}

	public HudInspectResult collectEntity(HudEntityContext context, int targetHash) {
		List<IEntityHudProvider> matched = new ArrayList<>();
		Entity entity = context.entity();
		for (TypedEntityProvider entry : entityProviders) {
			if (entry.type().isInstance(entity)) {
				matched.add(entry.provider());
			}
		}
		matched.sort(Comparator.comparingInt(IEntityHudProvider::getPriority));

		HudBuilder builder = new HudBuilder();
		@Nullable Component titleOverride = null;
		for (IEntityHudProvider provider : matched) {
			try {
				if (titleOverride == null) {
					titleOverride = provider.overrideTitle(context);
				}
				provider.appendHud(context, builder);
			} catch (Throwable t) {
				LOGGER.error("Error running entity HUD provider {}", provider.getId(), t);
			}
		}
		return new HudInspectResult(targetHash, titleOverride, ItemStack.EMPTY, builder.build());
	}
}
