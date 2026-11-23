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
package org.cups4j.operations;

import ch.ethz.vppserver.ippclient.IppResult;
import org.cups4j.CupsAuthentication;
import org.cups4j.CupsPrinter;
import org.cups4j.operations.cups.CupsAddModifyPrinterOperation;
import org.cups4j.operations.cups.CupsDeletePrinterOperation;
import org.cups4j.operations.cups.CupsGetPrintersOperation;
import org.cups4j.operations.cups.CupsMoveJobOperation;
import org.cups4j.operations.ipp.IppCancelJobOperation;
import org.cups4j.operations.ipp.IppHoldJobOperation;
import org.cups4j.operations.ipp.IppReleaseJobOperation;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests that ensure the scheme and authority of a CUPS base URI are
 * preserved by the operations that build their own request URI.
 * <p>
 * These tests do not need a CUPS server: the {@code request} method is
 * overridden to capture the URI instead of sending an IPP request.
 * </p>
 */
class JobOperationSchemeTest {

  private static final URI HTTPS_CUPS_URI = URI.create("https://cups.example.com:631");
  private static final URI HTTPS_CUPS_URI_WITH_PORT = URI.create("https://cups.example.com:8443");
  private static final URI TARGET_PRINTER_URI = URI.create("ipps://target.example.com:631/printers/target");
  private static final int JOB_ID = 42;

  @Test
  void cancelJobPreservesHttpsScheme() throws IOException {
    Capture capture = new Capture();
    new CapturingCancelJobOperation(capture).cancelJob(HTTPS_CUPS_URI, "alice", JOB_ID, null, null);
    assertEquals(URI.create("https://cups.example.com:631/jobs/42"), capture.uri);
  }

  @Test
  void cancelJobPreservesCustomPort() throws IOException {
    Capture capture = new Capture();
    new CapturingCancelJobOperation(capture).cancelJob(HTTPS_CUPS_URI_WITH_PORT, "alice", JOB_ID,
        null, null);
    assertEquals(URI.create("https://cups.example.com:8443/jobs/42"), capture.uri);
  }

  @Test
  void holdJobPreservesHttpsScheme() throws IOException {
    Capture capture = new Capture();
    new CapturingHoldJobOperation(capture).holdJob(HTTPS_CUPS_URI, "alice", JOB_ID, null, null);
    assertEquals(URI.create("https://cups.example.com:631/jobs/42"), capture.uri);
  }

  @Test
  void holdJobPreservesCustomPort() throws IOException {
    Capture capture = new Capture();
    new CapturingHoldJobOperation(capture).holdJob(HTTPS_CUPS_URI_WITH_PORT, "alice", JOB_ID, null,
        null);
    assertEquals(URI.create("https://cups.example.com:8443/jobs/42"), capture.uri);
  }

  @Test
  void releaseJobPreservesHttpsScheme() throws IOException {
    Capture capture = new Capture();
    new CapturingReleaseJobOperation(capture).releaseJob(HTTPS_CUPS_URI, "alice", JOB_ID, null,
        null);
    assertEquals(URI.create("https://cups.example.com:631/jobs/42"), capture.uri);
  }

  @Test
  void moveJobPreservesHttpsScheme() throws IOException {
    Capture capture = new Capture();
    new CapturingMoveJobOperation(capture).moveJob(null, HTTPS_CUPS_URI, "alice", JOB_ID,
        TARGET_PRINTER_URI, null);
    assertEquals(URI.create("https://cups.example.com:631/jobs/42"), capture.uri);
  }

  @Test
  void moveJobPreservesCustomPort() throws IOException {
    Capture capture = new Capture();
    new CapturingMoveJobOperation(capture).moveJob(null, HTTPS_CUPS_URI_WITH_PORT, "alice", JOB_ID,
        TARGET_PRINTER_URI, null);
    assertEquals(URI.create("https://cups.example.com:8443/jobs/42"), capture.uri);
  }

  @Test
  void getPrintersPreservesHttpsScheme() throws IOException {
    Capture capture = new Capture();
    new CapturingGetPrintersOperation(capture).getPrinters(HTTPS_CUPS_URI, null);
    assertEquals(URI.create("https://cups.example.com:631/printers"), capture.uri);
  }

