# Real-time Shenzhen Metro (深圳地铁) data for a small personal app — research report

Researched 2026-12-05 (Sat, ~22:00–22:30 CST). All sources read 2026-12-05 unless noted.
Premise confirmed: **there is no official public GTFS-Realtime feed for Shenzhen Metro**, and no search (Chinese or English, incl. Mobility Database / Transitland catalogues) surfaced one.

## Summary

The only place live train position + ETA + crowding verifiably exists is inside the operator's own consumer clients — the "深圳地铁" WeChat mini-program / official app ("列车位置"). There is **no documented API** behind it, so using it means intercepting the mini-program/app traffic yourself (unverified, fragile, ToS-grey). Everything else that looks promising is either **bus-only** (车来了, 掌上公交), **static-only** (Amap and Baidu open APIs, Shenzhen open-data portal, all GitHub projects found), **commercial-only** (Moovit API, Baidu dynamic-data DaaS), or **claims realtime but delivers nothing** (trains.fyi — live-checked: 0 active trains on a Saturday evening while the metro was running).

**Practical bottom line for a small personal Android app:** the realistic options, in order, are (1) reverse-engineer the official mini-program/app backend yourself; (2) reverse-engineer the Amap/Baidu consumer-app internal APIs (they show live metro arrivals in-app, but expose nothing in their open platforms); (3) fall back to static timetables + headway interpolation (honest but not real-time); (4) pay for a commercial feed (Moovit/Baidu DaaS) — not viable without a commercial budget. Do not build on Chelaile, trains.fyi, or any GitHub project found — they do not carry Shenzhen Metro realtime data.

## Findings

### 1. Official channels — 深圳地铁 app / WeChat mini-program / 深圳通

**What exists (verified via secondary sources):**
- The "深圳地铁" WeChat mini-program has a 【列车位置】 ("train position") feature: "还能查看列车实时位置信息、预计达到时间、拥挤度等信息" — live train position, expected arrival time, and crowding. Reported identically on multiple 深圳本地宝 pages. Source: https://m.bendibao.com/cyfw/szdtxlsjbcx/ (index)
- The official "深圳地铁" app (provider: Shenzhen Metro Group Co., Ltd.; App Store v3.6.4, 18 Oct) is described in third-party write-ups as offering "实时地铁线路查询、列车到站时间、站点拥挤度" (real-time line query, train arrival times, station crowding). Source: https://apps.apple.com/tj/app/%E6%B7%B1%E5%9C%B3%E5%9C%B0%E9%93%81-%E5%AE%98%E6%96%B9app/id848926994 (index)
- The operator confirms the underlying capability on its own site: in May 2019 it launched a self-developed "车厢拥挤度智能显示系统" that "可实时采集列车载重、列车位置信息，动态显示列车各车厢的载客拥挤情况" (collects train load and position in real time). Source: https://www.szmc.net/home/xinwenzhongxin/gongsixinwen/202412/104594.html (index)
- Platform screens show per-carriage crowding on Lines 6, 7, 9, 10, 11 (red/yellow/green). Source: http://sz.bendibao.com/jt/20201221/853950.htm (index)
- **深圳通**: only ticketing + static timetable lookup found; no evidence of live train position/ETA. Treat as static-only.
- Line 4 is operated by MTR (Shenzhen) and has a separate "港铁深圳live+" mini-program; whether its realtime data flows through SZMC channels is unverified.

**API behind it:** none documented, none reverse-engineered in public. Searches for "深圳地铁 API 逆向 抓包", "列车位置 接口 api szmc.net" returned no endpoint, no blog write-up, no GitHub repo. **Verdict: only known source of true realtime data (position + ETA + crowding), but access requires self packet-capture of the mini-program/app (WeChat traffic interception, likely signed/tokenised requests) — unverified, fragile, and against the operator's terms. No login is needed to view 列车位置 in the mini-program as a user; ticketing/QR-code features need registration + real-name verification. Free to use as a consumer; not licensed for reuse.**

### 2. Map platforms — 高德地图 (Amap) and 百度地图

