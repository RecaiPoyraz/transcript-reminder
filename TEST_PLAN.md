# Test plan

## Automated

- State machine debounce and meeting start/end.
- No duplicate start for repeated positive samples.
- Confirmation applies only to current meeting.
- Snooze fires only for the active meeting session.
- CSV parser handles quoted commas and escaped quotes.
- Teams main window without meeting/call evidence does not trigger.
- Swedish locale selection and English fallback.

## Windows manual matrix

1. Teams closed.
2. Teams open at main window, no meeting.
3. Join scheduled meeting.
4. Start Meet now/ad-hoc meeting.
5. Meeting window minimized.
6. Camera off and microphone muted.
7. Leave and rapidly rejoin.
8. Two successive meetings.
9. Click Yes, No, close and every snooze value.
10. End during snooze.
11. Launch twice; verify one instance.
12. Restart after enabling/disabling autostart.
13. Install/uninstall without admin.
14. Notification center and sound with Focus/Do Not Disturb.
15. Managed SmartScreen/application-control behavior.

## macOS manual matrix

Repeat functional cases plus:

- menu-bar icon and panel placement;
- Accessibility permission denied/granted/revoked;
- app in Downloads versus Applications;
- LaunchAgent login start;
- DMG drag install;
- notification permission and Focus mode;
- signing/notarization/Gatekeeper.

## Möten och påminnelser i 0.3.5

- Kör Windows-installationen och kontrollera att **Installera** blir **Installerar…** samt inte går att klicka under installationen. Kontrollera sedan att knappen visar **Avsluta** och att den ibockade startrutan startar appen när du väljer knappen.
- Flytta Teams- och Zoom-mötesfönster mellan två skärmar och anslut till möte. Kontrollera att panelen öppnas på samma skärm. Upprepa med ett webbmöte i det aktiva Chrome- eller Edge-fönstret. Om mötesfönstret inte går att hitta ska panelen använda sin vanliga placering.
- Kontrollera att påminnelseljudet spelas två gånger i följd och att klick på panelens knappar, ikonen och högerklicksmenyn ger ett kort klickljud.
- Vänsterklicka på ikonen två gånger. Panelen ska först visas och sedan döljas. Visa panelen igen och klicka på ett annat fönster; panelen ska döljas. Högerklicka på ikonen och kontrollera att **Avsluta** finns där och saknas i panelen.

Upprepa på Windows och macOS. För varje klient, öppna startsidan, gå till förhandsgranskningen och anslut sedan till ett verkligt möte. Kontrollera att panelen visas först efter anslutningen och att status går tillbaka till inaktiv efter att du lämnat.

| Klient | Prova även |
| --- | --- |
| Teams-appen | Schemalagt möte, direktmöte, minimerat fönster, kamera av och mikrofon av. |
| Zoom-appen | Starta och anslut till möte, vänta i väntrum och stäng mötet. |
| Teams, Zoom och Meet i Chrome och Edge | Ladda tillägget från release-ZIP, byt flik, stäng mötesfliken och starta om webbläsaren. Kontrollera att ett möte fungerar även när skrivbordsapparna är stängda. |
| Google Meet som installerad webbapp | Installera tillägget i samma profil, öppna webbappen och gå med i ett möte. |

- Välj **Nej, påminn om 2 min**. Kontrollera att frågan återkommer efter två minuter. Välj Nej igen, lämna mötet och kontrollera att ingen ny fråga visas när tiden löper ut.
- Välj **Behövs inte** när en påminnelse är aktiv. Kontrollera att panelen förblir stängd även efter väntetiden. Lämna mötet, invänta inaktiv status och anslut till nästa möte. En ny fråga ska visas.
- Upprepa med **Ja** och med de valbara uppskjutningstiderna. Kontrollera att ett bekräftat eller avslutat möte inte får en gammal påminnelse.
- Kör ett Teams-möte i skrivbordsappen med webbtillägget avstängt. Kontrollera sedan samma flöde med tillägget aktiverat och en vanlig webbsida öppen.

## Acceptance evidence

For each build retain version, commit SHA, OS version, meeting client or browser version, package hash and pass/fail notes. Never include meeting title, attendee or content in evidence.
