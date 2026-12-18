# /issues — Ticket- und Board-Pflege in Jira

Tickets (Epics, Stories, Bugs, Tasks, Subtasks) liegen in **Jira**: hanmaum.atlassian.net,
Projekt **HDT**. GitHub enthält nur Branches und PRs – **keine GitHub-Issues anlegen**.
Das frühere GitHub-Board „DN-Mobile-App“ (Project 6) ist Altbestand.

## Lesen

Atlassian-MCP (`searchJiraIssuesUsingJql`, `getJiraIssue`) oder das Hilfsskript aus dem Skill
`team-workflow` (`scripts/jira.py`):

```bash
jira.py list '*' --jql 'labels = "dn-mobile-app" AND statusCategory != Done'   # offene App-Tickets
jira.py view HDT-<nr> --comments 20                                               # ein Ticket mit Verlauf
```

Mit dem MCP immer nur die nötigen Felder anfordern (`fields: ["summary","status","labels","parent"]`),
nie die volle Ansicht für Listen.

## Status setzen

```bash
jira.py move HDT-<nr> "In Progress"   # Branch steht, Arbeit beginnt
jira.py move HDT-<nr> "In Review"     # PR offen (Jira-Status „Review“)
jira.py sync-done                     # nach dem Merge: Ticket → Done
```

| Wann | Jira-Status |
|---|---|
| noch nicht begonnen | `To Do` |
| begonnen, auch wenn blockiert oder wartend | `In Progress` |
| PR offen | `Review` |
| PR gemergt und fertig | `Done` |

Der Status wird selbst gepflegt, nicht liegen gelassen. Nach dem Merge prüfen statt annehmen.

## Branch und PR mit dem Ticket verknüpfen

Jira verknüpft über den **Key**, nicht über GitHub-Keywords:

- Branch nach dem Story-Ticket: `<type>/HDT-<nr>-<kurz>`, z. B. `feat/HDT-161-view-all-arrow`.
  Subtasks laufen im Branch ihrer Story.
- Commit-Footer `Refs: HDT-<nr>`.
- PR-Titel endet auf `(HDT-<nr>)`, im PR-Text `Jira: HDT-<nr>` mit Link. Kein `Closes #<n>`.

Ob die Verknüpfung steht, zeigt das Ticket in Jira im Bereich *Development* (Branch, Commits, PR).
Fehlt sie trotz Key, ist die App „GitHub for Jira“ für das Repo nicht freigeschaltet – Jin melden.

## Done ohne PR

Ist ein Ticket ohne eigenen PR erledigt (beiläufig in einem anderen PR mitrepariert, hinfällig),
vor dem Schließen ein Kommentar im Ticket: „No PR: <Grund>.“ – damit niemand den Fall erneut untersucht.
Einen fremden PR nicht nachträglich mit dem Key versehen, nur damit die Verknüpfung gefüllt ist.

## Code zum Ticket finden

Nicht `grep` über das ganze Repo. Der Graph beantwortet „wo lebt das" in
einem Bruchteil der Tokens:

```bash
graphify query "<worum es im Ticket geht>" --budget 1500
graphify affected "<Symbol>"      # was bricht, wenn ich das anfasse
```

Siehe CLAUDE.md §9.
