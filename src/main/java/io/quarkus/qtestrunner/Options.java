package io.quarkus.qtestrunner;

public class Options {
    private static final String className = Options.class.getSimpleName();
    public static final int RUNNER_ERROR_CODE = 5;
    public static final int FINDER_ERROR_CODE = 6;
    public static final int ANALYZER_ERROR_CODE = 7;
    public static final Logger LOGGER = new Logger("qtestrunner.log");
    public static String Q_VERSION;
    public static String Q_REPO;
    public static String BUILDER_IMAGE;
    public static String IMAGE_TAG;

    private static String getNextArg(String[] arguments, int position) {
        if (position + 1 < arguments.length) {
            return arguments[position + 1];
        }
        LOGGER.logError(className, "A value is expected after: " + arguments[position]);
        throw new RuntimeException("Error while getting a value of an argument.");
    }

    private static void checkFormat(String argument, String regex) {
        if (!argument.matches(regex)) {
            LOGGER.logError(className, "Given argument (" + argument + ") doesn't match expected format: " + regex);
            throw new RuntimeException("Error while checking the format of an argument.");
        }
    }

    private static String getValue(String optionsValue, String envVariable) {
        if (optionsValue != null && !optionsValue.isBlank()) {
            return optionsValue;
        } else if (envVariable != null && System.getenv(envVariable) != null) {
            return System.getenv(envVariable);
        } else {
            LOGGER.logError(className, "There is a missing value (" + envVariable + "), please check documentation and specify it.");
            throw new RuntimeException("Error while assigning value to a variable.");
        }
    }

    public static void setupVariables(String[] arguments) {
        String qVersion = null;
        String qRepo = null;
        String builderImage = null;
        String imageTag = null;
        String argValue;
        for (int i = 0; i < arguments.length; i++) {
            switch (arguments[i]) {
                case "-qv":
                case "--qversion":
                    argValue = getNextArg(arguments, i++);
                    checkFormat(argValue, "([0-9]+\\.)+[0-9]+");
                    qVersion = argValue;
                    break;

                case "-qr":
                case "--qrepo":
                    argValue = getNextArg(arguments, i++);
                    checkFormat(argValue, "https://[a-z0-9./]+\\.git");
                    qRepo = argValue;
                    break;

                case "-bi":
                case "--builderimage":
                    argValue = getNextArg(arguments, i++);
                    checkFormat(argValue, "[a-z0-9./-]+");
                    builderImage = argValue;
                    break;

                case "-it":
                case "--imagetag":
                    argValue = getNextArg(arguments, i++);
                    checkFormat(argValue, "[a-zA-Z0-9._-]+");
                    imageTag = argValue;
                    break;

                default:
                    throw new RuntimeException("Unknown argument: " + arguments[i]);
            }
        }

        Q_VERSION = getValue(qVersion, "QUARKUS_VERSION");
        Q_REPO = getValue(qRepo, "QUARKUS_REPO");
        BUILDER_IMAGE = getValue(builderImage, "BUILDER_IMAGE_WITHOUT_TAG");
        IMAGE_TAG = getValue(imageTag, "BUILD_DISPLAY_NAME");
    }

    public static int compareVersions(String version1, String version2) {
        String[] parts1 = version1.split("\\.");
        String[] parts2 = version2.split("\\.");

        int maxLength = Math.max(parts1.length, parts2.length);

        for (int i = 0; i < maxLength; i++) {
            int num1 = i < parts1.length ? Integer.parseInt(parts1[i]) : 0;
            int num2 = i < parts2.length ? Integer.parseInt(parts2[i]) : 0;

            if (num1 > num2) {
                return 1; // first version is greater
            }
            if (num1 < num2) {
                return -1; // second version is greater
            }
        }

        return 0; // both versions are equal
    }
}
