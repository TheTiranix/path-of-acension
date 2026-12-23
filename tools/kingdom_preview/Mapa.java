// Dibuja una ciudad entera desde arriba, con sus barrios, y cuenta lo que tardo cada parte. Uso: Mapa <reino> <tamaño> <semilla> <salida.png> [barrios=15]
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

public final class Mapa {
    static ZipFile jar; static final Map<String, Integer> COLORS = new HashMap<>();
    static int color(String base) {
        return COLORS.computeIfAbsent(base, b -> {
            if (b.equals("natural") || b.equals("grass_block")) return 0x7DA650; if (b.equals("water")) return 0x3F76E4; if (b.equals("lava")) return 0xF07A1A;
            String n = b.replace("_stairs", "").replace("_slab", "").replace("_fence", "").replace("_wall", "").replace("tcorigenes:", "").replaceAll("^(waxed_)", "");
            for (String t : new String[] {b + "_top", b, n + "_top", n, n + "s", n + "_planks", n + "_block", n + "_block_side", n.replace("smooth_", "") + "_top", n.replace("smooth_quartz", "quartz_block_bottom")}) {
                var e = jar.getEntry("assets/minecraft/textures/block/" + t + ".png"); if (e == null) continue;
                try { BufferedImage i = ImageIO.read(jar.getInputStream(e)); long r = 0, g = 0, l = 0, c = 0; for (int x = 0; x < i.getWidth(); x++) for (int y = 0; y < i.getWidth(); y++) { int p = i.getRGB(x, y); if ((p >>> 24) < 128) continue; r += p >> 16 & 255; g += p >> 8 & 255; l += p & 255; c++; }
                    if (c > 0) { int col = (int) (r / c) << 16 | (int) (g / c) << 8 | (int) (l / c); return b.contains("leaves") || b.contains("vine") ? (col >> 16 & 255) / 2 << 16 | (col >> 8 & 255) * 7 / 10 << 8 | (col & 255) / 3 : col; } } catch (Exception x) { }
            }
            return b.contains("wheat") ? 0xC8B040 : b.contains("farmland") ? 0x6B4A2A : b.contains("carpet") || b.contains("wool") ? 0xB05050 : 0x909090;
        });
    }
    public static void main(String[] a) throws Exception {
        jar = new ZipFile(a[0]); String id = a[1]; int size = Integer.parseInt(a[2]); long seed = Long.parseLong(a[3]); int mask = a.length > 5 ? Integer.parseInt(a[5]) : 15;
        long t = System.nanoTime(); Town town = new Town(id, size, seed, mask); System.out.printf("%s %d: mapa %d ms;", id, size, (System.nanoTime() - t) / 1000000);
        int r = town.radius + Town.EDGE; BufferedImage out = new BufferedImage(r * 2 + 1, r * 2 + 1, BufferedImage.TYPE_INT_RGB); int[][] tops = new int[r * 2 + 1][r * 2 + 1];
        int[] people = new int[5];
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) out.setRGB(x + r, z + r, town.isLand(x, z) ? 0xFF00FF : id.equals("pater_2") ? 0xA8C8F0 : 0x5C8038);
        for (int part = 0; part <= 4; part++) {
            if (!town.has(part)) continue; t = System.nanoTime();
            Blueprint bp = part == 0 ? Cities.build(id, size, seed) : Cities.buildSuburb(id, size, seed, part, town); long ms = (System.nanoTime() - t) / 1000000;
            int cx = Suburbs.centerX(part, size), cz = Suburbs.centerZ(part, size), high = 0, lost = 0;
            for (int x = -bp.radius; x <= bp.radius; x++) for (int z = -bp.radius; z <= bp.radius; z++) {
                int gx = x + cx, gz = z + cz; if (Math.abs(gx) > r || Math.abs(gz) > r) continue; int top = bp.top(x, z);
                if (!town.isLand(gx, gz) || town.owner(gx, gz) != part) { if (part == 0 && bp.isLand(x, z)) lost++; continue; }
                high = Math.max(high, top); tops[gx + r][gz + r] = top; out.setRGB(gx + r, gz + r, color(Blueprint.base(bp.name(bp.get(x, Math.max(top, 0), z)).replace("empty", "natural"))));
            }
            people[part] = bp.people.size(); System.out.printf(" %d: %d ms alto %d gente %d%s", part, ms, high, bp.people.size(), part == 0 ? " columnas perdidas " + lost : "");
        }
        for (int x = r * 2; x > 0; x--) for (int z = r * 2; z > 0; z--) { int d = Math.max(-6, Math.min(6, tops[x][z] - tops[x - 1][z - 1])); int p = out.getRGB(x, z); int k = 256 + d * 14; int R = Math.min(255, (p >> 16 & 255) * k >> 8), G = Math.min(255, (p >> 8 & 255) * k >> 8), B = Math.min(255, (p & 255) * k >> 8); out.setRGB(x, z, R << 16 | G << 8 | B); }
        ImageIO.write(out, "png", new File(a[4])); System.out.println();
    }
}
