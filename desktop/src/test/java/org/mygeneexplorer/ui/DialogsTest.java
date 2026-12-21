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
import javafx.scene.Scene;
import javafx.scene.control.Hyperlink;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mygeneexplorer.FxThread;
import org.mygeneexplorer.i18n.Messages;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;

class DialogsTest {

    @BeforeAll
    static void javaFx() {
        FxThread.start();
    }

    @Test
    void showsErrorAboutAndShortcuts() {
        List<String> urls = new ArrayList<>();
        FxThread.run(() -> {
            Stage stage = new Stage();
            StackPane root = new StackPane();
            stage.setScene(new Scene(root, 640, 400));
            stage.show();
            Dialogs dialogs = new Dialogs(stage, root, MainViewCss.stylesheet());
            Messages english = Messages.forLocale(Locale.ENGLISH);

            closeDialogsSoon(stage);
            dialogs.showError(english, "Disk full");
            closeDialogsSoon(stage, urls);
            dialogs.showAbout(english, urls::add);
            closeDialogsSoon(stage);
            dialogs.showShortcuts(Messages.forLocale(Locale.FRENCH));
            stage.close();
        });
        assertFalse(urls.isEmpty());
    }

    private static void closeDialogsSoon(Stage owner) {
        closeDialogsSoon(owner, null);
    }

    private static void closeDialogsSoon(Stage owner, List<String> urls) {
        Platform.runLater(() -> Platform.runLater(() -> {
            for (Window window : List.copyOf(Window.getWindows())) {
                if (window != owner && window.isShowing()) {
                    if (urls != null && window.getScene() != null) {
                        window.getScene().getRoot().lookupAll(".hyperlink").forEach(node -> {
                            if (node instanceof Hyperlink link) {
                                link.fire();
                            }
                        });
                    }
                    window.hide();
                }
            }
        }));
    }

    /** Stylesheet used by the main window. */
    private static final class MainViewCss {
        static String stylesheet() {
            return DialogsTest.class.getResource("app.css").toExternalForm();
        }
    }
}
