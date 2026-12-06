# Fodral för Retroid Pocket Nova (platt baksida)

Ett fodral som trycks på Retroid Pocket Nova med standardskalet med platt baksida, alltså inte det buckliga ergoskalet. Det är gjort för att skrivas ut på en Bambu Lab P2S.

![Förhandsvisning](forhandsvisning.png)

## Filer

| Fil | Vad |
|---|---|
| `rp_nova_fodral.scad` | Parametrisk källfil för OpenSCAD. Alla mått går att justera, även i Customizer. |
| `rp_nova_passform_TPU.stl` | En **passformsram** på 7 mm med läppen och toppen av väggarna. Den tar cirka 10–15 min att skriva ut. **Skriv ut den först.** |
| `rp_nova_fodral_TPU.stl` | Hela fodralet i TPU (rekommenderas). |
| `rp_nova_passform_PETG.stl` / `rp_nova_fodral_PETG.stl` | Samma delar för PETG/PLA, med mer spel och en mindre läpp. |

## Konstruktion

- **Mått:** Fodralet utgår från officiella mått, 169,9 × 84,1 × 15,6 mm. Färdigt fodral blir ca 173,8 × 88,0 × 18,6 mm i TPU.
- **Läpp:** En läpp går över framkanten. Undersidan är fasad 45°, så den skrivs ut utan support och följer enhetens rundade kant.
- **Toppen är öppen** och de översta 20 mm av sidorna saknar vägg. Där sitter axelknapparna, som går ner runt hörnen, M1/M2, power och volym. Längs baksidan i mitten finns en låg kant på 2 mm som hindrar enheten från att glida ut uppåt.
- **Underkanten har en öppning på 110 mm** för USB-C, 3,5 mm-uttaget och microSD-luckan. Öppningen är fri mot fronten, så även vinklade kontakter passar.
- **Baksidan har ett hexagonmönster** som släpper fram luft till fläkten och gör fodralet lättare. Det går att stänga av med `back_vent = false`.

## Viktigt: mät din enhet

Jag kunde inte verifiera alla detaljer, till exempel exakt var portarna sitter, hörnradien och var fläkten tar in luft. Gör så här innan du skriver ut hela fodralet:

1. Mät bredd, höjd och tjocklek med skjutmått och ange dem i `dev_w`, `dev_h` och `dev_t`.
2. Skriv ut **passformsramen** och tryck den på framsidan.
   - Hörnen glappar eller ligger an fel: justera `dev_r` (hörnradien, 10 mm som standard).
   - Den sitter för löst eller för hårt: justera `dev_w` och `dev_h` i steg om ±0,2 mm.
3. Kolla att portar och knappar inte täcks. Behöver något mer plats, öka `bot_cut_w`, flytta öppningen med `bot_cut_x` eller öka `top_cut_drop`. Har en knapp hamnat bakom en vägg, lägg till ett urtag i `extra_cuts`:
   ```
   extra_cuts = [ ["right", 10, 15, 4, 12] ];  // kant, position, bredd, z-från, z-till
   ```
4. Om fodralet tar i L2/R2, sätt `top_lip_h = 0` eller minska `top_lip_len`.

Exportera ny STL i OpenSCAD med F6 och sedan F7. Från kommandoraden:
```
openscad -o fodral.stl -D 'material="TPU"' rp_nova_fodral.scad
openscad -o passform.stl -D 'part="fit"' rp_nova_fodral.scad
```

## Utskrift på Bambu Lab P2S

Skriv ut med **baksidan mot plattan**. Inga supports behövs.

### TPU 95A (rekommenderas)
TPU är mjukt, så fodralet kan tryckas på och dämpar stötar.
- Filament: Bambu TPU 95A HF eller motsvarande, med systemprofilen i Bambu Studio.
- Mata från **extern spole** (inte AMS) och torka filamentet först, t.ex. 70 °C i 8 h.
- 0,2 mm lagerhöjd, **3 väggar**, 4 topp- och bottenlager. Ifyllnaden spelar ingen roll eftersom väggarna är tunna.
- Platta: Textured PEI. Ett tunt lager limstift gör det lättare att få loss TPU.
- Använd profilens hastighet. Höj den inte, eftersom TPU ger stringing.

### PETG / PLA
Ett hårt fodral måste böjas på, och läppen är därför bara 1,0 mm.
- Använd `*_PETG.stl`, eller `material = "PETG"`, som har 0,3 mm spel.
- PETG rekommenderas framför PLA, eftersom PLA lättare spricker vid hörnen när det böjs.
- 0,2 mm lagerhöjd, 3 väggar och Textured PEI.

## Källor till måtten
- [Droix: Retroid Pocket Nova announced](https://droix.net/blogs/retroid-pocket-nova-announced/), 169,9 × 84,1 × 15,6 mm, 255 g
- [PC Guide: specs and accessories](https://www.pcguide.com/news/retroid-demos-pocket-nova-43-handheld-as-price-tag-pre-order-bonus-specs-and-accessories-revealed/)
- [Retro Catalog](https://retrocatalog.com/retro-handhelds/retroid-pocket-nova), 15,6–26,3 mm, platt respektive bucklig baksida
- [Retrododo review](https://retrododo.com/retroid-pocket-nova-review/) och [Droix review](https://droix.net/blogs/retroid-pocket-nova-review/), som anger USB-C och microSD på underkanten
