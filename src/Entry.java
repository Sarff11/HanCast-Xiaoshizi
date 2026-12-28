package cn.hancast.episodes;

import android.app.*;
import android.content.*;
import android.os.*;
import android.net.Uri;
import android.widget.*;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

// 只使用当前前台 Activity 的公开界面。无系统无障碍服务或调试连接。
public final class Entry implements IXposedHookLoadPackage, Application.ActivityLifecycleCallbacks {
    private static final String TARGET="com.zxbyrk.xszi.xszd";
    private static final String TAG="cn.hancast.episodes.settings";
    private EpisodeService session;
    private Activity current;

    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        if (!TARGET.equals(p.packageName) || !TARGET.equals(p.processName) || !p.isFirstApplication) return;
        new Handler(Looper.getMainLooper()).post(() -> {
            Application app=AndroidAppHelper.currentApplication();
            if (app!=null && TARGET.equals(app.getPackageName())) app.registerActivityLifecycleCallbacks(this);
        });
    }

    @Override public void onActivityResumed(Activity a) {
        if (!TARGET.equals(a.getPackageName()) || a.isFinishing()) return;
        if (session!=null) session.disconnect();
        current=a;
        session=new EpisodeService(a);
        SharedPreferences settings=a.getSharedPreferences(TAG,Context.MODE_PRIVATE);
        String peer=settings.getString("computer","");
        if (Wire.local(peer)) session.connect(peer,settings.getString("handset",""));

        // 仅在用户从桌面主动请求时打开设置，不向小柿子的布局添加控件。
        if (!a.getClass().getName().endsWith(".MainActivity")) return;
        EpisodeService owner=session;
        new Thread(() -> {
            try {
                Bundle reply=a.getContentResolver().call(Uri.parse("content://cn.hancast.episodes.settings"),
                        "consume",null,null);
                if (reply!=null && reply.getBoolean("open")) a.runOnUiThread(() -> {
                    if (current==a && session==owner && !a.isFinishing() && !a.isDestroyed())
                        configure(a,settings);
                });
            } catch (RuntimeException unavailable) {
                // 入口暂不可用时保留原有连接。
            }
        },"HanCast-settings").start();
    }

    private void configure(Activity a, SharedPreferences settings) {
        if (current!=a || session==null) return;
        EditText pc=new EditText(a);
        pc.setSingleLine();
        pc.setHint("允许的电脑 IPv4 地址");
        pc.setText(settings.getString("computer",""));
        String mine=session.localAddress();
        String status=session.status;
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("HanCast 选集")
            .setMessage("手机地址  "+mine+"\n"+status+
                 "\n\n只允许下方电脑查看剧集总数和选集。仅在可信的家庭 Wi-Fi 使用。需要更改地址或关闭连接时，请从桌面打开「HanCast 选集」。")
            .setView(pc)
            .setNegativeButton("关闭连接",(d,i) -> {
                settings.edit().clear().apply();
                if(session!=null) session.disconnect();
            })
            .setNeutralButton("取消",null)
            .setPositiveButton("允许并记住",null).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x -> {
            if (current!=a || session==null) return;
            String ip=pc.getText().toString().trim();
            if (!Wire.local(ip) || !Wire.local(mine) || ip.equals(mine)) {
                pc.setError("请连接 Wi-Fi 并填写电脑的局域网 IPv4 地址");
                return;
            }
            settings.edit().putString("computer",ip).putString("handset",mine).apply();
            session.connect(ip,mine);
            dialog.dismiss();
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if(current==a && session!=null) {
                    Toast.makeText(a,session.status,Toast.LENGTH_SHORT).show();
                }
            }, 850);
        });
    }

    public void onActivityCreated(Activity a, Bundle state) {}
    public void onActivityPaused(Activity a) {
        if (current==a) {
            current=null;
            if (session!=null) session.disconnect();
            session=null;
        }
    }
    public void onActivityStarted(Activity a) {}
    public void onActivityStopped(Activity a) {}
    public void onActivityDestroyed(Activity a) {}
    public void onActivitySaveInstanceState(Activity a, Bundle state) {}
}