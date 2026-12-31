/*
 * Copyright (c) 2018-2026 by Oli B.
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
package ch.ethz.vppserver.ippclient;

import org.apache.commons.io.FileUtils;
import org.cups4j.CupsAuthentication;
import org.cups4j.CupsPrinter;
import org.cups4j.PrinterStateEnum;
import org.cups4j.ipp.attributes.Attribute;
import org.cups4j.ipp.attributes.AttributeGroup;
import org.cups4j.operations.cups.CupsGetPrintersOperation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for class {@link IppResponse}.
 *
 * @author oliver (boehm@javatux.de)
 */
public class IppResponseTest {

    private final IppResponse ippResponse = new IppResponse();

    @Test
    public void testGetResponse() throws IOException {
        IppResult ippResult = readIppResponse("IppResponse400.bin");
        String statusResponse = ippResult.getIppStatusResponse();
        assertThat(statusResponse, containsString("client-error-bad-request"));
        AttributeGroup attributeGroup =
                ippResult.getAttributeGroup("operation-attributes-tag");
        Attribute attr = attributeGroup.getAttribute("status-message");
        assertEquals("Got a printer-uri attribute but no job-id.", attr.getAttributeValue().get(0).getValue());
    }

    /**
     * The recorded response is a response with "Unauthorized" from a CUPS
     * server on a Mac with a HTTP status code 401. It should be translated
     * into a "client-error-forbidden" (0x0401) or "client-error-not-authenticated"
     * (0x0403).
     *
     * @throws IOException in case of read errors
     */
    @Test
    public void testGetResponseUnauthorized() throws IOException {
        IppResult ippResult = readIppResponse("error401.html");
        assertThat(ippResult.getIppStatusResponse(), containsString("client-error-"));
    }

    @Test
    public void testGetResponseDecodesUtf8TextAttributes() throws IOException {
        IppResult ippResult = ippResponse.getResponse(createIppResponse("utf-8", "打印机就绪", StandardCharsets.UTF_8));
        AttributeGroup attributeGroup = ippResult.getAttributeGroup("operation-attributes-tag");
        Attribute attr = attributeGroup.getAttribute("status-message");
        assertEquals("打印机就绪", attr.getAttributeValue().get(0).getValue());
    }

    @Test
    public void testGetResponseUsesDeclaredAttributesCharset() throws IOException {
        Charset latin1 = StandardCharsets.ISO_8859_1;
        IppResult ippResult = ippResponse.getResponse(createIppResponse("iso-8859-1", "Jörg", latin1));
        AttributeGroup attributeGroup = ippResult.getAttributeGroup("operation-attributes-tag");
        Attribute attr = attributeGroup.getAttribute("status-message");
        assertEquals("Jörg", attr.getAttributeValue().get(0).getValue());
    }

    @ParameterizedTest
    @CsvSource({ "3, idle, IDLE", "4, processing, PROCESSING", "5, stopped, STOPPED" })
    public void testGetResponseDecodesPrinterState(int state, String expectedName, PrinterStateEnum expectedState)
            throws IOException {
        IppResult ippResult = ippResponse.getResponse(createPrinterStateResponse(state));
        AttributeGroup attributeGroup = ippResult.getAttributeGroup("printer-attributes-tag");
        String stateName = attributeGroup.getAttribute("printer-state").getAttributeValue().get(0).getValue();
        assertEquals(expectedName, stateName);
        assertEquals(expectedState, PrinterStateEnum.fromStateName(stateName));
    }

