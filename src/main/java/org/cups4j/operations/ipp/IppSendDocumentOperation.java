/*
 * Copyright (c) 2018 by Oliver Boehm
 *
 * This file is part of Cups4J. Cups4J is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * Cups4J is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser
 * General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License along with Cups4J. If
 * not, see <http://www.gnu.org/licenses/>.
 *
 * (c)reated 23.03.2018 by oboehm (ob@oasd.de)
 */
package org.cups4j.operations.ipp;

import ch.ethz.vppserver.ippclient.IppResponse;
import ch.ethz.vppserver.ippclient.IppResult;
import ch.ethz.vppserver.ippclient.IppTag;
import org.apache.commons.io.IOUtils;
import org.cups4j.CupsAuthentication;
import org.cups4j.CupsClient;
import org.cups4j.CupsPrinter;
import org.cups4j.PrintJob;
import org.cups4j.http.IppClient;
import org.cups4j.http.IppRequest;
import org.cups4j.http.IppResponseHandler;
import org.cups4j.ipp.attributes.AttributeGroup;
import org.cups4j.operations.IppHttp;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;

/**
 * The class IppSendDocumentOperation represents the operation for sending a
 * document.
 *
 * @author oboehm
 * 
 * @since 0.7.2 (23.03.2018)
 */
public class IppSendDocumentOperation extends IppPrintJobOperation {

    private static final Logger LOG =
            LoggerFactory.getLogger(IppSendDocumentOperation.class);
    private final int jobId;
    private final boolean lastDocument;

    public IppSendDocumentOperation(int jobId) {
        this(CupsClient.DEFAULT_PORT, jobId, true);
    }

    public IppSendDocumentOperation(int port, int jobId, boolean lastDocument) {
        super(port);
        this.operationID = 0x0006;
        this.jobId = jobId;
        this.lastDocument = lastDocument;
    }

//    /**
//     * Requests the given printer.
//     *
//     * @param printer    printer
//     * @param printerURL printer URI
//     * @param printJob   print job
//     * @param creds      credentials
//     * @return IPP result
//     * @deprecated use {@link #request(CupsPrinter, URI, PrintJob, CupsAuthentication)}
//     */
//    @Deprecated
//    public IppResult request(CupsPrinter printer, URL printerURL,
//                             PrintJob printJob, CupsAuthentication creds) {
//        return request(printer, URI.create(printerURL.toString()), printJob, creds);
//    }

