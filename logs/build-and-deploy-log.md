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

## v1.7 — 2026-12-06（手表定位修好 + 车来了式横向排版 + 手表自动刷新）

- versionCode 8，versionName 1.7。Isaac 反馈：服务器在国内环境还是慢；手表定位完全用不了（墨迹天气能正常定位）；线路页想要车来了那样横向排版、点线路换方向；手表排版再小一点、按钮再小一点、车号字再小一格；手表也要 30 秒自动刷新。
- 定位修复（MainActivity.startLocating）：之前手表只等 GPS_PROVIDER 单次更新，室内冷启动基本定不上，12 秒必超时；墨迹天气走网络定位所以室内也快。改成手表 GPS + 网络同时要（requestLocationUpdates 两个都注册），先到的先用；缓存也从两个 provider 各取最近一次、取更新的那个。笔版仍只用网络定位，不动。状态文字改成“正在定位（GPS + WiFi）…”。12 秒超时只作兜底。
- 线路详情改车来了式横向排版（LineActivity 重写）：竖向 ListView 换成 HorizontalScrollView 里一排站点节点，每站是“🚌+车号 / 横线上的圆点 / 站名”三层；车在对应站点的圆点上方；目标站圆点和站名变红加粗；点站名改目标站并只刷新到站时间，横条自动滚动到该站；到站提示保留在顶部（仍用 /v1/lines/realtime 的逻辑）。手表节点宽 dp(56)、站名 12sp、车标 13sp、车号 10sp；笔版节点宽 dp(72)、站名 14sp、车标 16sp、车号 12sp。
- 换方向：先查了 API 再定的方案——`/v1/lines/detail` 返回 `reverseDirection {lineId, startSn, endSn, …}`，实测 977 路正向 0755-09770-0 的反向是 0755-09770-1（开往辅城坳公园总站），反向也指回正向。顶栏加「⇄ 换方向」按钮，只有 detail 返回反向线路时才显示；点后用反向 lineId 重拉 detail，目标站按站名（反向站 sId 与正向相同）在新方向的站点里找，找不到才用 detail 自带的 targetOrder。注意：detail 的 targetOrder 是按查询经纬度算的最近站（实测反向返回 32，而山厦路口在反向是 31 号站），所以不能直接拿它当目标站。
- 请求并行：LineActivity 之前是先拉 detail、等回来再拉 realtime，串行等两次；现在两个同时发，各自回来各自渲染（pending 计数，两个都回才算加载完）。换方向时例外：先只拉 detail，目标站定下来再拉 realtime。MainActivity 与 SearchActivity 每次都只有一个请求，没有可并行的串行对。
- 手表自动刷新：主界面和线路详情页都改成每 30 秒自动刷新，跟笔版一样；只在页面可见时跑（onResume 开始、onPause 停掉）。顺带修了 v1.6 的一个漏：手表主界面「刷新」按钮当时没绑点击事件，点上去没反应。
- 手表排版再小两档（笔版不动）：主界面站名 18sp→16sp、状态 12sp→11sp、三个按钮高 dp(44)→dp(36)、字 16sp→13sp；列表行标题 18sp→15sp、目的地 13sp→11sp、到站（含车号/满载那行）18sp→15sp，行内边距 dp(10,8)→dp(8,6)；LineActivity 标题 16sp→13sp、到站提示 15sp→12sp、顶栏按钮字 14sp→12sp；SearchActivity 输入与结果行 16sp→14sp、按钮 14sp→12sp、提示 12sp→11sp。
- US2 直连方案取消：Isaac 说走 CF、美国那台机子直连不了。本轮没有在 US2 上部署过任何东西，也没有加过任何 DNS 记录（之前只在 VM 里试过一次 SSH，被拒，没登上去），所以没东西要清理；App 服务器仍只走 Cloudflare，默认 https://cbus.atlus.qzz.io，不加直连地址和故障切换。香港部署（HK2）仍是待办：HK2 的 SSH 从本 VM 被出口代理挡住（端口 46911 直接 reset），以后要走他电脑做跳板。
- 笔版 `Cbus-Pen.apk`：包名 com.gubhost.cbus，横屏，73 KB（74,725 字节），SHA-256 `40f6435cd678229ca12f26c499065d8c2f768da9a73c0aab00a8c4e97cffa322`。
- 表版 `Cbus-Watch.apk`：包名 com.gubhost.cbus.watch，竖屏，73 KB（74,725 字节），SHA-256 `26a5fb9d02fc6184ed7761488dca275b2c118b96e16197364b48593f7695bd97`。
- 验证（两个 APK 都过）：badging 包名与版本各对（均为 v8/1.7）；Manifest 方向各对（笔 0=横屏、表 1=竖屏）；zipalign 通过；apksigner verify 通过，证书指纹仍是 7f9657ca…；resources.arsc Stored；dex 含全部类，dex 里只有 cbus.atlus.qzz.io，没有 workers.dev、没有 cbus-direct；dexdump 核对 isWatch()：笔版返回 0、表版返回 1。Flavor.java 构建结束已删，不在仓库里。
- 没验证的：真机未测——手表并行定位室内到底几秒拿到、横向条在 360 圆屏上好不好点、换方向准不准、30 秒自动刷新耗电，都要 Isaac 在表上实测；笔版同理。

