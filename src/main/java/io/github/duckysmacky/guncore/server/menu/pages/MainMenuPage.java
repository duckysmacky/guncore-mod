package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.game.EquipmentMode;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.menu.StaticMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.server.menu.entries.SubpageEntry;
import io.github.duckysmacky.guncore.server.stats.Profiles;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class MainMenuPage extends StaticMenuPage {
    public MainMenuPage() {
        super("Menu", null, 3, 9);

        KitEquipmentMenuPage kitMenu = new KitEquipmentMenuPage(this);
        BuildEquipmentMenuPage builderMenu = new BuildEquipmentMenuPage(this);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.IRON_CHESTPLATE))
                .setName("&f&lEquipment")
                .addLoreLine("&7Choose your equipment")
                .getItemStack(),
            player -> {
                if (GameManager.instance().getEquipmentMode() == EquipmentMode.KITS) kitMenu.open(player);
                else builderMenu.open(player);
            }
        ), 1, 0);

        addEntry(new SubpageEntry(
            new ItemStackCustomizer(new ItemStack(Items.COMPASS))
                .setName("&f&lLocations")
                .addLoreLine("&7Choose a location to fight in")
                .getItemStack(),
            new MapsMenuPage(this)
        ), 1, 2);

        addEntry(new ActionEntry(ItemStack.EMPTY, player -> Profiles.openOwn(player, this)) {
            @Override
            public ItemStack getIcon(ServerPlayer player) {
                return ProfileMenuPage.playerHead(player.server, player.getScoreboardName())
                    .setName("&f&lProfile")
                    .addLoreLine("&7Your stats and favorite loadouts")
                    .getItemStack();
            }
        }, 1, 4);

        addEntry(new SubpageEntry(
            new ItemStackCustomizer(new ItemStack(Items.CLOCK))
                .setName("&f&lGame")
                .addLoreLine("&7Set the game modes, join teams and other")
                .getItemStack(),
            new GameMenuPage(this)
        ), 1, 6);

        addEntry(new SubpageEntry(
            new ItemStackCustomizer(new ItemStack(Items.COMPARATOR))
                .setName("&f&lSettings")
                .addLoreLine("&7Adjust different settings")
                .getItemStack(),
            new SettingsMenuPage(this)
        ).operatorOnly(), 1, 8);
    }
}
