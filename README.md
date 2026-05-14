# nf-paramspace

First-class parameter sweeps for Nextflow. Load a CSV/TSV/JSON of parameter rows (or build one inline from a cartesian product), pipe it into a channel, and get filesystem-safe per-row publish paths for free.

Inspired by Snakemake's [Paramspace](https://snakemake.readthedocs.io/en/stable/snakefiles/rules.html#parameter-space-exploration).

## Install

```groovy
// nextflow.config
plugins { id 'nf-paramspace@0.1.0' }
```

Requires Nextflow ≥ 24.10.0.

## Quick start

```nextflow
include { product } from 'plugin/nf-paramspace'

workflow {
    product(alpha: [0.5, 1.0], beta: [0.1, 0.2])
        .toChannel()
        .view { "${it.wildcard}  α=${it.alpha} β=${it.beta}" }
}
```

```
alpha~0.5/beta~0.1  α=0.5 β=0.1
alpha~0.5/beta~0.2  α=0.5 β=0.2
alpha~1.0/beta~0.1  α=1.0 β=0.1
alpha~1.0/beta~0.2  α=1.0 β=0.2
```

`row.wildcard` is the killer feature — drop it into `publishDir` and per-row outputs nest themselves.

## Load from a file

```nextflow
include { fromParamspace } from 'plugin/nf-paramspace'

fromParamspace('params.csv').toChannel() | SIMULATE
```

CSV, TSV, JSON. Format inferred from extension.

## Docs

- [docs/index.md](docs/index.md) — 30-second tour.
- [docs/paramspace.md](docs/paramspace.md) — full reference (factories, operators, file formats, wildcards).
- [docs/recipes.md](docs/recipes.md) — copy-paste patterns.
- [adr/20260514-parameter-space-exploration.md](adr/20260514-parameter-space-exploration.md) — design rationale.

## Development

```bash
make assemble          # build
make test              # Spock unit tests
make test-integration  # nf-test pipeline coverage
make install           # install to ~/.nextflow/plugins
make release           # publish to plugin registry
```

`make install` then `nextflow run <pipeline> -plugins nf-paramspace@0.1.0`.

## Publishing

1. `$HOME/.gradle/gradle.properties` needs `npr.apiKey=<your token>` (Nextflow Plugin Registry).
2. `make release`.

> The Nextflow Plugin Registry is preview tech. Contact info@nextflow.io for access.

## License

Apache 2.0 — see [COPYING](COPYING).
