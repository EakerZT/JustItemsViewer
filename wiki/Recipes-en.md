[English](Recipes-en.md) | [简体中文](Recipes.md)

# Recipes

## Choose an integration approach

Use Minecraft's recipe system and client display data for standard crafting, smelting, smoking, stonecutting, and similar recipes. JIV already provides those categories; do not duplicate their registration.

For custom machines or independent display data, define an `IRecipeType<T>` and `IRecipeCategory<T>`. For unusual recipes that still belong to crafting, smithing, or brewing, consider a [vanilla category extension](Advanced-en.md).

## Recipe type and data

```java
public record DemoRecipe(Identifier id, ItemStack input, ItemStack output) {
    public static final IRecipeType<DemoRecipe> TYPE =
        IRecipeType.create("examplemod", "demo_processing", DemoRecipe.class);
}
```

`IRecipeType<T>` identifies a JIV category; it differs from Minecraft's `RecipeType<T>`. Give it a unique UID and keep `T` consistent across the category and registered data. Share one constant across recipe, category, station, and transfer registration.

`IRecipeType.create(vanillaRecipeType)` creates an `IRecipeHolderType<R>` for an existing Minecraft type. Its data is `RecipeHolder<R>`. Creating the type alone does not register a category or collect recipes.

Minecraft's current client displays use `SlotDisplay` and a resolution context. Determine whether your data comes from those displays or your own server synchronization; do not assume every server recipe object is available on the client. Fixed demonstration data only illustrates registration.

## Categories and slots

`AbstractRecipeCategory<T>` sets the type, title, icon, width, and height in its constructor. Implement `setRecipe` to declare the layout:

```java
@Override
public void setRecipe(IRecipeLayoutBuilder builder, DemoRecipe recipe,
                      IFocusGroup focuses) {
    builder.addInputSlot(8, 10).setStandardSlotBackground().add(recipe.input());
    builder.addOutputSlot(76, 10).setStandardSlotBackground().add(recipe.output());
}
```

Coordinates are relative to the recipe layout. Include ingredient backgrounds and extra controls in its dimensions. `setRecipe` also builds lookup data: drawing an item only in `draw` does not make it searchable.

| `RecipeIngredientRole` | Meaning |
| --- | --- |
| `INPUT` | Consumed input; used in usage lookups |
| `OUTPUT` | Result; used in recipe lookups |
| `CRAFTING_STATION` | Required but not consumed |
| `RENDER_ONLY` | Displayed but excluded from recipe lookup indexing |

Slots accept `ItemStack`, `ItemLike`, `Ingredient`, `SlotDisplay`, or a custom `(ingredientType, ingredient)` through `.add(...)`. `.addItemStacks(list)` provides rotating alternatives. Two simultaneously consumed items require two input slots, rather than two alternatives in one slot.

Prefer `.add(display)` for a `SlotDisplay`: JIV resolves it with the slot context and preserves interpreter semantics. For manual resolution, use `builder.getContextMap()`.

## Declarative recipe API (recommended: `buildRecipe` + `buildRecipeUI`)

For new custom categories, separate **pure recipe data declaration** from **declarative `et-uilib` rendering**:

- **`buildRecipe(IRecipeDataBuilder builder, T recipe, IFocusGroup focuses)`**: Declares named slots, ingredients, and slot metadata without pixel coordinates, backgrounds, or fluid sizing. Invoked both during indexing and when building a recipe layout.
- **`buildRecipeUI(IRecipeUIContext ctx, T recipe, IFocusGroup focuses)`**: Lazily invoked only when a recipe is actually displayed on screen. Obtains public slot and decoration widgets directly from `ctx` and composes them with `et-uilib` layouts (`UI.row`, `UI.column`, `UI.grid`, `UI.stack`).

> The legacy `setRecipe(IRecipeLayoutBuilder, T, IFocusGroup)` remains a `default` no-op method and is still invoked during indexing and layout creation for full backward compatibility. New categories only need to override `buildRecipe` and `buildRecipeUI`.

### 1. Declaring recipe data (`IRecipeDataBuilder`)

| Method | Role | R/U lookup index | `+` recipe transfer |
| --- | --- | --- | --- |
| `addInput(name, ...)` | `INPUT` | Uses (`U`) | Transferred |
| `addOutput(name, ...)` | `OUTPUT` | Recipes (`R`) | Not transferred |
| `addCatalyst(name, ...)` | `CRAFTING_STATION` | Uses (`U`, station/catalyst) | Not transferred |
| `addDecoration(name, ...)` | `RENDER_ONLY` | Not indexed | Not transferred |

