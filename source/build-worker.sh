#!/bin/bash
# Bundles the parse worker (worker-src.js + dxf-parser.js + libredwg-web) into out/cad-worker.js.
# out/libredwg-web.wasm is the npm package's wasm with initial memory patched to 256 MB (patchmem.mjs).
# WARNING: the published cad-worker.js and libredwg-web.wasm are a rebuild from source (see legal/WASM-PROVENANCE.md).
# This script as written bundles the npm package instead. Do not publish its output over the rebuilt files.
# The published cad-worker.js asks for libredwg-web.wasm?e=0715c (and index.html for cad-worker.js?e=0715c), so phones never
# pair a cached old engine with a new one. A rebuilt worker needs the same, with a new value when the engine changes.
set -e
cd /home/claude/dwgtest
npx esbuild worker-src.js --bundle --format=esm --minify --platform=browser --external:module --outfile=out/cad-worker.js
