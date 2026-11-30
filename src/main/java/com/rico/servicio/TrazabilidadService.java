package com.rico.servicio;

import com.rico.dao.ConfigDAO;
import com.rico.dao.DespachoDAO;
import com.rico.dao.LoteDAO;
import com.rico.dao.MovimientoDAO;
import com.rico.dao.ProductoDAO;
import com.rico.excepcion.NegocioException;
import com.rico.modelo.Configuracion;
import com.rico.modelo.DetalleConsumo;
import com.rico.modelo.Despacho;
import com.rico.modelo.Lote;
import com.rico.modelo.Movimiento;
import com.rico.modelo.Perfil;
import com.rico.modelo.Producto;
import com.rico.modelo.Usuario;
import com.rico.util.Conexion;
import com.rico.util.Datos;
import com.rico.util.Fechas;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Reglas de negocio: PEPS, vencimientos, permisos por perfil y auditoría.
 * Cada operación corre en una transacción MySQL (o todo, o nada).
 */
public class TrazabilidadService {
    private static final Set<String> CAMARAS = Set.of("Graneles", "Rebanados");
    private static final Set<String> INSPECCIONES = Set.of("Conforme", "Observado");

    private final LoteDAO loteDao = new LoteDAO();
    private final ProductoDAO productoDao = new ProductoDAO();
    private final DespachoDAO despachoDao = new DespachoDAO();
    private final MovimientoDAO movimientoDao = new MovimientoDAO();
    private final ConfigDAO configDao = new ConfigDAO();

    // ============================ CONSULTAS ============================
    public List<Map<String, Object>> getLotes() {
        return Conexion.transaccion(c -> loteDao.listar(c).stream().map(Lote::aMapa).collect(Collectors.toList()));
    }

    public Map<String, Object> getConfig() {
        return Conexion.transaccion(c -> configDao.leer(c).aMapa());
    }

    public List<Map<String, Object>> getProductos() {
        return Conexion.transaccion(c -> productoDao.listar(c).stream().map(Producto::aMapa).collect(Collectors.toList()));
    }

    public List<Map<String, Object>> getDespachos() {
        return Conexion.transaccion(c -> despachoDao.listar(c).stream().map(Despacho::aMapa).collect(Collectors.toList()));
    }

    public List<Map<String, Object>> getMov(Usuario u) {
        exigirSuper(u);
        return Conexion.transaccion(c -> movimientoDao.listar(c).stream().map(Movimiento::aMapa).collect(Collectors.toList()));
    }

    // ============================ REGISTRAR ============================
    public String registrar(Usuario u, Map<String, Object> x) {
        exigirOperador(u);
        int q = Datos.entero(x.get("bandejas"));
        if (q < 1) throw new NegocioException("La cantidad debe ser un entero mayor a 0.");
        long ms = Fechas.aMs(Datos.texto(x.get("fechaReb")));
        String camara = Datos.texto(x.get("camara"));
        String producto = Datos.texto(x.get("producto")).trim();
        String categoria = Datos.texto(x.get("categoria")).trim();
        String insp = Datos.texto(x.get("inspeccion"));
        if (!CAMARAS.contains(camara)) throw new NegocioException("Cámara inválida.");
        if (producto.isEmpty() || categoria.isEmpty()) throw new NegocioException("Complete todos los campos.");
        if (!INSPECCIONES.contains(insp)) throw new NegocioException("Inspección inválida.");
        String fp = Datos.texto(x.get("fechaProd"));
        LocalDate fechaProd = fp.isBlank() ? Fechas.aFecha(ms) : Fechas.parseFecha(fp);

        return Conexion.transaccion(c -> {
            String prefijo = camara.equals("Graneles") ? "G" : "R";
            String id = prefijo + "-" + pad(configDao.siguiente(c, prefijo));
            Lote lote = Lote.crear(camara, id, producto, categoria, q, q, ms, fechaProd, insp, false, null);
            if (camara.equals("Rebanados")) {      // un rebanado descuenta de Graneles por PEPS
                lote.getOrigen().addAll(tomar(c, peps(c, "Graneles", producto), q, "Graneles"));
            }
            loteDao.insertar(c, lote);
            auditar(c, u, "ENTRADA " + camara, lote.resumenAuditoria()
                    + (lote.getOrigen().isEmpty() ? "" : " | origen PEPS: " + unir(lote.getOrigen())));
            return id;
        });
    }

