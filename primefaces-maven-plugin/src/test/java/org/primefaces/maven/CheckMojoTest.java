/*
 * The MIT License
 *
 * Copyright (c) 2009-2026 PrimeFaces
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package org.primefaces.maven;

import org.primefaces.maven.el.CheckElMojo;
import org.primefaces.maven.tags.CheckTagsMojo;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.component.UIComponent;
import jakarta.inject.Named;

import org.apache.maven.artifact.Artifact;
import org.apache.maven.artifact.DefaultArtifact;
import org.apache.maven.artifact.handler.DefaultArtifactHandler;
import org.apache.maven.model.Resource;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugin.logging.SystemStreamLog;
import org.apache.maven.project.MavenProject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs both goals in a project with the taglib and the beans of the other tests.
 */
class CheckMojoTest {

    private static final String TAG_ERROR = "src/main/webapp/a.xhtml:2 p:buton: unknown tag, did you mean \"button\"?";
    private static final String EL_ERROR = "src/main/webapp/a.xhtml:3 Shop: unknown property \"nmae\" in \"#{shop.nmae}\", did you mean \"name\"?";

    @TempDir
    private Path basedir;
    private MavenProject project;
    private List<String> errors;
    private List<String> warnings;
    private List<String> infos;

    @BeforeEach
    void init() throws Exception {
        project = new MavenProject();
        project.setFile(basedir.resolve("pom.xml").toFile());
        project.getBuild().setOutputDirectory(locationOf(CheckMojoTest.class).getPath());
        for (Class<?> clazz : List.of(Named.class, UIComponent.class)) {
            addArtifact(clazz.getSimpleName(), locationOf(clazz));
        }

        writePage("src/main/webapp/a.xhtml", "\n<p:buton/>\n#{shop.nmae}");
    }

    @Test
    void checkTags() throws Exception {
        run(new CheckTagsMojo());
        assertEquals(List.of(TAG_ERROR), errors);
        assertEquals(List.of("1 files checked, 1 errors, 0 warnings"), infos);
    }

    @Test
    void checkEl() throws Exception {
        run(new CheckElMojo());
        assertEquals(List.of(EL_ERROR), errors);
        assertEquals("1 files checked, 1 errors, 0 warnings", infos.get(infos.size() - 1));
        assertTrue(infos.get(0).startsWith("1 EL expressions, 0 of them only checked partially"), infos::toString);
    }

    @Test
    void failOnError() {
        for (AbstractCheckMojo mojo : List.of(new CheckTagsMojo(), new CheckElMojo())) {
            assertThrows(MojoFailureException.class, () -> run(mojo, "failOnError", true));
            assertEquals(1, errors.size());
        }
    }

    @Test
    void warningsDoNotFail() throws Exception {
        writePage("src/main/webapp/a.xhtml", "<p:button widgetVar='a'/><p:button widgetVar='b'/>#{p:closestWidgetVar(component)}");
        run(new CheckTagsMojo(), "failOnError", true);
        assertEquals(List.of("Deprecated attribute \"widgetVar\" of p:button, 2 usages in 1 files: src/main/webapp/a.xhtml:1, src/main/webapp/a.xhtml:1"),
                warnings);
        run(new CheckElMojo(), "failOnError", true);
        assertTrue(warnings.contains("Deprecated function \"p:closestWidgetVar\", 1 usages in 1 files: src/main/webapp/a.xhtml:1"),
                warnings::toString);
    }

    @Test
    void ignore() throws Exception {
        run(new CheckTagsMojo(), "ignore", List.of("p:but*"));
        assertEquals(List.of(), errors);
        run(new CheckElMojo(), "ignore", List.of("shop.*"));
        assertEquals(List.of(), errors);
    }

    @Test
    void excludes() throws Exception {
        writePage("src/main/webapp/admin/b.xhtml", "<p:buton/>#{shop.nmae}");
        for (AbstractCheckMojo mojo : List.of(new CheckTagsMojo(), new CheckElMojo())) {
            run(mojo);
            assertEquals(2, errors.size());
            run(mojo, "excludes", List.of("admin/**"));
            assertEquals(1, errors.size());
        }
    }

