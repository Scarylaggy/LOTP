package com.bs.lotp.desktop.local;

import com.bs.lotp.desktop.feed.PluginInfo;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class PluginInstallerTest {

    private final PluginInstaller installer = new PluginInstaller(RestClient.builder());

    private static void addEntry(ZipOutputStream zip, String name, String content) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes());
        zip.closeEntry();
    }

    private static Path makeZip(Path dir, String... entries) throws Exception {
        Path zip = dir.resolve("plugin.zip");
        try (OutputStream out = Files.newOutputStream(zip);
             ZipOutputStream zipOut = new ZipOutputStream(out)) {
            for (String entry : entries) {
                if (entry.endsWith("/")) {
                    zipOut.putNextEntry(new ZipEntry(entry));
                    zipOut.closeEntry();
                } else {
                    addEntry(zipOut, entry, "data:" + entry);
                }
            }
        }
        return zip;
    }

    @Test
    void installsAndUninstalls(@TempDir Path temp) throws Exception {
        Path pluginsDir = temp.resolve("Plugins");
        Path zip = makeZip(temp, "Nolemir/", "Nolemir/BrokeLegs/", "Nolemir/BrokeLegs/Main.lua");

        List<String> top = installer.installZip(zip, pluginsDir);

        assertEquals(List.of("Nolemir"), top);
        assertTrue(Files.isRegularFile(pluginsDir.resolve("Nolemir/BrokeLegs/Main.lua")));

        InstalledStore.InstalledEntry entry = new InstalledStore.InstalledEntry(
                1, "Broke Legs", "1.0.2", 0, java.time.Instant.now(), top);
        installer.uninstall(pluginsDir, entry);
        assertFalse(Files.exists(pluginsDir.resolve("Nolemir")));
    }

    @Test
    void rejectsZipSlip(@TempDir Path temp) throws Exception {
        Path pluginsDir = temp.resolve("Plugins");
        Path zip = makeZip(temp, "../evil.txt", "ok/");
        assertThrows(java.io.IOException.class, () -> installer.installZip(zip, pluginsDir));
        assertFalse(Files.exists(temp.resolve("evil.txt")));
    }

    @Test
    void looseFilesTrackedByName(@TempDir Path temp) throws Exception {
        Path pluginsDir = temp.resolve("Plugins");
        Path zip = makeZip(temp, "readme.txt");
        List<String> top = installer.installZip(zip, pluginsDir);
        assertEquals(List.of("readme.txt"), top);
    }

    @Test
    void availabilityCheckRejectsHtmlButAcceptsZip() throws Exception {
        HttpServer server = serve();
        try {
            String base = "http://localhost:" + server.getAddress().getPort();
            assertFalse(installer.isDownloadAvailable(plugin(base + "/pending")));
            assertTrue(installer.isDownloadAvailable(plugin(base + "/zip")));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void downloadRejectsHtmlBeforeSizeCheck(@TempDir Path temp) throws Exception {
        HttpServer server = serve();
        try {
            String url = "http://localhost:" + server.getAddress().getPort() + "/pending";
            Path dest = temp.resolve("downloads");

            IOException error = assertThrows(IOException.class, () -> installer.download(plugin(url), dest));

            assertTrue(error.getMessage().contains("zip"), error.getMessage());
            assertFalse(Files.exists(dest.resolve("DeedTracker v3.3.1.zip")));
        } finally {
            server.stop(0);
        }
    }

    private static PluginInfo plugin(String url) {
        return new PluginInfo(
                1139, "Deed Tracker", "b414213562", "3.3.1", null, 0, "Other", "",
                "DeedTracker v3.3.1.zip", "", 4724643, url);
    }

    private static HttpServer serve() throws IOException {
        HttpServer server = HttpServer.create(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/pending", exchange -> respond(exchange, false));
        server.createContext("/zip", exchange -> respond(exchange, true));
        server.start();
        return server;
    }

    private static void respond(HttpExchange exchange, boolean zip) throws IOException {
        try {
            if (zip) {
                exchange.getResponseHeaders().set("Content-Type", "application/zip");
                byte[] body = "PK\u0003\u0004test".getBytes(StandardCharsets.ISO_8859_1);
                if ("HEAD".equals(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(200, -1);
                } else {
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                }
            } else {
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=ISO-8859-1");
                byte[] body = ("<!DOCTYPE html><html><body>"
                        + "This file is currently awaiting approval from a file admin."
                        + "</body></html>").getBytes(StandardCharsets.ISO_8859_1);
                if ("HEAD".equals(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(200, -1);
                } else {
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                }
            }
        } finally {
            exchange.close();
        }
    }
}
