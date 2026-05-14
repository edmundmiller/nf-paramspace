# Recipes

Copy-paste patterns for common sweeps. See [paramspace.md](paramspace.md) for the full reference.

## Sweep one process over a grid

```nextflow
include { product } from 'plugin/nf-paramspace'

process SIMULATE {
    publishDir "results/${row.wildcard}", mode: 'copy'
    input:  val row
    output: path 'sim.csv'
    script: "simulate.py --alpha ${row.alpha} --beta ${row.beta} -o sim.csv"
}

workflow {
    SIMULATE(product(alpha: [0.5, 1.0, 2.0], beta: [0.1, 0.2]).toChannel())
}
```

## Load a sweep from CSV

`params.csv`:

```csv
alpha,beta,seed
0.5,0.1,1
1.0,0.2,2
2.0,0.3,3
```

```nextflow
include { fromParamspace } from 'plugin/nf-paramspace'

workflow {
    fromParamspace('params.csv').toChannel()
        | SIMULATE
}
```

CSV values are strings. Cast where needed:

```nextflow
process SIMULATE {
    input: val row
    script: "simulate.py --alpha ${row.alpha as Double}"
}
```

## Filter rows before dispatching

```nextflow
def grid = product(alpha: [0.0, 1.0, 2.0], beta: [0.1, 0.2])
def hot  = grid.filter { (it.alpha as Double) > 1.0 }

hot.toChannel() | SIMULATE
```

## Keep extra columns out of the path

```nextflow
def grid = product(alpha: [1, 2], beta: [3, 4], seed: [99, 100])

grid.select('alpha', 'beta').toChannel()    // wildcard = alpha~…/beta~…
    .view { "${it.wildcard} seed=${it.seed}" }
```

`seed` stays readable on the row; it just doesn't appear in `row.wildcard`.

## Cross a sweep with another channel

```nextflow
def samples = Channel.fromPath('data/*.fastq.gz')
def grid    = product(threshold: [0.1, 0.5, 0.9]).toChannel()

samples
    .combine(grid)
    .view { sample, row -> "${sample.name} × ${row.wildcard}" }
    | ANALYZE
```

`combine` emits every (sample, row) pair; use `row.wildcard` in `ANALYZE`'s `publishDir` to nest outputs per parameter set.

## Use `=` separator instead of `~`

```nextflow
product(alpha: [1.0], beta: [2.0])
    .withSeparator('=')
    .toChannel()
    .view { it.wildcard }
// → alpha=1.0/beta=2.0
```

## CSV already has a `wildcard` column

```nextflow
fromParamspace([wildcardField: 'path'], 'params.csv').toChannel()
    .view { "data wildcard=${it.wildcard}, rendered path=${it.path}" }
```

## Headerless TSV grid

`grid.tsv`:

```
0.5	0.1
1.0	0.2
```

```nextflow
fromParamspace([header: false], 'grid.tsv').toChannel()
    .view { "${it.c0} ${it.c1}" }
```

Columns auto-named `c0`, `c1`, … .

## Large sweeps

```nextflow
product(a: 1..100, b: 1..100, c: 1..100)   // 1,000,000 rows
```

Plugin logs `WARN nf-paramspace: product(a, b, c) produced 1000000 rows (>10000); sweep size may swamp the scheduler`. No refusal — your scheduler, your call. Consider `filter` to prune, or load a hand-curated CSV instead.

## Iterate rows synchronously (debugging)

`Paramspace` is `Iterable`, so you can introspect outside of a channel:

```nextflow
def ps = product(alpha: [1, 2], beta: [3, 4])
ps.each { row -> println "${row.wildcard}: ${row.toMap()}" }
println "columns: ${ps.columns()}"
println "size:    ${ps.size()}"
```

Handy in `workflow { }` for sanity-checking; in production, prefer `.toChannel()`.
