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

import org.cups4j.CupsAuthentication;
import org.cups4j.CupsPrinter;
import org.cups4j.http.IppClient;
import org.cups4j.http.IppRequest;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public final class IppHttpTest {

    private static final URI PRINTER_URI = URI.create("ipp://localhost:631/printers/test");
    private static final URI HTTP_URI = URI.create("http://localhost:631/printers/test");
    private static final URI HTTPS_URI = URI.create("https://localhost:631/printers/test");
    private static final String PRINTER_NAME = "my-test-printer";
    private static final CupsAuthentication AUTH = new CupsAuthentication("alice", "secret");

    @Test
    public void testCreateHttpClient() {
        IppClient client = IppHttp.createHttpClient();
        assertNotNull(client);
    }

    @Test
    public void testCreateHttpClientIsSingleton() {
        IppClient first = IppHttp.createHttpClient();
        IppClient second = IppHttp.createHttpClient();
        assertSame(first, second);
    }

    @Test
    public void testSetHttpHeadersWithNullPrinter() {
        TestHttpRequest request = new TestHttpRequest();
        IppHttp.setHttpHeaders(request, null, null);
        assertEquals("local", request.getHeader("target-group"));
    }

    @Test
    public void testSetHttpHeadersWithPrinter() {
        TestHttpRequest request = new TestHttpRequest();
        CupsPrinter printer = new CupsPrinter(null, PRINTER_URI, PRINTER_NAME);
        IppHttp.setHttpHeaders(request, printer, null);
        assertEquals(PRINTER_NAME, request.getHeader("target-group"));
    }

    @Test
    public void testSetHttpHeadersNoAuthWhenNull() {
        TestHttpRequest request = new TestHttpRequest();
        IppHttp.setHttpHeaders(request, null, null);
        assertNull(request.getHeader("Authorization"));
    }

    @Test
    public void testSetHttpHeadersNoAuthWhenBlankUserid() {
        TestHttpRequest request = new TestHttpRequest();
        CupsAuthentication blankAuth = new CupsAuthentication("", "secret");
        IppHttp.setHttpHeaders(request, null, blankAuth);
        assertNull(request.getHeader("Authorization"));
    }

    @Test
    public void testSetHttpHeadersPreventsHeaderInjection() {
        String maliciousName = "my-printer\r\nX-Injected: true";
        CupsPrinter printer = new CupsPrinter(PRINTER_URI, maliciousName);
        TestHttpRequest request = new TestHttpRequest();
        IppHttp.setHttpHeaders(request, printer, null);
        String header = request.getHeader("target-group");
        assertNotNull(header);
        assertFalse(header.contains("\r"), "Header value must not contain CR");
        assertFalse(header.contains("\n"), "Header value must not contain LF");
    }

    @Test
    public void testSetHttpHeadersWithBasicAuth() {
        TestHttpRequest request = new TestHttpRequest();
        IppHttp.setHttpHeaders(request, null, AUTH);
        String authHeader = request.getHeader("Authorization");
        assertNotNull(authHeader);
        assertTrue(authHeader.startsWith("Basic "));
    }

    @Test
    public void testSetHttpHeadersRejectsBasicAuthOverHttp() {
        String previous = System.getProperty("cups4j.allowInsecureAuth");
        System.setProperty("cups4j.allowInsecureAuth", "false");
        try {
            TestHttpRequest request = new TestHttpRequest();
            assertThrows(IllegalStateException.class,
                    () -> IppHttp.setHttpHeaders(request, null, AUTH, HTTP_URI));
            assertNull(request.getHeader("Authorization"));
        } finally {
            if (previous == null) {
                System.clearProperty("cups4j.allowInsecureAuth");
            } else {
                System.setProperty("cups4j.allowInsecureAuth", previous);
            }
        }
    }

    @Test
    public void testSetHttpHeadersAllowsBasicAuthOverHttps() {
        TestHttpRequest request = new TestHttpRequest();
        IppHttp.setHttpHeaders(request, null, AUTH, HTTPS_URI);
        String authHeader = request.getHeader("Authorization");
        assertNotNull(authHeader);
        assertTrue(authHeader.startsWith("Basic "));
    }

    @Test
    public void testSetHttpHeadersAllowsBasicAuthOverHttpWithOptIn() {
        String previous = System.getProperty("cups4j.allowInsecureAuth");
        System.setProperty("cups4j.allowInsecureAuth", "true");
        try {
            TestHttpRequest request = new TestHttpRequest();
            IppHttp.setHttpHeaders(request, null, AUTH, HTTP_URI);
            String authHeader = request.getHeader("Authorization");
            assertNotNull(authHeader);
            assertTrue(authHeader.startsWith("Basic "));
        } finally {
            if (previous == null) {
                System.clearProperty("cups4j.allowInsecureAuth");
            } else {
                System.setProperty("cups4j.allowInsecureAuth", previous);
            }
        }
    }

    @Test
    public void testSetHttpHeadersAllowsHttpWithoutCredentials() {
        TestHttpRequest request = new TestHttpRequest();
        IppHttp.setHttpHeaders(request, null, null, HTTP_URI);
        assertNull(request.getHeader("Authorization"));
    }

    @Test
    public void testSetHttpHeadersAllowsHttpWithBlankCredentials() {
        TestHttpRequest request = new TestHttpRequest();
        CupsAuthentication blankAuth = new CupsAuthentication("", "secret");
        IppHttp.setHttpHeaders(request, null, blankAuth, HTTP_URI);
        assertNull(request.getHeader("Authorization"));
    }

    @Test
    public void testSetHttpHeadersRejectsNonHttpScheme() {
        TestHttpRequest request = new TestHttpRequest();
        assertThrows(IllegalArgumentException.class, () -> IppHttp.setHttpHeaders(request, null, AUTH,
                URI.create("ftp://localhost:631/printers/test")));
    }

    @Test
    public void testSetHttpHeadersWithNullUriKeepsBasicAuth() {
        TestHttpRequest request = new TestHttpRequest();
        IppHttp.setHttpHeaders(request, null, AUTH, null);
        String authHeader = request.getHeader("Authorization");
        assertNotNull(authHeader);
        assertTrue(authHeader.startsWith("Basic "));
    }

    private static final class TestHttpRequest implements IppRequest {

        private final Map<String, List<String>> headers = new HashMap<>();

        @Override
        public void addHeader(String name, String value) {
            headers.computeIfAbsent(name, k -> new ArrayList<>()).add(value);
        }

        @Override
        public void setHeader(String name, String value) {
            headers.put(name, new ArrayList<>(Collections.singletonList(value)));
        }

        @Override
        public void setEntity(java.io.InputStream content, String contentType) {
            throw new UnsupportedOperationException("not implemented");
        }

        String getHeader(String name) {
            List<String> values = headers.get(name);
            return (values != null && !values.isEmpty()) ? values.get(0) : null;
        }

    }

}
