# Parameter space exploration (nf-paramspace plugin)

- Authors: Edmund Miller
- Status: draft
- Date: 2026-05-14
- Tags: plugins, channels, paramspace, sweeps

## Summary

Ship a `nf-paramspace` plugin exposing a `Paramspace` value type and channel factories for parameter sweeps, with auto-generated filesystem-safe path patterns for per-row publishing.

## Problem Statement

Nextflow has no first-class helper for parameter sweeps. Users build them manually:

```groovy
Channel
    .fromPath('params.csv')
    .splitCsv(header: true)
    .combine(other_input)
    .map { row, x -> tuple(row, x, "alpha_${row.alpha}_beta_${row.beta}") }
```

Each pipeline reinvents row loading, combination, and per-row publish-path construction. The result is verbose, error-prone, and inconsistent across pipelines.

Snakemake addresses the same problem with its [`Paramspace`](https://snakemake.readthedocs.io/en/stable/snakefiles/rules.html#parameter-space-exploration) helper, which reads a dataframe and exposes wildcard patterns for use in input/output paths. Nextflow lacks an equivalent.

## Goals

- One-liner construction from CSV/TSV/JSON.
- One-liner cartesian product from named lists.
- Filtering / sub-spacing via idiomatic Groovy closures.
- Auto-generated publish paths usable in `output {}` and process directives.
- Composes with `combine`, `cross`, `groupTuple`, `join`.
- Plugin-declared types so `Paramspace` and `ParamspaceRow` participate in type checking and IDE inference.

## Non-goals

- No new language syntax — everything is a factory + value type from the plugin.
- Not in core / stdlib — out-of-tree keeps the API revisable and lets users pin a version.
- Not a replacement for `params {}` — `Paramspace` is data flowing through channels, not top-level pipeline inputs.
- Not a job-control feature — sweep parallelism is the existing process scheduler's job.

## Considered Options

### Option 1: Plugin `nf-paramspace`

`include` + `fromParamspace(...)` factories provided by a plugin.

- Good, because surface (path-rendering conventions, separator defaults, schema inference) iterates without Nextflow release cadence.
- Good, because users pin a version per pipeline.
- Good, because pattern matches existing plugins (`nf-amazon`, `nf-hello`).
- Bad, because per-pipeline `include` is required.

### Option 2: Stdlib helper in core

Add `Channel.fromParamspace(...)` and a `Paramspace` type to core.

- Good, because no per-pipeline import.
- Bad, because API revisions ship on Nextflow's cadence.
- Bad, because experimental conventions (separator, wildcard format) freeze too early.

### Option 3: Language feature

Declare a sweep in `params {}` and have Nextflow execute the workflow N times.

- Good, because zero boilerplate at use sites.
- Bad, because changes the execution model — large blast radius for a small problem.
- Bad, because composes poorly with operators like `combine` and `groupTuple`.

## Solution

Plugin `nf-paramspace`, declaring its own first-class types via the plugin spec.

## Core Capabilities

### Enable plugin and import helpers

```groovy
// nextflow.config
plugins { id 'nf-paramspace@0.1.0' }
```

```groovy
// main.nf
include { fromParamspace; product } from 'plugin/nf-paramspace'
```

### Construction from file

```groovy
ps = fromParamspace('params.tsv', header: true, sep: '\t')
```

Supports CSV, TSV, JSON. Header row optional for CSV/TSV (column names default to `c0`, `c1`, …).

### Cartesian product

```groovy
ps = product(
    alpha: [0.0, 1.0, 2.0],
    beta:  [0.1, 0.2],
    gamma: [0.99]
)
```

Emits one row per combination.

### Filter / project

```groovy
hot     = ps.filter { it.alpha > 1.0 }
naming  = ps.select('alpha', 'beta')        // controls wildcard columns
custom  = ps.withSeparator('=')
```

### Typed schema (opt-in)

```groovy
include { Paramspace; fromParamspace } from 'plugin/nf-paramspace'

record Sweep { alpha: Float; beta: Float; gamma: Float }
Paramspace<Sweep> ps = fromParamspace('params.tsv', as: Sweep)
```

Without `as:`, rows are `ParamspaceRow<Map<String, Object>>`.

### Per-row `wildcard` for paths

```groovy
process SIMULATE {
    input:  row: ParamspaceRow<Sweep>
    output: tuple val(row), path('sim.csv')
    script: "simulate.py --alpha ${row.alpha} -o sim.csv"
}

output {
    sims: { path { r, _ -> "sims/${r.wildcard}" } }
}
```

Produces `sims/alpha~1.0/beta~0.1/gamma~0.99/sim.csv`.

### Snakemake-style sub-spacing

`ps.select('alpha', 'beta')` returns a new `Paramspace` over the same rows with `wildcard` rendered over the chosen columns only — equivalent to Snakemake's `single_wildcard`.

## Rationale & discussion

**Why a plugin.** The surface (path-rendering conventions, separator defaults, schema inference) is going to want iteration. Shipping out-of-tree decouples the API from Nextflow's release cadence and lets users pin versions. Per-pipeline `include` is an acceptable cost for that flexibility.

**Why plugin-declared types.** Without first-class types, rows degrade to `Object`/`Map` and the type checker can't reason about them. The plugin defines `Paramspace<T>` and `ParamspaceRow<T>` using the same DSL annotations (`@Description`, `@NamedParam`, `@Operator`, `@Factory`) that core types use, surfaced to the language server via the [Nextflow plugin spec](https://github.com/nextflow-io/nextflow/blob/master/adr/20250922-plugin-spec.md). This keeps IDE inference and compile-time checking intact across the plugin boundary.

**Why `~` as default separator.** Matches Snakemake; filesystem-safe; visually distinct from `=` (which suggests assignment). Configurable via `separator:` for users with conflicting conventions.

**Reserved field `wildcard`.** Documented as reserved on `ParamspaceRow`. Override with `wildcardField:` if the user's CSV already has a `wildcard` column.

**Cardinality.** Cartesian products explode. Emit a warning at >10,000 combinations; never refuse — the user may genuinely want that many.

## Open questions

- Should `wildcard` be a reserved field on `ParamspaceRow`, or always namespaced (`row._ps.wildcard`)?
- Cardinality warning threshold — 10k? Configurable?
- Float-formatting policy — preserve source string vs `%g`.
- Plugin lives in the Nextflow repo (`plugins/nf-paramspace/` like `nf-amazon`) or as a separate community plugin? This repo is out-of-tree; recommend keeping it there for v0 to iterate quickly, reassess after API stabilizes.

## Links

- Inspired by Snakemake's [Paramspace](https://snakemake.readthedocs.io/en/stable/snakefiles/rules.html#parameter-space-exploration).
- Builds on Nextflow ADR [Workflow params](https://github.com/nextflow-io/nextflow/blob/master/adr/20250825-workflow-params.md) — typed params.
- Builds on Nextflow ADR [Record types](https://github.com/nextflow-io/nextflow/blob/master/adr/20260306-record-types.md) — records used for rows.
- Builds on Nextflow ADR [Workflow outputs](https://github.com/nextflow-io/nextflow/blob/master/adr/20251020-workflow-outputs.md) — publish path closures.
- Builds on Nextflow ADR [Plugin spec](https://github.com/nextflow-io/nextflow/blob/master/adr/20250922-plugin-spec.md) — plugin spec / type contribution.

## More information

- [What is an ADR and why should you use them](https://github.com/thomvaill/log4brains/tree/master#-what-is-an-adr-and-why-should-you-use-them)
- [ADR GitHub organization](https://adr.github.io/)
