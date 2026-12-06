plugins {
    `maven-publish`
    signing
}

group = providers.gradleProperty("sysflowGroup").orElse("com.sysflow").get()
version = providers.gradleProperty("sysflowVersion").orElse("0.1.0-SNAPSHOT").get()

publishing {
    repositories {
        maven {
            name = "mavenCentral"
            url = uri(
                if (version.toString().endsWith("SNAPSHOT")) {
                    "https://central.sonatype.com/repository/maven-snapshots/"
                } else {
                    "https://ossrh-staging-api.central.sonatype.com/service/local/staging/deploy/maven2/"
                }
            )
            credentials(PasswordCredentials::class)
        }
    }
}

afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                artifactId = "sysflow"
                pom {
                    name.set("SysFlow")
                    description.set("Battery and power save mode flows for Android.")
                    url.set("https://github.com/vendetta1-1/sysflow")
                    licenses {
                        license {
                            name.set("The Apache License, Version 2.0")
                            url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                            distribution.set("repo")
                        }
                    }
                    developers {
                        developer {
                            id.set("vendetta1-1")
                            name.set("Alexander Berezhnoi")
                            url.set("https://github.com/vendetta1-1")
                        }
                    }
                    scm {
                        url.set("https://github.com/vendetta1-1/sysflow")
                        connection.set("scm:git:git://github.com/vendetta1-1/sysflow.git")
                        developerConnection.set("scm:git:ssh://git@github.com/vendetta1-1/sysflow.git")
                    }
                }
            }
        }
    }
}

signing {
    val signingKey = providers.gradleProperty("signingInMemoryKey").orNull
    if (signingKey != null) {
        useInMemoryPgpKeys(
            providers.gradleProperty("signingInMemoryKeyId").orNull,
            signingKey,
            providers.gradleProperty("signingInMemoryKeyPassword").orNull,
        )
        sign(publishing.publications)
    }
}
