/*
 * Copyright 2025, Seqera Labs
 *
 * Licensed under the Apache License, Version 2.0 (the "License").
 */

package seqera.plugin

import spock.lang.Specification

class ParamspaceTest extends Specification {

    private static Paramspace mk(List<Map<String, Object>> rows) {
        def cols = rows ? rows[0].keySet().toList() : []
        return new Paramspace(rows, cols, cols, '~', 'wildcard')
    }

    def 'exposes rows and size'() {
        given:
        def ps = mk([[alpha: 1.0, beta: 0.1], [alpha: 2.0, beta: 0.2]])

        expect:
        ps.size() == 2
        ps.rows().size() == 2
        ps.rows()[0].alpha == 1.0
    }

    def 'iterates over ParamspaceRow values'() {
        given:
        def ps = mk([[alpha: 1.0], [alpha: 2.0]])

        when:
        def collected = []
        ps.each { collected << it }

        then:
        collected.size() == 2
        collected.every { it instanceof ParamspaceRow }
        collected[0].alpha == 1.0
    }

    def 'filter returns a new Paramspace over matching rows'() {
        given:
        def ps = mk([[alpha: 0.5], [alpha: 1.5], [alpha: 2.5]])

        when:
        def hot = ps.filter { it.alpha > 1.0 }

        then:
        hot.size() == 2
        hot.rows().collect { it.alpha } == [1.5, 2.5]
        ps.size() == 3
    }

    def 'select narrows wildcard columns without dropping data'() {
        given:
        def ps = mk([[alpha: 1.0, beta: 0.1, gamma: 0.99]])

        when:
        def narrowed = ps.select('alpha', 'beta')
        def row = narrowed.rows()[0]

        then:
        row.wildcard == 'alpha~1.0/beta~0.1'
        row.gamma == 0.99
    }

    def 'select rejects unknown columns'() {
        given:
        def ps = mk([[alpha: 1.0]])

        when:
        ps.select('alpha', 'unknown')

        then:
        thrown(IllegalArgumentException)
    }

    def 'withSeparator returns a new Paramspace using the new separator'() {
        given:
        def ps = mk([[alpha: 1.0, beta: 0.1]])

        when:
        def custom = ps.withSeparator('=')

        then:
        custom.rows()[0].wildcard == 'alpha=1.0/beta=0.1'
        ps.rows()[0].wildcard == 'alpha~1.0/beta~0.1'
    }

    def 'withWildcardField exposes the rendered path under a custom field'() {
        given:
        def ps = mk([[alpha: 1.0]])

        when:
        def renamed = ps.withWildcardField('_wc')

        then:
        renamed.rows()[0]._wc == 'alpha~1.0'
    }

    def 'empty paramspace reports size zero'() {
        expect:
        new Paramspace([], [], [], '~', 'wildcard').size() == 0
    }
}
