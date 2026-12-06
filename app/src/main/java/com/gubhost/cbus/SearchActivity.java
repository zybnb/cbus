package com.gubhost.cbus;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class SearchActivity extends Activity {
    private EditText input;
    private TextView hintTv;
    private ListView listView;
    private ArrayAdapter<String> adapter;
    private final List<String> labels = new ArrayList<String>();
    private final List<JSONObject> stations = new ArrayList<JSONObject>();
    private final List<JSONObject> lines = new ArrayList<JSONObject>(); // 每项一个方向：lineId/lineName/endSn/isSubway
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
        root.setPadding(watchMode ? dp(24) : 12, watchMode ? dp(8) : 8, watchMode ? dp(24) : 12, watchMode ? dp(8) : 8);

        // 搜索方式切换：按站名 / 按线路
        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        stationModeBtn = new Button(this);
        stationModeBtn.setText("按站名");
        stationModeBtn.setMinWidth(0);
        if (watchMode) stationModeBtn.setTextSize(12);
        stationModeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setMode(0); }
        });
        modeRow.addView(stationModeBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        lineModeBtn = new Button(this);
        lineModeBtn.setText("按线路");
        lineModeBtn.setMinWidth(0);
        if (watchMode) lineModeBtn.setTextSize(12);
        lineModeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setMode(1); }
        });
        modeRow.addView(lineModeBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(modeRow);
        paintModeBtns();

        // 输入框单独占一整行：之前它和搜索/返回两个 Button 挤在一行，
        // Button 默认 minWidth 是 88dp，两个就 176dp，比手表整行（约 157dp）还宽，
        // 输入框被挤到 0 宽，根本看不到（v1.8 照片证实）。白底 + 灰边框，看着就是个输入框。
        input = new EditText(this);
        input.setHint(watchMode ? "输入站名" : "输入站点名，如：平湖、山厦、华强北");
        input.setSingleLine(true);
        input.setTextSize(watchMode ? 14 : 17);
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
        input.setPadding(dp(8), dp(6), dp(8), dp(6));
        input.setMinHeight(dp(40));
        root.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button go = new Button(this);
        go.setText("搜索");
        go.setMinWidth(0);
        if (watchMode) go.setTextSize(12);
        go.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { search(); }
        });
        btnRow.addView(go, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Button back = new Button(this);
        back.setText("返回");
        back.setMinWidth(0);
        if (watchMode) back.setTextSize(12);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        btnRow.addView(back, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(btnRow);

        hintTv = new TextView(this);
        hintTv.setTextSize(watchMode ? 11 : 13);
        hintTv.setTextColor(Color.DKGRAY);
        hintTv.setText("点一个公交站设为我的站点。地铁站暂无实时数据，不能选。");
        root.addView(hintTv);

        listView = new ListView(this);
        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, labels) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                if (v instanceof TextView) ((TextView) v).setTextSize(watchMode ? 14 : 17);
                return v;
            }
        };
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (mode == 1) {
                    openLine(position);
                    return;
                }
                JSONObject s = stations.get(position);
                if (s.optBoolean("isSubway")) {
                    Toast.makeText(SearchActivity.this, "地铁暂无实时到站数据，选不了", Toast.LENGTH_SHORT).show();
                    return;
                }
                SharedPreferences.Editor e = Api.prefs(SearchActivity.this).edit();
                e.putString("station_name", s.optString("sn"));
                e.putString("station_id", s.optString("sId"));
                e.putLong("station_lat", Double.doubleToLongBits(s.optDouble("lat")));
                e.putLong("station_lng", Double.doubleToLongBits(s.optDouble("lng")));
                e.apply();
                Toast.makeText(SearchActivity.this, "已设为：" + s.optString("sn"), Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        root.addView(listView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(root);
    }

    private void setMode(int m) {
        if (mode == m) return;
        mode = m;
        paintModeBtns();
        input.setHint(m == 1
                ? (watchMode ? "输入线路号" : "输入线路号，如：977、M302、B977")
                : (watchMode ? "输入站名" : "输入站点名，如：平湖、山厦、华强北"));
        input.setText("");
        labels.clear();
        stations.clear();
        lines.clear();
        adapter.notifyDataSetChanged();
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
    private void openLine(int position) {
        final JSONObject d = lines.get(position);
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
        hintTv.setText("正在搜索…");
        String path = "/v1/search?city_id=" + Api.CITY_ID + "&keyword=" + Api.enc(kw);
        Api.fetch(this, path, new Api.Callback() {
            @Override
            public void onOk(JSONObject obj) {
                try {
                    labels.clear();
                    stations.clear();
                    lines.clear();
                    if (mode == 1) {
                        // 按线路：同一线路的两个方向各占一行（lineId/startSn/endSn 都在 directions 里）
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
                                    lines.add(row);
                                    labels.add(l.optString("name") + " 路 · "
                                            + dir.optString("startSn") + " → " + dir.optString("endSn")
                                            + (l.optBoolean("isSubway") ? "（地铁）" : ""));
                                }
                            }
                        }
                        adapter.notifyDataSetChanged();
                        hintTv.setText(labels.isEmpty()
                                ? "没找到这条线路，换个线路号试试"
                                : "找到 " + labels.size() + " 个方向，点一个看全线到站");
                    } else {
                        JSONArray arr = obj.optJSONArray("stations");
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject s = arr.getJSONObject(i);
                                stations.add(s);
                                labels.add(s.optString("sn") + (s.optBoolean("isSubway") ? "（地铁站）" : "（公交站）"));
                            }
                        }
                        adapter.notifyDataSetChanged();
                        hintTv.setText(labels.isEmpty()
                                ? "没找到这个站点，换个关键词试试"
                                : "找到 " + labels.size() + " 个站点，点一个设为我的站点");
                    }
                } catch (Exception e) {
                    hintTv.setText(watchMode ? "解析失败，请重试" : "解析失败：" + e.getMessage());
                }
            }

            @Override
            public void onErr(String msg) {
                hintTv.setText(watchMode ? "搜索失败，请检查网络" : "搜索失败：" + msg);
            }
        });
    }
}