    /**
     * Requests the given printer.
     *
     * @param printer    printer
     * @param printerURL printer URI
     * @param printJob   print job
     * @param creds      credentials
     * @return IPP result
     * @since 0.8
     */
    public IppResult request(CupsPrinter printer, URI printerURL,
                             PrintJob printJob, CupsAuthentication creds) {
        InputStream document = printJob.getDocument();
        String userName = printJob.getUserName();
        String jobName = printJob.getJobName();
        int copies = printJob.getCopies();
        String pageRanges = printJob.getPageRanges();
        String resolution = printJob.getResolution();

        boolean color = printJob.isColor();
        boolean portrait = printJob.isPortrait();

        Map<String, String> attributes = printJob.getAttributes();

        if (userName == null) {
            userName = CupsClient.DEFAULT_USER;
        }

        attributes.put("requesting-user-name", userName);
        attributes.put("job-name", jobName);

        String copiesString = null;
        StringBuffer rangesString = new StringBuffer();
        if (copies > 0) {// other values are considered bad value by CUPS
            copiesString = "copies:integer:" + copies;
            addAttribute(attributes, "job-attributes", copiesString);
        }
        if (portrait) {
            addAttribute(attributes, "job-attributes",
                    "orientation-requested:enum:3");
        } else {
            addAttribute(attributes, "job-attributes",
                    "orientation-requested:enum:4");
        }

        if (color) {
            addAttribute(attributes, "job-attributes",
                    "output-mode:keyword:color");
        } else {
            addAttribute(attributes, "job-attributes",
                    "output-mode:keyword:monochrome");
        }

        if (resolution != null && !"".equals(resolution)) {
            addAttribute(attributes, "job-attributes",
                    "printer-resolution:resolution:" + resolution);
        }

        if (pageRanges != null && !"".equals(pageRanges.trim())
                && !"1-".equals(pageRanges.trim())) {
            String[] ranges = pageRanges.split(",");

            String delimeter = "";

            rangesString.append("page-ranges:setOfRangeOfInteger:");
            for (String range : ranges) {
                range = range.trim();

                String[] values = range.split("-");
                if (values.length == 1) {
                    range = range + "-" + range;
                }

                rangesString.append(delimeter).append(range);
                // following ranges need to be separated with ","
                delimeter = ",";
            }
            addAttribute(attributes, "job-attributes", rangesString.toString());
        }

        if (printJob.isDuplex()) {
            addAttribute(attributes, "job-attributes",
                    "sides:keyword:two-sided-long-edge");
        }
        try {
            IppResult ippResult = request(printer, printerURL, attributes, document, creds);
            if (ippResult.getStatusCode() >= 300) {
                String msg = "";
                List<AttributeGroup> attributeGroupList =
                        ippResult.getAttributeGroupList();
                if (!attributeGroupList.isEmpty()) {
                    msg = " ("
                            + attributeGroupList.get(0)
                                    .getAttribute("status-message").getValue()
                            + ")";
                }
                throw new IllegalStateException(
                        "IPP request to " + printerURL + " was not successful: "
                                + ippResult.getHttpStatusResponse() +
                                msg);
            }
            return ippResult;
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "request to " + printerURL + " failed", ex);
        }
    }

    private void addAttribute(Map<String, String> map, String name,
            String value) {
        if (value != null && name != null) {
            String attribute = map.get(name);
            if (attribute == null) {
                attribute = value;
            } else {
                attribute += "#" + value;
            }
            map.put(name, attribute);
        }
    }

    @Override
    public IppResult request(CupsPrinter printer, URI url, Map<String, String> map,
                             InputStream document, CupsAuthentication creds) throws IOException {
        ByteBuffer ippHeader = getIppHeader(url, map);
        IppResult ippResult = sendRequest(printer, url, ippHeader, document, creds);
        if ((ippResult.getHttpStatusCode() == 426) && "http".equalsIgnoreCase(url.getScheme())) {
            URI https = toHttps(url);
            LOG.warn("Access with {} failed - will try now {} as printerURL.", url, https);
            ippResult = sendRequest(printer, https, getIppHeader(https, map), document, creds);
        }
        return ippResult;
    }

    private static URI toHttps(URI uri) {
        if (!"http".equalsIgnoreCase(uri.getScheme())) {
            return uri;
        }
        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            throw new IllegalArgumentException("URI has no host: " + uri);
        }
        try {
            return new URI("https", uri.getUserInfo(), host, uri.getPort(), uri.getPath(),
                    uri.getQuery(), uri.getFragment());
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Cannot convert " + uri + " to https", e);
        }
    }

    /**
     * Creates the IPP header with the IPP tags.
     *
     * @param url printer-uri
     * @param map attributes map
     * @return IPP header
     * @throws UnsupportedEncodingException in case of unsupported encoding
     */
    @Override
    public ByteBuffer getIppHeader(URI url, Map<String, String> map) throws UnsupportedEncodingException {
        assert(url != null);
        ByteBuffer ippBuf = ByteBuffer.allocateDirect(bufferSize);
        ippBuf = IppTag.getOperation(ippBuf, operationID);
        ippBuf = IppTag.getUri(ippBuf, "printer-uri", url.toString());
        ippBuf = IppTag.getInteger(ippBuf, "job-id", jobId);
        ippBuf = IppTag.getBoolean(ippBuf, "last-document", lastDocument);

        String userName = map.get("requesting-user-name");
        if (userName == null) {
            userName = System.getProperty("user.name", CupsClient.DEFAULT_USER);
        }
        ippBuf = IppTag.getNameWithoutLanguage(ippBuf, "requesting-user-name",
                userName);
        ippBuf = IppTag.getNameWithoutLanguage(ippBuf, "job-name",
                map.get("job-name"));

        if (map.get("ipp-attribute-fidelity") != null) {
            boolean value = map.get("ipp-attribute-fidelity").equals("true");
            ippBuf = IppTag.getBoolean(ippBuf, "ipp-attribute-fidelity", value);
        }

        if (map.get("document-name") != null) {
            ippBuf = IppTag.getNameWithoutLanguage(ippBuf, "document-name",
                    map.get("document-name"));
        }

        if (map.get("compression") != null) {
            ippBuf = IppTag.getKeyword(ippBuf, "compression",
                    map.get("compression"));
        }

        if (map.get("document-format") != null) {
            ippBuf = IppTag.getMimeMediaType(ippBuf, "document-format",
                    map.get("document-format"));
        }

        if (map.get("document-natural-language") != null) {
            ippBuf = IppTag.getNaturalLanguage(ippBuf,
                    "document-natural-language",
                    map.get("document-natural-language"));
        }

        if (map.get("job-k-octets") != null) {
            int value = Integer.parseInt(map.get("job-k-octets"));
            ippBuf = IppTag.getInteger(ippBuf, "job-k-octets", value);
        }

        if (map.get("job-impressions") != null) {
            int value = Integer.parseInt(map.get("job-impressions"));
            ippBuf = IppTag.getInteger(ippBuf, "job-impressions", value);
        }

        if (map.get("job-media-sheets") != null) {
            int value = Integer.parseInt(map.get("job-media-sheets"));
            ippBuf = IppTag.getInteger(ippBuf, "job-media-sheets", value);
        }

        String[] attributeBlocks = map.get("job-attributes").split("#");
        ippBuf = getJobAttributes(ippBuf, attributeBlocks);

        ippBuf = IppTag.getEnd(ippBuf);
        ippBuf.flip();
        return ippBuf;
    }

    private IppResult sendRequest(CupsPrinter printer, URI uri, ByteBuffer ippBuf,
    		InputStream documentStream, CupsAuthentication creds) throws IOException {
        IppRequest ippRequest = IppHttp.createRequest(uri);

        byte[] bytes = new byte[ippBuf.limit()];
        ippBuf.get(bytes);
        ByteArrayInputStream headerStream = new ByteArrayInputStream(bytes);

        InputStream inputStream =
                new SequenceInputStream(headerStream, documentStream);
        ippRequest.setEntity(inputStream, IPP_MIME_TYPE);
        IppHttp.setHttpHeaders(ippRequest, printer, creds, uri);

        IppClient client = IppHttp.createHttpClient();
        IppResponseHandler<IppResult> handler =
                (statusCode, reasonPhrase, body) -> {
                    LOG.debug("Received from {}: {}", uri, statusCode);
                    return getIppResult(statusCode, reasonPhrase, body);
                };
        return client.execute(ippRequest, handler);
    }

    private static IppResult getIppResult(int statusCode, String reasonPhrase, InputStream body)
            throws IOException {
        byte[] result = IOUtils.toByteArray(body);
        IppResponse ippResponse = new IppResponse();
        IppResult ippResult =
                ippResponse.getResponse(ByteBuffer.wrap(result));
        ippResult.setHttpStatusCode(statusCode);
        if (statusCode == 426) {
            ippResult.setHttpStatusResponse(new String(result));
            LOG.warn("Received {} after send-document.", ippResult);
        } else {
            ippResult.setHttpStatusResponse(
                    "HTTP/1.1 " + statusCode + " " + reasonPhrase);
        }
        return ippResult;
    }

}