    // ============================ EDITAR ============================
    public void editar(Usuario u, String id, Map<String, Object> x) {
        exigirOperador(u);
        int b = Datos.entero(x.get("bandejas"));
        String prod = Datos.texto(x.get("producto")).trim();
        String cat = Datos.texto(x.get("categoria"));
        String insp = Datos.texto(x.get("inspeccion"));
        if (cat.isEmpty() || prod.isEmpty()) throw new NegocioException("Categoría y producto son obligatorios.");
        if (!INSPECCIONES.contains(insp)) throw new NegocioException("Inspección inválida.");
        long ms = Fechas.aMs(Datos.texto(x.get("fechaReb")));
        String fp = Datos.texto(x.get("fechaProd"));
        if (fp.isBlank()) throw new NegocioException("Indique la fecha de producción.");
        LocalDate fechaProd = Fechas.parseFecha(fp);

        Conexion.transaccion(c -> {
            Lote l = loteDao.buscar(c, id).filter(y -> !y.isBaja())
                    .orElseThrow(() -> new NegocioException("Lote no editable."));
            int cons = l.consumido();
            boolean cambia = !prod.equals(l.getProducto()) || !cat.equals(l.getCategoria());
            if (l.getCamara().equals("Rebanados")) {
                if (b != l.getBandejas())
                    throw new NegocioException("En Rebanados la cantidad está ligada a la transferencia desde Graneles; no se puede cambiar.");
                if (cambia)
                    throw new NegocioException("En Rebanados el producto está ligado a la transferencia desde Graneles; no se puede cambiar.");
            } else {
                if (b < Math.max(1, cons))
                    throw new NegocioException("La cantidad no puede ser menor a lo ya consumido (" + cons + ").");
                if (cambia && cons > 0)
                    throw new NegocioException("No se puede cambiar el producto de un lote que ya tiene consumo.");
                l.setBandejas(b);
                l.setSaldo(b - cons);
            }
            l.setProducto(prod);
            l.setCategoria(cat);
            l.setMs(ms);
            l.setFechaProd(fechaProd);
            l.setInspeccion(insp);
            loteDao.actualizar(c, l);
            auditar(c, u, "EDICIÓN", id + " " + prod + " cant=" + b + " insp=" + insp);
            return null;
        });
    }

    // ============================ BAJA ============================
    public void baja(Usuario u, String id, String motivo) {
        exigirOperador(u);
        String m = motivo == null ? "" : motivo.trim();
        Conexion.transaccion(c -> {
            Lote l = loteDao.buscar(c, id).filter(y -> !y.isBaja())
                    .orElseThrow(() -> new NegocioException("Lote no encontrado o ya dado de baja."));
            if (m.isEmpty()) throw new NegocioException("Indique el motivo de la baja.");
            if (l.getSaldo() != l.getBandejas())
                throw new NegocioException("Solo se puede dar de baja un lote sin consumo ni despacho.");
            for (DetalleConsumo o : l.getOrigen()) {          // restituye a Graneles lo que se había descontado
                Lote g = loteDao.buscar(c, o.idLote()).orElse(null);
                if (g != null) {
                    g.restituir(o.cantidad());
                    loteDao.actualizar(c, g);
                }
            }
            l.darDeBaja(m);
            loteDao.actualizar(c, l);
            auditar(c, u, "BAJA", id + ": " + m + (l.getOrigen().isEmpty() ? "" : " (restituido a Graneles)"));
            return null;
        });
    }

