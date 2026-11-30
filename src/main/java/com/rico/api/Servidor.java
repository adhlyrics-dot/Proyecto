package com.rico.api;

import com.rico.excepcion.NegocioException;
import com.rico.modelo.Usuario;
import com.rico.servicio.AuthService;
import com.rico.servicio.TrazabilidadService;
import com.rico.util.Datos;
import com.rico.util.Json;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.function.BiFunction;

/**
 * Servidor HTTP (sin frameworks): sirve el index.html y expone la API que usa la página.
 *   POST /api/login      -> inicia sesión
 *   POST /api/<método>   -> ejecuta una operación (el cuerpo es un arreglo JSON con los argumentos)
 */
public class Servidor {
    private final AuthService auth = new AuthService();
    private final TrazabilidadService servicio = new TrazabilidadService();
    /** Tabla de rutas: nombre del método -> lambda que lo ejecuta. */
    private final Map<String, BiFunction<Usuario, List<Object>, Object>> rutas = new HashMap<>();

    public Servidor() {
        rutas.put("getLotes", (u, a) -> servicio.getLotes());
        rutas.put("getConfig", (u, a) -> servicio.getConfig());
        rutas.put("getProductos", (u, a) -> servicio.getProductos());
        rutas.put("getDespachos", (u, a) -> servicio.getDespachos());
        rutas.put("getMov", (u, a) -> servicio.getMov(u));
        rutas.put("registrar", (u, a) -> servicio.registrar(u, mapa(a, 0)));
        rutas.put("editar", (u, a) -> { servicio.editar(u, cad(a, 0), mapa(a, 1)); return null; });
        rutas.put("baja", (u, a) -> { servicio.baja(u, cad(a, 0), cad(a, 1)); return null; });
        rutas.put("salida", (u, a) -> servicio.salida(u, cad(a, 0), cad(a, 1), Datos.entero(arg(a, 2))));
        rutas.put("saveConfig", (u, a) ->
                { servicio.saveConfig(u, cad(a, 0), Datos.entero(arg(a, 1)), Datos.entero(arg(a, 2))); return null; });
    }

    public static void main(String[] args) throws IOException {
        int puerto = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        Servidor app = new Servidor();
        HttpServer http = HttpServer.create(new InetSocketAddress(puerto), 0);
        http.createContext("/api/", app::api);
        http.createContext("/", app::estatico);
        http.setExecutor(Executors.newFixedThreadPool(8));
        http.start();
        System.out.println("Trazabilidad Rico en http://localhost:" + puerto);
    }

    // ============================ API ============================
    private void api(HttpExchange ex) throws IOException {
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "POST, OPTIONS");
        if ("OPTIONS".equals(ex.getRequestMethod())) {
            ex.sendResponseHeaders(204, -1);
            ex.close();
            return;
        }
        if (!"POST".equals(ex.getRequestMethod())) {
            responder(ex, 405, error("Método no permitido."));
            return;
        }
        String metodo = ex.getRequestURI().getPath().substring("/api/".length());
        try {
            String cuerpo = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Object json = cuerpo.isBlank() ? List.of() : Json.leer(cuerpo);

            if (metodo.equals("login")) {
                Map<String, Object> d = (json instanceof Map) ? mapaDe(json) : Map.of();
                responder(ex, 200, ok(auth.login(Datos.texto(d.get("usuario")), Datos.texto(d.get("password")))));
                return;
            }

            String cab = ex.getRequestHeaders().getFirst("Authorization");
            String token = (cab != null && cab.startsWith("Bearer ")) ? cab.substring(7) : null;
            Usuario usuario = auth.validar(token).orElse(null);
            if (usuario == null) {
                responder(ex, 401, error("Sesión no válida o expirada. Inicie sesión nuevamente."));
                return;
            }
            var ruta = rutas.get(metodo);
            if (ruta == null) {
                responder(ex, 404, error("Operación desconocida: " + metodo));
                return;
            }
            @SuppressWarnings("unchecked")
            List<Object> args = (json instanceof List) ? (List<Object>) json : List.of();
            responder(ex, 200, ok(ruta.apply(usuario, args)));
        } catch (NegocioException e) {
            responder(ex, 200, error(e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            responder(ex, 500, error(e.getMessage() == null ? "Error interno del servidor." : e.getMessage()));
        }
    }

    private static Map<String, Object> ok(Object datos) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", true);
        m.put("data", datos);
        return m;
    }

    private static Map<String, Object> error(String mensaje) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", false);
        m.put("error", mensaje);
        return m;
    }

    private static Object arg(List<Object> a, int i) {
        return i < a.size() ? a.get(i) : null;
    }

    private static String cad(List<Object> a, int i) {
        return Datos.texto(arg(a, i));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> mapaDe(Object o) {
        return (Map<String, Object>) o;
    }

    private static Map<String, Object> mapa(List<Object> a, int i) {
        Object o = arg(a, i);
        if (!(o instanceof Map)) throw new NegocioException("Parámetros inválidos.");
        return mapaDe(o);
    }

    private static void responder(HttpExchange ex, int codigo, Object cuerpo) throws IOException {
        byte[] b = Json.aJson(cuerpo).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(codigo, b.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(b);
        }
    }

    // ============================ ARCHIVOS ESTÁTICOS (index.html) ============================
    private void estatico(HttpExchange ex) throws IOException {
        String ruta = ex.getRequestURI().getPath();
        if (ruta.equals("/")) ruta = "/index.html";
        if (ruta.contains("..")) {
            ex.sendResponseHeaders(400, -1);
            ex.close();
            return;
        }
        try (InputStream in = Servidor.class.getResourceAsStream("/web" + ruta)) {
            if (in == null) {
                byte[] nf = "404 - No encontrado".getBytes(StandardCharsets.UTF_8);
                ex.sendResponseHeaders(404, nf.length);
                try (OutputStream os = ex.getResponseBody()) { os.write(nf); }
                return;
            }
            byte[] b = in.readAllBytes();
            ex.getResponseHeaders().set("Content-Type", tipo(ruta));
            ex.sendResponseHeaders(200, b.length);
            try (OutputStream os = ex.getResponseBody()) { os.write(b); }
        }
    }

    private static String tipo(String ruta) {
        if (ruta.endsWith(".html")) return "text/html; charset=utf-8";
        if (ruta.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (ruta.endsWith(".css")) return "text/css; charset=utf-8";
        if (ruta.endsWith(".png")) return "image/png";
        if (ruta.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }
}
