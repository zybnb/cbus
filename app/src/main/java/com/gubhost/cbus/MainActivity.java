package com.gubhost.cbus;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.view.Gravity;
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

import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.drawable.ColorDrawable;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int LOC_REQ = 1001;
    private TextView stationTv, statusTv;
    private ListView listView;
    private LineAdapter adapter;
    private final List<LineItem> items = new ArrayList<LineItem>();
    private final Handler handler = new Handler();
    private boolean loading = false;
    private boolean watchMode = false;
    private boolean locating = false;
    private LocationManager locationManager;
    private LocationListener locationListener;
    // 融合定位（只给手表用）：Play Services 的 Fused Location，室内靠 WiFi 定位
    private FusedLocator fusedLocator;
    private boolean fusedPhase = false;
    // 本次位置来源：融合定位 / GPS / 网络定位 / GPS 缓存 / 网络缓存（写日志，也显示在状态栏）
    private String locSource = "";
    // 诊断用：本次定位开始时看到的 provider 清单与缓存位置（写进日志，也显示在失败文案里）
    private String locDiag = "";

    static class LineItem {
        String lineId, name, endSn, status, firstTime, lastTime;
        int targetOrder;
        String targetStationId;
        JSONArray buses;
    }

    private SharedPreferences prefs() { return Api.prefs(this); }
    private String stationName() { return prefs().getString("station_name", ""); }
    private String stationId() { return prefs().getString("station_id", ""); }
    private boolean hasStation() { return stationId() != null && !stationId().isEmpty(); }
    private double stationLat() { return Double.longBitsToDouble(prefs().getLong("station_lat", 0)); }
    private double stationLng() { return Double.longBitsToDouble(prefs().getLong("station_lng", 0)); }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 自动检测设备：圆屏或最小宽度 < 240dp 视为手表，其余按词典笔横屏处理
        watchMode = isWatch();
        if (watchMode) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            buildWatchUI();
        } else {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
            buildPenUI();
        }
    }

    // 风味开关：构建期由 build.sh 生成 Flavor.java 决定，不再按屏幕检测
    private boolean isWatch() {
        return Flavor.WATCH;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    // ---------- 手表竖屏 UI（TicWatch C2：360×360 圆屏，大字、手动刷新、省电） ----------

    private void buildWatchUI() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(240, 240, 240));
        root.setPadding(dp(24), dp(8), dp(24), dp(8));

        stationTv = new TextView(this);
        stationTv.setTextSize(16);
        stationTv.setTypeface(Typeface.DEFAULT_BOLD);
        stationTv.setTextColor(Color.WHITE);
        stationTv.setText("定位中…");
        stationTv.setSingleLine(true);
        stationTv.setEllipsize(TextUtils.TruncateAt.END);
        stationTv.setGravity(Gravity.CENTER);
        stationTv.setPadding(dp(8), dp(6), dp(8), dp(6));
        stationTv.setBackgroundColor(Color.rgb(13, 71, 161));
        root.addView(stationTv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        statusTv = new TextView(this);
        statusTv.setTextSize(11);
        statusTv.setSingleLine(true);
        statusTv.setEllipsize(TextUtils.TruncateAt.END);
        statusTv.setGravity(Gravity.CENTER);
        statusTv.setTextColor(Color.DKGRAY);
        root.addView(statusTv);

        listView = new ListView(this);
        listView.setDivider(new ColorDrawable(Color.TRANSPARENT));
        listView.setDividerHeight(dp(6));
        adapter = new LineAdapter();
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                openLine(position);
            }
        });
        root.addView(listView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button refreshBtn = new Button(this);
        refreshBtn.setText("刷新");
        refreshBtn.setTextSize(13);
        styleHeaderBtn(refreshBtn);
        refreshBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { load(); }
        });
        btnRow.addView(refreshBtn, new LinearLayout.LayoutParams(0, dp(36), 1));
        Button locateBtn = new Button(this);
        locateBtn.setText("定位");
        locateBtn.setTextSize(13);
        styleHeaderBtn(locateBtn);
        locateBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { locateAndLoad(); }
        });
        btnRow.addView(locateBtn, new LinearLayout.LayoutParams(0, dp(36), 1));
        root.addView(btnRow);

        Button searchBtn = new Button(this);
        searchBtn.setText("换站");
        searchBtn.setTextSize(13);
        styleHeaderBtn(searchBtn);
        searchBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SearchActivity.class));
            }
        });
        root.addView(searchBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));

        setContentView(root);
    }

    private void openLine(int position) {
        LineItem it = items.get(position);
        Intent in = new Intent(MainActivity.this, LineActivity.class);
        in.putExtra("line_id", it.lineId);
        in.putExtra("line_name", it.name);
        in.putExtra("end_sn", it.endSn);
        in.putExtra("target_order", it.targetOrder);
        in.putExtra("station_id", it.targetStationId);
        in.putExtra("station_name", stationName());
        in.putExtra("lat", stationLat());
        in.putExtra("lng", stationLng());
        startActivity(in);
    }

    // ---------- 词典笔横屏 UI ----------

    private void buildPenUI() {
        // 笔版排版要紧凑（v1.10）：词典笔横屏高度很矮（按最少约 240dp 设计），
        // 之前顶栏四个默认高度的按钮 + 大字站名 + 状态行把列表挤成一条缝，
        // 滑不动也点不中（Isaac 笔上首测：往下滑不到、根本选不了站点）。
        // 现在顶栏压到 dp(36) 按钮 + 18sp 站名、状态行 12sp 单行，
        // 固定 chrome 约 63dp（240dp 的约 26%），剩下的高度全给列表。
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(8), dp(4), dp(8), dp(4));
        root.setBackgroundColor(Color.rgb(240, 240, 240));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Color.rgb(13, 71, 161));
        header.setPadding(dp(8), dp(2), dp(8), dp(2));
        stationTv = new TextView(this);
        stationTv.setTextSize(18);
        stationTv.setTypeface(Typeface.DEFAULT_BOLD);
        stationTv.setTextColor(Color.WHITE);
        stationTv.setSingleLine(true);
        stationTv.setEllipsize(TextUtils.TruncateAt.END);
        stationTv.setText("定位中…");
        header.addView(stationTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        Button refreshBtn = new Button(this);
        refreshBtn.setText("刷新");
        refreshBtn.setTextSize(14);
        styleHeaderBtn(refreshBtn);
        refreshBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { load(); }
        });
        header.addView(refreshBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));

        Button locateBtn = new Button(this);
        locateBtn.setText("定位");
        locateBtn.setTextSize(14);
        styleHeaderBtn(locateBtn);
        locateBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { locateAndLoad(); }
        });
        header.addView(locateBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));

        Button searchBtn = new Button(this);
        searchBtn.setText("换站");
        searchBtn.setTextSize(14);
        styleHeaderBtn(searchBtn);
        searchBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SearchActivity.class));
            }
        });
        header.addView(searchBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));

        Button serverBtn = new Button(this);
        serverBtn.setText("服务器");
        serverBtn.setTextSize(14);
        styleHeaderBtn(serverBtn);
        serverBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showServerDialog(); }
        });
        header.addView(serverBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));
        root.addView(header);

        statusTv = new TextView(this);
        statusTv.setTextSize(12);
        statusTv.setSingleLine(true);
        statusTv.setEllipsize(TextUtils.TruncateAt.END);
        statusTv.setTextColor(Color.DKGRAY);
        root.addView(statusTv);

        listView = new ListView(this);
        listView.setDivider(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        listView.setDividerHeight(dp(4));
        adapter = new LineAdapter();
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                LineItem it = items.get(position);
                Intent in = new Intent(MainActivity.this, LineActivity.class);
                in.putExtra("line_id", it.lineId);
                in.putExtra("line_name", it.name);
                in.putExtra("end_sn", it.endSn);
                in.putExtra("target_order", it.targetOrder);
                in.putExtra("station_id", it.targetStationId);
                in.putExtra("station_name", stationName());
                in.putExtra("lat", stationLat());
                in.putExtra("lng", stationLng());
                startActivity(in);
            }
        });
        root.addView(listView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasStation()) {
            stationTv.setText(stationName());
            load();
            handler.removeCallbacks(tick);
            // 笔和手表都是每 30 秒自动刷新，只在页面可见时跑
            handler.postDelayed(tick, 30000);
        } else {
            locateAndLoad();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
        stopLocating();
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            load();
            handler.postDelayed(this, 30000);
        }
    };

    private static void styleHeaderBtn(Button b) {
        b.setBackgroundColor(Color.rgb(21, 101, 192));
        b.setTextColor(Color.WHITE);
        // Button 默认 minWidth 是 88dp：横排里两个按钮就 176dp，比手表整行（约 157dp）还宽，
        // 会把同行的其它内容挤没（搜索页的输入框就是这么被挤到 0 宽的）。去掉下限，宽全由 weight 定。
        b.setMinWidth(0);
    }

    // ---------- WiFi 定位（Network Provider），不用 GPS，不用固定站 ----------

    private void locateAndLoad() {
        if (locating) return;
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                        != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION}, LOC_REQ);
            return;
        }
        startLocating();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOC_REQ) {
            boolean granted = false;
            for (int r : grantResults) {
                if (r == PackageManager.PERMISSION_GRANTED) { granted = true; break; }
            }
            if (granted) {
                startLocating();
            } else {
                // 权限被拒：有上次站点就用它，没才去搜索页
                android.util.Log.w("Cbus", "locate failed: permission denied");
                Toast.makeText(this, "没给定位权限", Toast.LENGTH_LONG).show();
                loadSavedOrSearch("定位权限没给");
            }
        }
    }

    private void startLocating() {
        locating = true;
        fusedPhase = false;
        stationTv.setText("定位中…");
        statusTv.setText(watchMode ? "正在用融合定位…" : "正在用 WiFi 定位（不用 GPS）…");
        if (watchMode) {
            // 手表先试融合定位（Play Services Fused Location）：墨迹天气就是走这个，
            // 室内靠 WiFi 定位几秒就有；系统 NETWORK_PROVIDER 在这只手表上基本没有，
            // GPS 室内又锁不上，所以 v1.7/v1.8 的系统定位一直超时。融合不行再走系统定位。
            try {
                fusedLocator = new FusedLocator(this);
                boolean attempted = fusedLocator.tryLocate(new FusedLocator.Callback() {
                    @Override
                    public void onLocation(Location loc) {
                        if (!locating || !fusedPhase) return;
                        stopLocating();
                        android.util.Log.i("Cbus", "locate ok (fused): lat=" + loc.getLatitude()
                                + " lng=" + loc.getLongitude());
                        useLocation(loc, "融合定位");
                    }

                    @Override
                    public void onUnavailable(String why) {
                        if (!locating || !fusedPhase) return;
                        android.util.Log.w("Cbus", "fused unavailable: " + why
                                + "，改走系统定位");
                        fusedPhase = false;
                        fusedLocator = null;
                        startLegacyLocating();
                    }
                });
                if (attempted) {
                    fusedPhase = true;
                    handler.postDelayed(locTimeout, 12000);
                    return;
                }
            } catch (Throwable t) {
                android.util.Log.w("Cbus", "fused init failed", t);
            }
            fusedLocator = null;
            fusedPhase = false;
        }
        startLegacyLocating();
    }

    // 原有的系统定位流程（GPS + 网络并行，先到的先用），融合定位走不通时才到这里
    private void startLegacyLocating() {
        handler.removeCallbacks(locTimeout);
        statusTv.setText(watchMode ? "正在定位（GPS + WiFi）…" : "正在用 WiFi 定位（不用 GPS）…");
        try {
            locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
            if (locationManager == null) {
                throw new IllegalStateException("没有定位服务");
            }
            // 诊断：先记下设备上实际有哪些 provider、缓存位置有没有值
            locDiag = providerSummary();
            Location last = null;
            Location gLast = null, nLast = null;
            try {
                if (locationManager.getAllProviders().contains(LocationManager.GPS_PROVIDER)) {
                    gLast = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                }
                if (locationManager.getAllProviders().contains(LocationManager.NETWORK_PROVIDER)) {
                    nLast = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                }
                last = fresher(gLast, nLast);
            } catch (SecurityException ignored) {
            }
            android.util.Log.w("Cbus", "locate start: providers=" + locDiag
                    + " lastKnown gps=" + lastKnownDesc(gLast)
                    + " net=" + lastKnownDesc(nLast));
            if (last != null && System.currentTimeMillis() - last.getTime() < 10 * 60 * 1000) {
                locating = false;
                android.util.Log.i("Cbus", "locate ok (cache): age="
                        + ((System.currentTimeMillis() - last.getTime()) / 1000) + "s");
                useLocation(last, last == gLast ? "GPS 缓存" : "网络缓存");
                return;
            }
            locationListener = new LocationListener() {
                @Override public void onLocationChanged(Location location) {
                    android.util.Log.i("Cbus", "locate ok (live): provider=" + location.getProvider()
                            + " lat=" + location.getLatitude() + " lng=" + location.getLongitude());
                    stopLocating();
                    useLocation(location, LocationManager.GPS_PROVIDER.equals(location.getProvider())
                            ? "GPS" : "网络定位");
                }
                @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
                @Override public void onProviderEnabled(String provider) {}
                @Override public void onProviderDisabled(String provider) {}
            };
            // 手表：GPS 和网络定位同时要，先到的先用（室内 GPS 冷启动基本定不上，
            // 墨迹天气就是走网络定位所以室内也很快）；词典笔只有 WiFi，只用网络定位
            boolean requested = false;
            if (watchMode
                    && locationManager.getAllProviders().contains(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER, 0, 0, locationListener);
                requested = true;
            }
            if (locationManager.getAllProviders().contains(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER, 0, 0, locationListener);
                requested = true;
            }
            if (!requested) {
                throw new IllegalStateException("设备无定位服务（" + locDiag + "）");
            }
            handler.postDelayed(locTimeout, 12000);
        } catch (Exception e) {
            locating = false;
            // 具体原因显示出来：无定位服务时带上实际存在的 provider 清单
            String reason = "定位失败：" + e.getMessage();
            android.util.Log.w("Cbus", "locate failed: " + e.getMessage()
                    + " providers=" + locDiag, e);
            statusTv.setText(watchMode ? shortLocReason(reason) : reason);
            Toast.makeText(this, "定位失败", Toast.LENGTH_LONG).show();
            loadSavedOrSearch(reason);
        }
    }

    // 手表屏幕小：失败原因只留关键句（provider 清单保留，完整信息在日志里）
    private String shortLocReason(String reason) {
        if (reason == null) return "定位失败";
        if (reason.contains("无定位服务")) return reason;
        if (reason.contains("超时")) return reason;
        if (reason.length() <= 20) return reason;
        return "定位失败";
    }

    // 记住上次站点：定位失败/超时/没给权限时自动用它，不用每次都手动搜。
    // 有保存的站点就直接加载它并显示原因；没有保存的站点也不自动跳搜索页了
    // （v1.9 改：留在主界面显示失败原因，诊断才看得见，点「换站」再去搜）。
    private void loadSavedOrSearch(String reason) {
        android.util.Log.w("Cbus", "locate failed, fallback check: reason=" + reason
                + " saved=" + (hasStation() ? stationName() + "/" + stationId() : "none"));
        if (hasStation()) {
            stationTv.setText(stationName());
            statusTv.setText(reason + "，已用上次站点：" + stationName());
            load();
            handler.removeCallbacks(tick);
            handler.postDelayed(tick, 30000);
        } else {
            stationTv.setText("定位失败");
            statusTv.setText(watchMode ? shortLocReason(reason) : reason);
            android.util.Log.w("Cbus", "locate failed, no saved station, staying on main screen");
        }
    }

    // 定位诊断：当前设备实际存在的 provider 清单（GPS / 网络 / 一个都没有）
    private String providerSummary() {
        if (locationManager == null) return "未知";
        java.util.List<String> all = locationManager.getAllProviders();
        boolean gps = all.contains(LocationManager.GPS_PROVIDER);
        boolean net = all.contains(LocationManager.NETWORK_PROVIDER);
        if (gps && net) return "GPS+网络";
        if (gps) return "仅GPS";
        if (net) return "仅网络";
        return "无定位服务";
    }

    private static String lastKnownDesc(Location l) {
        if (l == null) return "无缓存";
        long ageMin = (System.currentTimeMillis() - l.getTime()) / 60000;
        return "有缓存（" + ageMin + "分钟前）";
    }
    private static Location fresher(Location a, Location b) {
        if (a == null) return b;
        if (b == null) return a;
        return a.getTime() >= b.getTime() ? a : b;
    }

    private final Runnable locTimeout = new Runnable() {
        @Override
        public void run() {
            if (!locating) return;
            if (fusedPhase) {
                // 融合定位 12 秒没回来：取消它，改走系统定位（再给 12 秒）
                android.util.Log.w("Cbus", "fused timeout 12s, falling back to legacy");
                try {
                    if (fusedLocator != null) fusedLocator.cancel();
                } catch (Throwable ignored) {
                }
                fusedPhase = false;
                fusedLocator = null;
                statusTv.setText("融合定位超时，改用系统定位…");
                startLegacyLocating();
                return;
            }
            stopLocating();
            // 超时也要说清：等了 12 秒，两个 provider 一个回调都没回来，当时设备上有哪些 provider
            String reason = "定位超时：12 秒没拿到位置（" + locDiag + "）";
            android.util.Log.w("Cbus", "locate timeout: " + reason);
            statusTv.setText(watchMode ? "定位超时 12 秒（" + locDiag + "）" : reason);
            Toast.makeText(MainActivity.this, "定位超时", Toast.LENGTH_LONG).show();
            loadSavedOrSearch(reason);
        }
    };

    private void stopLocating() {
        locating = false;
        fusedPhase = false;
        handler.removeCallbacks(locTimeout);
        if (fusedLocator != null) {
            try {
                fusedLocator.cancel();
            } catch (Throwable ignored) {
            }
            fusedLocator = null;
        }
        if (locationManager != null && locationListener != null) {
            try {
                locationManager.removeUpdates(locationListener);
            } catch (Exception ignored) {
            }
        }
        locationListener = null;
    }

    private void useLocation(final Location loc, final String src) {
        locSource = src;
        android.util.Log.i("Cbus", "useLocation source=" + src
                + " lat=" + loc.getLatitude() + " lng=" + loc.getLongitude());
        // 拿定位到的最近一站作为当前站，存下来（只是上次定位结果，不写死站名）
        String path = "/v1/stops/nearby?city_id=" + Api.CITY_ID
                + "&lat=" + loc.getLatitude() + "&lng=" + loc.getLongitude();
        Api.fetch(this, path, new Api.Callback() {
            @Override
            public void onOk(JSONObject obj) {
                try {
                    JSONArray stops = obj.getJSONArray("stops");
                    if (stops.length() == 0) {
                        statusTv.setText("附近没有公交站，请手动选站");
                        startActivity(new Intent(MainActivity.this, SearchActivity.class));
                        return;
                    }
                    JSONObject nearest = stops.getJSONObject(0);
                    SharedPreferences.Editor e = prefs().edit();
                    e.putString("station_name", nearest.optString("sn"));
                    e.putString("station_id", nearest.optString("sId"));
                    e.putLong("station_lat", Double.doubleToLongBits(loc.getLatitude()));
                    e.putLong("station_lng", Double.doubleToLongBits(loc.getLongitude()));
                    e.apply();
                    stationTv.setText(nearest.optString("sn"));
                    load();
                    handler.removeCallbacks(tick);
                    handler.postDelayed(tick, 30000);
                } catch (Exception ex) {
                    statusTv.setText(watchMode ? "站点解析失败，请重试" : "定位到了，但站点解析失败：" + ex.getMessage());
                }
            }

            @Override
            public void onErr(String msg) {
                statusTv.setText(watchMode ? "查附近站点失败，请检查网络" : "定位到了，但查附近站点失败：" + msg);
            }
        });
    }

    // ---------- 其余 ----------

    private void showServerDialog() {
        final EditText et = new EditText(this);
        et.setText(Api.base(this));
        et.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle("数据服务器地址")
                .setView(et)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        SharedPreferences.Editor e = Api.prefs(MainActivity.this).edit();
                        e.putString("base_url", et.getText().toString().trim());
                        e.apply();
                        load();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void load() {
        if (loading || !hasStation()) return;
        loading = true;
        statusTv.setText("正在刷新…");
        String path = "/v1/stops/nearby?city_id=" + Api.CITY_ID
                + "&lat=" + stationLat() + "&lng=" + stationLng();
        Api.fetch(this, path, new Api.Callback() {
            @Override
            public void onOk(JSONObject obj) {
                loading = false;
                try {
                    JSONArray stops = obj.getJSONArray("stops");
                    JSONObject mine = null;
                    for (int i = 0; i < stops.length(); i++) {
                        JSONObject s = stops.getJSONObject(i);
                        if (stationId().equals(s.optString("sId"))) { mine = s; break; }
                    }
                    if (mine == null && stops.length() > 0) mine = stops.getJSONObject(0);
                    items.clear();
                    if (mine != null) {
                        JSONArray lines = mine.optJSONArray("lines");
                        if (lines != null) {
                            for (int i = 0; i < lines.length(); i++) {
                                JSONObject l = lines.getJSONObject(i);
                                LineItem it = new LineItem();
                                it.lineId = l.optString("lineId");
                                it.name = l.optString("name");
                                it.endSn = l.optString("endSn");
                                it.status = l.optString("status");
                                it.firstTime = l.optString("firstTime");
                                it.lastTime = l.optString("lastTime");
                                it.targetOrder = l.optInt("targetOrder");
                                it.targetStationId = l.optString("targetStationId", stationId());
                                it.buses = l.optJSONArray("buses");
                                items.add(it);
                            }
                        }
                    }
                    adapter.notifyDataSetChanged();
                    // 记住上次站点（含它在第一条线路上的站序，供下次定位失败时直接用）
                    if (!items.isEmpty()) {
                        prefs().edit().putInt("station_order", items.get(0).targetOrder).apply();
                    }
                    statusTv.setText(watchMode
                            ? "更新于 " + new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date())
                            + (locSource.isEmpty() ? "" : "（" + locSource + "）")
                            : "深圳 · " + items.size() + " 条线路 · 更新于 "
                            + new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date())
                            + " · 每30秒自动刷新");
                } catch (Exception e) {
                    statusTv.setText(watchMode ? "数据解析失败，请重试" : "数据解析失败：" + e.getMessage());
                }
            }

            @Override
            public void onErr(String msg) {
                loading = false;
                statusTv.setText(watchMode ? "刷新失败，请检查网络" : "刷新失败：" + msg + "（检查 WiFi 后点刷新重试）");
            }
        });
    }

    private class LineAdapter extends ArrayAdapter<LineItem> {
        LineAdapter() { super(MainActivity.this, 0, items); }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (watchMode) return watchRow(position, convertView, parent);
            LinearLayout row;
            TextView lineTv, destTv, etaTv, subTv;
            if (convertView == null) {
                // 笔版行也要紧凑（v1.10）：横屏高度矮，行高约 51dp，
                // 240dp 高的屏幕上列表区约 177dp，能看到 3 行多、能滑。
                row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setBackgroundColor(Color.WHITE);
                row.setPadding(dp(10), dp(6), dp(10), dp(6));

                LinearLayout left = new LinearLayout(MainActivity.this);
                left.setOrientation(LinearLayout.VERTICAL);
                lineTv = new TextView(MainActivity.this);
                lineTv.setTextSize(20);
                lineTv.setTypeface(Typeface.DEFAULT_BOLD);
                lineTv.setTextColor(Color.rgb(13, 71, 161));
                destTv = new TextView(MainActivity.this);
                destTv.setTextSize(12);
                destTv.setSingleLine(true);
                destTv.setEllipsize(TextUtils.TruncateAt.END);
                destTv.setTextColor(Color.rgb(90, 90, 90));
                left.addView(lineTv);
                left.addView(destTv);

                LinearLayout right = new LinearLayout(MainActivity.this);
                right.setOrientation(LinearLayout.VERTICAL);
                right.setGravity(android.view.Gravity.RIGHT);
                etaTv = new TextView(MainActivity.this);
                etaTv.setTextSize(18);
                etaTv.setTypeface(Typeface.DEFAULT_BOLD);
                etaTv.setTextColor(Color.rgb(21, 101, 192));
                subTv = new TextView(MainActivity.this);
                subTv.setTextSize(12);
                subTv.setSingleLine(true);
                subTv.setEllipsize(TextUtils.TruncateAt.END);
                subTv.setTextColor(Color.rgb(90, 90, 90));
                subTv.setGravity(android.view.Gravity.RIGHT);
                right.addView(etaTv);
                right.addView(subTv);

                row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
                row.addView(right, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                row.setTag(new TextView[]{lineTv, destTv, etaTv, subTv});
            } else {
                row = (LinearLayout) convertView;
                TextView[] tvs = (TextView[]) row.getTag();
                lineTv = tvs[0];
                destTv = tvs[1];
                etaTv = tvs[2];
                subTv = tvs[3];
            }
            LineItem it = items.get(position);
            lineTv.setText(it.name + " 路");
            destTv.setText("前往 · " + it.endSn);
            String[] eta = describe(it);
            etaTv.setText(eta[0]);
            subTv.setText(eta[1]);
            return row;
        }
    }

    // 手表行：竖排大字，线路号 + 目的地 + 到站时间
    private View watchRow(int position, View convertView, ViewGroup parent) {
        LinearLayout row;
        TextView title, dest, eta;
        if (convertView == null) {
            row = new LinearLayout(MainActivity.this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundColor(Color.WHITE);
            row.setPadding(dp(8), dp(6), dp(8), dp(6));
            title = new TextView(MainActivity.this);
            title.setTextSize(15);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(Color.rgb(13, 71, 161));
            dest = new TextView(MainActivity.this);
            dest.setTextSize(11);
            dest.setTextColor(Color.rgb(90, 90, 90));
            eta = new TextView(MainActivity.this);
            eta.setTextSize(15);
            eta.setTypeface(Typeface.DEFAULT_BOLD);
            eta.setTextColor(Color.rgb(21, 101, 192));
            row.addView(title);
            row.addView(dest);
            row.addView(eta);
            row.setTag(new TextView[]{title, dest, eta});
        } else {
            row = (LinearLayout) convertView;
            TextView[] tvs = (TextView[]) row.getTag();
            title = tvs[0];
            dest = tvs[1];
            eta = tvs[2];
        }
        LineItem it = items.get(position);
        title.setText(it.name + " 路");
        dest.setText("前往 · " + it.endSn);
        String[] e = describe(it);
        eta.setText(e[0] + (e[1].isEmpty() ? "" : " · " + e[1]));
        return row;
    }

    // 返回 {主显示（到站时间）, 副显示（距离/拥挤/车牌）}
    private String[] describe(LineItem it) {
        if (it.buses == null || it.buses.length() == 0) {
            String s = (it.status != null && !it.status.isEmpty()) ? it.status : "暂无车辆";
            return new String[]{s, "首班 " + it.firstTime + " 末班 " + it.lastTime};
        }
        try {
            JSONObject b0 = it.buses.getJSONObject(0);
            int tt = b0.optInt("travelTime", -1);
            int dist = b0.optInt("distanceToDest", -1);
            String main = tt >= 0 ? Api.fmtEta(tt) : "下一班";
            StringBuilder sb = new StringBuilder();
            if (dist >= 0) sb.append(Api.fmtDist(dist));
            sb.append(Api.capacityText(b0.optInt("capacity", -1)));
            sb.append(" · ").append(b0.optString("busId"));
            if (it.buses.length() > 1) {
                JSONObject b1 = it.buses.getJSONObject(1);
                int d1 = b1.optInt("distanceToDest", -1);
                if (d1 >= 0) sb.append("  |  下班 ").append(Api.fmtDist(d1));
            }
            return new String[]{main, sb.toString()};
        } catch (Exception e) {
            return new String[]{"有车接近", ""};
        }
    }
}
