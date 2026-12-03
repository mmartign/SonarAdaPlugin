/*
 * Copyright (C) 2026 Spazio IT
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.spazioit.sonarada.adacontrol;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.sonar.api.batch.fs.IndexedFile;
import org.sonar.api.batch.fs.InputFile;

@SuppressWarnings("deprecation")
final class AdaControlFileIndex {

  private final Map<String, InputFile> byAbsolutePath = new HashMap<>();
  private final Map<String, InputFile> byRelativePath = new HashMap<>();
  private final Map<String, InputFile> byFileName = new HashMap<>();
  private final Map<String, Boolean> ambiguousFileNames = new HashMap<>();
  private final Path baseDir;

  AdaControlFileIndex(Path baseDir, Iterable<InputFile> inputFiles) {
    this.baseDir = baseDir.normalize();
    for (InputFile inputFile : inputFiles) {
      IndexedFile indexedFile = inputFile;
      byAbsolutePath.put(normalizePath(Path.of(indexedFile.absolutePath())), inputFile);
      byRelativePath.put(normalizeTextPath(indexedFile.relativePath()), inputFile);
      String fileName = indexedFile.path().getFileName().toString();
      if (byFileName.containsKey(fileName)) {
        ambiguousFileNames.put(fileName, true);
      } else {
        byFileName.put(fileName, inputFile);
      }
    }
  }

  Optional<InputFile> find(String reportPath) {
    if (reportPath == null || reportPath.isBlank()) {
      return Optional.empty();
    }

    Path candidate = Path.of(reportPath);
    String absoluteKey = normalizePath(candidate.isAbsolute() ? candidate : baseDir.resolve(candidate));
    InputFile absoluteMatch = byAbsolutePath.get(absoluteKey);
    if (absoluteMatch != null) {
      return Optional.of(absoluteMatch);
    }

    InputFile relativeMatch = byRelativePath.get(normalizeTextPath(reportPath));
    if (relativeMatch != null) {
      return Optional.of(relativeMatch);
    }

    String fileName = candidate.getFileName() == null ? reportPath : candidate.getFileName().toString();
    if (!ambiguousFileNames.containsKey(fileName)) {
      return Optional.ofNullable(byFileName.get(fileName));
    }

    return Optional.empty();
  }

  private static String normalizePath(Path path) {
    return normalizeTextPath(path.normalize().toString());
  }

  private static String normalizeTextPath(String path) {
    return path.replace('\\', '/');
  }
}
