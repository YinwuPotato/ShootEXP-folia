# ShootEXP · 交互经验射击

**v1.3.3** · [下载最新版](https://github.com/YinwuPotato/ShootEXP-folia/releases/latest) · Java 21 · Paper / Folia · [MIT](LICENSE)

玩家蹲下瞄准目标，累积施法次数后射出经验物品。其他玩家拾取后可右键食用，获得经验值。

## 安装与依赖

将 `ShootEXP-1.3.3.jar` 放入 `plugins/`，配好下列依赖后重启服务器。执行 `/shootexp gui` 查看状态与开关。默认使用原版经验。[默认配置](src/main/resources/config.yml)。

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
| **Folia** | 完全兼容区域线程调度 |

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

> ⚠️ `shootexp.toggle` 与 `shootexp.gui` 目前只在 `plugin.yml` 里声明，代码中并未做
> `hasPermission` 检查 —— 即所有玩家都能使用这两个命令。若需要严格限制，需在代码里补检查。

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

请自行取得有权使用的 SkillAPI s1.97，将下方路径替换为本机文件。Brewery 3.1.1 通过 JitPack 解析。SkillAPI 和 Brewery 均不随发布包分发。

```bash
git clone https://github.com/YinwuPotato/ShootEXP-folia.git
cd ShootEXP-folia
mvn install:install-file -Dfile="/path/to/SkillAPI-s1.97.jar" -DgroupId=com.sucy.skill -DartifactId=SkillAPI -Dversion=s1.97 -Dpackaging=jar -DgeneratePom=true
mvn clean package
```

生成的文件为 `target/ShootEXP-1.3.3.jar`。请使用完整 JAR，`original-` 开头的文件不包含运行库。

## 相关链接

- 仓库：[github.com/YinwuPotato/ShootEXP-folia](https://github.com/YinwuPotato/ShootEXP-folia)
- 插件作者：Fengshuai(R_Josef)
- 仓库维护：Qumingjam

## 许可证

本项目使用 [MIT 许可证](LICENSE)，保留原作者 R-Josef 的版权声明。内置的 [exp4j 0.4.8](THIRD-PARTY.md) 使用 [Apache License 2.0](LICENSE-exp4j.txt)。
