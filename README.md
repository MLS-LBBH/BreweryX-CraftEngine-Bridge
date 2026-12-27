# BreweryX CraftEngine Bridge

一个轻量的 BreweryX 附加组件：让酿造配方直接识别 **CraftEngine 自定义物品**，并按**真实药水数据**匹配剧毒药水。v1.1.0 起，同一个原料项还可以用 `|` 同时接受多种品质或变体的物品。

> 非官方项目，与 BreweryX、Paper、Folia、CraftEngine 等项目没有隶属或背书关系。本仓库只包含桥接附加组件的源码，不包含、也不重新分发上述项目或任何服务端配置。

## 功能

| 匹配器 | 用途 |
| --- | --- |
| `craftengine:<物品ID>` | 读取物品持久化数据里的 `craftengine:id`，按 ID 精确匹配 CraftEngine 物品，不依赖显示名。 |
| `craftengine:<ID1>\|<ID2>\|...` | v1.1.0：同一项原料接受列表内任意一种 CraftEngine 物品。 |
| `mcpotion:poison` 等 | 根据真实药水效果、基础药水类型和瓶装形态匹配剧毒药水，不依赖显示名。 |

- 无隐式通配符；未列出的 ID、种子、普通物品及仅改成同样名字的物品不会匹配。
- 不发起网络请求，不读写额外文件，不修改物品、药水效果或酿造时间。
- 不包含任何服务器地址、账号、密钥或世界数据。

## 环境与版本

- **已验证：** BreweryX 3.7.1、Java 25、Folia 26.3（build 31）和 Folia 26.2（build 7）。同一份 v1.1.0 源码分别针对两个 Folia API 编译，功能相同。
- **Folia 26.3：** 使用 `BreweryX-CraftEngine-Bridge-1.1.0.jar`，已在完整测试栈中验证。
- **Folia 26.2：** 使用发布页的 `BreweryX-CraftEngine-Bridge-1.1.0-folia26.2.jar`（按 Folia 26.2 API 单独重编，不与其他版本的 JAR 混用）。已在隔离的 Folia 26.2-7 测试服验证加载、BreweryX 实际配方的 `mcpotion:` 解析，以及 `bridgecheck` 的独立匹配行为测试（6 项物品匹配 + 真实药水匹配均通过）；该版本未在完整 CraftEngine 内容栈中复测，装到正式服前请先在测试服验证你的配方与 CraftEngine 版本。
- 截至 2026-12-27，PaperMC 已将 Folia 26.2 标为 `UNSUPPORTED`（最后构建 26.2-7，2026-08-25）。这里额外提供兼容构建，不改变官方的支持状态；新部署建议使用受支持的 Folia 26.3。
- 其他 BreweryX、Paper、Folia 或 Minecraft 版本未测试；需用对应版本的 BreweryX 与服务端 API 重新编译并在测试服验证。
- 预编译 JAR 的类包名保留为 `local.folia.bridge` 以保持版本连续性；它不是对某个服务器或本地路径的依赖。

## 安装

1. 停服并备份 `plugins/BreweryX/` 和世界数据。
2. 按服务端核心二选一：Folia 26.3 用 `BreweryX-CraftEngine-Bridge-1.1.0.jar`，Folia 26.2 用 `BreweryX-CraftEngine-Bridge-1.1.0-folia26.2.jar`。将选中的 JAR 放进 `plugins/BreweryX/addons/`，目录不存在时创建。
3. 完整重启服务器，确认日志出现 `BreweryX-CraftEngine-Bridge` 已加载以及 `Ingredient matchers ready`。
4. 不要同时放置多个版本或不同核心版本的构建；升级或切换时必须先移出旧 JAR，只保留一个。不要用附加组件覆盖 BreweryX 主 JAR。

回退：停服，移走附加组件 JAR；如需同时撤回配方修改，恢复备份的 `recipes.yml` / `cauldron.yml`，再重启检查。

## CraftEngine 物品

### 单个 ID

```yaml
ingredients:
- craftengine:kaleidoscopecookery:tomato/3
```

`craftengine:` 后面是该物品的 `craftengine:id`。例如一个 CraftEngine 番茄的 `custom_data` 中是 `craftengine:id="kaleidoscopecookery:tomato"`，就可以使用上面写法。这里 `/3` 是 BreweryX 自身的需求量。

### 多种品质共用一个原料项

v1.1.0 新增以 `|` 分隔的显式“任选其一”列表。**整个值用单引号包住，`|` 两边不加空格。**

普通酿造 `recipes.yml` —— 以需要 4 个普通/金星/银星火龙果的火龙果酒为例：

```yaml
  dragon_fruit_wine:
    ingredients:
    - 'craftengine:customcrops:pitaya|customcrops:pitaya_golden_star|customcrops:pitaya_silver_star/4'
    - sugar/2
```

锅酿 `cauldron.yml` 是另一套配方，锅酿原料通常不写数量：

```yaml
  dragon_fruit_wine:
    ingredients:
    - 'craftengine:customcrops:pitaya|customcrops:pitaya_golden_star|customcrops:pitaya_silver_star'
    - sugar
```

- 每种列出的 ID 按 1 个计数。需要 4 个时，可以全用同一种，也可以按任意比例混合。
- ID 比较忽略大小写，每段两侧空白会被忽略；空段和未知 ID 不匹配任何物品。
- 没有前缀通配或自动品质继承：只写 `customcrops:pitaya` 不会自动接受金星或银星。
- 请保留普通酿造和锅酿之间的实际数量差异，只改需要改的那一项。
- 对插件物品不要用 BreweryX 的逗号/分号来写多个 ID；它只会把第一段交给插件匹配器。`|` 是**本附加组件**支持的写法，不是 BreweryX 的通用语法。

