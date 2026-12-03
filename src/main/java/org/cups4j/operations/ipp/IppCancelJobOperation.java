package org.cups4j.operations.ipp;

/*
 * Copyright (C) 2011 Harald Weyhing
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

import ch.ethz.vppserver.ippclient.IppResult;
import ch.ethz.vppserver.ippclient.IppTag;
import org.cups4j.CupsAuthentication;
import org.cups4j.CupsPrinter;
import org.cups4j.PrintRequestResult;
import org.cups4j.operations.IppOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.nio.ByteBuffer;
import java.util.Map;

public class IppCancelJobOperation extends IppOperation {
  private static final Logger LOG = LoggerFactory.getLogger(IppCancelJobOperation.class);
  
  public IppCancelJobOperation() {
    operationID = 0x0008;
    bufferSize = 8192;
  }

  public IppCancelJobOperation(int port) {
    this();
    this.ippPort = port;
  }

  /**
   * Creates the header bytes for this operation.
   *
   * @param uri
   *          printer-uri
   * @param map
   *          attributes
   *          i.e.job-name,ipp-attribute-fidelity,document-name,compression,
   *          document -format,document-natural-language,job-impressions
   *          ,job-media-sheets, job-template-attributes
   * @return IPP header
   * @throws UnsupportedEncodingException in case of encoding problems
   */
  public ByteBuffer getIppHeader(URI uri, Map<String, String> map) throws UnsupportedEncodingException {
    if (uri == null) {
      LOG.error("IppCancelJobOperation.getIppHeader(): uri is null");
      return null;
    }

    ByteBuffer ippBuf = ByteBuffer.allocateDirect(bufferSize);
    ippBuf = IppTag.getOperation(ippBuf, operationID);

    if (map == null) {
      ippBuf = IppTag.getEnd(ippBuf);
      ippBuf.flip();
      return ippBuf;
    }

    if (map.get("job-id") == null) {
      ippBuf = IppTag.getUri(ippBuf, "job-uri", stripPortNumber(uri));
    } else {
      ippBuf = IppTag.getUri(ippBuf, "printer-uri", stripPortNumber(uri));
      int jobId = Integer.parseInt(map.get("job-id"));
      ippBuf = IppTag.getInteger(ippBuf, "job-id", jobId);
    }
    ippBuf = IppTag.getNameWithoutLanguage(ippBuf, "requesting-user-name", map.get("requesting-user-name"));

    if (map.get("message") != null) {
      ippBuf = IppTag.getTextWithoutLanguage(ippBuf, "message", map.get("message"));
    }

    ippBuf = IppTag.getEnd(ippBuf);
    ippBuf.flip();
    return ippBuf;
  }

  /**
   * Cancels a print job on the IPP server running on the given host.
   *
   * @param hostname host name
   * @param userName user name
   * @param jobID    job ID
   * @param printer  printer
   * @param creds    credentials
   * @return true on success otherwise false
   * @throws IOException if request fails
   */
  public boolean cancelJob(String hostname, String userName, int jobID,
                           CupsPrinter printer, CupsAuthentication creds) throws IOException {
    return sendCancelJob(createURI(hostname, "/jobs/" + jobID), userName, printer, creds);
  }

  /**
   * Cancels a print job using the scheme and authority of the given CUPS base
   * URI.
   *
   * @param baseURI  CUPS base URI, e.g. {@code https://cups.example.com:631}
   * @param userName user name
   * @param jobID    job ID
   * @param printer  printer
   * @param creds    credentials
   * @return true on successful cancellation otherwise false
   * @throws IOException in case of I/O problems
   * @since 0.8.4
   */
  public boolean cancelJob(URI baseURI, String userName, int jobID,
                           CupsPrinter printer, CupsAuthentication creds) throws IOException {
    return sendCancelJob(createURI(baseURI, "/jobs/" + jobID), userName, printer, creds);
  }

  private boolean sendCancelJob(URI jobURI, String userName, CupsPrinter printer,
                                CupsAuthentication creds) throws IOException {
    IppResult result = requestJobOperation(printer, jobURI, userName, null, creds);
    return new PrintRequestResult(result).isSuccessfulResult();
  }

}
