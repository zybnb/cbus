package com.gubhost.cbus;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class Api {
    public static final String DEFAULT_BASE = "https://cbus.atlus.qzz.io";
    public static final String CITY_ID = "014"; // 深圳

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("cbus", Context.MODE_PRIVATE);
    }

    public static String base(Context c) {
        String b = prefs(c).getString("base_url", DEFAULT_BASE);
        if (b == null || b.trim().isEmpty()) b = DEFAULT_BASE;
        b = b.trim();
        while (b.endsWith("/")) b = b.substring(0, b.length() - 1);
        return b;
    }

    public static JSONObject get(Context c, String path) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(base(c) + path);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(20000);
            conn.setRequestProperty("User-Agent", "Cbus/1.11 (Android)");
            conn.setRequestProperty("Accept", "application/json");
            int code = conn.getResponseCode();
            BufferedReader br = new BufferedReader(new InputStreamReader(
                    code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            JSONObject obj = new JSONObject(sb.toString());
            if (obj.has("error")) {
                JSONObject e = obj.getJSONObject("error");
                throw new Exception(e.optString("message", "接口错误 " + code));
            }
            return obj;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    // 手表屏幕小，只给一句短提示；完整错误只写日志
    public static String shortErr(String msg) {
        if (msg == null || msg.isEmpty()) return "请检查网络";
        if (msg.contains("failed to connect") || msg.contains("timeout")
                || msg.contains("Unable to resolve host") || msg.contains("ConnectException")
                || msg.contains("SocketTimeout")) return "连不上服务器，请检查网络";
        if (msg.length() <= 12) return msg;
        return "请检查网络";
    }

    public static String enc(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (Exception e) {
            return s;
        }
    }

    public interface Callback {
        void onOk(JSONObject obj);
        void onErr(String msg);
    }

    public static void fetch(final Context c, final String path, final Callback cb) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONObject obj = get(c, path);
                    post(c, new Runnable() {
                        @Override public void run() { cb.onOk(obj); }
                    });
                } catch (final Exception e) {
                    Log.w("Cbus", "fetch failed: " + path, e);
                    post(c, new Runnable() {
                        @Override public void run() { cb.onErr(e.getMessage() == null ? "网络错误" : e.getMessage()); }
                    });
                }
            }
        }).start();
    }

    private static void post(Context c, Runnable r) {
        if (c instanceof android.app.Activity) {
            ((android.app.Activity) c).runOnUiThread(r);
        } else {
            r.run();
        }
    }

    public static String fmtDist(int m) {
        if (m < 0) return "";
        if (m < 1000) return m + "米";
        return String.format(java.util.Locale.CHINA, "%.1f公里", m / 1000.0);
    }

    public static String fmtEta(int sec) {
        if (sec < 0) return "";
        if (sec < 60) return "即将到站";
        int min = (sec + 30) / 60;
        return "约" + min + "分钟";
    }

    public static String capacityText(int cap) {
        if (cap == 1) return " · 适中";
        if (cap == 2) return " · 拥挤";
        if (cap == 0) return " · 不挤";
        return "";
    }
}
