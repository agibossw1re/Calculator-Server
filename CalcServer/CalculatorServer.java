import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.text.DecimalFormat;

public class CalculatorServer {

    private static double currentValue = 0;
    private static String currentOperator = "";
    private static String displayValue = "0";
    private static String equation = "";
    private static boolean startNewNumber = false;
    private static boolean decimalEntered = false;
    private static double memoryValue = 0; // Memory storage for M+, M-, MR features

    public static void main(String[] args) throws IOException {
        // Create an HTTP server listening on port 55551
        HttpServer server = HttpServer.create(new InetSocketAddress(55551), 0);

        // Define the context for the root path ("/")
        server.createContext("/", new CalculatorHandler());

        // Start the server
        server.start();
        System.out.println("Server started on port 55551. Open http://127.0.0.1:55551 in your browser.");
    }

    static class CalculatorHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Get the request path
            String path = exchange.getRequestURI().getPath();
            
            // Special case for root path
            if (path.equals("/")) {
                // Generate the HTML response and send it to the client
                String htmlResponse = generateHtml();
                sendResponse(exchange, htmlResponse, 200);
                return;
            }
            
            // Remove the leading "/"
            path = path.substring(1);
            
            // Process only known paths, otherwise just show the calculator
            boolean validAction = false;
            
            if (path.matches("[0-9]")) {
                handleDigit(path);
                validAction = true;
            } else {
                switch (path) {
                    case "plus":
                        handleOperator("+");
                        validAction = true;
                        break;
                    case "minus":
                        handleOperator("-");
                        validAction = true;
                        break;
                    case "multiply":
                        handleOperator("*");
                        validAction = true;
                        break;
                    case "divide":
                        handleOperator("/");
                        validAction = true;
                        break;
                    case "decimal":
                        handleDecimal();
                        validAction = true;
                        break;
                    case "equals":
                        handleEquals();
                        validAction = true;
                        break;
                    case "clear":
                        handleClear();
                        validAction = true;
                        break;
                    case "backspace":
                        handleBackspace();
                        validAction = true;
                        break;
                    case "memory-add":
                        handleMemoryAdd();
                        validAction = true;
                        break;
                    case "memory-subtract":
                        handleMemorySubtract();
                        validAction = true;
                        break;
                    case "memory-recall":
                        handleMemoryRecall();
                        validAction = true;
                        break;
                    case "memory-clear":
                        handleMemoryClear();
                        validAction = true;
                        break;
                    case "square":
                        handleSquare();
                        validAction = true;
                        break;
                    case "sqrt":
                        handleSquareRoot();
                        validAction = true;
                        break;
                }
            }
            
            // Always return the calculator interface regardless of path
            String htmlResponse = generateHtml();
            
            // Add message for invalid actions if applicable
            if (!validAction && !path.equals("favicon.ico")) {
                htmlResponse = htmlResponse.replace("<div class=\"calculator-title\">Scientific Calculator</div>", 
                    "<div class=\"calculator-title\">Scientific Calculator</div><p class=\"error-message\">Invalid action: " + path + "</p>");
            }
            
