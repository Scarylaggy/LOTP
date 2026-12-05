package com.bs.lotp.desktop.feed;

import com.bs.lotp.desktop.feed.PluginHistoryService.HistoryEntry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PluginHistoryServiceTest {

    private static final String SAMPLE = """
            <table>
              <tr>
                <td class="thead">File Name</td>
                <td class="thead">Version</td>
              </tr>
              <tr>
                <td class="alt1"><div class="smallfont"><img src="zip.gif" />&nbsp;<a href="download.php?s=abc&amp;id=1139&amp;aid=6511">Deed Tracker</a></div></td>
                <td class="alt1"><div class="smallfont">3.3.0</div></td>
                <td class="alt1"><div class="smallfont">4.42 MB</div></td>
                <td class="alt1"><div class="smallfont">b414213562</div></td>
                <td class="alt1"><div class="smallfont">08-02-2026 06:09 PM</div></td>
              </tr>
              <tr>
                <td class="alt1"><a href="download.php?s=abc&amp;id=1139&amp;aid=6099">Deed Tracker</a></td>
                <td class="alt1">3.2.4</td>
                <td class="alt1">3.55 MB</td>
                <td class="alt1">b414213562</td>
                <td class="alt1">03-25-2026 12:15 PM</td>
              </tr>
              <tr><td>no download link here</td></tr>
            </table>
            """;

    @Test
    void parsesArchivedVersions() {
        List<HistoryEntry> entries = PluginHistoryService.parse(
                SAMPLE, PluginHistoryService.DEFAULT_BASE_URL, 1139);

        assertEquals(2, entries.size());

        HistoryEntry newest = entries.get(0);
        assertEquals("3.3.0", newest.version());
        assertEquals("Deed Tracker", newest.fileName());
        assertEquals("4.42 MB", newest.sizeText());
        assertEquals("08-02-2026 06:09 PM", newest.dateText());
        assertEquals("https://www.lotrointerface.com/downloads/download.php?id=1139&aid=6511",
                newest.url());
        assertEquals("3.3.0  ·  Deed Tracker  ·  4.42 MB  ·  08-02-2026 06:09 PM",
                newest.displayText());

        assertEquals("3.2.4", entries.get(1).version());
        assertEquals("https://www.lotrointerface.com/downloads/download.php?id=1139&aid=6099",
                entries.get(1).url());
    }

    @Test
    void emptyWhenNoArchiveRows() {
        assertTrue(PluginHistoryService.parse(
                "<table><tr><td>There are no older versions.</td></tr></table>",
                PluginHistoryService.DEFAULT_BASE_URL, 1).isEmpty());
    }
}