## v1.8 — 2026-12-06（按线路搜索 + 定位失败诊断 + 记住上次站点）

- versionCode 9，versionName 1.8。Isaac 反馈：手表定位还是失败，但除了按站名搜公交站，也想按线路搜公交车；且他确认手表设置里 Cbus 的位置权限是开的，所以失败不是权限问题。
- 按线路搜索（SearchActivity）：顶部加「按站名 / 按线路」切换。用的还是同一个 `/v1/search` 接口（不用新接口——先查了上游文档和源码，又对线上服务器实测：`GET /v1/search?city_id=014&keyword=977` 返回 `lines[]`，每条含 name、isSubway 和 directions[]（lineId/startSn/endSn）；977 路两个方向、 B977 各一个方向都对）。按线路时同一线路的两个方向各占一行（“977 路 · 辅城坳公园总站 → 田贝总站”）；点一个方向先拉 `/v1/lines/detail` 拿首站（实测 977 路首站 order=1、sId=0755-7242、辅城坳公园总站、wgsLat/wgsLng 都有）当目标站，再进线路页，进去后点站名可改目标站（v1.7 已有）。地铁线路显示（地铁）且点不了，跟站点搜索一致。
- 定位失败诊断（MainActivity）：失败不再只说一句“请手动选站”，屏幕上直接显示具体原因，分三种——(a) 定位权限没给，(b) 设备无定位服务，并列出当时实际存在的 provider（GPS+网络 / 仅GPS / 仅网络 / 无定位服务），(c) 12 秒超时（同样带 provider 清单，如“定位超时 12 秒（仅GPS）”）。同样的细节写进 Log（Cbus 标签：providers、lastKnown gps/net 有没有缓存、live 回调来自哪个 provider），方便以后查。权限已确认开：Isaac 亲口确认手表设置里 Cbus 位置权限是开的，所以 v1.7 之后仍失败不是权限问题——诊断重点就是 provider 清单和回调；合理怀疑是手表上根本没有 NETWORK_PROVIDER（墨迹天气走的是融合定位服务，不是系统网络定位），等 Isaac 在表上看到“仅GPS”就能证实，下一步再考虑融合定位或被动定位。
- 记住上次站点：每次成功加载站点就保存（stationId、stationName、lat、lng，外加它在第一条线路上的站序 station_order）。定位失败/超时/权限被拒时，有保存的站点就自动加载它，状态栏显示原因+“已用上次站点：山厦路口”，不用每次手动搜；换站按钮照常可用。首次启动没有保存的站点时行为不变（去搜索页）。并行 GPS+WiFi 请求逻辑本身没动。
- 笔版 `Cbus-Pen.apk`：包名 com.gubhost.cbus，横屏，77 KB（78,821 字节），SHA-256 `590389a2581a8bb9fbc967c7a9fd1ef33ee23ce5ea0cff186ee4077428a6be19`。
- 表版 `Cbus-Watch.apk`：包名 com.gubhost.cbus.watch，竖屏，77 KB（78,821 字节），SHA-256 `14ff74a110ee8f3e0f30ea89a8387f13b6737feded6adf05683ee1c8087ad9e5`。
- 验证（两个 APK 都过）：badging 包名与版本各对（均为 v9/1.8）；Manifest 方向各对（笔 0=横屏、表 1=竖屏）；zipalign 通过；apksigner verify 通过，证书指纹仍是 7f9657ca…；resources.arsc Stored；dex 含新代码（“按线路”“已用上次站点”“定位超时”“无定位服务”等字样两个风味都有，日志串 providers=/locate start= 也在），dex 里只有 cbus.atlus.qzz.io，没有 workers.dev；dexdump 核对 isWatch()：笔版返回 0、表版返回 1。Flavor.java 构建结束已删，不在仓库里。
- 没验证的：真机未测——手表上失败时到底显示哪种原因（最关键是看 provider 清单是不是“仅GPS”）、按线路搜进全线是否顺手、上次站点自动加载是否符合预期，都要 Isaac 在表上实测；笔版同理。

