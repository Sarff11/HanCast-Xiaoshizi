package cn.hancast.episodes;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.*;

public final class SettingsActivity extends Activity {
    private int dp(int value) { return Math.round(value*getResources().getDisplayMetrics().density); }
    private void text(LinearLayout layout, String msg, int size, int color, int top, boolean bold) {
        TextView t=new TextView(this);
        t.setText(msg);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(dp(3),1);
        t.setPadding(0,dp(top),0,0);
        layout.addView(t);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(0xfff6f7fa);
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(25),dp(65),dp(25),dp(45));
        scroll.addView(panel);
        setContentView(scroll);
        text(panel,"HanCast   /   小柿子",15,0xffb94e10,0,true);
        text(panel,"无线选集",30,0xff191f2a,13,true);
        text(panel,"平时直接投屏就行。保持小柿子在前台，电脑按 F7 选集。",16,0xff515b69,12,false);
        text(panel,"管理连接",19,0xff191f2a,34,true);
        text(panel,"在小柿子里查看手机地址、更换允许的电脑或关闭连接。日常播放时不会显示悬浮按钮。",15,0xff515b69,7,false);
        Button manage=new Button(this);
        GradientDrawable background=new GradientDrawable();
        background.setColor(0xff222833);
        background.setCornerRadius(dp(14));
        manage.setBackground(background);
        manage.setText("打开连接设置");
        manage.setTextSize(16);
        manage.setTextColor(0xffffffff);
        manage.setOnClickListener(v -> open());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(54));
        lp.topMargin=dp(20);
        panel.addView(manage,lp);
        text(panel,"首次使用",17,0xff191f2a,32,true);
        text(panel,"在 LSPosed 启用本模块，作用域只选择小柿子。重新打开小柿子后，返回这里设置电脑地址。无需开启无障碍服务。",14,0xff515b69,7,false);
        text(panel,"仅在可信家庭 Wi-Fi 使用。连接根据手机和电脑的局域网地址识别。",13,0xff6a7280,23,false);
    }

    private void open() {
        Intent launch=getPackageManager().getLaunchIntentForPackage("com.zxbyrk.xszi.xszd");
        if (launch!=null) {
            OpenSettings.request();
            try { startActivity(launch); return; }
            catch (RuntimeException e) { OpenSettings.cancel(); }
        }
        Toast.makeText(this,"无法打开小柿子，请检查是否已安装",Toast.LENGTH_LONG).show();
    }
}