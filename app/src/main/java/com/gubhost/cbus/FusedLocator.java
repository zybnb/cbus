package com.gubhost.cbus;

import android.content.Context;
import android.location.Location;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;

/**
 * 融合定位（Google Play Services Fused Location），只给手表用。
 * 墨迹天气在手表上能定位就是走这条路：室内靠 WiFi 定位，几秒就有；
 * 系统 LocationManager 的 NETWORK_PROVIDER 在这只手表上基本没有，GPS 室内又锁不上。
 *
 * 约定：tryLocate 返回 true 表示一次融合定位请求已发出（回调稍后到）；
 * 返回 false 表示融合定位根本没法开始（没装/没更新 Play Services 等），
 * 此时回调不会被调用，调用方直接走原有的 LocationManager 流程。
 * 所有 gms 调用都包在 try/catch(Throwable) 里：手表上没有 Play Services 时
 * 只会走 fallback，绝不能崩；词典笔根本不走这条路。
 */
public final class FusedLocator {
    public interface Callback {
        void onLocation(Location loc);       // 融合定位拿到位置
        void onUnavailable(String why);     // 融合定位这条路走不通，调用方走原有流程
    }

    private final Context ctx;
    private CancellationTokenSource cts;

    public FusedLocator(Context ctx) {
        this.ctx = ctx.getApplicationContext();
    }

    public boolean tryLocate(final Callback cb) {
        try {
            int avail = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(ctx);
            if (avail != ConnectionResult.SUCCESS) {
                android.util.Log.w("Cbus", "fused unavailable: Play Services status=" + avail);
                return false;
            }
            final FusedLocationProviderClient client =
                    LocationServices.getFusedLocationProviderClient(ctx);
            // 先试缓存：10 分钟内的就直接用
            client.getLastLocation()
                    .addOnSuccessListener(new OnSuccessListener<Location>() {
                        @Override
                        public void onSuccess(Location loc) {
                            if (loc != null
                                    && System.currentTimeMillis() - loc.getTime() < 10 * 60 * 1000) {
                                cb.onLocation(loc);
                            } else {
                                requestCurrent(client, cb);
                            }
                        }
                    })
                    .addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(Exception e) {
                            requestCurrent(client, cb);
                        }
                    });
            return true;
        } catch (Throwable t) {
            // 没装 Play Services 时这里抛 NoClassDefFoundError/VerifyError，都算不可用
            android.util.Log.w("Cbus", "fused unavailable: " + t.getClass().getSimpleName());
            return false;
        }
    }

    // 单次高精度请求（GPS + WiFi 融合），不要持续更新
    private void requestCurrent(final FusedLocationProviderClient client, final Callback cb) {
        try {
            cts = new CancellationTokenSource();
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.getToken())
                    .addOnSuccessListener(new OnSuccessListener<Location>() {
                        @Override
                        public void onSuccess(Location loc) {
                            if (loc != null) {
                                cb.onLocation(loc);
                            } else {
                                cb.onUnavailable("融合定位没拿到位置");
                            }
                        }
                    })
                    .addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(Exception e) {
                            cb.onUnavailable("融合定位失败（" + e.getClass().getSimpleName() + "）");
                        }
                    });
        } catch (Throwable t) {
            cb.onUnavailable("融合定位不可用（" + t.getClass().getSimpleName() + "）");
        }
    }

    public void cancel() {
        try {
            if (cts != null) cts.cancel();
        } catch (Throwable ignored) {
        }
    }
}
