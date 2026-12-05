package com.bs.lotp.desktop.feed;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Downloads the "old versions" archive page for a plugin. Call off the FX thread.
 */
@Service
public class PluginHistoryService {

    public static final String DEFAULT_BASE_URL = "https://www.lotrointerface.com/downloads";

    private static final Pattern ROW =
            Pattern.compile("<tr[^>]*>(.*?)</tr>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern CELL =
            Pattern.compile("<td[^>]*>(.*?)</td>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern LINK =
            Pattern.compile("<a[^>]+href\\s*=\\s*\"([^\"]*download\\.php[^\"]*)\"[^>]*>(.*?)</a>",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern AID = Pattern.compile("[?&]aid=(\\d+)");
    private static final Pattern TAGS = Pattern.compile("<[^>]+>");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private final RestClient client;
    private final String baseUrl;

    @Autowired
    public PluginHistoryService(RestClient.Builder builder) {
        this(builder, DEFAULT_BASE_URL);
    }

    public PluginHistoryService(RestClient.Builder builder, String baseUrl) {
        this.client = builder.build();
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /**
     * A downloadable entry from the archive popup.
     */
    public record HistoryEntry(
            String version, String fileName, String sizeText, String dateText, String url) {

        public String displayText() {
            StringBuilder text = new StringBuilder(version);
            if (!fileName.isBlank()) {
                text.append("  ·  ").append(fileName);
            }
            if (!sizeText.isBlank()) {
                text.append("  ·  ").append(sizeText);
            }
            if (!dateText.isBlank()) {
                text.append("  ·  ").append(dateText);
            }
            return text.toString();
        }
    }

    /**
     * Package-visible for tests.
     */
    static List<HistoryEntry> parse(String html, String baseUrl, long uid) {
        List<HistoryEntry> entries = new ArrayList<>();
        Matcher rows = ROW.matcher(html);
        while (rows.find()) {
            String row = rows.group(1);
            Matcher link = LINK.matcher(row);
            if (!link.find()) {
                continue;
            }
            String href = decode(link.group(1));
            Matcher aid = AID.matcher(href);
            if (!aid.find()) {
                continue;
            }
            List<String> cells = new ArrayList<>();
            Matcher cell = CELL.matcher(row);
            while (cell.find()) {
                cells.add(text(cell.group(1)));
            }
            if (cells.size() < 5 || cells.get(1).isBlank()) {
                continue;
            }
            entries.add(new HistoryEntry(
                    cells.get(1), cells.get(0), cells.get(2), cells.get(4),
                    baseUrl + "/download.php?id=" + uid + "&aid=" + aid.group(1)));
        }
        return entries;
    }

    private static String text(String html) {
        return WHITESPACE.matcher(decode(TAGS.matcher(html).replaceAll(" "))).replaceAll(" ").trim();
    }

    private static String decode(String value) {
        return value
                .replace("&nbsp;", " ")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&amp;", "&");
    }

    public List<HistoryEntry> fetch(PluginInfo plugin) throws IOException {
        String url = baseUrl + "/fileinfo.php?id=" + plugin.uid() + "&a=archivepopup";
        byte[] body;
        try {
            body = client.get().uri(url).retrieve().body(byte[].class);
        } catch (RestClientException e) {
            throw new IOException("History download failed: " + e.getMessage(), e);
        }
        if (body == null || body.length == 0) {
            throw new IOException("History returned an empty body");
        }
        return parse(new String(body, StandardCharsets.ISO_8859_1), baseUrl, plugin.uid());
    }
}