## v1.9 — 2026-12-06（搜索框修好 + 手表融合定位 + 定位失败不再自动跳搜索页）

- versionCode 10，versionName 1.9。Isaac 在表上试 v1.8 拍了照片：定位还是没搞到；搜索页“按线路 / 按站名”两个按钮看得到，但搜索框看不到。
- 搜索框根因（SearchActivity）：输入框和“搜索 / 返回”两个 Button 挤在同一横排里。Button 默认 minWidth 是 88dp，两个按钮就 176dp，比手表整行可用宽度（约 157dp，左右各留 dp(24) 之后）还宽，输入框被挤到 0 宽。修法：输入框单独占一整行（白底 + 灰边框 GradientDrawable，看着就是个输入框，最小高 dp(40)，手表提示词缩短成“输入站名 / 输入线路号”），搜索/返回放下一行各占一半；键盘的搜索键（IME_ACTION_SEARCH）直接触发搜索。顺带审计了其余横排按钮：MainActivity 的 styleHeaderBtn 里统一加 setMinWidth(0)（手表两按钮行 + 笔版顶栏四个按钮都走它），LineActivity 顶栏三个按钮（换方向/返回/刷新）和 SearchActivity 的模式切换按钮也各加 setMinWidth(0)。手表各行宽度验算：模式行 2×约 78dp、按钮行 2×约 78dp、输入框整行 157dp，都不超。
- 手表融合定位（MainActivity + 新增 FusedLocator.java，只给手表用，词典笔不走这条路）：v1.8 的系统定位代码本身没问题（两个 provider 各自检查，缺 NETWORK_PROVIDER 也不会拖垮 GPS），所以 v1.8 在表上仍失败只能说明手表上没有可用的网络定位、GPS 室内又锁不上。墨迹天气在同一只表上能定位是走融合定位（Google Play Services），v1.9 照做：先试 FusedLocationProviderClient——getLastLocation（10 分钟内直接用），否则 getCurrentLocation（PRIORITY_HIGH_ACCURACY 单次请求）；拿到就用，状态栏显示来源（“更新于 12:30:45（融合定位）”）。融合不可用（没装/没更新 Play Services、getCurrentLocation 返回空、抛异常）就改走原有系统定位（GPS + WiFi 并行）；融合 12 秒没回来也取消它改走系统定位（再给 12 秒）。所有 gms 调用都包在 try/catch(Throwable) 里，没装 Play Services 时只走 fallback，绝不崩；融合定位的类单独放在 FusedLocator.java，MainActivity 只调它。
- 手工打包接 Play Services：Google Maven 下载 4 个 AAR——play-services-location 21.0.1、play-services-base 18.1.0、play-services-basement 18.1.0、play-services-tasks 18.0.2（按 location 21.0.1 的 POM 锁定：base/basement 18.1.0、tasks 18.0.2；AAR SHA-256 记在 build.sh 里做校验），解出 classes.jar 到本地 `libs/`（不进仓库，首次构建自动下载，`build.sh` 的 ensure_gms_libs）。javac classpath 和 d8 输入都加上这 4 个 jar（笔版也一起编，省得两套编译路径，笔版 APK 因此也变大，功能不变）。AndroidManifest 手写 `com.google.android.gms.version` meta-data（12451000，取自 basement 18.1.0 的 res，正常 Gradle 构建会从 AAR 合并，手工打包没有这一步；缺它时 isGooglePlayServicesAvailable 可能报 SERVICE_INVALID）。d8 报 4 条 androidx 缺失的警告（base/basement 里几个用不到的类要 androidx.core/fragment 做接口方法 desugaring：zao、zam、zzd、SupportErrorDialogFragment），只影响那些类，不影响出包；若以后 d8 因此失败再补 androidx。注意：AAR 的 classes.jar 不要手滑拿错——base 和 basement 的 AAR 文件名只差几个字母，第一次解包时曾把 base 的 jar 当成 basement（case 匹配 `base*` 先命中），javac 报 ConnectionResult 找不到才发现。
- 定位失败不再自动跳搜索页（MainActivity.loadSavedOrSearch）：没有上次站点时，v1.8 是直接跳搜索页，诊断一闪而过看不清；v1.9 留在主界面，站名栏写“定位失败”、状态栏写失败原因，点「换站」再去搜。有上次站点时行为不变（自动加载 + 显示原因）。
- 笔版 `Cbus-Pen.apk`：包名 com.gubhost.cbus，横屏，353 KB（361,445 字节），SHA-256 `9386390ad120748f445a63680d11009d1b7c4c1d280e05fb16bf3a06e41611db`。
- 表版 `Cbus-Watch.apk`：包名 com.gubhost.cbus.watch，竖屏，353 KB（361,445 字节），SHA-256 `75166d98217dc8a62d3162adbbf323cc7742211b2080290d02e15ef62fe29c36`。
- 验证（两个 APK 都过）：badging 包名与版本各对（均为 v10/1.9）；Manifest 方向各对（笔 0=横屏、表 1=竖屏）；zipalign 通过；apksigner verify 通过，证书指纹仍是 7f9657ca…；resources.arsc Stored；dex 含全部新代码（FusedLocator、getCurrentLocation、getFusedLocationProviderClient 在 dex 里；中文串“融合定位”“输入站名”“输入线路号”“已用上次站点”都在），dex 里只有 cbus.atlus.qzz.io，没有 workers.dev、没有 penbus；方法数 6,485，远低于 64K 单 dex 上限；dexdump 核对 isWatch()：笔版返回 0、表版返回 1；Manifest 里 gms.version meta-data = 12451000 已确认。Flavor.java 构建结束已删，不在仓库里。
- 没验证的：真机未测——融合定位在表上到底几秒拿到、如果表上根本没有 Google Play Services（国行 Wear OS 常见）会立刻走 fallback，那定位还是老样子，只能靠记住的上次站点 + 手动搜；搜索框在 360 圆屏上是不是真能看见、键盘搜索键好不好使，都要 Isaac 在表上实测；笔版同理（笔版不走融合定位，行为应与 v1.8 一致）。

