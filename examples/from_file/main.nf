#!/usr/bin/env nextflow

include { fromParamspace } from 'plugin/nf-paramspace'

params.params_csv = "${projectDir}/params.csv"

workflow {
    def ps = fromParamspace([header: true], params.params_csv)
    ps.toChannel().subscribe { row -> println "row: ${row.wildcard}" }
}
