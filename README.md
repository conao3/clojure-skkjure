<p align="center"><img src="docs/assets/banner.png" alt="skkjure: An SKK Japanese input server for editors, written in Clojure" width="880"></p>
<p align="center"><strong>An SKK Japanese input server for editors, written in Clojure</strong></p>
<p align="center"><a href="LICENSE"><img src="https://img.shields.io/github/license/conao3/clojure-skkjure" alt="License"></a> <a href="https://github.com/conao3/clojure-skkjure/stargazers"><img src="https://img.shields.io/github/stars/conao3/clojure-skkjure?style=flat" alt="GitHub stars"></a></p>
<p align="center"><a href="#quick-start">Quick Start</a> | <a href="#example">Example</a> | <a href="#capabilities">Capabilities</a> | <a href="#development">Development</a> | <a href="#license">License</a></p>

Editor plugins that query SKK dictionaries directly have to reimplement dictionary parsing, encoding handling, and prefix completion in each host language. `skkjure` is a standalone SKK dictionary server in Clojure that loads SKK-JISYO files at startup and answers lookup and completion requests via JSON-RPC over stdio.

## Quick Start

Clone the repository and start the server pointing at an SKK-JISYO dictionary file:

```bash
git clone https://github.com/conao3/clojure-skkjure.git
cd clojure-skkjure

# Run with a UTF-8 dictionary
clj -M -m skkjure.skkjure serve --dictionary SKK-JISYO.L

# Or specify EUC-JP encoding
clj -M -m skkjure.skkjure serve --dictionary SKK-JISYO.L --encoding EUC-JP
```

Build a standalone uberjar or a GraalVM native binary:

```bash
make uber    # builds target/skkjure-standalone.jar
make native  # builds a GraalVM native executable
```

## Example

`skkjure` uses `Content-Length` framed JSON-RPC messages over stdio supporting `skk/lookup` and `skk/complete`:

```text
Content-Length: 76

{"jsonrpc":"2.0","id":1,"method":"skk/lookup","params":{"reading":"かんじ"}}
```

```json
{"jsonrpc":"2.0","id":1,"result":{"candidates":["漢字","感じ","幹事"]}}
```

## Capabilities

- **JSON-RPC over stdio**: Uses standard `Content-Length` framing for editor and subprocess integration.
- **Lookup and completion**: Provides `skk/lookup` for exact readings and `skk/complete` for prefix matches.
- **Dictionary encodings**: Loads flat SKK-JISYO files in UTF-8 by default or EUC-JP via `--encoding EUC-JP`.
- **Flexible packaging**: Runs via Clojure CLI, standalone uberjar (`make uber`), or GraalVM native image (`make native`).

## Development

Run the test suite with:

```bash
clj -M:dev:test
```

## License

Apache-2.0. See [LICENSE](LICENSE) for details. Copyright (c) conao3.
