# Neo Favorite Items · Neo 物品收藏

**Minecraft 1.7.10 · Forge · 1.3.2 · `neo_favorite_items`**

想给合成留一颗钻石，又想把剩下的钻石全部收走？把一颗钻石单独放进背包，按住 **左 Alt + 左键** 收藏这一格。其他 63 颗分散在背包和箱子里时，在支持的界面双击收集，锁格里仍留 1 颗，鼠标上拿到 63 颗。

[下载 1.3.2](https://github.com/QiuShuo2233/Neo_favorite_items_Unofficial_1.7.10/releases/tag/v1.7.10-1.3.2) · [默认按键](#controls) · [兼容性](#compatibility) · [配置与联机](#settings) · [反馈](https://github.com/QiuShuo2233/Neo_favorite_items_Unofficial_1.7.10/issues) · [1.12.2 版本](https://github.com/QiuShuo2233/Neo_favorite_items_Unofficial)

**English** — An unofficial Forge 1.7.10 port for GT New Horizons and other modpacks. Use **Left Alt + left-click** to mark inventory slots. Press **F8** to configure protection and visual feedback. Install the same JAR on both sides for server enforcement.

## 安装与上手 · Getting started

1. 备份存档和配置。下载 `neo_favorite_items-1.7.10-forge-1.3.2.jar`，放入实例的 `mods`，移出旧版本。源码 ZIP 无需安装。
2. 打开背包，收藏常用工具和食物。再次标记可取消收藏。也可以先收藏空格，为装备预留位置。
3. 打开箱子，分别 Shift 点击工具和旁边的材料，确认只有材料转移。需要调整时按 F8。

<a id="controls"></a>

## 默认按键 · Controls

| 操作 | 按键 |
| --- | --- |
| 收藏或取消收藏 | 左 Alt + 鼠标左键 |
| 连续标记 | 按住左 Alt 和左键拖过多个格子 |
| 修改单槽规则 | 鼠标不拿物品，左 Alt + 右击已收藏的玩家背包格 |
| 临时绕过 | 规则允许时按住 Tab |
| 打开设置 | F8 |

按键冲突请到「选项 → 控制」重新绑定。旧配置可能保留原来的按键。

![钻石组合箱中玩家背包的收藏标记](docs/images/binnie.png)

## 可以保护哪些操作？ · Features

| 游玩场景 | 推荐设置 |
| --- | --- |
| 工具留在快捷栏 | 允许挖掘、攻击和使用，限制 Shift、数字键换位和丢弃 |
| 火把可以捡回来，手动整理时不混入 | 允许地面拾取同类，禁止手动同类叠加。这是新配置的默认组合 |
| 食物能吃，不能误丢 | 允许食用和饮用，分别限制单个丢弃和整组丢弃 |
| 保留合成样品 | 保持「配方填充取材」关闭。开放取材也不会自动开放普通点击 |
| 需要换位 | 开放快捷换位。普通存储格须能接收换出的物品，特殊输出格仍有自身限制 |
| 保留空位 | 先收藏空格，再检查放入、拾取和自动补货规则 |

收藏默认固定在格子上。需要标记随物品移动时，可在设置中选择收藏跟随。收藏不会冻结耐久、电量、流体或物品数据。

### 装备与扩展槽 · Accessories

支持玩家护甲、适配的 Baubles 饰品及银河太空装备槽。两个指环槽分别判断，锁住一个时另一个仍可接收符合条件的指环。锁定空护甲槽后，还要检查是否允许放入。

<a id="compatibility"></a>

## 整理与批量转移 · Compatibility

| 模组或操作 | 保护范围 |
| --- | --- |
| GregTech / ModularUI | 机器界面中的玩家背包操作。已验证 IV 输入总线和 LV 电解机 |
| AE2 / AE2 Fluid Crafting | 终端玩家区、便携存储和原料缓存器的相关转移。收藏不会锁住整个 ME 网络 |
| NEI | 配方填充取材和窗口槽位检查。遇到无效槽号会拒绝请求并刷新 |
| BogoSorter | 整理与批量移动。单人镜像为可选项 |
| Et Futurum Requiem / Binnie | 72 格银桶的收集与回流、钻石组合箱的收藏标记显示 |
| 其他容器 | 可识别的标准合并和原样调用父类的路径会复用逐槽保护。独立网络包、虚拟槽、直接写入库存仍可能需要适配 |

| IV 输入总线 | LV 电解机 |
| --- | --- |
| ![输入总线](docs/images/input-bus.png) | ![电解机](docs/images/electrolyzer.png) |

图片来自 GTNH 2.9.3 隔离测试实例。以上整合模组无需为了使用 NFI 单独安装。

<a id="settings"></a>

## 设置与联机 · Configuration

**先设置全局规则，再调整例外。** F8 中选择保护模式，按需调整点击、拖动、双击、转移、丢弃、整理、补货及使用权限。单槽可以继承全局值或单独指定。全局与单槽共用一份草稿，点击应用统一保存，取消会放弃未保存的调整。

| 模式 | 适用场景 |
| --- | --- |
| 兼容（新配置默认） | 优先保证日常机器和背包操作，自动抽取限制不可编辑 |
| 增强 | 额外提供自动抽取限制，适合需要防止已适配自动化取物的场景。旧极限档按增强读取 |

**单人**由客户端和内置服务器共同处理。**仅客户端安装**可保护本地输入，无法约束远端直接改动。**双端安装**建议版本一致，以同步收藏和规则。管理员强制规则优先于个人设置，存储方案由管理员决定。

日常调整优先使用 F8。整合包作者和服主可以在游戏目录的 `config/NFI/` 下查看以下文件。

| 相对路径 | 用途 |
| --- | --- |
| `client/rendering.toml` | 收藏标记、显示和渲染样式 |
| `client/logic.toml` | 客户端交互与操作反馈 |
| `server/server-rules.toml` | 服务端操作规则和限制 |
| `server/protection.properties` | 收藏持久化与死亡处理选项 |
| `client.properties` | 1.7.10 客户端本地偏好、单人 Bogo 镜像及旧配置迁移 |

升级前同时备份配置和存档。请勿直接用 1.12.2 的配置或玩家记录覆盖本版文件。

## 构建与反馈 · Development

使用 Python 3.10+、JDK 25 和本地 PrismLauncher 依赖，执行 `python build.py --jdk "你的 JDK 目录"`。详见[构建与测试](BUILD.md)和[1.3.2 验收报告](docs/verification.md)。

[提交问题](https://github.com/QiuShuo2233/Neo_favorite_items_Unofficial_1.7.10/issues)时请附整合包版本、双端安装情况、容器名称、规则、操作步骤、源格与目标格的前后数量，以及脱敏日志。

## 许可与致谢 · Credits

本项目采用 [GNU GPL-3.0](LICENSE)。

- **Yuyears** · [NeoFavoriteItems 原作](https://github.com/Yuyears/NeoFavoriteItems)
- **beipuo（北坡）** · [NeoFavoriteItems-Nova](https://github.com/beipuo/NeoFavoriteItems-Nova/tree/1.12.2-clr)，提供界面和配置设计参考
- **QiuShuo** · Forge 1.7.10 非官方移植与维护
