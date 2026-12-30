# HanCast 小柿子无线选集

这是 [HanCast 无线选集分支](https://github.com/Sarff11/HanCast/tree/feature/wireless-episodes-player) 的**可选手机模块**。只用普通 DLNA 投屏、电脑播放队列或方向键临时加速时，可以跳过这个仓库。

手机从小柿子投出一集后，电脑可根据剧集页上的更新集数显示选集菜单。手机模块允许电脑先读取总集数，因此在普通剧集页也能提前看到完整选集列表。点击集号或自动连播时，手机仍需保持小柿子投屏页，由模块选择对应的剧集，再由小柿子通过 DLNA 投送。

**日常使用不需要 USB、ADB、无线调试或系统无障碍服务。手机需要亮屏、解锁，且小柿子保持在投屏页。**

**下载 v0.3.2 测试版**　[Windows 播放器插件 ZIP](https://github.com/Sarff11/HanCast-Xiaoshizi/releases/download/v0.3.2/HanCast-Player-Plugin-v0.3.2.zip) · [可选 Android 模块 v0.3](https://github.com/Sarff11/HanCast-Xiaoshizi/releases/download/v0.3.2/HanCast-Xiaoshizi-v0.3.apk) · [发布说明和校验值](https://github.com/Sarff11/HanCast-Xiaoshizi/releases/tag/v0.3.2)

[安装电脑插件](https://github.com/Sarff11/HanCast/tree/feature/wireless-episodes-player#player-install) · [获取 APK](#build-apk) · [安装与配对](#pairing) · [常见问题](#faq) · [关闭与卸载](#remove)

## 先确认是否适用

| 项目 | 要求 |
| --- | --- |
| 手机 | Android 14 或更高版本，已启用支持传统 Xposed 模块的 LSPosed |
| 手机应用 | 小柿子，包名 `com.zxbyrk.xszi.xszd`，能正常进入投屏页 |
| 电脑 | Windows 版 HanCast，已安装上述分支的 `hancast_xsz` 播放器插件和 Python 3.11 |
| 网络 | 手机和电脑接入同一可信家庭局域网，设备之间可以互相访问 |
| 剧集 | 标题带「第 02 集」一类数字集号，投屏页能看到「更新至第 07 集」「全 24 集」一类信息及可点击的剧集按钮 |

没有 LSPosed 时仍可使用 [普通 DLNA 模式](https://github.com/Sarff11/HanCast/blob/feature/wireless-episodes-player/docs/播放队列使用说明.md)。在这种模式下，播放器可以记录已投过的剧集。

<a id="build-apk"></a>

## 一、获取 APK

日常使用直接下载 [HanCast-Xiaoshizi-v0.3.apk](https://github.com/Sarff11/HanCast-Xiaoshizi/releases/download/v0.3.1/HanCast-Xiaoshizi-v0.3.apk) 和 [配套电脑插件](https://github.com/Sarff11/HanCast-Xiaoshizi/releases/download/v0.3.1/HanCast-Player-Plugin-v0.3.1.zip)，然后按[安装与配对](#pairing)操作。**从 v0.3 升级只需更新电脑插件，手机模块无需重装。**电脑 ZIP 仅含播放器插件和说明，需先安装 Windows 版 HanCast。

[发布页](https://github.com/Sarff11/HanCast-Xiaoshizi/releases/tag/v0.3.1)提供两份文件的 [SHA-256 校验值](https://github.com/Sarff11/HanCast-Xiaoshizi/releases/download/v0.3.1/SHA256SUMS.txt)。本次 APK 采用本地调试签名，证书 SHA-256 为 `7c273796dbc8709ad11492524e2cfcdfc28ca8a0d1344bb4085100486f63f850`。本项目不分发小柿子客户端、LSPosed 框架或签名密钥。

下面的源码构建步骤仅供需要自己编译的用户使用。GitHub 的 **Code → Download ZIP** 和发布页的 **Source code** 是源码压缩包。

### 在 Windows 上从源码构建

下面是本项目测试所用的工具版本。构建脚本直接调用 Android SDK，无需另装 Gradle。

1. 准备 Python 3.11、JDK 20 和 Android SDK。通过 Android Studio 的 SDK Manager 安装 Android SDK Platform 36.1、Android SDK Build-Tools 37.0.0。平台目录中应有 `platforms\android-36.1\android.jar`。
2. [下载模块源码 ZIP](https://github.com/Sarff11/HanCast-Xiaoshizi/archive/refs/heads/main.zip)，解压后打开含有 `build.py` 的文件夹。在资源管理器的地址栏输入 `powershell` 并回车。
3. 如果你的安装路径不同，先修改下面两行中的目录。环境变量仅对当前 PowerShell 窗口生效。

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-20'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
python -X utf8 .\build.py
```

4. 看到「安装包已生成」后，到 `build` 文件夹找到 **HanCast-小柿子选集-LSPosed-测试版.apk**，传到手机。用文件传输应用即可。

首次构建会下载并校验 Xposed API 82，也会在本机生成 `build\debug.keystore`。脚本会在输出安装包前验证签名。请在本地保存好这份调试密钥，以便以后用相同签名覆盖更新。发布源代码时不要附带密钥。不同电脑独立构建的 APK 签名通常不同。

如果 Android SDK 安装在自定义位置，请将 `ANDROID_HOME` 设为 SDK 根目录。未设置时，`build.py` 默认从 `%LOCALAPPDATA%\Android\Sdk` 查找。

<a id="pairing"></a>

## 二、安装与首次配对

### 1. 先装电脑插件

按 [电脑端安装说明](https://github.com/Sarff11/HanCast/tree/feature/wireless-episodes-player#player-install) 放好插件并彻底退出、重开 HanCast。手机先试一次普通投屏，确认电脑能播放。投屏有集号的电视剧时按 **F7**，应能看到「选集」和「播放设置」。

### 2. 安装手机模块

1. 在手机打开 APK，安装「HanCast 选集」。
2. 进入 LSPosed 管理器的模块列表，启用「HanCast 选集」。**作用域只勾选小柿子**。
3. 从系统应用信息里停止小柿子，再重新打开一次。覆盖更新后也需要重启小柿子。

### 3. 在手机上允许这台电脑

1. 在电脑打开 PowerShell，运行 `ipconfig`。找到正在使用的无线网络或以太网适配器的 **IPv4 地址**。不要填默认网关、虚拟网卡或公网地址。
2. 从手机桌面打开 **HanCast 选集 → 打开连接设置**。如果系统询问是否打开小柿子，可选「仅本次允许」。请在 30 秒内完成跳转，超时后重新点击即可。
3. 在弹窗中记下「手机地址」，在输入框填入刚才查到的**电脑 IPv4 地址**，点「允许并记住」。

小柿子里不会出现常驻的 HanCast 按钮。以后修改或关闭连接，也从手机桌面的「HanCast 选集」进入。

### 4. 在电脑上填写手机地址

1. 在小柿子选择一部电视剧，点投屏按钮，选择自己的 HanCast。保留「正在投屏中」页面。
2. 在电脑播放器底部点 **选集 → 播放设置 → 手机选集**，首次连接时输入上一步记下的**手机 IPv4 地址**并回车。
3. 等待几秒，再查看「选集」。出现绿色的「手机已连接」和「共 N 集」即为成功。连接成功后会保存地址。

| 输入位置 | 应该填写 |
| --- | --- |
| 手机「允许的电脑 IPv4 地址」 | 电脑的局域网地址 |
| 电脑「手机 Wi-Fi IPv4 地址」 | 手机弹窗中的地址 |

## 三、以后怎么看

打开 HanCast，用小柿子投一集，保持投屏页在前台，接下来可直接在电脑选集。点击进度条下方的「选集」或按 **F7** 打开菜单，**F8** 切换自动连播，**Shift + F7** 和 **Shift + F8** 分别切换上一集和下一集。播放设置还可以单独设置片头、片尾长度和长按方向键的临时倍速。

电脑插件 v0.3.2 支持点按 **← 后退 5 秒**、点按 **→ 快进 5 秒**。按住 **←** 满 0.3 秒按倍率重复后退，按住 **→** 满 0.3 秒按倍率重复前进，松开立即停止。菜单打开时方向键只用于导航。

例如手机显示「更新至第 07 集」，电脑应显示 01 到 07，当前集会高亮。模块根据总数生成连续编号，每次切集都需小柿子响应。未更新内容、缺集、花絮、需要额外授权的剧集以及不同版本的界面可能影响选集。

<a id="faq"></a>

## 常见问题

| 现象 | 处理方式 |
| --- | --- |
| 小柿子找不到 HanCast | 先排查普通 DLNA。确认电脑接收端已启动，手机和电脑在同一家庭网络，路由器未隔离设备 |
| 桌面入口打开后没有设置弹窗 | 确认模块启用且作用域勾选了正确的小柿子。停止后重开小柿子，再从桌面入口打开连接设置 |
| 可以投屏，电脑只有「已投 1 集」 | 保持手机亮屏并回到投屏页，关闭弹窗和「全部剧集」列表。核对两端地址后点「播放设置 → 手机选集 → 重新读取剧集」。普通剧集页可读取总集数，但真正切集仍需要投屏页 |
| 提示缺少 Python 或连接组件 | 检查电脑插件内的 `controller.py` 和 `%LOCALAPPDATA%\Programs\Python\Python311\python.exe` |
| 重启路由器后无法连接 | 局域网地址可能已变化，重新核对手机和电脑的地址。可在路由器上为两端保留固定的 DHCP 租约 |
| 锁屏或切后台后不能切集 | 解锁并返回小柿子投屏页，再重新读取剧集。当前版本不支持锁屏选集 |
| 覆盖安装报签名不一致 | 优先使用原来的签名重新构建。需要更换签名时，先记下连接配置，再卸载旧模块并重新安装、启用和配对 |

<a id="remove"></a>

## 关闭、卸载与网络范围

1. 电脑端进入「选集 → 播放设置 → 手机选集」，选择「断开，恢复普通 DLNA」。
2. 手机端打开「HanCast 选集 → 打开连接设置」，在弹窗中点「关闭连接」。
3. 如需卸载，在 LSPosed 停用模块，重启小柿子，再卸载「HanCast 选集」。普通 DLNA 仍可使用。

模块在小柿子前台、手机网络地址符合配置时监听本机 Wi-Fi 的 TCP 49236 端口，按允许的电脑 IPv4 地址接收请求。电脑发送剧名摘要和目标集号，手机返回剧集总数或操作结果。模块通过当前界面的剧集按钮操作，视频仍由小柿子投送。连接没有加密身份验证，请只在可信的家庭网络使用，不要把端口映射到公网。

## 贡献者

- [OpenAI Codex](https://github.com/codex) 核对了 [Windows 构建脚本](build.py)，补充了 Android SDK 路径设置说明。

## 源码与许可

- `src/Entry.java` 和 `src/SettingsActivity.java` 负责模块加载和连接设置。
- `src/EpisodeService.java` 和 `src/Wire.java` 负责前台剧集识别和局域网控制。
- `tests/WireCheck.java` 用于和电脑端的 `test_episode_module.py` 进行协议测试。

本项目是独立的可选扩展，与小柿子官方没有隶属关系。采用 [GPL-3.0](LICENSE)。
