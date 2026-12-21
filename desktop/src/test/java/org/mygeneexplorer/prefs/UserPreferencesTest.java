/*
 * Copyright 2026 Maxime Ethier - Consultant en Bioinformatique/Biocomputing Consultant
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.mygeneexplorer.prefs;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserPreferencesTest {

    private static final String TEST_ROOT = "org/mygeneexplorer-test";

    private Preferences node;
    private UserPreferences preferences;

    @BeforeEach
    void createNode() {
        node = Preferences.userRoot().node(TEST_ROOT + "/" + UUID.randomUUID());
        preferences = new UserPreferences(node);
    }

    @AfterEach
    void removeNode() throws BackingStoreException {
        node.removeNode();
    }

    @AfterAll
    static void removeTestRoot() throws BackingStoreException {
        Preferences.userRoot().node(TEST_ROOT).removeNode();
    }

    @Test
    void providesDefaults() {
        assertEquals(UserPreferences.DEFAULT_FONT_SIZE, preferences.fontSize());
        assertEquals(UserPreferences.DEFAULT_MAX_VARIANTS, preferences.maxVariants());
        assertEquals(List.of(), preferences.recentSearches());
        assertEquals(UserPreferences.DEFAULT_WINDOW_WIDTH, preferences.windowWidth());
        assertEquals(UserPreferences.DEFAULT_WINDOW_HEIGHT, preferences.windowHeight());
        assertFalse(preferences.windowMaximized());
        assertEquals(Optional.empty(), preferences.lastDirectory());
    }

    @Test
    void storesAndClampsTheFontSize() {
        preferences.setFontSize(18);
        assertEquals(18, new UserPreferences(node).fontSize());

        preferences.setFontSize(99);
        assertEquals(UserPreferences.MAX_FONT_SIZE, preferences.fontSize());

        node.putInt("fontSize", 1);
        assertEquals(UserPreferences.MIN_FONT_SIZE, preferences.fontSize());
    }

    @Test
    void storesSupportedLanguagesOnly() {
        preferences.setLocale(Locale.CANADA_FRENCH);
        assertEquals(Locale.FRENCH, preferences.locale());

        preferences.setLocale(Locale.GERMAN);
        assertEquals(Locale.ENGLISH, preferences.locale());
    }

    @Test
    void storesAllowedNumbersOfVariants() {
        preferences.setMaxVariants(500);
        assertEquals(500, preferences.maxVariants());

        assertThrows(IllegalArgumentException.class, () -> preferences.setMaxVariants(42));
        node.putInt("maxVariants", 42);
        assertEquals(UserPreferences.DEFAULT_MAX_VARIANTS, preferences.maxVariants());
    }

    @Test
    void keepsRecentSearchesMostRecentFirstWithoutDuplicates() {
        preferences.addRecentSearch("BRCA1");
        preferences.addRecentSearch("TP53");
        preferences.addRecentSearch("BRCA1");

        assertEquals(List.of("BRCA1", "TP53"), preferences.recentSearches());
    }

    @Test
    void limitsAndClearsRecentSearches() {
        IntStream.range(0, 15).forEach(i -> preferences.addRecentSearch("GENE" + i));

        List<String> recent = preferences.recentSearches();
        assertEquals(UserPreferences.MAX_RECENT_SEARCHES, recent.size());
        assertEquals("GENE14", recent.getFirst());

        preferences.clearRecentSearches();
        assertEquals(List.of(), preferences.recentSearches());
    }

    @Test
    void storesTheWindowStateButKeepsTheSizeWhenMaximized() {
        preferences.setWindowState(900, 600, false);
        preferences.setWindowState(1920, 1080, true);

        assertEquals(900, preferences.windowWidth());
        assertEquals(600, preferences.windowHeight());
        assertTrue(preferences.windowMaximized());

        preferences.setWindowState(10, 10, false);
        assertEquals(400, preferences.windowWidth());
    }

    @Test
    void remembersExistingDirectoriesOnly(@TempDir Path dir) {
        preferences.setLastDirectory(dir);
        assertEquals(Optional.of(dir.toAbsolutePath()), preferences.lastDirectory());

        preferences.setLastDirectory(dir.resolve("deleted"));
        assertEquals(Optional.empty(), preferences.lastDirectory());
    }

    @Test
    void loadsTheCurrentUserSettings() {
        int size = UserPreferences.load().fontSize();
        assertTrue(size >= UserPreferences.MIN_FONT_SIZE && size <= UserPreferences.MAX_FONT_SIZE);
    }

    @Test
    void usesTheSystemLanguageWhenNoneIsSaved() {
        Locale system = Locale.getDefault();
        try {
            Locale.setDefault(Locale.CANADA_FRENCH);
            assertEquals(Locale.FRENCH, new UserPreferences(node).locale());
            Locale.setDefault(Locale.GERMAN);
            assertEquals(Locale.ENGLISH, new UserPreferences(node).locale());
        } finally {
            Locale.setDefault(system);
        }
    }

    @Test
    void flushDoesNotFail() {
        preferences.setFontSize(16);
        preferences.flush();

        assertEquals(16, preferences.fontSize());
    }

    @Test
    void flushIgnoresABackingStoreFailure() {
        UserPreferences failing = new UserPreferences(new FailingFlush());

        failing.flush();
    }

    /** Preferences whose {@code flush} cannot reach persistent storage. */
    private static final class FailingFlush extends Preferences {

        @Override
        public void flush() throws BackingStoreException {
            throw new BackingStoreException("disk");
        }

        @Override
        public void put(String key, String value) {
        }

        @Override
        public String get(String key, String def) {
            return def;
        }

        @Override
        public void remove(String key) {
        }

        @Override
        public void clear() {
        }

        @Override
        public void putInt(String key, int value) {
        }

        @Override
        public int getInt(String key, int def) {
            return def;
        }

        @Override
        public void putLong(String key, long value) {
        }

        @Override
        public long getLong(String key, long def) {
            return def;
        }

        @Override
        public void putBoolean(String key, boolean value) {
        }

        @Override
        public boolean getBoolean(String key, boolean def) {
            return def;
        }

        @Override
        public void putFloat(String key, float value) {
        }

        @Override
        public float getFloat(String key, float def) {
            return def;
        }

        @Override
        public void putDouble(String key, double value) {
        }

        @Override
        public double getDouble(String key, double def) {
            return def;
        }

        @Override
        public void putByteArray(String key, byte[] value) {
        }

        @Override
        public byte[] getByteArray(String key, byte[] def) {
            return def;
        }

        @Override
        public String[] keys() {
            return new String[0];
        }

        @Override
        public String[] childrenNames() {
            return new String[0];
        }

        @Override
        public Preferences parent() {
            return null;
        }

        @Override
        public Preferences node(String pathName) {
            return this;
        }

        @Override
        public boolean nodeExists(String pathName) {
            return true;
        }

        @Override
        public void removeNode() {
        }

        @Override
        public String name() {
            return "failing";
        }

        @Override
        public String absolutePath() {
            return "/failing";
        }

        @Override
        public boolean isUserNode() {
            return true;
        }

        @Override
        public String toString() {
            return "FailingFlush";
        }

        @Override
        public void sync() {
        }

        @Override
        public void addPreferenceChangeListener(
                java.util.prefs.PreferenceChangeListener pcl) {
        }

        @Override
        public void removePreferenceChangeListener(
                java.util.prefs.PreferenceChangeListener pcl) {
        }

        @Override
        public void addNodeChangeListener(java.util.prefs.NodeChangeListener ncl) {
        }

        @Override
        public void removeNodeChangeListener(java.util.prefs.NodeChangeListener ncl) {
        }

        @Override
        public void exportNode(java.io.OutputStream os) {
        }

        @Override
        public void exportSubtree(java.io.OutputStream os) {
        }
    }
}
