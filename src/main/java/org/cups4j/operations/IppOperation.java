package org.cups4j.operations;

import ch.ethz.vppserver.ippclient.IppResponse;
import ch.ethz.vppserver.ippclient.IppResult;
import ch.ethz.vppserver.ippclient.IppTag;
import org.apache.commons.io.IOUtils;
import org.cups4j.CupsAuthentication;
import org.cups4j.CupsClient;
import org.cups4j.CupsPrinter;
import org.cups4j.http.IppClient;
import org.cups4j.http.IppRequest;
import org.cups4j.http.IppResponseHandler;
import org.cups4j.ipp.attributes.Attribute;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

public abstract class IppOperation {
  protected short operationID = -1; // IPP operation ID
  protected short bufferSize = 8192; // BufferSize for this operation
  protected int ippPort = CupsClient.DEFAULT_PORT;

  protected final static String IPP_MIME_TYPE = "application/ipp";

  private static final Logger log = LoggerFactory.getLogger(IppOperation.class);

  /**
   * Gets the IPP header
   *
   * @param url URL for header
   * @return IPP header
   * @throws UnsupportedEncodingException if encoding is not supported
   * @deprecated use {@link #getIppHeader(URI)}
   */
  @Deprecated
  public ByteBuffer getIppHeader(URL url) throws UnsupportedEncodingException {
    return getIppHeader(url, null);
  }

  /**
   * Gets the IPP header
   *
   * @param uri URI for header
   * @return IPP header
   * @throws UnsupportedEncodingException if encoding is not supported
   * @since 0.8.2
   */
  public ByteBuffer getIppHeader(URI uri) throws UnsupportedEncodingException {
    return getIppHeader(uri, null);
  }

  /**
   * Requests the given printer.
   *
   * @param printer printer
   * @param url     printer URL
   * @param map     printer attributes
   * @param creds   credentials
   * @return IPP result
   * @throws IOException in case of I/O problems
   * @deprecated use {@link #request(CupsPrinter, URI, Map, CupsAuthentication)}
   */
  @Deprecated(forRemoval = true)
  public IppResult request(CupsPrinter printer, URL url, Map<String, String> map,
                           CupsAuthentication creds) throws IOException {
    log.warn("Method request(.., URL, ..) is deprecated. Use request(.., URI, ..) instead.");
    return request(printer, URI.create(url.toString()), map, creds);
  }

  /**
   * Requests the given printer.
   *
   * @param printer printer
   * @param url     printer URL
   * @param map     printer attributes
   * @param creds   credentials
   * @return IPP result
   * @throws IOException in case of I/O problems
   * since 0.8 (oboehm)
   */
  public IppResult request(CupsPrinter printer, URI url, Map<String, String> map,
                           CupsAuthentication creds) throws IOException {
    return sendRequest(printer, url, getIppHeader(url, map), creds);
  }

  /**
   * Requests the given printer.
   *
   * @param printer  printer
   * @param url      printer URL
   * @param map      printer attributes
   * @param document document stream
   * @param creds    credentials
   * @return IPP result
   * @throws IOException in case of I/O problems
   * @deprecated use {@link #request(CupsPrinter, URI, Map, InputStream,
   *         CupsAuthentication)}
   */
  @Deprecated(forRemoval = true)
  public IppResult request(CupsPrinter printer, URL url, Map<String, String> map, InputStream document,
		  CupsAuthentication creds) throws IOException {
    log.warn("Method request(.., URL) is deprecated. Use request(.., URI) instead.");
    return request(printer, URI.create(url.toString()), map, document, creds);
  }

  /**
   * Requests the given printer.
   *
   * @param printer  printer
   * @param uri      printer URL
   * @param map      printer attributes
   * @param document document stream
   * @param creds    credentials
   * @return IPP result
   * @throws IOException in case of I/O problems
   * sinde 0.8
   */
  public IppResult request(CupsPrinter printer, URI uri, Map<String, String> map, InputStream document,
                           CupsAuthentication creds) throws IOException {
    return sendRequest(printer, uri, getIppHeader(uri, map), document, creds);
  }

