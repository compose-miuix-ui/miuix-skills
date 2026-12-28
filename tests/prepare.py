"""Stage real starter output and examples in an isolated Gradle project."""

import argparse
import shutil
import subprocess
import sys
from pathlib import Path

TESTS = Path(__file__).resolve().parent
SKILL = TESTS.parent / "skills/miuix"
SETTINGS = """\
pluginManagement { repositories { mavenCentral(); gradlePluginPortal(); google() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "miuix-starter-checks"
include(":os3", ":os4", ":jvm", ":androidOs3", ":android")
"""
PLUGINS = """\
plugins {
    kotlin("multiplatform") version "2.5.0" apply false
    kotlin("plugin.serialization") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
    id("com.android.application") version "9.5.3" apply false
}
"""
DESKTOP = """\
plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    id("org.jetbrains.kotlin.plugin.compose")
}
kotlin {
    jvmToolchain(21)
    jvm("desktop")
    sourceSets.named("desktopTest") {
        dependencies {
            implementation(kotlin("test"))
            implementation("org.jetbrains.compose.ui:ui-test:1.13.0")
        }
    }
}
"""
DESKTOP_NAV = """\
kotlin.sourceSets.named("desktopTest") {
    dependencies {
        implementation("top.yukonga.miuix.kmp:miuix-nav:$miuixVersion")
        implementation("org.jetbrains.kotlinx:kotlinx-serialization-core:1.13.0")
    }
}
"""
JVM = """\
plugins {
    kotlin("jvm")
    id("org.jetbrains.kotlin.plugin.compose")
}
kotlin { jvmToolchain(21) }
dependencies {
    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.compose.ui:ui-test:1.13.0")
}
"""
ANDROID = """\
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    kotlin("plugin.serialization")
}
kotlin { jvmToolchain(21) }
android {
    namespace = "demo.settings"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        minSdk = 24
        targetSdk = 37
        if (project.name == "androidOs3") applicationId = "demo.settings.os3"
    }
    buildFeatures { compose = true }
}
dependencies { implementation("androidx.activity:activity-compose:1.13.1") }
"""
ANDROID_EXTRAS = """\
dependencies {
    implementation("top.yukonga.miuix.kmp:miuix-nav-android:$miuixVersion")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-core:1.13.0")
}
"""
MANIFEST = """\
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
          xmlns:tools="http://schemas.android.com/tools">
    <uses-sdk tools:overrideLibrary="top.yukonga.miuix.kmp.blur" />
    <application android:theme="@android:style/Theme.Material.Light.NoActionBar">
        <activity android:name=".MainActivity" android:exported="true" android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
"""
ACTIVITY = """\
package demo.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat
import top.yukonga.miuix.kmp.theme.MiuixTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        setContent {
            var value by remember { mutableStateOf(Settings()) }
            SettingsTheme(value) {
                val light = MiuixTheme.colorScheme.surface.luminance() >= 0.5f
                SideEffect {
                    bars.isAppearanceLightStatusBars = light
                    bars.isAppearanceLightNavigationBars = light
                }
                SettingsScreen(value, { edit -> value = edit(value) })
            }
        }
    }
}
"""


def generate(module, platform, theme, layout="adaptive"):
    cmd = [sys.executable, SKILL / "scripts/starter.py", "--platform", platform, "--theme", theme,
           "--layout", layout, "--package", "demo.settings", "--out", module.name]
    if platform != "android":
        cmd.append("--window")
    return subprocess.check_output(cmd, cwd=module.parent, encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path, help="New directory outside the skill")
    parser.add_argument("--native-windows", action="store_true", help="Exercise native JVM windows on a desktop display")
    args = parser.parse_args()
    root = args.directory.resolve()
    if root.exists() or root.is_relative_to(SKILL):
        parser.error("Choose a new directory outside the skill")
    root.mkdir(parents=True)
    (root / "gradle.properties").write_text("org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8\n", encoding="utf-8")
    (root / "settings.gradle.kts").write_text(SETTINGS, encoding="utf-8")
    (root / "build.gradle.kts").write_text(PLUGINS, encoding="utf-8")
    examples = SKILL / "assets/examples"
    for theme in ("os3", "os4"):
        module = root / theme
        deps = generate(module, "kmp", theme)
        nav = DESKTOP_NAV if theme == "os4" else ""
        (module / "build.gradle.kts").write_text(DESKTOP + deps + nav, encoding="utf-8")
        tests = module / "src/desktopTest/kotlin/demo/settings"
        tests.mkdir(parents=True)
        shutil.copy(TESTS / "SettingsTest.kt", tests)
        shutil.copy(examples / "GroupedSettings.kt", tests)
        shutil.copy(examples / "TabPager.kt", tests)
        shutil.copy(TESTS / "TabPagerTest.kt", tests)
        if theme == "os4":
            for name in ("NavigationIcons", "GlassNavigation", "GlassSearch", "ScalePreference", "SyncPolicy", "NotesHost", "DualStyle"):
                shutil.copy(examples / f"{name}.kt", tests)
            for name in ("GlassNavigation", "GlassSearch", "ChoiceRows", "NotesHost", "DualStyle"):
                shutil.copy(TESTS / f"{name}Test.kt", tests)
            shutil.copy(SKILL / "assets/os3/SettingsShell.kt", tests / "Os3Shell.kt")

        app = root / ("androidOs3" if theme == "os3" else "android")
        deps = generate(app, "android", theme)
        extras = ANDROID_EXTRAS if theme == "os4" else ""
        (app / "build.gradle.kts").write_text(ANDROID + deps + extras, encoding="utf-8")
        source = app / "src/main"
        (source / "AndroidManifest.xml").write_text(MANIFEST, encoding="utf-8")
        package = source / "kotlin/demo/settings"
        (package / "MainActivity.kt").write_text(ACTIVITY, encoding="utf-8")
        if theme == "os3":
            shutil.copy(examples / "FloatingTabs.kt", package)
            shutil.copy(examples / "TabPager.kt", package)
            shutil.copy(examples / "NavigationIcons.kt", package)
        else:
            shutil.copy(SKILL / "assets/os3/SettingsShell.kt", package / "Os3Shell.kt")
            for example in examples.glob("*.kt"):
                shutil.copy(example, package)

    jvm = root / "jvm"
    deps = generate(jvm, "jvm", "os3", layout="compact")
    (jvm / "build.gradle.kts").write_text(JVM + deps, encoding="utf-8")
    tests = jvm / "src/test/kotlin/demo/settings"
    tests.mkdir(parents=True)
    shutil.copy(TESTS / "CompactTest.kt", tests)
    if args.native_windows:
        shutil.copy(TESTS / "WindowHostTest.kt", tests)


if __name__ == "__main__":
    main()
