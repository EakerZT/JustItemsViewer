package eakerzt.jiv.hud.client;

import eakerzt.jiv.api.constants.VanillaTypes;
import eakerzt.jiv.api.hud.HudElement;
import eakerzt.jiv.api.neoforge.NeoForgeTypes;
import eakerzt.jiv.api.recipe.IFocus;
import eakerzt.jiv.api.recipe.RecipeIngredientRole;
import eakerzt.jiv.api.runtime.IJivRuntime;
import eakerzt.jiv.common.Internal;
import eakerzt.jiv.common.platform.Services;
import eakerzt.jiv.hud.HudInspectResult;
import eakerzt.jiv.hud.network.PacketHudInspectRequest;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Manages client-side raycasting, server polling, pinning, and JIV recipe lookup for the HUD.
 */
public final class HudClientController {
	private static final HudClientController INSTANCE = new HudClientController();

	public record HudSnapshot(
		Component title,
		ItemStack icon,
		@Nullable FluidStack fluidTarget,
		@Nullable Component modName,
		List<HudElement> body,
		boolean pinned,
		float breakingProgress,
		boolean canHarvest,
		ItemStack harvestToolIcon,
		boolean showHarvestBadge,
		@Nullable Identifier targetId,
		@Nullable BlockPos targetPos
	) {
	}

	private sealed interface TargetKey {
		int targetHash();

		record BlockTarget(BlockPos pos, Direction hitFace) implements TargetKey {
			@Override
			public int targetHash() {
				return Objects.hash(1, pos, hitFace);
			}
		}

		record EntityTarget(int entityId) implements TargetKey {
			@Override
			public int targetHash() {
				return Objects.hash(2, entityId);
			}
		}
	}

	private @Nullable TargetKey activeTarget;
	private @Nullable TargetKey pinnedTarget;
	private @Nullable HudInspectResult lastServerResult;
	private @Nullable HudSnapshot currentSnapshot;
	private boolean lastShowDetails;
	private int ticksSinceRequest;
	private int waitingForServerTicks;

	private HudClientController() {
	}

	public static HudClientController getInstance() {
		return INSTANCE;
	}

	public @Nullable HudSnapshot getCurrentSnapshot() {
		return currentSnapshot;
	}

	public void clear() {
		activeTarget = null;
		pinnedTarget = null;
		lastServerResult = null;
		currentSnapshot = null;
		ticksSinceRequest = 0;
		waitingForServerTicks = 0;
	}

	public void toggleEnabled() {
		boolean next = !HudClientConfig.isEnabled();
		HudClientConfig.setEnabled(next);
		if (!next) {
			currentSnapshot = null;
		}
	}

	public void toggleFluids() {
		HudClientConfig.setShowFluids(!HudClientConfig.isShowFluids());
		ticksSinceRequest = Integer.MAX_VALUE / 2;
	}

	public void togglePin() {
		if (pinnedTarget != null) {
			pinnedTarget = null;
		} else if (activeTarget != null) {
			pinnedTarget = activeTarget;
		}
		ticksSinceRequest = Integer.MAX_VALUE / 2;
	}

	public void lookupRecipes(boolean uses) {
		HudSnapshot snapshot = currentSnapshot;
		if (snapshot == null) {
			return;
		}
		Internal.getOptionalJivRuntime().ifPresent(runtime -> {
			RecipeIngredientRole role = uses ? RecipeIngredientRole.INPUT : RecipeIngredientRole.OUTPUT;
			if (snapshot.fluidTarget() != null && !snapshot.fluidTarget().isEmpty()) {
				var typedFluid = runtime.getIngredientManager()
					.createTypedIngredient(NeoForgeTypes.FLUID_STACK, snapshot.fluidTarget(), true);
				if (typedFluid.isPresent()) {
					IFocus<FluidStack> focus = runtime.getJivHelpers().getFocusFactory().createFocus(role, typedFluid.get());
					runtime.getRecipesGui().show(focus);
					return;
				}
			}
			if (!snapshot.icon().isEmpty()) {
				openJivForStack(runtime, snapshot.icon(), role);
			}
		});
	}

