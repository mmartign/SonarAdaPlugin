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

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.spazioit.sonarada.adacontrol.AdaControlArgumentParser;

class AdaControlArgumentParserTest {

  private final AdaControlArgumentParser parser = new AdaControlArgumentParser();

  @Test
  void parsesQuotedArguments() {
    assertThat(parser.parse("-- -I\"src generated\" -gnat12"))
      .containsExactly("--", "-Isrc generated", "-gnat12");
  }

  @Test
  void returnsEmptyListForBlankArguments() {
    assertThat(parser.parse("  ")).isEmpty();
  }
}
