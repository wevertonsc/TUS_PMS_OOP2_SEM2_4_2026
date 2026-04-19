#!/bin/bash
# TUS OOP2 – Parking Management System
# Requires Java 21+ with --enable-preview for ScopedValue (Java 25 preview)

SRC_DIR="src"
OUT_DIR="out"
MAIN_CLASS="tus.oop2.parking.Main"

mkdir -p "$OUT_DIR"

echo "[1/2] Compiling..."
javac --enable-preview --release 21 \
  -d "$OUT_DIR" \
  -sourcepath "$SRC_DIR" \
  $(find "$SRC_DIR" -name "*.java" ! -path "*/tmp/*")

if [ $? -ne 0 ]; then
  echo "Compilation failed."
  exit 1
fi

# Copy resource bundles
cp "$SRC_DIR"/*.properties "$OUT_DIR"/ 2>/dev/null

echo "[2/2] Running..."
java --enable-preview -cp "$OUT_DIR" "$MAIN_CLASS"
