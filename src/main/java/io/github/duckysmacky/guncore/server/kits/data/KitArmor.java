package io.github.duckysmacky.guncore.server.kits.data;

public class KitArmor {
    private final KitItem helmet;
    private final KitItem chestplate;
    private final KitItem leggings;
    private final KitItem boots;

    public KitArmor(KitItem helmet, KitItem chestplate, KitItem leggings, KitItem boots) {
        this.helmet = helmet;
        this.chestplate = chestplate;
        this.leggings = leggings;
        this.boots = boots;
    }

    /** Pieces in armor inventory order (boots first), null for an unset piece */
    public KitItem[] toArray() {
        return new KitItem[]{boots, leggings, chestplate, helmet};
    }

    /** Returns null if every piece is null */
    public static KitArmor fromArray(KitItem[] pieces) {
        if (pieces[0] == null && pieces[1] == null && pieces[2] == null && pieces[3] == null) return null;
        return new KitArmor(pieces[3], pieces[2], pieces[1], pieces[0]);
    }
}
