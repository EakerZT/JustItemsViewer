# World Inspection HUD API

**English** | [简体中文](World-HUD.md)

JIV includes a built-in client/server World Inspection HUD (`eakerzt.jiv.api.hud`) for inspecting targeted blocks, fluids, and entities in-world.

- Standard NeoForge 26.1 `Capabilities.Energy`, `Capabilities.Fluid`, and `Capabilities.Item` are supported automatically with zero boilerplate.
- To expose custom machine progress, multiblock status, entity info, or custom harvest tool icons, listen for `RegisterJivHudProvidersEvent` on `NeoForge.EVENT_BUS` (common/server-safe, no client-only imports required).

## Registering Providers & Custom Harvest Tools

```java
import eakerzt.jiv.api.hud.HudBlockContext;
import eakerzt.jiv.api.hud.IBlockHudProvider;
import eakerzt.jiv.api.hud.IHudBuilder;
import eakerzt.jiv.api.hud.RegisterJivHudProvidersEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;

public final class ExampleHudCompat {
    public static void init() {
        NeoForge.EVENT_BUS.addListener(RegisterJivHudProvidersEvent.class, ExampleHudCompat::onRegisterHud);
    }

    private static void onRegisterHud(RegisterJivHudProvidersEvent event) {
        // 1. Custom harvest tool tag -> top-right badge icon (evaluated before vanilla tags)
        event.registerHarvestTool(ExampleBlockTags.MINEABLE_WITH_WRENCH, () -> new ItemStack(ExampleItems.WRENCH.get()));

        // 2. Server-side BlockEntity HUD provider (serialized automatically via StreamCodec)
        event.registerBlockEntityProvider(MyMachineBlockEntity.class, new IBlockHudProvider() {
            @Override
            public Identifier getId() {
                return Identifier.fromNamespaceAndPath("examplemod", "machine");
            }

            @Override
            public void appendHud(HudBlockContext ctx, IHudBuilder hud) {
                MyMachineBlockEntity machine = (MyMachineBlockEntity) ctx.blockEntity();
                if (machine == null) {
                    return;
                }
                if (machine.isWorking()) {
                    hud.text(Component.literal("Running").withStyle(ChatFormatting.GREEN));
                    hud.progressBar(machine.getProgress(), Component.literal(machine.getTimeText()));
                    hud.productLine(machine.getCurrentOutput(), machine.getParallelOutputCount());
                }
            }
        });
    }
}
```

## `IHudBuilder` Primitives

| Method | Purpose |
| --- | --- |
| `text(Component)` / `text(Component, int color)` | Text line |
| `item(ItemStack)` / `smallItem(ItemStack)` | 16×16 or 10×10 item icon |
| `itemGrid(List<ItemStack>, cols, rows, extra)` | Compact item grid |
| `progressBar(float progress, Component label)` | Processing bar with smooth client interpolation |
| `energyBar(long stored, long capacity, Component label)` | Energy bar |
| `fluidBar(FluidStack, long amount, long capacity, Component label)` | Fluid bar using fluid still sprite & tint |
| `productLine(ItemStack product, int count)` | Standard processing output row (`10×10` icon + name × count) |
| `health(float, float, float)` / `armor(int)` | Vanilla heart (with absorption) & armor icon rows |
| `row(spacing, builder)` / `column(spacing, builder)` | Nested horizontal / vertical layout containers |
| `spacer(w, h)` / `divider()` | Spacing / 1px divider line |

## Custom Sprites (Resource Pack Overrides)

Sprite paths live under `assets/jiv/textures/gui/sprites/hud/`:

- `card_background.png` (+ `.mcmeta` 9-slice): `DARK` theme card
- `card_classic.png` (+ `.mcmeta` 9-slice): `CLASSIC` theme card
- `bar_box.png` (+ `.mcmeta` 9-slice): bar frame/track
- `progress_bar.png`: processing progress fill
- `energy_bar.png`: energy fill
- `bar_fill.png`: generic tinted bar fill
