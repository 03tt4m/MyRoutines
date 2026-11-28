plugins {
    alias(libs.plugins.myroutines.kmp.library)
    alias(libs.plugins.sqldelight)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets {
        // Android and desktop are both JVM: backup files and ZIP export share java.io code here.
        val jvmShared =
            create("jvmShared") {
                dependsOn(commonMain.get())
            }
        commonMain.dependencies {
            implementation(projects.shared.core)
            api(libs.sqldelight.coroutines)
            implementation(libs.koin.core)
            implementation(libs.kotlinx.serialization.json)
        }
        getByName("androidMain") {
            dependsOn(jvmShared)
            dependencies { implementation(libs.sqldelight.android.driver) }
        }
        getByName("desktopMain") {
            dependsOn(jvmShared)
            dependencies { implementation(libs.sqldelight.sqlite.driver) }
        }
        getByName("desktopTest").dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

sqldelight {
    databases {
        create("MyRoutinesDatabase") {
            packageName.set("it.matteopinna.myroutines.database")
            dialect(libs.sqldelight.dialect)
            schemaOutputDirectory.set(file("src/commonMain/sqldelight/databases"))
            verifyMigrations.set(true)
        }
    }
}
