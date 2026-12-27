# 世界信息 HUD API

[English](World-HUD-en.md) | **简体中文**

JIV 内置了一套双端同步的世界信息 HUD（`eakerzt.jiv.api.hud`），用于在准星指向方块、流体或实体时展示实时信息。

- 通用存储能力开箱即用：凡是暴露了 NeoForge 26.1 标准 `Capabilities.Energy`、`Capabilities.Fluid`、`Capabilities.Item` 的方块或实体，无需额外编写代码即可自动显示能量条、流体槽与物品网格。
- 如需展示自定义机器状态、配方进度、多方块信息或自定义挖掘工具图标，只需在 `NeoForge.EVENT_BUS` 监听 `RegisterJivHudProvidersEvent`（双端安全，无需导入客户端类）。

## 注册自定义 Provider 与挖掘工具图标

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
        // 1. 注册自定义挖掘工具标签 -> 右上角工具图标（优先于原版镐/斧等标签）
        event.registerHarvestTool(ExampleBlockTags.MINEABLE_WITH_WRENCH, () -> new ItemStack(ExampleItems.WRENCH.get()));

        // 2. 注册方块实体信息 Provider（仅需服务端编写，JIV 自动通过 StreamCodec 同步到客户端）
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
                    hud.text(Component.literal("运行中").withStyle(ChatFormatting.GREEN));
                    hud.progressBar(machine.getProgress(), Component.literal(machine.getTimeText()));
                    hud.productLine(machine.getCurrentOutput(), machine.getParallelOutputCount());
                }
            }
        });
    }
}
```

## `IHudBuilder` 常用元素

| 方法 | 说明 |
| --- | --- |
| `text(Component)` / `text(Component, int color)` | 文本行 |
| `item(ItemStack)` / `smallItem(ItemStack)` | 16×16 或 10×10 物品图标 |
| `itemGrid(List<ItemStack>, cols, rows, extra)` | 容器物品网格 |
| `progressBar(float progress, Component label)` | 加工进度条（支持客户端平滑补帧） |
| `energyBar(long stored, long capacity, Component label)` | 能量条 |
| `fluidBar(FluidStack, long amount, long capacity, Component label)` | 流体条（自动使用流体静止贴图与着色） |
| `productLine(ItemStack product, int count)` | 标准加工产物行（10×10 小图标 + 名称 ×数量） |
| `health(float, float, float)` / `armor(int)` | 原版心形血量（含吸收金心）与护甲图标 |
| `row(spacing, builder)` / `column(spacing, builder)` | 横向 / 纵向嵌套布局 |
| `spacer(w, h)` / `divider()` | 空白间距 / 1px 分隔线 |

## 自定义贴图（资源包覆盖）

JIV HUD 使用的原版 Sprite 路径位于 `assets/jiv/textures/gui/sprites/hud/`：

- `card_background.png`（+ `.mcmeta` 九宫格）：`DARK` 主题卡片背景
- `card_classic.png`（+ `.mcmeta` 九宫格）：`CLASSIC` 主题卡片背景
- `bar_box.png`（+ `.mcmeta` 九宫格）：进度条 / 能量条 / 流体槽外框
- `progress_bar.png`：加工进度条填充
- `energy_bar.png`：能量条填充
- `bar_fill.png`：通用进度条底图（代码染色）