    @Test
    public void testGetPrintersMarksOnlyTheServerDefault() throws IOException {
        class PrinterListOperation extends CupsGetPrintersOperation {
            int requests;
            List<String> requestedAttributes;

            @Override
            public IppResult request(CupsPrinter printer, URI uri, Map<String, String> map, CupsAuthentication creds)
                    throws IOException {
                requests++;
                requestedAttributes = List.of(map.get("requested-attributes").split(" "));
                return ippResponse.getResponse(createPrinterListResponse());
            }
        }

        PrinterListOperation operation = new PrinterListOperation();
        List<CupsPrinter> printers = operation.getPrinters(URI.create("https://cups.example.com:631"), null);
        assertEquals(1, operation.requests);
        assertEquals(3, printers.size());
        assertAll(
                () -> assertTrue(operation.requestedAttributes.contains("printer-type")),
                () -> assertEquals(Integer.toString(0x20008), printers.get(1).getAttribute("printer-type").getValue()),
                () -> assertFalse(printers.get(0).isDefault()),
                () -> assertTrue(printers.get(1).isDefault()),
                () -> assertFalse(printers.get(2).isDefault()));
    }

    private ByteBuffer createPrinterListResponse() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeShort(0x0101);
        out.writeShort(0x0000);
        out.writeInt(1);
        out.writeByte(0x01);
        writeTextAttribute(out, 0x47, "attributes-charset", "utf-8", StandardCharsets.US_ASCII);
        writeTextAttribute(out, 0x48, "attributes-natural-language", "en", StandardCharsets.US_ASCII);
        out.writeByte(0x04);
        writeTextAttribute(out, 0x42, "printer-name", "color", StandardCharsets.US_ASCII);
        writeEnumAttribute(out, "printer-type", 0x08);
        out.writeByte(0x04);
        writeTextAttribute(out, 0x42, "printer-name", "default-color", StandardCharsets.US_ASCII);
        writeEnumAttribute(out, "printer-type", 0x20000 | 0x08);
        out.writeByte(0x04);
        writeTextAttribute(out, 0x42, "printer-name", "no-type", StandardCharsets.US_ASCII);
        out.writeByte(0x03);
        return ByteBuffer.wrap(bytes.toByteArray());
    }

    private IppResult readIppResponse(String filename) throws IOException {
        byte[] data = FileUtils.readFileToByteArray(new File("src/test/resources/ipp", filename));
        return ippResponse.getResponse(ByteBuffer.wrap(data));
    }

    private ByteBuffer createIppResponse(String charsetName, String message, Charset messageCharset) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeByte(0x01);
        out.writeByte(0x01);
        out.writeShort(0x0000);
        out.writeInt(1);
        out.writeByte(0x01);
        writeTextAttribute(out, 0x47, "attributes-charset", charsetName, StandardCharsets.US_ASCII);
        writeTextAttribute(out, 0x48, "attributes-natural-language", "zh-cn", StandardCharsets.US_ASCII);
        writeTextAttribute(out, 0x41, "status-message", message, messageCharset);
        out.writeByte(0x03);
        out.flush();
        return ByteBuffer.wrap(bytes.toByteArray());
    }

    private ByteBuffer createPrinterStateResponse(int state) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeByte(0x01);
        out.writeByte(0x01);
        out.writeShort(0x0000);
        out.writeInt(1);
        out.writeByte(0x04);
        writeTextAttribute(out, 0x47, "attributes-charset", "utf-8", StandardCharsets.US_ASCII);
        writeTextAttribute(out, 0x48, "attributes-natural-language", "en", StandardCharsets.US_ASCII);
        writeEnumAttribute(out, "printer-state", state);
        out.writeByte(0x03);
        out.flush();
        return ByteBuffer.wrap(bytes.toByteArray());
    }

    private void writeTextAttribute(DataOutputStream out, int tag, String name, String value, Charset charset)
            throws IOException {
        byte[] nameBytes = name.getBytes(StandardCharsets.US_ASCII);
        byte[] valueBytes = value.getBytes(charset);
        out.writeByte(tag);
        out.writeShort(nameBytes.length);
        out.write(nameBytes);
        out.writeShort(valueBytes.length);
        out.write(valueBytes);
    }

    private void writeEnumAttribute(DataOutputStream out, String name, int value) throws IOException {
        byte[] nameBytes = name.getBytes(StandardCharsets.US_ASCII);
        out.writeByte(0x23);
        out.writeShort(nameBytes.length);
        out.write(nameBytes);
        out.writeShort(4);
        out.writeInt(value);
    }

}
