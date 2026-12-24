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

import org.primefaces.maven.PageElement.Lines;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The text of a page, which knows the lines of its tags and attributes.
 */
final class PageSource {

    private static final Pattern XML_ENCODING = Pattern.compile("^\\s*<\\?xml[^>]*\\sencoding\\s*=\\s*[\"']([\\w.-]+)[\"']");
    private static final Pattern LINE_BREAK = Pattern.compile("\r\n|\r|\n");
    private static final Pattern ATTRIBUTE = Pattern.compile("([^\\s=\"'/<>]+)\\s*=\\s*(?:\"[^\"]*\"|'[^']*')");

    private final String text;
    private final List<Integer> lineStarts = new ArrayList<>(List.of(0));

    PageSource(byte[] content) {
        text = decode(content);
        Matcher matcher = LINE_BREAK.matcher(text);
        while (matcher.find()) {
            lineStarts.add(matcher.end());
        }
    }

    static String decode(byte[] content) {
        Matcher encoding = XML_ENCODING.matcher(new String(content, 0, Math.min(content.length, 200), StandardCharsets.ISO_8859_1));
        Charset charset = StandardCharsets.UTF_8;
        if (encoding.find()) {
            try {
                charset = Charset.forName(encoding.group(1));
            }
            catch (IllegalArgumentException e) {
                // unknown encoding
            }
        }
        String text = new String(content, charset);
        return text.startsWith("\uFEFF") ? text.substring(1) : text;
    }

    String getText() {
        return text;
    }

    /**
     * Finds the lines of a start tag and its attributes, as the parser only knows where the tag ends.
     */
    Lines findLines(String tagName, int endLine, int endColumn) {
        int end = lineStarts.get(endLine - 1) + endColumn - 1;
        int start = text.lastIndexOf('<', end - 1);
        if (start < 0 || !text.startsWith(tagName, start + 1)) {
            return new Lines(endLine, Map.of());
        }

        Map<String, Integer> attributes = new HashMap<>();
        Matcher matcher = ATTRIBUTE.matcher(text).region(start + 1 + tagName.length(), end);
        while (matcher.find()) {
            attributes.put(matcher.group(1), lineAt(matcher.start()));
        }
        return new Lines(lineAt(start), attributes);
    }

    private int lineAt(int offset) {
        int index = Collections.binarySearch(lineStarts, offset);
        return index >= 0 ? index + 1 : -index - 1;
    }
}
