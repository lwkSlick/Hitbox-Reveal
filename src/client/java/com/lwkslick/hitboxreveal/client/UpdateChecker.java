package com.lwkslick.hitboxreveal.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class UpdateChecker {

    private static final String MOD_ID        = "hitboxreveal";
    private static final String MODRINTH_SLUG = "hitbox-reveal";
    private static final String MC_VERSION    = "1.21.11";
    private static final String PAGE_URL      = "https://modrinth.com/mod/" + MODRINTH_SLUG;
    private static final String API_URL =
            "https://api.modrinth.com/v2/project/" + MODRINTH_SLUG + "/version"
            + "?loaders=" + URLEncoder.encode("[\"fabric\"]", StandardCharsets.UTF_8)
            + "&game_versions=" + URLEncoder.encode("[\"" + MC_VERSION + "\"]", StandardCharsets.UTF_8);

    public static void checkAsync() {
        if (!ModConfig.updateCheck) return;
        Thread thread = new Thread(() -> {
            try {
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) URI.create(API_URL).toURL().openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setRequestProperty("User-Agent", "lwkSlick/" + MOD_ID + " (update-check)");
                conn.setRequestProperty("Accept", "application/json");
                if (conn.getResponseCode() != 200) return;

                JsonArray versions;
                try (java.io.Reader reader = new java.io.InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)) {
                    versions = JsonParser.parseReader(reader).getAsJsonArray();
                }

                String current = FabricLoader.getInstance()
                        .getModContainer(MOD_ID)
                        .map(c -> c.getMetadata().getVersion().getFriendlyString())
                        .orElse("0.0.0");

                // Pick the highest version listed for this game version and loader.
                String latest = null;
                for (JsonElement el : versions) {
                    String v = el.getAsJsonObject().get("version_number").getAsString();
                    if (latest == null || compare(v, latest) > 0) latest = v;
                }
                // Tell the player once per new version.
                if (latest != null && compare(latest, current) > 0 && !latest.equals(ModConfig.lastNotifiedVersion)) {
                    scheduleMessage(current, latest);
                }
            } catch (Exception ignored) {}
        }, MOD_ID + "-update-check");
        thread.setDaemon(true);
        thread.start();
    }

    /** Compares dotted version numbers numerically; ignores anything after a '-' or '+'. */
    static int compare(String a, String b) {
        String[] pa = a.split("[-+]")[0].split("\\.");
        String[] pb = b.split("[-+]")[0].split("\\.");
        for (int i = 0; i < Math.max(pa.length, pb.length); i++) {
            int x = i < pa.length ? parse(pa[i]) : 0;
            int y = i < pb.length ? parse(pb[i]) : 0;
            if (x != y) return Integer.compare(x, y);
        }
        return 0;
    }

    private static int parse(String s) {
        try { return Integer.parseInt(s.replaceAll("\\D", "")); } catch (NumberFormatException e) { return 0; }
    }

    private static void scheduleMessage(String current, String latest) {
        Thread waiter = new Thread(() -> {
            try {
                MinecraftClient mc = MinecraftClient.getInstance();
                for (int i = 0; i < 600; i++) {
                    Thread.sleep(100);
                    if (mc.player != null && mc.world != null) {
                        Text link = Text.literal("modrinth.com/mod/" + MODRINTH_SLUG)
                                .styled(s -> s.withColor(Formatting.AQUA).withUnderline(true)
                                        .withClickEvent(new ClickEvent.OpenUrl(URI.create(PAGE_URL))));
                        Text msg = Text.literal("[HitboxReveal] ").formatted(Formatting.YELLOW)
                                .append(Text.literal("Update available: ").formatted(Formatting.WHITE))
                                .append(Text.literal("v" + current).formatted(Formatting.GRAY))
                                .append(Text.literal(" → ").formatted(Formatting.WHITE))
                                .append(Text.literal("v" + latest + " ").formatted(Formatting.GREEN))
                                .append(link);
                        mc.execute(() -> {
                            // Streamer mode: stay quiet and try again next launch.
                            if (mc.player == null || ModConfig.styleStreamer) return;
                            mc.player.sendMessage(msg, false);
                            ModConfig.lastNotifiedVersion = latest;
                            ModConfig.save();
                        });
                        return;
                    }
                }
            } catch (Exception ignored) {}
        }, MOD_ID + "-update-msg");
        waiter.setDaemon(true);
        waiter.start();
    }
}
