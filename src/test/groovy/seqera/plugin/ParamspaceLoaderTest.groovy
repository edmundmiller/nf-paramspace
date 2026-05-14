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

class ParamspaceLoaderTest extends Specification {

    @TempDir
    Path tmp

    private Path write(String name, String content) {
        def p = tmp.resolve(name)
        Files.writeString(p, content)
        return p
    }

    def 'loads CSV with header'() {
        given:
        def p = write('params.csv', 'alpha,beta\n1.0,0.1\n2.0,0.2\n')

        when:
        def result = ParamspaceLoader.load(p.toString(), [header: true])

        then:
        result.columns == ['alpha', 'beta']
        result.rows.size() == 2
        result.rows[0] == [alpha: '1.0', beta: '0.1']
    }

    def 'loads TSV with tab separator'() {
        given:
        def p = write('params.tsv', 'alpha\tbeta\n1.0\t0.1\n')

        when:
        def result = ParamspaceLoader.load(p.toString(), [header: true, sep: '\t'])

        then:
        result.columns == ['alpha', 'beta']
        result.rows[0] == [alpha: '1.0', beta: '0.1']
    }

    def 'infers TSV separator from extension'() {
        given:
        def p = write('params.tsv', 'alpha\tbeta\n1.0\t0.1\n')

        when:
        def result = ParamspaceLoader.load(p.toString(), [header: true])

        then:
        result.rows[0] == [alpha: '1.0', beta: '0.1']
    }

    def 'defaults to header:true when omitted'() {
        given:
        def p = write('params.csv', 'alpha,beta\n1.0,0.1\n')

        when:
        def result = ParamspaceLoader.load(p.toString(), [:])

        then:
        result.columns == ['alpha', 'beta']
        result.rows[0] == [alpha: '1.0', beta: '0.1']
    }

    def 'generates c0,c1 columns when header:false'() {
        given:
        def p = write('params.csv', '1.0,0.1\n2.0,0.2\n')

        when:
        def result = ParamspaceLoader.load(p.toString(), [header: false])

        then:
        result.columns == ['c0', 'c1']
        result.rows[0] == [c0: '1.0', c1: '0.1']
    }

    def 'loads JSON array of objects'() {
        given:
        def p = write('params.json', '[{"alpha": 1.0, "beta": 0.1}, {"alpha": 2.0, "beta": 0.2}]')

        when:
        def result = ParamspaceLoader.load(p.toString(), [:])

        then:
        result.columns == ['alpha', 'beta']
        result.rows.size() == 2
        result.rows[0].alpha == 1.0
    }

    def 'unsupported extension throws'() {
        given:
        def p = write('params.txt', 'whatever')

        when:
        ParamspaceLoader.load(p.toString(), [:])

        then:
        thrown(IllegalArgumentException)
    }
}
