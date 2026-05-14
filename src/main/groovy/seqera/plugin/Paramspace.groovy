/*
 * Copyright 2025, Seqera Labs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package seqera.plugin

import groovy.transform.CompileStatic
import groovyx.gpars.dataflow.DataflowQueue
import groovyx.gpars.dataflow.DataflowWriteChannel
import nextflow.Channel

/**
 * A parameter space — a list of rows with column metadata and configurable
 * wildcard-path rendering. Returned by {@code fromParamspace} and
 * {@code product}, and supports filter / select / separator overrides.
 */
@CompileStatic
class Paramspace implements Iterable<ParamspaceRow> {

    static final String DEFAULT_SEPARATOR = '~'
    static final String DEFAULT_WILDCARD_FIELD = 'wildcard'

    private final List<Map<String, Object>> data
    private final List<String> columns
    private final List<String> wildcardColumns
    private final String separator
    private final String wildcardField

    Paramspace(List<Map<String, Object>> data, List<String> columns, List<String> wildcardColumns, String separator, String wildcardField) {
        this.data = data
        this.columns = columns
        this.wildcardColumns = wildcardColumns
        this.separator = separator
        this.wildcardField = wildcardField
    }

    int size() {
        data.size()
    }

    List<String> columns() {
        return columns
    }

    List<ParamspaceRow> rows() {
        data.collect { mk(it) }
    }

    @Override
    Iterator<ParamspaceRow> iterator() {
        rows().iterator()
    }

    Paramspace filter(Closure<Boolean> predicate) {
        def filtered = data.findAll { predicate.call(mk(it)) }
        return new Paramspace(filtered, columns, wildcardColumns, separator, wildcardField)
    }

    Paramspace select(String... cols) {
        return select(cols.toList())
    }

    Paramspace select(List<String> cols) {
        def unknown = cols.findAll { !columns.contains(it) }
        if (unknown)
            throw new IllegalArgumentException("Unknown column(s): ${unknown.join(', ')}; available: ${columns.join(', ')}")
        return new Paramspace(data, columns, cols, separator, wildcardField)
    }

    Paramspace withSeparator(String sep) {
        return new Paramspace(data, columns, wildcardColumns, sep, wildcardField)
    }

    Paramspace withWildcardField(String field) {
        return new Paramspace(data, columns, wildcardColumns, separator, field)
    }

    DataflowWriteChannel toChannel() {
        def ch = new DataflowQueue()
        rows().each { ch.bind(it) }
        ch.bind(Channel.STOP)
        return ch
    }

    DataflowWriteChannel getChannel() {
        toChannel()
    }

    private ParamspaceRow mk(Map<String, Object> row) {
        new ParamspaceRow(row, columns, wildcardColumns, separator, wildcardField)
    }
}
