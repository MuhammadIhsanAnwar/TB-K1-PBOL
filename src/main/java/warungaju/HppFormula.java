package warungaju;

import java.util.List;
import java.util.Locale;

final class HppFormula {
    static final String DEFAULT_FORMULA = "biaya";
    private static final int MAX_LENGTH = 256;

    private HppFormula() {
    }

    static String normalize(String formula) {
        if (formula == null || formula.trim().isEmpty()) {
            throw new ValidasiException("Rumus HPP tidak boleh kosong.");
        }
        String normalized = formula.trim();
        if (normalized.length() > MAX_LENGTH) {
            throw new ValidasiException("Rumus HPP maksimal " + MAX_LENGTH + " karakter.");
        }
        new Parser(normalized, 10000, true).parse();
        return normalized;
    }

    static void validateForProducts(String formula, List<Produk> products) {
        String normalized = normalize(formula);
        if (products == null || products.isEmpty()) return;
        for (Produk product : products) {
            calculateHpp(normalized, product.getBiayaProduksi());
        }
    }

    static double calculateHpp(String formula, double biaya) {
        double result = calculate(formula, biaya);
        if (result < 0) {
            throw new ValidasiException("Rumus HPP menghasilkan nilai negatif.");
        }
        return result;
    }

    private static double calculate(String formula, double biaya) {
        if (Double.isNaN(biaya) || Double.isInfinite(biaya)) {
            throw new ValidasiException("Biaya per unit harus berupa angka yang valid.");
        }
        Parser parser = new Parser(formula, biaya, false);
        double result = parser.parse();
        if (Double.isNaN(result) || Double.isInfinite(result)) {
            throw new ValidasiException("Rumus HPP menghasilkan nilai yang tidak valid.");
        }
        return result;
    }

    private static final class Parser {
        private final String expression;
        private final double biaya;
        private final boolean validateOnly;
        private int position;
        private int nesting;

        Parser(String expression, double biaya, boolean validateOnly) {
            this.expression = expression;
            this.biaya = biaya;
            this.validateOnly = validateOnly;
        }

        double parse() {
            double result = expression();
            skipWhitespace();
            if (position != expression.length()) {
                throw invalidExpression();
            }
            return result;
        }

        private double expression() {
            double result = term();
            while (true) {
                skipWhitespace();
                if (consume('+')) {
                    result += term();
                } else if (consume('-')) {
                    result -= term();
                } else {
                    return result;
                }
            }
        }

        private double term() {
            double result = unary();
            while (true) {
                skipWhitespace();
                if (consume('*')) {
                    result *= unary();
                } else if (consume('/')) {
                    double divisor = unary();
                    result = validateOnly && divisor == 0 ? 0 : result / divisor;
                } else {
                    return result;
                }
            }
        }

        private double unary() {
            skipWhitespace();
            if (consume('+')) return unary();
            if (consume('-')) return -unary();
            return primary();
        }

        private double primary() {
            skipWhitespace();
            if (consume('(')) {
                if (++nesting > 32) {
                    throw new ValidasiException("Rumus HPP memiliki tanda kurung terlalu dalam.");
                }
                double result = expression();
                skipWhitespace();
                if (!consume(')')) throw invalidExpression();
                nesting--;
                return result;
            }

            if (position < expression.length()
                    && Character.isLetter(expression.charAt(position))) {
                int start = position++;
                while (position < expression.length()
                        && (Character.isLetterOrDigit(expression.charAt(position))
                            || expression.charAt(position) == '_')) {
                    position++;
                }
                String variable = expression.substring(start, position)
                    .toLowerCase(Locale.ROOT);
                if ("biaya".equals(variable)) return biaya;
                throw new ValidasiException("Variabel \"" + variable
                    + "\" tidak dikenal. Gunakan variabel biaya.");
            }

            return number();
        }

        private double number() {
            skipWhitespace();
            int start = position;
            boolean digit = false;
            boolean decimal = false;
            while (position < expression.length()) {
                char character = expression.charAt(position);
                if (Character.isDigit(character)) {
                    digit = true;
                    position++;
                } else if (character == '.' && !decimal) {
                    decimal = true;
                    position++;
                } else {
                    break;
                }
            }
            if (!digit) throw invalidExpression();
            try {
                return Double.parseDouble(expression.substring(start, position));
            } catch (NumberFormatException ex) {
                throw invalidExpression();
            }
        }

        private boolean consume(char expected) {
            if (position >= expression.length() || expression.charAt(position) != expected) {
                return false;
            }
            position++;
            return true;
        }

        private void skipWhitespace() {
            while (position < expression.length()
                    && Character.isWhitespace(expression.charAt(position))) {
                position++;
            }
        }

        private ValidasiException invalidExpression() {
            return new ValidasiException("Rumus HPP tidak valid di posisi " + (position + 1)
                + ". Gunakan angka, variabel biaya, operator + - * /, dan tanda kurung.");
        }
    }
}
