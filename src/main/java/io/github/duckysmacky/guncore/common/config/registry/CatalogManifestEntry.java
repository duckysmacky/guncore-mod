package io.github.duckysmacky.guncore.common.config.registry;

import io.github.duckysmacky.guncore.common.util.ItemFinder;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import io.netty.buffer.ByteBuf;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.network.ByteBufUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Declaration of a single catalog inside a manifest JSON file (e.g. {@code catalog/equipment.json}).
 * {@code name}, {@code icon} and {@code description} are optional metadata used as defaults in menus.
 */
public class CatalogManifestEntry {
    private final String catalog;
    private final boolean enabled;
    private final String name;
    private final String icon;
    private final List<String> description;

    public CatalogManifestEntry(String catalog, boolean enabled, String name, String icon, List<String> description) {
        this.catalog = Objects.requireNonNull(catalog);
        this.enabled = enabled;
        this.name = name;
        this.icon = icon;
        this.description = description == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(description));
    }

    public String getCatalog() {
        return catalog;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getName() {
        return name;
    }

    public String getDisplayName() {
        return name != null ? name : formatId(catalog);
    }

    public String getIcon() {
        return icon;
    }

    public ItemStack getIconStack() {
        ItemStack stack = icon != null ? ItemFinder.findItemStack(icon) : ItemStack.EMPTY;
        return stack.isEmpty() ? new ItemStack(Blocks.CHEST) : stack;
    }

    public ItemStack getMenuIcon() {
        ItemStackCustomizer item = new ItemStackCustomizer(getIconStack()).setName("&f&l" + getDisplayName());
        description.forEach(item::addLoreLine);
        return item.getItemStack();
    }

    public List<String> getDescription() {
        return description;
    }

    /** Formats a catalog file id into a readable title (e.g. {@code heavy_gear} -> {@code Heavy Gear}) */
    public static String formatId(String id) {
        if (id == null || id.isEmpty()) return "";

        String[] parts = id.split("[_\\-]+");
        StringBuilder result = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (result.length() > 0) result.append(' ');
            result.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return result.length() > 0 ? result.toString() : id;
    }

    public Map<String, Object> toJson() {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("catalog", catalog);
        json.put("enabled", enabled);
        if (name != null) json.put("name", name);
        if (icon != null) json.put("icon", icon);
        if (!description.isEmpty()) json.put("description", description);
        return json;
    }

    public static List<Map<String, Object>> toJsonList(List<CatalogManifestEntry> entries) {
        List<Map<String, Object>> list = new ArrayList<>();
        entries.forEach(entry -> list.add(entry.toJson()));
        return list;
    }

    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, catalog);
        buf.writeBoolean(enabled);
        buf.writeBoolean(name != null);
        if (name != null) ByteBufUtils.writeUTF8String(buf, name);
        buf.writeBoolean(icon != null);
        if (icon != null) ByteBufUtils.writeUTF8String(buf, icon);
        buf.writeInt(description.size());
        description.forEach(line -> ByteBufUtils.writeUTF8String(buf, line));
    }

    public static CatalogManifestEntry fromBytes(ByteBuf buf) {
        String catalog = ByteBufUtils.readUTF8String(buf);
        boolean enabled = buf.readBoolean();
        String name = buf.readBoolean() ? ByteBufUtils.readUTF8String(buf) : null;
        String icon = buf.readBoolean() ? ByteBufUtils.readUTF8String(buf) : null;
        int lineCount = buf.readInt();
        List<String> description = new ArrayList<>(lineCount);
        for (int i = 0; i < lineCount; i++)
            description.add(ByteBufUtils.readUTF8String(buf));

        return new CatalogManifestEntry(catalog, enabled, name, icon, description);
    }
}
