pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    // The New Relic plugin has no plugin marker, so map its id to its module.
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "newrelic") {
                useModule("com.newrelic.agent.android:agent-gradle-plugin:${requested.version}")
            }
        }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "sample_app_android_kotlin"
include(":app")
