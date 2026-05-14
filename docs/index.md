# nf-paramspace

First-class parameter sweeps for Nextflow. Load a CSV/TSV/JSON of parameter rows (or build one inline from a cartesian product), pipe it into a channel, and get filesystem-safe per-row publish paths for free.

Inspired by Snakemake's [`Paramspace`](https://snakemake.readthedocs.io/en/stable/snakefiles/rules.html#parameter-space-exploration).

## Install

`nextflow.config`:

```groovy
plugins {
    id 'nf-paramspace@0.1.0'
}
```

## 30-second tour

```nextflow
include { product } from 'plugin/nf-paramspace'

workflow {
    def ps = product(alpha: [0.5, 1.0], beta: [0.1, 0.2])

    ps.toChannel().view { row ->
        "alpha=${row.alpha} beta=${row.beta} → ${row.wildcard}"
    }
}
```

Output:

```
alpha=0.5 beta=0.1 → alpha~0.5/beta~0.1
alpha=0.5 beta=0.2 → alpha~0.5/beta~0.2
alpha=1.0 beta=0.1 → alpha~1.0/beta~0.1
alpha=1.0 beta=0.2 → alpha~1.0/beta~0.2
```

`row.wildcard` is the killer feature: drop it into a publish path and per-row outputs sort themselves into directories.

## Where next

- [paramspace.md](paramspace.md) — full reference: factories, operators, file formats, wildcard rendering.
- [recipes.md](recipes.md) — copy-paste patterns: filtering, joining inputs, controlling publish layout.

## Requirements

- Nextflow ≥ 24.10.0
- Plugin pinned per pipeline; no global install needed.
