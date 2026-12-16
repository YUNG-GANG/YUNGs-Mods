# YUNG's mods monorepo

YUNG's mods are all in subprojects here.

## Initial Setup

In order for the other projects to load, you will need YUNG's API to be published to your mavenlocal. To do this, first
[focus](#focus) on `YUNGs-API`, and run the `publishToMavenLocal` Gradle task.

IntelliJ might trip up and not load some Minecraft classes when you first open a project. You can fix this by running a build
for the project you're working on:
```shell
gradlew :YUNGs-Better-Caves:build
```

## Scripts

There are a couple of scripts to manage the repo in gradle/scripts. With a modern (Java 25+) JDK, you can run them.

### Focus

If you want to only activate some projects, use the Focus script:
```shell
# will load only paxi and travelers-titles
# you will probably have to click 'Sync All Gradle Projects' in your IDE afterwards
java gradle/scripts/Focus.java Paxi Travelers-Titles
```
Once you're done, call it again with no args to activate all projects again:
```shell
# you will probably have to click 'Sync All Gradle Projects' in your IDE afterwards
java gradle/scripts/Focus.java
```

### Bump

The bump script increments the version number of a mod.

```shell
java gradle/scripts/Bump.java Paxi
```

By default, it will create a commit. You can override this by passing the `--no-commit` option:

```shell
java gradle/scripts/Bump.java --no-commit Paxi
```

### Release

The release script is for publishing releases to Modrinth and Curseforge.

```shell
java gradle/scripts/Release.java Paxi
```

By default, it will only publish if there is a CHANGELOG.md file in the project. You can override this by passing the
`--allow-no-changelog` option:

```shell
java gradle/scripts/Release.java --allow-no-changelog Paxi
```

You can also do a dry-run, which will not actually publish:

```shell
java gradle/scripts/Release.java --dry-run Paxi
```

## Build logic

Buildscripts are all in the `build-logic` folder.

### Publishing

Use the [release script](#release) to publish new releases. It enables uploads for one mod per Gradle invocation.  
If for some reason you need to run Gradle directly, pass the exact project name on the command line, for example:

```shell
gradlew -PyungsReleaseProject=Paxi :Paxi:publishCurseAndModrinth
```

Without the matching argument (`-PyungsReleaseProject=Paxi` in this example), both CurseForge and Modrinth publishing tasks run in debug mode, meaning nothing will actually be uploaded.

## Conventions

Commit messages should start with their scope, like this:
```
API: make createItemFrameProcessor take in ItemStackTemplates, add createBasicItemFrameProcessor for old behaviour
```

Usually this scope can be written as the project name (including `build-logic`!).
As some mod names are long, you can drop the 'YUNGs' or 'YUNGs-Better' prefix.
If a commit includes code changes to all mods, the scope is `Mods`.
If a commit is general (e.g. changes to README or gitignore files), you can omit the scope.
Changes to the [scripts](#scripts) should use the `build-logic` scope - although they're not *in* that folder, they're conceptually the same.


