"""Build the Wear OS adaptation from a locally supplied copy of the base APK."""
import argparse
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parent
BASE_SHA256 = "29a6675463085d4c62b269262f028566c6399a6636c31fd1377963269712d6e0"
WATCH_CLASSES = "com/deepseek/chat/watch"
ABI_NAMES = {"arm64": "arm64-v8a", "arm32": "armeabi-v7a"}


def run(*args, cwd=ROOT):
    subprocess.run([str(arg) for arg in args], cwd=cwd, check=True)


def compile_dex(sources, out, jdk, android_jar, sdk_tools, min_api):
    classes = out / "classes"
    classes.mkdir(parents=True)
    run(jdk / "javac.exe", "-encoding", "UTF-8", "--release", "8",
        "-cp", android_jar, "-d", classes, *sources)
    jar = out / "compiled.jar"
    run(jdk / "jar.exe", "cf", jar, "-C", classes, ".")
    run(jdk / "java.exe", "-cp", sdk_tools / "lib/d8.jar",
        "com.android.tools.r8.D8", "--min-api", min_api, "--lib", android_jar,
        "--output", out, jar)
    return out / "classes.dex"


def create_abi_apk(source, output, abi):
    with zipfile.ZipFile(source) as original, zipfile.ZipFile(output, "w") as result:
        for entry in original.infolist():
            if entry.filename.startswith("lib/") and not entry.filename.startswith(f"lib/{abi}/"):
                continue
            result.writestr(entry, original.read(entry))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-apk", required=True, type=Path)
    parser.add_argument("--apktool", required=True, type=Path, help="Apktool 3.0.3 JAR")
    parser.add_argument("--baksmali", required=True, type=Path, help="JADX 1.5.6 all-in-one JAR")
    parser.add_argument("--gradle", required=True, type=Path, help="Gradle 8.14.3 installation directory")
    parser.add_argument("--gradle-home", type=Path)
    parser.add_argument("--offline", action="store_true")
    args = parser.parse_args()

    apk = args.base_apk.resolve(strict=True)
    apktool = args.apktool.resolve(strict=True)
    baksmali = args.baksmali.resolve(strict=True)
    if hashlib.sha256(apk.read_bytes()).hexdigest() != BASE_SHA256:
        parser.error("The supplied APK does not match the supported DeepSeek 2.4.3 build.")
    if not os.environ.get("JAVA_HOME") or not os.environ.get("ANDROID_HOME"):
        parser.error("Set JAVA_HOME to JDK 21 and ANDROID_HOME to the Android SDK directory.")
    jdk = Path(os.environ["JAVA_HOME"]).resolve() / "bin"
    sdk = Path(os.environ["ANDROID_HOME"]).resolve()
    android_jar = sdk / "platforms/android-36/android.jar"
    sdk_tools = sdk / "build-tools/36.0.0"
    gradle_launcher = args.gradle.resolve(strict=True) / "lib/gradle-gradle-cli-main-8.14.3.jar"
    gradle_args = [jdk / "java.exe", "-jar", gradle_launcher, "-p",
                   ROOT / "wearos-native/runtime", ":app:assembleDebug",
                   f"-Pandroid.aapt2FromMavenOverride={sdk_tools / 'aapt2.exe'}"]
    if args.gradle_home:
        gradle_args += ["-g", args.gradle_home.resolve()]
    if args.offline:
        gradle_args += ["--offline"]
    run(*gradle_args)

    dist = ROOT / "dist"
    dist.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="deepseek-wearos-") as tmp:
        stage = Path(tmp)
        decoded = stage / "decoded"
        framework = stage / "framework"
        framework.mkdir()
        java = jdk / "java.exe"
        run(java, "-jar", apktool, "d", "-p", framework, "-o", decoded, apk)
        shutil.copytree(ROOT / "patch-src", stage / "patch-src")
        run(sys.executable, ROOT / "patch_layout.py", cwd=stage)
        run(sys.executable, ROOT / "repair_layout.py", cwd=stage)
        shutil.copyfile(ROOT / "wearos-native/prepare_variant.py", stage / "prepare_variant.py")
        run(sys.executable, stage / "prepare_variant.py", cwd=stage)

        helper_sources = sorted((ROOT / "patch-src" / WATCH_CLASSES).glob("*.java"))
        helper_sources += sorted((ROOT / "wearos-native/patch-src" / WATCH_CLASSES).glob("*.java"))
        dex = compile_dex(helper_sources, stage / "helper", jdk, android_jar, sdk_tools, 26)
        smali = stage / "smali"
        run(java, "-cp", baksmali, "com.android.tools.smali.baksmali.Main",
            "disassemble", dex, "-o", smali)
        shutil.copytree(smali / WATCH_CLASSES, decoded / "smali" / WATCH_CLASSES, dirs_exist_ok=True)
        shutil.copyfile(ROOT / "wearos-native/runtime/app/build/outputs/apk/debug/app-debug.apk",
                        decoded / "assets/wear-native-runtime.apk")

        combined = stage / "unsigned.apk"
        run(java, "-jar", apktool, "b", "-p", framework, "-o", combined, decoded)
        for name, abi in ABI_NAMES.items():
            create_abi_apk(combined, dist / f"DeepSeek-WearOS-{name}-unsigned.apk", abi)

        tests = ROOT / "wearos-native/test-src"
        test_dex = compile_dex(sorted(tests.glob("*.java")), stage / "test-dex",
                               jdk, android_jar, sdk_tools, 26)
        test_output = dist / "DeepSeek-WearOS-tests-unsigned.apk"
        run(sdk_tools / "aapt2.exe", "link", "-I", android_jar,
            "--manifest", tests / "AndroidManifest.xml", "-o", test_output)
        with zipfile.ZipFile(test_output, "a") as test_apk:
            test_apk.write(test_dex, "classes.dex")
    print(f"Unsigned APKs generated in {dist}")


if __name__ == "__main__":
    main()
