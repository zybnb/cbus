# 构建与部署日志

每一次构建、每一次部署的记录。APK 二进制不在仓库里（GitHub 连接器只推文本文件），每条记录附 SHA-256 以便核对本地文件。

## v1.0 — 2026-12-04

- 包名 com.gubhost.cbus，versionCode 1，minSdk 21 / targetSdk 25
- 21 KB，SHA-256 `30f02a6607941c41d35ff6701c57660c63ffcf9dc30072d45d97dac32c8df335`
- 签名：专用 keystore `signing/cbus.jks`，证书 SHA-256 `7f9657ca2b484fefc72ba90a791c4316cedecd8f67fdd969de942e44763ae7b5`
- 验证：aapt2 badging、zipalign、apksigner verify、resources.arsc 未压缩存放、dex 含 4 个类，全过；未在真笔上跑过
- 内容：默认站山厦路口（0755-2109），30 秒自动刷新，可搜站换站；默认服务器第三方 `https://ts-api.tundrey.com`

## v1.1 — 2026-12-05

- versionCode 2，25 KB，SHA-256 `e3794a0128ca090ba63aaa551d499350babc9883e77220ba9242e27d1cf35c2f`
- 改用 WiFi 定位（NETWORK_PROVIDER，要粗略位置权限）：打开自动取最近一站，顶部「定位」按钮可重新定位；定位失败/超时（12 秒）或系统无网络定位服务时提示手动选站；保存的只是上次定位结果，不再写死站名
- 其余与 v1.0 相同，签名指纹不变

## Worker 部署 — 2026-12-05 20:33

- chelaile-api-server v2.0.0 部署为自有 Cloudflare Worker `cbus-api`（uymmers 账号 33d1c223…），地址 https://cbus-api.uymmers.workers.dev
- 打包 247.87 KiB，compatibility_date 2026-09-01，DATA_BASE_URL 指 jsDelivr 城市数据集
- 插曲：API 上传的脚本默认 workers.dev 路由是关的（404 error 1042），开了 subdomain 才生效，约 20 秒后通
- 验证：`GET /v1/health` 返回 ok；附近站点查询在用户当前位置附近最近站是良白路口 62 米，M154/M261/M498/M573 实时在跑

## v1.2 — 2026-12-05

- versionCode 3，25 KB，SHA-256 `46de035979f73928a6bd95a9a71c062b4b0e0e640e4c0e7e18c8fd5090cc07da`
- 默认服务器改成自有 Worker，不再依赖第三方 ts-api.tundrey.com

## v1.3 — 2026-12-05

- versionCode 4，77 KB，SHA-256 `0f80a789fa72f8126f54d4d32fe0b001b71dfe6ba19228bf1431649f70d552bc`
- 新图标：AI 画的蓝巴士笑脸（橙底圆角，mipmap 48–192 五档）；UI 改成深蓝顶栏（白字站名）+ 白卡片列表，左侧线路号大蓝字、右侧到站时间大蓝字
- 验证：badging 显示 icon 正常、zipalign/签名（同指纹）/arsc stored/dex 全过

## v1.4 — 2026-12-05

- versionCode 5，69 KB，SHA-256 `833371937156e3ee9f23ca4489ddee845732a327c520af5fd19b5ca245951436`
- 图标改纯色深蓝底 + 白色极简巴士剪影（无阴影无文字，mipmap 五档已替换）
- 自动检测设备：圆屏或最小宽度 <240dp 视为手表——词典笔保持横屏卡片 UI（30 秒自动刷新、WiFi 定位）；手表（TicWatch C2）切竖屏大字 UI（站名 24sp、线路 24sp、到站 22sp，大按钮刷新/定位/换站），定位优先手表自带 GPS、WiFi 兜底，取消自动刷新改手动；manifest 固定横屏已去掉，方向由代码按设备定
- 构建时修过一个小问题：重构时误删了 `locating` 字段，编译报 6 个错，补回后通过
- 验证：编译/zipalign/签名（同指纹）/arsc stored/dex 全过；手表与笔的真机效果均未实测

## v1.5 — 2026-12-06（改名 Cbus）

- versionCode 6，versionName 1.5，69 KB（70,629 字节），SHA-256 `2471332a77da36ab6f4dcbcc548d43edf38a3a7011b81633d0e3ea11df230b3c`
- 改名：Isaac 说不要 penbus 这个名字。仓库 zybnb/penbus → zybnb/cbus；包名 com.gubhost.penbus → com.gubhost.cbus；源码、Manifest、build.sh、README、日志里所有 penbus/PenBus 字样全改成 cbus/Cbus；keystore 文件改名 signing/cbus.jks（密钥本身没动）；图标源文件改名；中文名「笔上公交」和应用显示名不变。注：v1.0–v1.4 发布时还叫 PenBus，日志里旧条目随改名统一写成了 Cbus。
- Worker 改名：chelaile-api-server 同一份代码重新部署为新 Worker `cbus-api`（同 uymmers 账号，bundle 246,066 字节，compatibility_date 2026-09-01，DATA_BASE_URL 仍指 jsDelivr 城市数据集）；同样要开 workers.dev 路由（subdomain enabled）才通；验证：`GET /v1/health` 返回 ok（chelaile-api v2.0.0），附近站点查询回山厦路口 191 米（凌晨 02:34，非运营时段故无在途车辆，数据结构正常）。App 默认服务器改成 https://cbus-api.uymmers.workers.dev，User-Agent 改成 Cbus/1.5。旧 Worker `penbus-api` 已删除（API 查不到，旧地址回 404）。
- 构建注意：只改 build.sh 的 --version-code/--version-name 不生效——Manifest 里写死的 versionCode/versionName 会盖过 aapt2 参数；两边都要改成 6/1.5。
- 验证：badging 包名 com.gubhost.cbus / versionCode 6 / versionName 1.5；zipalign 通过；apksigner verify 通过，证书 SHA-256 指纹仍是 7f9657ca…（签名未变，但包名变了，装过 v1.4 的要先卸载再装，不能覆盖）；resources.arsc Stored；dex 含全部类（Api/LineActivity/MainActivity/SearchActivity/R），dex 里无 penbus 字样；真机效果未实测

