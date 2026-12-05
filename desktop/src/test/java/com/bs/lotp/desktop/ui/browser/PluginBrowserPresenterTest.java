package com.bs.lotp.desktop.ui.browser;

import com.bs.lotp.desktop.feed.PluginInfo;
import com.bs.lotp.desktop.local.InstalledStore;
import com.bs.lotp.desktop.local.LocalLibrary;
import com.bs.lotp.desktop.ui.Status;
import com.bs.lotp.desktop.ui.plugintable.PluginRow;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class PluginBrowserPresenterTest {

    private static final Instant FEED_UPDATED = Instant.ofEpochSecond(1796103040);
    private static final Instant INSTALLED_AT = Instant.parse("2026-12-01T00:00:00Z");

    private static PluginInfo muzzle(String version, Instant updated) {
        return new PluginInfo(
                1212, "Muzzle", "GitForked", version, updated, 51481,
                "LotRO StandAlone Plugins", "", "Muzzle-v1.4.0-41.zip", "", 203567, "");
    }

    private static LocalLibrary.LocalPlugin descriptor() {
        // Muzzle's .plugin descriptor declares 1.4.0 while the feed says v1.4.041.
        return new LocalLibrary.LocalPlugin("Muzzle", "Git-Forked", "1.4.0", "GitForked");
    }

    private static InstalledStore.InstalledEntry installed(String version, long feedUpdated) {
        return new InstalledStore.InstalledEntry(
                1212, "Muzzle", version, feedUpdated, INSTALLED_AT, List.of("GitForked"));
    }

    @Test
    void adoptsUsingFeedVersionInsteadOfDescriptorVersion() {
        PluginInfo plugin = muzzle("v1.4.041", FEED_UPDATED);

        InstalledStore.InstalledEntry adopted = PluginBrowserPresenter.adoptOrHeal(
                plugin, null, descriptor(), INSTALLED_AT);

        assertNotNull(adopted);
        assertEquals("v1.4.041", adopted.version());
        assertEquals(FEED_UPDATED.getEpochSecond(), adopted.feedUpdated());
        assertEquals(List.of("GitForked"), adopted.topLevelDirs());
    }

    @Test
    void healsDescriptorVersionStoredForCurrentFeedRelease() {
        // Broken state produced by the old reconcile: the descriptor version
        // (1.4.0) was copied over the recorded feed version (v1.4.041).
        PluginInfo plugin = muzzle("v1.4.041", FEED_UPDATED);
        InstalledStore.InstalledEntry broken = installed("1.4.0", FEED_UPDATED.getEpochSecond());

        InstalledStore.InstalledEntry healed = PluginBrowserPresenter.adoptOrHeal(
                plugin, broken, descriptor(), INSTALLED_AT);

        assertNotNull(healed);
        assertEquals("v1.4.041", healed.version());
        assertEquals(Status.INSTALLED, PluginRow.of(plugin, healed).status());
    }

    @Test
    void doesNotConfuseHistoryVersionWithDescriptorVersion() {
        // An older archive version installed through History must keep showing
        // an update even though the local descriptor differs from the feed.
        PluginInfo plugin = muzzle("v1.4.041", FEED_UPDATED);
        InstalledStore.InstalledEntry history =
                installed("v1.4.0-40", FEED_UPDATED.getEpochSecond());

        InstalledStore.InstalledEntry replacement = PluginBrowserPresenter.adoptOrHeal(
                plugin, history, descriptor(), INSTALLED_AT);

        assertNull(replacement);
        assertEquals(Status.UPDATE_AVAILABLE, PluginRow.of(plugin, history).status());
    }

    @Test
    void doesNotHideGenuineUpdate() {
        PluginInfo plugin = muzzle("v1.5.0", FEED_UPDATED.plusSeconds(3600));
        InstalledStore.InstalledEntry old = installed("v1.4.041", FEED_UPDATED.getEpochSecond());

        InstalledStore.InstalledEntry replacement = PluginBrowserPresenter.adoptOrHeal(
                plugin, old, descriptor(), INSTALLED_AT);

        assertNull(replacement);
        assertEquals(Status.UPDATE_AVAILABLE, PluginRow.of(plugin, old).status());
    }

    @Test
    void keepsUpToDateEntryUntouched() {
        PluginInfo plugin = muzzle("v1.4.041", FEED_UPDATED);
        InstalledStore.InstalledEntry current = installed("v1.4.041", FEED_UPDATED.getEpochSecond());

        assertNull(PluginBrowserPresenter.adoptOrHeal(plugin, current, descriptor(), INSTALLED_AT));
    }
}
