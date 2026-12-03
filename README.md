[![License](https://img.shields.io/badge/License-GNU%20LGPL-blue.svg)](https://github.com/harwey/cups4j/blob/master/LICENSE)
[![Maven Central Version](https://img.shields.io/maven-central/v/org.cups4j/cups4j)](https://central.sonatype.com/artifact/org.cups4j/cups4j)
# Cups4j

``Cups4j`` — the Java printing library for CUPS.

## Table of Contents

* [cups4j](#cups4j)
* [Importing](#importing)
* [Usage](#usage)
  * [Basic usage](#basic-usage)
  * [Connect to custom host](#connect-to-custom-host)
  * [Get specific printer by URL](#get-specific-printer-by-url)
  * [Add and delete printers](#add-and-delete-printers)
  * [Add extra PrintJob attributes](#add-extra-printjob-attributes)
* [Security](#security)
* [More Infos](#more-infos)
* [License](LICENSE)

## Importing

This library is available on the Maven Central repository, [here](https://mvnrepository.com/artifact/org.cups4j/cups4j).  
To import and use **cups4j** in your project, add the following dependency in your `pom.xml` file:

```maven-pom
<dependency>
    <groupId>org.cups4j</groupId>
    <artifactId>cups4j</artifactId>
    <version>0.8.4</version>
</dependency>
```

## Usage

### Basic usage
```java
CupsClient cupsClient = new CupsClient();
CupsPrinter cupsPrinter = cupsClient.getDefaultPrinter();
InputStream inputStream = new FileInputStream("test-file.pdf");
PrintJob printJob = new PrintJob.Builder(inputStream).build();
PrintRequestResult printRequestResult = cupsPrinter.print(printJob);
```

### Connect to custom host
```java
CupsClient cupsClient = new CupsClient(URI.create("https://cups.example.com:631"));
```

Use `https://` whenever possible. The scheme of the client URI is
preserved by all operations, including `cancelJob(..)`, `holdJob(..)`,
`releaseJob(..)` and `moveJob(..)`. The `ipp://` and `ipps://` schemes are used
for printer URIs inside IPP attributes, not for the `CupsClient` base URI.

A base URI can also be built explicitly with validation:

```java
URI cupsURI = CupsClient.toURI("https", "cups.example.com", 631);
CupsClient cupsClient = new CupsClient(cupsURI);
```

### Get specific printer by URL
```java
URI printerURL = new URI("http://127.0.0.1:631/printers/printer-name");
CupsPrinter cupsPrinter = cupsClient.getPrinter(printerURL);
```

### Add extra PrintJob attributes
```java
PrintJob printJob = new PrintJob.Builder(bytes)
                                .jobName("job-name")
                                .userName("user-name")
                                .copies(2)
                                .pageRanges("1-3")
                                .duplex(false)
                                .portrait(false)
                                .color(true)
                                .pageFormat("iso-a4")
                                .resolution("300dpi")
                                .numberUp(4)                         // 4 documents per sheet
                                .numberUpLayout(NumberUpLayout.TBRL) // top to bottom, right to left
                                // extra PrintJob attributes
                                .attribute("compression", "none")
                                .attribute("job-attributes", "print-quality:enum:3#fit-to-page:boolean:true#sheet-collate:keyword:collated")
                                .attribute("media-col", "media-source:keyword:tray-2")
                                .build();
```

### Add and delete printers
Adding and deleting printers requires CUPS administrator credentials:
```java
CupsClient cupsClient = new CupsClient(URI.create("https://cups.example.com:631"), "admin",
        new CupsAuthentication("admin", "secret"));

// add a network printer as raw queue
cupsClient.addPrinter("printer-1", URI.create("ipp://192.168.1.50:631/ipp/print"),
        "Network printer 1st floor", "1st floor");

// add a printer with extra CUPS attributes, e.g. the IPP Everywhere driver
Map<String, String> attributes = new HashMap<>();
attributes.put("ppd-name", "everywhere");
attributes.put("printer-is-shared", "true");
cupsClient.addPrinter("printer-2", URI.create("ipp://192.168.1.51:631/ipp/print"),
        attributes);

// modify and delete a printer
cupsClient.addPrinter("printer-1", URI.create("ipp://192.168.1.52:631/ipp/print"),
        "Network printer 2nd floor", "2nd floor");
cupsClient.deletePrinter("printer-1");
```

## Security

**Use HTTPS.** `https://` is the recommended transport for the `CupsClient` URI.
The scheme of the client URI is preserved for every request, so an HTTPS client
does not silently fall back to plain HTTP. Constructors that take a host and
port create an `http://` URI; pass a `URI` to the `CupsClient` constructor to
use HTTPS.

**Basic authentication over plain HTTP is disabled by default.** If credentials
are configured and a request uses `http://` (or `ipp://`), cups4j throws an
`IllegalStateException` before any credentials are sent. This prevents user
names and passwords from being transmitted in clear text. For a trusted
environment, e.g. a local test server, you can opt in explicitly:

```bash
java -Dcups4j.allowInsecureAuth=true ...
```

or in code before the first request:

```java
System.setProperty("cups4j.allowInsecureAuth", "true");
```

**Host and port are validated.** `CupsClient.toURI(..)` accepts only `http` and
`https`, rejects user info and path, query or fragment characters in the host,
and rejects ports outside `0..65535`. IPv6 literals such as `::1` are supported.

## More Infos

* Changelog: [CHANGELOG](CHANGELOG.md)
* RFCs Internet Printing Protocol: 
  * [RFC 8010](https://tools.ietf.org/html/rfc8010) (Encoding and Transport), [RFC 8011](https://tools.ietf.org/html/rfc8011) (Model and Semantics)
  * URL Scheme: [RFC 3510](https://tools.ietf.org/html/3510) (IPP), [RFC 7472](https://tools.ietf.org/html/rfc7472) (IPP over HTTPS)