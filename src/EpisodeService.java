package cn.hancast.episodes;

import android.app.Activity;
import android.view.View;
import java.util.concurrent.*;
import android.app.KeyguardManager;

import android.net.*;
import android.os.*;
import android.view.accessibility.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;

final class EpisodeService {
    private final Activity activity;
    EpisodeService(Activity a) { activity=a; }
    volatile String status="选集未连接";
    private volatile int generation;
    private volatile ServerSocket listener;
    private static final String TARGET="com.zxbyrk.xszi.xszd";
    private final Handler main=new Handler(Looper.getMainLooper());

    String localAddress() {
        try {
            InetAddress self=wifi();
            return self==null?"未连接 Wi-Fi":self.getHostAddress();
        } catch (RuntimeException err) {return "无法读取 Wi-Fi 地址";}
    }
    boolean running() { return listener!=null && !listener.isClosed(); }
    synchronized void disconnect() {
        generation++;
        try { if (listener!=null) listener.close(); } catch(IOException ignored) {}
        listener=null;
        status="本次连接已关闭";
    }
    void connect(String peer,String expectedLocal) {
        disconnect();
        if (!Wire.local(peer) || !Wire.local(expectedLocal) || !expectedLocal.equals(localAddress())) return;
        int id=generation;
        status="正在检查家庭 Wi-Fi";
        new Thread(() -> serve(peer,expectedLocal,id),"HanCast-episodes").start();

    }

    private InetAddress wifi() {
        ConnectivityManager cm=activity.getSystemService(ConnectivityManager.class);
        // 手机的默认网络有时是虚拟网卡。仅监听具有明确 Wi-Fi 地址的本机接口。
        for (Network net:cm.getAllNetworks()) {
            NetworkCapabilities caps=cm.getNetworkCapabilities(net);
            LinkProperties props=cm.getLinkProperties(net);
            if (caps==null || props==null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    || caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) continue;
            for (LinkAddress link:props.getLinkAddresses()) {
                InetAddress ip=link.getAddress();
                if (ip instanceof Inet4Address && Wire.local(ip.getHostAddress())) return ip;
            }
        }
        return null;
    }
    private void serve(String peer,String expectedLocal,int id) {
        try (ServerSocket server=new ServerSocket()) {
            InetAddress self=wifi();
            if (self==null || !expectedLocal.equals(self.getHostAddress()) || self.getHostAddress().equals(peer)) {
                if(id==generation) status="请连接家庭 Wi-Fi，填写电脑地址，勿填本机地址";
                return;
            }
            server.setReuseAddress(true);
            server.bind(new InetSocketAddress(self,Wire.PORT),2);
            server.setSoTimeout(5000);
            synchronized(this) {
                if(generation!=id) return;
                listener=server;
                status="手机地址  "+self.getHostAddress()+"\n已允许电脑  "+peer+"\n可返回小柿子投屏";
            }
            while(id==generation && self.equals(wifi())) {
                try (Socket client=server.accept()) {
                    if(!client.getInetAddress().getHostAddress().equals(peer)) continue;
                    client.setSoTimeout(2000);
                    Wire cmd=Wire.parse(client.getInputStream());
                    if (cmd==null || id!=generation || !self.equals(wifi())) continue;
                    int total;
                    try { total=runRequest(cmd,id); }
                    catch(RuntimeException ignored) { total=0; }
                    cmd.reply(client.getOutputStream(),total);
                } catch (SocketTimeoutException ignored) {
                } catch(IOException e) {
                    if (server.isClosed()) return;
                }
            }
            if(id==generation) status="网络已变化，请重新开启";
        } catch (IOException | RuntimeException e) {
            if(id==generation) status="未能开启，请检查 Wi-Fi、局域网权限和端口";
        }
    }

