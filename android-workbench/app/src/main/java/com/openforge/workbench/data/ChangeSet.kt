package com.openforge.workbench.data

/**
 * Change-set protocol, ported from the web workbench.
 * The model proposes files; nothing is written until the user accepts.
 * Block format the model is instructed to use:
 *   ```openforge:file <relative/path>
 *   <file contents>
 *   ```
 * Pure Kotlin (no Android imports) so it can be unit-tested on the JVM.
 */
object ChangeSetParser {
    fun parse(reply: String): Pair<List<ChangeProposal>, String> {
        val proposals = mutableListOf<ChangeProposal>()
        val regex = Regex("```openforge:file\\s+([^\\n`]+)\\n([\\s\\S]*?)```")
        for (match in regex.findAll(reply)) {
            val path = match.groupValues[1].trim()
            val content = match.groupValues[2]
            if (path.isNotEmpty() && !path.contains("..")) {
                proposals.add(ChangeProposal(path, content))
            }
        }
        // The readable part of the reply, without the file blocks.
        val prose = regex.replace(reply, "").trim()
        return proposals to prose
    }
}