    @Test
    void resources() throws Exception {
        writePage("src/main/resources/META-INF/resources/b.xhtml", "<p:buton/>");
        Resource resource = new Resource();
        resource.setDirectory(basedir.resolve("src/main/resources").toString());
        project.getBuild().addResource(resource);
        run(new CheckTagsMojo());
        assertEquals(2, errors.size());
    }

    @Test
    void skip() throws Exception {
        for (AbstractCheckMojo mojo : List.of(new CheckTagsMojo(), new CheckElMojo())) {
            run(mojo, "skip", true);
            assertEquals(List.of(), errors);
            assertEquals(List.of("Skipped"), infos);
        }
    }

    @Test
    void notCompiled() throws Exception {
        project.getBuild().setOutputDirectory(basedir.resolve("target/classes").toString());
        run(new CheckElMojo());
        assertEquals(List.of(), errors);
        assertEquals(List.of("The project is not compiled, its beans are not checked"), warnings);
    }

    /**
     * The bean, the type of its property and the composite component are in different jars without a {@code beans.xml}.
     */
    @Test
    void jarWithDependencies() throws Exception {
        writePage("src/main/webapp/a.xhtml", "");
        writePage("src/main/resources/META-INF/resources/b.xhtml", "<c:comp xmlns:c='jakarta.faces.composite/lib'/>"
                + "\n#{jarBean.container.value} #{jarBean.container.valeu} #{withoutScope.foo}");
        Resource resource = new Resource();
        resource.setDirectory(basedir.resolve("src/main/resources").toString());
        project.getBuild().addResource(resource);
        project.getBuild().setOutputDirectory(Files.createDirectories(basedir.resolve("target/classes")).toString());
        addJar("bean", classFile(CheckMojoTest.class), classFile(JarBean.class), classFile(WithoutScope.class));
        addJar("container", classFile(Container.class));
        addJar("composite", Map.entry("META-INF/resources/lib/comp.xhtml", ("<html xmlns:cc='jakarta.faces.composite'><cc:interface>"
                + "<cc:attribute name='value' required='true'/></cc:interface></html>").getBytes(StandardCharsets.UTF_8)));

        run(new CheckTagsMojo());
        assertEquals(List.of("src/main/resources/META-INF/resources/b.xhtml:1 lib:comp: missing required attribute \"value\""), errors);
        run(new CheckElMojo());
        assertEquals(List.of("src/main/resources/META-INF/resources/b.xhtml:2 Container: unknown property \"valeu\" in "
                + "\"#{jarBean.container.valeu}\", did you mean \"value\"?"), errors);
    }

    @Test
    void subclassInJar() throws Exception {
        writePage("src/main/webapp/a.xhtml", "#{jarBean.container.special} #{jarBean.container.foo}");
        project.getBuild().setOutputDirectory(Files.createDirectories(basedir.resolve("target/classes")).toString());
        addJar("bean", classFile(CheckMojoTest.class), classFile(JarBean.class));
        addJar("container", classFile(Container.class), classFile(SpecialContainer.class));
        run(new CheckElMojo());
        assertEquals(List.of("src/main/webapp/a.xhtml:1 Container: unknown property \"foo\" in \"#{jarBean.container.foo}\""), errors);
    }

    @Test
    void compositesOfConfiguredDirectory() throws Exception {
        writePage("web/a.xhtml", "<my:comp xmlns:my='jakarta.faces.composite/my'/>");
        writePage("web/resources/my/comp.xhtml", "<cc:interface xmlns:cc='jakarta.faces.composite'>"
                + "<cc:attribute name='value' required='true'/></cc:interface>");
        CheckTagsMojo mojo = new CheckTagsMojo();
        set(mojo, "directories", List.of(basedir.resolve("web").toFile()));
        run(mojo);
        assertEquals(List.of("web/a.xhtml:1 my:comp: missing required attribute \"value\""), errors);
    }

