package com.legionmod.thelegion.builder;

/** Obras que ofrece el constructor, con lo que cuesta cada una. */
public enum BuildOption {
    HOUSE_SMALL(Category.HOUSE, c(BuildMaterial.PLANKS, 30), c(BuildMaterial.LOGS, 4),
            c(BuildMaterial.STONE, 8), c(BuildMaterial.GLASS, 2)),
    HOUSE_MEDIUM(Category.HOUSE, c(BuildMaterial.PLANKS, 50), c(BuildMaterial.LOGS, 5),
            c(BuildMaterial.STONE, 10), c(BuildMaterial.GLASS, 4)),
    HOUSE_LARGE(Category.HOUSE, c(BuildMaterial.PLANKS, 90), c(BuildMaterial.LOGS, 10),
            c(BuildMaterial.STONE, 24), c(BuildMaterial.GLASS, 8)),
    TERRAIN(Category.TERRAIN, c(BuildMaterial.STONE, 20), c(BuildMaterial.LOGS, 2), c(BuildMaterial.IRON, 2)),
    WALL_LOW(Category.WALL, c(BuildMaterial.STONE, 48)),
    WALL_MEDIUM(Category.WALL, c(BuildMaterial.STONE, 96), c(BuildMaterial.LOGS, 8)),
    WALL_HIGH(Category.WALL, c(BuildMaterial.STONE, 192), c(BuildMaterial.LOGS, 16), c(BuildMaterial.PLANKS, 24)),
    GATE(Category.GATE, c(BuildMaterial.IRON, 12), c(BuildMaterial.STONE, 24), c(BuildMaterial.REDSTONE, 2)),
    FORTRESS(Category.FORTRESS, c(BuildMaterial.STONE, 300), c(BuildMaterial.LOGS, 30),
            c(BuildMaterial.PLANKS, 60), c(BuildMaterial.IRON, 8));

    public enum Category { HOUSE, TERRAIN, WALL, GATE, FORTRESS }

    public final Category category;
    public final Cost[] costs;

    BuildOption(Category category, Cost... costs) {
        this.category = category;
        this.costs = costs;
    }

    private static Cost c(BuildMaterial m, int n) {
        return new Cost(m, n);
    }
}
