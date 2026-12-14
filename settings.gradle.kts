
include(":feature:tabs:profile")


include(":feature:tabs:more")


include(":feature:tabs:usercredentials")


include(":feature:tabs:pos")


pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        /* PaymentSDK comes from our artifact repository (GitHub Packages), not from ~/.m2.
           GitHub asks for a token even to READ packages (public repo or not): gpr.user / gpr.token
           live in ~/.gradle/gradle.properties (outside every repo), or GITHUB_ACTOR / GITHUB_TOKEN on CI.
           Scoped to the SDK's group: no other library is looked up here (faster, and blocks
           "dependency confusion", where a fake library with a real name sneaks in from the wrong repo). */
        maven {
            name = "PaymentSDKPackages"
            url = uri("https://maven.pkg.github.com/MounikVelagapudi/PaymentSDK")
            credentials {
                username = providers.gradleProperty("gpr.user")
                    .orElse(providers.environmentVariable("GITHUB_ACTOR")).orNull
                password = providers.gradleProperty("gpr.token")
                    .orElse(providers.environmentVariable("GITHUB_TOKEN")).orNull
            }
            content { includeGroup("com.paymentsdk") }
        }
    }
}

rootProject.name = "Entertainment"
include(":app")
include(":feature:tabs:tmdb:toprated")
include(":feature:tabs:tmdb:popular")
include(":core")
include(":feature:tabs:tmdb:trending")
include(":feature:tabs:tmdb:presentation")
include(":feature:tabs:tmdb:reviews")
include(":feature:tabs:more")
include(":feature:tabs:profile")
include(":feature:tabs:usercredentials")
include(":feature:tabs:pos")
include(":core:ai")
