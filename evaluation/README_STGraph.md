# The figures of the evaluation (`STGraph.ipynb`)

`STGraph.ipynb` draws the figures of the article and of the review letter from the merged results of the evaluation
(`results/merged/`). It reads no other data and does not rerun anything.

## Running it

From the folder `evaluation` (or any folder of the repository: the notebook looks for the repository root, the first
folder with `settings.gradle.kts`), with Python > 3.12, a Jupyter kernel and the dependencies of `requirements.txt`
(the devcontainer of `evaluation/.devcontainer/` has them):

```bash
pip install -r evaluation/requirements.txt
jupyter nbconvert --to notebook --execute --inplace evaluation/STGraph.ipynb   # or "Run all" in Jupyter
```

The charts use Times New Roman (otherwise the first available of Nimbus Roman, Liberation Serif, STIXGeneral), as the
paper, and a sans-serif font for the dataset names (`\textsf` in the paper).

## Input

| File | Content |
|------|---------|
| `results/merged/ingestion_statistics.csv` | One row per ingestion: `model` (the system, with the label of the run, e.g., `graphix_1CPU`), `dataset`, `datasetSize`, `configuration`, `threads`, `numMachines`, `elapsedTime` and `indexTime` (ms), `storage` |
| `results/merged/query_statistics.csv` | One row per query run: as above, plus `queryid`, `queryMode` (`NAIVE`, `OPTIMIZED`), `iteration`, `querySelectivity`, `cardinality` |
| `results/merged/storage_statistics.csv` | The size of the stored data of each system (`collect_results.sh -s`), in MB |

`results/merged/` is written by `evaluation/collect_results.sh` (the runs of every machine) and holds the scale-out
runs of `results/scaleout/` (models `<system>_scaleout`). The `configuration` column tells the runs apart:

| `configuration` | Runs | In the charts |
|-----------------|------|---------------|
| `conf` | every system limited to one core (`cpus: 1`, the least parallelism it allows); STGraph with 1 thread | 1 core |
| `conf-free` | every system without CPU or memory limits (its default configuration); STGraph with 16 threads | unconstrained |
| `stgraphRuns` | the runs of STGraph alone (`stgraphRuns` of `test_config.yml`): query modes, threads, machines | the charts of STGraph alone |

## What the notebook does

| Cells | Content |
|-------|---------|
| Merging evaluation systems results | Loads the CSV files; fills the configuration of the old runs (from the machine); one id per query in every system (Q1, Q2, ...); for PeMS, only the queries Q1, Q2, Q3, Q5, Q8, Q9, renamed Q1-Q6 (the workload of the paper) |
| Generating figures | Helpers (LaTeX tables, cleaning) and the style of the older figures |
| Comparison with the competitors | The definitions of the charts (`stgraph_table`) and the tables of the comparison: median time per configuration, system, dataset and size (ingestion, storage) or query, with the predictions of Large (below) |
| Comparison: ingestion and storage | The ingestion and storage charts |
| Scale-out | The scale-out runs of STGraph and Graphix on 1, 2 and 4 machines, also as LaTeX tables |
| Comparison: queries | The query charts (single machine and scale-out) |
| STGraph alone | The charts of the query modes, threads and machines |

Choices made on the data:

- the time of a run is `elapsedTime`; for the ingestion, without `indexTime` (the indexes built after the ingestion,
  `include_index_time = False`);
- every value is the median of its runs; the competitors run single-threaded, STGraph with the threads of its
  configuration (1 or 16);
- the comparison is on the Large size; a system that did not complete Large is predicted, linearly in the number of
  events, from its median times on Small and Medium (`predict_large`); the captions list the predicted cells;
- AGTS and Neo4j stream the events one at a time only on Small: from Medium on they are bulk loaded (`COPY`,
  `neo4j-admin import`), so their ingestion is in the comparison only on Small, and their bulk loads in a chart of
  their own (`table_bulk_full.pdf`);
- HyGraph runs only unconstrained (in memory, no 1-core configuration).

## Output

The charts are written to `evaluation/figures/merged/comparison/` (PDF):

| File | Figure | Content |
|------|--------|---------|
| `table_modes.pdf` | Paper: pushdown | QueryTS (baseline) vs QueryTSOpt, 1 machine, 1 thread, every size (QueryTS up to Medium) |
| `table_threads.pdf` | Paper: threads | QueryTSOpt with 1 (baseline), 8 and 16 threads, 1 machine, the largest size of each dataset |
| `table_machines.pdf` | Paper: machines | QueryTSOpt on 1 (baseline), 2 and 4 machines, 16 threads, the largest size of each dataset |
| `table_ingestion.pdf` | Paper: ingestion | The systems against STGraph (baseline), unconstrained, Large |
| `table_storage.pdf` | Paper: storage | The systems against STGraph (baseline), Large |
| `table_queries.pdf` | Paper: querying | The systems against STGraph (baseline), unconstrained, Large |
| `table_scaleout.pdf`, `table_scaleout_pems.pdf` | Paper: scale-out | STGraph (baseline) and Graphix on 2 and 4 machines, Large: MIV and SB, PeMS (side by side in the paper) |
| `table_ingestion_storage_full.pdf` | Review letter | Ingestion (1 core and unconstrained) and storage, every size |
| `table_bulk_full.pdf` | Review letter | The bulk loads of AGTS and Neo4j (Medium, Large) against the ingestion of STGraph |
| `table_queries_full.pdf` | Review letter | Querying, 1 core and unconstrained, Large |

The other files of `evaluation/figures/` are outputs of earlier versions of the notebook (and of the archives of
`results/paper/` and `results/rebuttal/`).

## How to read a chart

Every chart is a table:

- **rows**: the queries (Q1, Q2, ...), stacked by dataset (a block per dataset, its name and size on the left, e.g.,
  "PeMS (L)"); in the ingestion and storage charts, the datasets;
- **columns**: grouped by the variable of the chart (size, threads, machines, configuration, ...), the header on top;
  in each group, the first column is the **baseline** (STGraph in the comparison, QueryTS, 1 thread, 1 machine);
  black lines separate the groups (light gray lines: the sizes of the query modes);
- **cell**: the time (s; storage: MB) and, below it, the ratio with the baseline of its group: the speedup
  (time of the baseline / time) in the charts of STGraph alone, the competitor time / STGraph time (and storage /
  STGraph storage) in the comparison, so that a value > 1 is always in favor of STGraph (or of QueryTSOpt, more
  threads, more machines);
- **color**: red if the cell is faster (or smaller) than its baseline, blue if slower, gray if the same (ratio between
  0.99 and 1.01); two times that show the same value (e.g., both 0.01 s, the resolution of the timer) are the same
  (×1.00);
- **bold**: the fastest value of each group (never a predicted value);
- **hatched**: a missing value (a system or a size not run), or a "Med." cell with no ratio (the baselines);
- **Med.**: the last row of each block, the median of the ratios of its column; with an even number of rows, the
  mean of the two middle values, so it need not be one of the cells.

Numbers: three significant digits, a comma every three digits, no exponent; times below 0.01 s are shown as 0.01.
The sizes are Small (S), Medium (M), Large (L) and Extra Large (XL), as in the paper.