## v1.6 — 2026-12-06（分两个版本 + 自定义域名）

- versionCode 7，versionName 1.6。Isaac 在 TicWatch C2 真机上试了 v1.5，两个问题：手表界面太大（站名被圆屏边切掉、三个按钮巨大），手表连不上 workers.dev 域名（`failed to connect to cbus-api.uymmers.workers.dev … after 10000ms`）。他决定：两个版本分开开发，不再一个 App 自动检测。
- 自定义域名：`cbus.atlus.qzz.io` 绑定到 Worker `cbus-api`（同 uymmers 账号，atlus.qzz.io zone；PUT /accounts/…/workers/domains，证书已签发）。验证：`GET https://cbus.atlus.qzz.io/v1/health` 返回 ok（chelaile-api v2.0.0）；附近站点查询回山厦路口 191 米、线路正常。App 默认地址改成 https://cbus.atlus.qzz.io，User-Agent 改成 Cbus/1.6。Worker 代码没动，旧的 workers.dev 地址还留着备用。注意：自定义域名同样走 Cloudflare 边缘，如果他家 WiFi 是整个 Cloudflare 都不通，换域名也救不了——这次修的是 workers.dev 域名本身不通的问题。
- 两个风味，同一份源码：`build.sh [pen|watch|all]`，默认 all。构建期生成 `Flavor.java`（`public static final boolean WATCH`），三个 Activity 的 isWatch() 直接返回它，不再按圆屏/宽度检测；构建结束即删，不进仓库。Manifest 里 Activity 全改成全限定名（com.gubhost.cbus.MainActivity 等），这样表版包名改成 com.gubhost.cbus.watch 也不影响类查找；风味 Manifest 由 build.sh 用 sed 从基础 Manifest 生成（改包名 + 方向）。
- 笔版 `Cbus-Pen.apk`：包名 com.gubhost.cbus，横屏（Manifest screenOrientation=0），WiFi 定位，30 秒自动刷新，保留「服务器」设置。73 KB（74,725 字节），SHA-256 `0d7b4ea9a1b437d7e1e52d29a04538208a644e17229cc1f8866d992831a0e105`。
- 表版 `Cbus-Watch.apk`：包名 com.gubhost.cbus.watch，竖屏（screenOrientation=1），GPS 优先、WiFi 兜底，手动刷新，无「服务器」入口。73 KB（74,725 字节），SHA-256 `4dbce51ac984327e87e504bcecf475747fc9e6c9ee9ad301c975bc38faeb7867`。
- 手表界面改小（只改手表走的那套 UI，笔版不动）：主界面左右留白 dp(24)（圆屏安全边距）、站名 24sp→18sp 单行省略居中、状态 14sp→12sp 单行省略居中、按钮高 dp(56)→dp(44) 字 16sp、列表行标题 24sp→18sp / 目的地 15sp→13sp / 到站 22sp→18sp；LineActivity 标题 20sp→16sp 单行省略、行 20sp→16sp、到站提示 17sp→15sp、返回/刷新按钮字 14sp；SearchActivity 同样按手表尺寸改小（输入 16sp、结果行 16sp、按钮字 14sp）。失败提示手表上只显示一句短话（如“搜索失败，请检查网络”），完整异常只写进日志，不再整串打在屏幕上。
- 验证（两个 APK 都过）：badging 包名与版本各对（笔 com.gubhost.cbus / 表 com.gubhost.cbus.watch，均为 v7/1.6）；Manifest 里方向各对（笔 0=横屏、表 1=竖屏）；zipalign 通过；apksigner verify 通过，证书指纹仍是 7f9657ca…；resources.arsc Stored；dex 含全部类（Api/LineActivity/MainActivity/SearchActivity/R/Flavor），dex 里无 penbus、workers.dev 字样，默认地址是 cbus.atlus.qzz.io；dexdump 核对 isWatch()：笔版返回 0、表版返回 1，两个风味确实不一样。旧的单文件 Cbus.apk（v1.5）已删。
- v1.5 作废：手表上装过 v1.5 的先卸载再装表版（包名变了）；笔上没装过 v1.5 的直接装笔版。

## 地铁实时调研

- 2026-12-05：深圳版深研，结论是无公开实时接口，唯一真实时在官方小程序/App，无公开 API。见 `docs/metro-realtime-shenzhen-20261205.md`
- 2026-12-06 00:22：扩大范围版，全球两个 GTFS 目录直接查过，深圳地铁均为空；上海 MaaS 是唯一真实的城市级地铁 ETA 开放平台，但只限上海。见 `docs/metro-realtime-expanded-20261206.md`
- 2026-12-06 02:16：全国版完成，45 个地铁城市 0 个有公开实时源，结论与深圳版一致。见 `docs/metro-realtime-nationwide-20261206.md`；页面「深圳地铁实时数据方法」顶部已加全国版/只看深圳切换
