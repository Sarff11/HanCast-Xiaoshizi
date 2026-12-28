package cn.hancast.episodes;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import java.util.concurrent.atomic.AtomicLong;

/** 桌面入口到小柿子的单次界面请求，不交换地址、播放状态或授权信息。 */
public final class OpenSettings extends ContentProvider {
    private static final AtomicLong expiry = new AtomicLong();

    static void request() { expiry.set(SystemClock.elapsedRealtime()+30000L); }
    static void cancel() { expiry.set(0); }

    @Override public boolean onCreate() { return true; }
    @Override public Bundle call(String method, String arg, Bundle extras) {
        if (!"consume".equals(method) || !"com.zxbyrk.xszi.xszd".equals(getCallingPackage())) return null;
        Bundle reply=new Bundle();
        reply.putBoolean("open",expiry.getAndSet(0)>SystemClock.elapsedRealtime());
        return reply;
    }

    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri, String where, String[] args) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String where, String[] args) { return 0; }
}
