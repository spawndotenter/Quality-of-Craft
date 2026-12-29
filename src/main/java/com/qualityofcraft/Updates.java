package com.qualityofcraft;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.util.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Looks once, when the game starts, whether there's a newer version than this one. It only ever asks the mod's two
 * official places, and never downloads anything: the title screen gets a link to the page.
 */
final class Updates {
    static final URI PAGE = URI.create("https://spawndotenter.men/QoC");
    private static final URI RELEASE = // in case the page can't be read or doesn't name a version
            URI.create("https://api.github.com/repos/spawndotenter/Quality-of-Craft/releases/latest");
    private static final int MOST = 8 << 20; // bytes of it to read
    private static final Logger LOG = LoggerFactory.getLogger("Quality of Craft");

    private static final Pattern NOT_TEXT = Pattern.compile("(?is)<(script|style)\\b.*?</\\1>|<!--.*?-->|<link\\b[^>]*>");
    /** "v1.2.1", "Version: 1.2.1" or "quality-of-craft-1.2.1", and what marks it as a pre-release. */
    private static final Pattern VERSION = Pattern.compile("(?i)(pre-?release.{0,30}?)?"
            + "(?:(?<![a-z0-9])v|version|quality-of-craft-)(?:<[^>]*>|[:\\s]){0,6}v?(\\d{1,4})\\.(\\d{1,4})(?:\\.(\\d{1,4}))?(-pre)?");

    static volatile boolean available;
    static Consumer<URI> browser = page -> Util.getOperatingSystem().open(page);

    private Updates() {}

    static void check(String current) {
        Thread thread = new Thread(() -> {
            try (HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
                    .connectTimeout(Duration.ofSeconds(10)).build()) {
                String from = PAGE.getHost();
                int[] newest = newest(read(client, PAGE, current));
                if (newest == null) {
                    from = RELEASE.getHost();
                    newest = newest(read(client, RELEASE, current).replace("\"tag_name\"", "version").replace('"', ' '));
                }
                available = newest != null && isNewer(newest, current);
                LOG.info("Newest version on {}: {}, this is {}", from, Arrays.toString(newest), current);
            } catch (Exception e) {
                LOG.info("Couldn't check for a new version: {}", e.toString());
            }
        }, "Quality of Craft updates");
        thread.setDaemon(true); // never keeps the game from closing
        thread.start();
    }

    /** Empty if there's nothing to read. */
    private static String read(HttpClient client, URI from, String current) throws InterruptedException {
        try {
            HttpResponse<InputStream> response = client.send(HttpRequest.newBuilder(from).timeout(Duration.ofSeconds(15))
                    .header("User-Agent", "Quality-of-Craft/" + current).build(), HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream body = response.body()) {
                LOG.info("{} answered {}", response.uri(), response.statusCode());
                if (from.getHost().equals(response.uri().getHost())) { // not sent on to some other site
                    return new String(body.readNBytes(MOST), StandardCharsets.UTF_8);
                }
            }
        } catch (IOException e) {
            LOG.info("Couldn't read {}: {}", from.getHost(), e.toString());
        }
        return "";
    }

    /** The highest version of this mod named on a page, or null. */
    static int[] newest(String page) {
        int[] best = null;
        Matcher found = VERSION.matcher(NOT_TEXT.matcher(page).replaceAll(""));
        while (found.find()) {
            if (found.group(1) != null || found.group(5) != null) continue;
            int[] version = {Integer.parseInt(found.group(2)), Integer.parseInt(found.group(3)),
                    found.group(4) == null ? 0 : Integer.parseInt(found.group(4))};
            boolean minecraft = version[0] == 1 && version[1] == 21 || version[0] >= 26;
            if (!minecraft && (best == null || Arrays.compare(version, best) > 0)) best = version;
        }
        return best;
    }

    /** Against something like "1.2.1" or "1.3.0-pre.3", which comes before 1.3.0. */
    static boolean isNewer(int[] version, String current) {
        String[] parts = current.split("-", 2);
        int[] mine = Arrays.copyOf(Arrays.stream(parts[0].split("\\.")).mapToInt(Integer::parseInt).toArray(), 3);
        int order = Arrays.compare(version, mine);
        return order > 0 || order == 0 && parts.length > 1;
    }
}
