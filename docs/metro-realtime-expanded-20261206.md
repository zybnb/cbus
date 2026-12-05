# Shenzhen Metro Realtime — Expanded Search (2026-12-06)

## Summary

**Bottom line: there is still no public, documented, usable realtime feed for Shenzhen Metro.** The expanded search checked the two global GTFS catalogues directly and both come up empty for Shenzhen Metro, which strengthens the previous round's conclusion. The only sources that actually *have* live train position + ETA + crowding are the operator's own "深圳地铁" mini-program / official app and the big consumer map apps (Amap, Baidu) — and none of them exposes that data through a public API. So a small personal Android app has exactly two honest paths: (a) build on **static timetable interpolation** (works today, no live data), or (b) **reverse-engineer the official mini-program/app traffic yourself** (the only route to true live data, starting from zero, fragile, no public write-up exists). Everything else is either bus-only, static-only, commercial-only, or a dead end.

**New findings in this round (vs. previous round):**
- **Mobility Database — verified live, zero feeds:** searching `mobilitydatabase.org/feeds?q=Shenzhen` returns only 4 unrelated feeds (Veo, Just Use Wheels, Felyx, Hong Kong Transport Dept). No Shenzhen Metro GTFS or GTFS-RT, no mainland metro feed at all.
- **Transitland — verified, zero operators:** its Shenzhen place page lists only 2 operators — Green Minibus Services and Kowloon Motor Bus (Hong Kong). No Shenzhen Metro. Its v2 REST API returned HTTP 401 unauthenticated.
- **trains.fyi — unverified claim, treat with suspicion:** it claims "real-time GTFS data published by transit agencies in Shenzhen" for Shenzhen Metro, but shows 0 active trains at 00:18 (expected at night), discloses no feed URL or API, and the two catalogues above have no such feed. Needs a daytime re-check; do not build on it.
- **车来了 (Chelaile) wrappers — new, real, but bus-only for realtime:** two Oct–Nov 2026 open-source projects wrap Chelaile's public web interfaces with no key/login. Metro lines are explicitly excluded from realtime line detail; metro appears only in route planning. Useful as a complement, not a metro-live source.
- **Shanghai MaaS open platform (shmaas) — a real model, Shanghai-only:** a commercial MCP/API (`apigtw.shmaas.net`) gives Shanghai metro ETAs (interval / time-to-arrival). No Shenzhen equivalent was found.
- **HERE explicitly excludes China; Citymapper lists Hong Kong only; TomTom/Mapbox have no China transit realtime.** All dead ends, with sources.

## Findings

### 1. Other Chinese cities' metro realtime

No mainland city publishes a public developer API for metro realtime. Every major city has an official app/mini-program with live arrival + crowding, but the data stays inside the app:

| City | Official app with live metro data | Public realtime API? |
|---|---|---|
| Beijing | 亿通行 (YiTongXing) — live arrival, crowding | None found. Beijing crowding data is supplied by the Beijing Municipal Commission of Transport to Amap (2020 news) — government-to-vendor, not open. |
| Shanghai | Metro大都会 — live arrival, crowding | None public. But see §3: Shanghai MaaS (shmaas) commercial API gives metro ETAs for Shanghai only. |
| Guangzhou | 广州地铁 official app v6.3.31 — "实时到站：显示列车当前位置、进站倒计时和车厢拥挤度" | None found. |
| Chengdu / Wuhan / Hangzhou / Nanjing | Each has an official metro app with realtime arrival | None found; no GitHub repo, blog, or forum write-up of a public/reverse-engineered endpoint for any of them surfaced in search. |
| Shenzhen | 深圳地铁 mini-program + official app — 【列车位置】 live position, ETA, crowding | None found (see §4). |

