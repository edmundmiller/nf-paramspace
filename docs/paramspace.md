# Paramspace reference

Two factories build a `Paramspace`; chainable operators reshape it; `toChannel()` emits one `ParamspaceRow` per combination.

```nextflow
include { fromParamspace; product } from 'plugin/nf-paramspace'
```

## Factories

### `product(Map<String, List>)`

Cartesian product over named dimensions.

```nextflow
def ps = product(
    alpha: [0.0, 1.0, 2.0],
    beta:  [0.1, 0.2],
    gamma: [0.99],
)
// 3 × 2 × 1 = 6 rows
```

Dimension order is preserved → wildcard rendering uses the same order.

### `fromParamspace(path)` / `fromParamspace(opts, path)`

Load rows from disk. Format inferred from extension: `.csv`, `.tsv`, `.json`.

```nextflow
def ps = fromParamspace('params.csv')                       // header on
def ps = fromParamspace([header: false], 'grid.tsv')        // headerless → cols c0,c1,…
def ps = fromParamspace([sep: ';'], 'eu.csv')               // override delimiter
def ps = fromParamspace([separator: '='], 'params.json')    // wildcard separator
```

#### Options

| Key             | Default      | Applies to | Effect                                              |
| --------------- | ------------ | ---------- | --------------------------------------------------- |
| `header`        | `true`       | CSV / TSV  | Treat first line as column names                    |
| `sep`           | `,` or `\t`  | CSV / TSV  | Field separator                                     |
| `separator`     | `~`          | all        | Wildcard-render separator (see [Wildcards](#wildcards)) |
| `wildcardField` | `wildcard`   | all        | Name of synthetic field exposing the rendered path  |

#### File formats

**CSV / TSV** — header row by default. Headerless → columns auto-named `c0`, `c1`, … . Values are read as strings; cast in your closures if you need numbers.

```csv
alpha,beta
0.5,0.1
1.0,0.2
2.0,0.3
```

**JSON** — array of objects. Column order = first-seen order across rows. Missing keys → `null`.

```json
[
  { "alpha": 0.5, "beta": 0.1 },
  { "alpha": 1.0, "beta": 0.2 }
]
```

### Cardinality warning

Both factories warn (via `log.warn`) when output exceeds 10,000 rows. They never refuse — if you want a 50k-row sweep, you get it.

## Operators

All operators return a new `Paramspace`; the original is untouched.

### `.filter(Closure)`

```nextflow
def hot = ps.filter { it.alpha > 1.0 }
```

The closure receives a `ParamspaceRow`. Use property access (`it.alpha`) or map-style (`it['alpha']`).

### `.select(cols…)`

Restrict which columns contribute to `row.wildcard`. Data columns are untouched — only the rendered path changes.

```nextflow
def ps   = product(alpha: [1,2], beta: [3,4], seed: [99])
def core = ps.select('alpha', 'beta')        // wildcard = alpha~…/beta~…
// row.seed still readable; just not in the path
```

Throws `IllegalArgumentException` for unknown columns.

### `.withSeparator(String)`

```nextflow
def ps = product(alpha: [1.0], beta: [2.0]).withSeparator('=')
// wildcard → alpha=1.0/beta=2.0
```

### `.withWildcardField(String)`

Reassign the synthetic field if your CSV already has a column called `wildcard`:

```nextflow
def ps = fromParamspace([wildcardField: 'path'], 'params.csv')
// access via row.path; row.wildcard is now a normal data column
```

## Emitting a channel

### `.toChannel()`

Returns a Nextflow channel emitting one `ParamspaceRow` per combination.

```nextflow
ps.toChannel()
  .view { "${it.wildcard} → α=${it.alpha}" }
```

`.channel` is an alias.

## `ParamspaceRow`

The value emitted by `.toChannel()` and used in `.filter` closures.

| Access            | Returns                                              |
| ----------------- | ---------------------------------------------------- |
| `row.<col>`       | Cell value (string for CSV/TSV; native for JSON)     |
| `row['<col>']`    | Same                                                 |
| `row.wildcard`    | Rendered path (rename via `wildcardField:`)          |
| `row.toMap()`     | Plain `LinkedHashMap` copy                           |
| `row.columns()`   | Column list (rendering order)                        |

## Wildcards

`row.wildcard` is `col<sep><value>` segments joined with `/`:

```
alpha~0.5/beta~0.1/gamma~0.99
```

- Separator defaults to `~` (filesystem-safe, visually distinct from `=`). Change with `withSeparator()` or `separator:`.
- Slashes in values are replaced with `_` to keep one segment per column.
- Column order follows the factory call / `select(...)`.
- Override the field name with `wildcardField:` or `.withWildcardField(...)`.

Plug it into a publish path:

```nextflow
process SIMULATE {
    publishDir "results/${row.wildcard}", mode: 'copy'

    input:  val row
    output: path 'sim.csv'

    script: "simulate.py --alpha ${row.alpha} --beta ${row.beta} -o sim.csv"
}

workflow {
    SIMULATE(product(alpha: [1,2], beta: [3,4]).toChannel())
}
```

`results/alpha~1/beta~3/sim.csv`, `results/alpha~1/beta~4/sim.csv`, etc.

## Imports

```nextflow
include { fromParamspace; product } from 'plugin/nf-paramspace'
```

Each factory can be included individually; you don't need both.
