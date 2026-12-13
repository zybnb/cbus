# Cbus 笔上公交

深圳公交实时到站，给一台只有 WiFi、没有 GPS 的词典笔（小天才 Q5 Pro，Android 7）做的纯 Java 小应用。打开自动用 WiFi 定位找最近的公交站，显示每条线路的下一班车到站时间、距离、拥挤度和车牌，30 秒自动刷新。点一条线路进去能看到全线站点和每辆车的位置。

从 v1.6 起分两个版本，同一份源码，构建时定风味，不再自动检测：

| 版本 | 给谁 | 包名 | 区别 |
| --- | --- | --- | --- |
| 笔版 `Cbus-Pen.apk` | 词典笔 / 安卓手机 | com.gubhost.cbus | 横屏，WiFi 定位，30 秒自动刷新，保留「服务器」设置 |
| 表版 `Cbus-Watch.apk` | 手表 TicWatch C2 | com.gubhost.cbus.watch | 竖屏紧凑小字（圆屏留边），融合定位优先（GPS + WiFi 兜底），30 秒自动刷新，无「服务器」入口 |

地铁暂无实时数据：深圳地铁没有公开的实时接口（见 `docs/` 里的调研），App 里地铁站只提示不可选。

## 安装

- 词典笔 / 安卓手机：装 `Cbus-Pen.apk`，覆盖安装即可，签名不变。
- 手表（TicWatch C2）：手表连 WiFi，`adb connect 手表IP:5555`（Wear OS 2 不用配对码），再 `adb install Cbus-Watch.apk`。
- 注意：v1.5 是自动检测的单版本，v1.6 起作废。手表上装过 v1.5 的要先卸载再装表版（包名变了，盖不上去）；笔上没装过 v1.5 的直接装笔版。

## 数据来源