            sendResponse(exchange, htmlResponse, 200);
        }

        private void handleDigit(String digit) {
            if (startNewNumber) {
                displayValue = digit;
                startNewNumber = false;
                decimalEntered = false;
            } else if (displayValue.equals("0")) {
                displayValue = digit;
            } else {
                displayValue += digit;
            }
        }

        private void handleDecimal() {
            if (startNewNumber) {
                displayValue = "0.";
                startNewNumber = false;
                decimalEntered = true;
            } else if (!decimalEntered) {
                displayValue += ".";
                decimalEntered = true;
            }
        }

        private void handleBackspace() {
            // If we're in "start new number" mode or the result of a calculation,
            // backspace shouldn't do anything
            if (startNewNumber || displayValue.equals("Error")) {
                return;
            }
            
            // If there's only one character, set to 0
            if (displayValue.length() <= 1) {
                displayValue = "0";
                return;
            }
            
            // Remove the last character
            String newValue = displayValue.substring(0, displayValue.length() - 1);
            
            // Check if we've removed a decimal point
            decimalEntered = newValue.contains(".");
            
            // Update display value
            displayValue = newValue;
        }

        private void handleOperator(String operator) {
            if (!currentOperator.isEmpty() && !startNewNumber) {
                performCalculation();
            }
            
            // Add to equation
            if (equation.isEmpty()) {
                equation = formatNumber(Double.parseDouble(displayValue));
            }
            
            // Don't duplicate operators if user presses multiple operators in sequence
            if (!startNewNumber) {
                equation += " " + operator + " ";
            } else {
                // Replace the last operator
                int lastSpaceIndex = equation.lastIndexOf(" ");
                if (lastSpaceIndex != -1 && lastSpaceIndex + 2 < equation.length()) {
                    equation = equation.substring(0, lastSpaceIndex + 1) + operator + " ";
                }
            }
            
            currentValue = Double.parseDouble(displayValue);
            currentOperator = operator;
            startNewNumber = true;
        }

        private void handleEquals() {
            if (!currentOperator.isEmpty() && !startNewNumber) {
                // Add the current number to the equation
                equation += formatNumber(Double.parseDouble(displayValue));
                
                performCalculation();
                currentOperator = "";
                
                // Display the full equation with the result
                equation += " = " + displayValue;
                
                startNewNumber = true;
            }
        }

        private void handleMemoryAdd() {
            memoryValue += Double.parseDouble(displayValue);
            startNewNumber = true;
        }
        
        private void handleMemorySubtract() {
            memoryValue -= Double.parseDouble(displayValue);
            startNewNumber = true;
        }
        
        private void handleMemoryRecall() {
            displayValue = formatNumberForDisplay(memoryValue);
            startNewNumber = true;
        }
        
        private void handleMemoryClear() {
            memoryValue = 0;
        }
        
        private void handleSquare() {
            double value = Double.parseDouble(displayValue);
            value = value * value;
            
            if (equation.isEmpty() || equation.endsWith("= " + displayValue)) {
                equation = displayValue + "² = " + formatNumberForDisplay(value);
            } else {
                equation += displayValue + "² = " + formatNumberForDisplay(value);
            }
            
            displayValue = formatNumberForDisplay(value);
            startNewNumber = true;
        }
        
        private void handleSquareRoot() {
            double value = Double.parseDouble(displayValue);
            if (value < 0) {
                displayValue = "Error";
                equation = "√" + displayValue + " = Error (negative number)";
            } else {
                value = Math.sqrt(value);
                
                if (equation.isEmpty() || equation.endsWith("= " + displayValue)) {
                    equation = "√" + displayValue + " = " + formatNumberForDisplay(value);
                } else {
                    equation += "√" + displayValue + " = " + formatNumberForDisplay(value);
                }
                
                displayValue = formatNumberForDisplay(value);
            }
            startNewNumber = true;
        }

        private String formatNumber(double number) {
            if (number == (long) number) {
                return String.format("%d", (long) number);
            } else {
                return String.valueOf(number);
            }
        }

        private void performCalculation() {
            double newValue = Double.parseDouble(displayValue);
            switch (currentOperator) {
                case "+":
                    currentValue += newValue;
                    break;
                case "-":
                    currentValue -= newValue;
                    break;
                case "*":
                    currentValue *= newValue;
                    break;
                case "/":
                    if (newValue != 0) {
                        currentValue /= newValue;
                    } else {
                        displayValue = "Error";
                        equation += " Error: Division by zero";
                        return;
                    }
                    break;
            }
            
            // Format the result to remove trailing zeros for nice display
            displayValue = formatNumberForDisplay(currentValue);
        }

        private String formatNumberForDisplay(double number) {
            // Check if the number is an integer
            if (number == Math.floor(number)) {
                return String.format("%.0f", number);
            } else {
                // Use DecimalFormat to limit unnecessary decimal places
                DecimalFormat df = new DecimalFormat("#.######");
                return df.format(number);
            }
        }

        private void handleClear() {
            currentValue = 0;
            currentOperator = "";
            displayValue = "0";
            equation = "";
            startNewNumber = false;
            decimalEntered = false;
        }

        private String generateHtml() {
            String memoryIndicator = memoryValue != 0 ? "M" : "";
            
            return "<!DOCTYPE html>" +
                    "<html>" +
                    "<head>" +
                    "<title>Scientific Calculator</title>" +
                    "<style>" +
                    "body { font-family: 'Segoe UI', 'Helvetica Neue', Arial, sans-serif; margin: 0; padding: 0; display: flex; justify-content: center; align-items: center; height: 100vh; background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%); }" +
                    ".calculator { width: 320px; background-color: #fff; border-radius: 10px; box-shadow: 0 10px 30px rgba(0, 0, 0, 0.1); overflow: hidden; }" +
                    ".calculator-title { background-color: #4a69bd; color: white; padding: 15px; text-align: center; font-size: 20px; font-weight: bold; }" +
                    ".error-message { padding: 5px 15px; color: #e74c3c; font-size: 14px; margin: 0; }" +
                    ".memory-indicator { position: absolute; top: 10px; left: 15px; color: #e74c3c; font-weight: bold; }" +
                    ".display-container { padding: 20px; position: relative; background-color: #f8f9fa; }" +
                    ".equation { font-size: 14px; color: #6c757d; min-height: 18px; margin-bottom: 5px; word-wrap: break-word; }" +
                    ".display { font-size: 28px; text-align: right; margin-top: 5px; min-height: 40px; font-weight: bold; color: #2c3e50; }" +
                    ".buttons { display: grid; grid-template-columns: repeat(4, 1fr); padding: 15px; gap: 10px; }" +
                    ".memory-buttons { display: grid; grid-template-columns: repeat(4, 1fr); padding: 0 15px 5px; gap: 10px; }" +
                    ".special-buttons { display: grid; grid-template-columns: repeat(4, 1fr); padding: 0 15px 15px; gap: 10px; }" +
                    "a.button { display: flex; justify-content: center; align-items: center; height: 50px; text-decoration: none; border-radius: 5px; font-size: 18px; font-weight: 500; transition: all 0.2s ease; }" +
                    "a.number { background-color: #f8f9fa; color: #343a40; }" +
                    "a.number:hover { background-color: #e9ecef; }" +
                    "a.operator { background-color: #4a69bd; color: white; }" +
                    "a.operator:hover { background-color: #3c55a5; }" +
                    "a.equals { background-color: #38ada9; color: white; grid-column: span 1; }" +
                    "a.equals:hover { background-color: #2d8a87; }" +
                    "a.clear { background-color: #e74c3c; color: white; }" +
                    "a.clear:hover { background-color: #c0392b; }" +
                    "a.backspace { background-color: #fd79a8; color: white; }" +
                    "a.backspace:hover { background-color: #e84393; }" +
                    "a.memory { background-color: #575fcf; color: white; font-size: 14px; height: 40px; }" +
                    "a.memory:hover { background-color: #4a52c7; }" +
                    "a.special { background-color: #6c5ce7; color: white; font-size: 14px; height: 40px; }" +
                    "a.special:hover { background-color: #5d4bd8; }" +
                    ".footer { text-align: center; font-size: 12px; color: #6c757d; padding: 10px; border-top: 1px solid #dee2e6; }" +
                    "</style>" +
                    "</head>" +
                    "<body>" +
                    "<div class=\"calculator\">" +
                    "  <div class=\"calculator-title\">Scientific Calculator</div>" +
                    "  <div class=\"display-container\">" +
                    "    <div class=\"memory-indicator\">" + memoryIndicator + "</div>" +
                    "    <div class=\"equation\">" + equation + "</div>" +
                    "    <div class=\"display\">" + displayValue + "</div>" +
                    "  </div>" +
                    "  <div class=\"memory-buttons\">" +
                    "    <a href=\"/memory-add\" class=\"button memory\">M+</a>" +
                    "    <a href=\"/memory-subtract\" class=\"button memory\">M-</a>" +
                    "    <a href=\"/memory-recall\" class=\"button memory\">MR</a>" +
                    "    <a href=\"/memory-clear\" class=\"button memory\">MC</a>" +
                    "  </div>" +
                    "  <div class=\"special-buttons\">" +
                    "    <a href=\"/square\" class=\"button special\">x²</a>" +
                    "    <a href=\"/sqrt\" class=\"button special\">√x</a>" +
                    "    <a href=\"/backspace\" class=\"button backspace\">⌫</a>" +
                    "    <a href=\"/clear\" class=\"button clear\">C</a>" +
                    "  </div>" +
                    "  <div class=\"buttons\">" +
                    "    <a href=\"/7\" class=\"button number\">7</a>" +
                    "    <a href=\"/8\" class=\"button number\">8</a>" +
                    "    <a href=\"/9\" class=\"button number\">9</a>" +
                    "    <a href=\"/divide\" class=\"button operator\">÷</a>" +
                    "    <a href=\"/4\" class=\"button number\">4</a>" +
                    "    <a href=\"/5\" class=\"button number\">5</a>" +
                    "    <a href=\"/6\" class=\"button number\">6</a>" +
                    "    <a href=\"/multiply\" class=\"button operator\">×</a>" +
                    "    <a href=\"/1\" class=\"button number\">1</a>" +
                    "    <a href=\"/2\" class=\"button number\">2</a>" +
                    "    <a href=\"/3\" class=\"button number\">3</a>" +
                    "    <a href=\"/minus\" class=\"button operator\">−</a>" +
                    "    <a href=\"/0\" class=\"button number\">0</a>" +
                    "    <a href=\"/decimal\" class=\"button number\">.</a>" +
                    "    <a href=\"/equals\" class=\"button equals\">=</a>" +
                    "    <a href=\"/plus\" class=\"button operator\">+</a>" +
                    "  </div>" +
                    "  <div class=\"footer\">Java Calculator v2.1</div>" +
                    "</div>" +
                    "</body>" +
                    "</html>";
        }

        private void sendResponse(HttpExchange exchange, String response, int statusCode) throws IOException {
            byte[] responseBytes = response.getBytes("UTF-8");
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(statusCode, responseBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(responseBytes);
            }
        }
    }
}