# libredwg-web.wasm: provenance

`libredwg-web.wasm` (and the engine code inside `cad-worker.js`) is LibreDWG, licensed GPL-3.0-or-later, compiled to WebAssembly.

- Source: https://github.com/mlightcad/libredwg-web, tag `v0.7.15`, commit `18588818` (vendors LibreDWG; GPL-3.0). Built from a clean checkout; `git status` is clean before and after the build, so there is no local modification.
- Built 2026-12-11 with Emscripten 7.0.5, autoconf 2.72, automake 1.20, libtool 2.5.4.
- Version string in the binary: `LibreDWG 0.14-beta+libredwg-web-v0.7.15` (label from an untracked `.tarball-version` file; a clean checkout otherwise yields an empty version).
- Commands (from bindings/javascript/package.json at v0.7.15, with the deviations listed below):
  - configure: `emconfigure ../configure CFLAGS="-O2 -sUSE_ZLIB=1 -DNDEBUG" CC=emcc --enable-release --enable-debug --disable-docs --disable-write --disable-python --disable-bindings --disable-shared --disable-json`
  - objects: `emmake make -j3 -k`
  - link: `em++ ../bindings/javascript/embind/*.cpp src/*.o -O2 -lembind -std=c++17 -Isrc -I../src -I../include -o libredwg-web.js -s ALLOW_MEMORY_GROWTH=1 -s INITIAL_MEMORY=1GB -s MAXIMUM_MEMORY=4GB -s MALLOC=mimalloc -s EXPORT_ES6=1 -s MODULARIZE=1 -s EXPORT_NAME="createModule" -s STACK_SIZE=5MB -sEXPORTED_RUNTIME_METHODS=FS,ENV,ccall,cwrap,UTF8ToString,stringToNewUTF8,setValue,HEAP8,HEAPU8,HEAP16,HEAPU16,HEAP32,HEAPU32,HEAPF32,HEAPF64,HEAP64,HEAPU64 --emit-tsd libredwg-web.d.ts`
- The published `cad-worker.js` asks for `libredwg-web.wasm?e=0715c` so that a browser cannot pair it with the previous cached engine (a change to the address only, made after bundling).
- Deviations from upstream scripts: `em++` instead of `emcc` for the link; `-s STACK_SIZE=5MB` added; HEAP* views added to EXPORTED_RUNTIME_METHODS.
- Shipped file: the built wasm with its initial memory patched from 16384 to 4096 pages (256 MB) by `source/patchmem.mjs`. Worker built with `source/worker-src.js` via esbuild 0.24.2 (`--external:module --external:node:module`).
- Unpatched build output: 10,838,101 bytes, sha256 `df4e31e257b96f69742e8ce9a...` (full hashes: SHA256SUMS in the build folder).
- Replaces the previous engine, the npm package @mlightcad/libredwg-web 0.7.15 wasm (`LibreDWG 0.13.3.7825.246_0c9ab_dirty`). Upstream request: https://github.com/mlightcad/libredwg-web/issues/60
- Maintainer's answer on issue #60 (received December 2026, issue closed): tag `v0.7.15` (`18588818df66d4258b83fda19aa40fd892cdf49d`) is the intended source of the npm 0.7.15 release; commit `0c9ab` was lost in a history rewrite; the uncommitted differences behind `_dirty` were not kept (believed to be build noise, not provable); the Emscripten version of that build was not recorded. The maintainer agreed that a clean rebuild from `v0.7.15` is the right approach.
- Verified against the previous engine: 141 LibreDWG sample DWGs and 3 real drawings give identical drawing models; app screenshots pixel-identical.
