package io.github.duckysmacky.guncore.common.config.catalog.entries;

import io.github.duckysmacky.guncore.common.config.catalog.Rarity;

import java.util.Collections;
import java.util.List;

/** Item of an "items" build-a-class slot; always common, additional items are ignored */
public class BaseItemEntry extends ItemEntry {
    public BaseItemEntry(boolean enabled, String name, String itemId, int itemAmount) {
        super(enabled, name, Rarity.COMMON, itemId, itemAmount, null, Collections.emptyList(), Collections.emptyList());
    }

    public static BaseItemEntry createExample() {
        return new BaseItemEntry(true, "Cooked Beef", "minecraft:cooked_beef", 64);
    }

    @Override
    public Rarity getRarity() {
        return Rarity.COMMON;
    }

    @Override
    public List<String> getProblems() {
        List<String> problems = super.getProblems();
        problems.remove("missing 'rarity'");
        return problems;
    }
}
