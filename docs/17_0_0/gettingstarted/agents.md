# AI Coding Agents

PrimeFaces provides machine-readable resources for AI coding agents (Claude Code, Codex, Copilot, Cursor, ...):

| Resource | Content |
| --- | --- |
| [`llms.txt`](https://raw.githubusercontent.com/primefaces/primefaces/master/llms.txt) | Entry point for LLMs: conventions, common pitfalls and links to the docs and the taglib |
| [`primefaces.taglib.json`](https://raw.githubusercontent.com/primefaces/primefaces/master/primefaces/src/generated-sources/primefaces.taglib.json) | All components, behaviors, validators, tag handlers and EL functions with their attributes (type, default, description), facets and AJAX events. Generated from the sources on every build. |
| [Docs](https://github.com/primefaces/primefaces/tree/master/docs/17_0_0) | The Markdown sources of this documentation |

The taglib JSON is versioned with the sources: use the file from `master` for PrimeFaces 17 and from the `16.X` branch for PrimeFaces 16.

## Jakarta Faces rules

Most mistakes of coding agents in Faces applications are not PrimeFaces specific: wrong bean scopes, nested forms,
missing `process`/`update`, converters, validation, navigation. [Jakarta Faces Expert](https://github.com/omnifaces/claude-faces-expert)
by BalusC is a rule set for coding agents covering these (including a PrimeFaces topic), with `faces-review` and
`faces-migrate` skills. It has installers for Claude Code, Codex, Copilot, Cursor and others, see its README.
It complements the PrimeFaces resources above.

## Sample AGENTS.md

Most agents read an instruction file from the root of your project (`AGENTS.md`, `CLAUDE.md`, `.github/copilot-instructions.md`, ...).
Copy the following into it and adjust the project specific part:

```markdown
## PrimeFaces

This project uses PrimeFaces 17 (Jakarta Faces 4, Java 17+) with the `p` prefix (`xmlns:p="primefaces"`).

Before writing or changing Facelets (.xhtml) with PrimeFaces components:

- Read https://raw.githubusercontent.com/primefaces/primefaces/master/llms.txt for conventions and common pitfalls.
- Look up tags, attributes, facets and AJAX events in
  https://raw.githubusercontent.com/primefaces/primefaces/master/primefaces/src/generated-sources/primefaces.taglib.json
  instead of guessing. Don't use attributes marked as deprecated.
- For usage examples read the component docs:
  https://raw.githubusercontent.com/primefaces/primefaces/master/docs/17_0_0/components/<tagname in lowercase>.md

Project conventions:

- Theme: `aura` (context param `primefaces.THEME`), customized via CSS variables in `src/main/webapp/resources/css/app.css`.
- Backing beans are CDI beans (`@Named`), `@ViewScoped` for pages with AJAX interaction.
- Messages are shown with a global `<p:growl id="growl">`, update it after actions.
- Build and run: `mvn clean package` / `mvn jetty:run`.
```

The project conventions are examples, replace them with the ones of your project.
For PrimeFaces 16 replace `master` with `16.X`, `17_0_0` with `16_0_0` and the versions accordingly in the taglib and docs links.
The conventions in `llms.txt` are written for PrimeFaces 17 (e.g. `ref`, `p-` style classes, token based themes); tell the
agent to use `widgetVar`, the `ui-` style classes and `primefaces-themes` instead.
