# Transcript Reminder

[Svenska](README.md) · [English](README.en.md)

Transcript Reminder påminner dig om att starta transkriberingen när du går med i ett möte. Ikonen finns i meddelandefältet i Windows eller i menyraden på Mac. Du startar själv transkriberingen i mötesappen.

Appen och Windows-installationsprogrammet använder svenska när datorns användarspråk är svenska. För engelska och andra språk visas engelska texter.

## Så ser påminnelsen ut

<img src="docs/screenshots/reminder-panel-en.png" alt="Engelsk förhandsbild av påminnelsen under ett möte" width="360">

Bilden visar den engelska panelen med valen för att bekräfta, skjuta upp eller hoppa över transkribering för mötet.

## Mötesstöd i 0.3.5

| Mötestjänst | Skrivbordsapp på Windows och macOS | Webb i Chrome och Edge |
| --- | --- | --- |
| Microsoft Teams | Ingår | Kräver webbtillägget |
| Zoom | Ingår | Kräver webbtillägget |
| Google Meet | Installerad webbapp (PWA) i Chrome eller Edge med webbtillägget | Kräver webbtillägget |

Appen känner igen när du är inne i mötet. Vilka signaler mötesappen exponerar kan ändras vid uppdateringar och när fönstret minimeras. Webbtillägget stöder Chrome och Edge på datorn. Safari, Firefox och mobila webbläsare saknar stöd i den här versionen.

Vänsterklicka på ikonen för att visa eller dölja panelen. Klick utanför panelen döljer den. **Avsluta** finns i ikonens högerklicksmeny.

Vid flera skärmar försöker appen visa påminnelsepanelen på skärmen med mötesfönstret. Om fönstret inte kan hittas används den vanliga placeringen. För webbmöten används det aktiva Chrome- eller Edge-fönstret när det går att identifiera. Operativsystemet bestämmer var systemikonen och systemnotiser visas. Påminnelseljudet spelas två gånger i följd; klick i appen ger ett kort klickljud.

## Installera appen