## v1.10 — 2026-12-13（笔版首测修复：紧凑排版 + 笔版不带 Play Services 代码）

- versionCode 11，versionName 1.10。Isaac 在词典笔（小天才 Q5 Pro，Android 7 横屏）上第一次真机试笔版 v1.9：能进去，但“往下滑不到，根本就选择不了站点”。这是笔版的首次真机测试（之前所有真机反馈都来自手表）。判断：笔版各页把高大的固定行（主界面顶栏四个默认高度 Button + 22sp 站名 + 状态行；搜索页模式行 + 输入行 + 按钮行 + 提示）叠在 weight-1 的 ListView 上面，词典笔横屏高度本来就矮（若系统报的 density 偏高，dp 高度还会更大），列表区被挤成一条缝，滑不动也点不中。
- 笔版排版紧凑化（只动笔版，表版尺寸/行为不变；按最少约 240dp 高设计，固定 chrome 压到约三成，列表拿走剩下的高度）：
  - 主界面（MainActivity.buildPenUI）：root 内边距改 dp(8,4)；顶栏内边距 dp(8,2)、垂直居中，站名 22sp→18sp 单行省略，四个按钮字 14sp、高 dp(36)（setMinWidth(0) 本来就有）；状态行 13sp→12sp 单行省略；列表分隔线 dp(8)→dp(4)。固定 chrome 约 63dp（240dp 的约 26%），列表区约 177dp。线路行也改小：内边距 dp(10,6)，线路号 24sp→20sp、目的地 14sp→12sp 单行、到站 20sp→18sp、副行 13sp→12sp 单行，行高约 51dp，列表区能看到 3 行多。
  - 搜索页（SearchActivity 笔版）：root 内边距 dp(8,2)；模式切换按钮高 dp(32)、字 14sp；输入框与搜索/返回改同一行（笔版横屏宽度够：输入框 weight 1 白底灰边框、高 dp(36)、字 15sp，两个按钮高 dp(36)、字 14sp、setMinWidth(0)，输入框不会被挤没——v1.9 手表上输入框单独一行是为圆屏宽度，笔版没这个约束，合并成一行省出一整行高度）；提示 13sp→11sp 单行省略；结果行 17sp→15sp、内边距 dp(10,6)，行高约 30dp。固定 chrome 约 86dp（240dp 的约 36%），结果列表约 154dp，能看到约 5 行。
  - 线路页（LineActivity 笔版）：root 内边距 dp(8,4)；顶栏内边距 dp(8,2)、垂直居中，标题 20sp→17sp，三个按钮（换方向/返回/刷新）字 14sp、高 dp(36)；到站提示 17sp→15sp 单行省略；底部提示 13sp→11sp 单行；横向条车标区高 dp(36)→dp(32)、车标 16sp→14sp、站名 14sp→13sp。固定 chrome 约 81dp，线路条内容约 90dp，240dp 里装得下。
