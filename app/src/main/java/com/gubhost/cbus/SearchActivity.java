package com.gubhost.cbus;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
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

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        input = new EditText(this);
        input.setHint("输入站点名，如：平湖、山厦、华强北");
        input.setSingleLine(true);
        input.setTextSize(watchMode ? 16 : 17);
        row.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Button go = new Button(this);
        go.setText("搜索");
        if (watchMode) go.setTextSize(14);
        go.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { search(); }
        });
        row.addView(go);
        Button back = new Button(this);
        back.setText("返回");
        if (watchMode) back.setTextSize(14);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        row.addView(back);
        root.addView(row);

        hintTv = new TextView(this);
        hintTv.setTextSize(watchMode ? 12 : 13);
        hintTv.setTextColor(Color.DKGRAY);
        hintTv.setText("点一个公交站设为我的站点。地铁站暂无实时数据，不能选。");
        root.addView(hintTv);

        listView = new ListView(this);
        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, labels) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                if (v instanceof TextView) ((TextView) v).setTextSize(watchMode ? 16 : 17);
                return v;
            }
        };
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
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