    @Test
    void compositeWithTypedAttribute() throws Exception {
        writePage("src/main/webapp/a.xhtml", "<my:comp xmlns:my='jakarta.faces.composite/my' container='#{jarBean.container}'/>");
        writePage("src/main/webapp/resources/my/comp.xhtml", "<cc:interface xmlns:cc='jakarta.faces.composite'>"
                + "<cc:attribute name='container' type='" + Container.class.getName() + "'/></cc:interface>"
                + "\n#{cc.attrs.container.value} #{cc.attrs.container.valeu}");
        run(new CheckTagsMojo());
        assertEquals(List.of(), errors);
        run(new CheckElMojo());
        assertEquals(List.of("src/main/webapp/resources/my/comp.xhtml:2 Container: unknown property \"valeu\" in "
                + "\"#{cc.attrs.container.valeu}\", did you mean \"value\"?"), errors);
    }

    @Test
    void onlyResourcesAreCopied() throws Exception {
        writePage("src/main/webapp/a.xhtml", "<p:importEnum type='com.example.Color'/>");
        Path resources = Files.createDirectories(basedir.resolve("target/classes/META-INF"));
        Files.copy(locationOf(CheckMojoTest.class).toPath().resolve("META-INF/primefaces.taglib.json"), resources.resolve("primefaces.taglib.json"));
        project.getBuild().setOutputDirectory(resources.getParent().toString());
        run(new CheckTagsMojo());
        assertEquals(List.of(), errors);
    }

    @Test
    void incompleteDependency() throws Exception {
        writePage("src/main/webapp/a.xhtml", "#{jarBean.foo}");
        project.getBuild().setOutputDirectory(Files.createDirectories(basedir.resolve("target/classes")).toString());
        // the outer class is missing
        addJar("bean", classFile(JarBean.class));
        run(new CheckElMojo());
        assertEquals(List.of(), errors);
        assertTrue(warnings.contains("1 classes cannot be loaded and are not checked: " + JarBean.class.getName()), warnings::toString);
    }

    @Test
    void missingTypeArgument() throws Exception {
        writePage("src/main/webapp/a.xhtml", "#{genericBean.find()} #{genericBean.child.load()} #{genericBean.foo}"
                + "<p:dataTable var='row' value='#{genericBean.child.all}'>#{row.name}</p:dataTable>");
        project.getBuild().setOutputDirectory(Files.createDirectories(basedir.resolve("target/classes")).toString());
        addJar("bean", classFile(CheckMojoTest.class), classFile(GenericBean.class), classFile(Base.class), classFile(Child.class));
        run(new CheckElMojo(), "failOnError", false);
        assertEquals(List.of("src/main/webapp/a.xhtml:1 GenericBean: unknown property \"foo\" in \"#{genericBean.foo}\""), errors);
        assertTrue(warnings.contains("2 classes cannot be loaded and are not checked: " + Child.class.getName() + ", " + Container.class.getName()),
                warnings::toString);
    }

    @Test
    void sealedPackage() throws Exception {
        writePage("src/main/webapp/a.xhtml", "#{jarBean.container.foo}");
        project.getBuild().setOutputDirectory(Files.createDirectories(basedir.resolve("target/classes")).toString());
        addJar("outer", classFile(CheckMojoTest.class));
        addJar("bean", Map.entry("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\nSealed: true\n".getBytes(StandardCharsets.UTF_8)),
                classFile(JarBean.class), classFile(Container.class));
        run(new CheckElMojo());
        assertEquals(List.of(), errors);
        assertTrue(warnings.contains("1 classes cannot be loaded and are not checked: " + JarBean.class.getName()), warnings::toString);
    }

    @Test
    void corruptJar() throws Exception {
        File file = basedir.resolve("corrupt.jar").toFile();
        Files.writeString(file.toPath(), "");
        addArtifact("corrupt", file);
        for (AbstractCheckMojo mojo : List.of(new CheckTagsMojo(), new CheckElMojo())) {
            run(mojo);
            assertEquals(1, errors.size());
            assertTrue(warnings.get(0).startsWith(file + " cannot be read and is skipped"), warnings::toString);
        }
    }

    @Test
    void otherTaglibJson() throws Exception {
        addJar("other", Map.entry("META-INF/other.taglib.json", "{\"foo\": 1}".getBytes(StandardCharsets.UTF_8)),
                Map.entry("META-INF/invalid.taglib.json", "foo".getBytes(StandardCharsets.UTF_8)));
        run(new CheckTagsMojo());
        assertEquals(List.of(TAG_ERROR), errors);
    }

