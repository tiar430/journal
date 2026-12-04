plugins {
	alias(libs.plugins.android.application)
	alias(libs.plugins.kotlin.compose)
	alias(libs.plugins.kotlin.serialization)
	alias(libs.plugins.ksp)
	alias(libs.plugins.room)
	alias(libs.plugins.google.services)
}

android {
	namespace = "com.tiar.journal"
	compileSdk {
		version = release(37) {
			minorApiLevel = 2
		}
	}

	defaultConfig {
		applicationId = "com.tiar.journal"
		minSdk = 33
		targetSdk = 37
		versionCode = 14
		versionName = "0.9.0"
	}

	compileOptions {
		sourceCompatibility = JavaVersion.VERSION_17
		targetCompatibility = JavaVersion.VERSION_17
	}

	buildFeatures {
		compose = true
	}
}

room {
	schemaDirectory("$projectDir/schemas")
}

dependencies {
	implementation(libs.androidx.core.ktx)
	implementation(libs.androidx.activity.compose)
	
	implementation(platform(libs.compose.bom))
	implementation(libs.compose.foundation)
	implementation(libs.compose.ui)

	implementation(libs.navigation3.runtime)
	implementation(libs.navigation3.ui)
	implementation(libs.kotlinx.serialization.core)
	implementation(libs.kotlinx.serialization.json)

	implementation(libs.room.runtime)
	implementation(libs.room.ktx)
	ksp(libs.room.compiler)

	implementation(libs.lifecycle.viewmodel.compose)
	implementation(libs.lifecycle.runtime.compose)
	implementation(libs.coil.compose)

	implementation(platform(libs.firebase.bom))
	implementation(libs.firebase.auth)
	implementation(libs.firebase.firestore)
	implementation(libs.kotlinx.coroutines.play.services)
	implementation(libs.credentials)
	implementation(libs.credentials.play.services)
	implementation(libs.googleid)
	implementation(libs.work.runtime)

	testImplementation(libs.junit)
}

// Show the full failure message of a test in the terminal, not only the line number.
tasks.withType<Test>().configureEach {
	// The template test reads these files, so a change to them must rerun the test.
	inputs.dir("src/main/assets/templates")
	testLogging {
		events("failed")
		exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
	}
}