Each method accepts `ItemStack`, `ItemLike`, `Ingredient`, `List<ItemStack>`, or `(Fluid, amount)` directly, as well as a `Consumer<IRecipeDataSlotBuilder>` for multiple candidates, custom `IIngredientType`, `.chance(double)`, `.nonConsumed()`, and `.tooltip(...)`.

When a category (such as a 3D multiblock structure preview) needs ingredients indexed for global R/U lookups **without creating a `RecipeSlot` or hover hitbox** in the main recipe area, use:
- `indexInput(...)` / `indexOutput(...)` / `indexCatalyst(...)` (no slot name required; supports direct overloads and `Consumer<IIngredientAcceptor<?>>`).

### 2. Building the declarative UI (`IRecipeUIContext`)

`IRecipeUIContext` exposes all public recipe widgets so plugins never depend on internal JIV packages:

- **General & item slots**: `ctx.slot(name)` / `ctx.itemSlot(name)` (returns `RecipeSlotWidget`, extending `AbstractSlotWidget`), `ctx.outputSlot(name)` (26×26 output frame, returns `UIElement`).
- **Custom subclassing**: `RecipeSlotWidget`, `RecipeFluidSlotWidget`, and `RecipeFluidTankWidget` all live in `eakerzt.jiv.api.gui.widgets` and are open for subclassing; custom `RecipeSlotWidget` subclasses placed inside `buildRecipeUI` automatically receive card-relative coordinate sync, hover highlights, R/U lookups, and interactive tooltips.
- **Fluid slots vs. fluid tanks** (both extend `AbstractSlotWidget` and keep renderer/hitbox bounds synchronized when resized via `.size(w, h)`):

| Widget | Rendering behavior | Tooltip | Default amount badge (`showFluidAmount`) |
| --- | --- | --- | --- |
| `ctx.fluidSlot(name)` | **Capacity-free, always fills the entire inner area** so small fluid amounts stay clearly visible | Amount only (no capacity denominator) | `true` (disable with `.showFluidAmount(false)`) |
| `ctx.fluidTank(name)` / `ctx.fluidTank(name, capacity)` | **Capacity-aware, scales fluid height by `amount / capacity`** from the bottom up | `amount / capacity` by default (toggle via `.showCapacity(boolean)`) | `false` (enable with `.showFluidAmount(true)`) |

- **Optional & drawable overloads**: Every slot factory has an optional `findSlot` / `findItemSlot` / `findOutputSlot` / `findFluidSlot` / `findFluidTank` variant returning `Optional`, plus overloads accepting `IRecipeSlotDrawable`. Lookup by an unknown name throws `IllegalArgumentException`.
- **Common decorations**: `ctx.arrow()`, `ctx.animatedArrow(ticksPerCycle)`, `ctx.animatedFlame(ticksPerCycle)`, `ctx.shapelessIcon()`, `ctx.plusIcon()`, `ctx.drawable(IDrawable)`, `ctx.scrollableText(lines, w, h)`, and `ctx.scrollableSlotGrid(slots/role, cols, visibleRows)`.
- **Side button layout (transfer / bookmark / plugin buttons)**: `ctx.moveRecipeButtons(x, y)`, `ctx.recipeButtonDirection(RecipeButtonDirection)`, or `ctx.recipeButtons(x, y, direction)` to customize the side button anchor and growth direction directly from `buildRecipeUI` without keeping `setRecipe`.
- **Recipe-screen extensions**: `ctx.addScreenExtension(IRecipeScreenExtension)` registers custom titles, left/right side panels, exclusion areas, and pointer capture directly inside `buildRecipeUI` without needing `createRecipeExtras`.

### Complete example

