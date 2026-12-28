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
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/** Analyzes an Ada file with the plugin JAR and the libraries it bundles. */
public final class SelfTest {
  public static void main(String[] args) throws Exception {
    Path plugin = Path.of(args[0]);
    Path libraries = Files.createTempDirectory("sonar-ada-self-test");
    try {
      List<URL> classPath = new ArrayList<>();
      classPath.add(plugin.toUri().toURL());
      try (JarFile jar = new JarFile(plugin.toFile())) {
        for (JarEntry entry : (Iterable<JarEntry>) jar.stream()::iterator) {
          String name = entry.getName();
          if (name.startsWith("META-INF/lib/") && name.endsWith(".jar")) {
            Path copy = libraries.resolve(name.substring(name.lastIndexOf('/') + 1));
            try (InputStream in = jar.getInputStream(entry)) {
              Files.copy(in, copy);
            }
            classPath.add(copy.toUri().toURL());
          }
        }
      }
      try (URLClassLoader loader = new URLClassLoader(classPath.toArray(new URL[0]))) {
        String analysis = "com.spazioit.sonarada.analysis.";
        Class<?> config = loader.loadClass(analysis + "AdaAnalysisConfig");
        Class<?> analyzer = loader.loadClass(analysis + "LibadalangAnalyzer");
        Object result = analyzer.getMethod("analyze", String.class, config).invoke(
          analyzer.getMethod("load").invoke(null),
          Files.readString(Path.of(args[1])),
          config.getMethod("allRules").invoke(null));
        // ADA005: the file has a goto statement.
        if (!result.toString().contains("GOTO") && !result.toString().contains("ADA005")) {
          System.err.println("The goto statement was not reported: " + result);
          System.exit(1);
        }
      }
    } finally {
      try (var files = Files.walk(libraries)) {
        files.sorted(Comparator.reverseOrder()).forEach(file -> file.toFile().delete());
      }
    }
  }
}