深圳公交实时走[车来了](https://github.com/Justintunsday/chelaile-api-server)开源封装，自有 Cloudflare Worker 提供服务：

- Worker：`cbus-api`，自定义域名 https://cbus.atlus.qzz.io（不再用默认的 workers.dev 域名，手表家里的 WiFi 连不上那个域名）
- 城市：深圳 cityId `014`
- 笔版 App 内「服务器」可改地址；默认就是自有 Worker。

## 构建

纯手动打包，不用 Android Studio（见 `build.sh`：aapt2 → javac → d8 → zipalign → apksigner）。`./build.sh pen` 只编笔版，`./build.sh watch` 只编表版，`./build.sh`（或 `all`）两个都编。风味开关 `Flavor.java` 由构建脚本在构建期生成，构建结束即删，不进仓库。签名用专用 keystore（`signing/cbus.jks`，**不在本仓库里**，密码文件也不在），证书 SHA-256 指纹 `7f9657ca…`，后续版本必须用同一 keystore 才能覆盖安装。

手表融合定位要 Play Services：编表版时 `build.sh` 首次自动从 Google Maven 下载 4 个 AAR（`play-services-location 21.0.1`、`play-services-base 18.1.0`、`play-services-basement 18.1.0`、`play-services-tasks 18.0.2`，按 location 21.0.1 的 POM 锁定版本，带 SHA-256 校验），解出 `classes.jar` 到本地 `libs/`（**不进仓库**，构建时下载）。AndroidManifest 里手写了 `com.google.android.gms.version` meta-data（12451000，取自 basement 18.1.0），正常 Gradle 构建会从 AAR 合并进来，手工打包没有这一步。d8 会报几条 androidx 缺失的警告（gms 内部几个用不到的类），不影响出包；表版 APK 因此约 353KB。**笔版不带任何 Play Services 代码**（v1.10 起）：词典笔没有 Play Services，笔版构建时生成一个同接口的 `FusedLocator` 桩（构建期生成、不进仓库，跟 `Flavor.java` 一个套路），真 `FusedLocator.java` 和 gms 的 jar 都不进笔版的编译，Manifest 里的 gms meta-data 也一并去掉，笔版 APK 回到约 77KB。

## 版本

| 版本 | 日期 | 变化 |
| --- | --- | --- |
| v1.0 | 2026-12-04 | 首版：默认站山厦路口，30 秒刷新，可换站 |
| v1.1 | 2026-12-05 | WiFi 定位找最近站，不再写死站名；加「定位」按钮 |
| v1.2 | 2026-12-05 | 默认服务器改成自有 Worker |
| v1.3 | 2026-12-05 | 新图标（蓝巴士笑脸）+ 深蓝顶栏白卡片 UI |
| v1.4 | 2026-12-05 | 图标改纯色极简；自动检测词典笔横屏 / 手表竖屏大字 |
| v1.5 | 2026-12-06 | 改名 Cbus：包名 com.gubhost.cbus，默认服务器改成自有 Worker cbus-api；功能不变 |
| v1.6 | 2026-12-06 | 分两个版本：笔版（com.gubhost.cbus，横屏）与表版（com.gubhost.cbus.watch，竖屏小字）；服务器改自定义域名 cbus.atlus.qzz.io，不再用 workers.dev；v1.5 单版本作废 |
| v1.7 | 2026-12-06 | 手表定位修复：GPS + WiFi 并行、先到先用（之前只等 GPS，室内永远超时）；线路详情改车来了式横向排版（站点沿横线排，车在站上方，点站名改目标站）+「⇄ 换方向」按钮（detail 返回的 reverseDirection）；detail 与 realtime 并行请求；手表版也 30 秒自动刷新；手表排版再小两档（按钮高 dp(36)、字 13sp，车号/路线信息再小一格） |
| v1.8 | 2026-12-06 | 搜索加「按线路」：搜线路号（如 977）按方向列出，点一个进全线，目标站默认首站；定位失败显示具体原因（没给权限 / 设备无定位服务及实际 provider 清单 / 12 秒超时）；定位失败自动用上次站点，不用每次手动搜 |
| v1.9 | 2026-12-06 | 搜索框修好：输入框单独占一整行（之前被两个 88dp 下限的 Button 挤到 0 宽，手表上看不到），白底灰边框，键盘搜索键直搜；所有横排 Button 加 setMinWidth(0)；手表定位改融合定位优先（Play Services Fused Location，墨迹天气同款，室内靠 WiFi 定位），不行再走系统 GPS + WiFi；定位失败且没有上次站点时不再自动跳搜索页，留在主界面显示失败原因 |
| v1.10 | 2026-12-13 | 笔版首测修复（Isaac 在词典笔上试 v1.9：能进去但往下滑不到、根本选不了站点）：笔版排版整体紧凑化——主界面顶栏按钮高 dp(36)、站名 18sp、状态行 12sp 单行，线路行改小；搜索页模式行 dp(32)、输入框与搜索/返回同一行（按钮 setMinWidth(0) 不挤输入框）、提示 11sp 单行、结果行 15sp；线路页顶栏按钮 dp(36)、标题 17sp、到站提示 15sp 单行。固定 chrome 压到屏幕高度约三成，列表拿走剩下的高度。笔版不再带任何 Play Services 代码（构建期生成 FusedLocator 桩，gms jar 和 meta-data 都不进笔版），APK 从 353KB 回到约 77KB；表版不变 |

| v1.11 | 2026-12-13 | 模糊搜索：上游车来了搜索是精确子串匹配，打错字（如「山夏」）什么都搜不到。服务器新增 `/v1/search/fuzzy`（同 `/v1/search` 的 JSON 结构）：精确查询 + 删字变体（关键词逐个删一个字）走上游 searchMore 扩列表（单字「山」的更多站点列表里有山厦路口，普通搜索只回 3 个站且没有它），合并去重后按精确子串 > 字符重合率 > 窗口编辑距离（容错一位）> 共同前缀排序，站点/线路各最多 20 条。App 搜索精确无结果时自动改走模糊，提示「没找到完全匹配的，下面是相近的」，点选行为不变；精确有结果时行为与以前完全一致。实测：「山夏」→ 山厦路口排第 7（两字同音错字和其它「山X」站同分，没有拼音数据排不到第一，但在前排）；「华强背」→ 华强北第 1；「平胡」→ 平湖第 1；「977」→ 977 路第 1 |
| v1.12 | 2026-12-13 | 整屏滚动 + 搜索合并模糊结果（Isaac 真机试 v1.11 反馈：手表版只有一部分能往下滑、搜「丹竹头」出不来丹竹头地铁站）。整屏滚动：主界面/搜索页/线路页整页（顶栏、状态、按钮、结果行）放进一个 ScrollView 一起滑，不再是固定 chrome + 只有 ListView 区域能滑；行数少，列表改成 LinearLayout 直接加行，主界面自动刷新重建行时恢复滚动位置；手表主界面按钮（刷新/定位/换站）挪到线路行上方，不用滑到底。搜索合并：精确结果先显示，随后模糊结果按 sId/lineId 去重追加在「更多相近结果」分隔线后（以前只在精确为空时才走模糊，「丹竹头」精确有 3 个站，模糊里的丹竹头地铁站①②③就永远出不来）；地铁站标「（地铁·无实时）」照常显示，点它弹无实时提示。实测合并：「丹竹头」→ 丹竹头（地铁·无实时）/丹竹头社区/丹竹头立交 + 丹竹头小学/丹竹头地铁站①③② |

每版的构建验证记录见 `logs/`。

## 目录

- `app/` — 源码（MainActivity / LineActivity / SearchActivity / Api / FusedLocator）与 AndroidManifest
- `build.sh` — 手动打包脚本
- `docs/` — 地铁实时数据调研报告（深圳版、扩大范围版、全国版）
- `logs/` — 每次构建、部署的日志

## 注意

- 图标 PNG（`res/mipmap-*`）是 AI 生成的美术资源，不在本仓库里；构建前需自行放入或沿用上一版。
- 签名 keystore 与密码文件绝不进仓库。