    // ============================ SALIDA / DESPACHO ============================
    public String salida(Usuario u, String camara, String producto, int q) {
        exigirOperador(u);
        if (!CAMARAS.contains(camara)) throw new NegocioException("Cámara inválida.");
        if (producto.isBlank() || q < 1) throw new NegocioException("Indique producto y cantidad válidos.");

        return Conexion.transaccion(c -> {
            List<DetalleConsumo> det = tomar(c, peps(c, camara, producto), q, camara);
            String txt = unir(det);
            Despacho d = new Despacho("D-" + pad(configDao.siguiente(c, "D")), System.currentTimeMillis(),
                    camara, producto, u.getNombre(), u.getPerfil().etiqueta(), q);
            d.getDetalle().addAll(det);
            despachoDao.insertar(c, d);

            String msg = "Salida registrada por PEPS: " + txt;
            boolean quedaSaldo = loteDao.porCamaraYProducto(c, camara, producto).stream()
                    .anyMatch(l -> !l.isBaja() && l.getSaldo() > 0);
            if (camara.equals("Rebanados") && !quedaSaldo) {
                msg += "\nSaldo físico en cero: la orden de Rebanados queda cerrada.";
            }
            auditar(c, u, "SALIDA " + camara, producto + " x" + q + " → " + txt);
            return msg;
        });
    }

    // ============================ CONFIGURACIÓN ============================
    public void saveConfig(Usuario u, String camara, int dias, int margen) {
        exigirSuper(u);
        if (!CAMARAS.contains(camara)) throw new NegocioException("Cámara inválida.");
        if (dias < 1 || dias > 365) throw new NegocioException("Los días deben estar entre 1 y 365.");
        if (margen < 0) throw new NegocioException("Margen inválido.");
        Conexion.transaccion(c -> {
            configDao.guardar(c, camara, dias, margen);
            auditar(c, u, "CONFIG", camara + ": " + dias + " días, margen " + margen + "h");
            return null;
        });
    }

    // ============================ NÚCLEO PEPS (lambdas + streams) ============================
    /** Lotes habilitados, ordenados: primero el más antiguo en producción, luego entrada, luego ID. */
    private List<Lote> peps(Connection c, String camara, String producto) throws SQLException {
        Configuracion cfg = configDao.leer(c);
        long ahora = System.currentTimeMillis();
        return loteDao.porCamaraYProducto(c, camara, producto).stream()
                .filter(l -> l.habilitado(cfg, ahora))
                .sorted(Comparator.comparing(Lote::getFechaProd)
                        .thenComparingLong(Lote::getMs)
                        .thenComparingInt(Lote::numero))
                .collect(Collectors.toList());
    }

    /** Descuenta q bandejas recorriendo los lotes en orden. Lanza error si no alcanza. */
    private List<DetalleConsumo> tomar(Connection c, List<Lote> lotes, int q, String etiqueta) throws SQLException {
        int total = lotes.stream().mapToInt(Lote::getSaldo).sum();
        if (total < q) {
            throw new NegocioException(etiqueta + ": saldo habilitado insuficiente (" + total + " disponibles, " + q
                    + " solicitadas). Solo cuentan lotes conformes, con saldo y vigentes.");
        }
        List<DetalleConsumo> usados = new ArrayList<>();
        int resto = q;
        for (Lote l : lotes) {
            if (resto <= 0) break;
            int cant = Math.min(l.getSaldo(), resto);
            l.consumir(cant);
            loteDao.actualizar(c, l);
            usados.add(new DetalleConsumo(l.getId(), cant));
            resto -= cant;
        }
        return usados;
    }

    // ============================ APOYO ============================
    private void exigirOperador(Usuario u) {
        if (!u.getPerfil().puedeOperar()) {
            throw new NegocioException("Su perfil (" + u.getPerfil().etiqueta() + ") no tiene permiso para esta acción.");
        }
    }

    private void exigirSuper(Usuario u) {
        if (u.getPerfil() != Perfil.SUPER_USUARIO) {
            throw new NegocioException("Su perfil (" + u.getPerfil().etiqueta() + ") no tiene permiso para esta acción.");
        }
    }

    private void auditar(Connection c, Usuario u, String accion, String detalle) throws SQLException {
        movimientoDao.insertar(c, new Movimiento(0, System.currentTimeMillis(), u.getNombre(),
                u.getPerfil().etiqueta(), accion, detalle));
    }

    private static String unir(List<DetalleConsumo> det) {
        return det.stream().map(o -> o.idLote() + " (" + o.cantidad() + ")").collect(Collectors.joining(", "));
    }

    private static String pad(int n) {
        return String.format("%04d", n);
    }
}
