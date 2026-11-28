package com.legionmod.thelegion.client;

import com.legionmod.thelegion.ClientConfig;
import com.legionmod.thelegion.TheLegion;
import com.legionmod.thelegion.entity.LegionnaireEntity;
import com.legionmod.thelegion.entity.SoldierClass;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;

/**
 * Skin de cada legionario. Si Minecraft Comes Alive esta instalado, la arma en memoria combinando sus capas
 * (piel clasica + cara + ropa segun la clase + pelo); no se copia ningun archivo. Si no, usa la lista de respaldo.
 */
public class SkinPool {
    private static final String MCA = "mca";
    private static final ResourceLocation MCA_PROBE = new ResourceLocation(MCA, "skins/skin/male/0_classic.png");

    private static List<ResourceLocation> fallback;
    private static Boolean mcaAvailable;
    private static final Map<Long, ResourceLocation> COMPOSED = new HashMap<>();
    private static final Map<String, List<ResourceLocation>> LISTINGS = new HashMap<>();

    public static ResourceLocation get(LegionnaireEntity entity) {
        int seed = entity.getSkinSeed();
        SoldierClass c = entity.getSoldierClass();
        if (ClientConfig.USE_MCA_SKINS.get() && mcaAvailable()) {
            long key = ((long) seed << 8) | (c == null ? 7 : c.ordinal());
            ResourceLocation rl = COMPOSED.get(key);
            if (rl == null) {
                rl = compose(seed, c);
                if (rl == null) rl = fallback(seed);
                if (COMPOSED.size() > 160) clearComposed();
                COMPOSED.put(key, rl);
            }
            return rl;
        }
        return fallback(seed);
    }

    // ---------- respaldo ----------
    private static ResourceLocation fallback(int seed) {
        if (fallback == null) {
            List<ResourceLocation> list = new ArrayList<>();
            ResourceManager rm = Minecraft.getInstance().getResourceManager();
            for (String s : ClientConfig.SKINS.get()) {
                ResourceLocation rl = ResourceLocation.tryParse(s);
                if (rl != null && rm.getResource(rl).isPresent()) list.add(rl);
            }
            if (list.isEmpty()) list.add(new ResourceLocation(TheLegion.MODID, "textures/entity/legionnaire_0.png"));
            fallback = list;
        }
        return fallback.get(Math.floorMod(seed, fallback.size()));
    }

    private static boolean mcaAvailable() {
        if (mcaAvailable == null) {
            mcaAvailable = Minecraft.getInstance().getResourceManager().getResource(MCA_PROBE).isPresent();
        }
        return mcaAvailable;
    }

    private static void clearComposed() {
        for (ResourceLocation rl : COMPOSED.values()) {
            if (rl.getNamespace().equals("minecraft") || rl.getNamespace().equals(TheLegion.MODID)) {
                if (rl.getPath().startsWith("dynamic/")) Minecraft.getInstance().getTextureManager().release(rl);
            }
        }
        COMPOSED.clear();
    }

    // ---------- composicion ----------
    private static ResourceLocation compose(int seed, SoldierClass c) {
        try {
            Random r = new Random(seed * 31L + (c == null ? 7 : c.ordinal()));
            String g = r.nextBoolean() ? "female" : "male";

            ResourceLocation base = pick(r, "skins/skin/" + g, p -> p.endsWith("_classic.png"));
            ResourceLocation face = pick(r, "skins/face/normal", p -> !p.endsWith("blink.png"));
            String job = c == SoldierClass.ARCHER ? "archer"
                    : c == SoldierClass.SPEARMAN ? (r.nextBoolean() ? "weaponsmith" : "guard")
                    : (r.nextBoolean() ? "guard" : "armorer");
            ResourceLocation cloth = pick(r, "skins/clothing/normal/" + g + "/" + job, p -> true);
            if (cloth == null) cloth = pick(r, "skins/clothing/normal/" + g + "/none", p -> true);
            ResourceLocation hair = pick(r, "skins/hair/" + g, p -> true);
            if (base == null) return null;

            ResourceManager rm = Minecraft.getInstance().getResourceManager();
            NativeImage out = new NativeImage(64, 64, true);
            for (ResourceLocation layer : new ResourceLocation[]{base, face, cloth, hair}) {
                if (layer == null) continue;
                Resource res = rm.getResource(layer).orElse(null);
                if (res == null) continue;
                try (InputStream in = res.open(); NativeImage img = NativeImage.read(in)) {
                    if (img.getWidth() == 64 && img.getHeight() == 64) blend(out, img);
                }
            }
            DynamicTexture tex = new DynamicTexture(out);
            return Minecraft.getInstance().getTextureManager().register("legion_skin", tex);
        } catch (Exception e) {
            return null;
        }
    }

    /** Elige un archivo al azar de una carpeta de MCA. */
    private static ResourceLocation pick(Random r, String folder, Predicate<String> filter) {
        List<ResourceLocation> all = LISTINGS.computeIfAbsent(folder, f -> {
            ResourceManager rm = Minecraft.getInstance().getResourceManager();
            List<ResourceLocation> list = new ArrayList<>(rm.listResources(f,
                    rl -> rl.getNamespace().equals(MCA) && rl.getPath().endsWith(".png")).keySet());
            list.sort(Comparator.comparing(ResourceLocation::getPath));
            return list;
        });
        List<ResourceLocation> ok = new ArrayList<>();
        for (ResourceLocation rl : all) if (filter.test(rl.getPath())) ok.add(rl);
        return ok.isEmpty() ? null : ok.get(r.nextInt(ok.size()));
    }

    /** Mezcla "src" encima de "dst" respetando la transparencia. Los pixeles estan en formato ABGR. */
    private static void blend(NativeImage dst, NativeImage src) {
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int s = src.getPixelRGBA(x, y);
                int sa = (s >>> 24) & 0xFF;
                if (sa == 0) continue;
                if (sa == 255) { dst.setPixelRGBA(x, y, s); continue; }
                int d = dst.getPixelRGBA(x, y);
                int da = (d >>> 24) & 0xFF;
                float a = sa / 255.0F;
                float ad = da / 255.0F;
                float oa = a + ad * (1.0F - a);
                if (oa <= 0.0F) continue;
                int rr = mix(s & 0xFF, d & 0xFF, a, ad, oa);
                int gg = mix((s >> 8) & 0xFF, (d >> 8) & 0xFF, a, ad, oa);
                int bb = mix((s >> 16) & 0xFF, (d >> 16) & 0xFF, a, ad, oa);
                dst.setPixelRGBA(x, y, ((int) (oa * 255.0F) << 24) | (bb << 16) | (gg << 8) | rr);
            }
        }
    }

    private static int mix(int sc, int dc, float a, float ad, float oa) {
        return Math.min(255, Math.round((sc * a + dc * ad * (1.0F - a)) / oa));
    }
}
