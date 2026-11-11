package com.yungnickyoung.build;

import org.gradle.api.Project;
import org.gradle.api.artifacts.*;
import org.gradle.api.attributes.Attribute;
import org.gradle.api.internal.artifacts.DefaultModuleIdentifier;
import org.gradle.api.internal.artifacts.dependencies.DefaultMinimalDependency;
import org.gradle.api.internal.artifacts.dependencies.DefaultMutableVersionConstraint;
import org.gradle.api.internal.provider.Providers;
import org.gradle.api.plugins.ExtraPropertiesExtension;
import org.gradle.api.provider.Provider;
import org.jspecify.annotations.NullMarked;

import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Objects;

@NullMarked
public final class YungBuildUtils {
    private YungBuildUtils() {}

    public static final Attribute<String> LOADER_ATTRIBUTE = Attribute.of("io.github.mcgradleconventions.loader", String.class);
    public static final String LOADER_PROPERTY = "com.yungnickyoung.build.loader";

    public static void setupRootBuild(final Project rootProject) {
        rootProject.getTasks().register("build", task -> {
            for (var subProject : rootProject.getSubprojects()) {
                var subTask = subProject.getTasks().findByName("build");
                if (subTask != null) {
                    task.dependsOn(subTask);
                }
            }
            task.setGroup("build");
            task.setDescription("Build all subprojects");
        });
    }

    public static void setLoaderName(final Project project, final String loader) {
        project.getExtensions().getByType(ExtraPropertiesExtension.class).set(LOADER_PROPERTY, loader);
    }

    public static Provider<String> getLoaderName(final Project project) {
        return project.provider(() -> {
            var ext = project.getExtensions().getByType(ExtraPropertiesExtension.class);
            return ext.has(LOADER_PROPERTY) ? Objects.toString(ext.get(LOADER_PROPERTY)) : null;
        });
    }

    public static Provider<String> getVersionNumber(final Project project) {
        return project.provider(() -> {
            String mc = YungBuildUtils.getMinecraftVersion(project);
            String loader = YungBuildUtils.getLoaderName(project).getOrNull();
            String version = project.getProviders().gradleProperty("mod_version").get();
            return loader == null ? "%s-%s".formatted(mc, version) : "%s-%s-%s".formatted(mc, loader, version);
        });
    }

    public static Project getLoaderProject(final Project project, final String loaderName) {
        return project.project(getLoaderProjectPath(project, loaderName));
    }

    public static String getLoaderProjectPath(final Project project, final String loaderName) {
        var rootProject = project.getRootProject();
        return ":%s-%s".formatted(rootProject.getName(), loaderName);
    }
    
    public static boolean needsYungsApi(final Project project) {
        Object prop = project.findProperty("needs_yungs_api");
        if (prop == null) {
            return false;
        }
        return prop != Boolean.FALSE && !prop.toString().toLowerCase(Locale.ROOT).equals("false");
    }

    public static Provider<MinimalExternalModuleDependency> getYungsApi(final Project project, String loader) {
        var mcVersion = getMinecraftVersion(project);
        var version = getVersionString(project, "yungs-api");
        var dep = new DefaultMinimalDependency(
                DefaultModuleIdentifier.newId("com.yungnickyoung.minecraft.yungsapi", "YUNGs-API-"+loader),
                new DefaultMutableVersionConstraint("%s-%s".formatted(mcVersion, version)));
        return Providers.of(dep);
    }

    public static String getMinecraftVersion(final Project project) {
        return getVersionString(project, "minecraft");
    }

    public static String getJavaVersion(final Project project) {
        return getVersionString(project, "java");
    }

    public static String getVersionString(final Project project, final String key) {
        var libs = getVersionCatalog(project);
        return libs.findVersion(key)
                .orElseThrow(() -> new NoSuchElementException("No version %s in version catalog".formatted(key)))
                .getRequiredVersion();
    }

    public static Provider<MinimalExternalModuleDependency> getLibrary(final Project project, final String key) {
        var libs = getVersionCatalog(project);
        return libs.findLibrary(key)
                .orElseThrow(() -> new NoSuchElementException("No library %s in version catalog".formatted(key)));
    }

    private static VersionCatalog getVersionCatalog(final Project project) {
        return project.getExtensions().getByType(VersionCatalogsExtension.class).named("libs");
    }
}
