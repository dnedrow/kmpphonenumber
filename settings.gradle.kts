pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "kmpphonenumber"
include(":kmpphonenumber")
include(":kmpphonenumber-geocoder")
include(":kmpphonenumber-carrier")
include(":kmpphonenumber-timezones")
