package Controller; // El servlet pertenece al paquete Controller

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.HuellaCarbonoService; // Importa la clase del modelo que hace los cálculos

// Indica que este servlet responde a la URL /huella
@WebServlet("/huella")
public class huellaControler extends HttpServlet {
	private static final long serialVersionUID = 1L;
	
	// Instancia del servicio que contiene la lógica de negocio
    private final HuellaCarbonoService service = new HuellaCarbonoService();
    
    // Constructor vacío (llama al constructor de la superclase HttpServlet)
    public huellaControler() {
        super();
    }
    
    // Método que maneja las peticiones GET (cuando se accede a /huella)
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // No se calcula nada aquí (patrón PRG). Solo se pasan parámetros al JSP.
        // Se copian parámetros relevantes de la URL a atributos del request para que el JSP los use.
        copyParamToAttr(req, "error");
        copyParamToAttr(req, "op");
        copyParamToAttr(req, "kg");
        copyParamToAttr(req, "impacto");
        copyParamToAttr(req, "comp");

        // Se reenvía la petición al JSP dentro de WEB-INF 
        req.getRequestDispatcher("/WEB-INF/views/huella.jsp").forward(req, resp);
    }

    // Método auxiliar que copia un parámetro del request como atributo si no está vacío
    private void copyParamToAttr(HttpServletRequest req, String name) {
        String val = req.getParameter(name);
        if (val != null && !val.isBlank()) {
            req.setAttribute(name, val);
        }
    }

    // Método que maneja las peticiones POST (cuando el usuario envía el formulario)
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Contexto base del proyecto (para redirecciones)
        String context = req.getContextPath();

        // --- Obtener y limpiar parámetros ---
        String transporte = safeTrim(req.getParameter("transporte"));
        String kmStr = safeTrim(req.getParameter("km"));
        String diasStr = safeTrim(req.getParameter("dias"));
        String operacion = safeTrim(req.getParameter("op"));

        // --- Validaciones de entrada ---

        if (!isTransporteValido(transporte)) {
            redirectWithError(resp, context, "transporte_invalido");
            return;
        }

        Double kmDiarios = parseKm(kmStr);
        if (kmDiarios == null || kmDiarios <= 0) {
            redirectWithError(resp, context, "km_invalido");
            return;
        }

        Integer dias = parseDias(diasStr);
        if (dias == null || dias < 1 || dias > 7) {
            redirectWithError(resp, context, "dias_invalido");
            return;
        }

        if (!isOperacionValida(operacion)) {
            redirectWithError(resp, context, "operacion_invalida");
            return;
        }

        // --- Cálculo principal ---
        double kgSem = service.calcularSemanal(transporte, kmDiarios, dias);

        // Construir la URL base
        String redirectUrl = context + "/huella?op=" + encode(operacion)
                + "&kg=" + encode(Double.toString(kgSem));

        // Agregar parámetros adicionales según la operación
        if ("CLASIFICAR_IMPACTO".equals(operacion)) {
            redirectUrl += "&impacto=" + encode(service.clasificarImpacto(kgSem));
        } else if ("PROPONER_COMPENSACION".equals(operacion)) {
            redirectUrl += "&comp=" + encode(service.proponerCompensacion(kgSem));
        }

        // Redirigir al servlet con los resultados
        resp.sendRedirect(redirectUrl);
    }

    // ---------------- MÉTODOS AUXILIARES ----------------

    /**
     * Redirige con un parámetro de error.
     */
    private void redirectWithError(HttpServletResponse resp, String contextPath, String errorKey) throws IOException {
        resp.sendRedirect(contextPath + "/huella?error=" + encode(errorKey));
    }

    /**
     * Codifica texto para URLs (UTF-8).
     */
    private String encode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return value; // nunca debería pasar con UTF-8
        }
    }

    /**
     * Convierte el texto de km en número decimal.
     */
    private Double parseKm(String kmStr) {
        if (kmStr == null || kmStr.trim().isEmpty()) return null;
        try {
            return Double.parseDouble(kmStr.replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Convierte el texto de días en número entero.
     */
    private Integer parseDias(String diasStr) {
        if (diasStr == null || diasStr.trim().isEmpty()) return null;
        try {
            return Integer.parseInt(diasStr);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Verifica que el transporte sea válido.
     */
    private boolean isTransporteValido(String t) {
        if (t == null) return false;
        String val = t.toUpperCase();
        return "COCHE".equals(val) || "AUTOBUS".equals(val) || "TREN".equals(val)
                || "BICI".equals(val) || "PIE".equals(val);
    }

    /**
     * Verifica que la operación sea válida.
     */
    private boolean isOperacionValida(String op) {
        if (op == null) return false;
        return "CALC_SEMANAL".equals(op)
                || "CLASIFICAR_IMPACTO".equals(op)
                || "PROPONER_COMPENSACION".equals(op);
    }

    /**
     * Elimina espacios de una cadena o devuelve null si no hay valor.
     */
    private String safeTrim(String s) {
        return (s == null) ? null : s.trim();
    }

}
