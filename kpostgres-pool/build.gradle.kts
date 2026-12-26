import org.gradle.plugins.signing.SigningExtension
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.vanniktech.maven.publish)
}

group = "pw.binom.db"
version = rootProject.version.toString()

kotlin {
    jvm {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
    }

    linuxX64()
    linuxArm64()
    macosArm64()
    iosArm64()
    iosSimulatorArm64()
    mingwX64()

    sourceSets {
        commonMain.dependencies {
            // Ядро драйвера: PgConnectionAdapter оборачивает PostgresClient.
            api(project(":"))
            // Контракты kdatabase: Connection, PreparedStatement, ResultSet, пул.
            api("pw.binom.db:kdatabase:0.1.0")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
        }
        jvmTest.dependencies {
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
            // Пул проверяется против настоящего сервера: фейк не покажет, что
            // соединение, открытое фабрикой,годно для запросов.
            implementation(libs.testcontainers.postgresql)
            implementation(libs.testcontainers.junit)
        }
    }
}

mavenPublishing {
    publishToMavenCentral(automaticRelease = true)
    if (!providers.gradleProperty("skipSigning").getOrElse("false").toBoolean()) { signAllPublications() }

    coordinates(
        groupId = group.toString(),
        artifactId = "kpostgres-pool",
        version = version.toString(),
    )

    pom {
        name.set("kpostgres-pool")
        description.set("Multiplatform connection pool for kpostgres over kdatabase, supporting JVM, iOS, macOS, Linux and Windows native targets.")
        url.set("https://github.com/caffeine-mgn/kpostgres")
        inceptionYear.set("2026")

        licenses {
            license {
                name.set("Apache License 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0")
            }
        }

        developers {
            developer {
                id.set("subochev")
                name.set("Anton Subochev")
                email.set("caffeine.mgn@gmail.com")
            }
        }

        scm {
            connection.set("scm:git:git://github.com/caffeine-mgn/kpostgres.git")
            developerConnection.set("scm:git:ssh://git@github.com/caffeine-mgn/kpostgres.git")
            url.set("https://github.com/caffeine-mgn/kpostgres")
        }
    }
}

pluginManager.withPlugin("signing") {
    if (findProperty("signingUseGpg") == "true") {
        extensions.configure<SigningExtension>("signing") {
            useGpgCmd()
        }
        logger.lifecycle("[signing] Using system gpg via signing.gnupg.keyName=${findProperty("signing.gnupg.keyName")}")
        return@withPlugin
    }
    logger.lifecycle("[signing] No in-memory PGP key configured; publications will be signed by the publishing plugin only.")
}
