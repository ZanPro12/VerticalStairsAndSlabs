package com.zanpro.verticalstairsandslabs;

import net.minecraft.util.StringRepresentable;

public enum VerticalStairSide implements StringRepresentable {
    LEFT("left"),
    RIGHT("right");

    private final String name;

    private VerticalStairSide(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    @Override
    public String toString() {
        return this.name;
    }

    public VerticalStairSide opposite() {
        return this == LEFT ? RIGHT : LEFT;
    }
}
