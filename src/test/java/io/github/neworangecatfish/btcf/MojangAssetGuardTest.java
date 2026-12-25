package io.github.neworangecatfish.btcf;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * No Mojang texture or sound may be stored in the repo. tools/mojang_asset_hashes.txt holds only hashes of the Minecraft 1.20.1 files;
 * a texture matches when its decoded pixels are the same (transparent pixels count as empty), a sound when the file bytes are the same.
 * BTW CE's jar carries such copies, so a generator run can bring them back: run `python3 -I tools/vanilla_refs.py apply`.
 */
class MojangAssetGuardTest {
    private static final Path RES = Path.of("src/main/resources");

    static String pixelHash(BufferedImage img) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        md.update(ByteBuffer.allocate(8).putInt(img.getWidth()).putInt(img.getHeight()).array());
        byte[] px = new byte[img.getWidth() * 4];
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                int a = argb >>> 24;
                int o = x * 4;
                px[o] = a == 0 ? 0 : (byte) (argb >> 16);
                px[o + 1] = a == 0 ? 0 : (byte) (argb >> 8);
                px[o + 2] = a == 0 ? 0 : (byte) argb;
                px[o + 3] = (byte) a;
            }
            md.update(px);
        }
        return hex(md.digest());
    }

    static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02x", x));
        return s.toString();
    }

    @Test
    void noMojangTextureOrSoundIsStored() throws Exception {
        Set<String> pngs = new HashSet<>();
        Set<String> sounds = new HashSet<>();
        for (String line : Files.readAllLines(Path.of("tools/mojang_asset_hashes.txt"))) {
            if (line.startsWith("p ")) pngs.add(line.substring(2).trim());
            else if (line.startsWith("s ")) sounds.add(line.substring(2).trim());
        }
        assertTrue(pngs.size() > 1500 && sounds.size() > 3000, "hash list loaded: " + pngs.size() + " textures, " + sounds.size() + " sounds");

        List<String> bad = new ArrayList<>();
        int checkedPng = 0;
        int checkedOgg = 0;
        try (Stream<Path> files = Files.walk(RES)) {
            for (Path p : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
                String name = p.toString();
                if (name.endsWith(".png")) {
                    BufferedImage img = ImageIO.read(p.toFile());
                    if (img == null) continue;
                    checkedPng++;
                    if (pngs.contains(pixelHash(img))) bad.add(name);
                } else if (name.endsWith(".ogg")) {
                    checkedOgg++;
                    if (sounds.contains(hex(MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(p))))) bad.add(name);
                }
            }
        }
        assertTrue(checkedPng > 500 && checkedOgg > 30, "ran over " + checkedPng + " textures and " + checkedOgg + " sounds");
        assertEquals(List.of(), bad, "Mojang files in the repo: run python3 -I tools/vanilla_refs.py apply, then reference the vanilla file by name");
    }

    @Test
    void theHashFunctionMatchesThePythonOne() throws Exception {
        BufferedImage img = new BufferedImage(2, 1, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, 0x80102030);
        img.setRGB(1, 0, 0x00ffffff);
        // sha1(width 2, height 1, 10 20 30 80, 00 00 00 00), same bytes as tools/vanilla_refs.py's canonical form
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        md.update(new byte[] {0, 0, 0, 2, 0, 0, 0, 1, 0x10, 0x20, 0x30, (byte) 0x80, 0, 0, 0, 0});
        assertEquals(hex(md.digest()), pixelHash(img));
    }
}