### 兼容旧版番茄物品

当某项的 ID 列表包含 `kaleidoscopecookery:tomato` 时，匹配器还会把此前分发的改名苹果番茄（`minecraft:apple`，显示名为 `番茄`、`番茄（银星）` 或 `番茄（金星）`，忽略颜色代码）视为有效番茄。这样已经发放的物品仍可继续参与酿造。其他 ID 没有这个回退逻辑；普通 Apple 不会仅因改名为“番茄”而被接受。

## 真实药水作为原料

`mcpotion:` 根据 `PotionMeta` 判断，不看药水物品的显示名。

| 原料写法 | 接受的药水 |
| --- | --- |
| `mcpotion:poison/1` | 任意瓶装形态，只要真实药水数据包含剧毒（POISON） |
| `mcpotion:poison_potion/1` | 仅普通可饮用瓶装，真实数据含 POISON |
| `mcpotion:splash_poison/1` | 仅喷溅型，真实数据含 POISON |
| `mcpotion:lingering_poison/1` | 仅滞留型，真实数据含 POISON |
| `mcpotion:long_poison/1` | 基础药水类型为 `LONG_POISON` |
| `mcpotion:strong_poison/1` | 基础药水类型为 `STRONG_POISON` |

锅酿项去掉 `/1` 即可，例如 `- mcpotion:poison`。

匹配规则：

- 基础药水类型是 `POISON`、`LONG_POISON` 或 `STRONG_POISON`，或自定义效果中包含 `PotionEffectType.POISON`，才算含剧毒。
- 把治疗药水改名为“剧毒药水”不会匹配。
- `poison` / `poison_potion` / `splash_poison` / `lingering_poison` 不区分药水强度与时长，只看是否有剧毒数据和瓶装形态；后两者也不把 `LONG_POISON` / `STRONG_POISON` 排除在外。
- `long_poison` 和 `strong_poison` 只检查基础药水类型；不检查自定义效果的等级或持续时间，也不限定普通、喷溅或滞留形态。只想按药水形态筛选时请用前四项。
- v1.1.0 中 `|` 用于 CraftEngine 的 ID 列表；不要把它用于 `mcpotion:`。

## 管理员诊断

有 `brewery.admin` 权限的玩家或服务器控制台可以执行：

```text
/brewery bridgecheck
/brewery bridgecheck <配方ID>
```

- 不带参数时检查内置样例 Matcher 的物品与药水匹配行为，并顺带查看开发环境的 `douzhi`、`vegetable_juice` 样例配方是否已加载。**这两个样例 ID 及森罗物语番茄不是通用安装要求**；如果你的服务器使用不同 ID 或没有这些配方，相应检查报“找不到配方/失败”不代表匹配器不可用。看独立行为测试（普通/喷溅/滞留/增强药水、三种品质物品）或直接以实际配方为准。
- 带参数时检查该 `<配方ID>` 在 `recipes.yml` 和/或 `cauldron.yml` 中实际加载的匹配器，专门验证普通、金星、银星三种火龙果被接受且种子被拒绝。它只针对这组内置示例 ID，不代替你自己的真实物品测试。
- 这是诊断命令，不会替你修改配方或发放物品。

## 从源码构建

需要目标服务端实际使用的 JDK、服务端 API（Folia API / Paper API）和 BreweryX JAR。仓库不附带这些第三方二进制。脚本不会下载依赖，也不会自动安装到服务器。

```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1 `
  -ServerDir "D:\path\to\server" `
  -JdkHome "C:\path\to\jdk-25" `
  -AnnotationsJar "C:\path\to\annotations-26.0.2.jar" `
  -JavaRelease 25
```

- `ServerDir`：服务器根目录。脚本在 `plugins/BreweryX-*.jar` 找 BreweryX，在 `libraries/` 找 `paper-api` 或 `folia-api` 及依赖。
- `JdkHome`：JDK 根目录；`javac` / `jar` 取自其 `bin/`。旧 API 应相应调整 `JavaRelease`。
- `AnnotationsJar`：可选但通常需要，编译期使用 `org.jetbrains:annotations`（例如 Maven Central 的 `26.0.2`）。不指定时会尝试从服务端 `libraries/` 中查找 `annotations-*.jar`。
- 构建输出：`dist/BreweryX-CraftEngine-Bridge-1.1.0.jar`。重复构建的哈希可能因归档时间戳而不同；发布到其他核心时可在上传时加 `-folia26.2` 等后缀，但不要把不同核心的构建混装。构建 Folia 26.2 版时，将 `ServerDir` 指向装有 Folia 26.2 API 与兼容 BreweryX 的目标服务端实例，并仍使用 Java 25。
- 本项目仅含一个很小的 PowerShell 构建脚本，没有 Gradle 包装器、自动发布工作流或自带第三方依赖。

## 项目结构

```text
src/main/java/local/folia/bridge/
  BridgeAddon.java              注册匹配器、命令与生命周期
  CraftEnginePluginItem.java    craftengine: 单 ID / OR 列表 / 旧番茄回退
  PotionEffectPluginItem.java   mcpotion: 真实药水数据匹配
  BridgeCheckCommand.java       /brewery bridgecheck 诊断
build.ps1                       针对已安装服务端依赖的编译脚本
CHANGELOG.md
LICENSE
```

## 许可证与声明

本项目代码采用 [MIT License](LICENSE)。BreweryX、Paper、Folia、CraftEngine、KaleidoscopeCookery 及其他名称归各自权利人所有；它们不随本仓库分发。使用前请自行确认你的服务端、插件和材质包许可及服务器规则。
