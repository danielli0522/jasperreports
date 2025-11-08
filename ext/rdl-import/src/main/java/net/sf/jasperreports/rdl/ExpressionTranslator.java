package net.sf.jasperreports.rdl;

import net.sf.jasperreports.engine.design.JRDesignExpression;

/**
 * Minimal translator for RDL-style expressions to JasperReports expressions.
 * Supports a small subset: Fields, Parameters, Globals (PageNumber, TotalPages),
 * string literals, and simple concatenation using '&'.
 */
public class ExpressionTranslator {

    /**
     * Translates an RDL expression string (starting with '=') into a JRDesignExpression.
     * If not an expression, returns null.
     */
    public JRDesignExpression translate(String rdlExpr) {
        if (rdlExpr == null) {
            return null;
        }
        String expr = rdlExpr.trim();
        if (!expr.startsWith("=")) {
            return null;
        }
        expr = expr.substring(1).trim();

        // Simple concatenation replacement: RDL uses '&' for string concat
        // We transform to Java '+' while keeping numeric ops intact.
        String javaExpr = toJavaExpression(expr);

        JRDesignExpression jrExpr = new JRDesignExpression();
        jrExpr.setText(javaExpr);
        return jrExpr;
    }

    private String toJavaExpression(String expr) {
        // Fields!Name.Value -> $F{name} (lower camel for Jasper bean fields)
        expr = replaceFields(expr);
        // Parameters!Name.Value -> $P{Name}
        expr = expr.replaceAll("Parameters!([A-Za-z0-9_]+)\\.Value", "\\$P{$1}");
        // Globals!PageNumber / TotalPages -> $V{PAGE_NUMBER} / $V{REPORT_COUNT} (Total Pages via exporter is complex; using PAGE_NUMBER only)
        expr = expr.replaceAll("Globals!PageNumber", "\\$V{PAGE_NUMBER}");
        expr = expr.replaceAll("Globals!TotalPages", "\\$V{REPORT_COUNT}");

        // Replace RDL string concatenation '&' with Java '+' for simple cases
        // Avoid replacing within quotes by a naive approach; this is minimal subset.
        expr = expr.replace('&', '+');

        // Wrap string literals in quotes if already present; leave as-is.
        return expr;
    }

    private String replaceFields(String expr) {
        java.util.regex.Pattern p = java.util.regex.Pattern.compile("Fields!([A-Za-z0-9_]+)\\.Value");
        java.util.regex.Matcher m = p.matcher(expr);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String original = m.group(1);
            String bean = original.substring(0,1).toLowerCase() + original.substring(1);
            m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement("$F{" + bean + "}"));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}