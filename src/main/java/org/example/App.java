package org.example;

import java.util.*;

/**
 * Основной класс приложения для вычисления математических выражений.
 * Реализует парсер методом рекурсивного спуска.
 * * @author Максим
 * @version 1.0
 */
public class App {

    /**
     * Исключение, выбрасываемое при ошибках лексического анализа,
     * парсинга или вычислений (например, деление на ноль).
     */
    public static class CalcException extends RuntimeException {
        public CalcException(String message) {
            super(message);
        }
    }

    /**
     * Класс Лексер для проведения лексического анализа.
     * Преобразует входную строку в последовательность токенов.
     */
    public static class Lexer {
        /** Типы допустимых токенов в выражении. */
        public enum TokenType {
            NUMBER, NAME, PLUS, MINUS, STAR, SLASH, CARET, LPAREN, RPAREN, EOF
        }

        /**
         * Представляет отдельную логическую единицу (токен).
         */
        public static class Token {
            public final TokenType type;
            public final String value;

            public Token(TokenType type, String value) {
                this.type = type;
                this.value = value;
            }

            @Override
            public String toString() {
                return type + "(" + value + ")";
            }
        }

        private final String input;
        private int pos;

        /**
         * Создает новый экземпляр лексера.
         * @param input строка для анализа
         */
        public Lexer(String input) {
            this.input = input;
            this.pos = 0;
        }

        /**
         * Разбивает входную строку на список токенов.
         * @return список распознанных токенов
         * @throws CalcException если встречен неизвестный символ
         */
        public List<Token> tokenize() {
            List<Token> tokens = new ArrayList<>();
            while (pos < input.length()) {
                char c = input.charAt(pos);
                if (Character.isWhitespace(c)) {
                    pos++;
                } else if (Character.isDigit(c) || c == '.') {
                    tokens.add(readNumber());
                } else if (Character.isLetter(c)) {
                    tokens.add(readName());
                } else {
                    switch (c) {
                        case '+' -> { tokens.add(new Token(TokenType.PLUS, "+")); pos++; }
                        case '-' -> { tokens.add(new Token(TokenType.MINUS, "-")); pos++; }
                        case '*' -> { tokens.add(new Token(TokenType.STAR, "*")); pos++; }
                        case '/' -> { tokens.add(new Token(TokenType.SLASH, "/")); pos++; }
                        case '^' -> { tokens.add(new Token(TokenType.CARET, "^")); pos++; }
                        case '(' -> { tokens.add(new Token(TokenType.LPAREN, "(")); pos++; }
                        case ')' -> { tokens.add(new Token(TokenType.RPAREN, ")")); pos++; }
                        default -> throw new CalcException("Неизвестный символ: '" + c + "'");
                    }
                }
            }
            tokens.add(new Token(TokenType.EOF, ""));
            return tokens;
        }

        private Token readNumber() {
            int start = pos;
            while (pos < input.length() && (Character.isDigit(input.charAt(pos)) || input.charAt(pos) == '.')) {
                pos++;
            }
            return new Token(TokenType.NUMBER, input.substring(start, pos));
        }

        private Token readName() {
            int start = pos;
            while (pos < input.length() && Character.isLetterOrDigit(input.charAt(pos))) {
                pos++;
            }
            return new Token(TokenType.NAME, input.substring(start, pos));
        }
    }

    /**
     * Класс Парсер для синтаксического анализа списка токенов.
     * Строит абстрактное дерево выражений.
     */
    public static class Parser {
        /**
         * Узел дерева вычислений.
         */
        @FunctionalInterface
        public interface Node {
            /**
             * Вычисляет значение узла.
             * @param ctx контекст переменных
             * @return результат вычисления
             */
            double evaluate(Evaluator.Context ctx);
        }

        private final List<Lexer.Token> tokens;
        private int pos;

        public Parser(List<Lexer.Token> tokens) {
            this.tokens = tokens;
            this.pos = 0;
        }

        /**
         * Запускает разбор выражения.
         * @return корень дерева вычислений
         * @throws CalcException при синтаксической ошибке
         */
        public Node parse() {
            Node result = parseExpr();
            if (current().type != Lexer.TokenType.EOF) {
                throw new CalcException("Неожиданный символ после конца выражения: '" + current().value + "'");
            }
            return result;
        }

        private Node parseExpr() {
            Node left = parseTerm();
            while (current().type == Lexer.TokenType.PLUS || current().type == Lexer.TokenType.MINUS) {
                boolean isPlus = current().type == Lexer.TokenType.PLUS;
                consume();
                Node right = parseTerm();
                Node l = left;
                left = isPlus ? ctx -> l.evaluate(ctx) + right.evaluate(ctx) : ctx -> l.evaluate(ctx) - right.evaluate(ctx);
            }
            return left;
        }

        private Node parseTerm() {
            Node left = parsePower();
            while (current().type == Lexer.TokenType.STAR || current().type == Lexer.TokenType.SLASH) {
                boolean isMul = current().type == Lexer.TokenType.STAR;
                consume();
                Node right = parsePower();
                Node l = left;
                left = isMul ? ctx -> l.evaluate(ctx) * right.evaluate(ctx) : ctx -> {
                    double div = right.evaluate(ctx);
                    if (div == 0) throw new CalcException("Деление на ноль");
                    return l.evaluate(ctx) / div;
                };
            }
            return left;
        }

