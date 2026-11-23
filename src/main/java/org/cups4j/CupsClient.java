package org.cups4j;

import org.cups4j.operations.cups.CupsAddModifyPrinterOperation;
import org.cups4j.operations.cups.CupsDeletePrinterOperation;
import org.cups4j.operations.cups.CupsGetDefaultOperation;
import org.cups4j.operations.cups.CupsGetPrintersOperation;
import org.cups4j.operations.cups.CupsMoveJobOperation;
import org.cups4j.operations.ipp.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Main Client for accessing CUPS features like
 * <p>
 * - get printers
 * </p>
 * <p>
 * - print documents
 * </p>
 * <p>
 * - get job attributes
 * </p>
 * <p>
 * - ...
 * </p>
 */
public class CupsClient {
  private static final Logger log = LoggerFactory.getLogger(CupsClient.class);
  public static final String DEFAULT_HOST = "localhost";
  public static final int DEFAULT_PORT = 631;
  public static final String DEFAULT_USER = System.getProperty("user.name", "anonymous");

  private final URI cupsURL;
  private final String user;

  private final CupsAuthentication creds;

  /**
   * Creates a CupsClient for localhost port 631 with user anonymous.
   */
  public CupsClient() {
    this(DEFAULT_HOST, DEFAULT_PORT, DEFAULT_USER);
  }

  /**
   * Creates a CupsClient for provided host and port with user anonymous
   * 
   * @param host host
   * @param port port
   */
  public CupsClient(String host, int port) {
    this(host, port, DEFAULT_USER);
  }

  /**
   * Creates a CupsClient for provided host, port and user
   * 
   * @param host     host
   * @param port     port
   * @param userName user name
   */
  public CupsClient(String host, int port, String userName) {
    this(host, port, userName, null);
  }

  /**
   * Creates a CupsClient for provided host, port and user
   *
   * @param host     host
   * @param port     port
   * @param userName user name
   */
  public CupsClient(String host, int port, String userName, CupsAuthentication creds) {
    this(toURI(host, port), userName, creds);
  }

  public static URI toURI(String host, int port) {
    return toURI("http", host, port);
  }

  /**
   * Creates a CUPS base URI for the given scheme, host and port.
   * <p>
   * Only {@code http} and {@code https} are accepted. The host must not
   * contain user info, a path, a query, a fragment or whitespace, so that
   * input like {@code cups@evil.example} cannot redirect the request to a
   * different server. IPv6 literals may be given with or without brackets.
   * </p>
   *
   * @param scheme scheme, either {@code http} or {@code https}
   * @param host   host, e.g. {@code cups.example.com} or {@code ::1}
   * @param port   port between 0 and 65535
   * @return CUPS base URI
   * @throws IllegalArgumentException if scheme, host or port are invalid
   * @since 0.8.4
   */
  public static URI toURI(String scheme, String host, int port) {
    String normalizedScheme = (scheme == null) ? null : scheme.toLowerCase(Locale.ROOT);
    if (!"http".equals(normalizedScheme) && !"https".equals(normalizedScheme)) {
      throw new IllegalArgumentException("The scheme specified: <" + scheme + "> is not valid");
    }
    String normalizedHost = validateHost(host);
    if (port < 0 || port > 65535) {
      throw new IllegalArgumentException("The specified port number: <" + port + "> is not valid");
    }
    try {
      return new URI(normalizedScheme, null, normalizedHost, port, null, null, null);
    } catch (URISyntaxException e) {
      throw new IllegalArgumentException("The hostname specified: <" + host + "> is not valid", e);
    }
  }

  private static String validateHost(String host) {
    if (host == null || host.isEmpty()) {
      throw new IllegalArgumentException("The hostname specified: <" + host + "> is not valid");
    }
    String normalizedHost = host;
    if (normalizedHost.startsWith("[") && normalizedHost.endsWith("]")) {
      normalizedHost = normalizedHost.substring(1, normalizedHost.length() - 1);
    }
    if (normalizedHost.isEmpty()) {
      throw new IllegalArgumentException("The hostname specified: <" + host + "> is not valid");
    }
    for (int i = 0; i < normalizedHost.length(); i++) {
      char ch = normalizedHost.charAt(i);
      if (Character.isISOControl(ch) || Character.isWhitespace(ch)
          || ch == '@' || ch == '/' || ch == '?' || ch == '#' || ch == '\\'
          || ch == '[' || ch == ']') {
        throw new IllegalArgumentException("The hostname specified: <" + host + "> is not valid");
      }
    }
    return normalizedHost;
  }

