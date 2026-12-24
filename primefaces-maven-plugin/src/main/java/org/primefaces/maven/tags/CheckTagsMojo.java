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
package org.primefaces.maven.tags;

import org.primefaces.maven.AbstractCheckMojo;
import org.primefaces.maven.PageChecker;
import org.primefaces.maven.Taglibs;

import java.io.File;
import java.util.List;
import java.util.function.Predicate;

import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.ResolutionScope;

/**
 * Checks the tags, attributes, facets and events in the XHTML pages of the project.
 */
@Mojo(name = "check-tags",
        defaultPhase = LifecyclePhase.PROCESS_CLASSES,
        requiresDependencyResolution = ResolutionScope.COMPILE_PLUS_RUNTIME,
        threadSafe = true
)
public class CheckTagsMojo extends AbstractCheckMojo {

    private Predicate<String> classExists;

    @Override
    protected void init(ClassLoader classLoader, List<File> classpath, boolean compiled) {
        // without compiled classes, the classes of the project would be reported as missing
        this.classExists = name -> !compiled || classLoader.getResource(name.replace('.', '/') + ".class") != null;
    }

    @Override
    protected PageChecker<?> createChecker(Taglibs taglibs, String path, byte[] content) {
        return new TagPageChecker(taglibs, classExists, path, content);
    }
}
