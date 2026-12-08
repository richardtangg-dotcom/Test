# Passagerar-TV

Android-app som visar **SVT Play** och **YouTube** på bilens skärm via **Android Auto**,
så att passageraren kan titta medan bilen körs. Appen visar de vanliga webbsidorna
(ingen inloggning eller API behövs) och styrs med **rattknapparna**, bilskärmen och mobilen.

> ⚠️ Videon är till för passageraren. Föraren får inte titta på den under körning –
> det är trafikfarligt och kan ge böter. Ljudet går som vanligt genom bilens högtalare.

## Så fungerar det

- Appen registrerar sig som en *navigationsapp* i Android Auto. Navigationsappar får rita
  fritt på bilskärmen (det är så kartor visas). Appen lägger en virtuell skärm på den ytan
  och visar webbsidan där.
- Appen är också en *mediakälla*. Då skickar bilen rattknapparna till appen:

| Ratt / bil              | Gör                                                     |
|-------------------------|---------------------------------------------------------|
| ⏯ Spela/Paus            | Spelar/pausar videon                                    |
| ⏭ Nästa                 | Hoppar 30 s framåt – eller nästa video (inställning)    |
| ⏮ Föregående            | Hoppar 10 s bakåt – eller föregående sida (inställning) |
| Röst: "spela X"         | Söker efter X på YouTube/SVT Play                       |

### Bilskärmen
- **Tryck** direkt på bilskärmen för att klicka på sidan.
- Knappar uppe: **SVT Play**, **YouTube**, **Sök**, **Meny** (nästa video, ±tid, Barnkanalen,
  ladda om, rattinställning).
- Knappar nere: **Panorera** (dra för att rulla sidan), **Spela/Paus**, **Tillbaka**, **Helskärm**.

### Mobilen (passageraren)
- Sökfält (bilens tangentbord är spärrat under körning – sök i mobilen i stället).
- Spela/paus, ±tid, nästa, tillbaka, helskärm, zoom (A−/A+) för bilskärmen.
- **Pekplatta**: dra med ett finger för att flytta en markör på bilskärmen, tryck för att klicka,
  dra med två fingrar för att rulla.
- Utan bil visas webbsidan i mobilen (bra för att testa).

## Installera

1. Ladda ner `PassagerarTV-x.y.apk` från **Releases** (`apk-dev` / `apk-latest`) eller
   fliken **Actions** i repot, och installera på mobilen.
2. Slå på **utvecklarläge i Android Auto** (krävs för appar utanför Play Butik):
   - Android Auto-inställningar (på mobilen: *Inställningar → Anslutna enheter → Android Auto*).
   - Tryck 10 gånger på **Version** längst ner → *Tillåt*.
   - Meny (⋮) → **Utvecklarinställningar** → bocka i **Okända källor**.
3. Anslut till bilen. Om appen inte syns: *Android Auto-inställningar → Anpassa startprogram*
   och bocka i **Passagerar-TV**.
4. Öppna **Passagerar-TV** på bilskärmen. Välj sedan gärna Passagerar-TV som mediakälla en gång
   (mediakortet i Android Auto) så går rattknapparna alltid till videon.

## Bra att veta

- Öppnar du Passagerar-TV tar den kartans plats på bilskärmen. Google Maps/Waze fortsätter
  vägvisningen i bakgrunden med röst och avfartskort.
- SVT Play fungerar bara i Sverige (geoblockering). En del program är krypterade; de fungerar
  om mobilens WebView stöder Widevine (nästan alla mobiler).
- Sidorna är vanliga webbsidor – om SVT eller YouTube ändrar dem kan knappen *Nästa video*
  behöva justeras (koden finns i `PlayerJs.kt`).
- Om bilskärmen visar för små/stora sidor: A−/A+ i mobilen, eller nyp på bilskärmen.

## Teknik

- Kotlin, Android Car App Library (`NavigationTemplate` + `SurfaceCallback`),
  `VirtualDisplay` + `Presentation` med en `WebView`, `MediaBrowserServiceCompat` + `MediaSessionCompat`.
- `PlayerHub` äger WebView:n och flyttar den mellan bilskärmen och mobilen.
- `PlayerJs` hittar `<video>` på sidan och ger kommandon för spela/paus/hoppa/nästa/helskärm.

Bygga själv: `./gradlew :passagerartv:assembleDebug` (kräver Android SDK, JDK 17).
