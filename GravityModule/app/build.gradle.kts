plugins {
	id("com.android.application")
}

android {
	namespace = "dev.dancingroot.gravity"
	compileSdk = 35

	defaultConfig {
		applicationId = "dev.dancingroot.gravity"
		minSdk = 29
		targetSdk = 35
		versionCode = 1
		versionName = "0.1.0"
	}

	buildFeatures { buildConfig = true }
	compileOptions {
		sourceCompatibility = JavaVersion.VERSION_17
		targetCompatibility = JavaVersion.VERSION_17
	}
}

kotlin {
	compilerOptions {
		jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
	}
}

dependencies {
	compileOnly("io.github.libxposed:api:102.0.0")
}

// LibXposed discovers the entry point from src/main/resources/META-INF/xposed/java_init.list.