	public void copyTargetInfo() {
		HudSnapshot snapshot = currentSnapshot;
		Minecraft mc = Minecraft.getInstance();
		if (snapshot == null || snapshot.targetId() == null || mc.player == null) {
			return;
		}
		String copied = snapshot.targetId().toString();
		if (mc.player.isShiftKeyDown() && snapshot.targetPos() != null) {
			BlockPos pos = snapshot.targetPos();
			copied = copied + " @ " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
		}
		mc.keyboardHandler.setClipboard(copied);
		mc.player.sendOverlayMessage(Component.translatable("jiv.hud.copied", copied).withStyle(ChatFormatting.GREEN));
	}

	private static void openJivForStack(IJivRuntime runtime, ItemStack stack, RecipeIngredientRole role) {
		runtime.getIngredientManager().createTypedIngredient(VanillaTypes.ITEM_STACK, stack, true)
			.ifPresent(typed -> {
				IFocus<ItemStack> focus = runtime.getJivHelpers().getFocusFactory().createFocus(role, typed);
				runtime.getRecipesGui().show(focus);
			});
	}

	public void onServerResult(HudInspectResult result) {
		if (activeTarget != null && activeTarget.targetHash() == result.targetHash()) {
			lastServerResult = result;
			waitingForServerTicks = 0;
			Minecraft mc = Minecraft.getInstance();
			if (mc.level != null && mc.player != null && HudClientConfig.isEnabled() && !mc.options.hideGui) {
				currentSnapshot = buildSnapshot(mc, mc.level, mc.player, activeTarget, pinnedTarget != null);
			}
		}
	}

	public void onClientTick() {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		LocalPlayer player = mc.player;
		if (level == null || player == null || !HudClientConfig.isEnabled() || mc.options.hideGui) {
			currentSnapshot = null;
			return;
		}
		if (mc.screen != null && pinnedTarget == null) {
			currentSnapshot = null;
			return;
		}

		boolean showDetails = player.isShiftKeyDown();
		TargetKey target = pinnedTarget != null ? validatePinned(level, pinnedTarget) : raycastTarget(mc, level, player);
		if (target == null) {
			activeTarget = null;
			lastServerResult = null;
			currentSnapshot = null;
			waitingForServerTicks = 0;
			return;
		}

		boolean targetChanged = !target.equals(activeTarget);
		boolean detailsChanged = showDetails != lastShowDetails;
		activeTarget = target;
		lastShowDetails = showDetails;
		if (targetChanged) {
			lastServerResult = null;
			waitingForServerTicks = 0;
		}

		ticksSinceRequest++;
		if (targetChanged || detailsChanged || ticksSinceRequest >= HudClientConfig.getRefreshIntervalTicks()) {
			ticksSinceRequest = 0;
			sendRequest(target, showDetails);
		}

		// Only buffer 1-2 ticks for targets that carry server data (block entities or entities)
		// so plain blocks (stone, planks, grass) switch immediately with zero latency.
		boolean expectsServerData = target instanceof TargetKey.EntityTarget
			|| (target instanceof TargetKey.BlockTarget(BlockPos pos, Direction face) && level.getBlockEntity(pos) != null);
		if (expectsServerData && lastServerResult == null && currentSnapshot != null && waitingForServerTicks < 2) {
			waitingForServerTicks++;
			return;
		}

		currentSnapshot = buildSnapshot(mc, level, player, target, pinnedTarget != null);
	}

	private @Nullable TargetKey validatePinned(ClientLevel level, TargetKey pinned) {
		if (pinned instanceof TargetKey.BlockTarget blockTarget) {
			if (!level.isLoaded(blockTarget.pos()) || level.getBlockState(blockTarget.pos()).isAir()) {
				pinnedTarget = null;
				return null;
			}
			return blockTarget;
		}
		if (pinned instanceof TargetKey.EntityTarget entityTarget) {
			if (level.getEntity(entityTarget.entityId()) == null) {
				pinnedTarget = null;
				return null;
			}
			return entityTarget;
		}
		return null;
	}

