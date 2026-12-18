# Thread B (recipes): report

Status: BLOCKED on network. E0 scripts written, nothing run. E1 not started. No recipe data produced.

## What changed
- `tools/remap_btw.sh` (new): downloads tiny-remapper 0.15.0 and Legacy Fabric Yarn 1.6.4+build.604, remaps `work/dl/btwce-<ver>.jar` from intermediary to named into `work/btw-named.jar`. (read: written, not run)
- `tools/decompile_btw.sh`: runs the remap first, decompiles the remapped jar, falls back to intermediary names if the remap fails. `REMAP=0` skips it. (read: `bash -n` passes, not run)

## Why blocked
- This session's network refused `api.modrinth.com` (HTTP 403 from the agent proxy), so the BTW jar could not be downloaded. (ran)
- The session environment ("Default") allows no extra hosts. The fabric and Legacy Fabric Maven hosts are not on the built-in list either. (read: system network list, `get_environment`)
- I created a personal environment `NewMCmodpack1218` with these hosts: api.modrinth.com, cdn.modrinth.com, maven.fabricmc.net, maven.legacyfabric.net, repo.legacyfabric.net, meta.legacyfabric.net, repo.maven.apache.org, plus the same JDK 8/17 setup script. A running session cannot be moved onto it. A new session must be started on it. (ran)
- Not tried: copying the jar from any other source. Other repos are off limits, so no.

## Not done (unknown)
- Remap result, class count, line count, errors: unknown.
- Exact artifact name of the Yarn jar on maven.legacyfabric.net (`-mergedv2.jar` vs `-v2.jar`) and the tiny-remapper `-fat.jar` name: guessed from the usual Fabric layout, unverified.
- E1: all 17 recipe files and `tools/extract_recipes.py`, `data/recipes/README.md`: not started. I will not write an extractor blind against code I have not read.

## Next
1. Start a new thread on environment `NewMCmodpack1218`.
2. Run `bash tools/decompile_btw.sh`; check `work/decompile.log` and the "names:" line.
3. Do E1 as listed in `docs/DATA_EXTRACTION.md`, with completeness counts per file.
