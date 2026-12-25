# AI Coding Agents

PrimeFaces provides machine-readable resources for AI coding agents (Claude Code, Codex, Copilot, Cursor, ...):

| Resource | Content |
| --- | --- |
| [`llms.txt`](https://raw.githubusercontent.com/primefaces/primefaces/master/llms.txt) | Entry point for LLMs: conventions, common pitfalls and links to the docs and the taglib |
| [`primefaces.taglib.json`](https://raw.githubusercontent.com/primefaces/primefaces/master/primefaces/src/generated-sources/primefaces.taglib.json) | All components, behaviors, validators, tag handlers and EL functions with their attributes (type, default, description, allowed values, deprecation), facets and AJAX events. Generated from the sources on every build, also part of the jar as `META-INF/primefaces.taglib.json`. |
| [`jakarta.*.taglib.json`](https://github.com/primefaces/primefaces/tree/master/primefaces-maven-plugin/src/main/resources/META-INF) | The tags of Jakarta Faces (`f`, `h`, `ui`, `cc`) and Jakarta Tags (`c`, `fn`) in the same format, without descriptions. Always the latest version (currently Jakarta Faces 5.0), which may differ from the one your project uses. Part of the [Maven Plugin](/gettingstarted/mavenplugin.md), not of the PrimeFaces jar. |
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
- The standard tags are described in https://raw.githubusercontent.com/primefaces/primefaces/master/primefaces-maven-plugin/src/main/resources/META-INF/jakarta.faces.html.taglib.json
  (`h`), and next to it `jakarta.faces.core` (`f`), `jakarta.faces.facelets` (`ui`), `jakarta.faces.composite` (`cc`), `jakarta.tags.core` (`c`)
  and `jakarta.tags.functions` (`fn`). These files always describe the latest version (currently Jakarta Faces 5.0): tags and attributes
  may not exist in the Faces version of this project.
- For usage examples read the component docs:
  https://raw.githubusercontent.com/primefaces/primefaces/master/docs/17_0_0/components/<tagname in lowercase>.md

After changing Facelets, compile the project and check them for unknown tags, attributes and events and for wrong EL expressions:

- `mvn org.primefaces:primefaces-maven-plugin:17.0.0:check-tags "-Dprimefaces.check.failOnError=true"`
- `mvn org.primefaces:primefaces-maven-plugin:17.0.0:check-el "-Dprimefaces.check.failOnError=true"`

The plugin can also be added to the `pom.xml` to check the pages on every build, the commands are not needed then:
https://raw.githubusercontent.com/primefaces/primefaces/master/docs/17_0_0/gettingstarted/mavenplugin.md

Project conventions:

- TODO: theme (context param `primefaces.THEME`) and where it is customized (e.g. CSS variables in a project stylesheet).
- TODO: other project specific conventions (layout template, messages, i18n, ...).

Running and testing the UI:

- TODO: how to build and start the app, and the URL it runs on.
- TODO: how to log in for testing (e.g. a test user from a seed file or an environment variable), so you can open the changed pages in a browser and check them yourself.
- In the project stage `Development`, an open page reloads itself after a change of its XHTML, CSS or JavaScript files
  (unsaved input is lost, except for CSS). If the changed page can not be rendered, an overlay shows the stack trace.
  Don't restart the app for these, only for Java changes.
```

Replace the TODOs with the conventions of your project. General PrimeFaces and Faces conventions
(bean scopes, `process`/`update`, messages, performance) are already in `llms.txt` and don't need to be repeated.
We recommend to add the [Maven Plugin](/gettingstarted/mavenplugin.md?id=as-part-of-the-build) to your build, then replace its two commands with your build command.
The page only reloads itself if the server sees the changed files, see [Live Reload](/core/livereload.md?id=limitations).
Never put real passwords into the instruction file: point the agent to a test user instead.
For PrimeFaces 16 replace `master` with `16.X`, `17_0_0` with `16_0_0` and the versions accordingly in the taglib and docs links
(not in the link of the standard tags, these files only exist on `master`),
and remove the Maven plugin and the live reload, both need PrimeFaces 17.
The conventions in `llms.txt` are written for PrimeFaces 17 (e.g. `ref`, `p-` style classes, token based themes); tell the
agent to use `widgetVar`, the `ui-` style classes and `primefaces-themes` instead.