	private @Nullable TargetKey raycastTarget(Minecraft mc, ClientLevel level, LocalPlayer player) {
		Entity camera = mc.getCameraEntity();
		if (camera == null) {
			return null;
		}
		double blockRange = player.blockInteractionRange();
		double entityRange = player.entityInteractionRange();
		double maxRange = Math.max(blockRange, entityRange);

		Vec3 eyePos = camera.getEyePosition(1.0F);
		Vec3 viewVec = camera.getViewVector(1.0F);
		Vec3 endPos = eyePos.add(viewVec.scale(maxRange));

		ClipContext.Fluid fluidMode = HudClientConfig.isShowFluids() ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE;
		BlockHitResult blockHit = level.clip(new ClipContext(eyePos, endPos, ClipContext.Block.OUTLINE, fluidMode, camera));
		double blockDistSqr = blockHit.getType() != HitResult.Type.MISS
			? blockHit.getLocation().distanceToSqr(eyePos)
			: maxRange * maxRange;

		AABB searchBox = camera.getBoundingBox().expandTowards(viewVec.scale(entityRange)).inflate(1.0);
		EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
			camera,
			eyePos,
			endPos,
			searchBox,
			e -> !e.isSpectator() && e.isPickable(),
			Math.min(blockDistSqr, entityRange * entityRange)
		);
		if (entityHit != null) {
			return new TargetKey.EntityTarget(entityHit.getEntity().getId());
		}

