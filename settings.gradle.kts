pluginManagement {
    includeBuild("build-logic")
}

dependencyResolutionManagement {
    versionCatalogs {
        create("libs") {
            from(files("build-logic/gradle/libs.versions.toml"))
            // Patched IDE targets; keep the vendored conventions unchanged.
            version("intellij-sdk", "263.7307.353")
            version("intellij-since-build", "263")
            version("intellij-runtime-263", "263.7307.353")
            version("intellij-verifier-ides", "IU-263.7307.353 DB-263.7307.336 IU-263.8311.30")
            version("antlr", "4.13.2")
            version("sql-transpiler-plugin", "0.2.0")
            version("brikk-sql-core", "1.0.1")
            version("brikk-sql-verify", "1.0.1")
            version("brikk-sql-intellij-support", "1.0.1")
        }
    }
}

rootProject.name = "doris-intellij-plugin"
