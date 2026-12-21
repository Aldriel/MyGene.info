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

package org.mygeneexplorer.controller;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mygeneexplorer.FxThread;
import org.mygeneexplorer.i18n.I18n;
import org.mygeneexplorer.model.AppState;
import org.mygeneexplorer.prefs.UserPreferences;
import org.mygeneexplorer.service.ApiException;
import org.mygeneexplorer.ui.UiFixtures;
import org.mygeneexplorer.ui.UiFixtures.StubService;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Search flow of the controller, including the JavaFX task callbacks. */
class MainControllerSearchTest {

    private static final String TEST_ROOT = "org/mygeneexplorer-test-search";

    private Preferences node;
    private ExecutorService executor;
    private AppState state;
    private I18n i18n;
    private StubService service;
    private MainController controller;

    @BeforeAll
    static void javaFx() {
        FxThread.start();
    }

    @BeforeEach
    void createController() {
        node = Preferences.userRoot().node(TEST_ROOT + "/" + UUID.randomUUID());
        executor = Executors.newSingleThreadExecutor();
        state = new AppState();
        i18n = new I18n(Locale.ENGLISH);
        service = new StubService();
        controller = new MainController(state, i18n, new UserPreferences(node), service, executor);
    }

    @AfterEach
    void stop() throws BackingStoreException {
        controller.shutdown();
        node.removeNode();
    }

    @AfterAll
    static void removeTestRoot() throws BackingStoreException {
        Preferences.userRoot().node(TEST_ROOT).removeNode();
    }

    @Test
    void publishesTheGeneAndItsVariants() {
        controller.search("brca1");
        UiFixtures.waitUntil(() -> !state.isLoading() && state.getResult() != null);

        assertEquals("BRCA1", state.getResult().gene().symbol());
        assertEquals(3, state.getResult().clinvar().variants().size());
        assertEquals(java.util.List.of("BRCA1"), state.getRecentSearches());
        assertTrue(status().contains("BRCA1"), status());
        assertFalse(state.getStatus().error());
    }

    @Test
    void reportsAnUnknownGene() {
        service.gene = Optional.empty();

        controller.search("NOPE1");
        UiFixtures.waitUntil(() -> !state.isLoading() && state.getStatus().error());

        assertTrue(state.isQueryInvalid());
        assertNull(state.getResult());
        assertEquals("No human gene found for symbol \"NOPE1\".", status());
    }

    @Test
    void reportsAFailedGeneLookup() {
        service.geneError = new ApiException(ApiException.Reason.UNREACHABLE, "mygene.info", 0,
                null);

        controller.search("BRCA1");
        UiFixtures.waitUntil(() -> !state.isLoading() && state.getStatus().error());

        assertTrue(status().contains("mygene.info"), status());
        assertNull(state.getResult());
    }

    @Test
    void reportsAFailedVariantLookup() {
        service.clinvarError = new ApiException(ApiException.Reason.TIMEOUT, "myvariant.info", 0,
                null);

        controller.search("BRCA1");
        UiFixtures.waitUntil(() -> !state.isLoading() && state.getStatus().error());

        assertTrue(status().contains("myvariant.info"), status());
    }

    @Test
    void cancelsARunningSearch() {
        service.block = new CountDownLatch(1);

        controller.search("BRCA1");
        UiFixtures.waitUntil(state::isLoading);
        controller.cancelSearch();
        service.block.countDown();

        assertFalse(state.isLoading());
        UiFixtures.waitUntil(() -> true);
        assertNull(state.getResult());
    }

    @Test
    void startingANewSearchCancelsThePreviousOne() {
        service.block = new CountDownLatch(1);
        controller.search("BRCA1");
        UiFixtures.waitUntil(state::isLoading);

        service.block = null;
        controller.search("BRCA1");
        UiFixtures.waitUntil(() -> !state.isLoading() && state.getResult() != null);

        assertNotNull(state.getResult());
    }

    private String status() {
        return state.getStatus().render(i18n.messages());
    }
}