  public CupsClient(URI cupsURL) {
    this(cupsURL, DEFAULT_USER, null);
  }

  public CupsClient(URI cupsURL, String userName, CupsAuthentication creds) {
    this.cupsURL = cupsURL;
    this.user = userName;
    this.creds = creds;
  }

  private int getPort() {
    return cupsURL.getPort();
  }

  /**
   * Returns all available printers
   * 
   * @return List of Printers
   * @throws IOException in case of problems
   */
  public List<CupsPrinter> getPrinters() throws IOException {
    return new CupsGetPrintersOperation(getPort()).getPrinters(cupsURL, creds);
  }

  /**
   * Returns all available printers except CUPS specific default printer
   * 
   * @return List of Printers
   * @throws IOException in case of problems
   */
  public List<CupsPrinter> getPrintersWithoutDefault() throws IOException {
    return new CupsGetPrintersOperation().getPrinters(cupsURL, creds);
  }

  /**
   * Returns the printer for the provided URL
   * 
   * @param printerURL
   *          an URL like "http://localhost:631/printers/printername"
   * @return printer
   * @throws IOException        in case of I/O problems
   * @throws URISyntaxException if the URL cannot be converted to a URI
   * @deprecated replaced by {@link #getPrinter(URI)}
   */
  @Deprecated(forRemoval = true)
  public CupsPrinter getPrinter(URL printerURL) throws IOException, URISyntaxException {
    log.warn("Method getPrinter(URL) is deprecated. Use getPrinter(URI) instead.");
    return getPrinter(printerURL.toURI());
  }

  /**
   * Returns the printer for the provided URL
   *
   * @param printerURL an URI like "http://localhost:631/printers/printername"
   * @return printer
   * @throws IOException in case of problems
   * @since 0.8.1
   */
  public CupsPrinter getPrinter(URI printerURL) throws IOException {
    List<CupsPrinter> printers = getPrinters();
    for (CupsPrinter printer : printers) {
      if (printer.getPrinterURI().equals(printerURL))
        return printer;
    }
    log.info("No printer for URI '{}' found.",  printerURL);
    return null;
  }

  /**
   * Returns the printer for the provided name
   *
   * @param printerName
   *          the printer name
   * @return printer
   * @throws IOException in case of problems
   */
  public CupsPrinter getPrinter(String printerName) throws IOException {
    List<CupsPrinter> printers = getPrinters();
    for (CupsPrinter printer : printers) {
      if (printer.getName().equals(printerName))
        return printer;
    }
    return null;
  }

  /**
   * Returns default printer
   * 
   * @return default printer
   * @throws IOException in case of problems
   */
  public CupsPrinter getDefaultPrinter() throws IOException {
    return new CupsGetDefaultOperation().getDefaultPrinter(cupsURL, creds);
  }

  /**
   * Adds a printer to the CUPS server or modifies an existing one.
   * <p>
   * The printer is created as a raw queue. To use a driver you can
   * either pass a {@code ppd-name} in the printer attributes or upload
   * a PPD file.
   * </p>
   *
   * @param printerName name of the printer to add or modify
   * @param deviceURI   device URI of the printer, e.g.
   *                    {@code ipp://192.168.1.50:631/ipp/print}
   * @return {@code true} if the operation was successful
   * @throws IOException in case of I/O problems
   * @since 0.8.4
   * @see #addPrinter(String, URI, String, String)
   * @see #addPrinter(String, URI, Map)
   * @see #addPrinter(String, URI, Map, InputStream)
   */
  public boolean addPrinter(String printerName, URI deviceURI) throws IOException {
    return addPrinter(printerName, deviceURI, Map.of());
  }

