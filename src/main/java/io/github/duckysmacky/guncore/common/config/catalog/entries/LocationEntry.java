package io.github.duckysmacky.guncore.common.config.catalog.entries;

import io.github.duckysmacky.guncore.common.util.TextUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class LocationEntry extends CatalogEntry {
    private final LocationCoordinates coordinates;

    public LocationEntry(
        boolean enabled,
        String name,
        LocationCoordinates coordinates,
        List<String> descriptionLines
    ) {
        super(enabled, name, descriptionLines);
        this.coordinates = Objects.requireNonNull(coordinates);
    }

    public static LocationEntry createExample() {
        return new LocationEntry(
            true,
            "Spawn",
            new LocationCoordinates(0, 80, 0),
            List.of(
                "&7This is an example location."
            )
        );
    }

    @Override
    public List<String> getProblems() {
        List<String> problems = new ArrayList<>();
        if (name == null || name.trim().isEmpty()) problems.add("missing 'name'");
        if (coordinates == null) problems.add("missing 'coordinates'");
        return problems;
    }

    public LocationCoordinates getCoordinates() {
        return coordinates;
    }

    @Override
    public ItemStack getIcon() {
        return getIcon(null);
    }

    public ItemStack getIcon(String mapName) {
        ItemStack item = new ItemStack(Items.ENDER_PEARL);

        CompoundTag displayTag = item.getOrCreateTagElement("display");

        String coloredName = ChatFormatting.WHITE + "" + ChatFormatting.BOLD + name;
        displayTag.putString("Name", Component.Serializer.toJson(Component.literal(coloredName)));

        ListTag loreList = new ListTag();

        List<String> lines = getDescriptionLines();
        if (!lines.isEmpty()) {
            for (String line : lines) {
                String coloredLine = TextUtils.translateColorCodes(line);
                loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(coloredLine))));
            }
            loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(""))));
        }

        if (mapName != null && !mapName.isEmpty()) {
            String mapLine = ChatFormatting.GREEN + "Map: " + ChatFormatting.WHITE + mapName;
            loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(mapLine))));
        }

        String coordinatesLine = TextUtils.translateColorCodes(String.format("&aCoordinates: &f(%d, %d, %d)", coordinates.x(), coordinates.y(), coordinates.z()));
        loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(coordinatesLine))));

        displayTag.put("Lore", loreList);
        item.addTagElement("display", displayTag);

        return item;
    }

    public record LocationCoordinates(int x, int y, int z) {}
}
