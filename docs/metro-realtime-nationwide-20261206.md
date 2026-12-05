# Nationwide China Metro Realtime Data Sources — Research Report

Researched 2026-12-06. All "verified live" items were read in the research browser or the web index on that date; index-only items are flagged.

## Summary

**Bottom line: there is no public, nationwide, realtime metro feed for mainland China that a small personal app can use. The live data exists — inside official operator apps and inside Amap/Baidu Maps — but it is not exposed as a public API for any mainland city.**

- **Zero mainland-China metro feeds in the GTFS catalogues.** Mobility Database search for "China" (verified live, 2026-12-06) returns 9 feeds: a Laos–China intercity railway schedule, Hong Kong schedule feeds, bikeshare, and Taiwan bus feeds — no mainland metro, no mainland GTFS-Realtime at all. Transitland lists 3 "China" operators, all heuristic mis-matches (Hong Kong bus operators mapped to Shenzhen; a US tribe mapped to Shaanxi).
- **Only one genuine official metro-ETA API exists: Shanghai MaaS** (`apigtw.shmaas.net`, docs at `open-web.shmaas.cn`). Shanghai-only, commercial (email `databd@shmaas.cn`, merchant ID + salt, signed requests), metro function returns interval/next-arrival — not train positions, no crowding field shown. Not usable by a hobby app without a business deal.
- **The only usable programmatic realtime source is Chelaile (车来了) via an unofficial open-source wrapper — and it is bus-only for live data.** Its API returns live bus positions, ETAs and crowding in 300+ cities with no key, but metro lines explicitly return empty; metro appears only as a line name at a stop and as schedule-based segments in route planning.
- **For a human user, Amap (Gaode) and Baidu Maps apps show live metro arrivals (and crowding in Baidu's case) across most metro cities**, and Apple Maps in China rides on Amap's backend. But their public developer APIs offer only schedule-based transit routing — no live metro endpoint.
- **Every operator's own app** (Beijing 亿通行, Shanghai Metro大都会, Guangzhou Metro, Shenzhen Metro, Chengdu Metro, etc.) shows live arrivals/positions/crowding in-app, with no public API. This matches the earlier Shenzhen-only finding and generalises to the whole country.
- **Static data is plentiful** (MetroMan 53 cities, 8684 35 cities, Amap transit API, CPTOND-2025 academic dataset covering 46 metro cities) — useful for maps, routes, fares and timetables, but none of it is live.

## Findings

### 1. Per-city table — public realtime metro source status

Line counts are from The Metro Map (https://themetromap.com/china, read 2026-12-06: 45 networks, 322 lines, 6,432 stations). Other sources count differently (e.g. Wikipedia lists Beijing as 30 lines / 541 stations and Shanghai as 19 lines / 506 stations, counting extensions and interchanges differently); treat line counts as approximate.

Status key:
- **A — Official-app-only (live in-app verified):** live arrivals/position/crowding confirmed in the operator's own app from a named source; no public API.
- **B — Official-app-only (not individually verified):** city has an official metro app and travel guides report live in-app data, but this research did not individually verify the in-app live feature for that city; no public API found for any city.
- **C — Nothing found:** no realtime source of any kind found; only static maps/timetables (MetroMan / 8684 / Amap / Baidu).

| City | Lines | Status | Note |
|---|---|---|---|
| Beijing | 27 | A | 亿通行 app: realtime arrival + crowding (guides); Beijing MaaS shares 4 categories / 14 data items with Amap/Baidu — no public developer API |
| Shanghai | 19 | A | Metro大都会: realtime crowding index, arrival reminders; plus Shanghai MaaS commercial API (only official metro-ETA API found anywhere) and shmetro.com status-only endpoints |
| Guangzhou | 19 | A | 广州地铁 app v6.3.26: realtime train position, arrival countdown, carriage crowding — in-app only |
| Shenzhen | 17 | A | Prior Shenzhen-only research: no public feed; live data only in operator mini-program/app and map apps |
| Chengdu | 16 | A | 成都地铁 app: realtime train position, crowding/heat map, station flow-limit info — in-app only |
| Wuhan | 13 | B | Official 武汉地铁 app; live in-app reported in guides |
| Nanjing | 15 | B | Official 南京地铁 app; live in-app reported in guides |
| Hangzhou | 12 | B | Official 杭州地铁 app; City Brain exists but no public metro API found |
| Chongqing | 10 | B | Official 重庆轨道交通 app |
| Xi'an | 12 | B | Official 西安地铁 app |
| Tianjin | 13 | B | Official app; Chelaile/掌上公交 list Tianjin for metro line lookup (static) |
| Suzhou | 9 | B | Official app reported in guides |
| Zhengzhou | 13 | C | No live source found; static only |
| Changsha | 6 | C | No live source found; static only |
| Ningbo | 9 | C | No live source found; static only |
| Qingdao | 8 | C | No live source found; static only |
| Dalian | 6 | C | No live source found (大连地铁e出行 app advertises "列车动态" but not verified; treat as unverified) |
| Shenyang | 6 | C | No live source found; static only |
| Kunming | 6 | C | No live source found; static only |
| Hefei | 8 | C | No live source found; static only |
| Nanchang | 4 | C | No live source found; static only |
| Fuzhou | 6 | C | No live source found; static only |
| Xiamen | 3 | C | No live source found; static only |
| Harbin | 3 | C | No live source found; static only |
| Changchun | 8 | C | No live source found; static only |
| Lanzhou | 2 | C | No live source found; static only |
| Guiyang | 4 | C | No live source found; static only |
| Nanning | 5 | C | No live source found; static only |
| Taiyuan | 2 | C | No live source found; static only |
| Shijiazhuang | 3 | C | No live source found; static only |
| Luoyang | 2 | C | No live source found; static only |
| Wuxi | 5 | C | No live source found; static only |
| Dongguan | 2 | C | No live source found; static only |
| Foshan | 2 | C | No live source found; static only |
| Wenzhou | 2 | C | No live source found; static only |
| Jinan | 6 | C | No live source found; static only |
| Ürümqi | 2 | C | No live source found; static only |
| Hohhot | 2 | C | No live source found; static only |
| Shaoxing | 2 | C | No live source found; static only |
| Taizhou | 1 | C | No live source found; static only |
| Changzhou | 2 | C | No live source found; static only |
| Nantong | 2 | C | No live source found; static only |
| Xuzhou | 4 | C | No live source found; static only |
| Jinhua | 2 | C | No live source found; static only |
| Wuhu | 2 | C | No live source found; static only |

**Grouping summary:** Has public/usable realtime source: **0 cities** (Shanghai MaaS is commercial-only and Shanghai-only, so it does not count as public/usable for a personal app). Official-app-only: **5 verified (A) + 7 reported (B)**. Nothing found: **33 cities (C)**. Note the mission's "40+ cities" is consistent with the 45 networks above; the China Association of Metros counted 54 urban-rail cities as of May 2025, the difference being light rail/tram/monorail systems not counted as metro here.

### 2. Multi-city aggregators and apps — live metro arrivals?

| Source | Live metro arrivals in-app? | Cities (live metro) | Public API? |
|---|---|---|---|
| Amap / Gaode 高德地图 (app) | Yes — "live location details, and arrival times" for nearby buses and subways | App's metro channel lists 58 cities; live arrival scope per city not published | **No** — open platform transit API (`restapi.amap.com/v3/direction/transit/integrated`) is schedule-based routing only; key required |
| Apple Maps | Yes, via Amap backend in mainland China | Beijing, Shanghai, Chengdu, Chongqing named in guides; effectively Amap coverage | No API |
| Baidu Maps (app) | Yes — realtime bus arrivals, subway crowd levels, less-crowded carriage hints | "400+ cities" claimed for transit data (guide; not independently verified) | **No** — open platform offers transit route planning + realtime *road* traffic only |
| Tencent Maps | Live transit in-app reported via MaaS feeds; not individually verified here | Not verified | No metro-realtime API found |
| MetroMan 地铁通 (metroman.cn) | **No evidence** — offline maps, route planner, fares, first/last train; "open APIs and partnerships" mentioned but no public API docs/endpoints found | 53 cities (static) | No (licensing by email only) |
| 8684 地铁 | **No** — timetables, transfers, fares, offline; "realtime updates" claims in app-store mirrors refer to line/status updates, not train positions | 35 cities (static) | No |
| 车来了 Chelaile (app) | **Bus yes; metro no** — metro is "线路查询" (line lookup) only in ~32 listed cities | Bus realtime 300+ cities | **Yes, unofficial** — see §5 rank 1; metro realtime explicitly unsupported |
| 掌上公交 (Zhangshang Gongjiao) | **Bus yes; metro no** — metro line lookup only, ~24 cities | Bus realtime 300+ cities | No public API found (same reverse-engineered upstream family as Chelaile, unverified) |
| Moovit | Claims "live metro tracker... real-time locations, arrival times" for Shanghai Metro on its website | Shanghai claimed; other mainland cities not verified | No free public API; commercial MaaS/API only |
| Citymapper | **No mainland coverage** — official data-source directory lists Hong Kong only, no Beijing/Shanghai/mainland city (rechecked 2026-11-22 per getaroundcn.com) | Hong Kong only | N/A for mainland |

### 3. Government / city open-data platforms & MaaS (beyond Shenzhen)

- **Shanghai MaaS open platform — confirmed, Shanghai-only, commercial.** Gateway `https://apigtw.shmaas.net/ai-biz`, docs `https://open-web.shmaas.cn/docs/guide`. Business cooperation via `databd@shmaas.cn`; merchant ID + salt issued, requests signed (`X-Sign`). Functions documented in an MCP listing: `findNearByTrafficBus` (bus + subway stops; vehicle distance/ETA) and `queryNearByMetro` (scheduleCode −1/0/1; interval-in-minutes or arrival-time). Coverage: Shanghai coordinates only (cityCode 310100). Data: ETA/interval, **not** train positions, no crowding field for metro. Free/paid: commercial — no self-serve free tier found. Reliability: official platform, presumably high, but inaccessible without a deal.
- **Beijing MaaS — no public API.** Beijing Municipal Commission of Transport: since Nov 2019, the platform has opened 4 categories / 14 items of traffic data to Amap, Baidu Maps etc., delivering realtime bus/subway arrival and crowding *through those map apps* (beijing.gov.cn, Jul 2025; Tsinghua ICCS). No developer portal, key signup, or endpoint documentation found. Consumer access is via 亿通行 and the map apps.
- **Shanghai open data portal (data.sh.gov.cn) / SODA competition** — no metro realtime dataset found; only historic data (e.g. 2017 smart-card flow dataset, published research). Shanghai's internal "城市公共交通态势感知平台" (MaaS situation-awareness platform, 2025) integrates all-mode realtime data internally — not a public API.
- **Guangzhou** — no open-data metro realtime dataset/API found; live data only in 广州地铁 app and Guangzhou "交通行讯通" app (bus realtime + metro timetable).
- **Chengdu / Hangzhou** — no open-data metro realtime API found. Hangzhou City Brain (Alibaba Cloud, since 2016) is road/traffic-signal focused; Hangzhou's data open platform is registration/approval-gated and no metro realtime API was found. Chengdu live data only in 成都地铁 app.
- **Other cities (Wuhan, Nanjing, Xi'an, etc.)** — no city open-data portal metro realtime dataset found in searches.
- **National level:** Ministry of Transport open-data portal cited by one low-authority article as a source for app latency claims — no metro realtime dataset verified there.

### 4. GTFS catalogues — Mobility Database & Transitland China coverage

- **Mobility Database — verified live 2026-12-06** (research browser, `https://mobilitydatabase.org/feeds?q=China`): **9 results, 0 mainland metro, 0 mainland GTFS-Realtime.** Results: Laos–China Railway (GTFS Schedule, intercity rail); Veo Washington DC and Felyx Rotterdam (GBFS bikeshare, spurious China tags); Just Use Wheels (Hong Kong community GTFS Schedule); Hong Kong Government Transport Department (GTFS Schedule — bi-weekly headways only); and Taiwan bus feeds, including the only GTFS-Realtime hit (Taichung bus, Taiwan). The catalogue's Hong Kong feed page is https://mobilitydatabase.org/feeds/gtfs/mdb-1924. The full CSV export (https://files.mobilitydatabase.org/feeds_v2.csv, 33,136 lines) was opened but not fully grepped; the live site search is the decisive check.
- **Transitland — verified via index 2026-12-06** (https://www.transit.land/explore/places): China = 3 operators — Guangdong (2): Green Minibus Services and Kowloon Motor Bus, both Hong Kong bus operators heuristically mapped to Shenzhen; Shaanxi (1): White Mountain Apache Tribe, a US operator, heuristically mis-mapped. **Zero mainland metro operators or feeds.** Hong Kong is listed separately (14 operators). Transitland's REST API requires an API key, but there is no mainland-metro data to query.
- **Contrast — Hong Kong (not mainland, for reference only):** MTR realtime arrivals are openly available via data.gov.hk, and Hong Kong has both a GTFS Schedule feed and a community GTFS/GTFS-RT project (wheelstransit/hongkong-community-gtfs). This openness does **not** extend to the mainland.

### 5. Ranked usable sources (most practical first)

| Rank | Source | Cities | Data | Auth / cost | Reliability / notes | Usable in a small personal app? |
|---|---|---|---|---|---|---|
| 1 | **Chelaile wrapper (chelaile-api-server / chelaile-mcp)** — unofficial | ~480 cities listed; live **bus** in 300+ | Bus: live position, ETA, crowding (0/1/2). **Metro: none live** — line name/colour only; route planning metro segments are schedule-based | No key, free, self-host or hosted instance | Unofficial reverse-engineered upstream; can break/block; no SLA. Hosted demo returned HTTP 429 when fetched 2026-12-06 (rate-limited at that moment) | **Yes for bus realtime; NO for metro realtime.** Best programmatic option available, but does not solve the metro question |
| 2 | **Shanghai MaaS open platform** | Shanghai only | Metro ETA / interval (next arrival or minutes-between-trains); no positions, no crowding | Commercial: email databd@shmaas.cn, merchant ID + salt, X-Sign | Official, presumably reliable — but gated by business cooperation | **Only if you can get a commercial deal; not for a hobby app** |
| 3 | **Amap / Baidu Maps apps (human use, not API)** | Amap metro channel 58 cities; Baidu claims 400+ transit cities | Live metro arrivals in-app; Baidu also crowding/carriage hints | Free apps, no key | High — the data exists here; it is just not exposed | **No, as a data source.** Use as the user-facing fallback: deep-link/advise users to open Amap/Baidu/Apple Maps |
| 4 | **Shanghai shmetro.com unofficial endpoints** (Postman doc) | Shanghai only | Line operating status, stations, first/last times, historical status — **no per-train ETA/position** | None documented | Undocumented, unofficial, may break; responses in doc are empty examples | Marginal — status only, not realtime arrivals |
| 5 | **Static fallbacks** (MetroMan 53 cities; 8684 35 cities; Amap/Baidu transit routing APIs; CPTOND-2025 dataset, 46 metro cities, doi:10.1038/s41597-025-06505-4) | Nationwide | Network geometry, stations, routes, fares, first/last times, timetables | Amap/Baidu keys free tier; datasets open | Good for the static layer of the app | **Yes — for everything except "live"** |
| — | Moovit / Citymapper / 8684 / MetroMan APIs | — | — | — | No usable public API for mainland metro realtime | No |

**Practical recommendation:** build the app on the static layer (Amap transit API or CPTOND-2025/MetroMan data for maps + timetables) + Chelaile wrapper for **bus** realtime, and for metro show scheduled times plus a "check live in Amap/Baidu" prompt. For Shanghai only, pursue the MaaS commercial route if the app ever becomes a business. Do not budget time on GTFS-Realtime for the mainland — it does not exist in the open catalogues.

### 6. Dead ends — do not chase these

- GTFS / GTFS-Realtime for mainland metro (Mobility Database, Transitland): none exists.
- Amap / Baidu / Tencent open-platform APIs: no metro realtime endpoint in their public docs; transit routing is schedule-based.
- MetroMan "open APIs": mentioned on their About page, no documentation or endpoints found; product is static/offline.
- 8684: static timetables, despite app-store copy mentioning "realtime updates".
- Citymapper mainland: no coverage (Hong Kong only).
- City open-data portals (Beijing, Shanghai, Guangzhou, Chengdu, Hangzhou): no metro realtime dataset/API found; Beijing/Shanghai MaaS data reaches the public only via map apps.
- Guangzhou/Chengdu/Hangzhou "城市大脑 / City Brain" projects: no public metro API.
- Reverse-engineered operator-app endpoints (Beijing/Shanghai/Guangzhou/Chengdu apps): no documented, working public endpoints found except Shanghai's status-only shmetro.com endpoints; the Shenzhen finding (live data locked in the operator mini-program/app) generalises.
- One low-authority article (silkroadecho.com) claims MetroMan "pulls directly from municipal transit APIs" with "98.2% accuracy" and cites a Ministry of Transport open-data portal — these numbers are unverified and the site shows content-farm characteristics; not relied on.

## Could not verify

- Whether each B/C city's official metro app actually shows live arrivals (only Beijing, Shanghai, Guangzhou, Shenzhen, Chengdu verified individually; Dalian's "列车动态" claim unverified).
- Exact live-metro city scope of Amap/Baidu apps (Amap lists 58 metro-map cities; which of those have *live* arrivals vs static maps is not published).
- Chelaile's metro "line lookup" city list (from an app-download mirror, low authority) and whether its upstream ever returns metro ETAs for any city — docs explicitly say metro lines return empty.
- Tencent Maps' live metro coverage and any developer offering.
- Shanghai MaaS pricing, rate limits, and whether an individual/small developer can be approved at all (only the cooperation email is published).
- Whether the hosted Chelaile demo instances are currently working (one returned HTTP 429 on 2026-12-06; the docs were read instead).

## Sources

- Mobility Database, live search "China", 2026-12-06 (verified live): https://mobilitydatabase.org/feeds?q=China
- Mobility Database CSV export (index): https://files.mobilitydatabase.org/feeds_v2.csv
- Hong Kong Transport Dept feed (Mobility Database): https://mobilitydatabase.org/feeds/gtfs/mdb-1924
- Transitland places — China: https://www.transit.land/explore/places/China ; Guangdong: https://www.transit.land/explore/places/China/Guangdong ; Shaanxi: https://www.transit.land/explore/places/China/Shaanxi ; all places: https://www.transit.land/explore/places
- The Metro Map — China (line counts): https://themetromap.com/china
- Wikipedia — Urban rail transit in China: https://en.wikipedia.org/wiki/Urban_rail_transit_in_China
- Chelaile HTTP API Guide: https://chelaile-api-docs.tundrey.com/API.html
- Chelaile MCP (AllMCPs): https://allmcps.com/mcp/peanutsplash-chelaile-mcp
- Shanghai MaaS MCP listing: https://www.mcpworld.com/detail/Zgkwik6fJapYTy9Xk2ABnd?from=tokendh.com
- Shanghai MaaS gateway docs (referenced): https://open-web.shmaas.cn/docs/guide ; https://apigtw.shmaas.net/ai-biz
- Shanghai MaaS situation-awareness platform (Shanghai Transport Commission): https://jtw.sh.gov.cn/zfkfy/20250811/f921b639d4e84c00943d165f3312ae65.html
- Beijing MaaS (beijing.gov.cn, Jul 2025): https://www.beijing.gov.cn/ywdt/gzdt/202507/t20250718_4151961.html
- Beijing MaaS data opening (Tsinghua ICCS): https://www.iccs.tsinghua.edu.cn/announce_info/992.html
- Amap open platform, transit direction API docs: https://lbs.amap.com/api/webservice/guide/api/direction
- Amap metro channel (58 cities): https://www.amap.com/ssr/subway
- Baidu Maps MCP / open platform tools: https://glama.ai/mcp/servers/baidu-maps/mcp
- MetroMan About: https://www.metroman.cn/en/about
- MetroMan China (Google Play, 53 cities): https://play.google.com/store/apps/details?id=com.xinlukou.metroman
- 8684 metro (App Store): https://apps.apple.com/us/app/8684%E5%9C%B0%E9%93%81-%E5%85%A8%E5%9B%BD%E5%9C%B0%E9%93%81%E8%BD%BB%E8%BD%A8%E6%9F%A5%E8%AF%A2/id512397530
- Guangzhou Metro app (v6.3.26, realtime position/crowding): https://www.chedu.net/soft/guang-zhou-di-tie-v6-3-26.html
- Chengdu Metro app (realtime position/crowding): https://www.chedu.net/soft/cheng-dou-di-tie-app-v3-6-2-2.html
- Metro大都会 / Shanghai Metro crowding: https://m.qjtrip.com/appdown/3179.html
- Shanghai shmetro unofficial API (Postman): https://documenter.getpostman.com/view/529628/shmetro-api/7TGkZwK
- Citymapper mainland absence (rechecked 2026-11-22): https://getaroundcn.com/maps/compare-map-apps-in-china
- Moovit Shanghai Metro live tracker claim: http://moovitapp.com/index/en/public_transit-lines-Shanghai_%E4%B8%8A%E6%B5%B7-3000-853668
- Amap/Baidu/Apple Maps in China (2026 guide): https://chinarunbook.com/guides/using-apple-maps-amap-google-maps-china/
- CPTOND-2025 (Nature Scientific Data): https://www.nature.com/articles/s41597-025-06505-4?error=cookies_not_supported&code=75461958-3c5f-4256-b6a0-b0e2a887a734 ; dataset: https://doi.org/10.6084/m9.figshare.29377427
- Hangzhou City Brain / data open platform: https://1001smartcities.org/cities/hangzhou/
- Chelaile city coverage (app mirror, indicative only): https://www.gupuxiazai.com/azrj/364167.html
- 掌上公交 coverage (indicative only): https://www.oapkzyh.cn/pc/70544138042
- Official-apps-per-city guides: https://weirdandfun.online/zh-cn/posts/china-transport-guide/china-transport-guide-overseas-chinese-subway-guide/ ; https://nihaochina.com/guides/transportation/metro
