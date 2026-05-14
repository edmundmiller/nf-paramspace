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

/**
 * One row of a {@link Paramspace}. Exposes column values via property access
 * and a computed {@code wildcard} (or custom-named) field for path rendering.
 */
@CompileStatic
class ParamspaceRow {

    private final Map<String, Object> data
    private final List<String> columns
    private final List<String> wildcardColumns
    private final String separator
    private final String wildcardField

    ParamspaceRow(Map<String, Object> data, List<String> columns, List<String> wildcardColumns, String separator, String wildcardField) {
        this.data = data
        this.columns = columns
        this.wildcardColumns = wildcardColumns
        this.separator = separator
        this.wildcardField = wildcardField
    }

    Object getProperty(String name) {
        if (name == wildcardField)
            return renderWildcard()
        if (data.containsKey(name))
            return data.get(name)
        throw new MissingPropertyException(name, ParamspaceRow)
    }

    Object getAt(String name) {
        getProperty(name)
    }

    Map<String, Object> toMap() {
        return new LinkedHashMap<String, Object>(data)
    }

    List<String> columns() {
        return columns
    }

    @Override
    String toString() {
        return "ParamspaceRow(${data})"
    }

    private String renderWildcard() {
        wildcardColumns.collect { col -> "${col}${separator}${safe(data.get(col))}" }.join('/')
    }

    private static String safe(Object value) {
        return String.valueOf(value).replace('/', '_')
    }
}
