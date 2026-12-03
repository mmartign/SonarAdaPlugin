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

import java.util.ArrayList;
import java.util.List;

public final class AdaControlArgumentParser {

  public List<String> parse(String arguments) {
    if (arguments == null || arguments.isBlank()) {
      return List.of();
    }

    List<String> result = new ArrayList<>();
    StringBuilder current = new StringBuilder();
    Character quote = null;
    boolean escaped = false;

    for (int index = 0; index < arguments.length(); index++) {
      char ch = arguments.charAt(index);
      if (escaped) {
        current.append(ch);
        escaped = false;
      } else if (ch == '\\') {
        escaped = true;
      } else if (quote != null) {
        if (ch == quote) {
          quote = null;
        } else {
          current.append(ch);
        }
      } else if (ch == '\'' || ch == '"') {
        quote = ch;
      } else if (Character.isWhitespace(ch)) {
        addCurrent(result, current);
      } else {
        current.append(ch);
      }
    }

    if (escaped) {
      current.append('\\');
    }
    addCurrent(result, current);
    return List.copyOf(result);
  }

  private static void addCurrent(List<String> result, StringBuilder current) {
    if (current.length() > 0) {
      result.add(current.toString());
      current.setLength(0);
    }
  }
}
