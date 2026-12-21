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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mygeneexplorer.AppInfo;
import org.mygeneexplorer.FxThread;
import org.mygeneexplorer.i18n.I18n;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppFooterTest {

    @BeforeAll
    static void javaFx() {
        FxThread.start();
    }

    @Test
    void opensTheLicenceWebsiteAndEmail() {
        List<String> urls = new ArrayList<>();
        FxThread.run(() -> {
            I18n i18n = new I18n(Locale.ENGLISH);
            AppFooter footer = new AppFooter(i18n, urls::add);
            List<Hyperlink> links = UiFixtures.findAll(footer, Hyperlink.class);
            assertEquals(3, links.size());
            links.forEach(Hyperlink::fire);
            i18n.setLocale(Locale.FRENCH);
            links.get(1).fire();
        });

        assertEquals(AppInfo.LICENSE_URL, urls.get(0));
        assertTrue(urls.get(1).startsWith("https://"));
        assertEquals("mailto:" + AppInfo.CONTACT_EMAIL, urls.get(2));
        assertEquals(4, urls.size());
    }
}
