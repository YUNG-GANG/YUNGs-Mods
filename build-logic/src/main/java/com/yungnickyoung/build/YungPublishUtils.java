package com.yungnickyoung.build;

import com.modrinth.minotaur.ModrinthExtension;
import net.darkhax.curseforgegradle.TaskPublishCurseForge;
import net.darkhax.curseforgegradle.UploadArtifact;
import org.gradle.api.Action;
import org.gradle.api.Project;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.bundling.AbstractArchiveTask;
import org.gradle.jvm.tasks.Jar;
import org.jspecify.annotations.NullMarked;

import java.util.ArrayList;
import java.util.List;

@NullMarked
public final class YungPublishUtils {
    private YungPublishUtils() {}

    public static void setupRootPublishing(final Project rootProject) {
        rootProject.getTasks().register("publishCurseForge", task -> {
            for (var subProject : rootProject.getSubprojects()) {
                var subTask = subProject.getTasks().findByName("publishCurseForge");
                if (subTask != null) {
                    task.dependsOn(subTask);
                }
            }
        });
        rootProject.getTasks().register("publishModrinth", task -> {
            for (var subProject : rootProject.getSubprojects()) {
                var subTask = subProject.getTasks().findByName("modrinth");
                if (subTask != null) {
                    task.dependsOn(subTask);
                }
            }
        });
        rootProject.getTasks().register("publishCurseAndModrinth", task -> {
            task.dependsOn("publishCurseForge", "publishModrinth");
            task.setGroup("publishing");
            task.setDescription("Upload to CurseForge and Modrinth");
        });
        rootProject.getTasks().register("publishToMavenLocal", task -> {
            for (var subProject : rootProject.getSubprojects()) {
                var subTask = subProject.getTasks().findByName("publishToMavenLocal");
                if (subTask != null) {
                    task.dependsOn(subTask);
                }
            }
            task.setGroup("publishing");
            task.setDescription("Publish all subprojects to Maven Local repository");
        });
    }

    public static void setupCurseforgePublishing(final Project project, final String projectId, final String taskName, final Action<? super UploadArtifact> configure) {
        var tasks = project.getTasks();
        var compatibleVersionsProperty = project.property("compatible_versions");
        if (compatibleVersionsProperty == null) {
            throw new RuntimeException("No compatible_versions property");
        }
        String[] compatibleVersions = compatibleVersionsProperty.toString().split(",");
        tasks.register("publishCurseForge", TaskPublishCurseForge.class).configure(task -> {
            task.dependsOn(tasks.named(taskName));
            task.setGroup("publishing");
            task.setDescription("Upload to Curseforge");
            task.notCompatibleWithConfigurationCache("Uploading not compatible with configuration cache");

            task.apiToken = project.getProviders().gradleProperty("curseforgeApiKey");
            var mainFile = task.upload(projectId, tasks.named(taskName, AbstractArchiveTask.class).map(AbstractArchiveTask::getArchiveFile).get());
            mainFile.displayName = project.provider(() -> "[%s] %s v%s%s".formatted(
                    YungBuildUtils.getMinecraftVersion(project),
                    project.getProviders().gradleProperty("mod_full_name").get(),
                    project.getProviders().gradleProperty("mod_version").get(),
                    YungBuildUtils.getLoaderName(project).map(l -> " ("+l+")").orElse("").get()));
            mainFile.releaseType = "release";
            for (var version : compatibleVersions) {
                mainFile.addGameVersion(version);
            }
            mainFile.addEnvironment("client", "server");
            mainFile.changelogType = "markdown";
            mainFile.changelog = getChangelog(project);
            task.debugMode = isReleaseSuppressed(project);
            configure.execute(mainFile);
            var ext = project.getExtensions().findByType(CurseforgeConfigurationExtension.class);
            if (ext != null) {
                ext.actions.forEach(a -> a.execute(mainFile));
            }
        });
    }

    public static void setupModrinthPublishing(final Project project, final String projectId, final String taskName, final Action<? super ModrinthExtension> configure) {
        var tasks = project.getTasks();
        var compatibleVersionsProperty = project.findProperty("compatible_versions");
        if (compatibleVersionsProperty == null) {
            throw new RuntimeException("No compatible_versions property");
        }
        String[] compatibleVersions = compatibleVersionsProperty.toString().split(",");
        var mr = project.getExtensions().getByType(ModrinthExtension.class);
        mr.getToken().set(project.getProviders().gradleProperty("modrinthToken"));
        mr.getProjectId().set(projectId);
        mr.getVersionName().set(project.provider(() -> "[%s] v%s%s".formatted(
                YungBuildUtils.getMinecraftVersion(project),
                project.getProviders().gradleProperty("mod_version").get(),
                YungBuildUtils.getLoaderName(project).map(l -> " ("+l+")").orElse("").get())));
        mr.getVersionNumber().set(YungBuildUtils.getVersionNumber(project));
        mr.getVersionType().set("release");
        mr.getUploadFile().set(tasks.named(taskName));
        mr.getChangelog().set(getChangelog(project));
        for (var version : compatibleVersions) {
            mr.gameVersions.add(version);
        }
        mr.getDebugMode().set(isReleaseSuppressed(project));
        configure.execute(mr);
        tasks.named("modrinth", task -> task.dependsOn(tasks.named(taskName)));
    }

    // this might happen in any order, so to make it work all the time we sometimes have to defer the configuration until
    // setupCurseforgePublishing has run by shoving it into an extension
    // note that a similar thing is not necessary for Modrinth as their plugin is already structured like that
    public static void additionalCurseforgeConfiguration(final Project project, final Action<? super UploadArtifact> configure) {
        var task = project.getTasks().findByName("publishCurseforge");
        if (task instanceof TaskPublishCurseForge taskPublishCurseForge && !taskPublishCurseForge.getUploadArtifacts().isEmpty()) {
            configure.execute(taskPublishCurseForge.getUploadArtifacts().getFirst());
        } else {
            var ext = project.getExtensions().findByType(CurseforgeConfigurationExtension.class);
            if (ext == null) {
                ext = new CurseforgeConfigurationExtension();
                project.getExtensions().add(CurseforgeConfigurationExtension.class, "CurseforgeConfiguration", ext);
            }
            ext.actions.add(configure);
        }
    }

    public static void additionalModrinthConfiguration(final Project project, final Action<? super ModrinthExtension> configure) {
        configure.execute(project.getExtensions().getByType(ModrinthExtension.class));
    }

    private static boolean isReleaseSuppressed(final Project project) {
        // In a composite build, only the outer invocation receives the command-line arguments.
        var invocation = project.getGradle();
        while (invocation.getParent() != null) {
            invocation = invocation.getParent();
        }

        // Read -P directly so a saved Gradle property cannot enable future releases.
        var arguments = invocation.getStartParameter().getProjectProperties();
        return !project.getRootProject().getName().equals(arguments.get("yungsReleaseProject"));
    }

    private static Provider<String> getChangelog(final Project project) {
        return project.getProviders()
                .fileContents(project.getRootProject().getLayout().getProjectDirectory().file(project.provider(() -> "CHANGELOG.md")))
                .getAsText()
                .orElse("No changelog provided");
    }

    private static class CurseforgeConfigurationExtension {
        private final List<Action<? super UploadArtifact>> actions = new ArrayList<>();
    }
}
