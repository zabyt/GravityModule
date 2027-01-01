plugins {
	id("com.android.application")
}

val releaseStoreFile = providers.environmentVariable("GRAVITY_RELEASE_STORE_FILE").orNull
val releaseStorePassword = providers.environmentVariable("GRAVITY_RELEASE_STORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("GRAVITY_RELEASE_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("GRAVITY_RELEASE_KEY_PASSWORD").orNull
val releaseSigningConfigured = listOf(releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword)
	.all { !it.isNullOrBlank() }
val configuredVersionCode = providers.gradleProperty("gravityVersionCode").orNull?.toIntOrNull() ?: 5
val configuredVersionName = providers.gradleProperty("gravityVersionName").orNull ?: "0.0.5"

android {
	namespace = "dev.dancingroot.gravity"
	compileSdk = 35

	defaultConfig {
		applicationId = "dev.dancingroot.gravity"
		minSdk = 34
		targetSdk = 35
		versionCode = configuredVersionCode
		versionName = configuredVersionName
	}
	signingConfigs {
		create("release") {
			if (releaseSigningConfigured) {
				storeFile = file(releaseStoreFile!!)
				storePassword = releaseStorePassword
				keyAlias = releaseKeyAlias
				keyPassword = releaseKeyPassword
			}
		}
	}
	buildTypes {
		release {
			isMinifyEnabled = false
			if (releaseSigningConfigured) signingConfig = signingConfigs.getByName("release")
		}
	}

	buildFeatures { buildConfig = true }
	compileOptions {
		sourceCompatibility = JavaVersion.VERSION_17
		targetCompatibility = JavaVersion.VERSION_17
	}
}

tasks.matching { it.name == "packageRelease" }.configureEach {
	doFirst {
		check(releaseSigningConfigured) {
			"Release signing is required. Set GRAVITY_RELEASE_STORE_FILE, GRAVITY_RELEASE_STORE_PASSWORD, GRAVITY_RELEASE_KEY_ALIAS, and GRAVITY_RELEASE_KEY_PASSWORD."
		}
	}
}

kotlin {
	compilerOptions {
		jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
	}
}

dependencies {
	implementation("com.github.QWEA0:liquidglass:v2.0.11")
	compileOnly("io.github.libxposed:api:102.0.0")
	testImplementation("junit:junit:4.13.2")
}

// LibXposed discovers the entry point from src/main/resources/META-INF/xposed/java_init.list.
