# ShootEXP · 交互经验射击

**v1.3.4** · [下载 ShootEXP-1.3.4.jar](https://github.com/YinwuPotato/ShootEXP-folia/releases/download/v1.3.4/ShootEXP-1.3.4.jar) · [最新发布](https://github.com/YinwuPotato/ShootEXP-folia/releases/latest) · Java 21 · Paper / Folia 1.21.8 · [MIT](LICENSE)

玩家蹲下瞄准目标，累积施法次数后射出经验物品。其他玩家拾取后可右键食用，获得经验值。

## v1.3.4 更新 · 玩家偏好与经验物品

- 玩家重连后恢复消息和被攻击设置。临时解除保护只在当前会话中生效，保存其他设置时不会把它写成永久允许。
- 每次右键使用只消耗一件有效经验物品。缺少所有者、赠予者或正数经验值标记的物品不会被当作经验物品消耗。
- 私聊、广播和可翻译的生物消息都遵守接收开关。私聊收件人会去重，点击背包中的同编号格子不会触发设置按钮。
- 合并连续的设置保存请求，停服时一次写入玩家数据。若 `playerdata.yml` 无法解析，则暂停写入并保留原文件。

建议先备份 `playerdata.yml`。旧版若已将临时解除保护写入文件，玩家可执行 `/shootexp gui` 检查并重新设置。默认使用原版经验，选择 `SKILLAPI` 时需提供对应插件。

## 安装与依赖

将 `ShootEXP-1.3.4.jar` 放入 `plugins/`，配好下列依赖后重启服务器。执行 `/shootexp gui` 查看状态与开关。默认使用原版经验。可查看[默认配置](src/main/resources/config.yml)。

- **Brewery** 与 **SkillAPI** 在 `plugin.yml` 中声明为 `softdepend`。为保证右键食用经验物品的功能，建议按原分支说明同时安装这两个插件。
- `EatListener` 检测到 Brewery 或 BreweryX 后会调用 `BreweryApi` 检查酒桶和酿药锅。若使用 BreweryX，请确认该版本提供兼容的 API。选择 `exp-type: SKILLAPI` 时，发放经验需要 SkillAPI。
- 这两个 API 都由服务器插件提供。缺少相关类时，调用对应功能可能触发 `NoClassDefFoundError`。公式库 exp4j 0.4.8 已打包，无需安装 YinwuPluginLib。

## 功能

| 功能 | 说明 |
|------|------|
| **经验射击** | 蹲下瞄准附近的玩家/生物持续攻击，累积施法次数后射出「粘稠的经验」物品 |
| **右键食用** | 拾取后右键食用经验物品获得经验值，支持原版 / SkillAPI 经验类型 |
| **耦合系统** | 攻击者与目标配对（Couple），自动超时清理、玩家退出时停止任务 |
| **开关控制** | 玩家可独立切换消息接收、被攻击权限（命令 / GUI） |
| **设置 GUI** | `/shootexp gui` 图形化查看状态、重载配置、切换开关 |
| **可配置** | 攻击次数 / 射出量支持 exp4j 公式，声音、恢复、实体类型等完全自定义 |
| **Folia** | 按实体调度玩家交互、消息和物品操作 |

## 命令

| 命令 | 说明 |
|------|------|
| `/shootexp` | 显示帮助信息 |
| `/shootexp help` | 显示帮助信息 |
| `/shootexp status [玩家]` | 查看玩家状态（射出次数 / 经验存量） |
| `/shootexp item <所有者> <赠予者> <数量>` | 获取经验物品 |
| `/shootexp restore <all\|times\|stock> <玩家> [数量]` | 恢复玩家状态 |
| `/shootexp set <玩家> <射出次数> <经验存量>` | 设置玩家状态 |
| `/shootexp reload` | 重载配置 |
| `/shootexp toggle <messages\|attack>` | 切换消息接收 / 被攻击权限 |
| `/shootexp gui` | 打开设置 GUI |

权限节点（完整名）：

| 权限 | 默认 | 覆盖命令 |
|---|---|---|
| `shootexp.status` | 所有人 | `/shootexp status` |
| `shootexp.toggle` | 所有人 | `/shootexp toggle` |
| `shootexp.gui` | 所有人 | `/shootexp gui` |
| `shootexp.item` | OP | `/shootexp item` |
| `shootexp.restore` | OP | `/shootexp restore` |
| `shootexp.set` | OP | `/shootexp set` |
| `shootexp.reload` | OP | `/shootexp reload` |

> `shootexp.toggle` 与 `shootexp.gui` 目前只在 `plugin.yml` 里声明，代码中并未做
> `hasPermission` 检查。所有玩家均可使用这两个命令。

## 玩家保护与设置

`/shootexp toggle attack` 可切换是否允许其他玩家选中自己。禁止状态下累积 20 次尝试后，保护暂时解除 60 秒，到期后自动恢复。`/shootexp toggle messages` 控制交互消息。两项长期设置均保存到 `plugins/ShootEXP/playerdata.yml`。

## 配置

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `lang` | `zh_CN` | 语言文件（zh_CN / en_US） |
| `private-message` | `false` | 私密消息，只发送给当事人而非全服广播 |
| `max-stock` | `1000` | 最大经验存量 |
| `required-attack-times` | `1.618^SHOOT + 10` | 施法所需的攻击次数（exp4j 公式，可用变量 SHOOT / STOCK / MAXSTOCK） |
| `shoot-amount` | `STOCK / 2` | 每次施法射出的经验量（exp4j 公式） |
| `entity-type` | `Player`, `Creature` | 可施法目标的实体类型 |
| `exp-type` | `VANILLA` | 经验类型：`VANILLA` / `SKILLAPI`（MMOCORE 预留） |
| `attack.distance` | `2.0` | 有效攻击距离（方块） |
| `attack.timeout` | `100` | 攻击超时（tick） |
| `restore.shoot.period` | `6000` | 施法次数恢复间隔（tick） |
| `restore.shoot.amount` | `1` | 每次恢复的施法次数 |
| `restore.stock.period` | `6000` | 经验存量恢复间隔（tick） |
| `restore.stock.amount` | `200` | 每次恢复的经验存量 |
| `custom-model-data.enable` | `false` | 是否启用经验物品自定义模型数据 |
| `custom-model-data.value` | `0` | 自定义模型数据值 |
| `sound.attack` / `shoot` / `shoot-no-exp` / `eat` | ... | 攻击、射出、无经验射出、食用时的音效 |

## 从源码构建

使用 JDK 21 和 Maven 3.9，按 Paper API 1.21.8 编译。仓库内的 [父 POM](parent/pom.xml) 管理编译和打包配置。

请使用有权使用的 SkillAPI s1.97 JAR，将下方示例路径替换为本机文件。Brewery 3.1.1 通过 JitPack 解析。SkillAPI 和 Brewery 均不随发布包分发。

```bash
git clone --branch v1.3.4 --depth 1 https://github.com/YinwuPotato/ShootEXP-folia.git
cd ShootEXP-folia
mvn install:install-file -Dfile="/path/to/SkillAPI-s1.97.jar" -DgroupId=com.sucy.skill -DartifactId=SkillAPI -Dversion=s1.97 -Dpackaging=jar -DgeneratePom=true
mvn clean package
```

生成的文件为 `target/ShootEXP-1.3.4.jar`。请使用完整 JAR，`original-` 开头的文件不包含运行库。

## 相关链接

- 仓库：[github.com/YinwuPotato/ShootEXP-folia](https://github.com/YinwuPotato/ShootEXP-folia)
- 插件作者：Fengshuai(R_Josef)
- 仓库维护：Qumingjam

## 许可证

本项目使用 [MIT 许可证](LICENSE)，保留原作者 R-Josef 的版权声明。内置的 [exp4j 0.4.8](THIRD-PARTY.md) 使用 [Apache License 2.0](LICENSE-exp4j.txt)。
