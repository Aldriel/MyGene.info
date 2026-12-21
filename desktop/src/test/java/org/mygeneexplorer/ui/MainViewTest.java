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

package org.mygeneexplorer.ui;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mygeneexplorer.FxThread;
import org.mygeneexplorer.controller.MainController;
import org.mygeneexplorer.export.ResultFiles;
import org.mygeneexplorer.i18n.I18n;
import org.mygeneexplorer.model.AppState;
import org.mygeneexplorer.prefs.UserPreferences;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainViewTest {

    private static final String TEST_ROOT = "org/mygeneexplorer-test-view";

    @TempDir
    Path tempDir;

    private Preferences node;
    private ExecutorService executor;
    private AppState state;
    private I18n i18n;
    private MainController controller;
    private UiFixtures.StubService service;
    private Stage stage;
    private MainView view;
    private final List<String> urls = new ArrayList<>();
    private final FakeDialogs dialogs = new FakeDialogs();

    @BeforeAll
    static void javaFx() {
        FxThread.start();
    }

    @BeforeEach
    void openWindow() {
        node = Preferences.userRoot().node(TEST_ROOT + "/" + UUID.randomUUID());
        UserPreferences preferences = new UserPreferences(node);
        executor = Executors.newSingleThreadExecutor();
        state = new AppState();
        i18n = new I18n(Locale.ENGLISH);
        service = new UiFixtures.StubService();
        controller = new MainController(state, i18n, preferences, service, executor);
        urls.clear();
        dialogs.reset();
        FxThread.run(() -> {
            stage = new Stage();
            view = new MainView(stage, urls::add, state, i18n, controller, dialogs);
            view.show(1100, 780, false);
        });
    }

    @AfterEach
    void closeWindow() throws BackingStoreException {
        FxThread.run(() -> {
            view.saveWindowState();
            stage.close();
        });
        controller.shutdown();
        node.removeNode();
    }

    @Test
    void searchesFromTheWelcomePageAndTheSearchBar() {
        FxThread.run(() -> {
            Hyperlink example = UiFixtures.find(stage.getScene().getRoot(), Hyperlink.class,
                    link -> "BRCA1".equals(link.getText()));
            example.fire();
        });
        UiFixtures.waitUntil(() -> state.getResult() != null);
        FxThread.run(() -> {
            TextField query = UiFixtures.find(stage.getScene().getRoot(), TextField.class,
                    field -> field.getPromptText() != null);
            query.setText("not a gene");
            Button search = UiFixtures.find(stage.getScene().getRoot(), Button.class,
                    button -> button.getStyleClass().contains("primary-button"));
            search.fire();
        });
        UiFixtures.waitUntil(state::isQueryInvalid);
        FxThread.run(() -> {
            TextField query = UiFixtures.find(stage.getScene().getRoot(), TextField.class,
                    field -> field.getPromptText() != null);
            query.setText("BRCA1");
            @SuppressWarnings("unchecked")
            ComboBox<Integer> max = UiFixtures.find(stage.getScene().getRoot(), ComboBox.class,
                    box -> box.getItems().contains(1000));
            max.setValue(250);
            max.setValue(null);
        });
        assertEquals(250, state.getMaxVariants());
        assertNotNull(state.getResult());
    }

    @Test
    void drivesMenusLanguageTextSizeAndFiles() throws Exception {
        Path json = tempDir.resolve("saved.json");
        ResultFiles.save(UiFixtures.result(), json, "1.0.0");
        Path csv = tempDir.resolve("out.csv");
        Path pdf = tempDir.resolve("out.pdf");
        Path jsonOut = tempDir.resolve("out.json");

        FxThread.run(() -> {
            fireItem("menu.file.open");
        });
        UiFixtures.waitUntil(() -> state.getResult() == null);

        dialogs.open = json;
        FxThread.run(() -> fireItem("menu.file.open"));
        UiFixtures.waitUntil(() -> state.getResult() != null);
        FxThread.run(() -> {
            TextField query = UiFixtures.find(stage.getScene().getRoot(), TextField.class,
                    field -> field.getPromptText() != null);
            query.setText("BRCA1");
            UiFixtures.find(stage.getScene().getRoot(), Button.class,
                    button -> button.getStyleClass().contains("primary-button")).fire();
        });
        UiFixtures.waitUntil(() -> !state.isLoading() && !state.getRecentSearches().isEmpty());

        dialogs.save = csv;
        FxThread.run(() -> fireItem("menu.file.exportCsv"));
        dialogs.save = jsonOut;
        FxThread.run(() -> fireItem("menu.file.exportJson"));
        dialogs.save = pdf;
        FxThread.run(() -> fireItem("menu.file.exportPdf"));
        assertTrue(csv.toFile().exists());
        assertTrue(jsonOut.toFile().exists());
        assertTrue(pdf.toFile().exists());

        dialogs.save = tempDir;
        closeErrorDialogs();
        FxThread.run(() -> fireItem("menu.file.exportCsv"));

        FxThread.run(() -> {
            fireItem("menu.edit.newSearch");
            fireItem("menu.edit.filter");
            fireItem("menu.edit.copy");
            fireItem("menu.help.shortcuts");
            fireItem("menu.help.about");
            fireNamed("MyGene.info");
            fireNamed("MyVariant.info");
            fireNamed("ClinVar (NCBI)");
            fireRadio(Locale.FRENCH);
            fireRadio(12);
            fireItem("menu.options.zoomIn");
            fireItem("menu.options.zoomOut");
            fireItem("menu.options.zoomReset");
            fireItem("menu.file.recent.clear");
            controller.increaseFontSize();
            view.saveWindowState();
        });

        assertFalse(urls.isEmpty());
        assertEquals(Locale.FRENCH, i18n.locale());
        assertTrue(state.getRecentSearches().isEmpty());
    }

    @Test
    void rebuildsTheRecentSearchesMenu() {
        FxThread.run(() -> state.setRecentSearches(List.of("TP53", "BRCA1")));
        FxThread.run(() -> {
            MenuItem recent = UiFixtures.findMenuItem(stage.getScene().getRoot(),
                    item -> "TP53".equals(item.getText()));
            recent.fire();
        });
        UiFixtures.waitUntil(() -> state.getResult() != null
                && "TP53".equals(state.getResult().query()) && !state.isLoading());
        FxThread.run(() -> state.setRecentSearches(List.of()));
        FxThread.run(() -> {
            MenuItem none = UiFixtures.findMenuItem(stage.getScene().getRoot(),
                    item -> item.isDisable() && item.getText() != null);
            assertTrue(none.isDisable());
        });
    }

    @Test
    void publicConstructorUsesTheNativeDialogs() {
        FxThread.run(() -> {
            Stage other = new Stage();
            MainView nativeView = new MainView(other, urls::add, new AppState(),
                    new I18n(Locale.ENGLISH), controller);
            nativeView.saveWindowState();
            nativeView.show(800, 600, true);
            nativeView.saveWindowState();
            other.close();
        });
    }

    private void fireItem(String key) {
        String label = i18n.messages().get(key);
        MenuItem item = UiFixtures.findMenuItem(stage.getScene().getRoot(),
                candidate -> label.equals(candidate.getText()));
        closeDialogsSoon();
        item.fire();
        closeDialogs();
    }

    private void closeDialogsSoon() {
        Platform.runLater(() -> Platform.runLater(this::closeDialogs));
    }

    private void fireNamed(String text) {
        MenuItem item = UiFixtures.findMenuItem(stage.getScene().getRoot(),
                candidate -> text.equals(candidate.getText()));
        item.fire();
    }

    private void fireRadio(Object userData) {
        RadioMenuItem item = UiFixtures.findRadio(stage.getScene().getRoot(),
                candidate -> userData.equals(candidate.getUserData()));
        item.fire();
    }

    private void closeErrorDialogs() {
        closeDialogsSoon();
    }

    private void closeDialogs() {
        for (Window window : List.copyOf(Window.getWindows())) {
            if (window != stage && window.isShowing()) {
                window.hide();
            }
        }
    }

    private static final class FakeDialogs implements FileDialogs {
        Path open;
        Path save;

        void reset() {
            open = null;
            save = null;
        }

        @Override
        public Optional<Path> openJson(javafx.stage.Window owner, String title, String filterLabel,
                                       Path initialDirectory) {
            return Optional.ofNullable(open);
        }

        @Override
        public Optional<Path> save(javafx.stage.Window owner, String title, String initialFileName,
                                   String filterLabel, String extension, Path initialDirectory) {
            return Optional.ofNullable(save);
        }
    }
}
