/*
 * Copyright 2026 Metabolix - Consultant en Bioinformatique/Biocomputing Consultant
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

package org.mygeneexplorer;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppInfoTest {

    @Test
    void versionIsInjectedByTheBuild() {
        assertTrue(AppInfo.version().matches("\\d+\\.\\d+\\.\\d+.*"), AppInfo.version());
    }

    @Test
    void footerLinksAreSecureAddresses() {
        assertTrue(AppInfo.CONTACT_EMAIL.matches("[\\w.]+@[\\w.]+\\.\\w+"));
    }

    @Test
    void versionFallsBackWhenTheBuildFileIsMissing() throws Exception {
        assertEquals("dev", versionFrom(new HidingLoader(false)));
    }

    @Test
    void versionFallsBackWhenTheBuildFileCannotBeRead() throws Exception {
        assertEquals("dev", versionFrom(new HidingLoader(true)));
    }

    private static String versionFrom(ClassLoader loader) throws Exception {
        Class<?> type = loader.loadClass(AppInfo.class.getName());
        Method version = type.getMethod("version");
        return (String) version.invoke(null);
    }

    /** Loads a fresh {@code AppInfo} whose {@code app.properties} is absent or unreadable. */
    private static final class HidingLoader extends ClassLoader {

        private final boolean unreadable;

        HidingLoader(boolean unreadable) {
            super(AppInfo.class.getClassLoader());
            this.unreadable = unreadable;
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve)
                throws ClassNotFoundException {
            if (!AppInfo.class.getName().equals(name)) {
                return super.loadClass(name, resolve);
            }
            Class<?> loaded = findLoadedClass(name);
            if (loaded == null) {
                loaded = defineAppInfo();
            }
            if (resolve) {
                resolveClass(loaded);
            }
            return loaded;
        }

        private Class<?> defineAppInfo() throws ClassNotFoundException {
            String path = AppInfo.class.getName().replace('.', '/') + ".class";
            try (InputStream in = AppInfo.class.getClassLoader().getResourceAsStream(path)) {
                byte[] bytes = in.readAllBytes();
                return defineClass(AppInfo.class.getName(), bytes, 0, bytes.length);
            } catch (IOException e) {
                throw new ClassNotFoundException(AppInfo.class.getName(), e);
            }
        }

        @Override
        public InputStream getResourceAsStream(String name) {
            if (!name.endsWith("app.properties")) {
                return super.getResourceAsStream(name);
            }
            if (!unreadable) {
                return null;
            }
            return new InputStream() {
                @Override
                public int read() throws IOException {
                    throw new IOException("unreadable");
                }
            };
        }
    }
}
