package fluentquery.v1.utils;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/** String transformations shared by entity and column metadata resolution. */
public final class TextUtils {

    private static final Pattern SNAKE_CASE_PATTERN = Pattern.compile("([A-Z]+)([A-Z][a-z])");
    private static final Pattern CAMEL_CASE_PATTERN = Pattern.compile("([a-z\\d])([A-Z])");

    private TextUtils() {}

    /** Converts a non-blank camel-case or Pascal-case identifier to snake case. */
    public static String camelCaseToSnakeCase(String s) {
        Objects.requireNonNull(s, "String parameter cannot be null");

        if (s.isBlank()) {
            throw new IllegalArgumentException("String parameter is blank");
        }

        String step1 = SNAKE_CASE_PATTERN.matcher(s).replaceAll("$1_$2");

        return CAMEL_CASE_PATTERN.matcher(step1).replaceAll("$1_$2").toLowerCase();

    }

    /** Formats rendered SQL with clause and nested SELECT line breaks for console output. */
    public static String formatQuery(String query) {
        Objects.requireNonNull(query, "Query cannot be null");
        StringBuilder formatted = new StringBuilder(query.length() + 32);
        Deque<Boolean> subqueries = new ArrayDeque<>();
        int subqueryDepth = 0;
        String previousWord = "";
        boolean pendingSpace = false;
        int index = 0;

        while (index < query.length()) {
            char current = query.charAt(index);
            if (Character.isWhitespace(current)) {
                pendingSpace = true;
                index++;
                continue;
            }

            if (current == '"' || current == '\'') {
                appendPendingSpace(formatted, pendingSpace);
                formatted.append(current);
                index++;
                while (index < query.length()) {
                    char quoted = query.charAt(index++);
                    formatted.append(quoted);
                    if (quoted == current) {
                        if (index < query.length() && query.charAt(index) == current) {
                            formatted.append(query.charAt(index++));
                        } else {
                            break;
                        }
                    }
                }
                previousWord = "";
                pendingSpace = false;
                continue;
            }

            if (current == '(') {
                appendPendingSpace(formatted, pendingSpace);
                boolean subquery = nextWordIsSelect(query, index + 1);
                subqueries.push(subquery);
                formatted.append('(');
                if (subquery) {
                    subqueryDepth++;
                    appendLineBreak(formatted, subqueryDepth * 4);
                }
                pendingSpace = false;
                index++;
                continue;
            }

            if (current == ')') {
                boolean subquery = !subqueries.isEmpty() && subqueries.pop();
                if (subquery) {
                    subqueryDepth--;
                    appendLineBreak(formatted, subqueryDepth * 4);
                } else {
                    appendPendingSpace(formatted, pendingSpace);
                }
                formatted.append(')');
                pendingSpace = false;
                index++;
                continue;
            }

            if (Character.isLetter(current) || current == '_') {
                int wordEnd = index + 1;
                while (wordEnd < query.length()) {
                    char next = query.charAt(wordEnd);
                    if (!Character.isLetterOrDigit(next) && next != '_' && next != '$') {
                        break;
                    }
                    wordEnd++;
                }
                String word = query.substring(index, wordEnd);
                String normalized = word.toLowerCase(Locale.ROOT);
                if (isClauseStart(normalized)
                        || (normalized.equals("join") && !isJoinPrefix(previousWord))) {
                    appendLineBreak(formatted, subqueryDepth * 4);
                } else if (normalized.equals("on")
                        || normalized.equals("and")
                        || normalized.equals("or")) {
                    appendLineBreak(formatted, (subqueryDepth + 1) * 4);
                } else {
                    appendPendingSpace(formatted, pendingSpace);
                }
                formatted.append(word);
                previousWord = normalized;
                pendingSpace = false;
                index = wordEnd;
                continue;
            }

            if (current == ',') {
                trimTrailingSpaces(formatted);
                formatted.append(',');
                pendingSpace = true;
                index++;
                continue;
            }

            if (current != '.') {
                appendPendingSpace(formatted, pendingSpace);
            }
            formatted.append(current);
            pendingSpace = false;
            index++;
        }

        trimTrailingSpaces(formatted);
        return formatted.toString();
    }

    private static boolean isClauseStart(String word) {
        return switch (word) {
            case "from", "where", "left", "right", "inner", "full",
                    "natural", "cross", "limit", "offset", "group", "order", "having" -> true;
            default -> false;
        };
    }

    private static boolean isJoinPrefix(String word) {
        return switch (word) {
            case "left", "right", "inner", "full", "outer", "natural", "cross" -> true;
            default -> false;
        };
    }

    private static boolean nextWordIsSelect(String query, int index) {
        while (index < query.length() && Character.isWhitespace(query.charAt(index))) {
            index++;
        }

        char c = query.charAt(index + "select".length());

        return query.regionMatches(true, index, "select", 0, "select".length())
                && (index + "select".length() == query.length()
                || !Character.isLetterOrDigit(c)
                && c != '_'
                && c != '$');
    }

    private static void appendPendingSpace(StringBuilder formatted, boolean pendingSpace) {
        if (pendingSpace
                && !formatted.isEmpty()
                && formatted.charAt(formatted.length() - 1) != ' '
                && formatted.charAt(formatted.length() - 1) != '\n') {
            formatted.append(' ');
        }
    }

    private static void appendLineBreak(StringBuilder formatted, int indent) {
        trimTrailingSpaces(formatted);
        if (!formatted.isEmpty() && formatted.charAt(formatted.length() - 1) != '\n') {
            formatted.append('\n');
        }
        formatted.repeat(" ", indent);
    }

    private static void trimTrailingSpaces(StringBuilder formatted) {
        while (!formatted.isEmpty() && formatted.charAt(formatted.length() - 1) == ' ') {
            formatted.setLength(formatted.length() - 1);
        }
    }

}
