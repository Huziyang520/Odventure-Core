# Odventure Core

Homepage: https://github.com/Huziyang520/Odventure-Core · Issues: https://github.com/Huziyang520/Odventure-Core/issues

Odventure Core adds display blocks for showing off anything in the game. Mount a block, an item, or a whole mob on a trophy base or a wall medal, give it a custom name, and let other players admire it. Every finished piece becomes a data-carrying item that can be picked up, moved, and placed again.

## Features

- **Trophy Base** — a tabletop pedestal that displays a block, an item, or an entity (spawn eggs included) as a live 3D model, with a custom name and adjustable scale, yaw, and height.
- **Medal** — a wall-mounted medal that holds one item and renders it in front of the plate, with a custom name.
- **Data-carrying items** — finished trophies and medals drop and can be retrieved as items that keep all of their content and name, so they can be moved between locations or shared.
- **Floating name** — a label appears over a trophy or medal while you look at it.
- **Dynamic rendering** — finished items render their stored content in the inventory and in hand.
- **Developer API** — a small `OdventureCoreAPI` lets other mods create trophies and medals, and read or write the data of placed blocks.

## Usage

### Trophy Base

1. Place the trophy base on the ground.
2. Hold the block, item, or spawn egg you want to display and right-click the base. The content is locked in place.
3. Right-click the base with an empty hand to open the naming screen and set a custom name.
4. In creative mode, right-click a finished, named trophy with an empty hand to open the display adjustment screen and fine-tune scale, yaw, and vertical offset.
5. Sneak and right-click to retrieve the trophy, or simply break it — either way you get it back as an item with its content and name intact.

### Medal

1. Place the medal on a wall, glass, or any sturdy face; it stays attached to the block behind it.
2. Hold the item you want to display and right-click the medal. The item is locked in.
3. Right-click with an empty hand to open the naming screen.
4. Sneak and right-click to retrieve the medal, or break it to get it back as an item.

## Configuration

All options are server config and can be edited in the generated config files. The mod's settings screen is provided through the required **Neo Configuration Screen Port** dependency and appears behind the mod list's config button.

| Option | Type | Default | Description |
| --- | --- | --- | --- |
| `render.renderFinishedItems` | boolean | `true` | Dynamically render the stored content on finished items; turn off to show a plain icon. |
| `render.showFloatingName` | boolean | `true` | Show a floating name when looking at a trophy or medal. |
| `render.embeddedRenderMode` | `FIXED` / `GROUND` / `NONE` | `GROUND` | Render context for embedded items: flat icon, ground 3D model, or 3D model without the display transform. |
| `entities.renderBlacklist` | list of registry names | common problem entities | Entities that are never rendered, which prevents crashes with non-renderable types. |
| `gameplay.enableAnvilBlock` | boolean | `true` | Block anvil renaming of finished items. |
| `gameplay.enableSneakRetrieve` | boolean | `true` | Allow sneak right-click to retrieve an item; turn off to allow breaking only. |

## Developer API

`OdventureCoreAPI` is the entry point for other mods.

```java
// Create a trophy that displays a diamond block.
ItemStack trophy = OdventureCoreAPI.createTrophy(
        TrophyData.ContentType.BLOCK,
        new ResourceLocation("minecraft", "diamond_block"),
        "Champion",
        1.0f, 0.0f, 0.0f);

// Create a medal with an embedded item and a name.
ItemStack medal = OdventureCoreAPI.createMedal(new ItemStack(Items.NETHER_STAR), "MVP");

// Read data from an item stack.
TrophyData data = OdventureCoreAPI.readTrophy(trophy);

// Write data to a placed block.
OdventureCoreAPI.writeTrophy(level, pos, data);
```

`createTrophy` accepts a content type (`NONE`, `BLOCK`, `ITEM`, `ENTITY`), an optional registry id, an optional name, and optional display scale / yaw / height. `readTrophy`, `readMedal`, `writeTrophy`, and `writeMedal` work on both item stacks and placed block entities.

## License

All Rights Reserved.

---

# Odventure Core（中文）