  /**
   * Gets the IPP header
   * 
   * @param url the URL
   * @param map attribute map
   * 
   * @return IPP header
   *
   * @throws UnsupportedEncodingException if encoding is not supported.
   * @deprecated use {@link #getIppHeader(URI, Map)}
   */
  @Deprecated(forRemoval = true)
  public ByteBuffer getIppHeader(URL url, Map<String, String> map) throws UnsupportedEncodingException {
    log.warn("Method getIppHeader(URL, ..) is deprecated. Use getIppHeader(URI, ..) instead.");
    return getIppHeader(URI.create(url.toString()), map);
  }

  /**
   * Creates the IPP header with the IPP tags.
   *
   * @param url URI beginning with "ipp://..." or "ipps://..."
   * @param map attribute map
   * @return IPP header
   * @throws UnsupportedEncodingException if encoding is not supported
   * @since 0.8
   */
  public ByteBuffer getIppHeader(URI url, Map<String, String> map) throws UnsupportedEncodingException {
    if (url == null) {
      log.error("IppGetJObsOperation.getIppHeader(): uri is null");
      return null;
    }

    ByteBuffer ippBuf = ByteBuffer.allocateDirect(bufferSize);
    ippBuf = IppTag.getOperation(ippBuf, operationID);
    ippBuf = IppTag.getUri(ippBuf, "printer-uri", stripPortNumber(url));

    if (map == null) {
      ippBuf = IppTag.getEnd(ippBuf);
      ippBuf.flip();
      return ippBuf;
    }

    ippBuf = IppTag.getNameWithoutLanguage(ippBuf, "requesting-user-name",
        map.get("requesting-user-name"));

    if (map.get("limit") != null) {
      int value = Integer.parseInt(map.get("limit"));
      ippBuf = IppTag.getInteger(ippBuf, "limit", value);
    }

    if (map.get("requested-attributes") != null) {
      String[] sta = map.get("requested-attributes").split(" ");
      ippBuf = IppTag.getKeyword(ippBuf, "requested-attributes", sta[0]);
      int l = sta.length;
      for (int i = 1; i < l; i++) {
        ippBuf = IppTag.getKeyword(ippBuf, null, sta[i]);
      }
    }

    ippBuf = IppTag.getEnd(ippBuf);
    ippBuf.flip();
    return ippBuf;
  }

  /**
   * Sends a request to the provided URL.
   *
   * @param url    printer URI
   * @param ippBuf IPP buffer
   * @return result
   * @throws IOException in case of I/O problems
   * @since 0.8
   */
  private IppResult sendRequest(CupsPrinter printer, URI url, ByteBuffer ippBuf,
                                CupsAuthentication creds) throws IOException  {
    IppResult result = sendRequest(printer, url, ippBuf, null, creds);
    if (result.getHttpStatusCode() >= 300) {
      log.warn("{}: HTTP error {} received from {}.", getClass().getSimpleName(),
          result.getHttpStatusResponse(), url);
      throw new IOException(
          "HTTP error! Status code:  " + result.getHttpStatusResponse());
    }
    return result;
  }

