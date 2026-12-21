# Reproduzierbare Datenschutz-Vorschau

Der Generator baut die Datenschutzerklärung der Gemeinde als statische Seiten:
Koreanisch unter `/` und Englisch unter `/en/`. Er braucht nur Python 3 und liest
`privacy-policy.ko.draft.md` und `privacy-policy.en.draft.md` im übergeordneten
Verzeichnis `docs/codex/`. Jede Fassung muss genau 13 Artikel haben.

Vom Repository-Verzeichnis aus:

```bash
python3 docs/codex/privacy-preview/build_preview.py
python3 docs/codex/privacy-preview/serve_preview.py --port 18088
```

Danach im Browser `http://127.0.0.1:18088/` (Koreanisch) oder `/en/` öffnen.
Ist der Port belegt, einen anderen angeben. Die HTML-Dateien entstehen unter
`build/privacy-preview/` und werden nicht eingecheckt. Mit `--output` lässt sich
ein anderes Ausgabeverzeichnis wählen; dieses beim Server mit `--directory`
übergeben.

Die Seiten enthalten keine Entwurfskennzeichnung. Die setzt
`graceops-edge/scripts/privacy_release.py prepare-draft` beim Veröffentlichen
selbst. Für eine Veröffentlichung kommen die Ausgaben so in die Quelle des
Release-Skripts:

```text
src/ko/index.html   ← build/privacy-preview/index.html
src/en/index.html   ← build/privacy-preview/en/index.html
```

Das Erzeugen der Dateien ist keine rechtliche Freigabe. Der lokale Server bindet
nur an Loopback und verändert keinen öffentlichen Server.
