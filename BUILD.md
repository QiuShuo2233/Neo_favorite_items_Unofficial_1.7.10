# Neo Favorite Items 1.3.2 · Minecraft 1.7.10 Forge

这是 1.7.10 独立移植版，功能基准为 1.12.2 线路的 2.0.0-dev 第十七轮候选及已确认的 1.7.10 差异。保留原项目 GPL-3.0 许可证与署名，详见 resources/LICENSE 和 resources/mcmod.info。

## 构建

在 Windows 上准备 Python 3.10 或更高版本和完整 JDK 25。构建脚本离线读取本机已有的 PrismLauncher Maven 目录。先用自己的合法游戏安装准备以下依赖，源码包不含 Minecraft、Forge、第三方模组或运行时 JAR。

| 依赖 | 版本 |
| --- | --- |
| Minecraft 客户端 | 1.7.10，client |
| Forge universal | 1.7.10-10.13.4.1614-1.7.10 |
| LaunchWrapper、Guava、Netty All | 1.12、17.0、4.0.10.Final |
| LWJGL | 2.9.4-nightly-20150209 |
| Log4j API、Authlib | 2.0-beta9-fixed、1.5.25 |
| ASM、ASM Commons、ASM Tree | 9.9 |

在解压后的 build.py 所在目录运行以下 PowerShell 命令，按本机位置替换 JDK 路径。默认库目录是 %APPDATA%\PrismLauncher\libraries，其他位置可通过 --libraries 指定。

```powershell
python -X utf8 build.py --jdk "D:\Java\Java25" --libraries "$env:APPDATA\PrismLauncher\libraries"
Copy-Item -LiteralPath "work\build\nfi-test.jar" -Destination "neo_favorite_items-1.7.10-forge-1.3.2.jar"
Get-FileHash -Algorithm SHA256 -LiteralPath "neo_favorite_items-1.7.10-forge-1.3.2.jar"
```

build.py 中的 library() 列出了精确的 Maven 相对路径。缺失或同一模式匹配到多个文件时会列出异常，避免混用版本。Srg.java 从本机 Forge 提取的映射生成仅编译期使用的存根。最终包只包含 src 生成的类、manifest.mf 与 resources，禁止把 work/build/api.jar 装进游戏。可选模组通过运行时检测和精确方法签名接入，不参与编译。修改源码后重新执行构建命令即可。

编译目标为 Java 8 字节码，以兼容旧版扫描器。测试使用现代 Java 启动环境，未验收 Java 8。重建时使用相同 JDK 发行版和依赖版本才能对比二进制哈希。本次生成环境是 Windows、Azul JDK 25.0.4.1。固定 JAR 条目时间仅用于可复现构建。

## 代码入口

- Loading、ClickTransformer、LateMerge 负责 Forge 核心插件、槽位保护和在 Mixin 之后接入 CoFH 合并流程。
- Entry、Nfi、ClickGuard、ServerLocks、Rules 负责注册、输入、联机同步和服务端校验。
- Policy、Vault、Favorites、InventoryHooks、UseGuard、DeathGuard 负责规则、持久化、拾取、使用及死亡行为。
- NeoFavoriteItemsConfigScreen、NfiScreen、NfiGraphics 和 Overlay 系列实现配置、预览和标记。
- BagBridge、Sorting、Batch、PlayerSlots 等按实际模组能力接入背包、整理、副手与槽位分组。
- tests/Smoke.java 是独立的测试模组源文件，仅用于隔离环境。它会建立临时世界、改动测试背包并退出游戏，不参与正式构建，切勿在个人实例或存档中使用。

## 署名

