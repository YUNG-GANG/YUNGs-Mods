import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

void printUsage() {
    IO.println("""
        Usage:
            java gradle/scripts/Bump.java [--no-commit] <project_names...>
        """);
}

private boolean run(Path in, boolean quiet, String... command) throws IOException, InterruptedException {
    var processBuilder = new ProcessBuilder(command)
            .inheritIO()
            .directory(in.toFile());
    processBuilder.redirectOutput(ProcessBuilder.Redirect.PIPE);
    processBuilder.redirectErrorStream(true);
    var process = processBuilder.start();
    process.waitFor();
    boolean result = process.exitValue() == 0;
    if (!quiet || !result) {
        IO.print((result ? "Run command %s:%n" : "Failed to run command '%s':%n").formatted(String.join(" ", command)));
        try (var reader = process.inputReader()) {
            IO.println(String.join("\n", reader.lines().toList()));
        }
    }

    return result;
}

private List<String> eval(Path in, String... command) throws IOException, InterruptedException {
    var processBuilder = new ProcessBuilder(command)
            .inheritIO()
            .directory(in.toFile());
    processBuilder.redirectOutput(ProcessBuilder.Redirect.PIPE);
    processBuilder.redirectErrorStream(true);
    var process = processBuilder.start();
    process.waitFor();
    try (var reader = process.inputReader()) {
        return reader.lines().toList();
    }
}

record ParsedArgs(boolean noCommit, String[] projectNames) {}

ParsedArgs parseArgs(String[] args) {
    boolean noCommit = false;

    for (int i = 0; i < args.length; i++) {
        var arg = args[i];
        if (arg.startsWith("--")) {
            if (arg.equals("--no-commit")) {
                noCommit = true;
            } else {
                throw new RuntimeException("unknown arg "+arg);
            }
        } else {
            return new ParsedArgs(noCommit, Arrays.copyOfRange(args, i, args.length));
        }
    }

    throw new RuntimeException("no args");
}

void main(String[] args) throws IOException, InterruptedException {
    ParsedArgs actualArgs;
    try {
        actualArgs = parseArgs(args);
    } catch (RuntimeException e) {
        printUsage();
        return;
    }

    // validation
    var wd = Path.of(System.getProperty("user.dir"));
    if (!Files.isRegularFile(wd.resolve("gradlew"))) {
        IO.println("Please run this script from the monorepo directory");
        return;
    }
    for (var proj : actualArgs.projectNames()) {
        if (proj.contains(".") || proj.contains(File.separator)) {
            IO.print("'%s' is not a valid project name%n".formatted(proj));
            return;
        }
        var dir = Path.of(proj).toAbsolutePath();
        if (!dir.startsWith(wd) || !Files.isDirectory(dir)) {
            IO.print("No such project '%s'%n".formatted(proj));
            return;
        }

        var gradleProps = dir.resolve("gradle.properties");
        if (!Files.isRegularFile(gradleProps)) {
            IO.print("Project '%s' has no gradle.properties%n".formatted(proj));
            return;
        }
    }

    if (!actualArgs.noCommit() && eval(Path.of("."), "git", "status", "--porcelain").stream().anyMatch(line -> !line.startsWith("?") && !line.startsWith(" "))) {
        IO.println("There are staged changes. Unstage, stash, or commit them.");
        return;
    }

    // run
    Pattern pattern = Pattern.compile("^mod_version=(.*)$");
    Map<String, String> projectNewVersions = new HashMap<>();
    for (var proj : actualArgs.projectNames()) {
        var dir = Path.of(proj).toAbsolutePath();
        var gradleProps = dir.resolve("gradle.properties");
        String version;
        try (var lines = Files.lines(gradleProps)) {
            version = lines.map(pattern::matcher)
                    .filter(Matcher::find)
                    .map(m -> m.group(1))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException(
                            "Project %s's gradle.properties did not contain a mod_version line".formatted(proj)));
        }
        List<String> versionComponents = Arrays.asList(version.split(Pattern.quote(".")));
        String lastComponent = versionComponents.getLast();
        int lastComponentAsNumber;
        try {
            lastComponentAsNumber = Integer.parseInt(lastComponent);
        } catch (NumberFormatException e) {
            throw new RuntimeException("Couldn't bump version %s as the last component (%s) is not numeric".formatted(
                    String.join(".", versionComponents),
                    lastComponent));
        }
        versionComponents.set(versionComponents.size() - 1, Integer.toString(lastComponentAsNumber + 1));
        projectNewVersions.put(proj, String.join(".", versionComponents));
    }
    // write
    for (var proj : actualArgs.projectNames()) {
        var dir = Path.of(proj).toAbsolutePath();
        var gradleProps = dir.resolve("gradle.properties");
        try (var lines = Files.lines(gradleProps)) {
            String newGradlePropsText = lines
                    .map(line -> {
                        var matcher = pattern.matcher(line);
                        if (!matcher.find()) {
                            return line;
                        }

                        return "mod_version=" + projectNewVersions.get(proj);
                    })
                    .collect(Collectors.joining("\n"));
            Files.writeString(gradleProps, newGradlePropsText);
        }
        if (proj.equals("YUNGs-API")) {
            var yungsApiVersionPattern = Pattern.compile("^(yungs-api\\s*=\\s*)\"([^\"]*)\"$");
            var libsVersionsToml = Path.of("gradle/libs.versions.toml");
            try (var lines = Files.lines(libsVersionsToml)) {
                String newLibsVersionsTomlText = lines
                        .map(line -> {
                            var matcher = yungsApiVersionPattern.matcher(line);
                            if (!matcher.find()) {
                                return line;
                            }
                            return matcher.replaceFirst("$1\"%s\"".formatted(projectNewVersions.get(proj)));
                        })
                        .collect(Collectors.joining("\n"));
                Files.writeString(libsVersionsToml, newLibsVersionsTomlText);
            }
        }
        IO.println("Bumped %s version to %s".formatted(proj, projectNewVersions.get(proj)));
    }
    // commit
    if (actualArgs.noCommit()) {
        IO.println("NOT committing...");
        return;
    }

    for (var proj : actualArgs.projectNames()) {
        var dir = Path.of(proj).toAbsolutePath();
        run(dir, true, "git", "add", "gradle.properties");
        if (proj.equals("YUNGs-API")) {
            run(dir, true, "git", "add", "../gradle/libs.versions.toml");
        }
        String compactProjectName = proj.replaceFirst("^YUNGs-(Better-)?", "");
        run(dir, false, "git", "commit", "-m", "%s: v%s.".formatted(compactProjectName, projectNewVersions.get(proj)));
    }
}