    @Test
    void unknownEncoding() throws Exception {
        Files.writeString(basedir.resolve("src/main/webapp/a.xhtml"), "<?xml version='1.0' encoding='foo-1'?>\n<p:buton xmlns:p='primefaces'/>");
        run(new CheckTagsMojo());
        assertEquals(List.of(TAG_ERROR), errors);
    }

    @Test
    void pageCannotBeChecked() throws Exception {
        writePage("src/main/webapp/b.xhtml", "");
        run(new CheckTagsMojo() {
            @Override
            protected PageChecker<?> createChecker(Taglibs taglibs, String path, byte[] content) {
                if (path.endsWith("b.xhtml")) {
                    throw new IllegalStateException("test");
                }
                return super.createChecker(taglibs, path, content);
            }
        });
        assertEquals(List.of(TAG_ERROR), errors);
        assertEquals(List.of("src/main/webapp/b.xhtml cannot be checked: java.lang.IllegalStateException: test"), warnings);
    }

    @SafeVarargs
    private void addJar(String name, Map.Entry<String, byte[]>... files) throws IOException {
        File file = basedir.resolve(name + ".jar").toFile();
        try (JarOutputStream jar = new JarOutputStream(Files.newOutputStream(file.toPath()))) {
            for (Map.Entry<String, byte[]> entry : files) {
                jar.putNextEntry(new JarEntry(entry.getKey()));
                jar.write(entry.getValue());
            }
        }
        addArtifact(name, file);
    }

    private static Map.Entry<String, byte[]> classFile(Class<?> clazz) throws IOException {
        String name = clazz.getName().replace('.', '/') + ".class";
        try (InputStream is = clazz.getClassLoader().getResourceAsStream(name)) {
            return Map.entry(name, is.readAllBytes());
        }
    }

    private void addArtifact(String name, File file) {
        Artifact artifact = new DefaultArtifact("test", name, "1", "compile", "jar", null, new DefaultArtifactHandler("jar"));
        artifact.setFile(file);
        Set<Artifact> artifacts = new LinkedHashSet<>(project.getArtifacts());
        artifacts.add(artifact);
        project.setArtifacts(artifacts);
    }

    private void run(AbstractCheckMojo mojo, Object... parameters) throws Exception {
        errors = new ArrayList<>();
        warnings = new ArrayList<>();
        infos = new ArrayList<>();
        mojo.setLog(new SystemStreamLog() {
            @Override
            public void error(CharSequence content) {
                errors.add(content.toString());
            }

            @Override
            public void warn(CharSequence content) {
                warnings.add(content.toString());
            }

            @Override
            public void info(CharSequence content) {
                infos.add(content.toString());
            }
        });
        set(mojo, "project", project);
        for (int i = 0; i < parameters.length; i += 2) {
            set(mojo, (String) parameters[i], parameters[i + 1]);
        }
        mojo.execute();
    }

    private static void set(AbstractCheckMojo mojo, String parameter, Object value) throws ReflectiveOperationException {
        Field field = AbstractCheckMojo.class.getDeclaredField(parameter);
        field.setAccessible(true);
        field.set(mojo, value);
    }

    private void writePage(String path, String content) throws IOException {
        Path page = basedir.resolve(path);
        Files.createDirectories(page.getParent());
        Files.writeString(page, "<html xmlns='http://www.w3.org/1999/xhtml' xmlns:p='primefaces'>" + content + "</html>");
    }

    private static File locationOf(Class<?> clazz) throws Exception {
        return new File(clazz.getProtectionDomain().getCodeSource().getLocation().toURI());
    }

    @Named
    @RequestScoped
    public static class JarBean {

        public Container getContainer() {
            return null;
        }
    }

    /** Not found by CDI without a {@code beans.xml}. */
    @Named
    public static class WithoutScope {
    }

    @Named
    @RequestScoped
    public static class GenericBean {

        public List<Container> find() {
            return null;
        }

        public Child getChild() {
            return null;
        }
    }

    public static class Base<T> {

        public T load() {
            return null;
        }

        public List<T> getAll() {
            return null;
        }
    }

    public static class Child extends Base<Container> {
    }

    public static class Container {

        public String getValue() {
            return null;
        }
    }

    public static class SpecialContainer extends Container {

        public String getSpecial() {
            return null;
        }
    }
}
