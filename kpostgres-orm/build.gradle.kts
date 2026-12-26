import org.gradle.plugins.signing.SigningExtension
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    // @Serializable в тестах: сущности объявлены здесь же, без плагина
    // компилятор не сгенерирует сериализаторы, и .serializer() не найдётся.
    alias(libs.plugins.kotlin.serialization)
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
            // Адаптер пула: ORM работает поверх Connection из kdatabase.
            api(project(":kpostgres-pool"))
            // ORM: аннотации, генерация SQL, Orm.
            api("pw.binom.db:korm:0.1.0")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }

    }
}

mavenPublishing {
    publishToMavenCentral(automaticRelease = true)
    if (!providers.gradleProperty("skipSigning").getOrElse("false").toBoolean()) { signAllPublications() }

    coordinates(
        groupId = group.toString(),
        artifactId = "kpostgres-orm",
        version = version.toString(),
    )

    pom {
        name.set("kpostgres-orm")
        description.set("Multiplatform ORM for kpostgres over kpostgres-pool and korm, supporting JVM, iOS, macOS, Linux and Windows native targets.")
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
