# Bilbio – YouTube på bilskärmen (Volvo XC90 2016 m.fl.)

Android-app som visar YouTube på bilens skärm via **Android Auto**. Den är gjord för när bilen står
parkerad, t.ex. under laddning, och **täcker bilden automatiskt när bilen rör sig** (ljudet fortsätter).

## Så fungerar det

Volvos Sensus-system i XC90 2016 kan inte installera egna appar. Men bilen har stöd för
**Android Auto**, och Android Auto ger navigationsappar en egen yta på bilskärmen att rita på (där kartan
brukar vara). Bilbio registrerar sig som en sådan app och visar i stället **m.youtube.com** i en WebView på den ytan.
Tryck och svep på bilskärmen skickas vidare till sidan, så du kan söka, scrolla och välja video
direkt på bilskärmen. Ljudet går genom bilens högtalare som vanligt via Android Auto.

## Krav

- **Android Auto i bilen.** XC90 2016 fick Android Auto via en uppdatering av Sensus (2017).
  Syns inte Android Auto när du kopplar in mobilen med USB-kabel: be Volvo-verkstaden uppdatera Sensus.
  Använd USB-uttaget i mittkonsolen och en bra kabel.
- En Android-mobil (Android 8 eller senare).

## Installera

1. Ladda ner `Bilbio-x.y.apk` från **Releases** (`bilbio-latest` / `bilbio-dev`) på mobilen och installera.
2. Öppna Bilbio på mobilen och tryck **Tillåt plats**.
3. **Slå på okända källor i Android Auto** (behövs för appar utanför Play Butik):
   - Inställningar → Android Auto → scrolla ner och tryck 10 gånger på **Version** → OK.
   - Tre prickar → **Inställningar för utvecklare** → bocka i **Okända källor**.
4. Koppla in mobilen i bilen. **Bilbio** finns bland apparna på bilskärmen.

## Använda

- **Bilskärmen:** YouTube som på en mobil. Knapparna i hörnet: ← bakåt, ⌂ hem, ▶❚❚ spela/paus, Aa textstorlek.
- **Från mobilen:** i YouTube-appen, tryck **Dela → Bilbio**, så öppnas videon på bilskärmen.
  Du kan också klistra in en länk i Bilbio på mobilen.
- När du växlar till t.ex. kartan fortsätter ljudet; videon finns kvar när du går tillbaka till Bilbio.

## Säkerhet

Att titta på video medan man kör är farligt och olagligt. Bilbio läser hastigheten från bilen (om Android Auto
delar den) och från mobilens GPS. Över ca 5 km/h täcks bilden med en svart skylt och pekningar ignoreras.
Bilden visas igen först när bilen har stått still i 10 sekunder. Utan platsbehörighet visas ingen bild alls.

## Begränsningar

- Inloggning med Google-konto fungerar oftast inte i en inbäddad webbläsare (Google blockerar det),
  så du ser YouTube utan att vara inloggad. Använd *Dela → Bilbio* från YouTube-appen för dina egna listor.
- Reklam visas som på vanliga m.youtube.com.
- Android Auto-ytan på bilskärmen har ganska låg upplösning, så använd **Aa** för större text.
- Bygger på att Android Auto tillåter "okända källor" – Google kan ändra det.

## Teknik

- `car/BilbioCarAppService` – Car App Library, kategori NAVIGATION (ger en egen yta på bilskärmen).
- `car/CarRenderer` – lägger en `VirtualDisplay` på ytan och visar en `Presentation` där.
- `car/CarPresentation` – WebView med m.youtube.com, helskärmsvideo och omvandling av Android Autos
  klick/scroll till vanliga touch-händelser.
- `SpeedGuard` – bilens hastighet (`CarInfo`) + GPS, döljer bilden vid körning.
