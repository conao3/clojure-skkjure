<p align="center"><img src="docs/assets/banner.png" alt="skkjure: An SKK Japanese input server for editors, written in Clojure" width="880"></p>

<p align="center"><strong>An SKK Japanese input server for editors, written in Clojure</strong></p>

<p align="center"><a href="LICENSE"><img src="https://img.shields.io/github/license/conao3/clojure-skkjure" alt="License"></a> <a href="https://github.com/conao3/clojure-skkjure/stargazers"><img src="https://img.shields.io/github/stars/conao3/clojure-skkjure?style=flat" alt="GitHub stars"></a></p>

<p align="center"><a href="#installation">Installation</a> | <a href="#usage">Usage</a> | <a href="#development">Development</a> | <a href="#license">License</a></p>

<h1>skkjure</h1>

An SKK (Simple Kana to Kanji conversion) server implementation written in Clojure.

## Overview

skkjure loads local SKK dictionaries and serves candidate lookups and reading completions over JSON-RPC on stdio. It uses LSP-style message framing, but does not implement LSP or the traditional SKK TCP protocol. An editor integration needs to use the methods below.

## Requirements

- Java 11 or later
- Clojure 1.12.0 or later

## Installation

Clone the repository:

```bash
git clone https://github.com/conao3/clojure-skkjure.git
cd clojure-skkjure
```

## Usage

### Running the Server

Start the server with one or more local dictionary files, in priority order:

```bash
clj -M -m skkjure.skkjure serve --dictionary ./personal.jisyo --dictionary ./SKK-JISYO
```

Dictionaries use the flat SKK-JISYO format: one reading followed by slash-delimited candidates per line. Blank lines and lines beginning with `;` are ignored. For example:

```text
;; okuri-nasi entries.
かな /仮名;Japanese syllabary/カナ/
かない /家内/
```

Files are read once at startup. The default encoding is UTF-8; pass `--encoding EUC-JP` if your files are EUC-JP. All files in a run use the same encoding. Invalid rows or unreadable files stop startup with the offending file identified. With no dictionary flags, `serve` starts with an empty dictionary.

### JSON-RPC methods

Send UTF-8 JSON bodies preceded by `Content-Length: <byte count>\r\n\r\n`. Stdout contains only response frames; diagnostics go to stderr. Read outstanding responses before closing stdin to end the session.

- `skk/lookup` takes `{"key":"かな"}` and returns a result such as `{"candidates":["仮名;Japanese syllabary","カナ"]}`. A missing reading returns an empty array. Candidates keep their file and row order, with exact duplicates removed. Candidate tokens, including annotations and escaped SKK expressions, are returned as text and never evaluated.
- `skk/complete` takes `{"prefix":"かな","limit":2}` and returns a result such as `{"keys":["かな","かない"]}`. Readings are unique and lexicographically ordered. The optional limit defaults to 20 and must be an integer from 1 to 100.

A key or prefix must be a nonempty string without whitespace. Invalid parameters return JSON-RPC error `-32602`.

### Building an Uberjar

Create a standalone JAR file:

```bash
clj -T:build uber
```

Run the built JAR:

```bash
java -jar target/skkjure-standalone.jar serve --dictionary ./SKK-JISYO
```

### Available Commands

| Command | Description |
|---------|-------------|
| `serve` | Start the SKK server |
| `help`  | Display available commands |

## Development

### Running Tests

```bash
clj -M:dev:test
```

### Starting a REPL

```bash
clj -M:dev:repl
```

## Project Structure

```
src/
  skkjure/
    core.clj        # Component system and lifecycle management
    dictionary.clj  # Local dictionary loading and reading index
    serve.clj       # JSON-RPC request handling
    skkjure.clj     # CLI entry point and command handling
```

## Dependencies

- [jsonrpc4clj](https://github.com/clojure-lsp/jsonrpc4clj) - JSON-RPC transport and request dispatch
- [component](https://github.com/stuartsierra/component) - Lifecycle management
- [http-kit](https://github.com/http-kit/http-kit) - HTTP client/server library

## License

Apache License 2.0
