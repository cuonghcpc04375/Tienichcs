import com.android.build.gradle.BaseExtension
import com.lagradost.cloudstream3.gradle.CloudstreamExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

buildscript {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }

    dependencies {
        classpath("com.android.tools.build:gradle:8.7.3")
        // CloudStream Gradle plugin để build file .cs3 và tạo plugins.json
        classpath("com.github.recloudstream:gradle:-SNAPSHOT")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.3.0")
    }
}

allprojects {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

fun Project.cloudstream(configuration: CloudstreamExtension.() -> Unit) =
    extensions.getByName<CloudstreamExtension>("cloudstream").configuration()

fun Project.android(configuration: BaseExtension.() -> Unit) =
    extensions.getByName<BaseExtension>("android").configuration()

subprojects {
    apply(plugin = "com.android.library")
    apply(plugin = "kotlin-android")
    apply(plugin = "com.lagradost.cloudstream3.gradle")

    cloudstream {
        // Khi chạy trên GitHub Actions, GITHUB_REPOSITORY sẽ tự động mang giá trị cuonghcpc04375/Tienichcs
        setRepo(System.getenv("GITHUB_REPOSITORY") ?: "https://github.com/cuonghcpc04375/Tienichcs")
    }

    android {
        namespace = "com.tienichcs"

        defaultConfig {
            minSdk = 21
            compileSdkVersion(35)
            targetSdk = 35
        }

        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_1_8
            targetCompatibility = JavaVersion.VERSION_1_8
        }

        tasks.withType<KotlinJvmCompile> {
            compilerOptions {
                jvmTarget.set(JvmTarget.JVM_1_8) // Bắt buộc cho CloudStream
                freeCompilerArgs.addAll(
                    "-Xno-call-assertions",
                    "-Xno-param-assertions",
                    "-Xno-receiver-assertions"
                )
            }
        }
    }

    dependencies {
        val implementation by configurations

        // Thư viện API chính thức của CloudStream 3
        implementation("com.github.recloudstream.cloudstream:library:-SNAPSHOT")

        // Các thư viện có sẵn trong ứng dụng CloudStream
        implementation(kotlin("stdlib"))
        implementation("com.github.Blatzar:NiceHttp:0.4.11") // Gọi HTTP
        implementation("org.jsoup:jsoup:1.18.3") // Parse HTML
        // Lưu ý: Không nâng Jackson cao hơn 2.13.1 để giữ tương thích Android cũ
        implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.13.1") // Parse JSON
    }
}

task<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}
