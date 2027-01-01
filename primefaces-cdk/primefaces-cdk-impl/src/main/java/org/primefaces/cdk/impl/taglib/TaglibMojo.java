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
package org.primefaces.cdk.impl.taglib;

import org.primefaces.cdk.api.FacesTagHandler;
import org.primefaces.cdk.api.Function;
import org.primefaces.cdk.api.Property;
import org.primefaces.cdk.impl.container.BehaviorInfo;
import org.primefaces.cdk.impl.container.ComponentInfo;
import org.primefaces.cdk.impl.container.ConverterInfo;
import org.primefaces.cdk.impl.container.FunctionInfo;
import org.primefaces.cdk.impl.container.TagHandlerInfo;
import org.primefaces.cdk.impl.container.ValidatorInfo;
import org.primefaces.cdk.spi.taglib.TagType;
import org.primefaces.cdk.spi.taglib.Taglib;

import java.io.File;
import java.io.IOException;
import java.lang.annotation.Annotation;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.faces.component.FacesComponent;
import jakarta.faces.component.behavior.FacesBehavior;
import jakarta.faces.convert.FacesConverter;
import jakarta.faces.validator.FacesValidator;

import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.plugins.annotations.ResolutionScope;
import org.apache.maven.project.MavenProject;

@Mojo(name = "generate-taglib",
        defaultPhase = LifecyclePhase.PACKAGE,
        requiresDependencyResolution = ResolutionScope.COMPILE,
        threadSafe = true
)
public class TaglibMojo extends AbstractMojo {

    @Parameter(defaultValue = "${project}", readonly = true, required = true)
    private MavenProject project;

    /**
     * Taglib output directory relative to project build directory
     */
    @Parameter(defaultValue = "${project.build.outputDirectory}/META-INF")
    private File outputDirectory;

    /**
     * Taglib URI
     */
    @Parameter(required = true)
    private String uri;

    /**
     * Optional short URI (e.g. "primefaces"), so that pages can use both: a second taglib XML ({@code *.urn.taglib.xml}) is generated for it.
     * It is the namespace in the JSON taglib, with the URI as alias.
     */
    @Parameter
    private String shortUri;

    /**
     * Taglib short name (prefix)
     */
    @Parameter(required = true)
    private String shortName;

    /**
     * Taglib display name
     */
    @Parameter(required = true)
    private String displayName;

    /**
     * Taglib description
     */
    @Parameter
    private String description;

    /**
     * Preferred namespace prefix (e.g. "p"), only written to the JSON taglib
     */
    @Parameter
    private String prefix;

    /**
     * Optional copy of the JSON taglib (for tooling/LLMs), which is always written next to the XML taglib
     */
    @Parameter
    private File jsonOutputFile;

    /**
     * Perform taglib XML generation
     */
    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        getLog().info("PrimeFaces Taglib Generator - Starting in " + outputDirectory);
        getLog().info("Taglib Name: " + displayName);
        getLog().info("Taglib URI: " + uri);
        getLog().info("Taglib Short Name: " + shortName);

        try {
            // Create output directory if it doesn't exist
            if (!outputDirectory.exists()) {
                outputDirectory.mkdirs();
            }

            // Find all component and behavior classes
            Collection<Class<?>> projectClasses = getAllProjectClasses();
            List<Class<?>> componentClasses = findAnnotatedClasses(projectClasses, FacesComponent.class);
            List<Class<?>> behaviorClasses = findAnnotatedClasses(projectClasses, FacesBehavior.class);
            List<Class<?>> converterClasses = findAnnotatedClasses(projectClasses, FacesConverter.class);
            List<Class<?>> validatorClasses = findAnnotatedClasses(projectClasses, FacesValidator.class);
            List<Class<?>> tagHandlerClasses = findAnnotatedClasses(projectClasses, FacesTagHandler.class);
            List<FunctionInfo> functionInfos = findFunctionInfos(projectClasses);

            getLog().info("Found " + componentClasses.size() + " component classes");
            getLog().info("Found " + behaviorClasses.size() + " behavior classes");
            getLog().info("Found " + validatorClasses.size() + " validator classes");
            getLog().info("Found " + tagHandlerClasses.size() + " TagHandler classes");

            getLog().info("Processing components...");
            List<ComponentInfo> componentInfos = componentClasses.parallelStream()
                    .map(clazz -> processComponentClass(clazz))
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparing(ComponentInfo::getTagName))
                    .collect(Collectors.toList());

