package io.github.duckysmacky.guncore.common.config.menus;

import io.github.duckysmacky.guncore.common.config.registry.RegistryEntry;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import net.minecraft.item.ItemStack;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Menu section (gun category, attachment type, kit class, map) which catalog entries are grouped by, referenced by its id */
public class MenuSectionEntry implements RegistryEntry {
    private final boolean enabled;
    private final String id;
    private final String name;
    private final String iconItemId;
    private final List<String> descriptionLines;

    public MenuSectionEntry(
        boolean enabled,
        String id,
        String name,
        String iconItemId,
        List<String> descriptionLines
    ) {
        this.enabled = enabled;
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.iconItemId = Objects.requireNonNull(iconItemId);
        this.descriptionLines = Objects.requireNonNull(descriptionLines);
    }

    public static List<MenuSectionEntry> defaultKitClasses() {
        return Collections.singletonList(new MenuSectionEntry(
            true, "default", "Default Class", "minecraft:iron_chestplate",
            Collections.singletonList("&7This is an example kit class")
        ));
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ItemStack getIcon() {
        ItemStackCustomizer icon = ItemStackCustomizer.from(iconItemId).setName("&f&l" + name);
        // Gson skips the constructor, so an omitted field stays null
        if (descriptionLines != null) descriptionLines.forEach(icon::addLoreLine);
        return icon.getItemStack();
    }
}
