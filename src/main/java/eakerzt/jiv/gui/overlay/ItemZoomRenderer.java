package eakerzt.jiv.gui.overlay;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Render the GUI model into a preview-sized target, bypassing the 16-unit GUI item atlas. */
public final class ItemZoomRenderer extends PictureInPictureRenderer<ItemZoomRenderer.State> {
	public record State(
		ItemStackRenderState model, ItemZoomLayout layout, @Nullable ScreenRectangle scissorArea
	) implements PictureInPictureRenderState {
		@Override
		public int x0() {
			return layout.x();
		}

		@Override
		public int y0() {
			return layout.y();
		}

		@Override
		public int x1() {
			return layout.centerX() + layout.radius();
		}

		@Override
		public int y1() {
			return layout.centerY() + layout.radius();
		}

		@Override
		public float scale() {
			return layout.size();
		}

		@Override
		public @Nullable ScreenRectangle bounds() {
			return PictureInPictureRenderState.getBounds(x0(), y0(), x1(), y1(), scissorArea);
		}
	}

	public ItemZoomRenderer(MultiBufferSource.BufferSource buffers) {
		super(buffers);
	}

	static void submit(GuiGraphicsExtractor graphics, ItemZoomLayout layout, ItemStack stack) {
		Minecraft minecraft = Minecraft.getInstance();
		var model = new ItemStackRenderState();
		minecraft.getItemModelResolver().updateForTopItem(model, stack, ItemDisplayContext.GUI, minecraft.level, null, 0);
		if (!model.isEmpty()) {
			graphics.submitPictureInPictureRenderState(new State(model, layout, graphics.peekScissorStack()));
		}
	}

	@Override
	public Class<State> getRenderStateClass() {
		return State.class;
	}

	@Override
	protected float getTranslateY(int height, int guiScale) {
		return height / 2f;
	}

	@Override
	protected void renderToTexture(State state, PoseStack pose) {
		// The parent already applied the preview size and GUI scale. Match the GUI item axes.
		pose.scale(1, -1, -1);
		var model = state.model();
		if (model.isOversizedInGui()) {
			var bounds = model.getModelBoundingBox();
			double span = Math.max(bounds.getXsize(), bounds.getYsize());
			if (span > 1) {
				float fit = (float) (1 / span);
				pose.scale(fit, fit, fit);
				var center = bounds.getCenter();
				pose.translate(-center.x, -center.y, 0);
			}
		}
		var renderer = Minecraft.getInstance().gameRenderer;
		renderer.getLighting().setupFor(model.usesBlockLight() ? Lighting.Entry.ITEMS_3D : Lighting.Entry.ITEMS_FLAT);
		var dispatcher = renderer.getFeatureRenderDispatcher();
		model.submit(pose, dispatcher.getSubmitNodeStorage(), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
		dispatcher.renderAllFeatures();
	}

	@Override
	protected String getTextureLabel() {
		return "jiv_item_zoom";
	}
}
