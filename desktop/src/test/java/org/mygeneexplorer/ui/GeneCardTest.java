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

import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mygeneexplorer.FxThread;
import org.mygeneexplorer.i18n.I18n;
import org.mygeneexplorer.model.GeneInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneCardTest {

    @BeforeAll
    static void javaFx() {
        FxThread.start();
    }

    @Test
    void showsTheGeneAndOpensExternalLinks() {
        List<String> urls = new ArrayList<>();
        FxThread.run(() -> {
            I18n i18n = new I18n(Locale.ENGLISH);
            GeneCard card = new GeneCard(i18n, urls::add);
            card.show(UiFixtures.gene());

            assertEquals("BRCA1", label(card, "gene-symbol").getText());
            assertEquals("BRCA1 DNA repair associated", label(card, "gene-name").getText());
            assertTrue(labels(card).stream().anyMatch(text -> text.contains("protein-coding")));
            assertTrue(labels(card).stream().anyMatch(text -> text.contains("RNF53")));

            Hyperlink more = UiFixtures.find(card, Hyperlink.class,
                    link -> link.getText() != null && link.getText().contains("summary"));
            more.fire();
            more.fire();

            UiFixtures.findAll(card, Hyperlink.class).stream()
                    .filter(link -> link.getText() != null && link.getText().contains("NCBI"))
                    .findFirst().orElseThrow().fire();
            UiFixtures.find(card, Hyperlink.class, link -> "GeneCards".equals(link.getText()))
                    .fire();
        });

        assertEquals(List.of(
                "https://www.ncbi.nlm.nih.gov/gene/672",
                "https://www.genecards.org/cgi-bin/carddisp.pl?gene=BRCA1"), urls);
    }

    @Test
    void replacesMissingValuesAndHidesAnEmptySummary() {
        FxThread.run(() -> {
            GeneCard card = new GeneCard(new I18n(Locale.FRENCH), url -> { });
            card.show(UiFixtures.sparseGene());

            assertEquals("ABC1", label(card, "gene-symbol").getText());
            assertEquals("—", label(card, "gene-name").getText());
            Label summary = label(card, "gene-summary");
            assertFalse(summary.isVisible());

            card.show(new GeneInfo("x", "ABC1", null, null, null, null, null, List.of()));
            assertFalse(label(card, "gene-summary").isVisible());
        });
    }

    private static Label label(GeneCard card, String style) {
        return UiFixtures.find(card, Label.class, node -> node.getStyleClass().contains(style));
    }

    private static List<String> labels(GeneCard card) {
        return UiFixtures.findAll(card, Label.class).stream().map(Label::getText).toList();
    }
}
