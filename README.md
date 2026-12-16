<p align="center"><img src="docs/assets/banner.png" alt="clojure-scripting: Clojure scripts that fetch web pages and parse their HTML" width="880"></p>

<p align="center"><strong>Clojure scripts that fetch web pages and parse their HTML</strong></p>

<p align="center"><a href="LICENSE"><img src="https://img.shields.io/github/license/conao3/clojure-scripting" alt="License"></a> <a href="https://github.com/conao3/clojure-scripting/stargazers"><img src="https://img.shields.io/github/stars/conao3/clojure-scripting?style=flat" alt="GitHub stars"></a></p>

<p align="center"><a href="#installation">Installation</a> | <a href="#usage">Usage</a> | <a href="#license">License</a></p>

<h1>clojure-scripting</h1>

## Overview

This project provides a foundation for writing Clojure scripts that fetch, parse, and extract data from web pages. It combines the power of Hickory for HTML parsing with Babashka's HTTP client for making web requests.

## Requirements

- Java 11 or later
- Clojure CLI (1.11+)

## Installation

Clone the repository:

```bash
git clone https://github.com/conao3/clojure-scripting.git
cd clojure-scripting
```

## Dependencies

| Library | Version | Purpose |
|---------|---------|---------|
| org.clojure/clojure | 1.12.8 | Core language |
| org.clj-commons/hickory | 0.7.8 | HTML parsing and manipulation |
| org.babashka/http-client | 0.4.26 | HTTP requests |

## Usage

### Extract listings from saved HTML

Parse a UTF-8 HTML file and print one EDN vector to standard output:

```bash
clojure -M:residia test/fixtures/listings.html
```

Pass `-` instead of a filename to read UTF-8 HTML from standard input.
Use `--help` for usage. Invalid arguments and unreadable inputs produce
an error on standard error and a nonzero exit status.

The same extractor works directly from a Clojure script or REPL:

```clojure
(require '[scripting.residia-scripting :as residia])

(residia/parse-listings
 "<article class='col-lg bg-white'>
    <h3>Maple House</h3><p>Renovated<br>1–3 bedrooms</p>
    <a href='/housing/maple'>Details</a>
  </article>")
;; => [{:name "Maple House", :details "Renovated 1–3 bedrooms", :href "/housing/maple"}]
```

The extractor returns elements with both `col-lg` and `bg-white` classes
in document order. It uses the first nonblank `h3`, paragraph, and anchor
`href` in each card. Missing fields are `nil`; if no cards match, the
result is `[]`. Text whitespace is normalized, and relative links stay
relative. The extractor does not fetch pages, follow links, or run scripts.

### Fetch and parse a page in your own script

Start a REPL with the project dependencies:

```bash
clj
```

Example of fetching and parsing HTML:

```clojure
(require '[hickory.core :as hickory]
         '[hickory.select :as s]
         '[babashka.http-client :as http])

;; Fetch and parse a webpage
(def page (-> "https://example.com"
              http/get
              :body
              hickory/parse
              hickory/as-hickory))

;; Select elements using CSS-like selectors
(s/select (s/tag :h1) page)
```

## Tests

```bash
clojure -M:test
```

Tests use synthetic HTML fixtures and do not make HTTP requests. Clojure CLI
may need to download dependencies on the first run if they are not cached.

## Project Structure

```
.
├── deps.edn                          # Project dependencies
├── src/scripting/
│   └── residia_scripting.clj         # HTML extractor and CLI
└── test/                             # Offline fixtures and tests
```

## License

Apache License 2.0. See [LICENSE](LICENSE) for details.
