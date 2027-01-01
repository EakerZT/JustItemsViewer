package eakerzt.jiv.hud.client;

import eakerzt.jiv.api.constants.ModIds;
import eakerzt.jiv.api.hud.HudElement;
import eakerzt.jiv.common.platform.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Renders the JIV world-inspection HUD overlay using sprite-based frames and bars.
 *
 * Sprite locations (replaceable by resource packs or custom redraws):
 * - {@code assets/jiv/textures/gui/sprites/hud/card_background.png} (+ .mcmeta 9-slice)
 * - {@code assets/jiv/textures/gui/sprites/hud/bar_box.png} (+ .mcmeta 9-slice)
 * - {@code assets/jiv/textures/gui/sprites/hud/progress_bar.png}
 * - {@code assets/jiv/textures/gui/sprites/hud/energy_bar.png}
 * - {@code assets/jiv/textures/gui/sprites/hud/bar_fill.png}
 * - {@code assets/jiv/textures/gui/sprites/hud/arrow_empty.png}
 * - {@code assets/jiv/textures/gui/sprites/hud/arrow_filled.png}
 */
public final class HudOverlayRenderer {
	public static final Identifier SPRITE_CARD_BG = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "hud/card_background");
	public static final Identifier SPRITE_CARD_CLASSIC = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "hud/card_classic");
	public static final Identifier SPRITE_BAR_BOX = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "hud/bar_box");
	public static final Identifier SPRITE_PROGRESS_BAR = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "hud/progress_bar");
	public static final Identifier SPRITE_ENERGY_BAR = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "hud/energy_bar");
	public static final Identifier SPRITE_BAR_FILL = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "hud/bar_fill");
	public static final Identifier SPRITE_ARROW_EMPTY = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "hud/arrow_empty");
	public static final Identifier SPRITE_ARROW_FILLED = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "hud/arrow_filled");

	private static final Identifier VANILLA_HEART_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container");
	private static final Identifier VANILLA_HEART_FULL = Identifier.withDefaultNamespace("hud/heart/full");
	private static final Identifier VANILLA_HEART_HALF = Identifier.withDefaultNamespace("hud/heart/half");
	private static final Identifier VANILLA_HEART_ABSORBING_FULL = Identifier.withDefaultNamespace("hud/heart/absorbing_full");
	private static final Identifier VANILLA_HEART_ABSORBING_HALF = Identifier.withDefaultNamespace("hud/heart/absorbing_half");
	private static final Identifier VANILLA_ARMOR_EMPTY = Identifier.withDefaultNamespace("hud/armor_empty");
	private static final Identifier VANILLA_ARMOR_FULL = Identifier.withDefaultNamespace("hud/armor_full");
	private static final Identifier VANILLA_ARMOR_HALF = Identifier.withDefaultNamespace("hud/armor_half");

	private static final int MAX_HEALTH_FOR_ICONS = 40;
	private static final int MAX_ARMOR_FOR_ICONS = 20;
	private static final int ICONS_PER_ROW = 10;

	private static final int CARD_PADDING = 6;
	private static final int LINE_SPACING = 2;
	private static final int ICON_SIZE = 16;
	private static final int ICON_GAP = 5;
	private static final int BAR_MIN_WIDTH = 108;
	private static final int BAR_HEIGHT_WITH_TEXT = 13;
	private static final int BAR_HEIGHT_COMPACT = 8;
	private static final int ARROW_WIDTH = 22;
	private static final int ARROW_HEIGHT = 16;
	private static final int SLOT_SIZE = 18;

	private static final float TRANSITION_DURATION_MS = 75.0F;

	private int bossBarBottomY = 0;

	// Wall-clock sub-pixel animation & anti-flicker linger state
	private HudClientController.@Nullable HudSnapshot lingerSnapshot;
	private long lastFrameNanos = 0L;
	private float disappearMs = 0F;
	private float visibilityAlpha = 0F;

	private float currentX = 0F;
	private float currentY = 0F;
	private float currentW = -1F;
	private float currentH = -1F;

	private float startX = 0F;
	private float startY = 0F;
	private float startW = 0F;
	private float startH = 0F;

	private float targetX = 0F;
	private float targetY = 0F;
	private float targetW = -1F;
	private float targetH = -1F;
	private long transitionStartNanos = 0L;

	private static final class SmoothProgress {
		float value;
		float target;
		float speed = 0.25F;
		float ticksSinceTargetChange = 0F;

		SmoothProgress(float initial) {
			this.value = initial;
			this.target = initial;
		}

		float update(float newTarget, float deltaTicks, boolean allowDecrease) {
			float clamped = Math.clamp(newTarget, 0F, 1F);
			if (Math.abs(clamped - target) > 0.0001F) {
				if (!allowDecrease && clamped < target) {
					// Wrapped to a new cycle: snap immediately without rewinding.
					value = clamped;
					target = clamped;
					ticksSinceTargetChange = 0F;
					return value;
				}
				if (ticksSinceTargetChange > 0.5F && ticksSinceTargetChange < 20F) {
					float rate = Math.abs(clamped - target) / ticksSinceTargetChange;
					speed = Math.clamp(rate * 1.15F, 0.01F, 0.5F);
				} else {
					speed = 0.25F;
				}
				target = clamped;
				ticksSinceTargetChange = 0F;
			} else {
				ticksSinceTargetChange += deltaTicks;
			}

			float diff = target - value;
			if (Math.abs(diff) < 0.0005F) {
				value = target;
			} else {
				// Steady linear chase blended with gentle exponential catch-up
				float step = Math.signum(diff) * Math.min(Math.abs(diff), Math.max(speed * deltaTicks, Math.abs(diff) * 0.22F * deltaTicks));
				value += step;
			}
			return value;
		}
	}

	private @Nullable Component lastProgressTargetTitle;
	private final Map<Integer, SmoothProgress> smoothedProgress = new HashMap<>();
	private int progressBarIndex = 0;
	private float savedBreakingProgress = 0F;
	private float breakingLineAlpha = 0F;
	private boolean savedBreakingCanHarvest = true;

	public void clear() {
		lingerSnapshot = null;
		lastFrameNanos = 0L;
		disappearMs = 0F;
		visibilityAlpha = 0F;
		currentW = -1F;
		currentH = -1F;
		targetW = -1F;
		targetH = -1F;
		transitionStartNanos = 0L;
		lastProgressTargetTitle = null;
		smoothedProgress.clear();
		savedBreakingProgress = 0F;
		breakingLineAlpha = 0F;
		savedBreakingCanHarvest = true;
	}

	public void recordBossBarBottom(int bottomY) {
		if (bottomY > bossBarBottomY) {
			bossBarBottomY = bottomY;
		}
	}

	public void render(GuiGraphicsExtractor graphics) {
		renderInternal(graphics, false);
	}

	public void renderPinnedInScreen(GuiGraphicsExtractor graphics) {
		HudClientController.HudSnapshot snapshot = HudClientController.getInstance().getCurrentSnapshot();
		if (snapshot != null && snapshot.pinned()) {
			renderInternal(graphics, true);
		}
	}

	private void renderInternal(GuiGraphicsExtractor graphics, boolean inScreen) {
		try {
			Minecraft mc = Minecraft.getInstance();
			if (mc.level == null || mc.options.hideGui || !HudClientConfig.isEnabled()) {
				clear();
				return;
			}
			if (!inScreen && mc.screen != null) {
				return;
			}

			long nowNanos = System.nanoTime();
			float frameMs = lastFrameNanos == 0L
				? 16.67F
				: Math.clamp((nowNanos - lastFrameNanos) / 1_000_000.0F, 0.1F, 100.0F);
			lastFrameNanos = nowNanos;
			float deltaTicks = frameMs / 50.0F;

			HudClientController.HudSnapshot liveSnapshot = HudClientController.getInstance().getCurrentSnapshot();
			if (bossBarBottomY > 0 && HudClientConfig.isHideWithBossBar()) {
				liveSnapshot = null;
			}

			boolean animate = HudClientConfig.isAnimationEnabled();
			float lingerLimitMs = HudClientConfig.getLingerTicks() * 50.0F;
			boolean shouldShow;
			HudClientController.HudSnapshot snapshot;

			if (liveSnapshot != null) {
				lingerSnapshot = liveSnapshot;
				disappearMs = 0F;
				shouldShow = true;
				snapshot = liveSnapshot;
			} else if (lingerSnapshot != null) {
				disappearMs += frameMs;
				shouldShow = disappearMs < lingerLimitMs;
				snapshot = lingerSnapshot;
			} else {
				clear();
				return;
			}

			if (animate) {
				float speed = shouldShow ? 0.018F : 0.015F; // snappy ~55-65ms cohesive show/hide
				visibilityAlpha = Mth.clamp(visibilityAlpha + (shouldShow ? speed : -speed) * frameMs, 0F, 1F);
			} else {
				visibilityAlpha = shouldShow ? 1F : 0F;
			}

			if (visibilityAlpha < 0.08F) {
				if (!shouldShow) {
					clear();
				}
				return;
			}

			Font font = mc.font;
			boolean hasIcon = !snapshot.icon().isEmpty();

			if (!snapshot.title().equals(lastProgressTargetTitle)) {
				lastProgressTargetTitle = snapshot.title();
				smoothedProgress.clear();
			}

			Component titleText = snapshot.pinned()
				? Component.empty()
					.append(snapshot.title())
					.append(Component.literal(" [PIN]").withStyle(ChatFormatting.GOLD))
				: snapshot.title();

			int harvestBadgeWidth = snapshot.showHarvestBadge() ? 18 : 0;
			int headerHeight = Math.max(font.lineHeight, snapshot.showHarvestBadge() ? 12 : font.lineHeight);
			int contentWidth = font.width(titleText) + harvestBadgeWidth;
			int contentHeight = headerHeight;

			for (HudElement element : snapshot.body()) {
				Size size = measure(font, element);
				contentWidth = Math.max(contentWidth, size.width());
				contentHeight += LINE_SPACING + size.height();
			}

			if (snapshot.modName() != null) {
				contentWidth = Math.max(contentWidth, font.width(snapshot.modName()));
				contentHeight += LINE_SPACING + font.lineHeight;
			}

			int innerWidth = contentWidth + (hasIcon ? ICON_SIZE + ICON_GAP : 0);
			int innerHeight = Math.max(contentHeight, hasIcon ? ICON_SIZE : 0);

			float scale = HudClientConfig.getScale();
			float expectedW = innerWidth + CARD_PADDING * 2;
			float expectedH = innerHeight + CARD_PADDING * 2;
			float scaledW = expectedW * scale;
			float scaledH = expectedH * scale;
			int screenWidth = mc.getWindow().getGuiScaledWidth();
			int screenHeight = mc.getWindow().getGuiScaledHeight();

			float expectedX;
			float expectedY;
			switch (HudClientConfig.getAnchor()) {
				case TOP_LEFT -> {
					expectedX = 8 + HudClientConfig.getOffsetX();
					expectedY = HudClientConfig.getOffsetY();
				}
				case TOP_RIGHT -> {
					expectedX = screenWidth - scaledW - 8 + HudClientConfig.getOffsetX();
					expectedY = HudClientConfig.getOffsetY();
				}
				case BOTTOM_LEFT -> {
					expectedX = 8 + HudClientConfig.getOffsetX();
					expectedY = screenHeight - scaledH - HudClientConfig.getOffsetY();
				}
				case BOTTOM_RIGHT -> {
					expectedX = screenWidth - scaledW - 8 + HudClientConfig.getOffsetX();
					expectedY = screenHeight - scaledH - HudClientConfig.getOffsetY();
				}
				case TOP_CENTER -> {
					expectedX = (screenWidth - scaledW) * 0.5F + HudClientConfig.getOffsetX();
					expectedY = HudClientConfig.getOffsetY();
					if (!inScreen && bossBarBottomY > 0) {
						expectedY = Math.max(expectedY, bossBarBottomY + 4);
					}
				}
				default -> {
					expectedX = (screenWidth - scaledW) * 0.5F + HudClientConfig.getOffsetX();
					expectedY = HudClientConfig.getOffsetY();
				}
			}

			// Snap target coordinates to whole GUI pixels so resting 1px borders are always razor-sharp
			expectedX = Math.round(expectedX);
			expectedY = Math.round(expectedY);

			float transitionProgress = 1.0F;
			if (!animate || currentW < 0F) {
				currentX = targetX = startX = expectedX;
				currentY = targetY = startY = expectedY;
				currentW = targetW = startW = expectedW;
				currentH = targetH = startH = expectedH;
				transitionStartNanos = 0L;
			} else {
				boolean rectChanged = Math.abs(expectedW - targetW) > 0.1F
					|| Math.abs(expectedH - targetH) > 0.1F
					|| Math.abs(expectedX - targetX) > 0.1F
					|| Math.abs(expectedY - targetY) > 0.1F;
				if (rectChanged) {
					startX = currentX;
					startY = currentY;
					startW = currentW;
					startH = currentH;
					targetX = expectedX;
					targetY = expectedY;
					targetW = expectedW;
					targetH = expectedH;
					transitionStartNanos = nowNanos;
				}
				if (transitionStartNanos > 0L) {
					float elapsedMs = (nowNanos - transitionStartNanos) / 1_000_000.0F;
					transitionProgress = Math.clamp(elapsedMs / TRANSITION_DURATION_MS, 0F, 1F);
					// Smooth cubic ease-out: 1 - (1 - t)^3
					float eased = 1F - (1F - transitionProgress) * (1F - transitionProgress) * (1F - transitionProgress);
					currentX = Mth.lerp(eased, startX, targetX);
					currentY = Mth.lerp(eased, startY, targetY);
					currentW = Mth.lerp(eased, startW, targetW);
					currentH = Mth.lerp(eased, startH, targetH);
					if (transitionProgress >= 1F) {
						currentX = targetX;
						currentY = targetY;
						currentW = targetW;
						currentH = targetH;
						transitionStartNanos = 0L;
					}
				}
			}

			int cardWidth = Math.round(currentW);
			int cardHeight = Math.round(currentH);
			float showHideAlpha = visibilityAlpha;
			float contentAlpha = Math.min(showHideAlpha, Math.max(transitionProgress, 0.65F));

			var pose = graphics.pose();
			pose.pushMatrix();
			// Apply show/hide slide + scale ONLY from showHideAlpha (never from target-switch resize!)
			float showEase = 1F - (1F - showHideAlpha) * (1F - showHideAlpha);
			float hideScale = animate ? (0.88F + 0.12F * showEase) : 1.0F;
			float slideOffsetY = animate ? (1F - showEase) * -3.5F : 0F;
			float totalScale = scale * hideScale;
			float centerOffsetX = (cardWidth * scale - cardWidth * totalScale) * 0.5F;
			pose.translate(currentX + centerOffsetX, currentY + slideOffsetY);
			if (totalScale != 1.0F) {
				pose.scale(totalScale, totalScale);
			}

			float bgAlpha = showHideAlpha * HudClientConfig.getBackgroundAlpha();
			if (bgAlpha > 0.01F) {
				switch (HudClientConfig.getTheme()) {
					case DARK -> graphics.blitSprite(
						RenderPipelines.GUI_TEXTURED, SPRITE_CARD_BG, 0, 0, cardWidth, cardHeight, ARGB.white(bgAlpha)
					);
					case CLASSIC -> graphics.blitSprite(
						RenderPipelines.GUI_TEXTURED, SPRITE_CARD_CLASSIC, 0, 0, cardWidth, cardHeight, ARGB.white(bgAlpha)
					);
					case MINIMAL -> graphics.fill(
						0, 0, cardWidth, cardHeight, applyAlpha(0xCC12141A, bgAlpha)
					);
				}
			}

			graphics.enableScissor(1, 1, Math.max(1, cardWidth - 1), Math.max(1, cardHeight - 1));

			int textX = CARD_PADDING + (hasIcon ? ICON_SIZE + ICON_GAP : 0);
			int cursorY = CARD_PADDING;

			// Use showHideAlpha for item shrink threshold so switching targets never shrinks item icons
			float savedVisibilityAlpha = visibilityAlpha;
			visibilityAlpha = showHideAlpha;
			if (hasIcon && showHideAlpha >= 0.35F) {
				int iconY = CARD_PADDING + Math.max(0, (Math.min(innerHeight, 24) - ICON_SIZE) / 2);
				renderScaledItem(graphics, font, snapshot.icon(), CARD_PADDING, iconY, ICON_SIZE, false);
			}

			int textAlphaColor = ARGB.white(contentAlpha);
			int titleY = cursorY + (headerHeight - font.lineHeight) / 2 + 1;
			graphics.text(font, titleText, textX, titleY, textAlphaColor, true);

			if (snapshot.showHarvestBadge()) {
				int badgeY = cursorY + (headerHeight - 12) / 2;
				renderHarvestBadge(graphics, font, snapshot.harvestToolIcon(), snapshot.canHarvest(), cardWidth - CARD_PADDING - 13, badgeY);
			}

			cursorY += headerHeight + LINE_SPACING;

			visibilityAlpha = contentAlpha;
			progressBarIndex = 0;
			for (HudElement element : snapshot.body()) {
				Size size = measure(font, element);
				renderElement(graphics, font, element, textX, cursorY, contentWidth, deltaTicks, showHideAlpha);
				cursorY += size.height() + LINE_SPACING;
			}

			if (snapshot.modName() != null) {
				graphics.text(font, snapshot.modName(), textX, cursorY, textAlphaColor, true);
			}
			graphics.disableScissor();

			renderBreakingLine(graphics, mc, snapshot, cardWidth, cardHeight, deltaTicks, showHideAlpha);

			pose.popMatrix();
			visibilityAlpha = savedVisibilityAlpha;
		} finally {
			bossBarBottomY = 0;
		}
	}

	private void renderScaledItem(
		GuiGraphicsExtractor graphics,
		Font font,
		ItemStack stack,
		int x,
		int y,
		int size,
		boolean showCount
	) {
		renderScaledItem(graphics, font, stack, x, y, size, showCount, visibilityAlpha);
	}

	private void renderScaledItem(
		GuiGraphicsExtractor graphics,
		Font font,
		ItemStack stack,
		int x,
		int y,
		int size,
		boolean showCount,
		float itemAlpha
	) {
		// Smoothly shrink opaque item models ONLY during show/hide fade-out
		float itemFadeScale = itemAlpha < 0.7F ? Math.clamp((itemAlpha - 0.35F) / 0.35F, 0F, 1F) : 1F;
		float finalScale = (size / (float) ICON_SIZE) * itemFadeScale;
		if (finalScale <= 0.05F) {
			return;
		}
		if (Math.abs(finalScale - 1.0F) < 0.001F) {
			graphics.item(stack, x, y);
			if (showCount && stack.getCount() > 1) {
				graphics.itemDecorations(font, stack, x, y);
			}
			return;
		}
		float offset = (size - ICON_SIZE * finalScale) * 0.5F;
		var pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(x + offset, y + offset);
		pose.scale(finalScale, finalScale);
		graphics.item(stack, 0, 0);
		if (showCount && stack.getCount() > 1) {
			graphics.itemDecorations(font, stack, 0, 0);
		}
		pose.popMatrix();
	}

	private void renderHarvestBadge(
		GuiGraphicsExtractor graphics,
		Font font,
		ItemStack toolIcon,
		boolean canHarvest,
		int x,
		int y
	) {
		var pose = graphics.pose();
		if (!toolIcon.isEmpty() && visibilityAlpha >= 0.35F) {
			renderScaledItem(graphics, font, toolIcon, x, y, 12, false);
		}
		String mark = canHarvest ? "✔" : "✘";
		int markColor = canHarvest ? 0xFF55E070 : 0xFFFF5555;
		pose.pushMatrix();
		if (toolIcon.isEmpty()) {
			pose.translate(x + 4, y + 2);
		} else {
			pose.translate(x + 6.5F, y + 5.5F);
			pose.scale(0.75F, 0.75F);
		}
		graphics.text(font, mark, 0, 0, applyAlpha(markColor, visibilityAlpha), true);
		pose.popMatrix();
	}

	private void renderBreakingLine(
		GuiGraphicsExtractor graphics,
		Minecraft mc,
		HudClientController.HudSnapshot snapshot,
		int cardWidth,
		int cardHeight,
		float deltaTicks,
		float cardAlpha
	) {
		if (!HudClientConfig.isShowBreakingProgress() || mc.gameMode == null || mc.level == null || mc.player == null) {
			breakingLineAlpha = 0F;
			savedBreakingProgress = 0F;
			return;
		}
		boolean destroying = mc.gameMode.isDestroying()
			&& snapshot.targetPos() != null
			&& snapshot.targetPos().equals(mc.gameMode.destroyBlockPos);

		if (destroying) {
			savedBreakingCanHarvest = snapshot.canHarvest();
			var state = mc.level.getBlockState(mc.gameMode.destroyBlockPos);
			float perTick = state.getDestroyProgress(mc.player, mc.level, mc.gameMode.destroyBlockPos);
			if (mc.gameMode.destroyProgress + perTick >= 1.0F) {
				savedBreakingProgress = 1.0F;
				breakingLineAlpha = 1.0F;
			} else {
				float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
				savedBreakingProgress = Math.clamp(mc.gameMode.destroyProgress + partial * perTick, 0F, 1F);
				breakingLineAlpha = Math.min(breakingLineAlpha + 0.12F * deltaTicks, 0.75F);
			}
		} else {
			if (breakingLineAlpha <= 0F) {
				savedBreakingProgress = 0F;
				return;
			}
			breakingLineAlpha = Math.max(0F, breakingLineAlpha - 0.10F * deltaTicks);
		}

		float effectiveAlpha = breakingLineAlpha * cardAlpha;
		if (effectiveAlpha < 0.02F || savedBreakingProgress <= 0F) {
			return;
		}
		int innerW = Math.max(0, cardWidth - 2);
		int fillW = Math.round(savedBreakingProgress * innerW);
		if (fillW <= 0) {
			return;
		}
		int baseColor = savedBreakingCanHarvest ? 0xFF55E070 : 0xFFE85656;
		int lineY = Math.max(1, cardHeight - 2);
		graphics.fill(1, lineY, 1 + fillW, lineY + 1, applyAlpha(baseColor, effectiveAlpha));
	}

	private float smoothBarProgress(float target, float deltaTicks, boolean allowDecrease) {
		int idx = progressBarIndex++;
		float clamped = Math.clamp(target, 0F, 1F);
		if (!HudClientConfig.isAnimationEnabled()) {
			smoothedProgress.put(idx, new SmoothProgress(clamped));
			return clamped;
		}
		SmoothProgress tracker = smoothedProgress.get(idx);
		if (tracker == null) {
			tracker = new SmoothProgress(clamped);
			smoothedProgress.put(idx, tracker);
			return clamped;
		}
		return tracker.update(clamped, deltaTicks, allowDecrease);
	}

	private record Size(int width, int height) {
	}

	private Size measure(Font font, HudElement element) {
		return switch (element) {
			case HudElement.Text(Component text, int color) ->
				new Size(font.width(text), font.lineHeight);
			case HudElement.Item(ItemStack stack, boolean showCount, int size) ->
				new Size(size, size);
			case HudElement.Fluid(FluidStack fluid, int size) ->
				new Size(size, size);
			case HudElement.ItemGrid(var items, int maxColumns, int maxRows, int extraCount) -> {
				if (items.isEmpty()) {
					yield new Size(0, 0);
				}
				int cols = Math.min(Math.max(1, maxColumns), items.size());
				int rows = Math.min(Math.max(1, maxRows), (items.size() + cols - 1) / cols);
				int width = cols * SLOT_SIZE;
				int height = rows * SLOT_SIZE;
				if (extraCount > 0) {
					Component extra = Component.translatable("jiv.hud.items.more", extraCount);
					width = Math.max(width, font.width(extra));
					height += LINE_SPACING + font.lineHeight;
				}
				yield new Size(width, height);
			}
			case HudElement.ProgressBar(float progress, Component label, int fillColor, int bgColor, HudElement.BarKind kind) -> {
				int w = BAR_MIN_WIDTH;
				int h = BAR_HEIGHT_COMPACT;
				if (label != null) {
					w = Math.max(w, font.width(label) + 10);
					h = BAR_HEIGHT_WITH_TEXT;
				}
				yield new Size(w, h);
			}
			case HudElement.FluidBar(FluidStack fluid, long amount, long capacity, Component label) -> {
				int w = BAR_MIN_WIDTH;
				if (label != null) {
					w = Math.max(w, font.width(label) + 10);
				}
				yield new Size(w, BAR_HEIGHT_WITH_TEXT);
			}
			case HudElement.ProgressArrow(float progress, Component label) -> {
				int w = ARROW_WIDTH;
				if (label != null) {
					w += 3 + font.width(label);
				}
				yield new Size(w, ARROW_HEIGHT);
			}
			case HudElement.Row(var children, int spacing) -> {
				int totalW = 0;
				int maxH = 0;
				for (int i = 0; i < children.size(); i++) {
					Size s = measure(font, children.get(i));
					if (i > 0) {
						totalW += spacing;
					}
					totalW += s.width();
					maxH = Math.max(maxH, s.height());
				}
				yield new Size(totalW, maxH);
			}
			case HudElement.Column(var children, int spacing) -> {
				int maxW = 0;
				int totalH = 0;
				for (int i = 0; i < children.size(); i++) {
					Size s = measure(font, children.get(i));
					if (i > 0) {
						totalH += spacing;
					}
					maxW = Math.max(maxW, s.width());
					totalH += s.height();
				}
				yield new Size(maxW, totalH);
			}
			case HudElement.Spacer(int width, int height) ->
				new Size(width, height);
			case HudElement.Divider(int color) ->
				new Size(BAR_MIN_WIDTH, 3);
			case HudElement.Health(float health, float maxHealth, float absorption) -> {
				int totalPoints = (int) Math.ceil(maxHealth) + (int) Math.ceil(absorption);
				if (totalPoints > MAX_HEALTH_FOR_ICONS) {
					String text = formatHealthText(health + absorption, maxHealth);
					yield new Size(10 + font.width(text), 9);
				}
				int hearts = Math.max(1, (totalPoints + 1) / 2);
				int cols = Math.min(ICONS_PER_ROW, hearts);
				int rows = (hearts + ICONS_PER_ROW - 1) / ICONS_PER_ROW;
				yield new Size(cols * 8 + 1, 9 + (rows - 1) * 5);
			}
			case HudElement.Armor(int armor) -> {
				if (armor > MAX_ARMOR_FOR_ICONS) {
					yield new Size(10 + font.width(Integer.toString(armor)), 9);
				}
				int icons = Math.max(1, (armor + 1) / 2);
				int cols = Math.min(ICONS_PER_ROW, icons);
				int rows = (icons + ICONS_PER_ROW - 1) / ICONS_PER_ROW;
				yield new Size(cols * 8 + 1, 9 + (rows - 1) * 5);
			}
		};
	}

	private void renderElement(GuiGraphicsExtractor graphics, Font font, HudElement element, int x, int y, int availableWidth, float delta, float showHideAlpha) {
		switch (element) {
			case HudElement.Text(Component text, int color) -> {
				int baseColor = color == 0 ? 0xFFE0E0E0 : color;
				graphics.text(font, text, x, y, applyAlpha(baseColor, visibilityAlpha), true);
			}
			case HudElement.Item(ItemStack stack, boolean showCount, int size) -> {
				if (!stack.isEmpty() && showHideAlpha >= 0.35F) {
					renderScaledItem(graphics, font, stack, x, y, size, showCount, showHideAlpha);
				}
			}
			case HudElement.Fluid(FluidStack fluid, int size) -> {
				if (!fluid.isEmpty() && size > 0) {
					renderFluidFill(graphics, fluid, x, y, size, size, visibilityAlpha);
				}
			}
			case HudElement.ItemGrid(var items, int maxColumns, int maxRows, int extraCount) -> {
				int cols = Math.min(Math.max(1, maxColumns), Math.max(1, items.size()));
				int maxCells = cols * Math.max(1, maxRows);
				int count = Math.min(items.size(), maxCells);
				if (showHideAlpha >= 0.35F) {
					for (int i = 0; i < count; i++) {
						int col = i % cols;
						int row = i / cols;
						int sx = x + col * SLOT_SIZE;
						int sy = y + row * SLOT_SIZE;
						ItemStack stack = items.get(i);
						renderScaledItem(graphics, font, stack, sx + 1, sy + 1, ICON_SIZE, true, showHideAlpha);
					}
				}
				if (extraCount > 0) {
					int rows = (count + cols - 1) / cols;
					Component extra = Component.translatable("jiv.hud.items.more", extraCount)
						.withStyle(ChatFormatting.GRAY);
					graphics.text(font, extra, x, y + rows * SLOT_SIZE + LINE_SPACING, 0xFFAAAAAA, true);
				}
			}
			case HudElement.ProgressBar(float progress, Component label, int fillColor, int bgColor, HudElement.BarKind kind) -> {
				Size size = measure(font, element);
				int barW = Math.max(size.width(), availableWidth);
				int barH = size.height();
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SPRITE_BAR_BOX, x, y, barW, barH, ARGB.white(visibilityAlpha));
				int innerW = Math.max(0, barW - 2);
				int innerH = Math.max(0, barH - 2);
				boolean allowDecrease = kind == HudElement.BarKind.ENERGY || kind == HudElement.BarKind.HEALTH;
				float displayProgress = smoothBarProgress(progress, delta, allowDecrease);
				int fillW = Math.round(displayProgress * innerW);
				if (fillW > 0 && innerH > 0) {
					Identifier sprite = switch (kind) {
						case ENERGY -> SPRITE_ENERGY_BAR;
						case PROGRESS -> SPRITE_PROGRESS_BAR;
						case GENERIC, HEALTH -> SPRITE_BAR_FILL;
					};
					int tint = switch (kind) {
						case ENERGY, PROGRESS -> fillColor == 0 ? 0xFFFFFFFF : fillColor;
						case GENERIC -> fillColor == 0 ? 0xFF4CA6FF : fillColor;
						case HEALTH -> fillColor == 0 ? 0xFFD94A4A : fillColor;
					};
					graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x + 1, y + 1, fillW, innerH, applyAlpha(tint, visibilityAlpha));
				}
				if (label != null) {
					int textY = y + (barH - font.lineHeight) / 2 + 1;
					graphics.text(font, label, x + 4, textY, ARGB.white(visibilityAlpha), true);
				}
			}
			case HudElement.FluidBar(FluidStack fluid, long amount, long capacity, Component label) -> {
				Size size = measure(font, element);
				int barW = Math.max(size.width(), availableWidth);
				int barH = size.height();
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SPRITE_BAR_BOX, x, y, barW, barH, ARGB.white(visibilityAlpha));
				int innerW = Math.max(0, barW - 2);
				int innerH = Math.max(0, barH - 2);
				float ratio = capacity > 0 ? Math.clamp((float) ((double) amount / capacity), 0F, 1F) : 0F;
				float displayRatio = smoothBarProgress(ratio, delta, true);
				int fillW = Math.round(displayRatio * innerW);
				if (fillW > 0 && innerH > 0 && !fluid.isEmpty()) {
					renderFluidFill(graphics, fluid, x + 1, y + 1, fillW, innerH, visibilityAlpha);
				}
				if (label != null) {
					int textY = y + (barH - font.lineHeight) / 2 + 1;
					graphics.text(font, label, x + 4, textY, ARGB.white(visibilityAlpha), true);
				}
			}
			case HudElement.ProgressArrow(float progress, Component label) -> {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SPRITE_ARROW_EMPTY, x, y, ARROW_WIDTH, ARROW_HEIGHT);
				int filledW = Math.round(Math.clamp(progress, 0F, 1F) * ARROW_WIDTH);
				if (filledW > 0) {
					graphics.blitSprite(
						RenderPipelines.GUI_TEXTURED,
						SPRITE_ARROW_FILLED,
						ARROW_WIDTH,
						ARROW_HEIGHT,
						0,
						0,
						x,
						y,
						filledW,
						ARROW_HEIGHT
					);
				}
				if (label != null) {
					int textY = y + (ARROW_HEIGHT - font.lineHeight) / 2;
					graphics.text(font, label, x + ARROW_WIDTH + 3, textY, 0xFFE0E0E0, true);
				}
			}
			case HudElement.Row(var children, int spacing) -> {
				Size rowSize = measure(font, element);
				int cx = x;
				for (HudElement child : children) {
					Size childSize = measure(font, child);
					int cy = y + (rowSize.height() - childSize.height()) / 2;
					if (child instanceof HudElement.Text && rowSize.height() > childSize.height()) {
						cy += 1;
					}
					renderElement(graphics, font, child, cx, cy, childSize.width(), delta, showHideAlpha);
					cx += childSize.width() + spacing;
				}
			}
			case HudElement.Column(var children, int spacing) -> {
				int cy = y;
				for (HudElement child : children) {
					Size childSize = measure(font, child);
					renderElement(graphics, font, child, x, cy, availableWidth, delta, showHideAlpha);
					cy += childSize.height() + spacing;
				}
			}
			case HudElement.Spacer(int width, int height) -> {
				// Nothing to draw.
			}
			case HudElement.Divider(int color) -> {
				int lineColor = color == 0 ? 0x55FFFFFF : color;
				graphics.fill(x, y + 1, x + availableWidth, y + 2, lineColor);
			}
			case HudElement.Health(float health, float maxHealth, float absorption) ->
				renderHealth(graphics, font, x, y, health, maxHealth, absorption);
			case HudElement.Armor(int armor) ->
				renderArmor(graphics, font, x, y, armor);
		}
	}

	private static void renderFluidFill(GuiGraphicsExtractor graphics, FluidStack fluid, int x, int y, int width, int height, float alpha) {
		var fluidHelper = Services.PLATFORM.getFluidHelper();
		@SuppressWarnings("unchecked")
		Optional<TextureAtlasSprite> spriteOpt = ((eakerzt.jiv.common.platform.IPlatformFluidHelperInternal<FluidStack>) fluidHelper)
			.getStillFluidSprite(fluid);
		@SuppressWarnings("unchecked")
		int tint = ((eakerzt.jiv.common.platform.IPlatformFluidHelperInternal<FluidStack>) fluidHelper)
			.getColorTint(fluid);
		int color = applyAlpha(ARGB.opaque(tint), alpha);
		if (spriteOpt.isPresent()) {
			TextureAtlasSprite sprite = spriteOpt.get();
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height, color);
		} else {
			graphics.fill(x, y, x + width, y + height, color);
		}
	}

	private static int applyAlpha(int argb, float alphaScale) {
		int a = Math.round(ARGB.alpha(argb) * alphaScale);
		return ARGB.color(a, argb);
	}

	private static String formatHealthText(float current, float max) {
		return Math.round(current) + " / " + Math.round(max);
	}

	private static void renderHealth(GuiGraphicsExtractor graphics, Font font, int x, int y, float health, float maxHealth, float absorption) {
		int maxPoints = (int) Math.ceil(maxHealth);
		int absorbPoints = (int) Math.ceil(absorption);
		int totalPoints = maxPoints + absorbPoints;
		if (totalPoints > MAX_HEALTH_FOR_ICONS) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, VANILLA_HEART_CONTAINER, x, y, 9, 9);
			Identifier heartSprite = absorption > 0 ? VANILLA_HEART_ABSORBING_FULL : VANILLA_HEART_FULL;
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, heartSprite, x, y, 9, 9);
			graphics.text(font, formatHealthText(health + absorption, maxHealth), x + 11, y + 1, 0xFFFFFFFF, true);
			return;
		}
		int maxHearts = (maxPoints + 1) / 2;
		int absorbHearts = (absorbPoints + 1) / 2;
		int totalHearts = maxHearts + absorbHearts;
		int currentHalfHearts = (int) Math.ceil(health);
		int absorbHalfHearts = (int) Math.ceil(absorption);

		for (int i = 0; i < totalHearts; i++) {
			int col = i % ICONS_PER_ROW;
			int row = i / ICONS_PER_ROW;
			int hx = x + col * 8;
			int hy = y + row * 5;
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, VANILLA_HEART_CONTAINER, hx, hy, 9, 9);
			if (i < maxHearts) {
				int heartThreshold = (i + 1) * 2;
				if (currentHalfHearts >= heartThreshold) {
					graphics.blitSprite(RenderPipelines.GUI_TEXTURED, VANILLA_HEART_FULL, hx, hy, 9, 9);
				} else if (currentHalfHearts == heartThreshold - 1) {
					graphics.blitSprite(RenderPipelines.GUI_TEXTURED, VANILLA_HEART_HALF, hx, hy, 9, 9);
				}
			} else {
				int absorbIdx = i - maxHearts;
				int absorbThreshold = (absorbIdx + 1) * 2;
				if (absorbHalfHearts >= absorbThreshold) {
					graphics.blitSprite(RenderPipelines.GUI_TEXTURED, VANILLA_HEART_ABSORBING_FULL, hx, hy, 9, 9);
				} else if (absorbHalfHearts == absorbThreshold - 1) {
					graphics.blitSprite(RenderPipelines.GUI_TEXTURED, VANILLA_HEART_ABSORBING_HALF, hx, hy, 9, 9);
				}
			}
		}
	}

	private static void renderArmor(GuiGraphicsExtractor graphics, Font font, int x, int y, int armor) {
		if (armor > MAX_ARMOR_FOR_ICONS) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, VANILLA_ARMOR_FULL, x, y, 9, 9);
			graphics.text(font, Integer.toString(armor), x + 11, y + 1, 0xFFFFFFFF, true);
			return;
		}
		int totalIcons = (armor + 1) / 2;
		for (int i = 0; i < totalIcons; i++) {
			int col = i % ICONS_PER_ROW;
			int row = i / ICONS_PER_ROW;
			int ax = x + col * 8;
			int ay = y + row * 5;
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, VANILLA_ARMOR_EMPTY, ax, ay, 9, 9);
			int threshold = (i + 1) * 2;
			if (armor >= threshold) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, VANILLA_ARMOR_FULL, ax, ay, 9, 9);
			} else if (armor == threshold - 1) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, VANILLA_ARMOR_HALF, ax, ay, 9, 9);
			}
		}
	}
}
