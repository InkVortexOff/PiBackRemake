package pi6.f1xal.ru.utils;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import pi6.f1xal.ru.PiBackRemake;
import java.io.File;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;

public class ExportManager {

     
                                            
                                                                           
                                                                                   
     
    public static void upload(CommandSender requester, File file) {
        PiBackRemake plugin = PiBackRemake.getInstance();

        if (!plugin.getConfig().getBoolean("export.allow-external-upload", false)) {
            Bukkit.getScheduler().runTask(plugin, () -> requester.sendMessage(
                    "§cВнешняя загрузка экспорта отключена (export.allow-external-upload: false в config.yml)."));
            return;
        }

        String uploadUrl = plugin.getConfig().getString("export.upload-url", "");
        String fallbackUrl = plugin.getConfig().getString("export.fallback-url", "");
        String uploadKey = plugin.getConfig().getString("export.upload-key", "");
        String siteUrl = plugin.getConfig().getString("export.site-url", "");

        if (uploadUrl.isEmpty() || uploadKey.isEmpty()) {
            Bukkit.getScheduler().runTask(plugin, () -> requester.sendMessage(
                    "§cЭкспорт: в config.yml не задан §fexport.upload-url§c или §fexport.upload-key§c."));
            return;
        }

        final String fUploadUrl = uploadUrl;
        final String fFallbackUrl = fallbackUrl;
        final String fUploadKey = uploadKey;
        final String fSiteUrl = siteUrl;

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            if (file == null || !file.exists()) {
                send(requester, "§cЭкспорт не найден на диске.");
                return;
            }
            send(requester, "§7Загружаю §f" + file.getName() + " §7(" + formatSize(file.length()) + ") → §b" + prettify(fUploadUrl) + " §7...");
            String result = postFile(file, fUploadUrl, fUploadKey);
            boolean viaFallback = false;
            if (result == null && !fFallbackUrl.isEmpty()) {
                result = postFile(file, fFallbackUrl, fUploadKey);
                viaFallback = true;
            }
            if (result == null) {
                send(requester, "§cОшибка загрузки экспорта: не удалось связаться с сервером (публичный и локальный адреса).");
                plugin.getLogger().severe("Не удалось загрузить экспорт ни через " + fUploadUrl + ", ни через " + fFallbackUrl);
                return;
            }
            if (viaFallback) {
                send(requester, "§eПубличный адрес недоступен, экспорт загружен через локальный адрес.");
            }
            send(requester, "§aЭкспорт успешно загружен на сайт!");
            send(requester, "§7Скачать: §b" + (fSiteUrl.isEmpty() ? prettify(fUploadUrl) : fSiteUrl));
            plugin.getLogger().info("Экспорт загружен: " + file.getAbsolutePath());
        });
    }

    private static String prettify(String url) {
        return url.replace("https://", "").replace("http://", "").split("/")[0];
    }

    private static String postFile(File file, String endpoint, String key) {
        try {
            byte[] body = Files.readAllBytes(file.toPath());
            String fileName = URLEncoder.encode(file.getName(), StandardCharsets.UTF_8);
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint + "?key=" + URLEncoder.encode(key, StandardCharsets.UTF_8)
                            + "&name=" + fileName))
                    .header("Content-Type", "application/octet-stream")
                    .header("User-Agent", "PiBackRemake")
                    .timeout(Duration.ofMinutes(2))
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                    .build();
            HttpResponse<String> resp = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) return resp.body().trim();
            PiBackRemake.getInstance().getLogger().warning("Загрузка на " + endpoint + " вернула HTTP " + resp.statusCode() + ": " + resp.body().trim());
            return null;
        } catch (Exception e) {
            PiBackRemake.getInstance().getLogger().warning("Сбой загрузки на " + endpoint + ": " + e.getMessage());
            return null;
        }
    }

    private static void send(CommandSender requester, String message) {
        PiBackRemake plugin = PiBackRemake.getInstance();
        Bukkit.getScheduler().runTask(plugin, () -> requester.sendMessage(message));
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " Б";
        if (bytes < 1024 * 1024) return String.format("%.1f КБ", bytes / 1024.0);
        return String.format("%.1f МБ", bytes / (1024.0 * 1024.0));
    }
}