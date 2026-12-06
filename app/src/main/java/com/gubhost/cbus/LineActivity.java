package com.gubhost.cbus;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.text.TextUtils;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LineActivity extends Activity {
    private String lineId, lineName, endSn, stationId, stationName;
    private int targetOrder;
    private double lat, lng;
    private TextView titleTv, etaTv;
    private ListView listView;
    private StationAdapter adapter;
    private final List<String> rows = new ArrayList<String>();
    private final List<Boolean> highlights = new ArrayList<Boolean>();
    private final Handler handler = new Handler();
    private boolean loading = false;
    private boolean watchMode = false;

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

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(watchMode ? dp(24) : 12, watchMode ? dp(8) : 8, watchMode ? dp(24) : 12, watchMode ? dp(8) : 8);
        root.setBackgroundColor(Color.rgb(240, 240, 240));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setBackgroundColor(Color.rgb(13, 71, 161));
        header.setPadding(10, 6, 10, 6);
        titleTv = new TextView(this);
        titleTv.setTextSize(watchMode ? 16 : 20);
        titleTv.setSingleLine(true);
        titleTv.setEllipsize(TextUtils.TruncateAt.END);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        titleTv.setTextColor(Color.WHITE);
        titleTv.setText(lineName + " 路 → " + endSn);
        header.addView(titleTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Button back = new Button(this);
        back.setText("返回");
        if (watchMode) back.setTextSize(14);
        back.setBackgroundColor(Color.rgb(21, 101, 192));
        back.setTextColor(Color.WHITE);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        header.addView(back);
        Button refresh = new Button(this);
        refresh.setText("刷新");
        if (watchMode) refresh.setTextSize(14);
        refresh.setBackgroundColor(Color.rgb(21, 101, 192));
        refresh.setTextColor(Color.WHITE);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { load(); }
        });
        header.addView(refresh);
        root.addView(header);

        etaTv = new TextView(this);
        etaTv.setTextSize(watchMode ? 15 : 17);
        etaTv.setTextColor(Color.rgb(0, 90, 160));
        etaTv.setText("正在加载…");
        root.addView(etaTv);

        listView = new ListView(this);
        adapter = new StationAdapter();
        listView.setAdapter(adapter);
        root.addView(listView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(root);
        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(tick);
        // 手表不自动刷新，省电
        if (!watchMode) handler.postDelayed(tick, 30000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() { load(); handler.postDelayed(this, 30000); }
    };

    private void load() {
        if (loading) return;
        loading = true;
        String detailPath = "/v1/lines/detail?city_id=" + Api.CITY_ID
                + "&line_id=" + Api.enc(lineId) + "&lat=" + lat + "&lng=" + lng;
        Api.fetch(this, detailPath, new Api.Callback() {
            @Override
            public void onOk(JSONObject obj) {
                try {
                    JSONArray stations = obj.getJSONArray("stations");
                    JSONArray buses = obj.optJSONArray("buses");
                    Map<Integer, JSONObject> busAt = new HashMap<Integer, JSONObject>();
                    if (buses != null) {
                        for (int i = 0; i < buses.length(); i++) {
                            JSONObject b = buses.getJSONObject(i);
                            busAt.put(b.optInt("order"), b);
                        }
                    }
                    rows.clear();
                    highlights.clear();
                    for (int i = 0; i < stations.length(); i++) {
                        JSONObject s = stations.getJSONObject(i);
                        int order = s.optInt("order");
                        StringBuilder sb = new StringBuilder();
                        sb.append(order).append(". ").append(s.optString("sn"));
                        if (order == targetOrder) sb.append("  ← 我在这站");
                        JSONObject b = busAt.get(order);
                        if (b != null) {
                            sb.append("   🚌 ").append(b.optString("busId"));
                            sb.append(Api.capacityText(b.optInt("capacity", -1)));
                        }
                        rows.add(sb.toString());
                        highlights.add(order == targetOrder || b != null);
                    }
                    adapter.notifyDataSetChanged();
                    if (targetOrder > 0) listView.setSelection(Math.max(0, targetOrder - 3));
                } catch (Exception e) {
                    etaTv.setText(watchMode ? "站点数据解析失败" : "站点数据解析失败：" + e.getMessage());
                }
                loadEta();
            }

            @Override
            public void onErr(String msg) {
                loading = false;
                etaTv.setText(watchMode ? "加载失败，请检查网络" : "加载失败：" + msg);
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
                loading = false;
                try {
                    JSONArray buses = obj.optJSONArray("buses");
                    if (buses == null || buses.length() == 0) {
                        etaTv.setText("开往 " + stationName + " 方向暂无车辆");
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
            }

            @Override
            public void onErr(String msg) {
                loading = false;
                etaTv.setText(watchMode ? "到站刷新失败，请检查网络" : "到站刷新失败：" + msg);
            }
        });
    }

    private class StationAdapter extends ArrayAdapter<String> {
        StationAdapter() { super(LineActivity.this, 0, rows); }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            TextView tv;
            if (convertView == null) {
                tv = new TextView(LineActivity.this);
                tv.setTextSize(16);
                tv.setPadding(10, 6, 10, 6);
            } else {
                tv = (TextView) convertView;
            }
            tv.setText(rows.get(position));
            boolean hl = highlights.get(position);
            tv.setTextColor(hl ? Color.rgb(180, 0, 0) : Color.BLACK);
            tv.setTypeface(hl ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            return tv;
        }
    }
}