**Aggregators / multi-city apps:**
- **MetroMan / 地铁通 (metroman.cn)** — *verified, static only.* Covers 50+ cities, iOS/Android/HarmonyOS/Web. Its own About page says data comes from "Official channels — city-metro websites, operator notices, government open data" plus "in-house crawling & validation", and it advertises "open APIs and partnerships" (contact by email). Its Shenzhen station pages show only first/last-train timetables (data version 2026-10-27, e.g. https://www.metroman.cn/en/cities/shenzhen/stations/pingshan). No realtime positions/ETAs documented. A low-quality SEO article claiming it "pulls directly from municipal transit APIs" contradicts its own About page — do not rely on it. Useful as a *static* timetable source for interpolation.
- **8684, 掌上公交 / 掌上出行** — bus-realtime apps. No metro realtime, no public API found.
- **车来了 (Chelaile)** — see §4/§6 ranking; bus realtime in 200+ cities incl. Shenzhen; metro is static line lookup + planning only.
- **深圳通 (Shenzhen Tong)** — transit-card / payment app. No realtime metro data or API found. Third-party "深圳地铁通" apps (e.g. App Store id1352714610, last updated May 2023) are static route planners; one claims "接入深圳地铁信息中心" but shows only schedules/offline data.

### 2. Global transit data aggregators

| Aggregator | Shenzhen Metro realtime? | Evidence |
|---|---|---|
| **Transitland** | **No.** | Place page https://www.transit.land/explore/places/China/Guangdong/Shenzhen (index fetch 2026-12-05 16:18 UTC): "We list 2 transit operators serving Shenzhen" — Green Minibus Services, Kowloon Motor Bus (Hong Kong). No metro. REST API v2 exists (docs at transit.land/documentation/rest-api/agencies) but an unauthenticated request returned **HTTP 401** on 2026-12-06 — key/account required. Live site also behind Cloudflare challenge (not solved). |
| **Mobility Database (successor to OpenMobilityData/TransitFeeds)** | **No — verified live.** | https://mobilitydatabase.org/feeds?q=Shenzhen searched live 2026-12-06 ~00:35 CST: "1-4 of 4 results" — Veo (GBFS), Just Use Wheels (GTFS Schedule, accessibility), Felyx (GBFS), Hong Kong Gov Transport Dept (GTFS Schedule). **No Shenzhen Metro feed, no GTFS-RT feed.** Catalogue: 6,000+ feeds, 100+ countries; API free with signup token (api.mobilitydatabase.org/v1). OpenMobilityData itself is deprecated (Dec 2025, stopped updating Feb 2024) — https://www.gtfsx.com/transitfeeds/ |
| **Navitia** | No evidence of China coverage. | Token-required API (api.navitia.io), Europe-focused; no Shenzhen/China region found in search. Do not assume coverage. |
| **HERE Public Transit** | **No — explicitly excluded.** | docs.here.com/transit/docs/public-transit-highlights: coverage "across most parts of the world, with the exception of Africa, China and Korea." |
| **TomTom** | No. | Routing API market coverage lists Hong Kong but not mainland China for transit; TomTom offers no public-transit realtime product (TravelTime comparison: "TomTom offers no public transit coverage"). |
| **Mapbox** | No. | No transit realtime product; Mapbox China product discontinued, mainland use "Unavailable" (new signups restricted, no GCJ-02 support) — https://landscape.chinaready.co/alternatives/mapbox |
| **Google Maps / Routes API** | No usable realtime API. | Google Maps in mainland China is outdated with 100–500 m GCJ-02 offset; Routes API returns scheduled transit, not live vehicle positions; no public Shenzhen GTFS-RT feed. Source: https://chinarunbook.com/guides/using-apple-maps-amap-google-maps-china/ |
| **Apple Maps** | In-app only, no developer API. | In China Apple Maps switches backend to Amap and shows live subway arrivals in-app, but there is no public Apple transit-realtime API an Android app could call. |
| **Citymapper** | **No mainland China.** | Data-source directory lists Hong Kong only; rechecked 2026-11-22 — no Beijing/Shanghai/mainland city. https://getaroundcn.com/maps/compare-map-apps-in-china |
| **Transit (Transit App)** | No China evidence found. | No Shenzhen coverage surfaced in search. |
| **trains.fyi** | **Claimed, unverified.** | https://trains.fyi/shenzhen/ claims "real-time GTFS data published by transit agencies in Shenzhen… Positions update approximately every 30 seconds" and "1 network: Shenzhen Metro". Verified live 2026-12-06 00:18 CST: "Shenzhen Metro · 0 active trains" — expected at night, so inconclusive — but it discloses **no feed URL and no API**, and the two catalogues above contain no such feed, so the claim looks like a generic city-page template. **Needs a daytime (08:00–18:00) re-check before any reliance; cannot be built on as-is.** |

### 3. More Chinese apps and platforms

- **腾讯地图 (Tencent Maps, lbs.qq.com)** — Open platform offers transit *routing* only. No metro realtime/ETA/crowding endpoint found. Free key for basic APIs; commercial licence ~¥50k/yr per a 2026 developer write-up (unverified secondary source).
- **滴滴出行 (DiDi)** — Ride-hailing; its old "滴滴公交" (2016) covered bus realtime in some cities. No metro realtime API, no developer transit API found.
- **飞常准 / 航旅类** — Flight-focused; no metro data. Not pursued further (no evidence of any metro product).
- **深圳地铁 "Metro" official App** — v3.6.4 (18 Oct 2026), App Store id848926994, provider Shenzhen Metro Group Co., Ltd. The app and the "深圳地铁" WeChat mini-program both have 【列车位置】 (live train position, ETA, crowding) — confirmed by Bendibao https://m.bendibao.com/cyfw/szdtxlsjbcx/ and the App Store listing. **This is the authoritative live source — but with no public API.** See §4 for the RE route.
- **港铁深圳 live+ mini-program** — Ticket/QR + services (delay certificates, child face-registration ticketing) for Lines 4 & 13 only. No realtime train API found; it is a ticketing/service mini-program, not a data source.
- **深圳市交通运输局 "交通在手"** — "One-stop" realtime traffic-info platform (road conditions etc.) run by the transport bureau. No public API found; old forum reports describe it as outsourced and buggy. No metro-realtime endpoint identified.
- **深圳交通大数据平台 / 深圳市城市交通规划设计研究中心 (SUTPC)** — "深圳市交通大数据公共技术服务平台" (accepted 2019): internal/government platform, 7.5亿 dynamic records/day, 400+ indicators, "分级共享" (tiered sharing). Not a public developer API. SZMC's own 2020 CSR report (szmc.net PDF) confirms the operator shares "地铁列车位置、时刻表" with the airport ground-transport centre and Futian transport bureau via its big-data platform — i.e. **data is shared business-to-government, not publicly**.
- **深圳市政府数据开放平台 (opendata.sz.gov.cn)** — General open-data portal with data APIs; no metro-realtime dataset identified in search.
- **中国城市轨道交通协会 (CAMET, camet.org.cn)** — Publishes only *historical/aggregate* ridership statistics (e.g. Spring Festival / May Day daily ridership by city, in PDF bulletins). No realtime feed, no API.
- **上海 MaaS 开放平台 (shmaas) — the one real city MaaS API found, Shanghai-only.** https://www.mcpworld.com/zh/detail/Zgkwik6fJapYTy9Xk2ABnd : MCP/API at `https://apigtw.shmaas.net/ai-biz`, tools `findNearByTrafficBus` / `queryNearByMetro`; metro returns `dispatchCarSchedule` with `scheduleCode` (−1 not in service / 0 no realtime data / 1 normal) and `scheduleType` (interval vs. time-to-arrival). Commercial: email databd@shmaas.cn, merchant id + salt for signing. `cityCode` only 310100 (Shanghai). Docs: https://open-web.shmaas.cn/docs/guide . **No Shenzhen equivalent was found** — but it proves the model exists and suggests asking Shenzhen's transport bureau / SUTPC whether a similar (probably commercial/government) channel exists. Low probability for a personal app.

### 4. Technical reverse-engineering

**No Shenzhen-specific write-up exists.** Searches in Chinese and English for 深圳地铁 + 抓包 / 逆向 / 反编译 / 列车到站, for GitHub repos, Zhihu/blog notes, and for the mini-program's hosts/endpoints returned nothing naming an endpoint, host, signing scheme, or token for the Shenzhen Metro mini-program or app. The previous round found the same absence. Do not invent endpoints — none are published here.

**What does exist is the generic method**, well documented for WeChat mini-programs in general:
- Extract the `.wxapkg` package: on Android `/data/data/com.tencent.mm/MicroMsg/{user}/appbrand/pkg`, or from the PC WeChat cache (`WeChat Files/Applet/.../__APP__.wxapkg`); on Android 7+ install the MITM cert as a *system* cert.
- Decrypt + decompile with `wxappUnpacker` (github.com/xuedingmiaojun/wxappUnpacker) or UnpackMiniApp, then open the result in WeChat DevTools; intercept traffic with Charles / Burp / Fiddler (Proxifier for PC WeChat).
- Sources: https://mrknow001.github.io/2021/03/17/%E5%BE%AE%E4%BF%A1%E5%B0%8F%E7%A8%8B%E5%BA%8F%E6%B8%97%E9%80%8F/ and https://mr-qiran.github.io/2025/02/17/%E5%B0%8F%E7%A8%8F%E5%BA%8F%E6%B8%97%E9%80%8F/
- Caveats: the mini-program may use request signing, short-lived tokens, certificate pinning, or server-side anti-scraping; the API can change without notice; using it in a shipped app likely breaches the operator's / WeChat's terms. This is the *only* route to the operator's own live position + ETA + crowding, and it starts from zero.

**Same RE approach, second target:** the Amap and Baidu consumer apps demonstrably show live metro positions/crowding in-app, but their *open* platforms do not expose it (see §5). Capturing their internal app traffic is the same class of work as the mini-program, with an extra hop and the same fragility.

### 5. Other data channels

- **Station platform displays (PIS/ATS)** — No exposed PIS/ATS feed, screen-scraping source, or public display API found. Station displays are closed operational systems.
- **深圳通 smartcard swipe data** — No public stream. Smartcard/AFC data appears only in historical research datasets (e.g. a 2017 Shanghai smartcard dataset on PubMed; a 2023 Beijing AFC dataset on Mendeley) — not live, not Shenzhen, not an API.
- **Crowdsourced projects** — None found for Shenzhen Metro realtime. OpenStreetMap has complete station/line geometry (usable for static map data, and for building a GTFS-static feed via osm2gtfs-type tools — see OSM wiki https://wiki.openstreetmap.org/wiki/GTFS) but **no live layer**. No Telegram/WeChat bot pushing Shenzhen Metro realtime was found (one generic bus-schedule bot exists, unrelated).
- **Static datasets for the interpolation fallback:** SZMC official station timetable pages https://www.szmc.net/shentieyunying/yunyingfuwu/zhandianchaxun/ ; Bendibao per-line first/last tables (e.g. https://m.bendibao.com/ditie/time.shtml) ; MetroMan (data version 2026-10-27); and the academic "China Public Transport Operation Network Dataset (CPTOND-2025)" — Nature Scientific Data, bus+metro vector dataset for 46 metro cities incl. Shenzhen, snapshot June 2025, Shapefile, GTFS-compatible fields — https://www.nature.com/articles/s41597-025-06505-4 . None of these is live.
- **Paid vendors beyond Moovit/Baidu DaaS:**
  - **Moovit Public Transit API** — Real-Time, Lines, Stops, Trip Plan, Service Alerts + GTFS-Realtime feeds; Shenzhen lines claimed realtime in the consumer app. Auth HMAC-SHA256 + metro-scoped header; **no self-service signup, credentials from helpdesk@moovit.com, pricing negotiated per customer**. Source: https://apis.io/providers/moovit/
  - **Baidu Maps DaaS (dynamic data)** — https://lbsyun.baidu.com/products/dynamicdata explicitly lists "实时公交地铁" (realtime bus & metro) under 出行信息, offered as SaaS/DaaS via offline files or API — **paid/custom, contact sales, no published price**. Standard Baidu open API (free AK) does *not* include it.
  - **Amap commercial** — Open platform has bus routing + subway-map JS API (static map/routing) but no metro realtime endpoint. Free personal key (150k/mo base LBS); commercial licence ¥50k/yr basic / ¥100k/yr advanced from May 2025 (per a 2026 Juejin developer write-up, https://juejin.cn/post/7712284408648990755 — secondary, unverified against Amap's own pricing page; treat as indicative). Even paying does not buy metro realtime, because the open API does not expose it.
  - **四维图新 (NavInfo), 易图通 (Etu), 千方科技** — Map-data vendors (car navigation, HD maps, industry customisation). API openness low, pricing custom/licence-fee; **no evidence of any metro-realtime product**. Dead end for this purpose.
  - **丰图 / 维智 (WAYZ)** — Smaller map vendors mentioned in the same pricing write-up; no metro realtime product evidenced.

### 6. Complete ranking — most-practical-first

| Rank | Option | Data (position? ETA? crowding?) | Auth / key | Free / paid | Reliability / maintenance | Plausible for a small personal app? |
|---|---|---|---|---|---|---|
| 1 | **Static timetable interpolation (build your own)** — SZMC official first/last times + MetroMan + Bendibao + OSM geometry; interpolate train positions from headways | Scheduled ETA only; no live position, no delay, no crowding | None | Free | High — sources actively maintained (MetroMan data 2026-10-27; SZMC site current) | **Yes — the only option that works today, legally, offline.** Error is bounded because peak headways are 2–6 min; fails on disruptions/delays. |
| 2 | **Reverse-engineer the official 深圳地铁 mini-program / app** (Charles/Burp + wxapkg decompile) | **Live position + ETA + crowding** — the full feature set, if the endpoint is found | Unknown — likely signing/token; to be discovered | Free (own labour) | Low — undocumented, can break/change, ToS risk | **Yes, as a personal experiment — the only route to true live data.** High effort, starts from zero, no public write-up. |
| 3 | **Reverse-engineer Amap / Baidu consumer-app internal APIs** | Live position + ETA + crowding (as shown in-app) | Unknown internal keys/signing | Free (own labour) | Low — same fragility as #2, plus an extra hop | Possible, but strictly worse than #2 (same work, less authoritative data). Only if #2 is blocked. |
| 4 | **trains.fyi — daytime re-check** | Claims live vehicle positions (GTFS) | None (website only, no API) | Free to view | Unknown/unverified — no feed in MobilityDB or Transitland; likely a template page | **No, not as a data source** (no API). Worth one daytime check to confirm/close the lead, not to build on. |
| 5 | **车来了 (Chelaile) open-source wrappers** — Justintunsday/chelaile-api-server (MIT, https://lobehub.com/mcp/justintunsday-chelaile-api-server) and KamijoToma/chelaile-mcp | **Bus realtime only** (position + ETA); metro = static planning only — `/v1/lines/detail` explicitly "不含地铁线路" | None | Free | Medium — active Oct–Nov 2026, daily city-list sync; unofficial, "仅供学习研究", upstream ToS risk | **Yes as a complement** (live bus + metro routing), **no for metro live**. |
| 6 | **Moovit commercial API** | Live arrivals/positions, GTFS-RT, alerts | HMAC key, helpdesk-issued | Paid, negotiated | High (vendor-maintained) | **No for a small personal app** — no self-serve, enterprise sales only. |
| 7 | **Baidu Maps DaaS dynamic data** | Advertised "实时公交地铁" | Commercial contract | Paid/custom | High (vendor) | **No for a personal app** — sales-led, no published price or self-serve. |
| 8 | **Ask for official data (long shot)** — Shenzhen transport bureau / SUTPC / SZMC data-sharing, modelled on Shanghai MaaS | Would be live ETA (Shanghai MaaS gives interval/time-to-arrival) | Commercial/government agreement | Unknown/paid | Unknown | **No for a personal app in practice**; worth one email only if a formal channel is needed. No Shenzhen equivalent found. |
| 9 | **Global aggregators as a source** (Transitland, MobilityDB, Navitia, HERE, TomTom, Mapbox, Google, Citymapper, Transit) | — | — | — | — | **No — all verified empty for Shenzhen Metro** (see §2). MobilityDB search and Transitland place page are the decisive checks. |
| 10 | **Other channels** (PIS/ATS, 深圳通 swipe streams, OSM live layer, Telegram/WeChat bots, CAMET, 四维图新/易图通/千方科技, 8684/掌上公交, 港铁 live+, 交通在手) | — | — | — | — | **No** — no such feed/stream/product was found for any of them. OSM and CAMET are useful only for static/historical data. |

## Could not verify / Dead ends

- **trains.fyi daytime behaviour** — could not verify whether any trains appear during operating hours (checked 00:18 CST, service closed). One daytime re-check would settle whether its GTFS claim is real or a template. No API exists either way.
- **Mobility Database "China" coverage in full** — the Shenzhen search returned 4 results and no mainland metro feed; a full catalogue dump was not parsed (API needs a free signup token; no account was created, per research boundaries). The Shenzhen-specific negative is verified live; a China-wide negative is strongly indicated but not exhaustively proven.
- **Transitland API** — unauthenticated request returned HTTP 401; the live site is behind a Cloudflare challenge that was not solved. The place-page negative (2 Hong Kong bus operators only) is the operative evidence.
- **No Shenzhen Metro mini-program endpoint** — no host, path, signing, or token was found anywhere (GitHub, blogs, Zhihu, forums). Any endpoint quoted elsewhere without a source should be treated as invented.
- **Amap/Baidu internal metro endpoints** — no public write-up found; existence is inferred only from in-app features.
- **Pricing** — Amap ¥50k/100k-yr and Baidu DaaS pricing are from secondary write-ups / sales-led pages, not verified against a live quote; Moovit pricing is unpublished by design.
- **Previous-round options carried forward:** official mini-program RE (#2), Amap/Baidu internal APIs (#3), static timetable interpolation (#1) — ranked above with the new candidates.

## Sources

- Mobility Database, live search 2026-12-06 ~00:35 CST — https://mobilitydatabase.org/feeds?q=Shenzhen (4 results, none Shenzhen Metro); homepage https://mobilitydatabase.org/
- Transitland Shenzhen place page (index fetch 2026-12-05 16:18 UTC) — https://www.transit.land/explore/places/China/Guangdong/Shenzhen (2 operators: Green Minibus Services, Kowloon Motor Bus); API docs https://www.transit.land/documentation/rest-api/agencies ; REST API unauthenticated request returned HTTP 401 on 2026-12-06 (not repeated)
- trains.fyi Shenzhen, verified live 2026-12-06 00:18 CST — https://trains.fyi/shenzhen/ (0 active trains at night; GTFS claim on page)
- Chelaile API wrapper (LobeHub, read 2026-12-05 16:19 UTC) — https://lobehub.com/mcp/justintunsday-chelaile-api-server ; fork https://m8ven.ai/mcp/kamijotoma/chelaile-mcp ; Chelaile city coverage https://www.u232.com/news/81a8499834.html
- MetroMan About — https://www.metroman.cn/en/about ; Shenzhen station example https://www.metroman.cn/en/cities/shenzhen/stations/pingshan
- Shanghai MaaS open platform — https://www.mcpworld.com/zh/detail/Zgkwik6fJapYTy9Xk2ABnd ; docs https://open-web.shmaas.cn/docs/guide
- HERE Public Transit highlights (China excluded) — https://docs.here.com/transit/docs/public-transit-highlights
- Citymapper China coverage — https://getaroundcn.com/maps/compare-map-apps-in-china
- Moovit API — https://apis.io/providers/moovit/
- Baidu dynamic data / DaaS — https://lbsyun.baidu.com/products/dynamicdata
- Amap open platform API list — https://lbs.amap.com/api ; Amap pricing write-up (secondary) https://juejin.cn/post/7712284408648990755
- Google/Apple Maps in China — https://chinarunbook.com/guides/using-apple-maps-amap-google-maps-china/
- Mapbox in China — https://landscape.chinaready.co/alternatives/mapbox
- Shenzhen Metro mini-program 【列车位置】 — https://m.bendibao.com/cyfw/szdtxlsjbcx/ ; official app App Store https://apps.apple.com/tj/app/%E6%B7%B1%E5%9C%B3%E5%9C%B0%E9%93%81-%E5%AE%98%E6%96%B9app/id848926994 ; SZMC timetable https://www.szmc.net/shentieyunying/yunyingfuwu/zhandianchaxun/
- Mini-program RE method — https://mrknow001.github.io/2021/03/17/%E5%BE%AE%E4%BF%A1%E5%B0%8F%E7%A8%8B%E5%BA%8F%E6%B8%97%E9%80%8F/ ; https://mr-qiran.github.io/2025/02/17/%E5%B0%8F%E7%A8%8B%E5%BA%8F%E6%B8%97%E9%80%8F/
- Shenzhen gov open data — https://opendata.sz.gov.cn/ ; Shenzhen transport big-data platform https://cloud.tencent.com/developer/news/385535 ; CAMET ridership PDFs https://infosharingp2-oss.camet.org.cn/resources/manual/2026/03/06/780900648554565.pdf
- OSM GTFS tooling — https://wiki.openstreetmap.org/wiki/GTFS ; CPTOND-2025 static dataset https://www.nature.com/articles/s41597-025-06505-4
- OpenMobilityData deprecation — https://www.gtfsx.com/transitfeeds/
- Page instructions not followed: none encountered. Transitland Cloudflare challenge and a Transitland API 401 were left as-is (challenge not solved; 401 request not repeated).
