package org.cups4j.operations;

import org.apache.commons.codec.binary.Base64;
import org.apache.commons.lang3.StringUtils;
import org.cups4j.CupsAuthentication;
import org.cups4j.CupsPrinter;
import org.cups4j.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public final class IppHttp {

	private static final Logger log = LoggerFactory.getLogger(IppHttp.class);
	private static final int CUPSTIMEOUT =
			Integer.parseInt(System.getProperty("cups4j.timeout", "10000"));

	private static final IppClient client = new RetryingIppClient(HttpClient.newBuilder()
			.followRedirects(HttpClient.Redirect.NEVER)
			.connectTimeout(Duration.ofMillis(CUPSTIMEOUT))
			.build());

	private IppHttp() {}

	public static IppClient createHttpClient() {
		return client;
	}

	public static IppRequest createRequest(URI uri) {
		return JdkIppRequest.post(uri);
	}

	public static void setHttpHeaders(
			IppRequest httpPost,
			CupsPrinter targetPrinter,
			CupsAuthentication creds) {
		setHttpHeaders(httpPost, targetPrinter, creds, null);
	}

	/**
	 * Sets the HTTP headers for an IPP request.
	 * <p>
	 * Basic authentication is only sent over {@code https}. Over plain
	 * {@code http} it is rejected unless the system property
	 * {@code cups4j.allowInsecureAuth} is set to {@code true}. A {@code null}
	 * URI keeps the legacy behaviour and skips this check.
	 * </p>
	 *
	 * @param httpPost      HTTP request
	 * @param targetPrinter target printer, may be {@code null}
	 * @param creds         credentials, may be {@code null}
	 * @param uri           request URI, may be {@code null} for the legacy API
	 * @throws IllegalStateException    if credentials would be sent over HTTP
	 *                                  without opt-in
	 * @throws IllegalArgumentException if the URI uses a non-HTTP(S) scheme
	 * @since 0.8.4
	 */
	public static void setHttpHeaders(
			IppRequest httpPost,
			CupsPrinter targetPrinter,
			CupsAuthentication creds,
			URI uri) {
		String group = (targetPrinter == null) ? "local" : targetPrinter.getName();
		group = group.replaceAll("[\\r\\n]", "");
		httpPost.addHeader("target-group", group);
		log.debug("HTTP header 'target-group' is set to '{}'", group);

		if (hasCredentials(creds)) {
			checkAuthAllowed(uri);
			String auth = creds.getUserid() + ":" + creds.getPassword();
			byte[] encodedAuth =
					Base64.encodeBase64(auth.getBytes(StandardCharsets.ISO_8859_1));
			String authHeader = "Basic " + new String(encodedAuth);
			httpPost.setHeader("Authorization", authHeader);
		}
	}

	private static boolean hasCredentials(CupsAuthentication creds) {
		return creds != null && StringUtils.isNotBlank(creds.getUserid())
				&& StringUtils.isNotBlank(creds.getPassword());
	}

	private static void checkAuthAllowed(URI uri) {
		if (uri == null) {
			return;
		}
		String scheme = uri.getScheme();
		if ("https".equalsIgnoreCase(scheme) || "ipps".equalsIgnoreCase(scheme)) {
			return;
		}
		if ("http".equalsIgnoreCase(scheme) || "ipp".equalsIgnoreCase(scheme)) {
			if (!Boolean.parseBoolean(System.getProperty("cups4j.allowInsecureAuth", "false"))) {
				throw new IllegalStateException("Basic authentication over insecure HTTP is disabled for "
						+ uri + "; use HTTPS or set -Dcups4j.allowInsecureAuth=true");
			}
			return;
		}
		throw new IllegalArgumentException(
				"Unsupported scheme for Basic authentication: " + scheme);
	}

}