  @Test
  void deletePrinterUsesHttpsAdminURI() throws IOException {
    Capture capture = new Capture();
    new CapturingDeletePrinterOperation(capture).deletePrinter(HTTPS_CUPS_URI, "my-printer", null);
    assertEquals(URI.create("https://cups.example.com:631/admin/"), capture.uri);
  }

  @Test
  void addModifyPrinterUsesHttpsAdminURI() throws IOException {
    Capture capture = new Capture();
    new CapturingAddModifyPrinterOperation(capture).addModifyPrinter(HTTPS_CUPS_URI, "my-printer",
        URI.create("ipp://printer.example.com/ipp/print"), null, null, null);
    assertEquals(URI.create("https://cups.example.com:631/admin/"), capture.uri);
  }

  private static IppResult successfulResult() {
    IppResult result = new IppResult();
    result.setHttpStatusCode(200);
    result.setHttpStatusResponse("HTTP/1.1 200 OK");
    result.setIppStatusResponse("Status Code:0x0000 (successful-ok)");
    return result;
  }

  private static final class Capture {
    private URI uri;
  }

  private static final class CapturingCancelJobOperation extends IppCancelJobOperation {

    private final Capture capture;

    private CapturingCancelJobOperation(Capture capture) {
      super(631);
      this.capture = capture;
    }

    @Override
    public IppResult request(CupsPrinter printer, URI url, Map<String, String> map,
                             CupsAuthentication creds) {
      capture.uri = url;
      return successfulResult();
    }
  }

  private static final class CapturingHoldJobOperation extends IppHoldJobOperation {

    private final Capture capture;

    private CapturingHoldJobOperation(Capture capture) {
      super(631);
      this.capture = capture;
    }

    @Override
    public IppResult request(CupsPrinter printer, URI url, Map<String, String> map,
                             CupsAuthentication creds) {
      capture.uri = url;
      return successfulResult();
    }
  }

  private static final class CapturingReleaseJobOperation extends IppReleaseJobOperation {

    private final Capture capture;

    private CapturingReleaseJobOperation(Capture capture) {
      super(631);
      this.capture = capture;
    }

    @Override
    public IppResult request(CupsPrinter printer, URI url, Map<String, String> map,
                             CupsAuthentication creds) {
      capture.uri = url;
      return successfulResult();
    }
  }

  private static final class CapturingMoveJobOperation extends CupsMoveJobOperation {

    private final Capture capture;

    private CapturingMoveJobOperation(Capture capture) {
      super(631);
      this.capture = capture;
    }

    @Override
    public IppResult request(CupsPrinter printer, URI url, Map<String, String> map,
                             CupsAuthentication creds) {
      capture.uri = url;
      return successfulResult();
    }
  }

  private static final class CapturingGetPrintersOperation extends CupsGetPrintersOperation {

    private final Capture capture;

    private CapturingGetPrintersOperation(Capture capture) {
      this.capture = capture;
    }

    @Override
    public IppResult request(CupsPrinter printer, URI url, Map<String, String> map,
                             CupsAuthentication creds) {
      capture.uri = url;
      return successfulResult();
    }
  }

  private static final class CapturingDeletePrinterOperation extends CupsDeletePrinterOperation {

    private final Capture capture;

    private CapturingDeletePrinterOperation(Capture capture) {
      this.capture = capture;
    }

    @Override
    public IppResult request(CupsPrinter printer, URI url, Map<String, String> map,
                             CupsAuthentication creds) {
      capture.uri = url;
      return successfulResult();
    }
  }

  private static final class CapturingAddModifyPrinterOperation
      extends CupsAddModifyPrinterOperation {

    private final Capture capture;

    private CapturingAddModifyPrinterOperation(Capture capture) {
      this.capture = capture;
    }

    @Override
    public IppResult request(CupsPrinter printer, URI uri, Map<String, String> map,
                             InputStream document, CupsAuthentication creds) {
      capture.uri = uri;
      return successfulResult();
    }
  }

}
