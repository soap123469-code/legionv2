package com.legionmod.thelegion.builder;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Cuenta y descuenta los materiales del inventario del jugador. */
public final class Materials {
    private Materials() { }

    public static List<Cost> missing(Player p, Cost[] costs) {
        List<Cost> out = new ArrayList<>();
        for (Cost c : costs) {
            int have = 0;
            for (ItemStack s : p.getInventory().items) {
                if (c.material().matches(s)) have += s.getCount();
            }
            if (have < c.amount()) out.add(new Cost(c.material(), c.amount() - have));
        }
        return out;
    }

    public static void take(Player p, Cost[] costs) {
        for (Cost c : costs) {
            int left = c.amount();
            for (ItemStack s : p.getInventory().items) {
                if (left <= 0) break;
                if (c.material().matches(s)) {
                    int n = Math.min(left, s.getCount());
                    s.shrink(n);
                    left -= n;
                }
            }
        }
    }
}