  /**
   * Sends a request to the provided URI.
   *
   * @param url            an URI beginning with "ipp://..." or "ipps://..."
   * @param ippBuf         IPP buffer
   * @param documentStream document stream
   * @return result        IPP result
   * @throws IOException in case of error
   * @since 0.8
   */
  private IppResult sendRequest(CupsPrinter printer, URI url, ByteBuffer ippBuf, InputStream documentStream, CupsAuthentication creds)
          throws IOException {
    if (ippBuf == null || url == null) {
      log.error("{}: no IPP header or URI given - request is not sent.",
          getClass().getSimpleName());
      return null;
    }

    IppClient client = IppHttp.createHttpClient();

    IppRequest ippRequest = IppHttp.createRequest(url);
    IppHttp.setHttpHeaders(ippRequest, printer, creds, url);

    byte[] bytes = new byte[ippBuf.limit()];
    ippBuf.get(bytes);

    ByteArrayInputStream headerStream = new ByteArrayInputStream(bytes);

    // If we need to send a document, concatenate InputStreams
    InputStream inputStream = headerStream;
    if (documentStream != null) {
      inputStream = new SequenceInputStream(headerStream, documentStream);
    }

    ippRequest.setEntity(inputStream, IPP_MIME_TYPE);

    log.debug("{}: sending request to {}.", getClass().getSimpleName(), url);

    final IppHttpResult ippHttpResult = new IppHttpResult();
    ippHttpResult.setStatusCode(-1);

    IppResponseHandler<byte[]> handler = (statusCode, reasonPhrase, body) -> {
      ippHttpResult.setStatusLine("HTTP/1.1 " + statusCode + " " + reasonPhrase);
      ippHttpResult.setStatusCode(statusCode);
      return (body != null) ? IOUtils.toByteArray(body) : null;
    };

    byte[] result = client.execute(ippRequest, handler);

    IppResponse ippResponse = new IppResponse();

    IppResult ippResult = ippResponse.getResponse(ByteBuffer.wrap(result));
    ippResult.setHttpStatusResponse(ippHttpResult.getStatusLine());
    ippResult.setHttpStatusCode(ippHttpResult.getStatusCode());

    log.debug("{} received from {}.", ippResult, url);

    return ippResult;
  }

  /**
   * Removes the port number in the submitted URL
   *
   * @param url the URL
   * 
   * @return url without port number
   * @deprecated use {@link #stripPortNumber(URI)}
   */
  @Deprecated
  protected String stripPortNumber(URL url) {
    return stripPortNumber(URI.create(url.toString()));
  }

  /**
   * Removes the port number in the submitted URI
   *
   * @param url an URI beginning with "ipp(s)://..." or "http(s)://..."
   * @return URL without port number
   * @since 0.8
   */
  protected String stripPortNumber(URI url) {
    String protocol = url.getScheme();
    if ("ipp".equals(protocol)) {
      protocol = "http";
    } else if ("ipps".equals(protocol)) {
      protocol = "https";
    }
    return protocol + "://" + url.getHost() + url.getPath();
  }

  protected String getAttributeValue(Attribute attr) {
    return attr.getAttributeValue().get(0).getValue();
  }

  protected URI createURI(String hostname, String path) {
    String scheme = (ippPort == 443) ? "https" : "http";
    return createURI(CupsClient.toURI(scheme, hostname, ippPort), path);
  }

  /**
   * Creates an URI for the given CUPS base URI and path.
   * <p>
   * Scheme, host and port are taken from {@code baseURI}, so an
   * {@code https} client never silently falls back to plain {@code http}.
   * </p>
   *
   * @param baseURI CUPS base URI
   * @param path    path, e.g. {@code /jobs/42}
   * @return URI with the scheme and authority of {@code baseURI}
   * @throws IllegalArgumentException if {@code baseURI} has no scheme or host
   * @since 0.8.4
   */
  protected URI createURI(URI baseURI, String path) {
    if (baseURI == null) {
      throw new IllegalArgumentException("CUPS URI must not be null");
    }
    String scheme = baseURI.getScheme();
    if (scheme == null) {
      throw new IllegalArgumentException("CUPS URI has no scheme: " + baseURI);
    }
    String host = baseURI.getHost();
    if (host == null || host.isEmpty()) {
      throw new IllegalArgumentException("CUPS URI has no host: " + baseURI);
    }
    try {
      return new URI(scheme, null, host, baseURI.getPort(), path, null, null);
    } catch (URISyntaxException e) {
      throw new IllegalArgumentException(
          "Cannot build URI for " + baseURI + " and path " + path, e);
    }
  }