- 笔版不带任何 Play Services 代码：v1.9 为了省两套编译路径，把 gms 类一起编进了笔版（笔版 APK 77KB→353KB），但词典笔没有 Play Services、笔版也从不走融合定位，纯属白占。v1.10 起 build.sh 给笔版在 build-out 的 gen 目录里生成一个同接口的 FusedLocator 桩（Callback 接口、构造器、tryLocate 直接返回 false、cancel 空实现，零 gms 引用；构建期生成、不进仓库，跟 Flavor.java 一个套路，桩也不碰源码树），真 FusedLocator.java 从笔版 sources 里排除，gms 的 4 个 jar 不进笔版 javac/d8（ensure_gms_libs 只在编表版时调用，编笔版不用下载任何东西），笔版 Manifest 里的 com.google.android.gms.version meta-data（连同它上面那段注释）由 sed 一并去掉。表版构建路径不变（真 FusedLocator + gms jar + meta-data 都在）。
- 笔版 `Cbus-Pen.apk`：包名 com.gubhost.cbus，横屏，77 KB（78,821 字节），SHA-256 `9214ea9aa6e0a4e956388501ebf289b5f4bb782505b40a32fc539c94bed9c2ef`。
- 表版 `Cbus-Watch.apk`：包名 com.gubhost.cbus.watch，竖屏，353 KB（361,445 字节），SHA-256 `e8a67cf099eca244d79068d966fa57e47a2a93d6a49d02bf6b4c4a1634d854bb`。
- 验证（两个 APK 都过）：badging 包名与版本各对（均为 v11/1.10）；Manifest 方向各对（笔 0=横屏、表 1=竖屏）；zipalign 通过；apksigner verify 通过，证书指纹仍是 7f9657ca…；resources.arsc Stored；笔版 dex 里 com.google.android.gms 引用为 0（dexdump 和 strings 两种查法都是 0），只有 FusedLocator 桩类；笔版 Manifest 里没有 gms meta-data（aapt2 dump xmltree 查过），表版 meta-data 还在；表版 dex 里融合定位类都在（FusedLocationProviderClient、getFusedLocationProviderClient）；两个 dex 里都只有 cbus.atlus.qzz.io，没有 workers.dev；dexdump 核对 isWatch()：笔版返回 0、表版返回 1。Flavor.java 构建结束已删，笔版桩只在 build-out 里，都不在仓库里；仓库副本（cbus-github）与源码逐个 diff 一致，无 libs/。
- 没验证的：笔版紧凑排版在 Q5 Pro 真机上到底能不能滑、能不能选站，要 Isaac 再试——240dp 是按最矮情况估的高度预算，笔上实际 density 和可用高度没实测过；如果还是挤，下一步要拿到笔的实际分辨率/density 再算。表版这轮只动了笔版分支的代码路径（表版尺寸/行为按设计不变），但没在表上回归实测。