Odventure Core 添加了用于展示游戏内任意内容的陈列方块。你可以把方块、物品或整个生物摆到奖杯基座或墙上奖章上，给它起个名字，让其他玩家欣赏。每一件成品都会变成可携带数据的物品，能捡起、搬动并重新摆放。

## 功能

- **奖杯基座** — 桌面式基座，可将方块、物品或实体（含刷怪蛋）以实时 3D 模型展示，支持自定义名称以及缩放、偏航、高度调整。
- **奖章** — 壁挂式奖章，内嵌一件物品并渲染在底板前方，支持自定义名称。
- **可携带数据的物品** — 成品奖杯与奖章掉落后可作为物品取回，完整保留其中的内容与名字，可在不同地点之间搬运或分享。
- **悬浮名字** — 视线对准奖杯或奖章时，上方会显示名称标签。
- **动态渲染** — 成品物品在背包与手中会渲染其保存的内容。
- **开发者 API** — 提供轻量的 `OdventureCoreAPI`，供其它模组创建奖杯/奖章，并读写已放置方块的数据。

## 使用方法

### 奖杯基座

1. 将奖杯基座放在地面上。
2. 手持想要展示的方块、物品或刷怪蛋，右键基座，内容即被锁定。
3. 空手右键基座，打开命名界面设置自定义名称。
4. 创造模式下，空手右键一件已完成且已命名的奖杯，打开展示参数调整界面，微调缩放、偏航与垂直偏移。
5. 潜行右键可取回奖杯，或直接破坏方块——两种方式都会让你得到一件保留内容与名字的物品。

### 奖章

1. 将奖章放在墙面、玻璃或任意结实面上，它会吸附在背后的方块上。
2. 手持想要展示的物品，右键奖章，物品即被锁定。
3. 空手右键，打开命名界面。
4. 潜行右键可取回奖章，或破坏方块将其作为物品取回。

## 配置

所有选项均为服务端配置，可在生成的配置文件中修改。模组的设置界面由必需的 **Neo Configuration Screen Port** 前置提供，出现在模组列表配置按钮后面。

| 选项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `render.renderFinishedItems` | 布尔 | `true` | 是否在成品物品上动态渲染其保存的内容；关闭则显示普通图标。 |
| `render.showFloatingName` | 布尔 | `true` | 视线对准奖杯或奖章时是否显示悬浮名字。 |
| `render.embeddedRenderMode` | `FIXED` / `GROUND` / `NONE` | `GROUND` | 内嵌物品的渲染上下文：平面图标、地面 3D 模型，或不做展示变换的 3D 模型。 |
| `entities.renderBlacklist` | 注册名列表 | 常见问题实体 | 永不渲染的实体，避免无法渲染的类型导致崩溃。 |
| `gameplay.enableAnvilBlock` | 布尔 | `true` | 是否屏蔽铁砧对成品改名的操作。 |
| `gameplay.enableSneakRetrieve` | 布尔 | `true` | 是否允许潜行右键取回物品；关闭则只能破坏取回。 |

## 开发者 API

`OdventureCoreAPI` 是供其它模组使用的入口。

```java
// 创建一个展示钻石块的奖杯。
ItemStack trophy = OdventureCoreAPI.createTrophy(
        TrophyData.ContentType.BLOCK,
        new ResourceLocation("minecraft", "diamond_block"),
        "Champion",
        1.0f, 0.0f, 0.0f);

// 创建一个内嵌物品并带名字的奖章。
ItemStack medal = OdventureCoreAPI.createMedal(new ItemStack(Items.NETHER_STAR), "MVP");

// 从物品堆读取数据。
TrophyData data = OdventureCoreAPI.readTrophy(trophy);

// 将数据写入已放置的方块。
OdventureCoreAPI.writeTrophy(level, pos, data);
```

`createTrophy` 接受内容类型（`NONE`、`BLOCK`、`ITEM`、`ENTITY`）、可选的注册名、可选的名称，以及可选的展示缩放 / 偏航 / 高度。`readTrophy`、`readMedal`、`writeTrophy`、`writeMedal` 同时支持物品堆与已放置的方块实体。

## 许可证

保留所有权利（All Rights Reserved）。
