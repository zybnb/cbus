package com.gubhost.cbus;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 车来了式横向线路条：站点沿一条横线排开，车在对应站上方，点站名改目标站，⇄ 换方向
public class LineActivity extends Activity {
    private String lineId, lineName, endSn, stationId, stationName;
    private int targetOrder;
    private double lat, lng;
    private TextView titleTv, etaTv;
    private Button dirBtn;
    private HorizontalScrollView stripScroll;
    private LinearLayout strip;
    private String reverseLineId, reverseEndSn;
    private JSONArray stationsCache;
    private final Map<Integer, JSONObject> busAtCache = new HashMap<Integer, JSONObject>();
    private final List<View> nodeViews = new ArrayList<View>();
    private final Handler handler = new Handler();
    private boolean loading = false;
    private boolean watchMode = false;
    private int pending = 0; // 并行请求计数：detail + realtime 各算一个
    private boolean switchPending = false; // 换方向后，等 detail 回来再按站名定目标站

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    // 风味开关：构建期由 build.sh 生成 Flavor.java 决定，不再按屏幕检测
    private boolean isWatch() {
        return Flavor.WATCH;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        watchMode = isWatch();
        setRequestedOrientation(watchMode
                ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                : ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        Bundle ex = getIntent().getExtras();
        lineId = ex.getString("line_id");
        lineName = ex.getString("line_name");
        endSn = ex.getString("end_sn");
        targetOrder = ex.getInt("target_order");
        stationId = ex.getString("station_id");
        stationName = ex.getString("station_name");
        lat = ex.getDouble("lat");
        lng = ex.getDouble("lng");

        // 笔版排版要紧凑（v1.10）：横屏高度矮（按最少约 240dp 设计），
        // 顶栏按钮 dp(36)、标题 17sp、到站提示 15sp 单行、底部提示 11sp 单行，
        // 固定 chrome 约 81dp，横向线路条（约 90dp）加到站提示在 240dp 里装得下。
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(watchMode ? dp(24) : dp(8), watchMode ? dp(8) : dp(4),
                watchMode ? dp(24) : dp(8), watchMode ? dp(8) : dp(4));
        root.setBackgroundColor(Color.rgb(240, 240, 240));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        if (!watchMode) header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Color.rgb(13, 71, 161));
        header.setPadding(watchMode ? dp(8) : dp(8), watchMode ? dp(4) : dp(2),
                watchMode ? dp(8) : dp(8), watchMode ? dp(4) : dp(2));
        titleTv = new TextView(this);
        titleTv.setTextSize(watchMode ? 13 : 17);
        titleTv.setSingleLine(true);
        titleTv.setEllipsize(TextUtils.TruncateAt.END);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        titleTv.setTextColor(Color.WHITE);
        titleTv.setText(lineName + " 路 → " + endSn);
        header.addView(titleTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        dirBtn = new Button(this);
        dirBtn.setText("⇄ 换方向");
        dirBtn.setMinWidth(0);
        dirBtn.setTextSize(watchMode ? 12 : 14);
        dirBtn.setBackgroundColor(Color.rgb(21, 101, 192));
        dirBtn.setTextColor(Color.WHITE);
        dirBtn.setVisibility(View.GONE); // 有反向线路才显示
        dirBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { switchDirection(); }
        });
        header.addView(dirBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                watchMode ? ViewGroup.LayoutParams.WRAP_CONTENT : dp(36)));
        Button back = new Button(this);
        back.setText("返回");
        back.setMinWidth(0);
        back.setTextSize(watchMode ? 12 : 14);
        back.setBackgroundColor(Color.rgb(21, 101, 192));
        back.setTextColor(Color.WHITE);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        header.addView(back, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                watchMode ? ViewGroup.LayoutParams.WRAP_CONTENT : dp(36)));
        Button refresh = new Button(this);
        refresh.setText("刷新");
        refresh.setMinWidth(0);
        refresh.setTextSize(watchMode ? 12 : 14);
        refresh.setBackgroundColor(Color.rgb(21, 101, 192));
        refresh.setTextColor(Color.WHITE);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { load(true); }
        });
        header.addView(refresh, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                watchMode ? ViewGroup.LayoutParams.WRAP_CONTENT : dp(36)));
        root.addView(header);

        etaTv = new TextView(this);
        etaTv.setTextSize(watchMode ? 12 : 15);
        if (!watchMode) {
            etaTv.setSingleLine(true);
            etaTv.setEllipsize(TextUtils.TruncateAt.END);
        }
        etaTv.setTextColor(Color.rgb(0, 90, 160));
        etaTv.setText("正在加载…");
        root.addView(etaTv);

        // 横向线路条：HorizontalScrollView 里一排站点节点
        stripScroll = new HorizontalScrollView(this);
        stripScroll.setHorizontalScrollBarEnabled(true);
        strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setPadding(0, dp(4), 0, dp(4));
        stripScroll.addView(strip, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        // v1.12 整屏滚动：整页放进 ScrollView，横向条给固定高度（节点约 90dp）
        root.addView(stripScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, watchMode ? dp(104) : dp(110)));

        TextView hintTv = new TextView(this);
        hintTv.setTextSize(11);
        if (!watchMode) {
            hintTv.setSingleLine(true);
            hintTv.setEllipsize(TextUtils.TruncateAt.END);
        }
        hintTv.setTextColor(Color.DKGRAY);
        hintTv.setGravity(Gravity.CENTER);
        hintTv.setText("点站名改目标站 · 左右滑动看全线");
        root.addView(hintTv);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(240, 240, 240));
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
        load(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(tick);
        // 笔和手表都是每 30 秒自动刷新，只在页面可见时跑
        handler.postDelayed(tick, 30000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() { load(true); handler.postDelayed(this, 30000); }
    };

    private void done() {
        if (--pending <= 0) {
            pending = 0;
            loading = false;
        }
    }

    // 换方向：用 detail 返回的反向线路 id；目标站按站名（同名站 sId 也相同）在新方向里找
    private void switchDirection() {
        if (reverseLineId == null || reverseLineId.isEmpty()) return;
        lineId = reverseLineId;
        endSn = reverseEndSn;
        reverseLineId = null;
        reverseEndSn = null;
        dirBtn.setVisibility(View.GONE);
        titleTv.setText(lineName + " 路 → " + endSn);
        etaTv.setText("正在加载…");
        switchPending = true;
        load(false); // 先只拉 detail，目标站定下来再拉 realtime
    }

    private void load(final boolean etaParallel) {
        if (loading) return;
        loading = true;
        pending = etaParallel ? 2 : 1;
        String detailPath = "/v1/lines/detail?city_id=" + Api.CITY_ID
                + "&line_id=" + Api.enc(lineId) + "&lat=" + lat + "&lng=" + lng;
        Api.fetch(this, detailPath, new Api.Callback() {
            @Override
            public void onOk(JSONObject obj) {
                try {
                    stationsCache = obj.getJSONArray("stations");
                    JSONArray buses = obj.optJSONArray("buses");
                    busAtCache.clear();
                    if (buses != null) {
                        for (int i = 0; i < buses.length(); i++) {
                            JSONObject b = buses.getJSONObject(i);
                            busAtCache.put(b.optInt("order"), b);
                        }
                    }
                    JSONObject rev = obj.optJSONObject("reverseDirection");
                    if (rev != null && rev.optString("lineId", "").length() > 0) {
                        reverseLineId = rev.optString("lineId");
                        reverseEndSn = rev.optString("endSn");
                        dirBtn.setVisibility(View.VISIBLE);
                    } else {
                        reverseLineId = null;
                        dirBtn.setVisibility(View.GONE);
                    }
                    if (switchPending) {
                        switchPending = false;
                        // 按站名找目标站（反向站 sId 与正向相同，站名一定相同）
                        boolean found = false;
                        for (int i = 0; i < stationsCache.length(); i++) {
                            JSONObject s = stationsCache.getJSONObject(i);
                            if (stationName.equals(s.optString("sn"))
                                    || stationId.equals(s.optString("sId"))) {
                                targetOrder = s.optInt("order");
                                stationId = s.optString("sId");
                                stationName = s.optString("sn");
                                found = true;
                                break;
                            }
                        }
                        if (!found) targetOrder = obj.optInt("targetOrder", targetOrder);
                        pending++; // 再拉一次 realtime
                        loadEta();
                    }
                    renderStrip();
                } catch (Exception e) {
                    etaTv.setText(watchMode ? "站点数据解析失败" : "站点数据解析失败：" + e.getMessage());
                }
                done();
            }

            @Override
            public void onErr(String msg) {
                switchPending = false;
                etaTv.setText(watchMode ? "加载失败，请检查网络" : "加载失败：" + msg);
                done();
            }
        });
        if (etaParallel) loadEta();
    }

    private void renderStrip() {
        if (stationsCache == null) return;
        strip.removeAllViews();
        nodeViews.clear();
        final int nodeW = watchMode ? dp(56) : dp(72);
        int targetIdx = -1;
        for (int i = 0; i < stationsCache.length(); i++) {
            try {
                final JSONObject s = stationsCache.getJSONObject(i);
                final int order = s.optInt("order");
                final boolean isTarget = order == targetOrder;
                if (isTarget) targetIdx = i;
                JSONObject b = busAtCache.get(order);

                LinearLayout node = new LinearLayout(LineActivity.this);
                node.setOrientation(LinearLayout.VERTICAL);
                node.setGravity(Gravity.CENTER_HORIZONTAL);
                node.setPadding(dp(2), 0, dp(2), 0);
                node.setTag(s);
                node.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        targetOrder = order;
                        stationId = s.optString("sId");
                        stationName = s.optString("sn");
                        renderStrip();
                        if (!loading) loadEta();
                    }
                });

                // 车标区：🚌 + 车号（有车才显示），固定高度保证横线对齐
                LinearLayout busBox = new LinearLayout(LineActivity.this);
                busBox.setOrientation(LinearLayout.VERTICAL);
                busBox.setGravity(Gravity.CENTER_HORIZONTAL);
                TextView busIcon = new TextView(LineActivity.this);
                busIcon.setTextSize(watchMode ? 13 : 14);
                busIcon.setGravity(Gravity.CENTER);
                busIcon.setText(b != null ? "🚌" : "");
                busBox.addView(busIcon);
                TextView busIdTv = new TextView(LineActivity.this);
                busIdTv.setTextSize(watchMode ? 10 : 12);
                busIdTv.setGravity(Gravity.CENTER);
                busIdTv.setSingleLine(true);
                busIdTv.setText(b != null ? b.optString("busId") : "");
                busIdTv.setTextColor(Color.rgb(21, 101, 192));
                busBox.addView(busIdTv);
                node.addView(busBox, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, watchMode ? dp(30) : dp(32)));

                // 圆点行：整段横线 + 圆点压在线上
                RelativeLayout dotRow = new RelativeLayout(LineActivity.this);
                View line = new View(LineActivity.this);
                line.setBackgroundColor(Color.rgb(21, 101, 192));
                RelativeLayout.LayoutParams lineLp = new RelativeLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(3));
                lineLp.addRule(RelativeLayout.CENTER_VERTICAL);
                dotRow.addView(line, lineLp);
                TextView dot = new TextView(LineActivity.this);
                dot.setText("●");
                dot.setTextSize(watchMode ? 14 : 18);
                dot.setTextColor(isTarget ? Color.rgb(180, 0, 0) : Color.rgb(21, 101, 192));
                RelativeLayout.LayoutParams dotLp = new RelativeLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                dotLp.addRule(RelativeLayout.CENTER_IN_PARENT);
                dotRow.addView(dot, dotLp);
                node.addView(dotRow, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(18)));

                // 站名
                TextView nameTv = new TextView(LineActivity.this);
                nameTv.setText(s.optString("sn"));
                nameTv.setTextSize(watchMode ? 12 : 13);
                nameTv.setGravity(Gravity.CENTER);
                nameTv.setMaxLines(2);
                nameTv.setEllipsize(TextUtils.TruncateAt.END);
                nameTv.setTextColor(isTarget ? Color.rgb(180, 0, 0) : Color.BLACK);
                nameTv.setTypeface(isTarget ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                node.addView(nameTv, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                strip.addView(node, new LinearLayout.LayoutParams(nodeW, ViewGroup.LayoutParams.WRAP_CONTENT));
                nodeViews.add(node);
            } catch (Exception ignored) {
            }
        }
        if (targetIdx >= 0) scrollToNode(targetIdx);
    }

    private void scrollToNode(final int idx) {
        stripScroll.post(new Runnable() {
            @Override
            public void run() {
                if (idx < 0 || idx >= nodeViews.size()) return;
                View v = nodeViews.get(idx);
                int x = v.getLeft() + v.getWidth() / 2 - stripScroll.getWidth() / 2;
                stripScroll.smoothScrollTo(Math.max(0, x), 0);
            }
        });
    }

    private void loadEta() {
        String rtPath = "/v1/lines/realtime?city_id=" + Api.CITY_ID
                + "&line_id=" + Api.enc(lineId)
                + "&target_order=" + targetOrder
                + "&station_id=" + Api.enc(stationId)
                + "&lat=" + lat + "&lng=" + lng;
        Api.fetch(this, rtPath, new Api.Callback() {
            @Override
            public void onOk(JSONObject obj) {
                try {
                    JSONArray buses = obj.optJSONArray("buses");
                    if (buses == null || buses.length() == 0) {
                        etaTv.setText("开往 " + stationName + " 方向暂无车辆");
                        done();
                        return;
                    }
                    // buses are ordered far->near in upstream; nearest = smallest distanceToWaitStn
                    JSONObject nearest = null;
                    int best = Integer.MAX_VALUE;
                    for (int i = 0; i < buses.length(); i++) {
                        JSONObject b = buses.getJSONObject(i);
                        int d = b.optInt("distanceToWaitStn", Integer.MAX_VALUE);
                        if (d < best) { best = d; nearest = b; }
                    }
                    if (nearest != null) {
                        JSONObject eta = nearest.optJSONObject("eta");
                        StringBuilder sb = new StringBuilder();
                        sb.append("最近一班 ").append(nearest.optString("busId")).append("：");
                        if (eta != null && eta.optInt("travelTime", -1) >= 0) {
                            sb.append(Api.fmtEta(eta.optInt("travelTime")));
                            String dt = eta.optString("displayTime", "");
                            if (!dt.isEmpty()) sb.append("（").append(dt).append(" 到）");
                        } else if (best == 0) {
                            sb.append("已到站");
                        } else {
                            sb.append("距本站 ").append(Api.fmtDist(best));
                        }
                        int away = targetOrder - nearest.optInt("order");
                        if (away > 0) sb.append(" · 还有 ").append(away).append(" 站");
                        etaTv.setText(sb.toString());
                    }
                } catch (Exception e) {
                    etaTv.setText("到站数据解析失败");
                }
                done();
            }

            @Override
            public void onErr(String msg) {
                etaTv.setText(watchMode ? "到站刷新失败，请检查网络" : "到站刷新失败：" + msg);
                done();
            }
        });
    }
}
