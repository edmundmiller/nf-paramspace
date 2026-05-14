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
import groovy.util.logging.Slf4j
import nextflow.Session
import nextflow.plugin.extension.Function
import nextflow.plugin.extension.PluginExtensionPoint

/**
 * Plugin entry points for the {@code nf-paramspace} factories.
 */
@Slf4j
@CompileStatic
class ParamspaceExtension extends PluginExtensionPoint {

    static final int CARDINALITY_WARN_THRESHOLD = 10_000

    @Override
    protected void init(Session session) {
    }

    /**
     * Load a parameter space from CSV/TSV/JSON.
     */
    @Function
    Paramspace fromParamspace(Map opts, String path) {
        def loaded = ParamspaceLoader.load(path, opts ?: [:])
        def separator = (opts?.separator as String) ?: Paramspace.DEFAULT_SEPARATOR
        def wildcardField = (opts?.wildcardField as String) ?: Paramspace.DEFAULT_WILDCARD_FIELD
        warnIfLarge(loaded.rows.size(), "fromParamspace(${path})")
        return new Paramspace(loaded.rows, loaded.columns, loaded.columns, separator, wildcardField)
    }

    @Function
    Paramspace fromParamspace(String path) {
        fromParamspace([:], path)
    }

    /**
     * Cartesian product over named dimensions.
     */
    @Function
    Paramspace product(Map<String, List> dimensions) {
        def cols = (dimensions?.keySet() ?: []).toList() as List<String>
        def rows = cartesian(dimensions ?: [:])
        warnIfLarge(rows.size(), "product(${cols.join(', ')})")
        return new Paramspace(rows, cols, cols, Paramspace.DEFAULT_SEPARATOR, Paramspace.DEFAULT_WILDCARD_FIELD)
    }

    private static List<Map<String, Object>> cartesian(Map<String, List> dims) {
        if (!dims)
            return []
        def cols = dims.keySet().toList()
        List<Map<String, Object>> rows = [[:] as Map<String, Object>]
        for (col in cols) {
            def values = dims[col] ?: []
            List<Map<String, Object>> next = []
            for (existing in rows) {
                for (v in values) {
                    def copy = new LinkedHashMap<String, Object>(existing)
                    copy[col] = v
                    next << copy
                }
            }
            rows = next
        }
        return rows
    }

    private static void warnIfLarge(int n, String source) {
        if (n > CARDINALITY_WARN_THRESHOLD)
            log.warn("nf-paramspace: ${source} produced ${n} rows (>${CARDINALITY_WARN_THRESHOLD}); sweep size may swamp the scheduler")
    }
}
