#!/usr/bin/env bash
# Builds every module that your machine has tools for. Run from the project folder.
set -u
cd "$(dirname "$0")"

echo "[Java] compiling..."
mkdir -p out && javac -d out java/src/vault/*.java && echo "  ok" || echo "  FAILED (need JDK 11+)"

echo "[DS] C++ console module..."
g++ -std=c++11 -Wall ds/ds_module.cpp -o ds/ds_module && echo "  ok" || echo "  FAILED"

echo "[CG] OpenGL 3D lab (needs freeglut: sudo apt install freeglut3-dev)..."
g++ -std=c++11 cg/lab3d.cpp -o cg/lab3d -lglut -lGLU -lGL && echo "  ok" || echo "  FAILED"

echo "[COA] assembly module (needs nasm: sudo apt install nasm)..."
nasm -f elf64 coa/coa_module.asm -o coa/coa_module.o && ld coa/coa_module.o -o coa/coa_module && echo "  ok" || echo "  FAILED"
