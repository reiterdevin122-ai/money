# Geld Designer (Forge 1.20.1)

Male eigene Geldscheine (32x16) und Münzen (16x16, rund).

## Jar bauen mit GitHub
1. Neues Repository anlegen, den **Inhalt** dieses Ordners hochladen (inklusive `.github`).
2. Tab "Actions" öffnen, auf den Lauf "Mod bauen" warten.
3. Unten unter "Artifacts" `geldmod-jar` herunterladen, die .jar in den `mods`-Ordner legen.

## Im Spiel
- Prägepresse: oben 3x Eisen, Mitte Eisen-Gold-Eisen, unten 3x Holzbretter
- Rechtsklick öffnet den Editor. Linksklick malt, Rechtsklick radiert, Strg+Z macht rückgängig.
- "Kopie" / "Laden" teilt Designs als Text-Code.
- Ein Schein kostet 1 Papier, eine Münze 1 Goldklumpen (Kreativ: gratis).
- `/geld` zählt das Geld in deinem Inventar.
- Server: `nurOperatoren = true` in `serverconfig/geldmod-server.toml`, sonst kann jeder beliebige Werte drucken.
