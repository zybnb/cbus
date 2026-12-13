package com.gubhost.cbus;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SearchActivity extends Activity {
    private EditText input;
    private TextView hintTv;
    private LinearLayout rowsBox;
    // 结果行：kind 0=站点 1=线路方向 2=分隔提示；data 为站点 JSON 或方向 JSON
    private static class Row {
        int kind;
        String label;
        JSONObject data;
        Row(int kind, String label, JSONObject data) {
            this.kind = kind; this.label = label; this.data = data;
        }
    }
    private final List<Row> rows = new ArrayList<Row>();
    private int searchSeq = 0; // 防旧搜索回调串进新搜索/新模式
    private int mode = 0; // 0 按站名，1 按线路
    private Button stationModeBtn, lineModeBtn;
    private boolean watchMode = false;

    // 风味开关：构建期由 build.sh 生成 Flavor.java 决定，不再按屏幕检测
    private boolean isWatch() {
        return Flavor.WATCH;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        watchMode = isWatch();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        // 笔版排版要紧凑（v1.10）：横屏高度矮（按最少约 240dp 设计），
        // 模式行 dp(32) + 输入行 dp(36) + 提示一行 11sp，固定 chrome 约 86dp，
        // 结果列表拿走剩下的高度（约 154dp），不然列表被挤成一条缝选不了站。
        root.setPadding(watchMode ? dp(24) : dp(8), watchMode ? dp(8) : dp(2),
                watchMode ? dp(24) : dp(8), watchMode ? dp(8) : dp(2));

        // 搜索方式切换：按站名 / 按线路
        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        stationModeBtn = new Button(this);
        stationModeBtn.setText("按站名");
        stationModeBtn.setMinWidth(0);
        stationModeBtn.setTextSize(watchMode ? 12 : 14);
        stationModeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setMode(0); }
        });
        modeRow.addView(stationModeBtn, new LinearLayout.LayoutParams(0,
                watchMode ? ViewGroup.LayoutParams.WRAP_CONTENT : dp(32), 1));
        lineModeBtn = new Button(this);
        lineModeBtn.setText("按线路");
        lineModeBtn.setMinWidth(0);
        lineModeBtn.setTextSize(watchMode ? 12 : 14);
        lineModeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setMode(1); }
        });
        modeRow.addView(lineModeBtn, new LinearLayout.LayoutParams(0,
                watchMode ? ViewGroup.LayoutParams.WRAP_CONTENT : dp(32), 1));
        root.addView(modeRow);
        paintModeBtns();

        // 输入框：白底 + 灰边框，看着就是个输入框。
        // 手表上它单独占一整行（v1.9 修的：和两个 88dp 下限的 Button 挤一行会被挤到 0 宽）；
        // 笔版横屏宽度够、高度矮，改成输入框 + 搜索/返回同一行（按钮 setMinWidth(0)，
        // 输入框 weight 1 拿剩下的宽度，不会被挤没），省出一整行的高度给结果列表。
        input = new EditText(this);
        input.setHint(watchMode ? "输入站名" : "输入站点名，如：平湖、山厦、华强北");
        input.setSingleLine(true);
        input.setTextSize(watchMode ? 14 : 15);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    search();
                    return true;
                }
                return false;
            }
        });
        android.graphics.drawable.GradientDrawable inputBg =
                new android.graphics.drawable.GradientDrawable();
        inputBg.setColor(Color.WHITE);
        inputBg.setStroke(dp(1), Color.rgb(158, 158, 158));
        inputBg.setCornerRadius(dp(4));
        input.setBackground(inputBg);
        input.setPadding(dp(8), watchMode ? dp(6) : dp(4), dp(8), watchMode ? dp(6) : dp(4));
        if (watchMode) input.setMinHeight(dp(40));

        Button go = new Button(this);
        go.setText("搜索");
        go.setMinWidth(0);
        go.setTextSize(watchMode ? 12 : 14);
        go.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { search(); }
        });
        Button back = new Button(this);
        back.setText("返回");
        back.setMinWidth(0);
        back.setTextSize(watchMode ? 12 : 14);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });

        if (watchMode) {
            root.addView(input, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout btnRow = new LinearLayout(this);
            btnRow.setOrientation(LinearLayout.HORIZONTAL);
            btnRow.addView(go, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            btnRow.addView(back, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            root.addView(btnRow);
        } else {
            LinearLayout inputRow = new LinearLayout(this);
            inputRow.setOrientation(LinearLayout.HORIZONTAL);
            inputRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
            inputRow.addView(input, new LinearLayout.LayoutParams(0, dp(36), 1));
            inputRow.addView(go, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));
            inputRow.addView(back, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));
            root.addView(inputRow);
        }

        hintTv = new TextView(this);
        hintTv.setTextSize(11);
        if (!watchMode) {
            hintTv.setSingleLine(true);
            hintTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        }
        hintTv.setTextColor(Color.DKGRAY);
        hintTv.setText("点一个公交站设为我的站点。地铁站暂无实时数据，不能选。");
        root.addView(hintTv);

        // v1.12 整屏滚动：模式行/输入框/提示/结果行整页一起滑，不再只有结果区能滑
        rowsBox = new LinearLayout(this);
        rowsBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(rowsBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
    }

    private void setMode(int m) {
        if (mode == m) return;
        mode = m;
        paintModeBtns();
        input.setHint(m == 1
                ? (watchMode ? "输入线路号" : "输入线路号，如：977、M302、B977")
                : (watchMode ? "输入站名" : "输入站点名，如：平湖、山厦、华强北"));
        input.setText("");
        searchSeq++;
        rows.clear();
        renderRows();
        hintTv.setText(m == 1 ? "点一条线路看全线到站，目标站默认首站，进去后点站名可改。"
                : "点一个公交站设为我的站点。地铁站暂无实时数据，不能选。");
    }

    private void paintModeBtns() {
        int on = Color.rgb(21, 101, 192);
        int off = Color.rgb(189, 189, 189);
        stationModeBtn.setBackgroundColor(mode == 0 ? on : off);
        stationModeBtn.setTextColor(Color.WHITE);
        lineModeBtn.setBackgroundColor(mode == 1 ? on : off);
        lineModeBtn.setTextColor(Color.WHITE);
    }

    // 按线路：点一个方向，先拉 detail 拿首站当目标站，再进线路页（进去后点站名可改目标站）
    private void openLine(final JSONObject d) {
        if (d.optBoolean("isSubway")) {
            Toast.makeText(this, "地铁暂无实时到站数据，选不了", Toast.LENGTH_SHORT).show();
            return;
        }
        final String lineId = d.optString("lineId");
        final String lineName = d.optString("lineName");
        final String endSn = d.optString("endSn");
        hintTv.setText("正在打开 " + lineName + " 路…");
        String path = "/v1/lines/detail?city_id=" + Api.CITY_ID
                + "&line_id=" + Api.enc(lineId) + "&lat=0&lng=0";
        Api.fetch(this, path, new Api.Callback() {
            @Override
            public void onOk(JSONObject obj) {
                try {
                    JSONArray st = obj.getJSONArray("stations");
                    if (st.length() == 0) {
                        hintTv.setText("这条线路没有站点数据");
                        return;
                    }
                    JSONObject first = st.getJSONObject(0);
                    android.content.Intent in = new android.content.Intent(
                            SearchActivity.this, LineActivity.class);
                    in.putExtra("line_id", lineId);
                    in.putExtra("line_name", lineName);
                    in.putExtra("end_sn", endSn);
                    in.putExtra("target_order", first.optInt("order", 1));
                    in.putExtra("station_id", first.optString("sId"));
                    in.putExtra("station_name", first.optString("sn"));
                    in.putExtra("lat", first.optDouble("wgsLat", first.optDouble("lat", 0)));
                    in.putExtra("lng", first.optDouble("wgsLng", first.optDouble("lng", 0)));
                    startActivity(in);
                } catch (Exception e) {
                    hintTv.setText(watchMode ? "打开失败，请重试" : "打开失败：" + e.getMessage());
                }
            }

            @Override
            public void onErr(String msg) {
                hintTv.setText(watchMode ? "打开失败，请检查网络" : "打开失败：" + msg);
            }
        });
    }

    private void search() {
        final String kw = input.getText().toString().trim();
        if (kw.isEmpty()) return;
        final int searchMode = mode;
        final int seq = ++searchSeq;
        hintTv.setText("正在搜索…");
        // v1.12 两段合并：精确结果先显示，随后模糊结果去重后追加在后面。
        // 以前只在精确为空时才走模糊，像「丹竹头」精确有 3 个站（含地铁站），
        // 模糊里的丹竹头地铁站①②③就永远出不来（Isaac 实测）。
        String path = "/v1/search?city_id=" + Api.CITY_ID + "&keyword=" + Api.enc(kw);
        Api.fetch(this, path, new Api.Callback() {
            @Override
            public void onOk(JSONObject obj) {
                if (seq != searchSeq) return;
                try {
                    List<Row> exact = parseRows(obj, searchMode);
                    rows.clear();
                    rows.addAll(exact);
                    renderRows();
                    if (exact.isEmpty()) {
                        hintTv.setText("没找到完全匹配的，正在找相近的…");
                    } else {
                        hintTv.setText(foundHint(searchMode, exact.size()));
                    }
                    fetchFuzzy(kw, searchMode, seq, exact.isEmpty());
                } catch (Exception e) {
                    hintTv.setText(watchMode ? "解析失败，请重试" : "解析失败：" + e.getMessage());
                }
            }

            @Override
            public void onErr(String msg) {
                if (seq != searchSeq) return;
                hintTv.setText(watchMode ? "搜索失败，请检查网络" : "搜索失败：" + msg);
            }
        });
    }

    private String foundHint(int searchMode, int n) {
        return searchMode == 1
                ? "找到 " + n + " 个方向，点一个看全线到站"
                : "找到 " + n + " 个站点，点一个设为我的站点";
    }

    // 模糊结果追加：与已显示的精确结果按 sId（站点）/ lineId（方向）去重
    private void fetchFuzzy(final String kw, final int searchMode, final int seq,
                            final boolean exactEmpty) {
        String path = "/v1/search/fuzzy?city_id=" + Api.CITY_ID + "&keyword=" + Api.enc(kw);
        Api.fetch(this, path, new Api.Callback() {
            @Override
            public void onOk(JSONObject obj) {
                if (seq != searchSeq) return;
                try {
                    Set<String> seen = new HashSet<String>();
                    for (Row r : rows) {
                        if (r.kind != 2) seen.add(rowKey(r, searchMode));
                    }
                    List<Row> extras = new ArrayList<Row>();
                    for (Row r : parseRows(obj, searchMode)) {
                        if (seen.add(rowKey(r, searchMode))) extras.add(r);
                    }
                    if (extras.isEmpty()) {
                        if (exactEmpty) {
                            hintTv.setText(searchMode == 1
                                    ? "没找到这条线路，换个线路号试试"
                                    : "没找到这个站点，换个关键词试试");
                        }
                        return;
                    }
                    if (!exactEmpty) {
                        rows.add(new Row(2, "—— 更多相近结果 ——", null));
                    }
                    rows.addAll(extras);
                    renderRows();
                    int total = 0;
                    for (Row r : rows) if (r.kind != 2) total++;
                    hintTv.setText(exactEmpty
                            ? "没找到完全匹配的，下面是相近的（" + total
                                    + (searchMode == 1 ? " 个方向）" : " 个站点）")
                            : foundHint(searchMode, total));
                } catch (Exception ignored) {
                    // 模糊追加失败不影响已显示的精确结果
                }
            }

            @Override
            public void onErr(String msg) {
                if (seq != searchSeq) return;
                if (exactEmpty) {
                    hintTv.setText(searchMode == 1
                            ? "没找到这条线路，换个线路号试试"
                            : "没找到这个站点，换个关键词试试");
                }
            }
        });
    }

    private String rowKey(Row r, int searchMode) {
        if (searchMode == 1) return "L:" + r.data.optString("lineId");
        String sid = r.data.optString("sId");
        return "S:" + (sid.isEmpty() ? r.data.optString("sn") : sid);
    }

    // 把 /v1/search 或 /v1/search/fuzzy 的 JSON 变成结果行（两者结构一致）
    private List<Row> parseRows(JSONObject obj, int searchMode) throws Exception {
        List<Row> out = new ArrayList<Row>();
        if (searchMode == 1) {
            JSONArray arr = obj.optJSONArray("lines");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject l = arr.getJSONObject(i);
                    JSONArray dirs = l.optJSONArray("directions");
                    if (dirs == null || dirs.length() == 0) continue;
                    for (int j = 0; j < dirs.length(); j++) {
                        JSONObject dir = dirs.getJSONObject(j);
                        JSONObject row = new JSONObject();
                        row.put("lineId", dir.optString("lineId"));
                        row.put("lineName", l.optString("name"));
                        row.put("startSn", dir.optString("startSn"));
                        row.put("endSn", dir.optString("endSn"));
                        row.put("isSubway", l.optBoolean("isSubway"));
                        out.add(new Row(1, l.optString("name") + " 路 · "
                                + dir.optString("startSn") + " → " + dir.optString("endSn")
                                + (l.optBoolean("isSubway") ? "（地铁·无实时）" : ""), row));
                    }
                }
            }
        } else {
            JSONArray arr = obj.optJSONArray("stations");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject st = arr.getJSONObject(i);
                    // 地铁站也要显示（标明无实时），不能藏起来；点它弹提示
                    out.add(new Row(0, st.optString("sn")
                            + (st.optBoolean("isSubway") ? "（地铁·无实时）" : "（公交站）"), st));
                }
            }
        }
        return out;
    }

    private void renderRows() {
        rowsBox.removeAllViews();
        for (final Row r : rows) {
            TextView tv = new TextView(this);
            tv.setText(r.label);
            if (r.kind == 2) {
                tv.setTextSize(11);
                tv.setTextColor(Color.GRAY);
                tv.setGravity(android.view.Gravity.CENTER);
                tv.setPadding(dp(10), dp(8), dp(10), dp(2));
            } else {
                tv.setTextSize(watchMode ? 14 : 15);
                tv.setTextColor(Color.BLACK);
                tv.setBackgroundColor(Color.WHITE);
                tv.setPadding(dp(10), dp(6), dp(10), dp(6));
                tv.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { onRowClick(r); }
                });
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (r.kind != 2) lp.topMargin = dp(4);
            rowsBox.addView(tv, lp);
        }
    }

    private void onRowClick(Row r) {
        if (r.kind == 1) {
            openLine(r.data);
            return;
        }
        JSONObject st = r.data;
        if (st.optBoolean("isSubway")) {
            Toast.makeText(this, "地铁暂无实时到站数据，选不了", Toast.LENGTH_SHORT).show();
            return;
        }
        SharedPreferences.Editor e = Api.prefs(this).edit();
        e.putString("station_name", st.optString("sn"));
        e.putString("station_id", st.optString("sId"));
        e.putLong("station_lat", Double.doubleToLongBits(st.optDouble("lat")));
        e.putLong("station_lng", Double.doubleToLongBits(st.optDouble("lng")));
        e.apply();
        Toast.makeText(this, "已设为：" + st.optString("sn"), Toast.LENGTH_SHORT).show();
        finish();
    }
}
