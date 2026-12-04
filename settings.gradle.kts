pluginManagement {
    repositories {
        maven("https://maven.neoforged.net/releases")
        gradlePluginPortal()
    }
}

rootProject.name = "JustItemsViewer"

val localEtUiLib = file("/Users/eaker/Desktop/test/et-uilib")
if (localEtUiLib.exists() && providers.gradleProperty("useRemoteEtUiLib").orElse("false").get() != "true") {
    includeBuild(localEtUiLib) {
        dependencySubstitution {
            substitute(module("io.github.eakerzt:etuilib-26.1.2-neoforge"))
                .using(project(":"))
        }
    }
}
