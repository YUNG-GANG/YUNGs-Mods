import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;
import java.util.Locale;

void printUsage() {
    IO.println("""
        Usage:
            java gradle/scripts/Release.java [--allow-no-changelog] [--dry-run] <project_names...>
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

record ParsedArgs(boolean allowNoChangelog, boolean dryRun, String[] projectNames) {}

ParsedArgs parseArgs(String[] args) {
    boolean allowNoChangelog = false;
    boolean dryRun = false;

    for (int i = 0; i < args.length; i++) {
        var arg = args[i];
        if (arg.startsWith("--")) {
            if (arg.equals("--allow-no-changelog")) {
                allowNoChangelog = true;
            } else if (arg.equals("--dry-run")) {
                dryRun = true;
            } else {
                throw new RuntimeException("unknown arg "+arg);
            }
        } else {
            return new ParsedArgs(allowNoChangelog, dryRun, Arrays.copyOfRange(args, i, args.length));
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

        if (!actualArgs.allowNoChangelog()) {
            var changelog = dir.resolve("CHANGELOG.md");
            if (!Files.isRegularFile(changelog)) {
                IO.print("Project '%s' has no CHANGELOG.md%n".formatted(proj));
                return;
            }
        }
    }

    // run
    for (var proj : actualArgs.projectNames()) {
        if (actualArgs.dryRun()) {
            IO.println("NOT publishing, dry run...");
            if (run(wd,
                    actualArgs.projectNames().length > 1,
                    System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win") ? ".\\gradlew.bat" : "./gradlew",
                    ":%s:publishCurseAndModrinth".formatted(proj))) {
                IO.print("Successfully NOT published project '%s'%n".formatted(proj));
            } else {
                IO.print("Failed to NOT publish project '%s'%n".formatted(proj));
            }

            IO.print("NOT published project '%s'%n".formatted(proj));
        } else {
            IO.println("Publishing project '%s'%n".formatted(proj));
            if (run(wd,
                    actualArgs.projectNames().length > 1,
                    System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win") ? ".\\gradlew.bat" : "./gradlew",
                    "-PyungsReleaseProject=" + proj,
                    ":%s:publishCurseAndModrinth".formatted(proj))) {
                IO.print("Successfully published project '%s'%n".formatted(proj));
            } else {
                IO.print("Failed to publish project '%s'%n".formatted(proj));
            }
        }
    }
}
