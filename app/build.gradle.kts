import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// Credenciales de firma del APK: se leen de keystore.properties (archivo local, NO se sube al repositorio).
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

// Host de los microservicios: propiedad `serverHost` de gradle.properties (o -PserverHost=...).
// Emulador: 10.0.2.2. Celular real: la IPv4 del computador en el WiFi (ipconfig). Es el ÚNICO lugar donde se escribe la IP:
// de aquí salen la URL de la app (BuildConfig.SERVER_HOST) y el permiso HTTP (network_security_config generado).
val serverHost: String = (project.findProperty("serverHost") as String?)?.trim().takeUnless { it.isNullOrEmpty() } ?: "10.0.2.2"
require(Regex("[A-Za-z0-9.-]+").matches(serverHost)) { "serverHost inválido: '$serverHost' (usa una IP o un nombre de host)" }

// network_security_config se GENERA con ese host: la app solo permite HTTP sin cifrar hacia el servidor de desarrollo.
val netSecResDir: File = layout.buildDirectory.dir("generated/netsec/res").get().asFile.also { it.mkdirs() }
val generateNetworkSecurityConfig = tasks.register("generateNetworkSecurityConfig") {
    val hosts = listOf("10.0.2.2", "localhost", serverHost).distinct()
    inputs.property("hosts", hosts)
    outputs.dir(netSecResDir)
    doLast {
        val dir = File(netSecResDir, "xml").apply { mkdirs() }
        val domains = hosts.joinToString("\n") { "        <domain includeSubdomains=\"false\">$it</domain>" }
        File(dir, "network_security_config_generated.xml").writeText(
            """<?xml version="1.0" encoding="utf-8"?>
<!-- GENERADO por Gradle (generateNetworkSecurityConfig). No editar: el host sale de serverHost en gradle.properties. -->
<network-security-config>
    <!-- Todo es HTTPS por defecto (miniaturas de YouTube, etc.) -->
    <base-config cleartextTrafficPermitted="false" />
    <!-- HTTP solo hacia el servidor de desarrollo -->
    <domain-config cleartextTrafficPermitted="true">
$domains
    </domain-config>
</network-security-config>
"""
        )
    }
}
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(generateNetworkSecurityConfig) }

android {
    namespace = "cl.mastermartini.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "cl.mastermartini.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "SERVER_HOST", "\"$serverHost\"")
    }
    sourceSets {
        getByName("main") { res.srcDir(netSecResDir) }
    }
    signingConfigs {
        create("release") {
            if (keystoreProps.isNotEmpty()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        release {
            // R8: reduce y ofusca el código. Las reglas de proguard-rules.pro protegen los modelos JSON de la red.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Firma automática solo si existe keystore.properties
            if (keystoreProps.isNotEmpty()) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.5")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.0")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Consumo de APIs (microservicios Spring Boot)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Pruebas unitarias
    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
}