## v1.11 — 2026-12-13（模糊搜索）

- versionCode 12，versionName 1.11。Isaac 要求加模糊搜索。先实测确认问题：线上 `/v1/search?city_id=014&keyword=山厦` 回山厦路口/山厦新村/平湖山厦村，打错字 `keyword=山夏` 站点线路全空——上游车来了 nSearch 是精确子串匹配，且结果被截断排名（单字「山」普通搜索只回 3 个站：山咀头/山水居/山海湾，没有山厦路口），所以客户端拼单字查询做模糊不可靠，模糊做在服务器端。
- 服务器现状摸清：Worker `cbus-api`（uymmers 账号，自定义域名 cbus.atlus.qzz.io）源码在 `~/workspace/proactivity/cbus-api/worker-src/`（不在本仓库里），`/v1/search` 是实时调上游车来了 `nSearch.action` 再整形，Worker 里没有深圳站点/线路数据集（只有 `data/cities.json` 城市表），没法本地扫全量站名做模糊。替代方案（服务端变体扇出）：新增 `GET /v1/search/fuzzy?city_id=014&keyword=...`，返回与 `/v1/search` 相同结构（highlightKey/lines/stations/pois，外加 `fuzzy:true` 标记），App 解析不用改。做法：精确关键词走 fetchSearch；删字变体（关键词逐个删一个字，1 字关键词用它本身；最多 8 个变体位置）走上游 searchMore——type=2 更多站点（单字「山」回 30 个站，山厦路口在第 7；普通搜索只有 3 个且没有它）、type=1 更多线路（「97」回 977/978/B977 等）；全部并行（Promise.allSettled，单个变体失败不拖垮整体，全失败才报错），合并按 sId/lineNo 去重后打分排序：精确子串最优先（前缀匹配、短名加分），其次字符重合率（关键词字符在站名中出现的比例），其次窗口编辑距离（关键词与站名同长窗口的最小编辑距离，容错一位：山夏 vs 山厦 = 1），再次共同前缀长度，上游原始顺序做 tie-break；站点/线路各截断 20 条。改动文件：worker-src 的 `src/tools/search.ts`（新增 fetchSearchFuzzy）、`worker/index.ts`（新增路由，旧端点未动）、`src/api/handlers.ts`（端点索引加一行）。
- 部署：`tsc -p worker/tsconfig.json` 通过；wrangler dry-run 打包 bundle 257,958 字节；经 Cloudflare API（custom.cloudflare 连接器 surrogate）PUT 部署，metadata 带 compatibility_date 2026-09-01、compatibility_flags [nodejs_compat, brotli_content_encoding]（代码用 node:crypto 解上游响应，缺 nodejs_compat 会挂）、DATA_BASE_URL plain_text 绑定（与旧版一致）、observability 开。Worker 版本：部署前 version 1 `9f8a4eb5-c3c1-4e7b-8af3-8076ec436fd7`（2026-12-05），部署后 version 2 `467996a8-230d-46d8-bacb-cca6435b43ce`（2026-12-13T02:39:36Z，deployment `24c29bbb-ea1d-494e-b49b-a5750b6e7142`，100% 流量）；回滚就是把流量切回 version 1。自定义域名绑定未动，cbus.atlus.qzz.io 照常服务。
- 线上验证（部署后实测）：`/v1/health` ok；`/v1/search?keyword=山厦` 仍回山厦路口/山厦新村/平湖山厦村（旧端点未受影响）；`/v1/search/fuzzy?keyword=山夏` 回 20 个站，山厦路口（0755-2109）排第 7、山厦新村第 8；`/v1/search/fuzzy?keyword=977` 线路第 1 是 977（两方向 0755-09770-0 辅城坳公园总站→田贝总站 / -1 反向），其次 B977、97、978；`/v1/search/fuzzy?keyword=华强背` 华强北第 1；`keyword=平胡` 平湖第 1；`keyword=997` 977 路排线路第 5（名字含 997 子串的定制线排前面）；`/v1/stops/nearby`（山厦路口附近坐标）正常回附近站。模糊请求从 VM 实测约 3.1 秒（5 个上游请求并行），只在精确无结果时才走。
- App 改动（SearchActivity，两个风味共用）：搜索先走精确 `/v1/search`；当前模式下结果为空（按站名无 stations / 按线路无 lines）时自动改走 `/v1/search/fuzzy` 同关键词，提示先变「没找到完全匹配的，正在找相近的…」，有结果后提示「没找到完全匹配的，下面是相近的（N 个站点/方向）」；模糊也为空或失败就显示原来的没找到提示。精确有结果时行为与 v1.10 完全一致。点选模糊结果与精确结果走同一套逻辑（站点设为我的站点、线路方向进线路页）。顺带把搜索模式在发起时捕获（searchMode），中途切模式不会串结果；Api 的 User-Agent 更新为 Cbus/1.11。
- 笔版 `Cbus-Pen.apk`：包名 com.gubhost.cbus，横屏，77 KB（78,821 字节），SHA-256 `ffe33ae60d378ca8362016e3c79acae82fd78b554b02a2fb4c0b88f020c680f0`。
- 表版 `Cbus-Watch.apk`：包名 com.gubhost.cbus.watch，竖屏，353 KB（361,445 字节），SHA-256 `fb3813b23d8ef8ed84c571a5151db8b6c1df5b14bac5362a3e39afcbe9b24ab2`。
- 验证（两个 APK 都过）：badging 包名与版本各对（均为 v12/1.11）；zipalign 通过；apksigner verify 通过，证书 SHA-256 指纹仍是 7f9657ca…（全值 7f9657ca2b484fefc72ba90a791c4316cedecd8f67fdd969de942e44763ae7b5）；resources.arsc Stored；笔版 dex 里 com.google.android.gms 引用为 0、表版融合定位类都在；两个 dex 里都有 `/v1/search/fuzzy` 路径和「没找到完全匹配的，下面是相近的」提示串，没有 workers.dev；dexdump 核对 isWatch()：笔版返回 0、表版返回 1。仓库副本（cbus-github）Java/Manifest/build.sh 与源码逐个 diff 一致。
- 诚实限制：两字同音错字（山夏→山厦）和其它同首字站（山咀头、山水居…）同分，上游没有拼音数据，山厦路口排第 7 而不是第 1，要往下滑一点才能点到；三字以上错字（如华强背、平胡）能排第一。模糊依赖上游 searchMore 的扩列表，变体词在上游扩列表里也找不到的站（如生僻字站名）仍然找不到。真机未测：笔/表上打错字后自动模糊的提示和点选要 Isaac 实测；模糊请求要多等约几秒（上游扇出），他家 WiFi 下的实际耗时未知。

