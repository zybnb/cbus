package com.gubhost.penbus;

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(12, 8, 12, 8);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        input = new EditText(this);
        input.setHint("输入站点名，如：平湖、山厦、华强北");
        input.setSingleLine(true);
        input.setTextSize(17);
        row.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Button go = new Button(this);
        go.setText("搜索");
        go.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { search(); }
        });
        row.addView(go);
        Button back = new Button(this);
        back.setText("返回");
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        row.addView(back);
        root.addView(row);

        hintTv = new TextView(this);
        hintTv.setTextSize(13);
        hintTv.setTextColor(Color.DKGRAY);
        hintTv.setText("点一个公交站设为我的站点。地铁站暂无实时数据，不能选。");
        root.addView(hintTv);

        listView = new ListView(this);
        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, labels);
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
                    hintTv.setText("解析失败：" + e.getMessage());
                }
            }

            @Override
            public void onErr(String msg) {
                hintTv.setText("搜索失败：" + msg);
            }
        });
    }
}
