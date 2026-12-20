package io.github.duckysmacky.guncore.server.menu.entries;

import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;

public class GameruleToggleEntry extends ToggleButtonEntry {
    public GameruleToggleEntry(BaseMenuPage menu, String rule) {
        super(
            menu,
            () -> GameManager.isWorldGamerule(rule),
            (player, state) -> GameManager.setWorldGamerule(rule, state)
        );
    }
}
