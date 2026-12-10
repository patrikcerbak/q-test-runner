# Quarkus Test Runner

Quarkus Test Runner (`qtestrunner`) is a utility designed to automate the setup, patching, execution, and analysis of Quarkus integration tests in native mode against specific container builder images.

## What This Project Does

The runner orchestrates a full testing lifecycle in several sequential stages:

1. **Setup**: Clones a shallow copy of the target branch or tag from the specified Quarkus Git repository into a local `quarkus` directory.
2. **Patching**: Updates Maven and Gradle repository URLs to use Google's Maven Central mirror.
3. **Build**: Runs `./mvnw install --batch-mode -Dquickly` inside the cloned Quarkus repository to compile and install all required artifacts.
4. **Test Execution**: Identifies the list of integration test modules suitable for the targeted Quarkus version and runs native integration tests module by module (`./mvnw verify -f integration-tests/pom.xml ... -pl <module>`). Testing continues across modules even if individual tests fail.
5. **Report Collection**: Finds all generated Surefire and Failsafe JUnit XML report files (`quarkus/integration-tests/*/target/*-reports/**/*.xml`) using ([`src/main/java/io/quarkus/qtestrunner/ReportFinder.java`](src/main/java/io/quarkus/qtestrunner/ReportFinder.java:1)).
6. **Failure Analysis and Triage**: Parses test report XML files and evaluates failed or errored test cases against an allowlist of known infrastructure issues (such as Docker registry timeouts or Maven Central rate limits). Matching failures are automatically converted into skipped tests in the XML reports so that environmental flakiness does not mark the overall run as a test regression.

## Command-Line Arguments and Environment Variables

Configuration options can be supplied via command-line flags or environment variables. Command-line arguments take precedence over environment variables.

| Argument | Long Flag | Environment Variable | Description | Expected Format |
| --- | --- | --- | --- | --- |
| `-qv` | `--qversion` | `QUARKUS_VERSION` | Quarkus version tag or branch to test | Numeric dot-separated version (e.g. `3.20.1` or `3.33.2.1`). |
| `-qr` | `--qrepo` | `QUARKUS_REPO` | Git repository URL for Quarkus | HTTPS Git URL ending in `.git` (e.g. `https://github.com/quarkusio/quarkus.git`). |
| `-bi` | `--builderimage` | `BUILDER_IMAGE_WITHOUT_TAG` | Native builder container image repository | Image path without tag (e.g. `quay.io/quarkus/ubi9-quarkus-mandrel-builder-image`). |
| `-it` | `--imagetag` | `BUILD_DISPLAY_NAME` | Tag for the builder container image | An image tag composed of letters, numbers, dots, dashes, or underscores (e.g. `jdk-25`). |

Option parsing and validation logic is implemented in [`src/main/java/io/quarkus/qtestrunner/Options.java`](src/main/java/io/quarkus/qtestrunner/Options.java:1). If a required parameter is missing or does not match the expected format, the application logs an error to `qtestrunner.log` and terminates.

## Where Modules Are Chosen

Integration test module selection is managed in [`src/main/java/io/quarkus/qtestrunner/Modules.java`](src/main/java/io/quarkus/qtestrunner/Modules.java:1).

The method `Modules.getModules(String qVersion)` builds the test list dynamically based on the used Quarkus verson. (Version comparison is performed using `Options.compareVersions`.)

## Test Analysis and Allowlist (Whitelist)

The test failure analysis and triage mechanism consists of two main classes:

### Test Analysis (`FailureAnalyzer.java`)
Located in [`src/main/java/io/quarkus/qtestrunner/FailureAnalyzer.java`](src/main/java/io/quarkus/qtestrunner/FailureAnalyzer.java:1).

After all integration test modules finish executing, `FailureAnalyzer`:
1. Receives the list of XML report files found by `ReportFinder`.
2. Inspects `<testcase>` nodes containing `<failure>` or `<error>` elements.
3. Checks the failure message, `<system-out>`, and `<system-err>` streams against the patterns defined in `AllowList`.
4. If a match is found, replaces the `<failure>` or `<error>` element with a `<skipped>` element containing the original failure details and a diagnostic note in a CDATA section.
5. Updates the test suite summary attributes (`failures`, `errors`, and `skipped` counts) and rewrites the modified XML file.

### Allowlist (`AllowList.java`)
Located in [`src/main/java/io/quarkus/qtestrunner/AllowList.java`](src/main/java/io/quarkus/qtestrunner/AllowList.java:1).

`AllowList` defines regular expressions that identify non-actionable or external infrastructure failures.

## Building and Running

### Build the Runner

```bash
git clone https://github.com/patrikcerbak/q-test-runner.git
cd q-test-runner
mvn package
```

This generates `target/qtestrunner-X.Y.Z.jar` inside the `target` directory.

### Run

You provide the needed parameters as command-line arguments:

```bash
java -jar target/qtestrunner-*.jar \
  -qv <Quarkus version> \
  -qr <url for the Quarkus repository> \
  -bi <builder image URL without tag>\
  -it <builder image tag>
```

All operations, commands executed, and analysis results are logged to the console and appended to `qtestrunner.log`.
