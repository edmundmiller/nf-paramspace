#!/usr/bin/env nextflow

include { product } from 'plugin/nf-paramspace'

workflow {
    def ps = product(alpha: [0.5, 1.0], beta: [0.1, 0.2])
    ps.toChannel().subscribe { row -> println "row: ${row.wildcard}" }
}
