package com.workledger.app.domain

import androidx.annotation.RawRes
import com.workledger.app.R

enum class OpenSourceGroup(val label: String) {
    RUNTIME("运行时组件"),
    TEST("测试组件"),
    BUILD("构建组件"),
}

data class OpenSourceEntry(
    val id: String,
    val group: OpenSourceGroup,
    val name: String,
    val version: String,
    val license: String,
    val copyright: String,
    val projectUrl: String,
    val description: String,
    @RawRes val licenseTextRes: Int,
)

/**
 * Offline catalog of dependencies actually used by this project. Versions are
 * the resolved declarations in app/build.gradle.kts and the Gradle wrapper.
 */
object OpenSourceCatalog {
    private const val APACHE_2_0 = "Apache-2.0"
    private const val MIT = "MIT"
    private const val EPL_1_0 = "EPL-1.0"

    val entries: List<OpenSourceEntry> = listOf(
        OpenSourceEntry(
            id = "kotlin-coroutines",
            group = OpenSourceGroup.RUNTIME,
            name = "Kotlin / Coroutines",
            version = "Kotlin 2.0.21 · Coroutines 1.8.0",
            license = APACHE_2_0,
            copyright = "JetBrains s.r.o. and contributors",
            projectUrl = "https://github.com/JetBrains/kotlin",
            description = "Kotlin 运行时与协程支持",
            licenseTextRes = R.raw.license_apache_2_0,
        ),
        OpenSourceEntry(
            id = "androidx-core",
            group = OpenSourceGroup.RUNTIME,
            name = "AndroidX Core / Activity / Lifecycle",
            version = "1.15.0 · 1.10.0 · 2.8.7",
            license = APACHE_2_0,
            copyright = "The Android Open Source Project",
            projectUrl = "https://github.com/androidx/androidx",
            description = "Activity、生命周期与 Android 兼容",
            licenseTextRes = R.raw.license_apache_2_0,
        ),
        OpenSourceEntry(
            id = "compose",
            group = OpenSourceGroup.RUNTIME,
            name = "Jetpack Compose / Material 3",
            version = "Compose BOM 2024.12.01 · UI 1.7.6 · Material3 1.3.1",
            license = APACHE_2_0,
            copyright = "The Android Open Source Project",
            projectUrl = "https://github.com/androidx/androidx",
            description = "声明式 UI、动画与 Material 3",
            licenseTextRes = R.raw.license_apache_2_0,
        ),
        OpenSourceEntry(
            id = "room",
            group = OpenSourceGroup.RUNTIME,
            name = "Room / AndroidX SQLite",
            version = "Room 2.6.1 · SQLite 2.4.0",
            license = APACHE_2_0,
            copyright = "The Android Open Source Project",
            projectUrl = "https://github.com/androidx/androidx",
            description = "本机工时与收入数据库",
            licenseTextRes = R.raw.license_apache_2_0,
        ),
        OpenSourceEntry(
            id = "datastore-okio",
            group = OpenSourceGroup.RUNTIME,
            name = "DataStore / Okio",
            version = "DataStore 1.1.1 · Okio 3.4.0",
            license = APACHE_2_0,
            copyright = "The Android Open Source Project · Square, Inc.",
            projectUrl = "https://github.com/androidx/androidx",
            description = "本机设置偏好与文件读写",
            licenseTextRes = R.raw.license_apache_2_0,
        ),
        OpenSourceEntry(
            id = "miuix",
            group = OpenSourceGroup.RUNTIME,
            name = "Compose Miuix",
            version = "0.2.9",
            license = APACHE_2_0,
            copyright = "Yukonga and Miuix contributors",
            projectUrl = "https://github.com/compose-miuix-ui/miuix",
            description = "实验设置的可关闭控件适配层",
            licenseTextRes = R.raw.license_apache_2_0,
        ),
        OpenSourceEntry(
            id = "junit",
            group = OpenSourceGroup.TEST,
            name = "JUnit 4",
            version = "4.13.2",
            license = EPL_1_0,
            copyright = "JUnit contributors",
            projectUrl = "https://github.com/junit-team/junit4",
            description = "单元测试与 Robolectric 运行器",
            licenseTextRes = R.raw.license_epl_1_0,
        ),
        OpenSourceEntry(
            id = "robolectric",
            group = OpenSourceGroup.TEST,
            name = "Robolectric",
            version = "4.14.1",
            license = MIT,
            copyright = "The Robolectric Project contributors",
            projectUrl = "https://github.com/robolectric/robolectric",
            description = "本机 Activity 与 Compose 测试环境",
            licenseTextRes = R.raw.license_mit,
        ),
        OpenSourceEntry(
            id = "androidx-test",
            group = OpenSourceGroup.TEST,
            name = "AndroidX Test / Espresso",
            version = "Test 1.6.1 · Ext JUnit 1.2.1 · Espresso 3.6.1",
            license = APACHE_2_0,
            copyright = "The Android Open Source Project",
            projectUrl = "https://github.com/androidx/androidx",
            description = "Android 测试基础设施与 UI 断言",
            licenseTextRes = R.raw.license_apache_2_0,
        ),
        OpenSourceEntry(
            id = "compose-test",
            group = OpenSourceGroup.TEST,
            name = "Compose UI Test",
            version = "Compose BOM 2024.12.01",
            license = APACHE_2_0,
            copyright = "The Android Open Source Project",
            projectUrl = "https://github.com/androidx/androidx",
            description = "Compose 节点、语义与交互测试",
            licenseTextRes = R.raw.license_apache_2_0,
        ),
        OpenSourceEntry(
            id = "coroutines-test",
            group = OpenSourceGroup.TEST,
            name = "Kotlin Coroutines Test",
            version = "1.9.0",
            license = APACHE_2_0,
            copyright = "JetBrains s.r.o. and contributors",
            projectUrl = "https://github.com/Kotlin/kotlinx.coroutines",
            description = "协程时间控制与测试调度器",
            licenseTextRes = R.raw.license_apache_2_0,
        ),
        OpenSourceEntry(
            id = "gradle",
            group = OpenSourceGroup.BUILD,
            name = "Gradle",
            version = "8.11.1",
            license = APACHE_2_0,
            copyright = "Gradle, Inc. and contributors",
            projectUrl = "https://github.com/gradle/gradle",
            description = "Android 工程构建与测试任务",
            licenseTextRes = R.raw.license_apache_2_0,
        ),
        OpenSourceEntry(
            id = "agp",
            group = OpenSourceGroup.BUILD,
            name = "Android Gradle Plugin",
            version = "8.7.3",
            license = APACHE_2_0,
            copyright = "The Android Open Source Project",
            projectUrl = "https://developer.android.com/build",
            description = "应用编译、资源处理与 APK 打包",
            licenseTextRes = R.raw.license_apache_2_0,
        ),
        OpenSourceEntry(
            id = "kotlin-gradle",
            group = OpenSourceGroup.BUILD,
            name = "Kotlin Gradle Plugin",
            version = "2.0.21",
            license = APACHE_2_0,
            copyright = "JetBrains s.r.o. and contributors",
            projectUrl = "https://github.com/JetBrains/kotlin",
            description = "Kotlin 与 Compose 编译集成",
            licenseTextRes = R.raw.license_apache_2_0,
        ),
        OpenSourceEntry(
            id = "ksp",
            group = OpenSourceGroup.BUILD,
            name = "Kotlin Symbol Processing",
            version = "2.0.21-1.0.28",
            license = APACHE_2_0,
            copyright = "Google LLC and contributors",
            projectUrl = "https://github.com/google/ksp",
            description = "Room 数据库代码生成",
            licenseTextRes = R.raw.license_apache_2_0,
        ),
    )

    fun search(query: String): List<OpenSourceEntry> {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return entries
        return entries.filter { entry ->
            listOf(
                entry.name,
                entry.version,
                entry.license,
                entry.description,
            ).any { value -> value.lowercase().contains(normalized) }
        }
    }

    fun entry(id: String?): OpenSourceEntry? =
        entries.firstOrNull { it.id == id }
}