  /**
   * Adds a printer to the CUPS server or modifies an existing one.
   *
   * @param printerName name of the printer to add or modify
   * @param deviceURI   device URI of the printer, e.g.
   *                    {@code ipp://192.168.1.50:631/ipp/print}
   * @param info        description of the printer, may be {@code null}
   * @param location    location of the printer, may be {@code null}
   * @return {@code true} if the operation was successful
   * @throws IOException in case of I/O problems
   * @since 0.8.4
   */
  public boolean addPrinter(String printerName, URI deviceURI, String info, String location)
      throws IOException {
    Map<String, String> attributes = new HashMap<>();
    if (info != null) {
      attributes.put("printer-info", info);
    }
    if (location != null) {
      attributes.put("printer-location", location);
    }
    return addPrinter(printerName, deviceURI, attributes);
  }

  /**
   * Adds a printer to the CUPS server or modifies an existing one.
   * <p>
   * Supported attributes are {@code device-uri},
   * {@code printer-info}, {@code printer-location},
   * {@code printer-more-info}, {@code printer-is-accepting-jobs},
   * {@code printer-is-shared}, {@code ppd-name}, {@code printer-state}
   * and {@code printer-state-message}.
   * </p>
   *
   * @param printerName       name of the printer to add or modify
   * @param deviceURI         device URI of the printer, e.g.
   *                          {@code ipp://192.168.1.50:631/ipp/print}
   * @param printerAttributes additional printer attributes, may be
   *                          {@code null}
   * @return {@code true} if the operation was successful
   * @throws IOException in case of I/O problems
   * @since 0.8.4
   */
  public boolean addPrinter(String printerName, URI deviceURI, Map<String, String> printerAttributes)
      throws IOException {
    return addPrinter(printerName, deviceURI, printerAttributes, null);
  }

  /**
   * Adds a printer to the CUPS server or modifies an existing one.
   *
   * @param printerName       name of the printer to add or modify
   * @param deviceURI         device URI of the printer, e.g.
   *                          {@code ipp://192.168.1.50:631/ipp/print}
   * @param printerAttributes additional printer attributes, may be
   *                          {@code null}
   * @param ppd               optional PPD file to upload, may be
   *                          {@code null}
   * @return {@code true} if the operation was successful
   * @throws IOException in case of I/O problems
   * @since 0.8.4
   */
  public boolean addPrinter(String printerName, URI deviceURI, Map<String, String> printerAttributes,
                            InputStream ppd) throws IOException {
    Map<String, String> attributes = new HashMap<>();
    if (printerAttributes != null) {
      attributes.putAll(printerAttributes);
    }
    attributes.putIfAbsent("requesting-user-name", user);
    return new CupsAddModifyPrinterOperation(getPort()).addModifyPrinter(cupsURL, printerName,
        deviceURI, attributes, ppd, creds);
  }

  /**
   * Deletes a printer from the CUPS server.
   *
   * @param printerName name of the printer to delete
   * @return {@code true} if the operation was successful
   * @throws IOException in case of I/O problems
   * @since 0.8.4
   */
  public boolean deletePrinter(String printerName) throws IOException {
    return new CupsDeletePrinterOperation(getPort()).deletePrinter(cupsURL, printerName, user, creds);
  }

  /**
   * Returns the printer for the provided URL on the current host
   *
   * @param printerURL
   *          a URL like /printers/printername
   * @return printer
   * @throws IOException              in case of problems
   * @throws IllegalArgumentException if the path is not a safe relative path
   */
  public CupsPrinter getPrinterOnCurrentHost(String printerURL) throws IOException {
    return getPrinter(resolvePrinterURI(printerURL));
  }

  /**
   * Resolves a relative printer path against the CUPS base URI. Paths that
   * could escape the intended resource (traversal, absolute URLs, query or
   * fragment) are rejected.
   *
   * @param printerURL a relative path like {@code printers/printername}
   * @return the resolved URI
   * @throws IllegalArgumentException if the path is not a safe relative path
   */
  URI resolvePrinterURI(String printerURL) {
    if (printerURL == null || printerURL.isBlank()) {
      throw new IllegalArgumentException("printer URL must not be empty");
    }
    if (printerURL.startsWith("//") || printerURL.contains("://")) {
      throw new IllegalArgumentException("printer URL must be relative: " + printerURL);
    }
    String path = printerURL.replaceFirst("^/+", "");
    if (path.isEmpty()) {
      throw new IllegalArgumentException("printer URL must contain a path: " + printerURL);
    }
    URI relative = URI.create("/" + path);
    if (relative.getRawQuery() != null || relative.getRawFragment() != null) {
      throw new IllegalArgumentException("printer URL must not contain query or fragment: " + printerURL);
    }
    validatePathTraversal(relative);
    return cupsURL.resolve(relative);
  }

