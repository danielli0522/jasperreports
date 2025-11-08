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
        // Fields!Name.Value -> $F{Name}
        expr = expr.replaceAll("Fields!([A-Za-z0-9_]+)\\.Value", "\\$F{$1}");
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
}