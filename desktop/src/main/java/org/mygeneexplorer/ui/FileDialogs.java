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

import javafx.stage.Window;

import java.nio.file.Path;
import java.util.Optional;

/** Opens and saves files chosen by the user. */
interface FileDialogs {

    /**
     * Asks for a JSON results file to open.
     *
     * @param owner            window owning the dialog
     * @param title            dialog title
     * @param filterLabel      label of the JSON file filter
     * @param initialDirectory directory to open, or {@code null}
     * @return the chosen file, empty if the user cancelled
     */
    Optional<Path> openJson(Window owner, String title, String filterLabel, Path initialDirectory);

    /**
     * Asks for a destination file.
     *
     * @param owner            window owning the dialog
     * @param title            dialog title
     * @param initialFileName  suggested file name
     * @param filterLabel      label of the file type filter
     * @param extension        file extension, with the dot, e.g. {@code "*.csv"}
     * @param initialDirectory directory to open, or {@code null}
     * @return the chosen file, empty if the user cancelled
     */
    Optional<Path> save(Window owner, String title, String initialFileName, String filterLabel,
                        String extension, Path initialDirectory);
}