Hämta filerna under **Assets** i [version 0.3.5](https://github.com/RecaiPoyraz/transcript-reminder/releases/tag/v0.3.5). Appen behöver vara igång när mötet startar. Välj gärna **Starta vid inloggning** i appens panel efter installationen. Testpaketen är osignerade.

[Komplett paket](https://github.com/RecaiPoyraz/transcript-reminder/releases/download/v0.3.5/TranscriptReminder-0.3.5-complete.zip) innehåller källkod, guider, checksummor och alla installationsfiler. Hämta i stället bara filen för din plattform om du vill installera appen direkt.

### Windows 11

1. Hämta [Windows-Setup.exe](https://github.com/RecaiPoyraz/transcript-reminder/releases/download/v0.3.5/TranscriptReminder-0.3.5-Windows-Setup.exe) för Windows 11 x64.
2. Om Windows visar valet **Avblockera** för filen du just hämtade, högerklicka på EXE-filen och välj **Egenskaper → Allmänt**. Markera **Avblockera** längst ned och välj **Verkställ** eller **OK**. Fortsätt direkt om valet saknas.
3. Öppna filen och välj **Installera**. Knappen visar **Installerar…** och är inaktiv medan installationen pågår. När installationen är klar är **Starta Transcript Reminder** ibockad. Välj **Avsluta** för att stänga installationsfönstret och starta appen.
4. Leta efter appens ikon i meddelandefältet nere till höger vid klockan. Klicka på ikonen för att öppna panelen.

Installationen sparar `TranscriptReminder-install-*.log` i **Hämtade filer** om du behöver felsöka. [Windows.msi](https://github.com/RecaiPoyraz/transcript-reminder/releases/download/v0.3.5/TranscriptReminder-0.3.5-Windows.msi) finns för separat installation. Den kan loggas med `msiexec /i "<paket.msi>" /L*v "<sökväg till logg>"`.

**Om ikonen är dold i Windows:** Klicka på **^** vid klockan och leta i listan med dolda ikoner. Du kan dra ikonen till den synliga delen av meddelandefältet. För att visa den permanent, öppna **Inställningar → Anpassning → Aktivitetsfält → Andra ikoner i systemfältet** och slå på **Transcript Reminder**. På vissa Windows 11-versioner heter avsnittet **Överflöde i aktivitetsfältets hörn**. Om ikonen saknas även i listan med dolda ikoner, starta appen från Start-menyn och kontrollera att den körs i Aktivitetshanteraren. Installationsloggen i Hämtade filer hjälper vid fortsatt felsökning.

### Mac med Apple-chip

1. Hämta [macOS.dmg](https://github.com/RecaiPoyraz/transcript-reminder/releases/download/v0.3.5/TranscriptReminder-0.3.5-macOS.dmg). Öppna filen och dra **Transcript Reminder** till **Program**.
2. Öppna appen från **Program**. Ikonen visas i menyraden högst upp. Appen visas normalt inte i Dock.
3. Om macOS stoppar den osignerade appen, försök öppna den en gång och gå sedan till **Systeminställningar → Integritet och säkerhet**. Rulla ned till säkerhetsavsnittet och välj **Öppna ändå** för Transcript Reminder. Bekräfta med lösenord eller Touch ID om macOS frågar och öppna appen igen.
4. För möten i Teams- eller Zoom-appen, gå till **Systeminställningar → Integritet och säkerhet → Hjälpmedel**. Lägg till **Transcript Reminder** från **Program** med **+** om den saknas, slå på reglaget och starta om appen vid behov.

Inställningen **FileVault** gäller diskkryptering. Inställningarna som behövs här finns under **Integritet och säkerhet**. Hjälpmedelsåtkomsten används för att känna igen mötesknappar i Teams och Zoom på Mac.

### Webbtillägg för Chrome och Edge

Tillägget behövs för **Teams, Zoom och Google Meet på webben**, även Google Meet installerad som webbapp. Det gäller **Google Chrome och Microsoft Edge på datorn**. Safari, Firefox och mobila webbläsare stöds inte i 0.3.5.

1. Installera och öppna Transcript Reminder enligt stegen ovan.
2. Hämta [Browser.zip](https://github.com/RecaiPoyraz/transcript-reminder/releases/download/v0.3.5/TranscriptReminder-0.3.5-Browser.zip) och packa upp den i en mapp som du behåller.
3. Öppna `chrome://extensions` i Chrome eller `edge://extensions` i Edge. Slå på **Utvecklarläge** och välj **Läs in okomprimerat** (*Load unpacked*). Välj mappen som innehåller `manifest.json`.
4. Öppna eller ladda om mötesfliken och gå med i mötet. Om Google Meet är installerad som webbapp ska tillägget finnas i samma webbläsarprofil. Stäng och öppna webbappen igen om den redan kördes.

Installera tillägget i varje Chrome- eller Edge-profil där du har möten. På en hanterad dator kan organisationens tilläggspolicy styra installationen.

## Svara på en påminnelse

| Ditt val | Vad händer? |
| --- | --- |
| **Ja** | Bekräftar att du startat transkriberingen. Påminnelserna upphör för mötet. |
| **Nej, påminn om 2 min** | Stänger panelen. Frågan återkommer efter två minuter om samma möte fortfarande pågår. |
| **Behövs inte** | Hoppar över transkriberingen för det här mötet. Vid nästa upptäckta möte kommer frågan igen. |
| **Påminn mig om** | Skjuter upp frågan med det valda antalet minuter. |

## Utveckling

Bygg med JDK 21 och Gradle 8.10.2. Följande kommandon kör testerna för appen respektive tillägget och startar appen i simulerat mötesläge.

```bash
./gradlew test
node --test browser-extension/tests/*.test.js
./gradlew run --args="--allow-without-autostart --simulate-meeting"
```

Bygg med `./gradlew packageReleaseMsi` på Windows och kör `./packaging/windows/build-setup.ps1` för EXE-filen. På macOS används `./gradlew packageReleaseDmg`. Paketmetadata på macOS använder version `1.0.0` för Composes versionskontroll. Appens Om-panel visar projektversionen.

I `src/main/kotlin` finns mötesdetektering, påminnelser och användargränssnitt. Webbtillägget finns i `browser-extension`. Testplanen innehåller kontroller för verkliga möten på respektive plattform. [Manuell testplan](TEST_PLAN.md) · [Integritet och säkerhet](SECURITY_PRIVACY.md)

## Licens

Projektets egen kod är tillgänglig under [MIT-licensen](LICENSE). Du får använda, kopiera, ändra och dela egna kopior enligt licensvillkoren. Licensen ger ingen skrivåtkomst till detta GitHub-repo; den styrs separat av repoägaren. Licenstexten finns även med i appens och webbtilläggets paket. Tredjepartskomponenter behåller sina egna licenser.
