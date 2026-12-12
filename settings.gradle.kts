pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Avoid shared CI runner rate limits when resolving the unit test libraries.
        maven {
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
            content {
                includeGroup("junit")
                includeGroup("org.hamcrest")
            }
        }
        mavenCentral()
    }
}
rootProject.name = "ApexFit"
include(":app")
 