## v1.12 — 2026-12-13（整屏滚动 + 搜索合并模糊结果）

- versionCode 13，versionName 1.12。Isaac 真机试 v1.11 反馈两条：「手表版的界面也是只有一部分可以往下滑，不能整个往下滑，还有搜丹竹头不能出现丹竹头地铁站」（「也是」指词典笔同样）。
- 问题一根因（代码层面）：三个页面都是固定 chrome（顶栏/状态/按钮/输入行）+ weight-1 的 ListView/横向条，只有列表区能滑；小屏上固定区吃掉大半高度，列表区只剩一条缝，看起来就是「只有一部分能滑」。
- 整屏滚动修法（MainActivity/SearchActivity/LineActivity，两风味共用）：整页内容放进一个 ScrollView（fillViewport）一起滑；结果/线路行数少（≤约 40），去掉 ListView，改 LinearLayout rowsBox 直接加行、行自带点击监听。主界面 30 秒自动刷新重建行时先记 scrollY、重建后 post 恢复，不跳位置。手表主界面顺带把刷新/定位/换站按钮挪到线路行上方（以前在列表下方，整屏滚动后要滑到底才够得着）；圆屏左右 dp(24) 内边距、小字号不变，笔版 v1.10 紧凑比例不变。搜索页输入框在滚动区内，点它键盘照常弹（Manifest 未设 windowSoftInputMode，系统默认 adjustResize 类行为）。线路页横向条给固定高（表 dp(104)/笔 dp(110)，节点内容约 90dp），横向滑动看全线不变；在横向条上竖滑可能被横向条吃掉手势，页内其它区域竖滑正常。
- 问题二根因：v1.11 只在精确搜索为空时才调用 `/v1/search/fuzzy`。线上实测 `keyword=丹竹头` 精确回 3 个站（丹竹头 isSubway=true、丹竹头社区、丹竹头立交），不为空，所以模糊永不触发，模糊结果里的丹竹头地铁站①②③（公交站）永远出不来。地铁站本身在旧代码里没有被过滤（标「（地铁站）」显示），问题纯粹是模糊不触发。
- 搜索合并修法（SearchActivity）：两段式——精确结果一回来先显示，随后每次搜索都再发模糊请求，模糊结果与已显示结果去重（站点按 sId、线路方向按 lineId）后追加；精确有结果时追加部分上方加「—— 更多相近结果 ——」分隔行，精确为空时保持 v1.11 的「没找到完全匹配的，下面是相近的」提示。地铁站/地铁线标签改「（地铁·无实时）」，照常显示，点它弹原有「地铁暂无实时到站数据，选不了」提示；公交站正常可选。加 searchSeq 序号防旧搜索回调串进新搜索/切模式后的页面。Api 的 User-Agent 更新为 Cbus/1.12。
- 线上合并验证（curl 拉精确+模糊两份 JSON，按 App 同一去重逻辑在本地模拟）：「丹竹头」按站名 → 精确 丹竹头（地铁·无实时）/丹竹头社区/丹竹头立交，追加 丹竹头小学/丹竹头地铁站①/③/②，验收集合齐全；「山夏」精确为空 → 模糊 20 站（山厦路口第 7，与 v1.11 一致）；「977」按线路 → 精确 977 两方向 + B977，追加 97/978/979 等方向。
- 笔版 `Cbus-Pen.apk`：包名 com.gubhost.cbus，横屏，78,821 字节，SHA-256 `bc9eb8f9ae8c2af25f778caee8196f2dfcc09d8c478621d69301828d3c6f2bef`。
- 表版 `Cbus-Watch.apk`：包名 com.gubhost.cbus.watch，竖屏，361,445 字节，SHA-256 `9d1f673dace728023a65e0d40c0ee2b91ddd6d9afadf72d043597208f015755a`。
- 验证（两个 APK 都过）：badging 包名与版本各对（均为 v13/1.12）；zipalign 通过；apksigner verify 通过，证书 SHA-256 指纹仍是 7f9657ca…；resources.arsc Stored；笔版 dex 里 com.google.android.gms 引用为 0，表版融合定位类都在（FusedLocationProviderClient 在 dex 里）；两个 dex 里都有 `/v1/search/fuzzy`、「更多相近结果」、「地铁·无实时」，没有 workers.dev；dexdump 核对 isWatch()：笔版返回 0、表版返回 1。仓库副本（cbus-github）Java/Manifest/build.sh 与源码逐个 diff 一致。
- 诚实限制：真机未测——整屏滚动的手感、搜索页键盘弹出时输入框位置、线路页横向条上竖滑，都要 Isaac 在表/笔上实测。每次搜索多发一次模糊请求（约几秒），精确结果先出、相近结果后追加，列表会多出一截；按线路搜热门号（如 977）追加方向可达约 30 个，要往下滑。模糊追加失败时静默保留精确结果，不报错。

## 地铁实时调研

- 2026-12-05：深圳版深研，结论是无公开实时接口，唯一真实时在官方小程序/App，无公开 API。见 `docs/metro-realtime-shenzhen-20261205.md`
- 2026-12-06 00:22：扩大范围版，全球两个 GTFS 目录直接查过，深圳地铁均为空；上海 MaaS 是唯一真实的城市级地铁 ETA 开放平台，但只限上海。见 `docs/metro-realtime-expanded-20261206.md`
- 2026-12-06 02:16：全国版完成，45 个地铁城市 0 个有公开实时源，结论与深圳版一致。见 `docs/metro-realtime-nationwide-20261206.md`；页面「深圳地铁实时数据方法」顶部已加全国版/只看深圳切换
