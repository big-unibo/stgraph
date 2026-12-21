# STGraph

[![Artifact reproduction](https://github.com/big-unibo/stgraph/actions/workflows/build.yml/badge.svg)](https://github.com/big-unibo/stgraph/actions/workflows/build.yml)

STGraph is multistore for spatio-temporal graphs including time-series. Its implementation and evaluation are based on Kotlin.

## Artifact Reproduction

The paper's artifact is reproduced in two ways:

- [Reproducing The Artifact Locally](#reproducing-the-artifact-locally): `./run.sh`, the recipe of GitHub Actions (`.github/workflows/build.yml`), checks that STGraph works on compact SmartBench and MIMIC-IV inputs. It is the reference path for the VLDB artifact evaluation badge.
- [Reproducing The Results](#reproducing-the-results): `./gradlew evaluate`, the evaluation of STGraph and of its competitors.

The repository contains:

- core graph abstractions for nodes, relationships, properties, paths, labels, and time-series managers;
- in-memory, persistent in-memory, RocksDB, and AsterixDB-backed implementations;
- a Kotlin query model with temporal filtering, joins, spatial predicates, aggregation, and time-series pushdown;
- ingestion and query workloads for CI, SmartBench, MIMIC-IV, PeMS, and synthetic datasets;
- Docker deploys of AsterixDB and of the PostgreSQL of MIMIC-IV and PeMS, and the evaluation against the competitors (`evaluation/`).

## Repository Structure

```text
.
|-- build.gradle.kts                    Gradle build, Kotlin/JVM 17 toolchain, dependencies, test settings
|-- settings.gradle.kts                 Gradle project name and build scan configuration
|-- docker-compose.yaml                 Local AsterixDB and PostgreSQL services used by tests/workloads
|-- downloadDataset.sh                  SmartBench, MIMIC-IV and PeMS dataset downloader/extractor
|-- run.sh                              CI/artifact reproduction script
|-- datasets/
|   `-- init-mimic-pg.sh                PostgreSQL init script that restores a local MIMIC-IV dump
|-- evaluation/                         Evaluation against the competitors: deploys, scripts, the notebook of the figures
|-- results/                            The results of the runs (generated, not tracked; see Results)
|-- src/main/kotlin/it/unibo/graph/
|   |-- interfaces/                     Graph, element, property, path, label, TS, and TSManager APIs
|   |-- query/                          Query steps, filters, comparisons, aggregation, and execution model
|   |-- inmemory/                       In-memory graph and time-series implementations
|   |-- rocksdb/                        RocksDB-backed graph and time-series implementations
|   |-- asterixdb/                      AsterixDB HTTP client, syntax parser, TS, and TS manager
|   `-- utils/                          Constants, encoders, time ranges, ports, and shared helpers
|-- src/main/kotlin/it/unibo/stats/
|   |-- Loader.kt                       Common ingestion/statistics helpers
|   |-- Querying.kt                     Query execution/statistics helpers
|   `-- TestConfig.kt                   YAML-driven benchmark matrix configuration
|-- src/main/resources/
|   |-- labels.yaml                     Domain label definitions loaded by Label.kt
|   |-- logback.xml                     Logging configuration
|   |-- test_config.example.yml         Example benchmark matrix; copy to test_config.yml before benchmark runs
`-- src/test/kotlin/it/unibo/tests/
    |-- ci/                             Fast regression tests for graph, TS, temporal, and query behavior
    |-- evaluation/                     Evaluation against the competitors (./gradlew evaluate)
    |-- smartbench/                     SmartBench workloads and loaders (STGraph and competitors)
    |-- mimic/                          MIMIC-IV ingestion/query workloads and loaders
    |-- pems/                           PeMS ingestion/query workloads and loaders
    |-- systems/                        Connections and timed queries of the competitors (Neo4j, PGAge, Graphix)
    `-- synth/                          Synthetic ingestion/query workloads, loaders, and query definitions
```

## Requirements

- JDK 17. The Gradle Foojay resolver can provision a matching toolchain when configured locally.
- Gradle wrapper from this repository: `./gradlew` on Linux/macOS or `.\gradlew.bat` on Windows.
- Docker, when running AsterixDB-backed tests or workloads.
- A large heap for benchmark runs. The Gradle test task sets `maxHeapSize = "64g"`.

The project currently uses Kotlin `2.3.20`, JUnit 6, RocksDB JNI, JTS, Jackson, SnakeYAML, PostgreSQL, and the Neo4j Java driver.

## Build

Linux/macOS:

```bash
./gradlew build
```

Windows PowerShell:

```powershell
.\gradlew.bat build
```

The default Gradle tasks are `clean`, `build`, and `check`.

## Running Tests

Run all tests:

```bash
./gradlew test
```

Run the fast CI/regression package:

```bash
./gradlew test --tests "it.unibo.tests.ci.*"
```

Start the local AsterixDB service before tests or workloads that use the AsterixDB backend:

```bash
docker compose up -d
./gradlew
```

Useful benchmark filters:

```bash
./gradlew test --tests it.unibo.tests.smartbench.TestSmartBenchIngestion
./gradlew test --tests it.unibo.tests.smartbench.TestSmartBenchQuery
./gradlew test --tests it.unibo.tests.mimic.TestMimicIngestion
./gradlew test --tests it.unibo.tests.mimic.TestMimicQuery
./gradlew test --tests it.unibo.tests.pems.TestPemsIngestion
./gradlew test --tests it.unibo.tests.pems.TestPemsQuery
./gradlew test --tests it.unibo.tests.synth.TestSynthIngestion
./gradlew test --tests it.unibo.tests.synth.TestSynthQuery
```

`run.sh` runs the artifact reproduction sequence used by GitHub Actions (see [Reproducing The Artifact Locally](#reproducing-the-artifact-locally)).

## Configuration

Benchmark matrix execution is implemented in `src/main/kotlin/it/unibo/stats/TestConfig.kt`.

By default, benchmark helpers load:

```text
src/main/resources/test_config.yml
```

That file is intentionally local and is not present in a fresh checkout. Create it from the committed example before running benchmark workloads:

```bash
cp src/main/resources/test_config.example.yml src/main/resources/test_config.yml
```

The config defines:

- `datasets`: dataset names and sizes; for MIMIC-IV, also the PostgreSQL the ingestion reads the data from (`postgres_endpoint`, `port`, `database`, `user`, `password`; default: the one of `docker-compose.yaml`);
- `setups`: AsterixDB hosts, ports, and controller IPs;
- `volumes`, `resources`: the data folders, the CPU and memory limits and the configuration (`conf/`, `conf-free/`) of the systems of the evaluation (see [`evaluation/README.md`](evaluation/README.md));
- `defaults`: fallback modes, setups, and thread counts (and the parameters of the evaluation);
- `stgraphRuns`: the runs of STGraph alone, by its tests (`./gradlew test`): each with its `datasets`, optionally `sizes`, `modes`, `threads` and `setups` (the CI, and the experiments of STGraph: modes, threads, scale-out), by `./run.sh` (or `./gradlew test`, with AsterixDB running), on the Docker volume of AsterixDB, one for every dataset and size;
- `evaluation`: every combination of its parameters, `./gradlew evaluate` (see [Reproducing The Results](#reproducing-the-results)).

Each SmartBench query has one time window per dataset size, the same for every system (`TimeWindows` in `src/test/kotlin/it/unibo/tests/smartbench/queries`). Label metadata is loaded from `src/main/resources/labels.yaml`.

## Reproducing The Artifact Locally

`./run.sh` checks that STGraph works, as GitHub Actions does (`.github/workflows/build.yml`). On Linux (or Git Bash on Windows):

```bash
chmod +x ./gradlew *.sh
./run.sh
```

It:

1. creates `src/main/resources/test_config.yml` from `test_config.example.yml` if it is missing (SmartBench, MIMIC-IV and PeMS `xsmall`, synthetic `full`); MIMIC-IV `xsmall` reads the subjects of `mimic-iv_subjectids_tsids_short.csv`, the other sizes (`small`, `medium`, `large`: 1,692,200, 16,922,000 and all the events) those of `mimic-iv_subjectids_tsids.csv`, downloaded by the MIMIC-IV loaders if missing (also by `./gradlew evaluate`, without `run.sh`);
2. downloads, if missing, SmartBench `xsmall`, the MIMIC-IV `xsmall` dump and the PeMS `xsmall` dump (built by `evaluation/mimic_dump.sh` and `evaluation/pems_dump.sh`);
3. starts `docker-compose.yaml`: the AsterixDB of STGraph (configuration: `evaluation/architectures/stgraph/conf/cc.conf`) and the PostgreSQL of MIMIC-IV, which restores the downloaded dumps of MIMIC-IV and of PeMS in its databases `mimic-iv-xsmall` and `pems-xsmall` (named after the dump, so that the local copies of the other sizes are never built from them) on initialization (`datasets/init-mimic-pg.sh`);
4. runs `./gradlew` (`clean`, `build`, `check`): the regression tests of `it.unibo.tests.ci`, and ingestion and queries of STGraph on the synthetic dataset, SmartBench `xsmall`, MIMIC-IV `xsmall` and PeMS `xsmall`; on these sizes, the SmartBench, MIMIC-IV and PeMS queries check their cardinalities.

## Reproducing The Results

The evaluation compares STGraph with Neo4j, PGAge (PostgreSQL with TimescaleDB, PostGIS and Apache AGE), Graphix, AeonG and HyGraph on SmartBench, MIMIC-IV and PeMS. Every system runs in a container, without CPU or memory limits unless the `resources` section of `test_config.yml` sets them (the single-core comparison of the paper: `cpus: 1` and the configuration `conf/`, with the least parallelism the system allows; AeonG and HyGraph share their container with their client). One system at a time, the evaluation checks the data (SmartBench: downloaded if missing; MIMIC-IV and PeMS: their local copy, otherwise their PostgreSQL, never downloaded), starts the system, loads the data, runs the queries (each on its time window for the size) and stops the system:

```bash
./gradlew evaluate   # every combination of the evaluation section of test_config.yml
```

The results are appended to `results/dt_graph/` (see [Results](#results)). The setup of every system (versions, configuration files, data model and indexes, parallelism) and the reproduction steps are described in [`evaluation/README.md`](evaluation/README.md).

## Datasets

Datasets and graph dumps are not committed. SmartBench and the `xsmall` dumps of MIMIC-IV and PeMS are downloaded from the download server of the project when missing; the other sizes of MIMIC-IV and PeMS are read from their PostgreSQL (below).

Workloads expect local paths such as:

```text
datasets/original/
datasets/dump/
results/
```

Complete [SmartBench](https://damslabumbc.github.io/publication/vldb2-2020/) datasets should be generated with the original SmartBench generator. A simplified generation procedure containing also the generation parameters is provided in [this repository](https://github.com/ManuelePasini/smart_benchmark). To generate data, update the .env DATASET_SIZE variable to the desired size and run "docker compose up" from the project directory.

Full [MIMIC-IV](https://physionet.org/content/mimiciv/) must be obtained from the official PhysioNet page because access requires satisfying its privacy and credentialing constraints before download.

The dataset helper downloads inputs into `datasets/original/<dataset>` and extracts `.tar.gz` files:

```bash
./downloadDataset.sh smartbench xsmall.tar.gz
./downloadDataset.sh mimic xsmall.dump
./downloadDataset.sh pems xsmall.dump
```

The evaluation downloads a missing SmartBench size (`download: true`, the default); MIMIC-IV and PeMS are never downloaded: they are read from their local copy or from their PostgreSQL (below).

MIMIC-IV and PeMS are read from their PostgreSQL (`datasets.mimic` and `datasets.pems` of `test_config.yml`) once per
size, into a local copy that every later load reads instead (`datasets/original/<dataset>/cache/<size>`). To write the
copies without loading any system (e.g., on the machine that reaches the PostgreSQL, then
`evaluation/push_datasets.sh -p datasets/original/<dataset>` to the others):

```bash
./gradlew mimicCache                          # the sizes of datasets.mimic.sizes
./gradlew mimicCache --args="small"           # or the given ones (xsmall, small, medium, large)
./gradlew pemsCache                           # the sizes of datasets.pems.sizes
./gradlew pemsCache --args="small medium"     # or the given ones (xsmall, small, medium, large, full, or a number of events; extralarge: the copy of large, each hourly measurement repeated every 5 minutes)
```

Query benchmarks read graph dumps from:

```text
datasets/dump/<dataset>/<size>/
```

## Query Model

Queries are built in Kotlin with `Step`, `Filter`, `Compare`, and `Aggregate`.

The query engine supports:

- graph pattern search over node/edge paths;
- traversal between graph nodes and time-series nodes through `HasTS`;
- temporal validity with `from`/`to` ranges;
- spatial comparisons through JTS geometries;
- joins across multiple patterns;
- grouping and aggregation over graph or time-series properties;
- `NAIVE` and `OPTIMIZED` query modes, where optimized mode pushes applicable filters and aggregations into time-series access.

See `src/test/kotlin/it/unibo/tests/ci/TestKotlin.kt` for compact executable examples of the core API.

## Results

The results are not tracked. Every run of the tests and of the evaluation appends one row per ingestion and per query to
`results/dt_graph/` (`ingestion_time/ingestion_statistics.csv`, `query_time/query_statistics.csv`) on the machine that
runs it. `evaluation/collect_results.sh` copies those of every machine into `results/machines/<host>/` and merges them
into `results/merged/`; `evaluation/etl.ipynb` (not in the repository) summarizes them into `results/plot.csv`, one row
per cell of the charts, which `evaluation/plot.ipynb` plots into `evaluation/figures/`.

Generated heavyweight datasets, graph dumps, local benchmark configs, and AsterixDB runtime data should remain outside version control.
