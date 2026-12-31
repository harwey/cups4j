package org.cups4j.operations.cups;

/*
 * Copyright (C) 2009 Harald Weyhing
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
import org.apache.commons.lang3.math.NumberUtils;
import org.cups4j.CupsAuthentication;
import org.cups4j.CupsClient;
import org.cups4j.CupsPrinter;
import org.cups4j.PrinterStateEnum;
import org.cups4j.ipp.attributes.Attribute;
import org.cups4j.ipp.attributes.AttributeGroup;
import org.cups4j.ipp.attributes.AttributeValue;
import org.cups4j.operations.IppOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CupsGetPrintersOperation extends IppOperation {

  private static final int CUPS_PRINTER_DEFAULT = 0x20000;
  private static final Logger log = LoggerFactory.getLogger(CupsGetPrintersOperation.class);

  public CupsGetPrintersOperation() {
    operationID = 0x4002;
    bufferSize = 8192;
  }

  public CupsGetPrintersOperation(int port) {
    this();
    this.ippPort = port;
  }

  public List<CupsPrinter> getPrinters(String hostname, int port, CupsAuthentication creds) throws IOException {
    return getPrinters(CupsClient.toURI(hostname, port), creds);
  }

  public List<CupsPrinter> getPrinters(URI cupsURL, CupsAuthentication creds) throws IOException {
    List<CupsPrinter> printers = new ArrayList<>();

    Map<String, String> map = new HashMap<>();
    map.put(
            "requested-attributes",
            "copies-supported page-ranges-supported printer-name printer-info printer-state printer-type printer-location printer-make-and-model printer-uri-supported media-supported media-default sides-supported sides-default orientation-requested-supported printer-resolution-supported printer printer-resolution-default number-up-default number-up-supported document-format-supported print-color-mode-supported print-color-mode-default device-uri media-source-supported");
//    map.put("requested-attributes", "all");
    this.ippPort = cupsURL.getPort();

    IppResult result = request(null, URI.create(cupsURL + "/printers"), map, creds);

    for (AttributeGroup group : result.getAttributeGroupList()) {
      if (group.getTagName().equals("printer-attributes-tag")) {
        URI printerURI = null;
        String printerLocation = null;
        String printerDescription = null;
        PrinterStateEnum printerState = null;
        int printerType = 0;
        List<String> mediaSupportedList = new ArrayList<>();
        String mediaDefault = null;
        List<String> printerResolutionSupported = new ArrayList<>();
        String printerResolutionDefault = null;
        List<String> printerColorModeSupported = new ArrayList<>();
        String printerColorModeDefault = null;
        List<String> mimeTypesSupported = new ArrayList<>();
        String sidesDefault = null;
        List<String> sidesSupported = new ArrayList<>();
        String numberUpDefault = null;
        List<String> numberUpSupported = new ArrayList<>();
        String deviceURI = null;
        String printerMakeAndModel = null;

        for (Attribute attr : group.getAttribute()) {
          if (attr.getName().equals("printer-uri-supported")) {
            printerURI = URI.create(cupsURL + URI.create(getAttributeValue(attr)).getPath());
          } else if (attr.getName().equals("printer-location")) {
            printerLocation = getAttributeValue(attr);
          } else if (attr.getName().equals("printer-info")) {
            printerDescription = getAttributeValue(attr);
          } else if (attr.getName().equals("device-uri")) {
            deviceURI = getAttributeValue(attr);
          } else if (attr.getName().equals("printer-state")) {
            String stateName = getAttributeValue(attr);
            printerState = PrinterStateEnum.fromStateName(stateName);
          } else if (attr.getName().equals("printer-type")) {
            printerType = NumberUtils.toInt(getAttributeValue(attr));
          } else if (attr.getName().equals("media-default")) {
            mediaDefault = getAttributeValue(attr);
          } else if (attr.getName().equals("media-supported")) {
            mediaSupportedList = getAttributeValues(attr);
          } else if (attr.getName().equals("number-up-default")) {
            numberUpDefault = getAttributeValue(attr);
          } else if (attr.getName().equals("number-up-supported")) {
            numberUpSupported = getAttributeValues(attr);
          } else if (attr.getName().equals("printer-resolution-default")) {
            printerResolutionDefault = getAttributeValue(attr);
          } else if (attr.getName().equals("printer-resolution-supported")) {
            printerResolutionSupported = getAttributeValues(attr);
          } else if (attr.getName().equals("print-color-mode-default")) {
            printerColorModeDefault = getAttributeValue(attr);
          } else if (attr.getName().equals("print-color-mode-supported")) {
            printerColorModeSupported = getAttributeValues(attr);
          } else if (attr.getName().equals("document-format-supported")) {
            mimeTypesSupported = getAttributeValues(attr);
          } else if (attr.getName().equals("sides-supported")) {
            sidesSupported = getAttributeValues(attr);
          } else if (attr.getName().equals("sides-default")) {
            sidesDefault = getAttributeValue(attr);
          } else if (attr.getName().equals("printer-make-and-model")){
            printerMakeAndModel = getAttributeValue(attr);
          }
        }

        CupsPrinter printer = new CupsPrinter(creds, printerURI, group.getAttribute());
        printer.setDefault((printerType & CUPS_PRINTER_DEFAULT) != 0);
        printer.setState(printerState);
        if (printerState != null) {
          printer.setPrinterState(printerState.getStateName());
        }
        printer.setLocation(printerLocation);
        printer.setDescription(printerDescription);
        printer.setDeviceUri(deviceURI);
        printer.setMediaDefault(mediaDefault);
        printer.setMediaSupported(mediaSupportedList);
        printer.setResolutionDefault(printerResolutionDefault);
        printer.setResolutionSupported(printerResolutionSupported);
        printer.setColorModeDefault(printerColorModeDefault);
        printer.setColorModeSupported(printerColorModeSupported);
        printer.setMimeTypesSupported(mimeTypesSupported);
        printer.setSidesDefault(sidesDefault);
        printer.setSidesSupported(sidesSupported);
        printer.setNumberUpDefault(numberUpDefault);
        printer.setNumberUpSupported(numberUpSupported);
        printer.setDeviceURI(deviceURI);
        printer.setMakeAndModel(printerMakeAndModel);

        printers.add(printer);
      } else {
        log.debug("Group {} is ignored.", group);
      }
    }

    return printers;
  }

  public static List<String> getAttributeValues(Attribute attr) {
    List<String> values = new ArrayList<String>();
    if (attr.getAttributeValue() != null && attr.getAttributeValue().size() > 0) {
      for (AttributeValue value : attr.getAttributeValue()) {
        values.add(value.getValue());
      }
    }
    return values;
  }

  @Override
  protected String getAttributeValue(Attribute attr) {
    String result = null;
    if (attr.getAttributeValue() != null && attr.getAttributeValue().size() > 0) {
      result = attr.getAttributeValue().get(0).getValue();
    }
    return result;
  }
}