        private Node parsePower() {
            Node left = parseUnary();
            if (current().type == Lexer.TokenType.CARET) {
                consume();
                Node right = parsePower();
                return ctx -> Math.pow(left.evaluate(ctx), right.evaluate(ctx));
            }
            return left;
        }

        private Node parseUnary() {
            if (current().type == Lexer.TokenType.MINUS) {
                consume();
                Node operand = parseUnary();
                return ctx -> -operand.evaluate(ctx);
            }
            return parsePrimary();
        }

        private Node parsePrimary() {
            Lexer.Token token = current();
            if (token.type == Lexer.TokenType.NUMBER) {
                consume();
                double val = Double.parseDouble(token.value);
                return ctx -> val;
            }
            if (token.type == Lexer.TokenType.LPAREN) {
                consume();
                Node inner = parseExpr();
                expect(Lexer.TokenType.RPAREN, ")");
                return inner;
            }
            if (token.type == Lexer.TokenType.NAME) {
                String name = token.value;
                consume();
                if (current().type == Lexer.TokenType.LPAREN) {
                    consume();
                    Node arg = parseExpr();
                    expect(Lexer.TokenType.RPAREN, ")");
                    return ctx -> ctx.callFunction(name, arg.evaluate(ctx));
                }
                return ctx -> ctx.getVariable(name);
            }
            throw new CalcException("Ожидалось число или '(', найдено: " + token.value);
        }

        private Lexer.Token current() { return tokens.get(pos); }
        private void consume() { pos++; }
        private void expect(Lexer.TokenType type, String sym) {
            if (current().type != type) throw new CalcException("Ожидалось '" + sym + "'");
            consume();
        }
    }

    /**
     * Класс Вычислитель. Связывает парсинг и выполнение в единый процесс.
     */
    public static class Evaluator {
        /**
         * Хранилище переменных и функций для вычисления.
         */
        public static class Context {
            private final Map<String, Double> variables = new HashMap<>();

            /** Устанавливает значение переменной. */
            public void setVariable(String name, double value) { variables.put(name, value); }

            /** Получает значение переменной. @throws CalcException если переменная не найдена. */
            public double getVariable(String name) {
                if (!variables.containsKey(name)) throw new CalcException("Переменная '" + name + "' не определена");
                return variables.get(name);
            }

            /** Вызывает встроенную математическую функцию. */
            public double callFunction(String name, double arg) {
                return switch (name) {
                    case "sin" -> Math.sin(arg);
                    case "cos" -> Math.cos(arg);
                    case "tan" -> Math.tan(arg);
                    case "sqrt" -> {
                        if (arg < 0) throw new CalcException("sqrt от отрицательного числа");
                        yield Math.sqrt(arg);
                    }
                    case "abs" -> Math.abs(arg);
                    case "log" -> Math.log10(arg);
                    case "ln" -> Math.log(arg);
                    default -> throw new CalcException("Неизвестная функция: " + name);
                };
            }
        }

        private final Context context = new Context();

        /** @return текущий контекст переменных. */
        public Context getContext() { return context; }

        /**
         * Основной метод для вычисления строкового выражения.
         * @param expression математическая строка
         * @return результат вычисления
         */
        public double evaluate(String expression) {
            Lexer lexer = new Lexer(expression);
            Parser parser = new Parser(lexer.tokenize());
            return parser.parse().evaluate(context);
        }
    }

    /**
     * Точка входа в программу. Реализует REPL-цикл.
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.println("=== Калькулятор выражений (Всё в одном) ===");

        while (true) {
            System.out.print("\nВведите выражение (или 'exit'): ");
            String input = scanner.nextLine().trim();
            if (input.equalsIgnoreCase("exit")) break;
            if (input.isEmpty()) continue;

            try {
                Evaluator eval = new Evaluator();

                Set<String> vars = findVariables(input);
                for (String v : vars) {
                    System.out.print("  Значение " + v + " = ");
                    eval.getContext().setVariable(v, Double.parseDouble(scanner.nextLine()));
                }

                System.out.println("Результат: " + eval.evaluate(input));
            } catch (Exception e) {
                System.out.println("Ошибка: " + e.getMessage());
            }
        }
    }

    /**
     * Поиск всех уникальных переменных в строке выражения, исключая имена функций.
     * @param input строка выражения
     * @return набор имен переменных
     */
    static Set<String> findVariables(String input) {
        Set<String> functions = Set.of("sin", "cos", "tan", "sqrt", "abs", "log", "ln");
        Lexer lexer = new Lexer(input);
        List<Lexer.Token> tokens = lexer.tokenize();
        Set<String> vars = new LinkedHashSet<>();

        for (int i = 0; i < tokens.size(); i++) {
            Lexer.Token t = tokens.get(i);
            if (t.type == Lexer.TokenType.NAME && !functions.contains(t.value)) {
                if (!(i + 1 < tokens.size() && tokens.get(i + 1).type == Lexer.TokenType.LPAREN)) {
                    vars.add(t.value);
                }
            }
        }
        return vars;
    }
}