"""Convierte los SVG de Workout Guide al formato de la app.

Uso: python3 tools/import_art.py <carpeta packages/workout-guide/assets>
Por cada ejercicio de exercises.json guarda dos trazos (posiciones 1 y 3), uno por línea.
"""
import json
import pathlib
import re
import sys

# Ejercicios que reutilizan el dibujo de otro.
ALIASES = {"suitcase-carry": "farmer-carry"}

source = pathlib.Path(sys.argv[1])
assets = pathlib.Path(__file__).parent.parent / "app/src/main/assets"
for exercise in json.loads((assets / "exercises.json").read_text(encoding="utf-8")):
    slug = exercise["id"]
    paths = []
    for frame in (1, 3):
        svg = (source / ALIASES.get(slug, slug) / f"frame-{frame}.svg").read_text()
        found = re.findall(r'<path[^>]* d="([^"]+)"', svg)
        assert len(found) == 1, f"{slug}: se esperaba un trazo, hay {len(found)}"
        paths.append(" ".join(found[0].split()))
    (assets / "art" / f"{slug}.txt").write_text("\n".join(paths) + "\n")