- [Yuyears · NeoFavoriteItems](https://github.com/Yuyears/NeoFavoriteItems)
- [beipuo · Nova CLR](https://github.com/beipuo/NeoFavoriteItems-Nova)
- [QiuShuo · 非官方移植](https://github.com/QiuShuo2233/Neo_favorite_items_Unofficial)

## 1.3.2 独立规则检查

构建完成后运行 `python -X utf8 tests/unit130.py`。脚本默认读取本机 PrismLauncher 的 libraries 目录与 JDK 25，按实际路径设置 JAVA_HOME。它在 work/build/unit130 生成仅供本地类验证的映射运行库，不会写入模组 JAR。检查锁位及装备变化、Tab、乱序和版本跳号、权限优先级、快捷栏定位与坐标回退。不要分发生成的本地运行库。

## 1.3.2 回归

测试驱动 tests/Smoke.java 单独编译为测试模组，只能用于隔离副本和临时全新世界。会修改测试物品、放置机器、执行自动输入并退出游戏，禁止安装至玩家实例。默认走常规保护回归，完整 GTNH 追加 JVM 参数 -Dprobe.regress=true 可启用本轮专项测试。1.0.1 的模式切换用例 -Dprobe.clicks=true 与本轮专项测试分别运行。

同一环境一次进档，核验快速切换、空列表、BogoSorter 批量与同类转移、背包合并、格雷机器实际界面以及 AE 便携存储单元。追加 NFI_110 的 Bogo 快捷栏交换、AE 两种槽序下的模拟和写入、跨组转移以及收藏跟随测试。各阶段核对物品数量、重置测试物品并关闭容器。新增 NFI_120 标记用于同步缺口、渲染、库存读写、两种 ModularUI 包装、Bogo 插入和 AE 模拟与实际抽取。必须有各组 PASS、NFI_102 RESULT errors=0 及最后的 NFI_PROBE complete，出现 FAILED 或异常结束均为不通过。

测试机使用本地回环服务器，双端、重启及无模组服务端分别验证。各版本覆盖以随附的验收报告和 evidence 记录为准。
另有独立的 tests/Cursor130.java，同时检查存储切换，仅用于隔离 Forge 测试世界，须与 Smoke.java 分开运行。它通过清空游标、切换模式、将玩家生命值设为零、调用 NFI 退出监听器验证临时标记失效，四项均应出现 NFI_130 cursor PASS。

## 1.3.2 新增专项

各测试驱动单独运行，勿将两个 Smoke 编译到同一模组。使用相同编译类路径，加入已构建的 NFI。测试使用 --release 8、-proc:none、UTF-8。加载测试驱动的游戏实例会自动操作库存、临时存档和配置，必须是隔离副本。仅测试使用下列附加依赖。

- 主 Smoke 的 regress 流程还应检查 NFI_130 merged scopes 和两种 recipe source。Creative130 运行于轻量 Forge，检查创造背包换位双端一致和两种丢弃。Options130 在同一隔离 GTNH 目录连续执行两次，首次生成 options130.properties 与 defaults130.properties，再次验证重启、撤销与重置。
- extended/Smoke.java 与 Me130.java 同编，追加 GTNH 2.9.3 的 AE2 jar，使用 -Dprobe.clicks=true。检查终端、真实网络与 12000 刻对象回收。另加 -Dprobe.galaxy=true 运行防寒服与 NEI 专项，单独退出。
- Auto130、Menu130 分别编译，另加相同整合包的 AE2、BaublesExpanded 和 WirelessCraftingTerminal，测试一个真实 ME 合成任务和后续无线配方包。若合成产物没有单物品后续配方，仅在测试进程中注册一条，用于判定回填，不领取最终成品。Menu130 走无线数量和确认菜单，使用 -Dprobe.drop=true 追加玩家背包 Q 与 Ctrl+Q。
- Upgrade130 独立 Java 进程，先按 unit130.py 准备本地运行库。旧 JAR 单独执行 write，新 JAR 另起进程执行 read，参数见 main。不要把多个 NFI JAR 同时放入游戏或测试类路径。
- 本地安装路径、个人实例、服务器数据、第三方二进制和宿主启动器均不随包发布。验收资料记录了实际覆盖与局限。

## 1.3.2 针对实机反馈的回归

使用 tests/Smoke.java 配合 -Dprobe.regress=true，在完整包内观察 NFI_131 输出。另加 -Dprobe.binnie=true 测试钻石组合箱，按组合箱、输入总线、电解机顺序保存截图。检查 38 格窗口的 NEI 请求、实际装备、双指环候选、箱子换位、1+63 双击收集与 Shift 回流。Creative131.java 单独编译并在隔离 Forge 运行，须出现 CREATIVE130 和 CREATIVE131 两个 PASS。其他测试驱动沿用旧命名，本轮运行范围以报告为准。仅隔离测试使用，禁止在正常游戏实例中加载驱动。

延迟测试单编 tests/lag/Smoke.java。由独立副本连接回环专服，在两向各延迟 150 ms 下执行 guard 流程。解锁后仅发一次丢弃请求，等待数量从 10 变 9，最长 3 秒。

## 通用容器验证

用 tests/Smoke.java 检查 Crate double 63 shift 32 PASS。同一用例先检查改写参数的 Unsafe 不得命中安全路径。离线扫描可在隔离副本工作目录下使用 JDK 25，以构建 JAR 和 work/build/classpath.txt 中的类路径运行 tests/Scan.java。它读取 work/full/mods 的原始 JAR，不启动游戏。统计包含测试类，未经过其他转换器，不能换算为运行时覆盖率或帧率。
