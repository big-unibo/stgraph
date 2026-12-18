# The charts of the evaluation (`plot.ipynb`)

`plot.ipynb` draws the charts of the article and of the review letter from one file, `results/plot.csv`: one row per
cell of the charts. It reads nothing else and reruns nothing.

`results/plot.csv` is written by `etl.ipynb` (not in the repository) from the merged results of the evaluation
(`results/merged/`): it cleans the runs, takes their medians, predicts the Large size of the systems that did not
complete it, and selects the runs of every chart.

## Running it

From any folder of the repository (the notebook looks for the repository root, the first folder with
`settings.gradle.kts`), with Python > 3.12, a Jupyter kernel and the dependencies of `requirements.txt` (the
devcontainer of `evaluation/.devcontainer/` has them):

```bash
pip install -r evaluation/requirements.txt
jupyter nbconvert --to notebook --execute --inplace evaluation/plot.ipynb   # or "Run all" in Jupyter
```

The charts use Times New Roman (otherwise the first available of Nimbus Roman, Liberation Serif, STIXGeneral), as the
paper, and a sans-serif font for the dataset names (`\textsf` in the paper).

## Input: `results/plot.csv`

| Column | Content |
|--------|---------|
| `experiment` | `ingestion`, `storage`, `query` (the comparison with the competitors), `bulk` (the bulk loads of AGTS and Neo4j), `scaleout` (STGraph and Graphix on 1, 2 and 4 machines), `stgraph` (STGraph alone: query modes, threads, machines) |
| `configuration` | `conf` (every system limited to one core, STGraph with 1 thread: "1 core") or `conf-free` (no CPU or memory limit, STGraph with 16 threads: "unconstrained"); empty for `scaleout` and `stgraph` |
| `system` | STGraph, AGTS, AeonG, Graphix, HyGraph, Neo4j |
| `mode` | `NAIVE` (ExpandTS) or `OPTIMIZED` (ExpandTSOpt), for `stgraph` |
| `threads`, `machines` | for `stgraph` (and `machines` for `scaleout`) |
| `dataset` | `mimic` (MIV), `smartbench` (SB), `pems` (PeMS) |
| `size` | S, M, L, XL |
| `queryid` | Q1, Q2, ... (empty for `ingestion`, `storage`, `bulk`) |
| `value` | the median time of the runs of the cell (s; `storage`: MB) |
| `predicted` | whether `value` is predicted (the Large size of a system that did not complete it) |

How `etl.ipynb` computes it:

- the time of a run is `elapsedTime`; for the ingestion, without `indexTime` (the indexes built after the ingestion);
- the competitors run single-threaded, STGraph with the threads of its configuration (1 or 16);
- a system that did not complete Large is predicted, linearly in the number of events, from its median times on
  Small and Medium; the captions of the paper list the predicted cells;
- AGTS and Neo4j stream the events one at a time only on Small: from Medium on they are bulk loaded (`COPY`,
  `neo4j-admin import`), so their `ingestion` is only on Small, and their bulk loads are the experiment `bulk`;
- HyGraph runs only unconstrained (in memory, no 1-core configuration);
- PeMS: only the queries Q1, Q2, Q3, Q5, Q8, Q9 of the runs, renamed Q1-Q6 (the workload of the paper);
- `scaleout`: Graphix from its scale-out runs (`results/scaleout/`), STGraph from its scale-out runs where available,
  otherwise from its runs of the tests (16 threads), on Large.

## Output

The charts of the paper are written to `evaluation/figures/paper/` (PDF, tracked), those of the review letter (`_full`) to
`evaluation/figures/review/` (not tracked):

| File | Figure | Content |
|------|--------|---------|
| `table_modes.pdf` | Paper: pushdown | ExpandTS (baseline) vs ExpandTSOpt, 1 machine, 1 thread, every size (ExpandTS up to Medium) |
| `table_threads.pdf` | Paper: threads | ExpandTSOpt with 1 (baseline), 8 and 16 threads, 1 machine, the largest size of each dataset |
| `table_machines.pdf` | Paper: machines | ExpandTSOpt on 1 (baseline), 2 and 4 machines, 16 threads, the largest size of each dataset |
| `table_ingestion.pdf` | Paper: ingestion | The systems against STGraph (baseline), unconstrained, Large |
| `table_storage.pdf` | Paper: storage | The systems against STGraph (baseline), Large |
| `table_queries.pdf` | Paper: querying | The systems against STGraph (baseline), unconstrained, Large |
| `table_scaleout.pdf`, `table_scaleout_pems.pdf` | Paper: scale-out | STGraph (baseline) and Graphix on 2 and 4 machines, Large: MIV and SB, PeMS (side by side in the paper) |
| `table_ingestion_storage_full.pdf` | Review letter | Ingestion (1 core and unconstrained) and storage, every size |
| `table_bulk_full.pdf` | Review letter | The bulk loads of AGTS and Neo4j (Medium, Large) against the ingestion of STGraph |
| `table_queries_full.pdf` | Review letter | Querying, 1 core and unconstrained, Large |

## How to read a chart

Every chart is a table:

- **rows**: the queries (Q1, Q2, ...), stacked by dataset (a block per dataset, its name and size on the left, e.g.,
  "PeMS (L)"); in the ingestion and storage charts, the datasets;
- **columns**: grouped by the variable of the chart (size, threads, machines, configuration, ...), the header on top;
  in each group, the first column is the **baseline** (STGraph in the comparison, ExpandTS, 1 thread, 1 machine);
  black lines separate the groups;
- **cell**: the time (s; storage: MB) and, after it, the ratio with the baseline of its group, e.g., 1.17 (×5.1): the
  speedup (time of the baseline / time) in the charts of STGraph alone, the competitor time / STGraph time (and
  storage / STGraph storage) in the comparison, so that a value > 1 is always in favor of STGraph (or of ExpandTSOpt,
  more threads, more machines);
- **color**: red if the cell is faster (or smaller) than its baseline, blue if slower, gray if the same (ratio between
  0.99 and 1.01); two times that show the same value (e.g., both 0.01 s) are the same (×1.0);
- **bold**: the fastest value of each group (never a predicted value);
- **hatched**: a missing value, "oot" (out of time: another column of the group has the query) or "n.a." (not
  available);
- **Med.**: the last row of each block, the median of the ratios of its column ("-" for the baselines); with an even
  number of rows, the mean of the two middle values, so it need not be one of the cells.

Numbers: the times rounded to two decimals (below 0.01 s: 0.01) before the ratios, the colors and the fastest; three
significant digits, a comma every three digits, no exponent. The sizes are Small (S), Medium (M), Large (L) and Extra
Large (XL), as in the paper.
