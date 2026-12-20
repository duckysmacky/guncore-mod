package io.github.duckysmacky.guncore.common.config.registry;

import java.util.List;

/** One JSON list file inside a {@link Registry} */
public interface RegistryType {
    String name();

    String getJsonFile();

    Class<? extends RegistryEntry> getEntryClass();

    List<? extends RegistryEntry> createDefaults();
}