  /**
   * Sends a job operation for the given job URI.
   *
   * @param printer    printer
   * @param jobURI     job URI, e.g. {@code https://cups.example.com:631/jobs/42}
   * @param userName   requesting user name, may be {@code null}
   * @param attributes additional operation attributes, may be {@code null}
   * @param creds      credentials
   * @return IPP result
   * @throws IOException in case of I/O problems
   * @since 0.8.4
   */
  protected IppResult requestJobOperation(CupsPrinter printer, URI jobURI, String userName,
                                          Map<String, String> attributes,
                                          CupsAuthentication creds) throws IOException {
    Map<String, String> map = new HashMap<>();
    map.put("requesting-user-name",
        (userName == null) ? CupsClient.DEFAULT_USER : userName);
    map.put("job-uri", jobURI.toString());
    if (attributes != null) {
      map.putAll(attributes);
    }
    return request(printer, jobURI, map, creds);
  }

  /**
   * Converts a CUPS base URI into the URI of the CUPS admin resource.
   *
   * @param cupsURI base URI of the CUPS server, e.g.
   *                {@code http://cups.example.com:631}
   * @return URI of the admin resource, e.g.
   *         {@code http://cups.example.com:631/admin/}
   * @since 0.8.4
   */
  protected URI toAdminURI(URI cupsURI) {
    String scheme = (cupsURI.getScheme() == null) ? "http" : cupsURI.getScheme();
    return URI.create(scheme + "://" + getAuthority(cupsURI) + "/admin/");
  }

  /**
   * Converts a CUPS base URI and a printer name into the IPP URI of the
   * printer.
   *
   * @param cupsURI     base URI of the CUPS server
   * @param printerName name of the printer
   * @return IPP URI of the printer, e.g.
   *         {@code ipp://cups.example.com:631/printers/my-printer}
   * @throws IllegalArgumentException if the printer name is invalid or the
   *                                  printer URI cannot be built
   * @since 0.8.4
   */
  protected URI toPrinterURI(URI cupsURI, String printerName) {
    validatePrinterName(printerName);
    String scheme = "https".equalsIgnoreCase(cupsURI.getScheme()) ? "ipps" : "ipp";
    try {
      return new URI(scheme, getAuthority(cupsURI), "/printers/" + printerName, null, null);
    } catch (URISyntaxException e) {
      throw new IllegalArgumentException("Cannot build printer URI for name: " + printerName, e);
    }
  }

  /**
   * Returns the requesting user name for the given credentials.
   *
   * @param creds credentials of a CUPS administrator, may be {@code null}
   * @return user id of the credentials or the user of the current process
   * @since 0.8.4
   */
  protected String getRequestingUserName(CupsAuthentication creds) {
    if (creds != null && creds.getUserid() != null) {
      return creds.getUserid();
    }
    String user = System.getProperty("user.name", "anonymous");
    log.debug("No credentials given - using user '{}' as requesting user name.", user);
    return user;
  }

  /**
   * Validates a CUPS printer name.
   * <p>
   * A valid printer name has at most 127 characters and must not contain
   * control characters, whitespace, {@code /}, {@code #} or {@code ?}.
   * </p>
   *
   * @param printerName name of the printer
   * @throws IllegalArgumentException if the printer name is {@code null},
   *                                  empty or violates the CUPS naming
   *                                  rules
   * @since 0.8.4
   */
  protected static void validatePrinterName(String printerName) {
    if (printerName == null || printerName.isEmpty()) {
      throw new IllegalArgumentException("printer name must not be empty");
    }
    if (printerName.length() > 127) {
      throw new IllegalArgumentException("printer name must not be longer than 127 characters");
    }
    for (int i = 0; i < printerName.length(); i++) {
      char ch = printerName.charAt(i);
      if (Character.isISOControl(ch) || Character.isWhitespace(ch)
          || ch == '/' || ch == '#' || ch == '?') {
        throw new IllegalArgumentException("printer name contains invalid characters: " + printerName);
      }
    }
  }

  private static String getAuthority(URI uri) {
    String host = uri.getHost();
    if (host == null || host.isEmpty()) {
      throw new IllegalArgumentException("CUPS URI has no host: " + uri);
    }
    int port = uri.getPort();
    return (port < 0) ? host : host + ":" + port;
  }

}
