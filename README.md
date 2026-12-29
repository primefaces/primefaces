[![Maven](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg)](https://repo.maven.apache.org/maven2/org/primefaces/primefaces/)
[![Continuous Integration](https://github.com/primefaces/primefaces/actions/workflows/build.yml/badge.svg)](https://github.com/primefaces/primefaces/actions/workflows/build.yml)
[![Nightly Build](https://github.com/primefaces/primefaces/actions/workflows/nightly.yml/badge.svg)](https://github.com/primefaces/primefaces/actions/workflows/nightly.yml)
[![Sonar](https://sonarcloud.io/api/project_badges/measure?project=org.primefaces%3Aprimefaces&metric=alert_status)](https://sonarcloud.io/dashboard?id=org.primefaces%3Aprimefaces)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![Discord Chat](https://img.shields.io/discord/557940238991753223.svg?color=7289da&label=chat&logo=discord)](https://discord.gg/gzKFYnpmCY)
[![Stackoverflow](https://img.shields.io/badge/StackOverflow-primefaces-chocolate.svg)](https://stackoverflow.com/questions/tagged/primefaces+jsf)
[![Prime Discussions](https://img.shields.io/github/discussions-search?query=org%3Aprimefaces&logo=github&label=Prime%20Discussions&link=https%3A%2F%2Fgithub.com%2Forgs%2Fprimefaces%2Fdiscussions)](https://github.com/orgs/primefaces/discussions)

[![PrimeFaces Hero](primefaces-showcase/src/main/webapp/resources/showcase/images/primefaces-hero.jpg "PrimeFaces Hero")](https://www.primefaces.org/showcase)

**Build complete business UIs in Java.** PrimeFaces is one of the most popular UI libraries in the Jakarta EE ecosystem, used by software companies, world renowned brands, banks, insurance companies, universities and more.

[Showcase](https://www.primefaces.org/showcase) | [Documentation](https://primefaces.github.io/primefaces/17_0_0/) | [Get started](#maven) | [Versions](#versions) | [Forum](https://github.com/orgs/primefaces/discussions) | [Commercial support](#commercial-support)

### Why PrimeFaces

* **150+ components:** DataTable, TreeTable, Schedule, FileUpload, Charts and more, with sorting, filtering, inline editing and export built in
* **Built on an open standard:** [Jakarta Faces](https://jakarta.ee/specifications/faces/) is part of Jakarta EE, specified in the open and with two independent implementations, Mojarra and MyFaces. Works with CDI, Jakarta Validation and Jakarta Persistence, on Jakarta EE servers, Quarkus and Spring Boot
* **One stack:** one Maven dependency, no npm, no REST layer just for your own UI, no second toolchain to keep patched
* **Validate once, check twice:** your Bean Validation annotations run in the browser and again on the server
* **Secure by design:** logic and data stay on the server, with support for a strict nonce-based CSP
* **Accessible:** keyboard navigation, ARIA and focus management are built in, see [below](#accessibility-ada--wcag)
* **Here for the long run:** MIT licensed, developed since 2009, a new major version about every six months, and older versions get security fixes for years

New in 17.0:

* **Modern themes:** all of them in light and dark, customizable at runtime with design tokens in plain CSS, no SASS and no build step
* **Mistakes found at build time:** the Maven plugin checks tags, attributes and EL expressions of your pages
* **Live reload:** save a page and the browser shows it, without any setup
* **Ready for AI agents:** all tags and attributes as JSON, plus an `llms.txt` and a sample `AGENTS.md`

More reasons, and when another technology fits better: [Why PrimeFaces](https://www.primefaces.org/showcase/whyprimefaces.xhtml)

### Accessibility (ADA / WCAG)

Keyboard navigation, WAI-ARIA roles and states, focus management and support for reduced motion and Windows contrast
themes are built into the components, free and open source. This is a solid base for applications that have to meet the
ADA, Section 508 or the European Accessibility Act. Not every component covers every WCAG criterion yet, reports and pull
requests are welcome. See the [accessibility guide](https://www.primefaces.org/showcase/accessibility.xhtml).

### Development model

PrimeFaces follows a simple lifecycle:

* **Active**

  * Current development branch
  * New features, improvements, and bug fixes are accepted
  * This is the main focus of contributors

* **Maintenance**

  * Stable releases after feature completion
  * Only bug fixes or small enhancements are applied
  * No new big features are introduced

* **Security**

  * Older supported versions
  * Only security-related fixes and critical issues are addressed
  * Other smaller bugfixes and small enhancements like ADA are accepted (via PR) but not addressed by maintainers

* **EOL**

  * End-of-Life, no more community fixes or releases
  * Fixes are only available through [commercial support](#commercial-support)

## Support and End-of-Life (EOL) policy

PrimeFaces releases a new major version roughly every ~6 months.

- With each new release, the previous Active version moves to Maintenance, and the previous Maintenance version moves to Security.
- Versions in Security remain supported until their planned EOL date. Once that date is reached, the version is EOL and only receives fixes through [commercial support](#commercial-support).
- EOL dates are estimates based on the ~6 month release cycle.

### Extended support

Some versions are the last ones supporting an older JSF version. Since many users can't upgrade quickly, these stay supported longer and have no fixed EOL date yet:

- **15.x** is the last version supporting JSF 2.3 (javax).
- **13.x** is the last version supporting JSF 2.0 – 2.2.

See the versions table for the planned EOL dates of each version.

### Community-driven development

* PrimeFaces is fully open source and driven by the community, PrimeTek has handed the project over.
* Development, maintenance, and issue handling are done by volunteers and contributors in their spare time.
* Active development relies heavily on community involvement and sponsorship.

We welcome GitHub Sponsorships of active developers to support ongoing work and ensure sustainable development of new features and improvements.

If you use PrimeFaces in production, consider supporting the project through sponsorship. This helps maintain momentum across active development, maintenance, and security releases.

Feature development and bug fixes may also be sponsored. If you are interested in sponsoring a specific issue or feature, please ask directly in the relevant issue discussion.

### Commercial Support

PrimeTek no longer offers PrimeFaces PRO to new customers. Commercial support is now provided by the PrimeFaces project lead through [neroe.org](https://neroe.org) – the alternative to PrimeFaces PRO.

* Independent, ticket-based PrimeFaces support straight from the project lead
* Consulting on Jakarta EE, runtimes and operations
* Backports of fixes to older PrimeFaces versions
* Fixes for PrimeFaces bugs go upstream, so the whole community benefits

### Versions
***

Version | Status | EOL | JSF version | Java version | Docs                                                      | Showcase
------------ | ------------- | ------------- | ------------- | -------------  |-----------------------------------------------------------| ------------- |
17.0.0-SNAPSHOT | Active | ~2029-06 | ![JSF40](https://img.shields.io/badge/JSF-4.0-green.svg) - ![JSF40](https://img.shields.io/badge/JSF-4.1-green.svg) | ![Java](https://img.shields.io/badge/Java%2017+-blue.svg) | [HTML](https://primefaces.github.io/primefaces/17_0_0/#/) | [HTTPS](https://primefaces-showcase-zvbjj.ondigitalocean.app/)
![16.0.x](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=16&color=cyan) | Maintenance | ~2029-01 | ![JSF40](https://img.shields.io/badge/JSF-4.0-green.svg) - ![JSF40](https://img.shields.io/badge/JSF-4.1-green.svg) | ![Java](https://img.shields.io/badge/Java%2011+-blue.svg) | [HTML](https://primefaces.github.io/primefaces/16_0_0/#/) | [HTTPS](https://primefaces16-showcase-7mvl2.ondigitalocean.app/)
![15.0.x](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=15&color=cyan) | Security | extended support (last `2.3` version) | ![JSF23](https://img.shields.io/badge/JSF-2.3-yellow.svg) - ![JSF40](https://img.shields.io/badge/JSF-4.1-green.svg) | ![Java](https://img.shields.io/badge/Java%2011+-blue.svg) | [HTML](https://primefaces.github.io/primefaces/15_0_0/#/) | [HTTPS](https://primefaces15-showcase-37g4u.ondigitalocean.app/)
![14.0.x](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=14&color=cyan) | Security | ~2028-06 | ![JSF23](https://img.shields.io/badge/JSF-2.3-yellow.svg) - ![JSF40](https://img.shields.io/badge/JSF-4.0-green.svg) | ![Java](https://img.shields.io/badge/Java%2011+-blue.svg) | [HTML](https://primefaces.github.io/primefaces/14_0_0/#/) | 
![13.0.x](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=13&color=cyan) | Security | extended support (last `2.0` version) | ![JSF20](https://img.shields.io/badge/JSF-2.0-red.svg) - ![JSF40](https://img.shields.io/badge/JSF-4.0-green.svg) | ![Java](https://img.shields.io/badge/Java%208+-blue.svg) | [HTML](https://primefaces.github.io/primefaces/13_0_0/#/) |
![12.0.x](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=12&color=cyan) | Security | ~2027-06 | ![JSF20](https://img.shields.io/badge/JSF-2.0-red.svg) -  ![JSF40](https://img.shields.io/badge/JSF-4.0-green.svg) | ![Java](https://img.shields.io/badge/Java%208+-blue.svg) | [HTML](https://primefaces.github.io/primefaces/12_0_0/#/) | 
![11.0.x](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=11&color=cyan) | Security | ~2027-06 | ![JSF20](https://img.shields.io/badge/JSF-2.0-red.svg) -  ![JSF40](https://img.shields.io/badge/JSF-4.0-green.svg) | ![Java](https://img.shields.io/badge/Java%208+-blue.svg) | [HTML](https://primefaces.github.io/primefaces/11_0_0/#/) | 

<details>
  <summary>Archive</summary>
  

Version | Status | JSF version | Java version | Documentation
------------ | ------------- | ------------- | ------------- | ------------- |
![10.0.x](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=10&color=cyan) | EOL | ![JSF20](https://img.shields.io/badge/JSF-2.0-red.svg) -  ![JSF30](https://img.shields.io/badge/JSF-3.0-yellow.svg) | ![Java](https://img.shields.io/badge/Java%208+-blue.svg) | [HTML](https://primefaces.github.io/primefaces/10_0_0/#/)
![8.0](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=8&color=cyan) | EOL | ![JSF20](https://img.shields.io/badge/JSF-2.0-red.svg) -  ![JSF23](https://img.shields.io/badge/JSF-2.3-yellow.svg) | ![Java](https://img.shields.io/badge/Java%208+-blue.svg) | [HTML](https://primefaces.github.io/primefaces/8_0/#/)
![7.0](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=7&color=cyan) | EOL | ![JSF20](https://img.shields.io/badge/JSF-2.0-red.svg) -  ![JSF23](https://img.shields.io/badge/JSF-2.3-yellow.svg) | ![Java](https://img.shields.io/badge/Java%207+-red.svg) | [HTML](https://primefaces.github.io/primefaces/7_0/#/)
![6.2](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=6.2&color=cyan) | EOL | ![JSF20](https://img.shields.io/badge/JSF-2.0-red.svg) -  ![JSF23](https://img.shields.io/badge/JSF-2.3-yellow.svg) | ![Java](https://img.shields.io/badge/Java%206+-red.svg) | [PDF](https://www.primefaces.org/docs/guide/primefaces_user_guide_6_2.pdf)
![6.1](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=6.1&color=cyan) | EOL | ![JSF20](https://img.shields.io/badge/JSF-2.0-red.svg) -  ![JSF23](https://img.shields.io/badge/JSF-2.3-yellow.svg) | ![Java](https://img.shields.io/badge/Java%205+-red.svg) | [PDF](https://www.primefaces.org/docs/guide/primefaces_user_guide_6_1.pdf)
![6.0](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=6.0&color=cyan) | EOL | ![JSF20](https://img.shields.io/badge/JSF-2.0-red.svg) -  ![JSF23](https://img.shields.io/badge/JSF-2.3-yellow.svg) | ![Java](https://img.shields.io/badge/Java%205+-red.svg) | [PDF](https://www.primefaces.org/docs/guide/primefaces_user_guide_6_0.pdf)
![5.3](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=5.3&color=cyan) | EOL | ![JSF20](https://img.shields.io/badge/JSF-2.0-red.svg) -  ![JSF22](https://img.shields.io/badge/JSF-2.2-red.svg) | ![Java](https://img.shields.io/badge/Java%205+-red.svg) | [PDF](https://www.primefaces.org/docs/guide/primefaces_user_guide_5_3.pdf)
![5.2](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=5.2&color=cyan) | EOL | ![JSF20](https://img.shields.io/badge/JSF-2.0-red.svg) -  ![JSF22](https://img.shields.io/badge/JSF-2.2-red.svg) | ![Java](https://img.shields.io/badge/Java%205+-red.svg) | [PDF](https://www.primefaces.org/docs/guide/primefaces_user_guide_5_2.pdf)
![5.1](https://img.shields.io/maven-central/v/org.primefaces/primefaces.svg?versionPrefix=5.1&color=cyan) | EOL | ![JSF20](https://img.shields.io/badge/JSF-2.0-red.svg) -  ![JSF22](https://img.shields.io/badge/JSF-2.2-red.svg) | ![Java](https://img.shields.io/badge/Java%205+-red.svg) | [PDF](https://www.primefaces.org/docs/guide/primefaces_user_guide_5_1.pdf)
</details>


### Maven
***

##### Release 

  ```xml
  <!-- Jakarta EE / jakarta.* / Faces 4.0+  -->	
  <dependency>
      <groupId>org.primefaces</groupId>
      <artifactId>primefaces</artifactId>
      <version>16.0.0</version>
  </dependency>

<!-- (Legacy / Security updates only) Java EE / javax.* / JSF 2.3 -->
  <dependency>
      <groupId>org.primefaces</groupId>
      <artifactId>primefaces</artifactId>
      <version>15.0.18</version>
  </dependency>
  ```

##### SNAPSHOT

  ```xml
  <!-- Jakarta EE / jakarta.* / Faces 4.0+  -->
  <dependency>
      <groupId>org.primefaces</groupId>
      <artifactId>primefaces</artifactId>
      <version>17.0.0-SNAPSHOT</version>
  </dependency>

  <repositories>
    <repository>
      <id>sonatype-snapshots</id>
      <name>Sonatype Snapshot Repository</name>
      <url>https://central.sonatype.com/repository/maven-snapshots/</url>
      <releases>
          <enabled>false</enabled>
      </releases>
      <snapshots>
          <enabled>true</enabled>
      </snapshots>
    </repository>
  </repositories>
  ```

### Manual Download
***

PrimeFaces JAR can be downloaded manually via the [Maven Repository](https://repo1.maven.org/maven2/org/primefaces/primefaces/).

### Tag Library & JavaScript API
***

The documentation is published per major version next to the user guide, e.g. for 17.0:

- VDL documentation of the tag library: https://primefaces.github.io/primefaces/17_0_0/vdldoc/
- JavaScript API documentation: https://primefaces.github.io/primefaces/17_0_0/jsdocs/

For other versions, replace `17_0_0` with the version folder, e.g. `18_0_0`.

### Usage
***

```xml
<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml"
	xmlns:h="jakarta.faces.html"
	xmlns:f="jakarta.faces.core"
	xmlns:pt="jakarta.faces.passthrough"
	xmlns:jsf="jakarta.faces"
	xmlns:ui="jakarta.faces.facelets"
	xmlns:p="primefaces">

	<h:head>

	</h:head>

	<h:body>
		<h:form>
			<!-- sorting, filtering and paging included -->
			<p:dataTable var="customer" value="#{customerView.customers}" paginator="true" rows="10">
				<p:column field="name" headerText="Name" />
				<p:column field="country" headerText="Country" />
			</p:dataTable>
		</h:form>
	</h:body>
</html>

```

### Demo
***
Please refer to the [showcase](https://www.primefaces.org/showcase) in order to see the full usage of the components. Sources of PrimeFaces showcase are available within module [primefaces-showcase](https://github.com/primefaces/primefaces/tree/master/primefaces-showcase).

You can also easily run the showcase locally or build your own WAR, see the [Showcase README](./primefaces-showcase/README.md).

### Contribution
***
Visit the [contribution](./CONTRIBUTING.md) page for detailed information.

### Release Instructions
***
Visit the [Release Checklist](https://github.com/primefaces/primefaces/wiki/Release-Checklist) for how to release a version.

### License
***
Licensed under the MIT License.


