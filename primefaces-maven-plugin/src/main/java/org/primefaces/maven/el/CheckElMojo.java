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
package org.primefaces.maven.el;

import org.primefaces.maven.AbstractCheckMojo;
import org.primefaces.maven.PageChecker;
import org.primefaces.maven.Taglibs;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Set;

import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.ResolutionScope;

/**
 * Checks the EL expressions in the XHTML pages of the project against its classes.
 */
@Mojo(name = "check-el",
        defaultPhase = LifecyclePhase.PROCESS_CLASSES,
        requiresDependencyResolution = ResolutionScope.COMPILE_PLUS_RUNTIME,
        threadSafe = true
)
public class CheckElMojo extends AbstractCheckMojo {

    private ProjectClasspath classpath;
    private ExpressionChecker expressionChecker;
    private boolean compiled;

    @Override
    protected void init(ClassLoader classLoader, List<File> entries, boolean compiled) throws IOException {
        this.classpath = new ProjectClasspath(classLoader, entries);
        this.expressionChecker = new ExpressionChecker(classpath, new Beans(classpath, entries));
        this.compiled = compiled;
    }

    @Override
    protected PageChecker<?> createChecker(Taglibs taglibs, String path, byte[] content) {
        return new ElPageChecker(taglibs, classpath, expressionChecker, path, content);
    }

    /**
     * An incomplete classpath hides mistakes, so report what could not be checked.
     */
    @Override
    protected void reportDetails() {
        if (!compiled) {
            getLog().warn("The project is not compiled, its beans are not checked");
        }
        Set<String> notLoadable = classpath.getNotLoadable();
        if (!notLoadable.isEmpty()) {
            getLog().warn(notLoadable.size() + " classes cannot be loaded and are not checked: " + abbreviate(notLoadable));
        }
        getLog().info(expressionChecker.getExpressionCount() + " EL expressions, " + expressionChecker.getPartiallyCheckedCount()
                + " of them only checked partially, as a type is unknown");
    }
}
