# 🌦️ Lietuvos orai

Android programėlė, rodanti Lietuvos orus žemėlapyje. Orų duomenys imami iš [api.meteo.lt](https://api.meteo.lt): vietovių sąrašas, ilgalaikės prognozės ir naujausi meteorologijos stočių matavimai. Žemėlapis yra [OpenStreetMap](https://www.openstreetmap.org), rodomas su biblioteka [osmdroid](https://github.com/osmdroid/osmdroid). Prisijungiama per [Firebase Authentication](https://firebase.google.com/docs/auth) el. paštu ir slaptažodžiu. Orų duomenis gali užklausti tik prisijungę vartotojai.

## Ekrano nuotraukos

| Prisijungimas | Žemėlapis | Orų skydelis |
|---|---|---|
| ![Prisijungimas](docs/screenshots/login.png) | ![Žemėlapis](docs/screenshots/map.png) | ![Orų skydelis](docs/screenshots/weather.png) |

## Funkcijos

- **Prisijungimas ir registracija** el. paštu ir slaptažodžiu (Firebase Authentication). Prisijungus programėlė tai įsimena, todėl kitą kartą iškart atidaromas žemėlapis.
- **API tik prisijungusiems.** Visos meteo.lt užklausos eina per vieną funkciją, kuri užklausos nesiunčia, jei vartotojas neprisijungęs. Ji taip pat patikrina prisijungimą su Firebase: išjungtos, ištrintos ar atšauktos paskyros atjungiamos ir nukreipiamos į prisijungimo ekraną.
- **Žemėlapis su ~2444 vietovėmis** (OpenStreetMap), daugiausia Lietuvoje, kelios kaimyninėse šalyse (pvz., Ryga, Varšuva). Kad žemėlapis veiktų sklandžiai, vienu metu rodoma ne daugiau kaip 500 žymeklių, tolygiai atrinktų iš sąrašo. Kiek vietovių rodoma, matyti po paieškos juosta.
- **Filtravimas pagal savivaldybę ir paieška pagal pavadinimą.** Paieška neskiria didžiųjų ir mažųjų raidžių, abu filtrai veikia kartu, o žemėlapis priartinamas prie rastų vietovių.
- **Orų skydelis** paspaudus vietovę:
  - dabartinės sąlygos: temperatūra, kaip jaučiasi, orų būklė, vėjas ir gūsiai su krypties rodykle, santykinė drėgmė, slėgis jūros lygyje, krituliai;
  - artimiausių 24 valandų prognozė;
  - savaitės temperatūros grafikas.
  Antraštės spalvos ir ikonos priklauso nuo orų ir nuo to, ar vietovėje diena, ar naktis.
- **Gyvi matavimai:** sluoksnis su naujausiomis meteorologijos stočių išmatuotomis temperatūromis (~50 stočių), spalvotomis pagal temperatūrą (mėlyna šalta, raudona šilta).
- **„Orai šalia manęs“:** nustato jūsų vietą, randa artimiausią vietovę ir atidaro jos prognozę.
- **Atsijungimas** vienu mygtuku.

## Reikalavimai

- **Android Studio Rabbit 2 (2026.2.2)** ar naujesnė (projektas naudoja AGP 9.5.3 ir Gradle 9.6.0).
- **JDK 17 ar naujesnis.** Tinka su Android Studio įdiegtas JDK (JetBrains Runtime).
- **Android SDK Platform 37** (`compileSdk`/`targetSdk` 37), įdiegiama per SDK Manager.
- **Įrenginys arba emuliatorius su Android 7.0 (API 24) ar naujesne versija** (`minSdk 24`), su interneto ryšiu.
- **Firebase paskyra** (užtenka nemokamo Spark plano).

## Paruošimas

Programėlei reikalingas jūsų Firebase projektas:

1. Atidarykite [Firebase konsolę](https://console.firebase.google.com) ir sukurkite naują projektą (**Add project**). Google Analytics nebūtina.
2. Projekte pridėkite Android programėlę (**Add app → Android**), kurios paketo pavadinimas yra `com.example.mipt_pd_5`. SHA-1 nereikalingas.
3. Atsisiųskite `google-services.json` ir įdėkite jį į `app/` aplanką (`app/google-services.json`).
4. Įjunkite prisijungimą el. paštu: **Build → Authentication → Get started → Sign-in method → Email/Password → Enable → Save**.

## Kompiliavimas ir paleidimas

### Android Studio

1. **File → Open** ir pasirinkite projekto aplanką.
2. Palaukite, kol baigsis Gradle sinchronizacija.
3. Sukurkite emuliatorių (**Device Manager**) arba prijunkite telefoną su įjungtu USB derinimu.
4. Spauskite **Run ▶** (konfigūracija `app`).

### Komandinė eilutė

```bash
./gradlew assembleDebug          # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug           # įdiegia į prijungtą įrenginį ar emuliatorių
./gradlew testDebugUnitTest      # unit testai (MeteoLogicTest)
```

### Emuliatoriaus vieta

Emuliatorius pagal nutylėjimą „yra“ Kalifornijoje, todėl „Orai šalia manęs“ rastų tik artimiausią Lietuvos vietovę. Lietuvos vietą nustatykite taip:

1. Emuliatoriaus šoninėje juostoje spauskite **⋯** (**Extended Controls**).
2. Pasirinkite **Location**.
3. Žemėlapyje paieškokite, pvz., „Vilnius“, arba įveskite koordinates (pvz., 54.6872, 25.2797).
4. Spauskite **Set Location**.

Programėlė pirmiausia naudoja GPS, todėl nauja vieta įsigalioja iškart. Jei vietos gauti nepavyksta, naudojama paskutinė žinoma vieta.

## Naudojimas

### Prisijungimo ekranas

- Įveskite el. paštą ir slaptažodį ir spauskite **Prisijungti**.
- Jei paskyros dar neturite, įveskite duomenis ir spauskite **Sukurti paskyrą**. Firebase reikalauja bent 6 simbolių slaptažodžio.
- Klaidos (pvz., neteisingas slaptažodis, jau užimtas el. paštas) rodomos trumpu pranešimu ekrano apačioje.

### Žemėlapis

- **Paieškos juosta** (viršuje): įveskite vietovės pavadinimą arba jo dalį, ir žemėlapis filtruojamas jums rašant.
- **Savivaldybės mygtukas** („Visos savivaldybės“): atidaro savivaldybių sąrašą. Filtrą panaikinsite paspaudę ✕ ant mygtuko arba sąraše pasirinkę „Visos savivaldybės“.
- **Gyvi matavimai**: įjungia arba išjungia stočių temperatūrų sluoksnį. Paspaudę ant stoties žymeklio pamatysite stoties pavadinimą ir temperatūrą.
- **Vietovių skaičius** (po mygtukais): rodo, kiek vietovių atitinka filtrą. Jei jų daugiau nei 500, rodoma „Rodoma X iš Y · patikslinkite paiešką“.
- **Orai šalia manęs** (apačioje dešinėje): pirmą kartą paprašys vietos leidimo. Tada žemėlapis priartinamas prie artimiausios vietovės ir atidaromas jos orų skydelis.
- **Atsijungimo mygtukas** (paieškos juostos dešinėje): atjungia ir grąžina į prisijungimo ekraną.
- Žemėlapį galima tempti ir artinti dviem pirštais.

### Orų skydelis

Atidaromas paspaudus vietovės žymeklį arba „Orai šalia manęs“. Uždaromas nubraukus žemyn.

- **Antraštė**: vietovė, savivaldybė, dabartinė temperatūra, orų būklė ir kaip jaučiasi temperatūra.
- **Keturios kortelės**: vėjas (greitis, kryptis, gūsiai), drėgmė, slėgis, krituliai.
- **Artimiausios 24 val.**: slenkama juosta su valanda, orų ikona ir temperatūra. Pirmoji („Dabar“) paryškinta.
- **Temperatūra per savaitę**: grafikas su savaitės dienomis, aukščiausia ir žemiausia temperatūra. Taškas rodo dabartinę temperatūrą.

## Projekto struktūra

Kodas yra `app/src/main/java/com/example/mipt_pd_5/`:

- `LoginActivity.kt`: prisijungimo ir registracijos ekranas (Firebase Authentication), paleidžiamas pirmas.
- `MainActivity.kt`: žemėlapis, vietovių žymekliai, filtrai, gyvų matavimų sluoksnis, „Orai šalia manęs“ ir atsijungimas.
- `MeteoApi.kt`: meteo.lt užklausos su prisijungimo patikra, duomenų modeliai ir pagalbinės funkcijos (filtravimas, artimiausia vietovė, orų būklių pavadinimai ir ikonos, temperatūros spalva, dienos ir nakties nustatymas).
- `WeatherSheet.kt`: orų skydelis (bottom sheet) ir temperatūros grafiko vaizdas `TempChartView`.

Kiti failai:

- `app/src/main/res/layout/`: `activity_login.xml`, `activity_main.xml`, `sheet_weather.xml`.
- `app/src/test/java/com/example/mipt_pd_5/MeteoLogicTest.kt`: unit testai `MeteoApi.kt` pagalbinėms funkcijoms (11 testų).

## Naudojamos bibliotekos

| Biblioteka | Versija | Paskirtis |
|---|---|---|
| Firebase Authentication (BoM) | 34.19.0 | Prisijungimas el. paštu ir slaptažodžiu |
| osmdroid-android | 6.1.20 | OpenStreetMap žemėlapis |
| kotlinx-coroutines-android | 1.11.0 | Užklausos fone |
| Material Components | 1.14.0 | Material 3 vartotojo sąsaja |
| AndroidX AppCompat, Core KTX, Activity KTX, ConstraintLayout | 1.8.0 / 1.19.1 / 1.13.0 / 2.2.2 | Android pagrindas |
| JUnit | 4.13.2 | Unit testai |

HTTP užklausos daromos standartiniu `HttpURLConnection`, o JSON skaitomas su `org.json`, todėl papildomų tinklo bibliotekų nėra.

## Duomenų šaltiniai ir autorystė

- **Orų duomenys:** [Lietuvos hidrometeorologijos tarnyba](https://www.meteo.lt), per [api.meteo.lt](https://api.meteo.lt). Naudojami `/places`, `/places/{code}/forecasts/long-term`, `/stations` ir `/stations/{code}/observations/latest`. API leidžia iki 180 užklausų per minutę iš vieno IP adreso.
- **Žemėlapis:** © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors. Autorystės užrašas rodomas žemėlapio kampe.

## Kodo peržiūra

Peržiūros data: 2026-12-08. Apimtis: visas `app/src/main` (`MeteoApi.kt`, `MainActivity.kt`, `LoginActivity.kt`, `WeatherSheet.kt`, maketai, manifestas, atsarginių kopijų taisyklės) ir Gradle failai. Pagrindinis tikrintas reikalavimas: **API užklausas gali siųsti tik prisijungę vartotojai.**

### Kas padaryta

1. Perskaityti visi kodo, maketų, resursų, manifesto ir Gradle failai.
2. Patikrintas veikiantis meteo.lt API, kad būtų galima įvertinti problemų mastą:
   - `/stations` grąžina **52** stotis, todėl gyvų matavimų sluoksnis siunčia 53 užklausas (sąrašas ir po vieną kiekvienai stočiai);
   - `/places` grąžina **2444** vietoves, apie **450 KB** JSON;
   - API siunčia `X-RateLimit-Limit: 180`, t. y. iki 180 užklausų per minutę iš vieno IP.
3. Išardžius osmdroid 6.1.20 klasę `DefaultConfigurationProvider` patikrinta, kur biblioteka laiko žemėlapio plytelių podėlį. Tuo remiasi 10 punktas.
4. Sudarytas toliau pateiktas problemų sąrašas pagal svarbą.
5. Ištaisytos dvi svarbiausios problemos (#1 ir #2) nedideliais pakeitimais.
6. Paleista `./gradlew assembleDebug testDebugUnitTest`: **BUILD SUCCESSFUL**, visi 11 `MeteoLogicTest` testų praėjo.
7. Naujas unit testas nepridėtas, nes nė vienas pataisymas nėra gryna logika: #1 priklauso nuo Firebase, #2 nuo to, kurioje gijoje vykdomas kodas.

Pataisymai patikrinti tik kompiliavimu ir esamais testais, ne įrenginyje ar emuliatoriuje.

### Rastos problemos (svarbiausios pirmos)

| # | Svarba | Kur | Problema ir pasekmė | Siūlomas sprendimas |
|---|---|---|---|---|
| 1 | **Aukšta**, ✅ ištaisyta | `MeteoApi.kt` `get()` | Prisijungimo patikra žiūrėjo tik į telefone išsaugotą vartotoją (`currentUser != null`), kuris su Firebase niekada nepertikrinamas. Jei paskyra išjungta, ištrinta ar jos sesijos atšauktos, programėlė toliau siunčia API užklausas be galo. Tai pažeidžia prisijungimo reikalavimą. | Prieš kiekvieną užklausą patikrinti prisijungimo raktą su Firebase ir atjungti, jei paskyra nebegalioja. |
| 2 | **Vidutinė**, ✅ ištaisyta | `MeteoApi.kt` `fetchPlaces` / `fetchForecast` / `fetchLiveTemps` | Fone vyko tik atsisiuntimas, o JSON buvo skaitomas pagrindinėje (UI) gijoje. `/places` yra apie 450 KB. Programėlė stringa kiekvieną kartą paleidžiant ir pasukant ekraną, labiausiai pigiuose telefonuose. | Atsakymus skaityti `Dispatchers.Default`. |
| 3 | Vidutinė | `MeteoApi.kt` `fetchLiveTemps` | Vienu metu siunčiamos 53 užklausos, kai riba 180 per minutę, o pasukus ekraną viskas atsisiunčiama iš naujo. Nepavykusios stotys tyliai praleidžiamos, o `runCatching` taip pat paslepia korutinos atšaukimą. Po 3–4 pasukimų dalis stočių dingsta iš žemėlapio be jokio klaidos pranešimo. | Riboti vienu metu vykdomų užklausų skaičių su `Semaphore`, duomenis per pasukimą išlaikyti `ViewModel`, atšaukimo neslėpti. |
| 4 | Vidutinė | `MainActivity.kt` `weatherNearMe` | Vietos užklausos negalima atšaukti (`null` atšaukimo signalas) ir ji nesusieta su ekrano gyvavimo ciklu, todėl jos atsakymas gali ateiti jau uždarius ekraną (iki ~30 s). Keli paspaudimai ant mygtuko ar žymeklio atidaro kelis orų skydelius vieną ant kito. | Atšaukti užklausą `onDestroy` ir ignoruoti naujus paspaudimus, kol užklausa vykdoma. |
| 5 | Vidutinė | `LoginActivity.kt` `submit` | Pasukus ekraną prarandamas prisijungimo rezultato klausytojas. Jei ekranas pasukamas registracijos metu, liekama prisijungimo ekrane, o vėl paspaudus registraciją rodoma „email already in use“. | Tikrinti `auth.currentUser` `onStart` metode arba naudoti `AuthStateListener`. |
| 6 | Vidutinė (saugumas) | `AndroidManifest.xml` `allowBackup`, `res/xml/*_rules.xml` | Atsarginės kopijos įjungtos ir niekas neišskirta, todėl kartu su shared preferences kopijuojamas ir Firebase prisijungimas. Atkūrus kopiją ar perkėlus duomenis į naują telefoną, prisijungimas atkuriamas be slaptažodžio. | `cloud-backup` ir `device-transfer` taisyklėse išskirti `sharedpref`. Vien `allowBackup=false` Android 12+ nesustabdo perkėlimo į kitą įrenginį. |
| 7 | Žema | `MeteoApi.kt` `fetchForecast`, `WeatherSheet.kt` kortelės | Trūkstamos reikšmės tampa `NaN` (`optDouble`) ir rodomos kaip „NaN°“ ar „NaN m/s“. | Naudoti atsarginę reikšmę arba paslėpti kortelę. |
| 8 | Žema | `MainActivity.kt` `showLive` | Stoties pavadinimas įdėtas į formatavimo šabloną (`"${s.name}: %.1f °C".format(...)`). Pavadinimas su `%` sugadintų gyvų matavimų įkėlimą, ir būtų nupiešta tik dalis žymeklių. | `"${s.name}: ${"%.1f".format(s.temp)} °C"` |
| 9 | Žema | `MainActivity.kt` `badge` | Žemėlapio etiketė formatuojama atskirai nuo `deg()`, todėl gali rodyti „-0°“, kai orų skydelyje rodoma „0°“. | Naudoti `deg(t)`. |
| 10 | Žema | `MainActivity.kt` `onCreate` | osmdroid nustatymai neįkeliami (`Configuration.getInstance().load(...)` nekviečiamas), todėl plytelių podėlio vieta priklauso nuo numatytosios bibliotekos logikos. Android 10+ plytelės gali būti nesaugomos podėlyje, o tai prieštarauja OpenStreetMap plytelių naudojimo taisyklėms. Tikėtina, bet įrenginyje nepatvirtinta. | Prieš `setContentView` iškviesti `load(this, getPreferences(MODE_PRIVATE))`. |
| 11 | Žema | `MainActivity.kt` | Klaviatūros paieškos mygtukas nieko nedaro, nepavykus įkelti vietovių ekrane lieka „Kraunama…“ be galimybės bandyti iš naujo, gyvi matavimai niekada neatnaujinami, o dialogai pasukus ekraną palieka nutekėjusį langą. | Sutvarkyti kiekvieną atvejį ten, kur jis atsiranda. |
| 12 | Žema | `WeatherSheet.kt` `hourFmt`, `TempChartView` | Valandos ir vidurnakčio žymos rodomos pagal telefono laiko juostą, todėl už Lietuvos ribų valandos pasislenka. | Nustatyti laiko juostą `Europe/Vilnius`. |
| 13 | Architektūra | visa programėlė | meteo.lt API yra viešas, todėl prisijungimo reikalavimas užtikrinamas tik šioje programėlėje. Registracija atvira, el. pašto adresai netikrinami. | Jei reikalavimas tikrai svarbus, užklausas siųsti per serverį, kuris tikrina Firebase prisijungimo raktus, ir reikalauti el. pašto patvirtinimo. |

Patikrinta ir klaida nėra:

- `MainActivity` grįžimas iš `onCreate` anksčiau laiko nesukelia klaidos `onResume`/`onPause`, nes `finish()` iškvietus `onCreate` metode iškart pereinama į `onDestroy`.
- osmdroid `MapView` pats išsivalo, kai pašalinamas iš lango, todėl `onDetach()` kvietimas nereikalingas.

### Atlikti pataisymai

#### 1 pataisymas: prisijungimo patikra su Firebase prieš kiekvieną užklausą (problema #1)

`app/src/main/java/com/example/mipt_pd_5/MeteoApi.kt`, funkcijoje `get()`, per kurią eina visos API užklausos:

```kotlin
val user = checkNotNull(FirebaseAuth.getInstance().currentUser) { "Neprisijungęs vartotojas" }
// currentUser is only a local cache; this refreshes the ID token once it expires (~1 h), which fails for
// disabled/deleted/revoked accounts, so they stop sending requests instead of staying "logged in" forever.
try {
    Tasks.await(user.getIdToken(false))
} catch (e: ExecutionException) {
    if (e.cause is FirebaseAuthInvalidUserException) FirebaseAuth.getInstance().signOut()
    throw e.cause ?: e
}
```

- `getIdToken(false)` naudoja išsaugotą raktą, kol jis galioja, todėl į Firebase kreipiamasi maždaug kartą per valandą.
- Patikra vykdoma IO gijoje (`Dispatchers.IO`), kur blokuoti su `Tasks.await` leidžiama.
- Nauji importai: `com.google.android.gms.tasks.Tasks`, `com.google.firebase.auth.FirebaseAuthInvalidUserException`, `java.util.concurrent.ExecutionException`.

`app/src/main/java/com/example/mipt_pd_5/MainActivity.kt`, funkcijoje `load()`, kad patikros atjungtas vartotojas būtų nukreiptas į prisijungimo ekraną, o ne tik pamatytų pranešimą:

```kotlin
} catch (e: Exception) {
    if (FirebaseAuth.getInstance().currentUser == null) return@launch toLogin() // session revoked mid-use
    toast("Nepavyko gauti $what: ${e.message}")
}
```

#### 2 pataisymas: API atsakymai skaitomi ne pagrindinėje gijoje (problema #2)

`app/src/main/java/com/example/mipt_pd_5/MeteoApi.kt`:

- `fetchPlaces` ir `fetchForecast` dabar apgaubtos `withContext(Dispatchers.Default) { ... }`.
- `fetchLiveTemps` vietoj `coroutineScope` naudoja `withContext(Dispatchers.Default)`, todėl kiekvienos stoties `async` atsakymai taip pat skaitomi ne pagrindinėje gijoje.
- Pašalintas nebenaudojamas `kotlinx.coroutines.coroutineScope` importas.

### Kodėl būtent šie du

- **#1** yra vienintelė problema, pažeidžianti nustatytą reikalavimą. Pataisymas yra vienoje funkcijoje, per kurią eina visos užklausos, todėl apima visus kvietėjus.
- **#2** paliečia kiekvieną vartotoją kiekvieno paleidimo ir pasukimo metu, o pataisymas nedidelis.

Problemos #3–#13 paliktos kaip rekomendacijos.

### Patikrinimas

```
./gradlew assembleDebug testDebugUnitTest
BUILD SUCCESSFUL
MeteoLogicTest: tests="11" skipped="0" failures="0" errors="0"
```
