# map-render : voir les maps générées par le plugin, sans serveur

Les maps des nouveaux modes (Rago Blaze, Rago Kasbah, Rago Sakura…) sont écrites par le code de
RagoBedwars, pas construites à la main. Cet outil en fait des images : une vue de dessus et une vue
isométrique de chaque map, et une planche de toutes.

```bash
pip install numpy pillow
RAGO_MAP_DUMP=/tmp/maps ./gradlew :rago-bedwars:test --tests 'gg.rago.bedwars.MapDumpTest'
python3 tools/map-render/render_maps.py /tmp/maps sortie/              # toutes les maps
python3 tools/map-render/render_maps.py /tmp/maps sortie/ RagoSakura   # seulement celles-ci
```

1. Le test `MapDumpTest` écrit, pour chaque map de sa liste (`maps()`), le plan de la map
   (`<monde>.blocks`) et ses points (`<monde>.points` : spawns, lits, générateurs, spectateurs,
   build limit, void). Sans la variable `RAGO_MAP_DUMP`, il ne fait rien.
2. `render_maps.py` lit ces fichiers et écrit `<monde>-top.png` (vue de dessus, ombrée selon la
   hauteur, les points marqués : cercle = spawn, carré = lit, triangle = générateur),
   `<monde>-iso.png` (vue du sud-est, d'en haut), `sheet-top.png` et `sheet-iso.png`.

Les couleurs sont celles des blocs de Minecraft 1.8 (moyenne de leurs textures). Une nouvelle map
générée s'ajoute à la liste `maps()` de `MapDumpTest`.
