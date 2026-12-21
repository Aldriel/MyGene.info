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

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import org.mygeneexplorer.FxThread;
import org.mygeneexplorer.model.ClinvarResult;
import org.mygeneexplorer.model.ClinvarVariant;
import org.mygeneexplorer.model.GeneInfo;
import org.mygeneexplorer.model.SearchResult;
import org.mygeneexplorer.service.MyGeneService;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/** Sample data and scene-graph helpers for the JavaFX view tests. */
public final class UiFixtures {

    private UiFixtures() {
    }

    static GeneInfo gene() {
        return new GeneInfo("672", "BRCA1", "BRCA1 DNA repair associated", 672L,
                "This gene encodes a nuclear phosphoprotein.", "protein-coding", "17q21.31",
                List.of("RNF53", "BRCC1"));
    }

    static GeneInfo sparseGene() {
        return new GeneInfo("x", "ABC1", "  ", null, " ", null, null, List.of());
    }

    static List<ClinvarVariant> variants() {
        return List.of(
                new ClinvarVariant("chr17:g.43045712G>A", 55555L,
                        List.of("Pathogenic"), List.of("germline")),
                new ClinvarVariant("chr17:g.1del", null, List.of(), List.of()),
                new ClinvarVariant("chr17:g.43047643T>C", 55556L,
                        List.of("Benign"), List.of("germline")));
    }

    static SearchResult result() {
        return new SearchResult("brca1", gene(), new ClinvarResult(13542, variants()),
                Instant.parse("2026-10-06T12:00:00Z"));
    }

    public static void waitUntil(BooleanSupplier done) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        while (!done.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Condition not reached in time");
            }
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
            FxThread.run(() -> { });
        }
    }

    static MenuItem findMenuItem(Node root, Predicate<MenuItem> match) {
        List<MenuItem> found = new ArrayList<>();
        collectMenuItems(root, match, found);
        if (found.isEmpty()) {
            throw new AssertionError("No menu item matching the test");
        }
        return found.getFirst();
    }

    static RadioMenuItem findRadio(Node root, Predicate<RadioMenuItem> match) {
        MenuItem item = findMenuItem(root, candidate -> candidate instanceof RadioMenuItem radio
                && match.test(radio));
        return (RadioMenuItem) item;
    }

    static <T extends Node> T find(Node root, Class<T> type, Predicate<T> match) {
        List<T> found = new ArrayList<>();
        collect(root, type, match, found);
        if (found.isEmpty()) {
            throw new AssertionError("No " + type.getSimpleName() + " matching the test");
        }
        return found.getFirst();
    }

    static <T extends Node> List<T> findAll(Node root, Class<T> type) {
        List<T> found = new ArrayList<>();
        collect(root, type, node -> true, found);
        return found;
    }

    private static <T extends Node> void collect(Node node, Class<T> type, Predicate<T> match,
                                                 List<T> found) {
        if (type.isInstance(node) && match.test(type.cast(node))) {
            found.add(type.cast(node));
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                collect(child, type, match, found);
            }
        }
    }

    private static void collectMenuItems(Node node, Predicate<MenuItem> match, List<MenuItem> found) {
        if (node instanceof MenuBar bar) {
            for (Menu menu : bar.getMenus()) {
                collectMenuItems(menu, match, found);
            }
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                collectMenuItems(child, match, found);
            }
        }
    }

    private static void collectMenuItems(MenuItem item, Predicate<MenuItem> match,
                                         List<MenuItem> found) {
        if (match.test(item)) {
            found.add(item);
        }
        if (item instanceof Menu menu) {
            for (MenuItem child : menu.getItems()) {
                collectMenuItems(child, match, found);
            }
        }
    }

    /** Service that answers searches without the network. */
    public static final class StubService extends MyGeneService {
        public volatile Optional<GeneInfo> gene = Optional.of(gene());
        public volatile ClinvarResult clinvar = new ClinvarResult(13542, variants());
        public volatile IOException geneError;
        public volatile IOException clinvarError;
        public volatile CountDownLatch block;

        @Override
        public Optional<GeneInfo> findGene(String symbol) throws IOException, InterruptedException {
            awaitBlock();
            if (geneError != null) {
                throw geneError;
            }
            return gene;
        }

        @Override
        public ClinvarResult findClinvarVariants(String symbol, int size)
                throws IOException, InterruptedException {
            awaitBlock();
            if (clinvarError != null) {
                throw clinvarError;
            }
            return clinvar;
        }

        private void awaitBlock() throws InterruptedException {
            CountDownLatch latch = block;
            if (latch != null) {
                latch.await();
            }
        }
    }
}
