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

import groovy.json.JsonSlurper
import groovy.transform.CompileStatic

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * Loads parameter-space rows from CSV/TSV/JSON. Returns plain data
 * (columns + rows) — wrapping into {@link Paramspace} is the caller's job.
 */
@CompileStatic
class ParamspaceLoader {

    static class Loaded {
        List<String> columns
        List<Map<String, Object>> rows
    }

    static Loaded load(String pathStr, Map opts) {
        def path = Paths.get(pathStr)
        def ext = extensionOf(path)
        switch (ext) {
            case 'csv':
                return loadDelimited(path, (opts.sep as String) ?: ',', headerFlag(opts, true))
            case 'tsv':
                return loadDelimited(path, (opts.sep as String) ?: '\t', headerFlag(opts, true))
            case 'json':
                return loadJson(path)
            default:
                throw new IllegalArgumentException("Unsupported paramspace file extension: .${ext} (supported: .csv, .tsv, .json)")
        }
    }

    private static boolean headerFlag(Map opts, boolean defaultValue) {
        opts.containsKey('header') ? (opts.header as boolean) : defaultValue
    }

    private static String extensionOf(Path path) {
        def name = path.fileName.toString()
        def dot = name.lastIndexOf('.')
        return dot < 0 ? '' : name.substring(dot + 1).toLowerCase()
    }

    private static Loaded loadDelimited(Path path, String sep, boolean header) {
        def lines = Files.readAllLines(path).findAll { !it.trim().isEmpty() }
        if (lines.isEmpty())
            return new Loaded(columns: [], rows: [])

        List<String> columns
        int startIdx
        if (header) {
            columns = splitLine(lines[0], sep)
            startIdx = 1
        } else {
            int width = splitLine(lines[0], sep).size()
            columns = (0..<width).collect { "c${it}".toString() }
            startIdx = 0
        }

        def rows = lines[startIdx..-1].collect { line ->
            def values = splitLine(line, sep)
            def row = new LinkedHashMap<String, Object>()
            columns.eachWithIndex { col, i ->
                row[col] = i < values.size() ? values[i] : null
            }
            return row
        }
        return new Loaded(columns: columns, rows: rows)
    }

    private static List<String> splitLine(String line, String sep) {
        return line.split(java.util.regex.Pattern.quote(sep), -1).toList()
    }

    private static Loaded loadJson(Path path) {
        def parsed = new JsonSlurper().parse(path.toFile())
        if (!(parsed instanceof List))
            throw new IllegalArgumentException("JSON paramspace must be an array of objects; got ${parsed.getClass().simpleName}")
        def rows = (parsed as List).collect { entry ->
            if (!(entry instanceof Map))
                throw new IllegalArgumentException("JSON paramspace entries must be objects; got ${entry?.getClass()?.simpleName}")
            new LinkedHashMap<String, Object>(entry as Map)
        }
        Set<String> seen = new LinkedHashSet<>()
        rows.each { row -> seen.addAll(row.keySet()) }
        def cols = seen.toList()
        return new Loaded(columns: cols, rows: rows)
    }
}
