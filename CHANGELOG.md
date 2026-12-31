# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).


## [Unreleased]

### Fixed

- `getPrinters()` marks the CUPS server's default printer when the server
  reports the `printer-type` attribute
  ([issue #57](https://github.com/harwey/cups4j/issues/57))
- `PrinterStateEnum` uses the IPP-compliant name `processing` for state 4
  ([issue #102](https://github.com/harwey/cups4j/issues/102))

### CHANGED

- `PrinterStateEnum.PRINTING` is deprecated in favor of `PROCESSING`; `switch`
  case labels must be updated to `PROCESSING` when recompiling
  ([issue #102](https://github.com/harwey/cups4j/issues/102))


## [0.8.4] (29-Dec-2026)

### Fixed

- `getJobs(..)` returns the creation and completion time of a job, because
  `time-at-creation` and `time-at-completed` are now requested and evaluated
  ([issue #67](https://github.com/harwey/cups4j/issues/67))
- printer resolution can be set in DPI or DPCM, e.g. "300dpi"
  ([issue #47](https://github.com/harwey/cups4j/issues/47))
- printer names are now validated centrally when the printer URI is built and
  are correctly percent-encoded
  ([issue #68](https://github.com/harwey/cups4j/issues/68))
- `getPrinterOnCurrentHost(..)` rejects unsafe paths (traversal, absolute URLs,
  query or fragment)
  ([issue #68](https://github.com/harwey/cups4j/issues/68))

### Added

- `addPrinter(..)` and `deletePrinter(..)` added to `CupsClient` to add, modify and delete
  printers on a CUPS server
  ([issue #68](https://github.com/harwey/cups4j/issues/68))
- new operations `CupsAddModifyPrinterOperation` and `CupsDeletePrinterOperation` for the CUPS
  specific operations `CUPS-Add-Modify-Printer` and `CUPS-Delete-Printer`
  ([issue #68](https://github.com/harwey/cups4j/issues/68))
- SBOM generation
  ([issue #101](https://github.com/harwey/cups4j/issues/101))
- automatic retry mechanism added if connection fails
  ([issue #70](https://github.com/harwey/cups4j/issues/70))
- `getPrintJobAttributes(URI, int, CupsAuthentication)` added to `IppGetJobAttributesOperation` as
  convenient alternative for `getPrintJobAttributes(URI, String, int, CupsAuthentication)` if the
  IPP requesting user is the user of the credentials
- `numberUp(int)` and `numberUpLayout(NumberUpLayout)` added to `PrintJob.Builder` for N-up printing
  ([issue #58](https://github.com/harwey/cups4j/issues/58))
- `CupsClient.toURI(String scheme, String host, int port)` to build a validated
  CUPS base URI
- URI based overloads for `cancelJob(..)`, `holdJob(..)`, `releaseJob(..)` and
  `moveJob(..)` that keep the scheme and port of the configured CUPS URI

### Changed

- `cancelJob(..)`, `holdJob(..)`, `releaseJob(..)`, `moveJob(..)` and
  `getPrintersWithoutDefault()` keep the scheme of the configured CUPS URI
  instead of falling back to `http`
- `CupsClient.toURI(..)` validates scheme, host and port and supports IPv6
  literals
- the 426 upgrade in `IppSendDocumentOperation` rebuilds the HTTPS URI instead
  of replacing `http` in the whole URL string

### Removed

- deprecated method `getPrintJobAttributes(String, String, int, int,CupsAuthentication)` was removed in IppGetJobAttributesOperation,
  use `getPrintJobAttributes(URI, String, int, CupsAuthentication)` instead

### Security

- basic authentication over plain HTTP is rejected by default so that
  credentials are not sent in clear text. Set
  `-Dcups4j.allowInsecureAuth=true` to opt in for trusted environments.
  **Breaking change** for clients that use HTTP together with credentials.
- CUPS base URIs are validated before they are used, which prevents user info
  or path/query/fragment characters in the host from redirecting requests to a
  different server


## [0.8.3] (16-Aug-2026)

### Added

- print jobs can specify a media-source (paper tray) via the `media-col` attribute
  ([issue #21](https://github.com/harwey/cups4j/issues/21))
- `mediaSource(..)` added to `PrintJob.Builder` as suggested in [issue #12](https://github.com/harwey/cups4j/issues/12)
  and asked in [issue #69](https://github.com/harwey/cups4j/issues/69)


## [0.8.2] (02-Jun-2026)

### Changed

- Jakarta Migration
  ([PR #96](https://github.com/harwey/cups4j/pull/96))
- Apache's HttpClient replaced by buitin HttpClient of JDK 11
  ([issue #97](https://github.com/harwey/cups4j/issues/97))
- CupsPrinter.setPrinterURI(..) replaces the setPrinterURL(..) method,
  ([issue #99](https://github.com/harwey/cups4j/issues/99))
- remaining methods with URL arguments are deprecated and replaced by URI arguments

### Security

- printer name is sanitized to avoid HTTP Header Injection 


## [0.8.1] (01-May-2026)

### Changed

- at least Java 11 required
- URL parameters are now deprecated and replaced by URI parameters

### Added

- changelog added
  ([issue #81](https://github.com/harwey/cups4j/issues/81))
- testcontainers is used for unit testing
  ([PR #65](https://github.com/harwey/cups4j/pull/65), [PR #90](https://github.com/harwey/cups4j/pull/90))
- PrintJob.Builder has now an attribute method to build attributes
  (added with [issue #73](https://github.com/harwey/cups4j/issues/73))

### Fixed

- update to commons-lang3
  ([issue #94](https://github.com/harwey/cups4j/issues/94))
- fix IPP response text decoding using attributes-charset
  ([PR #93](https://github.com/harwey/cups4j/pull/93))
- the following job operations can now handle non-standard IPP ports
  - CupsMoveJobOperation
  - IppHoldJobOperation
  - IppReleaseJobOperation


## [0.8.0] (20-Mar-2026)

### Changed

- Java 8 required
- switched from simple-xml to JAXB
  ([issue #30](https://github.com/harwey/cups4j/issues/30))


### Added

- HTTPS/IPPS support added
  ([issue #45](https://github.com/harwey/cups4j/issues/45),
   [issue #76](https://github.com/harwey/cups4j/issues/76),
   [issue #79](https://github.com/harwey/cups4j/issues/79))

### Fixed

- conflict with Apache HTTP library fixed, update to `org.apache.httpcomponents.client5:httpclient5`
  ([issue #32](https://github.com/harwey/cups4j/issues/32),
   [issue #74](https://github.com/harwey/cups4j/issues/74),
   [issue #75](https://github.com/harwey/cups4j/issues/75))
- PrinterStateEnum.getState() returning null
  ([issue #52](https://github.com/harwey/cups4j/issues/52), [issue #62](https://github.com/harwey/cups4j/issues/62))
- duplex setting can be switched off
  ([issue #60](https://github.com/harwey/cups4j/issues/60))
