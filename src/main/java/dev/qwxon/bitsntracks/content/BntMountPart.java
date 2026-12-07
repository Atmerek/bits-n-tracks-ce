package dev.qwxon.bitsntracks.content;

public enum BntMountPart {
    HOUSING("housing"),
    ARM("arm"),
    SPRING("spring");

    public static final int ALL = (1 << values().length) - 1;
    private static final BntMountPart[] VALUES = values();

    private final String key;

    BntMountPart(String key) {
        this.key = key;
    }

    public int bit() {
        return 1 << this.ordinal();
    }

    public boolean in(int parts) {
        return (parts & this.bit()) != 0;
    }

    public String rowKey() {
        return "bits_n_tracks.tool_panel.row." + this.key;
    }

    public static BntMountPart byIndex(int index) {
        return VALUES[Math.floorMod(index, VALUES.length)];
    }

    public static int count() {
        return VALUES.length;
    }
}
