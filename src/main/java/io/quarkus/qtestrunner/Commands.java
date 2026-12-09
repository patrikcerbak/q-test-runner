package io.quarkus.qtestrunner;

import java.util.Arrays;
import java.util.List;

public final class Commands {
    public static final List<String> SETUP_COMMANDS = Arrays.asList(
        "rm -rf quarkus",
        "git clone --quiet --depth 1 --branch " + Options.Q_VERSION + " " + Options.Q_REPO
    );

    public static final List<String> PATCH_COMMANDS = Arrays.asList(
        // using Google's mirror of the Maven repo
        "sed -i  's~distributionUrl=https://repo.maven.apache.org/maven2~distributionUrl=https://maven-central.storage-download.googleapis.com/maven2~g' " +
            ".mvn/wrapper/maven-wrapper.properties",
        "sed -i 's#<url>https://repo.maven.apache.org/maven2</url>#<url>https://maven-central.storage-download.googleapis.com/maven2</url>#g' " +
            "integration-tests/gradle/pom.xml",
        "find integration-tests/gradle -name \"settings.gradle\" " +
            "-exec sed -i '/gradlePluginPortal()/{N; s/gradlePluginPortal()\\n\\([ \\t]*\\)mavenCentral()/mavenCentral()\\n\\1gradlePluginPortal()/}' {} \\; " +
            "-exec sed -i 's#mavenCentral()#maven { url \"https://maven-central.storage-download.googleapis.com/maven2\" }#g' {} \\;",
        "find integration-tests/gradle -name \"build.gradle\" " +
            "-exec sed -i '/gradlePluginPortal()/{N; s/gradlePluginPortal()\\n\\([ \\t]*\\)mavenCentral()/mavenCentral()\\n\\1gradlePluginPortal()/}' {} \\; " +
            "-exec sed -i 's#mavenCentral()#maven { url \"https://maven-central.storage-download.googleapis.com/maven2\" }#g' {} \\;",
        "find integration-tests/gradle -name \"settings.gradle.kts\" " +
            "-exec sed -i '/gradlePluginPortal()/{N; s/gradlePluginPortal()\\n\\([ \\t]*\\)mavenCentral()/mavenCentral()\\n\\1gradlePluginPortal()/}' {} \\; " +
            "-exec sed -i 's#mavenCentral()#maven { url = uri(\"https://maven-central.storage-download.googleapis.com/maven2\") }#g' {} \\;",
        "find integration-tests/gradle -name \"build.gradle.kts\" " +
            "-exec sed -i '/gradlePluginPortal()/{N; s/gradlePluginPortal()\\n\\([ \\t]*\\)mavenCentral()/mavenCentral()\\n\\1gradlePluginPortal()/}' {} \\; " +
            "-exec sed -i 's#mavenCentral()#maven { url = uri(\"https://maven-central.storage-download.googleapis.com/maven2\") }#g' {} \\;"
    );

    public static final List<String> BUILD_COMMANDS = Arrays.asList(
        "./mvnw install --batch-mode -Dquickly"
    );

    public static String TEST_COMMAND =
        "./mvnw verify --batch-mode -f integration-tests/pom.xml -fn " +
            "-Dnative -Dquarkus.native.native-image-xmx=8g " +
            "-Dquarkus.native.container-build=true " +
            "-Dquarkus.native.builder-image=\"" + Options.BUILDER_IMAGE + ":" + Options.IMAGE_TAG + "\" " +
            "-Dmaven.test.failure.ignore=true -Dno-format " +
            "-Dtest-containers -Dstart-containers -Ddocker -pl ";

    public static final List<String> AFTER_TEST_COMMANDS = Arrays.asList(
        "find quarkus/integration-tests/*/target/*-reports/ -type f -name '*.xml' > report-list.txt"
    );
}
