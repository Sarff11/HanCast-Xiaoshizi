"""Build a local development APK with the installed Android SDK, without Gradle."""
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
from urllib.request import urlopen
import zipfile

root = Path(__file__).resolve().parent
output = root / "build"
output.mkdir(exist_ok=True)
sdk = Path(os.getenv("ANDROID_HOME") or Path(os.environ["LOCALAPPDATA"]) / "Android/Sdk")
if os.environ.get("JAVA_HOME"):
    os.environ["PATH"] = str(Path(os.environ["JAVA_HOME"]) / "bin") + os.pathsep + os.environ.get("PATH","")
bt = sdk / "build-tools/37.0.0"
api = sdk / "platforms/android-36.1/android.jar"
for tool in ("java", "javac", "keytool"):
    if not shutil.which(tool):
        raise SystemExit(f"未找到 {tool}，请设置 JAVA_HOME 指向 JDK 安装目录。")
for file in (api, bt / "aapt2.exe", bt / "zipalign.exe", bt / "lib/d8.jar", bt / "lib/apksigner.jar"):
    if not file.is_file():
        raise SystemExit(f"缺少 Android SDK 文件 {file}，请核对 ANDROID_HOME 和 README 中的版本。")
xp = output / "xposed-api-82.jar"
if not xp.is_file():
    url = "https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar"
    with urlopen(url, timeout=25) as response:
        xp.write_bytes(response.read())
if hashlib.sha256(xp.read_bytes()).hexdigest() != "f48c635f1c7469fdec0e00ad2ea0b7a6b2f5b55065784a35b7ca3a84615e8e25":
    raise SystemExit("Xposed API 文件校验失败，请检查 build 目录中的依赖文件。")


def run(*args):
    subprocess.run(list(map(str, args)), check=True, cwd=root, timeout=80,
                   creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))


with tempfile.TemporaryDirectory(dir=output) as tmp:
    tmp = Path(tmp)
    classes, dex = tmp / "classes", tmp / "dex"
    classes.mkdir()
    dex.mkdir()
    run(bt / "aapt2.exe", "compile", "--dir", "res", "-o", tmp / "res.zip")
    run(bt / "aapt2.exe", "link", "-I", api, "-o", tmp / "raw.apk",
        "--manifest", "AndroidManifest.xml", "-A", "assets", tmp / "res.zip")
    run("javac", "-encoding", "UTF-8", "-source", 8, "-target", 8, "-classpath",
        os.pathsep.join(map(str, (api, xp))), "-d", classes, *sorted((root/"src").glob("*.java")))
    run("java", "-cp", bt / "lib/d8.jar", "com.android.tools.r8.D8", "--lib", api,
        "--classpath", xp, "--min-api", 28, "--output", dex, *classes.rglob("*.class"))
    with zipfile.ZipFile(tmp / "raw.apk", "a") as z:
        z.write(dex / "classes.dex", "classes.dex")
    run(bt / "zipalign.exe", "-p", "4", tmp / "raw.apk", tmp / "aligned.apk")
    key = output / "debug.keystore"
    if not key.exists():
        run("keytool", "-genkeypair", "-alias", "androiddebugkey", "-keystore", key,
            "-storepass", "android", "-keypass", "android", "-keyalg", "RSA", "-validity", 3650,
            "-dname", "CN=HanCast Local Debug")
    signer = bt / "lib/apksigner.jar"
    run("java", "-jar", signer, "sign", "--ks", key, "--ks-pass", "pass:android",
        "--out", tmp/"app.apk", tmp/"aligned.apk")
    run("java", "-jar", signer, "verify", "--verbose", tmp/"app.apk")
    shutil.copyfile(tmp/"app.apk", output/"HanCast-小柿子选集-LSPosed-测试版.apk")

print("安装包已生成", output / "HanCast-小柿子选集-LSPosed-测试版.apk")
