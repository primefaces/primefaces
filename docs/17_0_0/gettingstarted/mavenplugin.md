# Maven Plugin

Typos in XHTML pages only show up at runtime, or not at all: an unknown attribute is silently ignored.
The plugin reports such mistakes at build time, with file and line. It has two independent goals:

| Goal | Checks |
| --- | --- |
| `check-tags` | [Tags](#tags), attributes, facets and events |
| `check-el` | [EL expressions](#el-expressions) |

## Usage

### Manually

The goals can be called without any changes to the `pom.xml`, e.g. to try them out:

```bash
mvn org.primefaces:primefaces-maven-plugin:17.0.0:check-tags "-Dprimefaces.check.failOnError=true"
mvn org.primefaces:primefaces-maven-plugin:17.0.0:check-el "-Dprimefaces.check.failOnError=true"
```

The goals do not compile the project. As long as there are no compiled classes, the beans of the project and the rule for unknown classes are skipped.

### As part of the build

Add the plugin with one or both goals to the `pom.xml` to check the pages on every build. With `failOnError`, the build fails if a page contains an error;
without it, the errors are only logged.

```xml
<plugin>
    <groupId>org.primefaces</groupId>
    <artifactId>primefaces-maven-plugin</artifactId>
    <version>17.0.0</version>
    <executions>
        <execution>
            <goals>
                <goal>check-tags</goal>
                <goal>check-el</goal>
            </goals>
        </execution>
    </executions>
    <configuration>
        <failOnError>true</failOnError>
    </configuration>
</plugin>
```

The goals run in the phase `process-classes`. They work for `war` and `jar` projects: pages are read from `src/main/webapp` and the resource directories,
beans, their types, tag libraries and composite components from the project and all its dependencies.

### Output

`check-tags`:

    [ERROR] src/main/webapp/index.xhtml:37 p:skeleton: unknown attribute "styleClas", did you mean "styleClass"?
    [WARNING] Deprecated attribute "widgetVar" of p:dataTable, 2 usages in 2 files: src/main/webapp/cars.xhtml:16, src/main/webapp/users.xhtml:8
    [WARNING] Attribute "panelStyleClass" of p:selectOneMenu has been relocated to "panelClass", 1 usages in 1 files: src/main/webapp/cars.xhtml:21
    [INFO] 343 files checked, 1 errors, 3 warnings

`check-el`:

    [ERROR] src/main/webapp/cars.xhtml:34 CarView: unknown method "resett()" in "#{carView.resett()}", did you mean "reset"?
    [INFO] 3432 EL expressions, 444 of them only checked partially, as a type is unknown
    [INFO] 343 files checked, 1 errors, 0 warnings

## Tags

| Rule | Example | Severity |
| --- | --- | --- |
| Unknown tag | `p:buton` | error |
| Unknown attribute | `p:button styleClas="a"` | error |
| Missing required attribute | `p:defaultCommand` without `target` | error |
| Invalid value | `p:button size="lage"` | error |
| Unknown class | `p:importEnum type="com.example.Colour"` | error |
| Invalid XML | a tag which is not closed, or `&nbsp;` with `<!DOCTYPE html>` | error |
| Unknown facet or event | `<p:ajax event="rowSelct" />` | warning |
| Deprecated attribute or facet | `widgetVar` | warning |
| Relocated attribute, also in `f:attribute` | `panelStyleClass` instead of `panelClass` | warning |
| Attribute set with both names | `class` and `styleClass` | warning |

* The tags of PrimeFaces are read from the PrimeFaces version of the project, which must be 17 or newer.
* The tags of Jakarta Faces (`f`, `h`, `ui`, `cc`) and Jakarta Tags (`c`) are part of the plugin, based on Jakarta Faces 5.0. If a project uses an older version and a tag which was removed since then, add it to `ignore`.
* `class` is allowed instead of `styleClass`, for the tags of Jakarta Faces and PrimeFaces.
* Attributes of other namespaces (e.g. passthrough attributes) and other tag libraries are ignored. A tag library built with the PrimeFaces CDK, e.g. PrimeFaces Extensions, is checked too, as its jar contains a `META-INF/*.taglib.json`.
* Values are only checked if they do not contain an EL expression.
* The whole page is checked, including content outside of `ui:composition`, which is ignored at runtime.

### Composite components

Composite components are checked by the same rules, based on their `cc:interface`: missing required attributes and facets, unknown tags, attributes, facets and events.

* They are read from `resources` in the web root and from `META-INF/resources` of the project and its dependencies. A custom namespace is supported, if a `*.taglib.xml` in `WEB-INF` or `META-INF` defines it with `composite-library-name`; the attributes of other tags in this file are not checked.
* In findings and in `ignore`, the resource library is used as prefix, e.g. `my:address.value` for `resources/my/address.xhtml`.
* Attributes and facets which are not declared but used by the implementation are known too, e.g. `#{cc.attrs.styleClass}`.
* With a `componentType`, a `ui:include` in the implementation or dynamic access like `#{cc.attrs[name]}`, unknown attributes and facets are not reported.

## EL expressions

The expressions in attributes and in the text of a page are checked against the compiled classes.

| Rule | Example | Severity |
| --- | --- | --- |
| Syntax error | `#{carView..name}` | error |
| Unknown property or method | `#{carView.nmae}` | error |
| Wrong number of arguments | `#{carView.find()}` for `find(int id)` | error |
| Unknown property in `field` | `p:column field="nmae"` | error |
| Input with a property without setter | `p:inputText value="#{carView.id}"` | error |
| Listener for another event | `<p:ajax event="rowSelect" listener="#{carView.onUnselect}" />` for `onUnselect(UnselectEvent event)` | error |
| Unknown function or wrong number of arguments | `#{p:closestRef()}` | error |
| Deprecated function | `#{p:closestWidgetVar(component)}` | warning |

* Beans are the classes of the project and its dependencies with `@Named` or `@Model`. In dependencies without a `META-INF/beans.xml`, a bean also needs a scope, as for CDI.
* The `var` of iterating tags like `p:dataTable`, `p:tree`, `ui:repeat` or `c:forEach` is checked, if the value has a generic type, e.g. `List<Car>`. For `p:autoComplete`, the return type of `completeMethod` is used, for `p:selectOneMenu` the type of the value itself.
* If a type is unknown, the rest of the expression is skipped, e.g. for maps, `Object`, `ui:param`, `c:set` and producer methods. The same applies if the type is an interface or an abstract class, or if a subclass in the project or in the same dependency has the property. The classes of implicit objects like `view` or `facesContext` are known.
* In a composite component, `#{cc.attrs.value.name}` is checked, if `cc:attribute` declares a `type`. Whether the value passed by a page has this type is not checked.
* Expressions with a Java keyword as property, e.g. `#{carView.class.name}`, are skipped, as not every EL implementation supports them.
* An unknown name at the beginning of an expression is not reported, e.g. `#{carVeiw.name}`, as it could also be set by another page.

## Configuration

Both goals have the same parameters:

| Parameter | Property | Default | Description |
| --- | --- | --- | --- |
| `skip` | `primefaces.check.skip` | `false` | Skips the check. |
| `failOnError` | `primefaces.check.failOnError` | `false` | Fails the build on errors. Warnings never fail the build. |
| `directories` | - | `src/main/webapp` and the resource directories | The directories with the pages; composite components are also read from their `resources`. |
| `excludes` | `primefaces.check.excludes` | - | Patterns of the pages to skip, relative to their directory, e.g. `admin/**`. |
| `ignore` | `primefaces.check.ignore` | - | Findings to ignore: the tag and the attribute, facet or event, with `*` as wildcard, e.g. `cc:extension`, `p:dialog.widgetVar` or `*.widgetVar`. For EL expressions the path of the property or method, e.g. `carView.name` or `carView.*`, the name of a function, e.g. `p:closestRef`, and `el` for syntax errors; `xml` for invalid XML. |
