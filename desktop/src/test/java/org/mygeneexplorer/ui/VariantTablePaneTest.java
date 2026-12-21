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

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mygeneexplorer.FxThread;
import org.mygeneexplorer.i18n.I18n;
import org.mygeneexplorer.model.ClinvarVariant;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VariantTablePaneTest {

    @BeforeAll
    static void javaFx() {
        FxThread.start();
    }

    @Test
    void filtersCopiesAndOpensVariants() {
        List<String> urls = new ArrayList<>();
        AtomicInteger copied = new AtomicInteger();
        FxThread.run(() -> {
            I18n i18n = new I18n(Locale.ENGLISH);
            VariantTablePane pane = new VariantTablePane(i18n, urls::add, copied::addAndGet);
            Stage stage = new Stage();
            stage.setScene(new Scene(pane, 1000, 500));
            stage.show();
            pane.setVariants("BRCA1", UiFixtures.variants(), 13542);
            pane.applyCss();
            pane.layout();

            TableView<ClinvarVariant> table = table(pane);
            assertEquals(3, pane.visibleVariants().size());

            TextField filter = UiFixtures.find(pane, TextField.class, field -> true);
            filter.setText("pathogenic");
            pane.layout();
            assertEquals(1, pane.visibleVariants().size());

            Button clear = UiFixtures.find(pane, Button.class, button -> true);
            assertFalse(clear.isDisabled());
            clear.fire();
            pane.layout();
            assertEquals(3, pane.visibleVariants().size());

            @SuppressWarnings("unchecked")
            ComboBox<Object> categories = UiFixtures.find(pane, ComboBox.class, box -> true);
            categories.getSelectionModel().select(1);
            pane.layout();
            assertTrue(pane.visibleVariants().size() <= 3);
            categories.setValue(null);
            pane.layout();
            assertEquals("All significances", categories.getConverter().toString(null));
            categories.getSelectionModel().select(0);
            try {
                categories.getConverter().fromString("x");
            } catch (UnsupportedOperationException expected) {
                // The category box is not editable.
            }

            pane.focusFilter();
            pane.copySelection();
            assertEquals(3, copied.get());
            assertTrue(Clipboard.getSystemClipboard().hasString());

            table.getSelectionModel().select(0);
            pane.copySelection();
            table.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.C, false, true,
                    false, false));
            table.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.A, false, false,
                    false, false));
            table.getColumns().get(2).setSortType(javafx.scene.control.TableColumn.SortType.ASCENDING);
            table.getSortOrder().setAll(table.getColumns().get(2));
            table.sort();

            Hyperlink link = UiFixtures.find(pane, Hyperlink.class,
                    node -> "55555".equals(node.getText()));
            link.fire();

            table.scrollTo(0);
            pane.applyCss();
            pane.layout();
            @SuppressWarnings("unchecked")
            TableRow<ClinvarVariant> row = findRow(pane, variant -> variant.variantId() != null);
            row.getContextMenu().getItems().getFirst().fire();
            row.getContextMenu().getItems().get(2).fire();
            row.getContextMenu().getItems().get(3).fire();
            row.fireEvent(click(2));
            row.fireEvent(click(1));
            row.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0,
                    MouseButton.SECONDARY, 2, false, false, false, false, false, false,
                    false, true, false, false, null));

            @SuppressWarnings("unchecked")
            TableRow<ClinvarVariant> bare = findRow(pane, variant -> variant.variantId() == null);
            bare.fireEvent(click(2));
            assertTrue(bare.getContextMenu().getItems().getFirst().isDisable());

            i18n.setLocale(Locale.FRENCH);
            pane.layout();
            pane.setVariants("BRCA1", List.of(), 0);
            pane.copySelection();
            stage.close();
        });

        assertTrue(copied.get() >= 3);
        assertTrue(urls.stream().anyMatch(url -> url.contains("55555")));
    }

    @SuppressWarnings("unchecked")
    private static TableView<ClinvarVariant> table(VariantTablePane pane) {
        return UiFixtures.find(pane, TableView.class, node -> true);
    }

    @SuppressWarnings("unchecked")
    private static TableRow<ClinvarVariant> findRow(
            VariantTablePane pane, java.util.function.Predicate<ClinvarVariant> match) {
        for (javafx.scene.Node node : pane.lookupAll(".table-row-cell")) {
            TableRow<ClinvarVariant> row = (TableRow<ClinvarVariant>) node;
            if (row.getItem() != null && match.test(row.getItem())) {
                return row;
            }
        }
        throw new AssertionError("No table row matching the test");
    }

    private static MouseEvent click(int count) {
        return new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, MouseButton.PRIMARY, count,
                false, false, false, false, true, false, false, true, false, false, null);
    }
}
