/*
 * Copyright 2025, Seqera Labs
 *
 * Licensed under the Apache License, Version 2.0 (the "License").
 */

package seqera.plugin

import spock.lang.Specification
import spock.lang.TempDir

import java.nio.file.Files
import java.nio.file.Path

class ParamspaceExtensionTest extends Specification {

    @TempDir
    Path tmp

    ParamspaceExtension ext = new ParamspaceExtension()

    def 'fromParamspace loads CSV with header into a Paramspace'() {
        given:
        def p = tmp.resolve('params.csv')
        Files.writeString(p, 'alpha,beta\n1.0,0.1\n2.0,0.2\n')

        when:
        def ps = ext.fromParamspace([header: true], p.toString())

        then:
        ps instanceof Paramspace
        ps.size() == 2
        ps.columns() == ['alpha', 'beta']
        ps.rows()[0].wildcard == 'alpha~1.0/beta~0.1'
    }

    def 'fromParamspace accepts the path-only form'() {
        given:
        def p = tmp.resolve('params.csv')
        Files.writeString(p, 'alpha\n1.0\n')

        expect:
        ext.fromParamspace(p.toString()).rows()[0].alpha == '1.0'
    }

    def 'product enumerates the cartesian product in declaration order'() {
        when:
        def ps = ext.product(alpha: [0.0, 1.0], beta: [0.1, 0.2])

        then:
        ps.size() == 4
        ps.columns() == ['alpha', 'beta']
        ps.rows().collect { [it.alpha, it.beta] } == [[0.0, 0.1], [0.0, 0.2], [1.0, 0.1], [1.0, 0.2]]
    }

    def 'product with one value per dimension emits one row'() {
        when:
        def ps = ext.product(alpha: [0.0], beta: [0.1])

        then:
        ps.size() == 1
        ps.rows()[0].wildcard == 'alpha~0.0/beta~0.1'
    }

    def 'product with empty dimensions emits zero rows'() {
        when:
        def ps = ext.product([:])

        then:
        ps.size() == 0
    }
}