    private static final Pattern NUMBER=Pattern.compile("第([0-9]{1,4})集");
    private static final Pattern TOTAL=Pattern.compile("(?:更新至|全|共)第?([0-9]{1,4})集?");
    private static final class Page {
        int total,visited;
        boolean show,casting,exit,episodes,sheet,invalid;
        AccessibilityNodeInfo more,scroll;
        TreeMap<Integer,AccessibilityNodeInfo> rows=new TreeMap<>();
        boolean countable() {
            return !invalid && show && episodes && !sheet &&
                    total>0 && total<=1000 && !rows.isEmpty() && rows.lastKey()<=total;
        }
        boolean valid() { return countable() && casting && exit; }
        void collect(AccessibilityNodeInfo node,String series,int depth) {
            if (node==null || !TARGET.contentEquals(String.valueOf(node.getPackageName()))) return;
            if (++visited>600 || depth>48) {invalid=true;return;}
            if (node.isVisibleToUser()) {
                CharSequence text=node.getContentDescription();
                if(text==null || text.length()==0) text=node.getText();
                if(text!=null && text.length()<4096) {
                    String s=text.toString().split("\n",2)[0].trim();
                    if (s.equals("正在投屏中")) casting=true;
                    if (s.equals("退出投屏")) exit=true;
                    if (s.equals("选集")) episodes=true;
                    if (s.equals("全部剧集")) sheet=true;
                    if (!s.isEmpty() && Wire.hash(s).equals(series)) show=true;
                    if (node.isEnabled() && node.isClickable()) {
                        Matcher m=NUMBER.matcher(s);
                        if (m.matches() && rows.put(Integer.parseInt(m.group(1)),node)!=null) invalid=true;
                        m=TOTAL.matcher(s);
                        if (m.matches()) {
                            if(more!=null) invalid=true;
                            total=Integer.parseInt(m.group(1));
                            more=node;
                        }
                    }
                }
                if (node.isScrollable()) scroll=node;
            }
            for(int i=0; i<node.getChildCount() && !invalid; i++) collect(node.getChild(i),series,depth+1);
        }
    }
    private Page page(String title,int id) {
        if (id!=generation || !activity.getSystemService(PowerManager.class).isInteractive() ||
                activity.getSystemService(KeyguardManager.class).isKeyguardLocked()) return null;
        FutureTask<AccessibilityNodeInfo> task=new FutureTask<>(() -> {
            if (id!=generation || !activity.hasWindowFocus() || activity.isFinishing()) return null;
            View view=activity.getWindow().getDecorView();
            if (!view.isAttachedToWindow()) return null;
            AccessibilityNodeInfo info=view.createAccessibilityNodeInfo();
            info.setQueryFromAppProcessEnabled(view,true);
            return info;
        });
        main.post(task);
        AccessibilityNodeInfo root;
        try { root=task.get(1200,TimeUnit.MILLISECONDS); }
        catch(Exception e) { return null; }
        if (root==null || !TARGET.contentEquals(String.valueOf(root.getPackageName()))) return null;
        Page p=new Page();
        p.collect(root,title,0);
        return p.invalid?null:p;
    }

    // 不接受坐标或任意按钮文本。只允许点击本页唯一的“第 N 集”。
    private boolean click(AccessibilityNodeInfo button,int id) {
        return button!=null && id==generation && button.refresh() && button.isVisibleToUser()
            && TARGET.contentEquals(String.valueOf(button.getPackageName()))
            && button.performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }
    private int runRequest(Wire cmd,int id) {
        Page p=page(cmd.series,id);
        // 允许在普通剧集页读取总集数，让电脑先显示选集菜单。
        // 真正点击剧集仍要求小柿子处于投屏页，避免误触本地播放页面。
        if (p==null || !p.countable() || cmd.target>p.total) return 0;
        int count=p.total;
        if (cmd.target==0) return count;
        if (!p.valid()) return 0;
        if (p.rows.containsKey(cmd.target)) return click(p.rows.get(cmd.target),id)?count:0;
        if (!click(p.more,id)) return 0;
        int previous=-1;
        for (int step=0;step<10;step++) {
            SystemClock.sleep(400);
            p=page(cmd.series,id);
            if (p==null || !p.sheet || p.rows.isEmpty() || p.rows.lastKey()>count) return 0;
            if (p.rows.containsKey(cmd.target)) {
                if (!click(p.rows.get(cmd.target),id)) return 0;
                SystemClock.sleep(500);
                Page after=page(cmd.series,id);
                if (after!=null && after.sheet && after.rows.containsKey(cmd.target) &&
                        after.rows.keySet().equals(p.rows.keySet()) && id==generation)
                    main.post(() -> {
                        if (id==generation && activity.hasWindowFocus()) activity.onBackPressed();
                    });
                return count;
            }
            int first=p.rows.firstKey();
            if (p.scroll==null || previous==first || (cmd.target>first && cmd.target<p.rows.lastKey())) break;
            previous=first;
            if (!p.scroll.performAction(cmd.target<first?AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD:
                    AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) break;
        }
        return 0;
    }
}
