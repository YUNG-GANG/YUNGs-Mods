package com.yungnickyoung.build;

import org.gradle.api.Project;
import org.gradle.api.artifacts.MinimalExternalModuleDependency;
import org.gradle.api.artifacts.VersionCatalog;
import org.gradle.api.artifacts.VersionCatalogsExtension;
import org.gradle.api.attributes.Attribute;
import org.gradle.api.provider.Provider;
import org.jspecify.annotations.NullMarked;

import java.util.Locale;
import java.util.NoSuchElementException;

@NullMarked
public final class YungBuildUtils {
    private YungBuildUtils() {}

    public static final Attribute<String> LOADER_ATTRIBUTE = Attribute.of("io.github.mcgradleconventions.loader", String.class);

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
        return getLibrary(project, "yungs-api")
                .map(MinimalExternalModuleDependency::copy)
                .map(dep -> {
                    dep.version(v -> v.require("%s-%s-%s".formatted(mcVersion, loader, version)));
                    return dep;
                });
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