		if (blockHit.getType() == HitResult.Type.BLOCK && blockDistSqr <= blockRange * blockRange) {
			BlockState state = level.getBlockState(blockHit.getBlockPos());
			if (!state.isAir()) {
				return new TargetKey.BlockTarget(blockHit.getBlockPos().immutable(), blockHit.getDirection());
			}
		}
		return null;
	}

	private void sendRequest(TargetKey target, boolean showDetails) {
		try {
			PacketHudInspectRequest packet = switch (target) {
				case TargetKey.BlockTarget(BlockPos pos, Direction hitFace) ->
					PacketHudInspectRequest.forBlock(target.targetHash(), pos, hitFace, showDetails);
				case TargetKey.EntityTarget(int entityId) ->
					PacketHudInspectRequest.forEntity(target.targetHash(), entityId, showDetails);
			};
			Internal.getServerConnection().sendPacketToServer(packet);
		} catch (IllegalStateException ignored) {
			// Connection not ready yet.
		}
	}

	private @Nullable HudSnapshot buildSnapshot(
		Minecraft mc,
		ClientLevel level,
		LocalPlayer player,
		TargetKey target,
		boolean pinned
	) {
		HudInspectResult server = lastServerResult != null && lastServerResult.targetHash() == target.targetHash()
			? lastServerResult
			: null;

		if (target instanceof TargetKey.BlockTarget(BlockPos pos, Direction hitFace)) {
			BlockState state = level.getBlockState(pos);
			if (state.isAir()) {
				return null;
			}
			FluidState fluidState = state.getFluidState();
			boolean isFluidBlock = !fluidState.isEmpty() && state.getBlock().asItem().getDefaultInstance().isEmpty();

			Component title = server != null && server.titleOverride() != null
				? server.titleOverride()
				: (isFluidBlock
					? fluidState.getFluidType().getDescription()
					: state.getBlock().getName());

			ItemStack icon;
			if (server != null && !server.iconOverride().isEmpty()) {
				icon = server.iconOverride();
			} else if (isFluidBlock) {
				icon = fluidState.getType().getBucket().getDefaultInstance();
			} else {
				icon = state.getCloneItemStack(level, pos, false);
				if (icon.isEmpty()) {
					icon = new ItemStack(state.getBlock().asItem());
				}
			}

			List<HudElement> body = new ArrayList<>();
			boolean canHarvest = true;
			ItemStack harvestToolIcon = ItemStack.EMPTY;
			boolean showHarvestBadge = false;
			if (!isFluidBlock && state.getDestroySpeed(level, pos) >= 0) {
				canHarvest = EventHooks.doPlayerHarvestCheck(player, state, level, pos);
				if (HudClientConfig.isShowHarvestInfo()) {
					harvestToolIcon = HudHarvestResolver.resolveToolIcon(state);
					showHarvestBadge = !harvestToolIcon.isEmpty() || state.requiresCorrectToolForDrops();
				}
			}
			float breakingProgress = 0F;
			if (HudClientConfig.isShowBreakingProgress()) {
				breakingProgress = getBreakingProgress(mc.gameMode, pos);
			}
			if (server != null) {
				body.addAll(server.elements());
			}

			Identifier targetId = isFluidBlock
				? BuiltInRegistries.FLUID.getKey(fluidState.getType())
				: BuiltInRegistries.BLOCK.getKey(state.getBlock());

			if (shouldShowDebugInfo(mc)) {
				body.add(new HudElement.Text(Component.literal(targetId.toString()).withStyle(ChatFormatting.DARK_GRAY)));
				body.add(new HudElement.Text(
					Component.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + " [" + hitFace.getSerializedName() + "]")
						.withStyle(ChatFormatting.DARK_GRAY)
				));
				if (player.isShiftKeyDown()) {
					String props = state.getValues()
						.limit(6)
						.map(v -> v.property().getName() + "=" + formatPropertyValue(v.property(), v.value()))
						.collect(Collectors.joining(", "));
					if (!props.isEmpty()) {
						body.add(new HudElement.Text(Component.literal(props).withStyle(ChatFormatting.DARK_GRAY)));
					}
				}
			}

			Component modName = null;
			if (HudClientConfig.isShowModName()) {
				String name = Services.PLATFORM.getModHelper().getModNameForModId(targetId.getNamespace());
				modName = Component.literal(name).withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC);
			}

			FluidStack fluidTarget = isFluidBlock ? new FluidStack(fluidState.getType(), FluidType.BUCKET_VOLUME) : null;
			return new HudSnapshot(
				title,
				icon,
				fluidTarget,
				modName,
				body,
				pinned,
				breakingProgress,
				canHarvest,
				harvestToolIcon,
				showHarvestBadge,
				targetId,
				pos
			);
		}

		if (target instanceof TargetKey.EntityTarget(int entityId)) {
			Entity entity = level.getEntity(entityId);
			if (entity == null) {
				return null;
			}
			Component title = server != null && server.titleOverride() != null
				? server.titleOverride()
				: entity.getDisplayName();

			ItemStack icon = ItemStack.EMPTY;
			if (server != null && !server.iconOverride().isEmpty()) {
				icon = server.iconOverride();
			} else {
				ItemStack picked = entity.getPickResult();
				if (picked != null && !picked.isEmpty()) {
					icon = picked;
				} else {
					icon = SpawnEggItem.byId(entity.getType())
						.map(holder -> new ItemStack(holder.value()))
						.orElse(ItemStack.EMPTY);
				}
			}

			List<HudElement> body = new ArrayList<>();
			if (server != null) {
				body.addAll(server.elements());
			}

			Identifier targetId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
			if (shouldShowDebugInfo(mc)) {
				body.add(new HudElement.Text(Component.literal(targetId.toString()).withStyle(ChatFormatting.DARK_GRAY)));
			}

			Component modName = null;
			if (HudClientConfig.isShowModName()) {
				String name = Services.PLATFORM.getModHelper().getModNameForModId(targetId.getNamespace());
				modName = Component.literal(name).withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC);
			}

			return new HudSnapshot(
				title,
				icon,
				null,
				modName,
				body,
				pinned,
				0F,
				true,
				ItemStack.EMPTY,
				false,
				targetId,
				entity.blockPosition()
			);
		}

		return null;
	}

	private static boolean shouldShowDebugInfo(Minecraft mc) {
		return switch (HudClientConfig.getDebugInfoMode()) {
			case OFF -> false;
			case ALWAYS -> true;
			case ADVANCED_TOOLTIPS -> mc.options.advancedItemTooltips;
		};
	}

	@SuppressWarnings("unchecked")
	private static <T extends Comparable<T>> String formatPropertyValue(Property<T> property, Comparable<?> value) {
		return property.getName((T) value);
	}

	private static float getBreakingProgress(@Nullable MultiPlayerGameMode gameMode, BlockPos pos) {
		if (gameMode == null || !pos.equals(gameMode.destroyBlockPos)) {
			return 0F;
		}
		return Math.clamp(gameMode.destroyProgress, 0F, 1F);
	}
}
