# Cbus 笔上公交

深圳公交实时到站，给一台只有 WiFi、没有 GPS 的词典笔（小天才 Q5 Pro，Android 7）做的纯 Java 小应用。打开自动用 WiFi 定位找最近的公交站，显示每条线路的下一班车到站时间、距离、拥挤度和车牌，30 秒自动刷新。点一条线路进去能看到全线站点和每辆车的位置。

同一份代码也适配手表：启动时自动检测，圆屏或最小宽度小于 240dp 就切竖屏大字界面（TicWatch C2），定位优先用手表自带 GPS，取消自动刷新改手动，省电。

地铁暂无实时数据：深圳地铁没有公开的实时接口（见 `docs/` 里的调研），App 里地铁站只提示不可选。

## 安装

- 词典笔 / 安卓手机：装最新版 `Cbus.apk`（见 Releases 或向作者索取），覆盖安装即可，签名不变。
- 手表（TicWatch C2）：手表连 WiFi，`adb connect 手表IP:5555`（Wear OS 2 不用配对码），再 `adb install Cbus.apk`。

## 数据来源

深圳公交实时走[车来了](https://github.com/Justintunsday/chelaile-api-server)开源封装，自有 Cloudflare Worker 提供服务：

- Worker：`cbus-api`，https://cbus-api.uymmers.workers.dev
- 城市：深圳 cityId `014`
- App 内「服务器」可改地址；默认就是自有 Worker。

## 构建

纯手动打包，不用 Android Studio（见 `build.sh`：aapt2 → javac → d8 → zipalign → apksigner）。签名用专用 keystore（`signing/cbus.jks`，**不在本仓库里**，密码文件也不在），证书 SHA-256 指纹 `7f9657ca…`，后续版本必须用同一 keystore 才能覆盖安装。

## 版本

| 版本 | 日期 | 变化 |
| --- | --- | --- |
| v1.0 | 2026-12-04 | 首版：默认站山厦路口，30 秒刷新，可换站 |
| v1.1 | 2026-12-05 | WiFi 定位找最近站，不再写死站名；加「定位」按钮 |
| v1.2 | 2026-12-05 | 默认服务器改成自有 Worker |
| v1.3 | 2026-12-05 | 新图标（蓝巴士笑脸）+ 深蓝顶栏白卡片 UI |
| v1.4 | 2026-12-05 | 图标改纯色极简；自动检测词典笔横屏 / 手表竖屏大字 |
| v1.5 | 2026-12-06 | 改名 Cbus：包名 com.gubhost.cbus，默认服务器改成自有 Worker cbus-api；功能不变 |

每版的构建验证记录见 `logs/`。

## 目录

- `app/` — 源码（MainActivity / LineActivity / SearchActivity / Api）与 AndroidManifest
- `build.sh` — 手动打包脚本
- `docs/` — 地铁实时数据调研报告（深圳版、扩大范围版、全国版）
- `logs/` — 每次构建、部署的日志

## 注意

- 图标 PNG（`res/mipmap-*`）是 AI 生成的美术资源，不在本仓库里；构建前需自行放入或沿用上一版。
- 签名 keystore 与密码文件绝不进仓库。
