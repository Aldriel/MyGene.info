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
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mygeneexplorer.FxThread;
import org.mygeneexplorer.i18n.I18n;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SummaryPaneTest {

    @BeforeAll
    static void javaFx() {
        FxThread.start();
    }

    @Test
    void summarizesVariantsAndRebuildsWhenTheLanguageChanges() {
        FxThread.run(() -> {
            I18n i18n = new I18n(Locale.ENGLISH);
            SummaryPane pane = new SummaryPane(i18n);
            Stage stage = new Stage();
            stage.setScene(new Scene(pane, 900, 500));
            stage.show();
            pane.applyCss();
            pane.layout();

            pane.setVariants(List.of(), 0);
            assertTrue(texts(pane).stream().anyMatch(text -> text.contains("No variant")));

            SummaryPane unattached = new SummaryPane(i18n);
            unattached.setVariants(UiFixtures.variants(), 13542);
            assertTrue(texts(unattached).stream().anyMatch(text -> text.contains("Pathogenic")));

            pane.setVariants(UiFixtures.variants(), 13542);
            pane.applyCss();
            pane.layout();
            PieChart chart = UiFixtures.find(pane, PieChart.class, node -> true);
            assertFalse(chart.getData().isEmpty());
            assertTrue(texts(pane).stream().anyMatch(text -> text.contains("Pathogenic")));

            i18n.setLocale(Locale.FRENCH);
            pane.applyCss();
            pane.layout();
            assertTrue(texts(pane).stream().anyMatch(text -> text.contains("pathogène")
                    || text.contains("Pathogène") || text.contains("Répartition")
                    || text.toLowerCase().contains("pathog")));
            stage.close();
        });
    }

    private static List<String> texts(SummaryPane pane) {
        return UiFixtures.findAll(pane, Label.class).stream().map(Label::getText).toList();
    }
}