**Amap open platform — static only (verified against official docs):**
- Official doc "公交信息查询" (last updated 2026-05-09) lists only `v3/bus/stopid`, `stopname`, `lineid`, `linename`: lines, stops, first/last trains, polyline, line type (incl. 地铁). No ETA, vehicle position, or crowding field anywhere in the doc. Source: https://lbs.amap.com/api/webservice/guide/api-advanced/bus-inquiry (index)
- Bus direction API (`v1/direction/bus`) is schedule-based routing.
- The Amap consumer app and its Shenzhen metro map page (https://w.amap.com/ssr/subway/shenzhen-4403) carry static line/station data only; the app does show live buses and live metro arrivals in some cities, but **no open API exposes that** — it would be the app's internal API, unverified for Shenzhen.
- Access/cost: free key with personal certification; free monthly quota (base LBS ~150,000 calls/mo) for 1 year for non-commercial personal research/study; commercial use needs a 技术服务许可, ¥50,000/yr (basic) / ¥100,000/yr (advanced); terms forbid storing/caching/scraping internal data. Sources: https://lbs.amap.com/api/webservice/guide/api-advanced/bus-inquiry and Amap pricing via https://everythingxiaomi.com/apps/amap-gaode-maps/ (index)

**Baidu Maps open platform — static only in the open API; realtime exists only as an enterprise product:**
- Open API "公交路线规划" (`directionlite/v1/transit`, updated 2026-03-19) returns static routes incl. metro, first-train times and fares. No realtime arrival/position fields. Source: https://lbsyun.baidu.com/docs/webapi?title=directionlite/guide/webservice-lwrouteplanapi/transit (index)
- Baidu's "动态数据" product page lists "实时公交地铁" under 出行信息 — but as a separate enterprise DaaS/SaaS offering ("用户可通过离线、API接口调用等方式获取数据"), with no pricing, no self-serve key, no Shenzhen-specific confirmation. Source: https://lbsyun.baidu.com/products/dynamicdata (index)
- Consumer evidence that Baidu *has* the data internally: a 2026-10-25 Honor forum post notes Baidu Maps' own widget "支持地铁实时到站时间预估" (Beijing). Source: https://club.honor.com/cn/thread-30477890-1-1.html (index)
- **Verdict: open APIs give routing + static timetables only. Realtime metro data is locked behind Baidu's commercial dynamic-data product (contact sales) or inside the consumer app's undocumented internal API.**

### 3. Third-party data providers — 车来了, 掌上公交, 8684, others

**车来了 (Chelaile) — bus-only; metro is a dead end (verified):**
- The app covers realtime *bus* in 300+ cities including Shenzhen; "地铁线路查询" for Shenzhen is static line lookup.
- The open-source wrapper PeanutSplash/chelaile-mcp (GitHub, created 2026-05-18, 41 stars, 4 commits, MIT, no login/key — https://github.com/PeanutSplash/chelaile-mcp) claims "公交、地铁实时数据" in its README, but its own tool documentation states explicitly: **"Subway lines are NOT supported. If bus_search returned a line with isSubway=true (e.g. lineId=1057 for 地铁2号线), this endpoint returns an empty payload."** Source: https://glama.ai/mcp/servers/PeanutSplash/chelaile-mcp (index). The upstream Chelaile API simply has no realtime metro data. A fork (KamijoToma/chelaile-mcp, Oct 2026, 2 stars) uses the same upstream.
- **Verdict: excellent for Shenzhen *bus* realtime (free, no key, maintained-ish but tiny and 6 months since last commit); useless for metro.**

**掌上公交 (MyGolbs / 掌上出行) — bus-only:**
- App Store listing: realtime bus in 400+ cities incl. Shenzhen, data "得到各地公交企业或政府交通主管部门授权"; metro is only "地铁线路查询" (static). No public/open API found. Source: https://apps.apple.com/ca/app/%E6%8E%8A%E4%B8%8A%E5%85%AC%E4%BA%A4-%E5%AE%9E%E6%97%B6%E5%85%AC%E4%BA%A4%E8%BD%A6%E5%9C%B0%E9%93%81%E6%9F%A5%E8%AF%A2/id461317017 (index)

**8684 — bus realtime + static metro; no open API.**

**Moovit — realtime in the consumer app, commercial-only API:**
- Consumer app claims realtime arrivals for Shenzhen Metro (likely largely timetable-derived; not independently verifiable).
- Moovit Public Transit API: HMAC-SHA256 + metro-scoped key, **no self-service signup** — credentials issued by helpdesk@moovit.com, pricing negotiated per customer. Not viable for a small personal app. Sources: https://apis.io/providers/moovit/ and https://providers.apievangelist.com/providers/moovit/ (index)

**深圳市交通运输局 "交通在手":** described as a real-time traffic information platform, but no evidence it exposes metro train positions or any open API. Dead end as a data source.

### 4. Unofficial / reverse-engineered — GitHub, scrapers, aggregators

**trains.fyi — claims GTFS-Realtime, delivers nothing (verified live):**
- https://trains.fyi/shenzhen/ claims "uses real-time GTFS data published by transit agencies in Shenzhen", "Positions update approximately every 30 seconds".
- **Live check in the research browser, 2026-12-05 ~22:07–22:08 CST (Saturday evening, metro running every few minutes): the map loaded but showed "Shenzhen Metro · 0 active trains", no vehicles on the map.** The claimed feed is empty/dead in practice, and the page discloses no feed URL or API. **Do not build on it.**
- No Shenzhen GTFS-Realtime feed was found in the Mobility Database or Transitland catalogues via search; TransitFeeds/OpenMobilityData shut down in Dec 2025 (https://www.gtfsx.com/transitfeeds/). The Mobility Database catalogue export exists (https://files.mobilitydatabase.org/feeds_v2.csv) but no Shenzhen metro realtime feed surfaced anywhere.

**GitHub — nothing live found:**
- Layheng-Hok/Shenzhen-Metro: SUSTech CS307 coursework (2024) — static DB + Spring Boot API over imported static data. Not realtime.
- wei6718189/subway-h5: static H5 metro map. Static only.
- pkq123l/Subway_Info_Analysis_Python: scrapes Amap for static city/line/station data. Static only.
- No GitHub project, blog post, or write-up was found exposing live Shenzhen Metro train positions/ETAs or documenting a reverse-engineered SZMC endpoint.
- Live Transit (livetransit.vercel.app) aggregates ~300 sources, but its Shenzhen coverage would depend on the same non-existent feed — no evidence it covers Shenzhen Metro.

**Static-only fallbacks (timetables, not realtime):** metroman.cn, ditie.site, metro.jamesthang.com (explicitly says travel times are simulated); SZT-bigdata on SourceForge is a historical smartcard dataset for research, not live.

### 5. Other approaches

**Shenzhen government open data platform (opendata.sz.gov.cn) — verified live, static only:**
- Live check 2026-12-05 ~22:15 CST: searched "地铁" → **20 data resources + 7 API services, 0 apps, 0 mini-programs**.
- All metro items are static: 地铁站点信息 (updated 2026-10-28, 115,339 rows), 地铁线路信息 (2025-12-30, 187,264 rows), 地铁站点出入口及换乘信息, 地铁运营时刻表 (**static timetable, last updated 2021-12-09**, 1,520 rows), 深圳地铁公共交通服务指标 (annual, 11 rows), 深圳地铁换乘站信息 (67 rows), station facilities lists (母婴室/洗手间/无障碍设施, 385 rows each). Source: https://opendata.sz.gov.cn/ (verified live) and https://opendata.sz.gov.cn/data/search/toSearchPost (verified live, search "地铁").
- The 7 "数据接口服务" are just API access to the *same* static datasets. **No realtime train position/ETA/crowding dataset or API exists on the portal.** Useful only for static station/line/timetable data to pair with an ETA source. Some datasets are unconditional-open, some conditional; API use follows the platform's own key/registration flow (not tested; no login attempted).

**Crowdsourced approaches:** none found with Shenzhen Metro coverage — no community feed, no OpenStreetMap live layer, no user-reporting network for train positions. Moovit's crowdsourcing is inside its closed app/API.

**Station displays / PA systems:** platform screens show next-train times and per-carriage crowding (Lines 6/7/9/10/11), fed by the operator's internal ATS/PIS systems; **no network-accessible feed** for them was found, and they are not reachable from outside the station network.

## Ranked list (most practical first)

| # | Method | Data | Auth / key | Free? | Reliability | Verdict for a small personal Android app |
|---|--------|------|-----------|-------|-------------|------------------------------------------|
| 1 | **Reverse-engineer the official "深圳地铁" mini-program/app (列车位置)** | Live train position + ETA + crowding — the only complete source | None to view as a user; backend likely signed/tokenised — must discover by packet capture | Free as a consumer | Source is the operator itself (most accurate); your integration is fragile and can break/be blocked at any time, ToS-grey | **Most practical path to true realtime, but it is DIY reverse-engineering with no public documentation — unverified until you capture the traffic yourself.** |
| 2 | **Reverse-engineer Amap / Baidu consumer-app internal APIs** | Live metro arrivals (in-app feature; crowding unlikely) | App-internal tokens/signatures — must discover by packet capture | Free as a consumer | Amap/Baidu are stable companies, but internal APIs change and are ToS-grey | Second-best DIY route; less complete than #1 (no crowding, Shenzhen coverage of the in-app live feature unverified). |
| 3 | **Static timetable + headway interpolation** (opendata.sz.gov.cn 地铁运营时刻表, Amap/Baidu open APIs, metroman.cn) | First/last trains, scheduled headways, station/line data — *not* live | Amap/Baidu: free API key; opendata: open/conditional, no key needed for downloads | Yes (within quotas) | Stable, documented, legal | **The only clean, legal, reliable option — but it is not realtime.** Acceptable if "next train in ~3 min by schedule" is good enough (Shenzhen headways are 2–5 min at peak, so schedule error is small off-peak delays aside). |
| 4 | **Baidu dynamic-data DaaS / Moovit Public Transit API** | Real-time bus+metro (Baidu) / real-time arrivals + GTFS-RT (Moovit) | Commercial contract, HMAC/key, sales contact | No | Enterprise-grade | Not viable for a personal app: no self-serve signup, negotiated pricing. |
| 5 | **车来了 / 掌上公交 / 8684** | Realtime *bus* only (Shenzhen bus works); metro static only | Chelaile wrapper: none; others: no open API | Free (bus) | Good for bus | **Dead end for metro.** Use only if the app also wants Shenzhen bus ETAs. |
| 6 | **trains.fyi / any claimed GTFS-RT feed** | Claims live positions | None (web) | Free | **Verified dead: 0 active trains live-checked 2026-12-05 22:07–22:08 CST** | Do not use. |
| 7 | **GitHub scrapers / aggregators** | Static data only in everything found | — | Free | Low / coursework-grade | Dead end for realtime. |

## Could not verify / open questions

- Whether the official mini-program's 列车位置 covers **all** lines (incl. MTR-operated Line 4 and newer lines 13/16/20) or only SZMC-operated ones — Bendibao does not say, and the mini-program itself was not opened (WeChat login not possible in this environment).
- The exact backend endpoints, signing, and rate limits behind 列车位置 / the Amap and Baidu consumer apps — no public documentation exists; only self packet-capture can establish them.
- Whether Baidu's dynamic-data DaaS actually includes Shenzhen Metro realtime (vs. other cities) and at what price — requires a sales enquiry.
- Whether Amap's in-app live metro arrival feature covers Shenzhen specifically (confirmed in-app for Beijing/Shanghai; Shenzhen unconfirmed).
- No crowdsourced or station-display feed exists or is reachable — established by absence of evidence, not by a definitive negative proof.

## Sources

- 深圳本地宝, mini-program 列车位置 feature — https://m.bendibao.com/cyfw/szdtxlsjbcx/ (index)
- 深圳地铁官网, 车厢拥挤度智能显示系统 (2019) — https://www.szmc.net/home/xinwenzhongxin/gongsixinwen/202412/104594.html (index)
- 深圳本地宝, platform-screen crowding Lines 6/7/9/10/11 — http://sz.bendibao.com/jt/20201221/853950.htm (index)
- 深圳地铁 official app, App Store — https://apps.apple.com/tj/app/%E6%B7%B1%E5%9C%B3%E5%9C%B0%E9%93%81-%E5%AE%98%E6%96%B9app/id848926994 (index)
- Amap open platform, 公交信息查询 docs (updated 2026-05-09) — https://lbs.amap.com/api/webservice/guide/api-advanced/bus-inquiry (index)
- Amap Shenzhen metro map (static) — https://w.amap.com/ssr/subway/shenzhen-4403 (index)
- Baidu open platform, 公交路线规划 docs — https://lbsyun.baidu.com/docs/webapi?title=directionlite/guide/webservice-lwrouteplanapi/transit (index)
- Baidu 动态数据 product page — https://lbsyun.baidu.com/products/dynamicdata (index)
- Baidu Maps metro realtime widget evidence (Honor forum, 2026-10-25) — https://club.honor.com/cn/thread-30477890-1-1.html (index)
- Chelaile MCP, GitHub README — https://github.com/PeanutSplash/chelaile-mcp (index, fetched 2026-12-05)
- Chelaile MCP tool docs, "Subway lines are NOT supported" — https://glama.ai/mcp/servers/PeanutSplash/chelaile-mcp (index)
- 掌上公交, App Store — https://apps.apple.com/ca/app/%E6%8E%8A%E4%B8%8A%E5%85%AC%E4%BA%A4-%E5%AE%9E%E6%97%B6%E5%85%AC%E4%BA%A4%E8%BD%A6%E5%9C%B0%E9%93%81%E6%9F%A5%E8%AF%A2/id461317017 (index)
- Moovit API (commercial, HMAC, no self-serve signup) — https://apis.io/providers/moovit/ (index); https://providers.apievangelist.com/providers/moovit/ (index)
- trains.fyi Shenzhen — https://trains.fyi/shenzhen/ (**verified live 2026-12-05 ~22:07–22:08 CST: 0 active trains**)
- TransitFeeds shutdown — https://www.gtfsx.com/transitfeeds/ (index)
- Shenzhen gov open data portal — https://opendata.sz.gov.cn/ (**verified live** 2026-12-05); search results https://opendata.sz.gov.cn/data/search/toSearchPost (**verified live**, query 地铁: 20 resources, 7 API services, all static)
- Working notes: notes/01-official.md, notes/02-amap-baidu.md, notes/03-third-party.md, notes/04-github-aggregators.md, notes/05-opendata.md

*No API endpoints are invented in this report. Every endpoint named is quoted from a cited official doc page; the official mini-program/app backend endpoints are unknown and stated as such.*
