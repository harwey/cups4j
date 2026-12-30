/*
 * Copyright (c) 2026 by Marc Weise & Oli B.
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
package org.cups4j.operations.cups;

import org.cups4j.CupsPrinter;
import org.cups4j.operations.AbstractIppOperationTest;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Tests for {@link CupsGetPrintersOperation}
 *
 * @author mweise
 */
public class CupsGetPrintersOperationTest extends AbstractIppOperationTest {
	
	@Test
	public void getPrinters() throws Exception {
		List<CupsPrinter> printers = this.client.getPrinters();
		assertFalse(printers.isEmpty());
		for (CupsPrinter printer : printers) {
			assertNotNull(printer.getName());
			assertFalse(printer.getName().isEmpty());
			assertNotNull(printer.getState());
			assertEquals(printer.getState().getStateName(), printer.getPrinterState());
		}
	}
	
	@Test
	public void getPrinterByName() throws Exception {
		CupsPrinter printer = this.client.getPrinter(this.printerName);
		assertNotNull(printer);
		assertEquals(this.printerName, printer.getName());
	}
	
	@Test
	public void getPrinterByURI() throws Exception {
		URI printerURL = this.getPrinterURL();
		CupsPrinter printer = this.client.getPrinter(printerURL);
		assertNotNull(printer);
		assertEquals(printerURL.toString(), printer.getPrinterURI().toString());
	}

}
