# Produktentscheidungen

Verbindliche Produktentscheidungen von Jin. Alle Agenten lesen diese Datei vor Refinement,
Design und Implementierung. Technische Entscheidungen stehen als ADR in `docs/architecture/adr/`.

Neue Einträge oben anfügen.

| Datum | Frage | Entscheidung | Begründung (kurz) | Issue |
|---|---|---|---|---|
| 2026-12-07 | Wie erfahren Mitglieder von einem App-Update? | Nur Hinweis in der App beim Öffnen, kein externer Push | Antwort 1B | #337 |
| 2026-12-07 | RSVP-Pushes: auch bei neuem Event und an Mitglieder ohne Antwort? | Beides ja | Heute nur Terminänderung und Erinnerung an 미정 | #337 |
| 2026-12-07 | Was zählt der Badge an App-Icon und Glocke? | Ungelesene Benachrichtigungen; Öffnen der Liste setzt nicht zurück | Beide Zahlen gleich | #337 |
| 2026-12-07 | Wann fragt die App nach der Push-Erlaubnis und was passiert bei Ablehnung? | Beim ersten Start; bei Ablehnung Hinweis in den App-Einstellungen mit Weg in die Handy-Einstellungen, kein Pop-up | Zustimmung zum Vorschlag | #337 |
| YYYY-MM-DD | Beispiel: Push-Benachrichtigungen im MVP? | Nein, nur In-App; Push in v1.1 | Aufwand Store/APNs, MVP-Fokus | #0 |