```java
@Override
public void buildRecipe(IRecipeDataBuilder builder, DemoMachineRecipe recipe, IFocusGroup focuses) {
    builder
        .addInput("item_in", recipe.input())
        .addInput("fluid_in", recipe.fluid(), recipe.fluidAmount())
        .addCatalyst("mold", recipe.mold())
        .addOutput("out", recipe.output())
        .addOutput("bonus", s -> s.add(recipe.bonus()).chance(0.25));
}

@Override
public UIElement buildRecipeUI(IRecipeUIContext ctx, DemoMachineRecipe recipe, IFocusGroup focuses) {
    return UI.row(r -> r.gap(6).alignCross(Align.CENTER),
        // Capacity-free full-fill fluid slot; for a fill-level tank use:
        // ctx.fluidTank("fluid_in", 4000).showFluidAmount(true).size(18, 54)
        ctx.fluidSlot("fluid_in"),
        ctx.itemSlot("item_in"),
        ctx.itemSlot("mold"),
        ctx.animatedArrow(200),
        UI.column(c -> c.gap(2),
            ctx.outputSlot("out"),
            ctx.itemSlot("bonus")
        )
    );
}
```

Source: [IRecipeDataBuilder](https://github.com/EakerZT/JustItemsViewer/blob/main/src/main/java/eakerzt/jiv/api/gui/builder/IRecipeDataBuilder.java), [IRecipeUIContext](https://github.com/EakerZT/JustItemsViewer/blob/main/src/main/java/eakerzt/jiv/api/gui/builder/IRecipeUIContext.java), [RecipeSlotWidget](https://github.com/EakerZT/JustItemsViewer/blob/main/src/main/java/eakerzt/jiv/api/gui/widgets/RecipeSlotWidget.java), [RecipeFluidSlotWidget](https://github.com/EakerZT/JustItemsViewer/blob/main/src/main/java/eakerzt/jiv/api/gui/widgets/RecipeFluidSlotWidget.java), [RecipeFluidTankWidget](https://github.com/EakerZT/JustItemsViewer/blob/main/src/main/java/eakerzt/jiv/api/gui/widgets/RecipeFluidTankWidget.java).

## Register categories, recipes, and stations

These calls belong to different callbacks and use different registration types:

```java
// registerCategories
registration.addRecipeCategories(
    new DemoCategory(registration.getJivHelpers().getGuiHelper()));

// registerRecipes; recipes is List<DemoRecipe>
registration.addRecipes(DemoRecipe.TYPE, recipes);

// registerRecipeCatalysts
registration.addCraftingStation(DemoRecipe.TYPE, Items.FURNACE);
```

The crafting-station method takes the **recipe type first**. Replace the furnace with your machine's block item. Station registration provides an entry point; it does not change machine logic or register transfer support.

## IDs, bookmarks, and codecs

Provide a stable ID for custom recipe data:

```java
@Override
public Identifier getIdentifier(DemoRecipe recipe) {
    return recipe.id();
}
```

The ID supports recipe information and bookmark restoration. Do not generate a random ID on each load. `RecipeHolder` uses its own ID by default; other data defaults to `null`. The default codec can find recipes by ID, but large or complex categories can provide a dedicated codec to avoid slow lookup.

## Linked alternatives

For alternatives such as `[oak planks, spruce planks]` producing `[oak stairs, spruce stairs]`, link the slots:

```java
builder.createFocusLink(inputSlot, outputSlot);
```

Linked slots must contain the same number of alternatives in corresponding order. `onDisplayedIngredientsUpdate` can calculate complex display overrides, but those overrides do not become lookup entries. Declare searchable inputs and outputs in `setRecipe`; use `addInvisibleIngredients(role)` for indexed values that should not be drawn.

## Extras and tooltips

`createRecipeExtras` creates per-layout text, scrolling regions, and controls. `draw` handles additional rendering using `GuiGraphicsExtractor`. A category is shared across recipes; keep recipe-specific mutable UI state in per-layout objects.

Use `addRichTooltipCallback` for slot tooltips and category `getTooltip` for other regions. To add a simple description in `registerRecipes`:

```java
registration.addIngredientInfo(Items.STONE,
    Component.translatable("examplemod.jiv.info.stone"));
```

Source: [IRecipeCategory](https://github.com/EakerZT/JustItemsViewer/blob/main/src/main/java/eakerzt/jiv/api/recipe/category/IRecipeCategory.java), [IRecipeLayoutBuilder](https://github.com/EakerZT/JustItemsViewer/blob/main/src/main/java/eakerzt/jiv/api/gui/builder/IRecipeLayoutBuilder.java), [IRecipeRegistration](https://github.com/EakerZT/JustItemsViewer/blob/main/src/main/java/eakerzt/jiv/api/registration/IRecipeRegistration.java).

## Per-page limits and screen extensions

Override `getMaxRecipesPerPage()` to cap visible recipes, for example `return 1` for a 3D preview. Values below one become one; the default is unlimited. Register `IRecipeScreenExtension` with `IRecipeExtrasBuilder.addScreenExtension()` inside `createRecipeExtras`. See [Recipe-screen extensions](Recipe-Screen-Extensions-en.md) for title, coordinate, input capture and native panel contracts. Changing category dimensions invalidates cached layouts at the next layout update.

## In-slot fluid amount labels

`IRecipeSlotBuilder.setShowFluidAmount(boolean)` enables or disables a fluid amount label at the slot's bottom-right. It is off by default, independent of fluid fill settings and tooltip capacity. No custom renderer or amount overlay is required.

```java
builder.addInputSlot(20, 40)
    .add(Fluids.WATER, 10000)
    .setFluidRenderer(16000, true, 16, 32)
    .setShowFluidAmount(true);
```

This displays `10K`, fills the tank at 10,000 / 16,000, and retains amount/capacity tooltips. The option also works with the default 16-by-16 fluid renderer. Pass `false` to disable it again; configuration order does not matter.

- Reads the currently displayed fluid, following candidate cycling and display overrides.
- Uses NeoForge mB without a unit suffix. Values below 10,000 remain exact; larger values use truncated integer `K/M/G/T/P/E` abbreviations. Tooltips retain precise amounts.
- White shadowed text aligns bottom-right and scales down to fit the slot dimensions.
- Empty slots, non-fluids and non-positive amounts draw no label. Item stack counts are unchanged.
- Does not replace a custom overlay. Draw order: ingredient, custom overlay, fluid amount, non-consumed/chance decorations, candidate badge, hover foreground.
- This is a presentation option; ingredient indexing, consumption and server quantities are unchanged.


## Non-consumed and chance markers

JIV provides native slot decorations for item/fluid inputs and outputs, as well as other ingredient types. Both are off by default and enabled through `IRecipeSlotBuilder`. No mod-specific texture, overlay or tooltip callback is needed.

| Method | Behavior |
| --- | --- |
| `setNonConsumed(true)` | Green infinity marker inside the top-left and a “Not consumed” tooltip; `false` disables it |
| `setChance(0.25)` | Stores a probability in [0,1] and enables its label and tooltip; here, 25% |
| `setShowChance(false)` | Hides the chance label and tooltip, retaining the value; `true` shows it again |

```java
builder.addInputSlot(20, 20).add(new ItemStack(Items.STONE))
    .setStandardSlotBackground().setNonConsumed(true);
builder.addOutputSlot(60, 20).add(new ItemStack(Items.COBBLESTONE))
    .setStandardSlotBackground().setChance(0.25);
builder.addInputSlot(20, 50).add(Fluids.WATER, 1000)
    .setStandardSlotBackground().setNonConsumed(true)
    .setChance(0.5).setShowFluidAmount(true);
builder.addOutputSlot(60, 50).add(Fluids.LAVA, 1000)
    .setStandardSlotBackground().setChance(0.1).setShowFluidAmount(true);
```

- Supply a fraction, not a percentage: `0.25` means 25%. Zero and one are valid; out-of-range values, NaN and infinity throw `IllegalArgumentException`. Convert EndlessTech's basis points by dividing by `10000.0`.
- The chance label is right-aligned inside the slot's top-right corner, without requiring space outside the slot. Text scales to fit and shows at most two decimals. Tiny probabilities show `<0.01%`; probabilities very close to but below one show `>99.99%`. The tooltip retains the full decimal percentage of the supplied value.
- Zero displays `0%`. One hides both the compact label and the probability tooltip. Calling `setChance` again always enables display, including after `setShowChance(false)`; a probability of one remains hidden.
- Both decorations can coexist with each other, item/fluid counts, renderers and custom overlays. Existing overlays and rich tooltip callbacks are retained. Empty slots have no marker or metadata tooltip.
- Metadata belongs to the slot and follows its displayed ingredient, including cycling and overrides. It is not configured separately per candidate.
- These are presentation APIs. They do not implement consumption, production, random rolls, server execution or ingredient indexing. Input slots use the generic “Chance” tooltip; the recipe defines its meaning.

EndlessTech can still use `-PjivDev` for source debugging and retains its older Mixin compatibility path.
