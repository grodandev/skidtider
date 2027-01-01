# Skidtider

Android-app med starttider och tv-kanaler för världscupen i skidskytte och längdskidor 2026/27.
Två flikar: **Skidskytte** och **Längdskidor**.

## Tiderna

Alla tider finns i [`data/skidtider.json`](data/skidtider.json). Filen används på två sätt:

- Den byggs in i appen, så att appen fungerar utan nät.
- Appen hämtar den från
  `https://raw.githubusercontent.com/grodandev/skidtider/main/data/skidtider.json`
  när den öppnas och när man drar nedåt i listan. Ändras filen här på GitHub
  syns ändringen i appen utan att appen behöver byggas om.

Ett schemalagt jobb kontrollerar varje vecka tiderna mot IBU (biathlonworld.com,
biathlonresults.com) och FIS (fis-ski.com, snow-online.com) och uppdaterar filen
när något har ändrats.

### Format

- Alla tider är svensk tid (`"timezone": "Europe/Stockholm"`), skrivna `HH:MM`.
- `updated` sätts till tidpunkten för varje ändring. Appen visar den sparade
  versionen med senast `updated` tills nästa hämtning är klar.
- Skidskytte: varje lopp har `group` (`W` damer, `M` herrar, `X` mix) och en starttid.
- Längdskidor: varje lopp har `tech` (`C` klassisk, `F` fristil, `X` båda) och en
  eller flera starttider med `label` (`W` dam, `M` herr, `Q` kval, `F` final).
- `previous` (valfritt): `date` och `times` före den senaste ändringen. Appen visar
  då "Ändrad tid" och den tidigare tiden tills loppet är klart.
- `tv` per tävlingsort anger kanalen.

## Bygga

Öppna mappen i Android Studio, eller:

```bash
./gradlew assembleDebug
```
