/*
 * Copyright 2025, Seqera Labs
 *
 * Licensed under the Apache License, Version 2.0 (the "License").
 */

package seqera.plugin

import spock.lang.Specification

class ParamspaceRowTest extends Specification {

    def 'exposes column values via property access'() {
        given:
        def row = new ParamspaceRow([alpha: 1.0, beta: 0.1], ['alpha', 'beta'], ['alpha', 'beta'], '~', 'wildcard')

        expect:
        row.alpha == 1.0
        row.beta == 0.1
    }

    def 'renders wildcard over all columns by default'() {
        given:
        def row = new ParamspaceRow([alpha: 1.0, beta: 0.1, gamma: 0.99], ['alpha', 'beta', 'gamma'], ['alpha', 'beta', 'gamma'], '~', 'wildcard')

        expect:
        row.wildcard == 'alpha~1.0/beta~0.1/gamma~0.99'
    }

    def 'renders wildcard over selected subset only'() {
        given:
        def row = new ParamspaceRow([alpha: 1.0, beta: 0.1, gamma: 0.99], ['alpha', 'beta', 'gamma'], ['alpha', 'beta'], '~', 'wildcard')

        expect:
        row.wildcard == 'alpha~1.0/beta~0.1'
    }

    def 'honors custom separator'() {
        given:
        def row = new ParamspaceRow([alpha: 1.0, beta: 0.1], ['alpha', 'beta'], ['alpha', 'beta'], '=', 'wildcard')

        expect:
        row.wildcard == 'alpha=1.0/beta=0.1'
    }

    def 'exposes wildcard under custom field name'() {
        given:
        def row = new ParamspaceRow([alpha: 1.0, wildcard: 'existing'], ['alpha', 'wildcard'], ['alpha'], '~', '_wc')

        expect:
        row.wildcard == 'existing'
        row._wc == 'alpha~1.0'
    }

    def 'preserves string values verbatim'() {
        given:
        def row = new ParamspaceRow([name: '1.00', mode: 'fast'], ['name', 'mode'], ['name', 'mode'], '~', 'wildcard')

        expect:
        row.wildcard == 'name~1.00/mode~fast'
    }

    def 'replaces path-unsafe slashes in values'() {
        given:
        def row = new ParamspaceRow([path: 'a/b', n: 1], ['path', 'n'], ['path', 'n'], '~', 'wildcard')

        expect:
        row.wildcard == 'path~a_b/n~1'
    }

    def 'iterates as map entries'() {
        given:
        def row = new ParamspaceRow([alpha: 1.0, beta: 0.1], ['alpha', 'beta'], ['alpha', 'beta'], '~', 'wildcard')

        expect:
        row.toMap() == [alpha: 1.0, beta: 0.1]
    }

    def 'unknown property throws MissingPropertyException'() {
        given:
        def row = new ParamspaceRow([alpha: 1.0], ['alpha'], ['alpha'], '~', 'wildcard')

        when:
        row.nonexistent

        then:
        thrown(MissingPropertyException)
    }
}
