/*
 * Copyright (c) 2026 by Oli B.
 *
 * This program is free software; you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation; either version 3
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *
 * See the GNU Lesser General Public License for more details. You should have received a copy of
 * the GNU Lesser General Public License along with this program; if not, see
 * <http://www.gnu.org/licenses/>.
 */
package org.cups4j;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Unit tests for {@link PrinterStateEnum}.
 */
class PrinterStateEnumTest {

    @Test
    void fromIntegerReturnsNullForUnknownOrNullValue() {
        assertNull(PrinterStateEnum.fromInteger(null));
        assertNull(PrinterStateEnum.fromInteger(99));
    }

    @Test
    void processingUsesIppCompliantValue() {
        assertEquals(4, PrinterStateEnum.PROCESSING.getValue());
        assertEquals("processing", PrinterStateEnum.PROCESSING.getStateName());
    }

    @Test
    void fromStateNameReturnsMatchingState() {
        assertSame(PrinterStateEnum.IDLE, PrinterStateEnum.fromStateName("idle"));
        assertSame(PrinterStateEnum.PROCESSING, PrinterStateEnum.fromStateName("processing"));
        assertSame(PrinterStateEnum.PROCESSING, PrinterStateEnum.fromStateName("PROCESSING"));
        assertSame(PrinterStateEnum.STOPPED, PrinterStateEnum.fromStateName("stopped"));
    }

}
