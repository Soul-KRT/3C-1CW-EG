plugins {
    `java-library`
    id("com.gradleup.shadow") version "9.2.2"
}

group = "ru.cwcode.soul_krt"
version = "1.1.0"

repositories {
    mavenLocal()
    mavenCentral()
    maven("https://repo.purpurmc.org/snapshots")
    maven("https://repo.by1337.space/repository/maven-releases/")
    maven("https://nexus.cwcode.ru:4444/repository/cwcode-public/")
    maven("https://jitpack.io")
}

dependencies {
    compileOnly("org.purpurmc.purpur:purpur-api:1.16.5-R0.1-SNAPSHOT")
    compileOnly("ru.cwcode.tkach.minedi:PaperExtension:1.5.0") { isTransitive = false }
    compileOnly("ru.cwcode.tkach.minedi:Common:1.5.0") { isTransitive = false }
    compileOnly("ru.cwcode.tkach.minedi:Common-CWCode:1.5.0") { isTransitive = false }
    compileOnly("ru.cwcode.cwutils:CWUtils:2.14.0") { isTransitive = false }
    compileOnly("ru.cwcode.commands:PaperCommands:1.5.8") { isTransitive = false }
    compileOnly("ru.cwcode.tkach.config:PaperConfig:2.7.1") { isTransitive = false }
    compileOnly("ru.cwcode.tkach.locale:MiniLocaleNew:2.7.1") { isTransitive = false }
    compileOnly("ru.cwcode.tkach.refreshmenu:RefreshMenu:1.8.2") { isTransitive = false }
    compileOnly("com.github.decentsoftware-eu:decentholograms:2.8.9") { isTransitive = false }
    compileOnly("org.projectlombok:lombok:1.18.42")
    annotationProcessor("org.projectlombok:lombok:1.18.42")
    implementation("com.zaxxer:HikariCP:5.1.0")
    implementation("com.mysql:mysql-connector-j:8.4.0")
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.0")
    testImplementation("org.mockito:mockito-core:5.16.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java { toolchain.languageVersion.set(JavaLanguageVersion.of(17)) }
tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
}
configurations.testImplementation { extendsFrom(configurations.compileOnly.get()) }
tasks.test {
    useJUnitPlatform()
    defaultCharacterEncoding = "UTF-8"
    for (name in listOf("GACHA_TEST_JDBC_URL", "GACHA_TEST_DB_USER", "GACHA_TEST_DB_PASSWORD")) {
        System.getenv(name)?.let { environment(name, it) }
    }
}

// The server-specific ProjectKorra fork is optional, including at build time.
val korraJar = providers.gradleProperty("korraJar")
if (korraJar.isPresent) {
    sourceSets.main { java.srcDir("src/korra/java") }
    dependencies { compileOnly(files(korraJar.get())) }
}

tasks.processResources {
    filteringCharset = "UTF-8"
    filesMatching("plugin.yml") { expand("version" to project.version) }
}
tasks.shadowJar {
    archiveFileName.set("ElementGacha-${project.version}${if (korraJar.isPresent) "-korra" else ""}.jar")
    relocate("com.zaxxer.hikari", "ru.cwcode.elementgacha.libraries.hikari")
    mergeServiceFiles()
}
tasks.build { dependsOn(tasks.shadowJar) }
