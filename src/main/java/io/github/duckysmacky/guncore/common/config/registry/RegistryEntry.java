package io.github.duckysmacky.guncore.common.config.registry;

import java.util.Collections;
import java.util.List;

/** Single entry of a {@link Registry} JSON file */
public interface RegistryEntry {
    /** Disabled entries are dropped on load */
    boolean isEnabled();

    String getName();

    /** Problems that make this entry unusable; such entries are skipped on load */
    default List<String> getProblems() {
        return Collections.emptyList();
    }
}
