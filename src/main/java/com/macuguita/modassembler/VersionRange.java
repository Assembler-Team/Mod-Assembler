/*
 * Copyright 2026 macuguita and To0pa
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by
 * the European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy of the Licence at:
 *
 * https://joinup.ec.europa.eu/software/page/eupl
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the Licence is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the Licence for the specific language governing permissions and
 * limitations under the Licence.
 */

package com.macuguita.modassembler;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * A set of versions that can be written in either loader family's syntax.
 *
 * <p>Accepts Maven ranges ({@code [1.21,1.22)}), Fabric predicates ({@code >=1.21 <1.22}, {@code ~1.21},
 * {@code ^1.2}, {@code 1.21.x}, alternatives separated by {@code ||}), {@code *} for any version, and a bare
 * version, which means that version or newer.
 *
 * <p>Fabric's {@code >=26-}, "26 including its pre-releases", becomes {@code [26-alpha,)} in Maven syntax, where
 * {@code alpha} sorts first, and the other way around. {@code ~}, {@code ^} and {@code .x} leave out the pre-releases
 * of the next version, as they do on Fabric.
 *
 * <p>When the input already is in the syntax of the target loader it is written out unchanged.
 */
public final class VersionRange implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Any version. */
    public static final VersionRange ANY = new VersionRange(new ArrayList<>(List.of(Interval.ALL)), null, null);

    private final List<Interval> intervals;
    private final String maven;
    private final List<String> fabric;

    private VersionRange(List<Interval> intervals, String maven, List<String> fabric) {
        this.intervals = intervals;
        this.maven = maven;
        this.fabric = fabric;
    }

    /**
     * Parses a range.
     *
     * @throws IllegalArgumentException if the range is malformed or can never match
     */
    public static VersionRange parse(String input) {
        String text = input.trim();
        if (text.isEmpty() || text.equals("*")) {
            return ANY;
        }
        return text.startsWith("[") || text.startsWith("(") ? parseMaven(text) : parseFabric(text);
    }

    /** Whether every version matches. */
    public boolean isAny() {
        return intervals.stream().anyMatch(Interval::isAll);
    }

    /** The range in Maven syntax, as used by NeoForge and Forge. */
    public String toMaven() {
        return maven != null ? maven : intervals.stream().map(Interval::toMaven).collect(Collectors.joining(","));
    }

    /** The range as Fabric predicates, any of which may match. */
    public List<String> toFabric() {
        return fabric != null ? List.copyOf(fabric) : intervals.stream().map(Interval::toFabric).toList();
    }

    private static VersionRange parseMaven(String text) {
        List<Interval> intervals = new ArrayList<>();
        int pos = 0;
        while (true) {
            char open = pos < text.length() ? text.charAt(pos) : 0;
            int end = pos + 1;
            while (end < text.length() && "[]()".indexOf(text.charAt(end)) < 0) {
                end++;
            }
            if ((open != '[' && open != '(') || end >= text.length() || "])".indexOf(text.charAt(end)) < 0) {
                throw malformed(text, "expected something like [1.0,2.0)");
            }
            boolean minInclusive = open == '[';
            boolean maxInclusive = text.charAt(end) == ']';
            String[] bounds = text.substring(pos + 1, end).split(",", -1);
            if (bounds.length == 1) {
                String version = version(bounds[0], text);
                if (!minInclusive || !maxInclusive) {
                    throw malformed(text, "a single version must be written as [" + version + "]");
                }
                intervals.add(new Interval(version, true, version, true));
            } else if (bounds.length == 2) {
                String min = bounds[0].isBlank() ? null : version(bounds[0], text);
                String max = bounds[1].isBlank() ? null : version(bounds[1], text);
                intervals.add(new Interval(minInclusive ? fromAlpha(min) : min, min != null && minInclusive,
                        maxInclusive ? max : fromAlpha(max), max != null && maxInclusive)
                        .requireNonEmpty(text));
            } else {
                throw malformed(text, "an interval has at most two bounds");
            }
            pos = end + 1;
            while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
                pos++;
            }
            if (pos >= text.length()) {
                break;
            }
            if (text.charAt(pos) != ',') {
                throw malformed(text, "intervals must be separated by commas");
            }
            pos++;
            while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
                pos++;
            }
        }
        return new VersionRange(intervals, text, null);
    }

    private static VersionRange parseFabric(String text) {
        List<Interval> intervals = new ArrayList<>();
        List<String> predicates = new ArrayList<>();
        for (String alternative : text.split("\\|\\|", -1)) {
            // Fabric Loader does not allow a space after an operator; be lenient and remove it.
            String predicate = alternative.trim().replaceAll("([<>=~^])\\s+", "$1").replaceAll("\\s+", " ");
            if (predicate.isEmpty()) {
                throw malformed(text, "empty alternative");
            }
            boolean bare = predicate.matches("[^<>=~^*\\s]+") && !isWildcard(predicate);
            if (bare) {
                predicate = ">=" + predicate;
            }
            Interval interval = Interval.ALL;
            for (String term : predicate.split(" ")) {
                interval = interval.intersect(parseTerm(term, text));
            }
            intervals.add(interval.requireNonEmpty(text));
            predicates.add(predicate);
        }
        return new VersionRange(intervals, null, predicates);
    }

    private static Interval parseTerm(String term, String text) {
        if (term.equals("*")) {
            return Interval.ALL;
        }
        String operator = "";
        for (String candidate : List.of(">=", "<=", ">", "<", "=", "~", "^")) {
            if (term.startsWith(candidate)) {
                operator = candidate;
                break;
            }
        }
        String version = version(term.substring(operator.length()), text);
        if (isWildcard(version)) {
            if (!operator.isEmpty() && !operator.equals("=")) {
                throw malformed(text, "wildcards cannot be combined with " + operator);
            }
            String base = version.substring(0, version.length() - 2);
            return new Interval(base + "-", true, bump(base, base.split("\\.").length - 1, text), false);
        }
        return switch (operator) {
            case ">=" -> new Interval(version, true, null, false);
            case ">" -> new Interval(version, false, null, false);
            case "<=" -> new Interval(null, false, version, true);
            case "<" -> new Interval(null, false, version, false);
            case "~" -> new Interval(version, true, bump(version, 1, text), false);
            case "^" -> new Interval(version, true, bump(version, 0, text), false);
            default -> new Interval(version, true, version, true);
        };
    }

    private static boolean isWildcard(String version) {
        return version.matches(".+\\.[xX*]");
    }

    private static String bump(String version, int index, String text) {
        String[] parts = version.split("[-+]", 2)[0].split("\\.");
        List<String> result = new ArrayList<>();
        try {
            for (int i = 0; i <= index; i++) {
                int part = i < parts.length ? Integer.parseInt(parts[i]) : 0;
                result.add(String.valueOf(i == index ? part + 1 : part));
            }
        } catch (NumberFormatException e) {
            throw malformed(text, "~, ^ and wildcards need a numeric version");
        }
        return String.join(".", result) + "-";
    }

    private static String version(String raw, String text) {
        String version = raw.trim();
        if (!version.matches("[0-9A-Za-z][0-9A-Za-z.+_-]*(\\.\\*)?")) {
            throw malformed(text, "'" + version + "' is not a version");
        }
        return version;
    }

    /** Maven sorts nothing before alpha, so a bound on it means the same as Fabric's empty pre-release. */
    private static String fromAlpha(String version) {
        return version != null && version.endsWith("-alpha")
                ? version.substring(0, version.length() - "alpha".length()) : version;
    }

    private static String toAlpha(String version) {
        return version == null ? "" : version.endsWith("-") ? version + "alpha" : version;
    }

    private static IllegalArgumentException malformed(String text, String why) {
        return new IllegalArgumentException("Invalid version range '" + text + "': " + why);
    }

    static int compare(String a, String b) {
        String[] left = a.split("\\+", 2)[0].split("-", 2);
        String[] right = b.split("\\+", 2)[0].split("-", 2);
        int release = compareParts(left[0].split("\\."), right[0].split("\\."), "0");
        if (release != 0 || left.length != right.length) {
            // 1.0-beta comes before 1.0
            return release != 0 ? release : Integer.compare(right.length, left.length);
        }
        return left.length == 1 ? 0 : compareParts(left[1].split("\\."), right[1].split("\\."), "");
    }

    private static int compareParts(String[] a, String[] b, String padding) {
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            String x = i < a.length ? a[i] : padding;
            String y = i < b.length ? b[i] : padding;
            boolean numeric = x.matches("\\d{1,18}") && y.matches("\\d{1,18}");
            int result = numeric ? Long.compare(Long.parseLong(x), Long.parseLong(y)) : x.compareTo(y);
            if (result != 0) {
                return result;
            }
        }
        return 0;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof VersionRange other
                && toMaven().equals(other.toMaven())
                && toFabric().equals(other.toFabric());
    }

    @Override
    public int hashCode() {
        return Objects.hash(toMaven(), toFabric());
    }

    @Override
    public String toString() {
        return toMaven();
    }

    private static final class Interval implements Serializable {
        private static final long serialVersionUID = 1L;
        static final Interval ALL = new Interval(null, false, null, false);

        final String min;
        final boolean minInclusive;
        final String max;
        final boolean maxInclusive;

        Interval(String min, boolean minInclusive, String max, boolean maxInclusive) {
            this.min = min;
            this.max = max;
            // No real version is exactly "26-", so these bounds can always take the form Maven can express.
            this.minInclusive = minInclusive || (min != null && min.endsWith("-"));
            this.maxInclusive = maxInclusive && !max.endsWith("-");
        }

        boolean isAll() {
            return min == null && max == null;
        }

        Interval intersect(Interval other) {
            Interval low = this;
            if (min == null) {
                low = other;
            } else if (other.min != null) {
                int c = compare(other.min, min);
                low = c > 0 || (c == 0 && !other.minInclusive) ? other : this;
            }
            Interval high = this;
            if (max == null) {
                high = other;
            } else if (other.max != null) {
                int c = compare(other.max, max);
                high = c < 0 || (c == 0 && !other.maxInclusive) ? other : this;
            }
            return new Interval(low.min, low.minInclusive, high.max, high.maxInclusive);
        }

        Interval requireNonEmpty(String text) {
            if (min != null && max != null) {
                int c = compare(min, max);
                if (c > 0 || (c == 0 && !(minInclusive && maxInclusive))) {
                    throw malformed(text, "no version can match it");
                }
            }
            return this;
        }

        String toMaven() {
            if (min != null && min.equals(max)) {
                return "[" + min + "]";
            }
            return (minInclusive ? "[" : "(") + toAlpha(min) + ","
                    + toAlpha(max) + (maxInclusive ? "]" : ")");
        }

        String toFabric() {
            if (isAll()) {
                return "*";
            }
            if (min != null && min.equals(max)) {
                return "=" + min;
            }
            List<String> terms = new ArrayList<>();
            if (min != null) {
                terms.add((minInclusive ? ">=" : ">") + min);
            }
            if (max != null) {
                terms.add((maxInclusive ? "<=" : "<") + max);
            }
            return String.join(" ", terms);
        }
    }
}
