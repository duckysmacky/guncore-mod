package io.github.duckysmacky.guncore.common.config.catalog.entries;

import io.github.duckysmacky.guncore.common.config.registry.RegistryEntry;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public abstract class CatalogEntry implements RegistryEntry {
    protected final boolean enabled;
    protected final String name;
    protected final List<String> descriptionLines;

    public CatalogEntry(
        boolean enabled,
        String name,
        List<String> descriptionLines
    ) {
        this.enabled = enabled;
        this.name = Objects.requireNonNull(name);
        this.descriptionLines = Objects.requireNonNull(descriptionLines);
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public String getName() {
        return name;
    }

    public List<String> getDescriptionLines() {
        return descriptionLines != null ? descriptionLines : Collections.emptyList();
    }

    public abstract ItemStack getIcon();
}
