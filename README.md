# Bambu Live

Android-app med hemskärmswidget som visar din **Bambu Lab P2S** live via **Bambu Cloud**.

## Funktioner

- **Inloggning med Bambu-kontot** (inkl. e-postkod och tvåstegsverifiering).
- **Status var du än är** via Bambu Clouds MQTT: status, procent, tid kvar, lager, temperaturer.
- **Live-kamera** i appen (RTSPS från skrivaren, port 322).
- **Widget** med kamerabild/omslagsbild, förlopp, tid kvar och temperaturer.
  - *Live-widget på*: en förgrundstjänst håller anslutningen öppen och uppdaterar widgeten var 5:e sekund.
  - *Av*: widgeten uppdateras var 15:e minut, eller när du trycker på ⟳.

## Viktigt om kameran

Bambu skickar **inte** kamerabilden via sitt moln till tredjepartsappar (deras molnvideo
använder ett stängt P2P-protokoll). Därför gäller:

- **Status och widget** fungerar överallt via molnet.
- **Live-video** fungerar när mobilen är på **samma WiFi** som skrivaren. Slå på
  **LAN Mode Liveview** på skrivaren (Inställningar → Nätverk). Åtkomstkoden hämtas från kontot
  och IP-adressen från skrivarens egna rapporter; båda går att ändra under *Kamerainställningar*.
- Medan videon visas sparas en bild var 10:e sekund som widgeten visar. Utan färsk kamerabild
  visar widgeten omslagsbilden för den aktuella utskriften från Bambu Cloud.

## Installera

Varje push bygger en APK med GitHub Actions:

1. Gå till **Releases** i repot (eller fliken **Actions** → senaste körningen → *BambuLive-apk*).
2. Ladda ner `BambuLive.apk` på mobilen och installera (tillåt "installera okända appar").
3. Öppna appen, logga in och välj skrivare.
4. Håll in på hemskärmen → **Widgetar** → **Bambu Live**.

Bygga själv: `./gradlew assembleDebug` (kräver Android SDK, JDK 17).

## Teknik

- Kotlin, Jetpack Compose, Glance (widget), Media3/ExoPlayer (RTSP), Eclipse Paho (MQTT), OkHttp.
- `RtspsProxy` är en liten lokal proxy som sköter TLS mot skrivarens självsignerade certifikat,
  eftersom ExoPlayer bara kan vanlig RTSP.
- Bambu Clouds API är inofficiellt och kan ändras av Bambu Lab.

## Antigravity-app

Modulen `antigravity/` är en liten separat app (**Antigravity**, med Antigravity-loggan som ikon)
som visar <https://antigravity.google.com/remote?project=outside-of-project> i helskärm, utan
webbläsarens adressfält och menyer, så att sidan ser ut som en egen app.

- Inloggning sparas mellan gångerna (cookies). Fönster som sidan öppnar, t.ex. Google-inloggning,
  visas ovanpå och stängs automatiskt.
- Androids navigeringsfält (⦀ ◯ ‹) syns alltid längst ner. Statusfältet är dolt men kan
  visas tillfälligt genom att svepa nedåt från toppen. Bakåt går bakåt på sidan.
- **Widget** i samma stil som Claude Code-widgeten (håll in på hemskärmen → Widgetar → Antigravity):
  - **Antigravity** (övre knappen) öppnar appen där du var.
  - **`</>`** öppnar appen på startsidan (`remote?project=outside-of-project`).
  - **Sök** öppnar Remote-översikten (`antigravity.google.com/remote`).
- Byggs i samma körning och läggs upp som `Antigravity-<version>.apk` under **Releases**.
