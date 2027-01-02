# Produktentscheidungen

Verbindliche Produktentscheidungen von Jin. Alle Agenten lesen diese Datei vor Refinement,
Design und Implementierung. Technische Entscheidungen stehen als ADR in `docs/architecture/adr/`.

Neue Einträge oben anfügen.

| Datum | Frage | Entscheidung | Begründung (kurz) | Issue |
|---|---|---|---|---|
| 2027-01-02 | Ankunftshinweis auf Android in v1.0.0? | Ja, freiwillig nach Erklärung und eigener Zustimmung. Check-in bleibt manuell. | Erinnert beim Gottesdienst vor Ort wie auf iOS. Ersetzt die Entscheidung vom 01.01. | HDT-388 |
| 2026-12-30 | Wie weist die App auf ungelesene Release Notes hin? | Unter 소식 gibt es die Kategorie 릴리스 노트 / Release Notes (`RELEASE_NOTE`) mit einem Smartphone und Aufwärtspfeil als Symbol. Tags sind optional. Für diese Kategorie gibt es nie einen externen Push, auch bei angepinnten Beiträgen. Die Glocke auf der Startseite zeigt nur dann einen roten Punkt, wenn reguläre Benachrichtigungen ungelesen sind. Release Notes beeinflussen weder die Markierung noch die Ansage der Glocke. In der 알림-Liste tragen ungelesene Release Notes einen lila Punkt und andere ungelesene Einträge einen roten. Das Öffnen der Liste allein ändert nichts. Die übrigen Push-Regeln bleiben unverändert. | Mitglieder können Updates und andere Nachrichten auf einen Blick unterscheiden. | [HDT-304](https://hanmaum.atlassian.net/browse/HDT-304) |
| 2026-12-10 | Wie ist 단기 사역 erreichbar? | Im 빠른 메뉴 direkt rechts neben 양육 das Segment 단기 사역 öffnen. | Ersetzt den Ausschluss in #327. Der allgemeine Eintrag 사역 bleibt gemäß #336 ausgeblendet. | #354 |
| 2026-12-17 | Wann wird die mobile App neu veröffentlicht? | Bei reinen Backend-Fixes nur den Server deployen. Kein TestFlight-Build und keine neue App-Version. App-Bugfixes bleiben auf `0.13.x` (z. B. `0.13.2`, `0.13.3`). Der Wechsel auf `0.14.0` erfordert Jins ausdrückliche Freigabe. | Serverkorrekturen sollen keine App-Releases auslösen. Jin entscheidet über den nächsten Minor-Wechsel. | — |
| 2026-12-09 | Form der 소개-Seite | Übersicht mit großen Karten untereinander, jede öffnet eine eigene Seite | Weitere Inhalte kommen als Karten dazu | #336 |
| 2026-12-09 | 사역 im 빠른 메뉴 auf 홈 | Entfällt, 사역 gibt es nur noch unter 소개 | Antwort F2 B | #336 |
| 2026-12-09 | Reiter 사역 in 나의 신청 확인하기 | Entfällt, nur 양육 bleibt | Für 사역 gibt es keine Anmeldung | #336 |
| 2026-12-09 | 사역-Selbstanmeldung | Entfällt ganz, auch in Server und Web | Funktion wird nicht angeboten | #336 |
| 2026-12-07 | Was passiert, wenn die Geräteabmeldung beim Logout nicht bestätigt wird? | Die App beendet die Sitzung lokal und sperrt Mitgliederdaten auch ohne Verbindung. Sie holt die Bereinigung der Push-Registrierung beim nächsten möglichen Kontakt nach. Bis dahin und bei bereits versandten Pushes kann das Gerät weiterhin Neuigkeitentitel anzeigen. | Der Logout bleibt auch bei Netzausfall möglich. | [#343 · A](https://github.com/HanmaumChurch/hanmaum-dn-mobile-app/issues/343#issuecomment-7490073994) |
| 2026-12-07 | Welche Veröffentlichungen gehören zum ersten Neuigkeiten-Push? | Der Durchstich in #338 umfasst sofort veröffentlichte Neuigkeiten. Push und Listeneintrag beim geplanten Sichtbarwerden folgen in [Server #461](https://github.com/HanmaumChurch/hanmaum-dn-server/issues/461). | Der erste Durchstich nutzt den bestehenden Veröffentlichungspfad. | [#343 · C](https://github.com/HanmaumChurch/hanmaum-dn-mobile-app/issues/343#issuecomment-7490073994) |
| 2026-12-07 | Wie erfahren Mitglieder von einem App-Update? | Nur Hinweis in der App beim Öffnen, kein externer Push | Antwort 1B | #337 |
| 2026-12-07 | RSVP-Pushes: auch bei neuem Event und an Mitglieder ohne Antwort? | Beides ja | Heute nur Terminänderung und Erinnerung an 미정 | #337 |
| 2026-12-07 | Was zählt der Badge an App-Icon und Glocke? | Ungelesene Benachrichtigungen; Öffnen der Liste setzt nicht zurück | Beide Zahlen gleich | #337 |
| 2026-12-07 | Wann fragt die App nach der Push-Erlaubnis und was passiert bei Ablehnung? | Beim ersten Start; bei Ablehnung Hinweis in den App-Einstellungen mit Weg in die Handy-Einstellungen, kein Pop-up | Zustimmung zum Vorschlag | #337 |
| YYYY-MM-DD | Beispiel: Push-Benachrichtigungen im MVP? | Nein, nur In-App; Push in v1.1 | Aufwand Store/APNs, MVP-Fokus | #0 |