            getLog().info("Processing behaviors...");
            List<BehaviorInfo> behaviorInfos = behaviorClasses.parallelStream()
                    .map(clazz -> processBehaviorClass(clazz))
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparing(BehaviorInfo::getTagName))
                    .collect(Collectors.toList());

            getLog().info("Processing converters...");
            List<ConverterInfo> converterInfos = converterClasses.parallelStream()
                    .map(clazz -> processConverterClass(clazz))
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparing(ConverterInfo::getTagName))
                    .collect(Collectors.toList());

            getLog().info("Processing validators...");
            List<ValidatorInfo> validatorInfos = validatorClasses.parallelStream()
                    .map(clazz -> processValidatorClass(clazz))
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparing(ValidatorInfo::getTagName))
                    .collect(Collectors.toList());

            getLog().info("Processing tagHandlers...");
            List<TagHandlerInfo> tagHandlerInfos = tagHandlerClasses.parallelStream()
                    .map(clazz -> processTagHandlerClass(clazz))
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparing(TagHandlerInfo::getTagName))
                    .collect(Collectors.toList());

            Taglib taglib = TaglibFactory.create(functionInfos, componentInfos, behaviorInfos, converterInfos, validatorInfos, tagHandlerInfos);
            taglib.setNamespace(shortUri == null ? uri : shortUri);
            taglib.setAliases(shortUri == null ? List.of() : List.of(uri));
            taglib.setShortName(shortName);
            taglib.setPrefix(prefix);
            taglib.setDisplayName(displayName);
            taglib.setDescription(description);

            // a taglib XML can only have one namespace
            writeXml(taglib, uri, shortName + ".taglib.xml");
            if (shortUri != null) {
                writeXml(taglib, shortUri, shortName + ".urn.taglib.xml");
            }

            // Save the taglib as JSON next to it, so that it is part of the jar
            File jsonFile = new File(outputDirectory, shortName + ".taglib.json");
            TaglibJsonWriter.write(jsonFile, taglib);
            getLog().info("Generated " + jsonFile.getAbsolutePath());

            if (jsonOutputFile != null) {
                Files.createDirectories(jsonOutputFile.toPath().toAbsolutePath().getParent());
                Files.copy(jsonFile.toPath(), jsonOutputFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                getLog().info("Generated " + jsonOutputFile.getAbsolutePath());
            }
            getLog().info("Taglib contains " + componentInfos.size() + " components and " + behaviorInfos.size() + " behaviors");
        }
        catch (Exception e) {
            getLog().error("Error generating taglib XML", e);
            throw new MojoExecutionException("Error generating taglib XML", e);
        }
    }

    private void writeXml(Taglib taglib, String namespace, String fileName) throws IOException {
        File file = new File(outputDirectory, fileName);
        TaglibXmlWriter.write(file, taglib, namespace);
        getLog().info("Generated " + file.getAbsolutePath());
    }

    private List<Class<?>> findAnnotatedClasses(Collection<Class<?>> projectClasses, Class<? extends Annotation> annotation) {
        getLog().info("Scanning for @" + annotation.getSimpleName() + " annotated classes...");

        List<Class<?>> foundClasses = new ArrayList<>();
        for (Class<?> c : projectClasses) {
            try {
                if (c.getAnnotation(annotation) != null) {
                    foundClasses.add(c);
                }
            }
            catch (Throwable e) {
                // Skip classes that can't be processed due to missing dependencies
                getLog().warn("Skipping class " + c.getName() + " during annotation scan: " + e.getMessage());
            }
        }

        Collection<String> classNames = foundClasses.stream().map(Class::getName).collect(Collectors.toList());
        getLog().info("Found classes: " + String.join(",", classNames));

        return foundClasses;
    }

    private List<FunctionInfo> findFunctionInfos(Collection<Class<?>> projectClasses) {
        getLog().info("Scanning for @" + Function.class.getName() + " annotated methods...");

        List<FunctionInfo> allFunctions = new ArrayList<>();
        for (Class<?> clazz : projectClasses) {
            try {
                List<FunctionInfo> functions = TaglibUtils.getFunctionInfos(clazz);
                if (!functions.isEmpty()) {
                    allFunctions.addAll(functions);
                }
            }
            catch (Throwable e) {
                // Skip classes that can't be processed due to missing dependencies
                getLog().debug("Skipping class " + clazz.getName() + " during function scan: " + e.getMessage());
            }
        }

        Collection<String> classNames = allFunctions.stream().map(FunctionInfo::getName).collect(Collectors.toList());
        getLog().info("Found functions: " + String.join(",", classNames));

        allFunctions.sort(Comparator.comparing(FunctionInfo::getName));

        return allFunctions;
    }

    private ComponentInfo processComponentClass(Class<?> componentClass) {
        try {
            getLog().debug("Processing @FacesComponent class: " + componentClass.getName());

            ComponentInfo componentInfo = TaglibUtils.getComponentInfo(componentClass);

            getLog().info("Processing component: " + componentClass.getName()
                    + ", type: " + componentInfo.getComponentType()
                    + ", tag: " + componentInfo.getTagName());

            checkAliasHandler(TagType.COMPONENT, componentClass, componentInfo.getHandlerClass(), componentInfo.getProperties());

            return componentInfo;
        }
        catch (Exception e) {
            getLog().error("Error processing component class: " + componentClass.getName(), e);
            return null;
        }
    }

    private void checkAliasHandler(TagType tagType, Class<?> clazz, Class<?> handlerClass, Map<String, Property> properties) {
        if (TaglibUtils.isAliasHandlerMissing(tagType, handlerClass, properties)) {
            getLog().warn("The handler of " + clazz.getName() + (handlerClass == null || handlerClass == clazz ? "" : " (" + handlerClass.getName() + ")")
                    + " must extend " + TaglibUtils.getAliasHandlers(tagType).stream().map(Class::getName).collect(Collectors.joining(" or "))
                    + " to support alias and relocation of attributes");
        }
    }

    private BehaviorInfo processBehaviorClass(Class<?> behaviorClass) {
        try {
            getLog().debug("Processing @FacesBehavior class: " + behaviorClass.getName());

            BehaviorInfo behaviorInfo = TaglibUtils.getBehaviorInfo(behaviorClass);

            getLog().info("Processing behavior: " + behaviorInfo.getBehaviorClass().getName()
                    + ", id: " + behaviorInfo.getBehaviorId()
                    + ", renderer: " + behaviorInfo.getRendererType()
                    + ", tag: " + behaviorInfo.getTagName());

            checkAliasHandler(TagType.BEHAVIOR, behaviorClass, behaviorInfo.getHandlerClass(), behaviorInfo.getProperties());

            return behaviorInfo;
        }
        catch (Exception e) {
            getLog().error("Error processing behavior class: " + behaviorClass.getName(), e);
            return null;
        }
    }

    private ConverterInfo processConverterClass(Class<?> behaviorClass) {
        try {
            getLog().debug("Processing @FacesConverter class: " + behaviorClass.getName());

            ConverterInfo converterInfo = TaglibUtils.getConverterInfo(behaviorClass);

            getLog().info("Processing converter: " + converterInfo.getConverterClass().getName()
                    + ", tag: " + converterInfo.getTagName());

            return converterInfo;
        }
        catch (Exception e) {
            getLog().error("Error processing behavior class: " + behaviorClass.getName(), e);
            return null;
        }
    }

    private ValidatorInfo processValidatorClass(Class<?> validatorClass) {
        try {
            getLog().debug("Processing @FacesValidator class: " + validatorClass.getName());

            ValidatorInfo validatorInfo = TaglibUtils.getValidatorInfo(validatorClass);

            getLog().info("Processing validator: " + validatorInfo.getValidatorClass().getName()
                    + ", id: " + validatorInfo.getValidatorId()
                    + ", tag: " + validatorInfo.getTagName());

            return validatorInfo;
        }
        catch (Exception e) {
            getLog().error("Error processing validator class: " + validatorClass.getName(), e);
            return null;
        }
    }

    private TagHandlerInfo processTagHandlerClass(Class<?> tagHandlerClass) {
        try {
            getLog().debug("Processing @FacesTagHandler class: " + tagHandlerClass.getName());

            TagHandlerInfo behaviorInfo = TaglibUtils.getTagHandlerInfo(tagHandlerClass);

            getLog().info("Processing tagHandler: " + behaviorInfo.getClazz().getName()
                    + ", tag: " + behaviorInfo.getTagName());

            checkAliasHandler(TagType.TAG_HANDLER, tagHandlerClass, tagHandlerClass, behaviorInfo.getProperties());

            return behaviorInfo;
        }
        catch (Exception e) {
            getLog().error("Error processing tagHandler class: " + tagHandlerClass.getName(), e);
            return null;
        }
    }

    private ClassLoader getProjectClassLoader(MavenProject project) {
        try {
            URL url = new File(project.getBuild().getOutputDirectory()).toURI().toURL();
            return new URLClassLoader(new URL[]{url}, this.getClass().getClassLoader());
        }
        catch (Exception e) {
            getLog().debug("Error getting class loader", e);
            return Thread.currentThread().getContextClassLoader();
        }
    }

    private Collection<Class<?>> getAllProjectClasses() {
        String b = project.getBuild().getOutputDirectory();
        ClassLoader classLoader = getProjectClassLoader(project);

        try (Stream<Path> stream = Files.walk(Path.of(b))) {
            final Collection<Class<?>> classes = new ArrayList<>();
            stream.filter(f -> f.toString().endsWith(".class"))
                    .forEach(f -> {
                        String currentFile = f.toString();
                        currentFile = currentFile.substring(b.length());
                        currentFile = currentFile.replace(".class", "");
                        currentFile = currentFile.replace("/", ".");
                        currentFile = currentFile.replace("\\", ".");
                        if (currentFile.startsWith(".")) {
                            currentFile = currentFile.substring(1);
                        }
                        try {
                            Class<?> clazz = classLoader.loadClass(currentFile);
                            classes.add(clazz);
                        }
                        catch (Throwable e) {
                            getLog().warn("Skipping class " + currentFile + " due to missing dependencies: " + e.getMessage());
                        }
                    });
            return classes;
        }
        catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