  private static void validatePathTraversal(URI relative) {
    // getPath() decodes percent escapes, so encoded traversal is caught as well
    String decodedPath = relative.getPath();
    if (Arrays.stream(decodedPath.split("/")).anyMatch(s -> s.equals(".") || s.equals(".."))) {
      throw new IllegalArgumentException("printer URL must not contain traversal: " + relative);
    }
    if (decodedPath.chars().anyMatch(c -> c == '\\' || Character.isISOControl(c) || Character.isWhitespace(c))) {
      throw new IllegalArgumentException("printer URL contains invalid characters: " + relative);
    }
  }

  /**
   * Returns job attributes for the job associated with the provided jobID
   * 
   * @param jobID job ID
   * @return Job attributes
   * @throws IOException in case of problems
   */
  public PrintJobAttributes getJobAttributes(int jobID) throws IOException {
    return getJobAttributes(user, jobID);
  }

  /**
   * Returns job attributes for the job associated with the provided jobID and
   * user name
   * 
   * @param userName user name
   * @param jobID    job ID
   * @return Job attributes
   * @throws IOException in case of problems
   */
  public PrintJobAttributes getJobAttributes(String userName, int jobID) throws IOException {
    if (userName == null || userName.isEmpty()) {
      userName = DEFAULT_USER;
    }
    return new IppGetJobAttributesOperation(getPort()).getPrintJobAttributes(cupsURL, userName, jobID, creds);
  }

  /**
   * Returns all jobs for given printer and user Name
   * <p>
   * Currently all Jobs on the server are returned by this method.
   * </p>
   * <p>
   * user and printer names are provided in the resulting PrintJobAttributes
   * </p>
   * 
   * @param printer   printer
   * @param whichJobs which jobs (completed, not completed or all)
   * @param userName  user name
   * @param myJobs    only jobs of the given user?
   * @return List of job attributes
   * @throws IOException in case of problems
   */
  public List<PrintJobAttributes> getJobs(CupsPrinter printer, WhichJobsEnum whichJobs, String userName, boolean myJobs)
      throws IOException {
    return new IppGetJobsOperation(getPort()).getPrintJobs(printer, whichJobs, userName, myJobs, creds);
  }

  /**
   * Cancel the job with the provided jobID on the current host wit current user
   * 
   * @param printer printer
   * @param jobID   job ID
   * @return boolean success
   * @throws IOException in case of problems
   */
  public boolean cancelJob(CupsPrinter printer, int jobID) throws IOException {
    return new IppCancelJobOperation(getPort()).cancelJob(cupsURL, user, jobID, printer, creds);
  }

  /**
   * Hold the job with the provided jobID on the current host wit current set
   * user
   * 
   * @param printer printer
   * @param jobID   job ID
   * @return boolean success
   * @throws IOException in case of problems
   */
  public boolean holdJob(CupsPrinter printer, int jobID) throws IOException {
    return new IppHoldJobOperation(getPort()).holdJob(cupsURL, user, jobID, printer, creds);
  }

  /**
   * Release the held job with the provided jobID on the current host wit
   * current set user
   * 
   * @param printer printer
   * @param jobID   job ID
   * @return boolean success
   * @throws IOException in case of problems
   */
  public boolean releaseJob(CupsPrinter printer, int jobID) throws IOException {
    return new IppReleaseJobOperation(getPort()).releaseJob(cupsURL, user, jobID, printer, creds);
  }

  /**
   * Moves the print job with job ID jobID from currentPrinter to targetPrinter
   * 
   * @param jobID          job ID
   * @param userName       user name
   * @param currentPrinter current printer
   * @param targetPrinter  target printer
   * @return boolean successs
   * @throws IOException in case of problems
   */
  public boolean moveJob(int jobID, String userName, CupsPrinter currentPrinter, CupsPrinter targetPrinter)
      throws IOException {
    return new CupsMoveJobOperation(getPort()).moveJob(currentPrinter, cupsURL, userName, jobID,
        targetPrinter.getPrinterURI(), creds);
  }

  @Override
  public String toString() {
    return getClass().getSimpleName() + " " + user + "@" + cupsURL;
  }

}
