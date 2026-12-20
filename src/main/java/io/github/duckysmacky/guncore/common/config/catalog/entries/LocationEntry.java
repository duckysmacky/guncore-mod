package io.github.duckysmacky.guncore.common.config.catalog.entries;

import com.google.gson.annotations.SerializedName;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionEntry;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionType;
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
    @SerializedName("mapId")
    private final String map;
    private final LocationCoordinates coordinates;

    public LocationEntry(
        boolean enabled,
        String map,
        String name,
        LocationCoordinates coordinates,
        List<String> descriptionLines
    ) {
        super(enabled, name, descriptionLines);
        this.map = Objects.requireNonNull(map);
        this.coordinates = Objects.requireNonNull(coordinates);
    }

    public static LocationEntry createExample() {
        return new LocationEntry(
            true,
            "default",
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
        if (map == null || map.trim().isEmpty()) problems.add("missing 'mapId'");
        if (coordinates == null) problems.add("missing 'coordinates'");
        return problems;
    }

    /** Id of a {@code MAPS} menu section */
    public String getMap() {
        return map;
    }

    public LocationCoordinates getCoordinates() {
        return coordinates;
    }

    @Override
    public ItemStack getIcon() {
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

        String mapDisplay = ConfigManager.instance().getMenuSectionManager()
            .find(MenuSectionType.MAPS, map)
            .map(MenuSectionEntry::getName)
            .orElse(map);
        String mapLine = ChatFormatting.GREEN + "Map: " + ChatFormatting.WHITE + mapDisplay;
        loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(mapLine))));

        String coordinatesLine = TextUtils.translateColorCodes(String.format("&aCoordinates: &f(%d, %d, %d)", coordinates.x(), coordinates.y(), coordinates.z()));
        loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(coordinatesLine))));

        displayTag.put("Lore", loreList);
        item.addTagElement("display", displayTag);

        return item;
    }

    public record LocationCoordinates(int x, int y, int z) {}
}
