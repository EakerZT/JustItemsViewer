package eakerzt.jiv.gui.recipes;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import eakerzt.jiv.common.Internal;
import eakerzt.jiv.api.recipe.category.IRecipeCategory;
import eakerzt.jiv.api.runtime.IJivRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import eakerzt.jiv.common.config.IClientConfig;
import eakerzt.jiv.api.gui.IRecipeLayoutDrawable;
import eakerzt.jiv.api.recipe.IRecipeManager;
import net.minecraft.client.renderer.Rect2i;
import xyz.eaker.etlib.ui.core.Rect;
import xyz.eaker.etlib.ui.core.UIElement;
import xyz.eaker.etlib.ui.core.UIRoot;
import xyz.eaker.etlib.api.ui.ETUI;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RecipesGuiTest {
	@Test
	public void smallScreenUsesMinimumRecipeGuiHeight() {
		// Setup: the screen height is smaller than the recipe GUI's minimum height.
		int screenHeight = IClientConfig.minRecipeGuiHeight / 2;
		int maxHeight = IClientConfig.defaultRecipeGuiHeight;

		// Operation: calculate the initial recipe GUI size.
		RecipeGuiSizing.Size size = RecipeGuiSizing.calculateInitialSize(screenHeight, false, maxHeight);

		// Assertions: the recipe GUI keeps enough height for its internal layout.
		assertEquals(IClientConfig.minRecipeGuiHeight, size.ySize());
		assertEquals(0, size.extraSpace());
	}

	@Test
	public void smallScreenWithCenterSearchUsesMinimumRecipeGuiHeight() {
		// Setup: centered-search mode reserves more vertical space around the recipe GUI.
		int screenHeight = IClientConfig.minRecipeGuiHeight / 2;
		int maxHeight = IClientConfig.defaultRecipeGuiHeight;

		// Operation: calculate the initial recipe GUI size in centered-search mode.
		RecipeGuiSizing.Size size = RecipeGuiSizing.calculateInitialSize(screenHeight, true, maxHeight);

		// Assertions: the same minimum-height guard applies with centered search enabled.
		assertEquals(IClientConfig.minRecipeGuiHeight, size.ySize());
		assertEquals(0, size.extraSpace());
	}

	@Test
	public void tallScreenClampsToMaxRecipeGuiHeight() {
		// Setup: a tall screen has more available height than the configured maximum recipe GUI height.
		int maxHeight = IClientConfig.minRecipeGuiHeight + 20;
		int screenHeight = maxHeight + 200;

		// Operation: calculate the initial recipe GUI size.
		RecipeGuiSizing.Size size = RecipeGuiSizing.calculateInitialSize(screenHeight, false, maxHeight);

		// Assertions: the recipe GUI height is clamped to the configured maximum, with extra height for centering.
		assertEquals(maxHeight, size.ySize());
		assertTrue(size.extraSpace() > 0);
	}
	@Test
	public void dslBodyKeepsNavigationStableWhenRecipesWidenThePanel() {
		RecipeGuiLayouts layouts = createLayouts();
		RecipeLayoutsHost host = new RecipeLayoutsHost(layouts, 186, 160);
		UIElement categoryNavigation = new UIElement().size(186, 13);
		UIElement pageNavigation = new UIElement().size(186, 13);
		UIElement body = RecipesGui.createBody(categoryNavigation, pageNavigation, host, 200);
		var window = ETUI.window(frame -> frame.body(body));
		UIRoot root = new UIRoot(window);
		try {
			root.resize(640, 480);
			root.layoutIfNeeded();
			Rect panel = window.mainPanelRect();
			assertEquals(new Rect(panel.x() + 6, panel.y() + 34, 186, 160), host.globalRect());
			int navigationX = categoryNavigation.globalRect().x();

			body.width(288);
			host.updateDimensions(276, 160, 1);
			root.layoutIfNeeded();
			panel = window.mainPanelRect();
			assertEquals(288, panel.width());
			assertEquals(navigationX, categoryNavigation.globalRect().x());
			assertEquals(navigationX, pageNavigation.globalRect().x());
			assertEquals(new Rect(panel.x() + 6, panel.y() + 34, 276, 160), host.globalRect());

			root.resize(800, 600);
			root.layoutIfNeeded();
			assertEquals(navigationX + 80, categoryNavigation.globalRect().x());
			assertEquals(window.mainPanelRect().y() + 34, host.globalRect().y());
		} finally {
			root.dispose();
		}
	}

	@Test
	public void dslHostPositionsRecipeDrawablesFromItsAssignedBounds() {
		RecipeGuiLayouts layouts = createLayouts();
		List<Rect> positions = new ArrayList<>();
		IRecipeLayoutDrawable<?> drawable = (IRecipeLayoutDrawable<?>) Proxy.newProxyInstance(
			IRecipeLayoutDrawable.class.getClassLoader(), new Class<?>[]{IRecipeLayoutDrawable.class},
			(proxy, method, args) -> {
				if (method.getName().equals("getRectWithBorder")) {
					return new Rect2i(0, 0, 120, 40);
				}
				throw new UnsupportedOperationException(method.getName());
			});
		IRecipeLayoutWithButtons<?> recipe = (IRecipeLayoutWithButtons<?>) Proxy.newProxyInstance(
			IRecipeLayoutWithButtons.class.getClassLoader(), new Class<?>[]{IRecipeLayoutWithButtons.class},
			(proxy, method, args) -> switch (method.getName()) {
				case "getRecipeLayout" -> drawable;
				case "totalWidth" -> 140;
				case "updateBounds" -> {
					positions.add(new Rect((int) args[0], (int) args[1], 120, 40));
					yield null;
				}
				default -> throw new UnsupportedOperationException(method.getName());
			});
		layouts.setRecipeLayoutsWithButtons(List.of(recipe, recipe));
		RecipeLayoutsHost host = new RecipeLayoutsHost(layouts, 186, 160);
		host.updateDimensions(186, 160, 2);
		UIElement body = RecipesGui.createBody(new UIElement().size(186, 13), new UIElement().size(186, 13), host, 200);
		UIRoot root = new UIRoot(ETUI.window(frame -> frame.body(body)));
		try {
			root.resize(640, 480);
			root.layoutIfNeeded();
			Rect bounds = host.globalRect();
			assertEquals(List.of(
				new Rect(bounds.x() + 33, bounds.y() + 26, 120, 40),
				new Rect(bounds.x() + 33, bounds.y() + 92, 120, 40)), positions);

			positions.clear();
			body.height(240);
			root.layoutIfNeeded();
			bounds = host.globalRect();
			assertEquals(200, bounds.height());
			assertEquals(bounds.y() + 40, positions.getFirst().y());
			assertEquals(bounds.y() + 120, positions.getLast().y());
		} finally {
			root.dispose();
		}
	}

	private static RecipeGuiLayouts createLayouts() {
		IRecipeManager manager = (IRecipeManager) Proxy.newProxyInstance(IRecipeManager.class.getClassLoader(),
			new Class<?>[]{IRecipeManager.class}, (proxy, method, args) -> {
				throw new UnsupportedOperationException(method.getName());
			});
		return new RecipeGuiLayouts(new RecipeSlotClickTargetFactory(manager, () -> false));
	}

	/**
	 * Runs only in the opt-in recipeScreenshots client, using the real renderer and framebuffer.
	 * Normal unit tests and production clients do not load or enable this driver.
	 */
	@EventBusSubscriber(modid = "jiv", value = Dist.CLIENT)
	public static final class RecipeScreenshotClient {
		private record Sample(String category, String recipe, Runnable open) {}

		private static final Path output = Path.of(System.getProperty("jiv.recipeScreenshots.output", "build/recipe-screenshots/baseline"));
		private static final List<Sample> samples = new ArrayList<>();
		private static final JsonArray captures = new JsonArray();
		private static final JsonArray emptyCategories = new JsonArray();
		private static boolean initialized;
		private static boolean capturing;
		private static boolean finished;
		private static int ticks;
		private static int settleTicks;
		private static int renderedFrames;
		private static int index;

		@SubscribeEvent
		public static void tick(ClientTickEvent.Post event) {
			if (!Boolean.getBoolean("jiv.recipeScreenshots") || finished) return;
			Minecraft minecraft = Minecraft.getInstance();
			try {
				if (++ticks > 20 * 180) throw new IllegalStateException("Recipe screenshot suite timed out");
				if (!initialized) {
					if (minecraft.level == null || minecraft.player == null || minecraft.getOverlay() != null) return;
					var runtime = Internal.getOptionalJivRuntime();
					if (runtime.isEmpty()) return;
					Files.createDirectories(output);
					minecraft.options.guiScale().set(2);
					minecraft.options.pauseOnLostFocus = false;
					minecraft.options.framerateLimit().set(60);
					minecraft.resizeGui();
					IRecipeManager manager = runtime.get().getRecipeManager();
					List<IRecipeCategory<?>> categories = manager.createRecipeCategoryLookup().get()
						.sorted(Comparator.comparing(category -> category.getRecipeType().getUid().toString())).toList();
					for (IRecipeCategory<?> category : categories) addSample(runtime.get(), category);
					if (samples.isEmpty()) throw new IllegalStateException("No recipe categories were loaded");
					initialized = true;
					openNext();
				} else if (!capturing && settleTicks > 0) {
					settleTicks--;
				}
			} catch (Throwable error) {
				fail(error);
			}
		}

		private static <R> void addSample(IJivRuntime runtime, IRecipeCategory<R> category) {
			List<R> recipes = runtime.getRecipeManager().createRecipeLookup(category.getRecipeType()).get().toList();
			String categoryId = category.getRecipeType().getUid().toString();
			if (recipes.isEmpty()) {
				emptyCategories.add(categoryId);
				return;
			}
			R recipe = recipes.stream().min(Comparator.comparing(value -> recipeId(category, value))).orElseThrow();
			if (categoryId.equals("minecraft:crafting")) {
				recipe = recipes.stream().filter(value -> recipeId(category, value).equals("minecraft:crafting_table")).findFirst().orElse(recipe);
			}
			addSample(runtime, category, recipe, categoryId);
			// Exercise the alternative crafting-grid layout as well as the shaped representative.
			if (categoryId.equals("minecraft:crafting")) {
				recipes.stream().filter(value -> recipeId(category, value).equals("minecraft:blaze_powder")).findFirst()
					.ifPresent(value -> addSample(runtime, category, value, categoryId + "_shapeless"));
			}
		}

		private static <R> void addSample(IJivRuntime runtime, IRecipeCategory<R> category, R recipe, String sampleId) {
			samples.add(new Sample(sampleId, recipeId(category, recipe),
				() -> runtime.getRecipesGui().showRecipes(category, List.of(recipe), List.of())));
		}

		private static <R> String recipeId(IRecipeCategory<R> category, R recipe) {
			Identifier id = category.getIdentifier(recipe);
			return id == null ? recipe.toString() : id.toString();
		}

		private static void openNext() throws java.io.IOException {
			if (index == samples.size()) {
				writeManifest("passed", null);
				finished = true;
				Minecraft.getInstance().stop();
				return;
			}
			settleTicks = 20;
			renderedFrames = 0;
			samples.get(index).open().run();
		}

		@SubscribeEvent
		public static void rendered(RenderFrameEvent.Post event) {
			if (!Boolean.getBoolean("jiv.recipeScreenshots") || !initialized || finished || capturing) return;
			Minecraft minecraft = Minecraft.getInstance();
			if (!(minecraft.screen instanceof RecipesGui screen) || minecraft.getOverlay() != null) return;
			if (++renderedFrames < 30 || settleTicks > 0) return;
			capturing = true;
			Sample sample = samples.get(index);
			String filename = String.format("%02d-%s.png", index + 1, sample.category().replace(':', '-').replace('/', '-'));
			Screenshot.takeScreenshot(minecraft.getMainRenderTarget(), image -> {
				try (image) {
					image.writeToFile(output.resolve(filename));
					JsonObject capture = new JsonObject();
					capture.addProperty("category", sample.category());
					capture.addProperty("recipe", sample.recipe());
					capture.addProperty("file", filename);
					capture.addProperty("width", minecraft.getWindow().getWidth());
					capture.addProperty("height", minecraft.getWindow().getHeight());
					capture.addProperty("guiScale", minecraft.options.guiScale().get());
					capture.addProperty("panel", screen.getArea().toString());
					captures.add(capture);
					System.out.println("JIV_RECIPE_SCREENSHOT " + sample.category() + " " + filename);
					index++;
					minecraft.execute(() -> {
						try {
							capturing = false;
							openNext();
						} catch (Throwable error) {
							fail(error);
						}
					});
				} catch (Throwable error) {
					fail(error);
				}
			});
		}

		private static void writeManifest(String status, Throwable error) throws java.io.IOException {
			Files.createDirectories(output);
			JsonObject manifest = new JsonObject();
			manifest.addProperty("status", status);
			manifest.addProperty("expected", samples.size());
			manifest.addProperty("captured", captures.size());
			manifest.add("screenshots", captures);
			manifest.add("emptyCategories", emptyCategories);
			if (error != null) manifest.addProperty("error", error.toString());
			Files.writeString(output.resolve("manifest.json"), new GsonBuilder().setPrettyPrinting().create().toJson(manifest));
		}

		private static void fail(Throwable error) {
			finished = true;
			error.printStackTrace();
			try {
				writeManifest("failed", error);
			} catch (java.io.IOException writeError) {
				error.addSuppressed(writeError);
			}
			Minecraft.getInstance().stop();
		}
	}

}
