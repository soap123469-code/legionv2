package com.legionmod.thelegion.client;

import com.legionmod.thelegion.builder.BuildOption;
import com.legionmod.thelegion.builder.Cost;
import com.legionmod.thelegion.network.BuildRequestPacket;
import com.legionmod.thelegion.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Menu del constructor. Mira al lugar donde quieres construir ANTES de abrirlo; al elegir una obra se construye ahi.
 * Pasa el cursor sobre cada obra para ver los materiales que pide (salen de tu inventario).
 */
public class BuilderScreen extends Screen {
    private enum Page { MAIN, HOUSES, WALLS }

    private final int entityId;
    private Page page = Page.MAIN;

    public BuilderScreen(int entityId) {
        super(Component.translatable("gui.thelegion.builder.title"));
        this.entityId = entityId;
    }

    @Override
    protected void init() {
        int bw = 210;
        int x = this.width / 2 - bw / 2;
        int y = this.height / 2 - 62;
        int step = 24;
        switch (page) {
            case MAIN -> {
                button(x, y, bw, Component.translatable("gui.thelegion.builder.houses"),
                        b -> { page = Page.HOUSES; rebuildWidgets(); });
                option(x, y + step, bw, BuildOption.TERRAIN);
                button(x, y + 2 * step, bw, Component.translatable("gui.thelegion.builder.walls"),
                        b -> { page = Page.WALLS; rebuildWidgets(); });
                option(x, y + 3 * step, bw, BuildOption.GATE);
                option(x, y + 4 * step, bw, BuildOption.FORTRESS);
                button(x, y + 5 * step, bw, Component.translatable("gui.thelegion.builder.close"), b -> onClose());
            }
            case HOUSES -> {
                option(x, y, bw, BuildOption.HOUSE_SMALL);
                option(x, y + step, bw, BuildOption.HOUSE_MEDIUM);
                option(x, y + 2 * step, bw, BuildOption.HOUSE_LARGE);
                button(x, y + 4 * step, bw, Component.translatable("gui.thelegion.builder.back"),
                        b -> { page = Page.MAIN; rebuildWidgets(); });
            }
            case WALLS -> {
                option(x, y, bw, BuildOption.WALL_LOW);
                option(x, y + step, bw, BuildOption.WALL_MEDIUM);
                option(x, y + 2 * step, bw, BuildOption.WALL_HIGH);
                button(x, y + 4 * step, bw, Component.translatable("gui.thelegion.builder.back"),
                        b -> { page = Page.MAIN; rebuildWidgets(); });
            }
        }
    }

    private void button(int x, int y, int w, Component label, Button.OnPress onPress) {
        this.addRenderableWidget(Button.builder(label, onPress).bounds(x, y, w, 20).build());
    }

    private void option(int x, int y, int w, BuildOption opt) {
        Component label = Component.translatable("option.thelegion." + opt.name().toLowerCase());
        this.addRenderableWidget(Button.builder(label, b -> {
                    ModNetwork.CHANNEL.sendToServer(new BuildRequestPacket(entityId, opt.ordinal()));
                    onClose();
                })
                .bounds(x, y, w, 20)
                .tooltip(Tooltip.create(costs(opt)))
                .build());
    }

    private static Component costs(BuildOption opt) {
        MutableComponent c = Component.empty();
        for (int i = 0; i < opt.costs.length; i++) {
            Cost cost = opt.costs[i];
            if (i > 0) c.append(Component.literal("\n"));
            c.append(Component.literal(cost.amount() + " x "))
                    .append(Component.translatable("material.thelegion." + cost.material().key));
        }
        return c;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 92, 0xFFFFFF);
        g.drawCenteredString(this.font, Component.translatable("gui.thelegion.builder.hint"),
                this.width / 2, this.height / 2 - 78, 0xC8C8C8);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
