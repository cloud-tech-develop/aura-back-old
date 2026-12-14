package com.cloud_technological.aura_pos.services;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import com.cloud_technological.aura_pos.dto.empresas.EmpresaDto;
import com.cloud_technological.aura_pos.dto.reportes.PrecioProveedorProductoDto;
import com.cloud_technological.aura_pos.dto.reportes.ReporteInventarioLineaDto;
import com.cloud_technological.aura_pos.repositories.compras.PrecioProveedorQueryRepository;
import com.cloud_technological.aura_pos.repositories.reportes.ReporteInventarioQueryRepository;
import com.cloud_technological.aura_pos.utils.ExcelEstilos;
import com.cloud_technological.aura_pos.utils.SecurityUtils;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.properties.VerticalAlignment;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class ReporteInventarioService {
    /** Encabezados y filas alternas de los PDF de Aura. */
    private static final DeviceRgb CABECERA    = new DeviceRgb(225, 232, 239);
    private static final DeviceRgb ALTERNA     = new DeviceRgb(223, 226, 231);
    private static final DeviceRgb DARK_HEADER = new DeviceRgb(30,  41,  59);
    private static final DeviceRgb LIGHT_BG    = new DeviceRgb(248, 250, 252);
    private static final DeviceRgb TEXT_GRAY   = new DeviceRgb(100, 116, 139);
    private static final DeviceRgb GREEN_BG    = new DeviceRgb(220, 252, 231);
    private static final DeviceRgb GREEN_TEXT  = new DeviceRgb(21,  128, 61);
    private static final DeviceRgb RED_BG      = new DeviceRgb(254, 226, 226);
    private static final DeviceRgb RED_TEXT    = new DeviceRgb(185, 28,  28);
    private static final DeviceRgb AMBER_BG    = new DeviceRgb(254, 243, 199);
    private static final DeviceRgb AMBER_TEXT  = new DeviceRgb(146, 64,  14);

    private static final Locale ES_CO = Locale.forLanguageTag("es-CO");
    private static final DateTimeFormatter F_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String VACIO = "—";

    private static final String[] COLUMNAS_EXCEL = {"SKU / Cód. Barras", "Producto", "Categoría", "Stock",
            "Costo", "IVA %", "Costo con IVA", "Precio venta",
            "Proveedor más barato", "Más barato: precio sin IVA", "Más barato: precio con IVA",
            "Más barato: última compra",
            "Proveedor más caro", "Más caro: precio sin IVA", "Más caro: precio con IVA", "Estado"};

    private final ReporteInventarioQueryRepository inventarioRepository;
    private final PrecioProveedorQueryRepository preciosRepository;
    private final SecurityUtils securityUtils;
    private final IEmpresaService empresaService;

    public ReporteInventarioService(ReporteInventarioQueryRepository inventarioRepository,
                                    PrecioProveedorQueryRepository preciosRepository,
                                    SecurityUtils securityUtils,
                                    IEmpresaService empresaService) {
        this.inventarioRepository = inventarioRepository;
        this.preciosRepository = preciosRepository;
        this.securityUtils = securityUtils;
        this.empresaService = empresaService;
    }

    /**
     * Informe de stock de la empresa: un producto por fila con su existencia, su
     * costo (sin y con IVA) y el proveedor que lo vende más barato y más caro.
     */
    public List<ReporteInventarioLineaDto> lineas() {
        Integer empresaId = securityUtils.getEmpresaId();
        List<ReporteInventarioLineaDto> lineas = inventarioRepository.lineas(empresaId);
        Map<Long, PrecioProveedorProductoDto> precios = preciosRepository.extremosPorProducto(empresaId);
        lineas.forEach(l -> l.setProveedores(precios.get(l.getProductoId())));
        return lineas;
    }

    // ── EXCEL ─────────────────────────────────────────────────
    public byte[] generarExcel() {
        List<ReporteInventarioLineaDto> lineas = lineas();

        try (XSSFWorkbook wb = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            XSSFSheet ws = wb.createSheet("Inventario");
            ExcelEstilos e = new ExcelEstilos(wb);
            int fila = e.encabezado(ws, "INFORME DE STOCK",
                    "Proveedores: último precio de compra de cada uno, con descuento y sin fletes", COLUMNAS_EXCEL);

            if (lineas.isEmpty()) {
                e.filaVacia(ws, fila, COLUMNAS_EXCEL.length, "No hay productos registrados");
            }
            for (int i = 0; i < lineas.size(); i++) {
                escribirFila(ws.createRow(fila + i), e, i, lineas.get(i));
            }
            e.ajustarAnchos(ws, COLUMNAS_EXCEL.length);

            wb.write(out);
            return out.toByteArray();

        } catch (IOException ex) {
            throw new IllegalStateException("Error generando Excel de inventario: " + ex.getMessage(), ex);
        }
    }

    private void escribirFila(Row r, ExcelEstilos e, int i, ReporteInventarioLineaDto l) {
        XSSFCellStyle texto = e.fila(i);
        XSSFCellStyle valor = e.filaValor(i);
        PrecioProveedorProductoDto p = proveedores(l);

        e.texto(r, 0, l.getSku(), texto);
        e.texto(r, 1, l.getNombre(), texto);
        e.texto(r, 2, l.getCategoria(), texto);
        e.numero(r, 3, l.getStock(), e.filaCantidad(i));
        e.numero(r, 4, l.getCosto(), valor);
        e.numero(r, 5, l.getIvaPorcentaje(), e.filaPorcentaje(i));
        e.numero(r, 6, l.getCostoConIva(), valor);
        e.numero(r, 7, l.getPrecio(), valor);
        e.texto(r, 8, p.getBaratoProveedorNombre(), texto);
        precio(r, 9, p.getBaratoPrecio(), e, i);
        precio(r, 10, p.getBaratoPrecioConIva(), e, i);
        e.texto(r, 11, p.getBaratoFecha() != null ? p.getBaratoFecha().format(F_FECHA) : null, texto);
        e.texto(r, 12, p.getCaroProveedorNombre(), texto);
        precio(r, 13, p.getCaroPrecio(), e, i);
        precio(r, 14, p.getCaroPrecioConIva(), e, i);
        e.texto(r, 15, estado(l), texto);
    }

    /** Sin precio la celda queda vacía: un 0 se leería como "lo regala". */
    private void precio(Row r, int col, BigDecimal valor, ExcelEstilos e, int i) {
        if (valor == null) e.texto(r, col, null, e.fila(i));
        else e.numero(r, col, valor, e.filaValor(i));
    }

    // ── PDF ───────────────────────────────────────────────────
    public byte[] generarPdf() {
        List<ReporteInventarioLineaDto> lineas = lineas();

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfDocument pdf = new PdfDocument(new PdfWriter(baos));
            Document document = new Document(pdf, PageSize.A4.rotate());
            document.setMargins(20, 20, 20, 20);

            addHeader(document, securityUtils.getEmpresaId());

            long activos = lineas.stream().filter(l -> Boolean.TRUE.equals(l.getActivo())).count();
            long sinStock = lineas.stream().filter(ReporteInventarioService::sinStock).count();
            addResumen(document, lineas.size(), activos, sinStock, lineas.size() - activos);

            document.add(new Paragraph("Detalle de Productos")
                .setBold().setFontSize(11).setFontColor(DARK_HEADER).setMarginTop(14).setMarginBottom(2));
            document.add(new Paragraph("Más barato y más caro: último precio de compra de cada proveedor, sin IVA. "
                    + "Si solo hay un proveedor, o todos cobran igual, no se muestra el más caro.")
                .setFontSize(7.5f).setFontColor(TEXT_GRAY).setMarginBottom(6));
            document.add(tablaPdf(lineas));

            addFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (IOException ex) {
            log.error("Error generando PDF de inventario: {}", ex.getMessage(), ex);
            throw new IllegalStateException("Error generando PDF de inventario: " + ex.getMessage(), ex);
        }
    }

    private Table tablaPdf(List<ReporteInventarioLineaDto> lineas) {
        String[] headers = {"SKU", "Producto", "Categoría", "Stock", "Costo", "IVA", "Costo + IVA", "P. Venta",
                "Proveedor más barato", "Proveedor más caro", "Estado"};
        Table tabla = new Table(UnitValue.createPercentArray(
                new float[]{0.8f, 1.6f, 0.9f, 0.5f, 0.7f, 0.4f, 0.75f, 0.75f, 1.3f, 1.3f, 0.6f}))
                .useAllAvailableWidth()
                // Sin esto un SKU largo estira su columna y ahoga las de proveedor.
                .setFixedLayout();
        for (String h : headers) {
            tabla.addHeaderCell(new Cell()
                .add(new Paragraph(h))
                .setBold().setFontSize(7.5f)
                .setBackgroundColor(CABECERA)
                .setFontColor(DARK_HEADER)
                .setBorder(Border.NO_BORDER)
                .setPadding(5));
        }

        int idx = 0;
        for (ReporteInventarioLineaDto l : lineas) {
            Color fondo = (idx++ % 2 == 0) ? ColorConstants.WHITE : ALTERNA;
            PrecioProveedorProductoDto p = proveedores(l);

            addCell(tabla, l.getSku(), fondo, TextAlignment.LEFT, false);
            addCell(tabla, l.getNombre(), fondo, TextAlignment.LEFT, false);
            addCell(tabla, l.getCategoria(), fondo, TextAlignment.LEFT, false);
            addStockCell(tabla, l, fondo);
            addCell(tabla, formatCOP(l.getCosto()), fondo, TextAlignment.RIGHT, false);
            addCell(tabla, cantidad(l.getIvaPorcentaje()) + "%", fondo, TextAlignment.CENTER, false);
            addCell(tabla, formatCOP(l.getCostoConIva()), fondo, TextAlignment.RIGHT, false);
            addCell(tabla, formatCOP(l.getPrecio()), fondo, TextAlignment.RIGHT, true);
            addProveedorCell(tabla, p.getBaratoProveedorNombre(), p.getBaratoPrecio(), GREEN_TEXT, fondo);
            addProveedorCell(tabla, p.getCaroProveedorNombre(), p.getCaroPrecio(), RED_TEXT, fondo);
            addEstadoCell(tabla, l, fondo);
        }

        if (lineas.isEmpty()) {
            tabla.addCell(new Cell(1, headers.length)
                .add(new Paragraph("No hay productos registrados").setFontColor(TEXT_GRAY).setItalic())
                .setBorder(Border.NO_BORDER).setPadding(12).setTextAlignment(TextAlignment.CENTER));
        }
        return tabla;
    }

    /** Nunca null: un producto sin compras sale con las columnas de proveedor vacías. */
    private static PrecioProveedorProductoDto proveedores(ReporteInventarioLineaDto l) {
        return l.getProveedores() != null ? l.getProveedores() : new PrecioProveedorProductoDto();
    }

    private static boolean sinStock(ReporteInventarioLineaDto l) {
        return Boolean.TRUE.equals(l.getActivo()) && l.getStock().signum() == 0;
    }

    private static String estado(ReporteInventarioLineaDto l) {
        if (!Boolean.TRUE.equals(l.getActivo())) return "Inactivo";
        return sinStock(l) ? "Sin stock" : "Activo";
    }

    // ── PDF helpers ───────────────────────────────────────────

    private void addHeader(Document document, Integer empresaId) {
        EmpresaDto empresa = empresaService.obtenerEmpresaActual(empresaId, null, null);

        // Banner superior
        Table banner = new Table(UnitValue.createPercentArray(new float[]{60, 40})).useAllAvailableWidth();
        banner.addCell(new Cell()
            .add(new Paragraph("INFORME DE STOCK").setBold().setFontSize(16).setFontColor(DARK_HEADER))
            .setBackgroundColor(CABECERA).setBorder(Border.NO_BORDER).setPadding(12));
        banner.addCell(new Cell()
            .add(new Paragraph("Generado el " + LocalDate.now().format(F_FECHA))
                .setFontSize(9).setFontColor(TEXT_GRAY))
            .setBackgroundColor(CABECERA).setBorder(Border.NO_BORDER).setPadding(12)
            .setTextAlignment(TextAlignment.RIGHT));
        document.add(banner);

        document.add(new Paragraph("\n").setFontSize(6));

        // Info empresa
        Table companyTable = new Table(UnitValue.createPercentArray(new float[]{15, 85})).useAllAvailableWidth();
        companyTable.setBorder(Border.NO_BORDER);

        Cell logoCell = new Cell()
            .setBorder(Border.NO_BORDER)
            .setVerticalAlignment(VerticalAlignment.MIDDLE);
        if (empresa.getLogoUrl() != null && !empresa.getLogoUrl().isBlank()) {
            try {
                Image logo = new Image(ImageDataFactory.create(empresa.getLogoUrl()));
                logo.setMaxWidth(70);
                logoCell.add(logo);
            } catch (Exception e) {
                log.warn("Logo load fail: {}", e.getMessage());
            }
        }
        companyTable.addCell(logoCell);

        Cell infoCell = new Cell()
            .setBorder(Border.NO_BORDER).setPaddingLeft(12)
            .setVerticalAlignment(VerticalAlignment.MIDDLE);
        infoCell.add(new Paragraph(empresa.getRazonSocial()).setBold().setFontSize(13).setFontColor(DARK_HEADER));
        infoCell.add(new Paragraph("NIT: " + empresa.getNit() + (empresa.getDv() != null ? "-" + empresa.getDv() : ""))
            .setFontSize(9).setFontColor(TEXT_GRAY).setMarginTop(-4));
        companyTable.addCell(infoCell);
        document.add(companyTable);

        document.add(new Paragraph("\n").setFontSize(3));
        document.add(new Table(UnitValue.createPercentArray(1)).useAllAvailableWidth()
            .setBorder(new SolidBorder(LIGHT_BG, 1)));
        document.add(new Paragraph("\n").setFontSize(6));
    }

    private void addResumen(Document document, int total, long activos, long sinStock, long inactivos) {
        Table grid = new Table(UnitValue.createPercentArray(new float[]{25, 25, 25, 25})).useAllAvailableWidth();
        grid.setBorder(Border.NO_BORDER).setMarginBottom(4);

        addResumenCard(grid, "Total productos",  String.valueOf(total),    LIGHT_BG,  TEXT_GRAY);
        addResumenCard(grid, "Activos",          String.valueOf(activos),  GREEN_BG,  GREEN_TEXT);
        addResumenCard(grid, "Sin stock",        String.valueOf(sinStock), AMBER_BG,  AMBER_TEXT);
        addResumenCard(grid, "Inactivos",        String.valueOf(inactivos),RED_BG,    RED_TEXT);

        document.add(grid);
    }

    private void addResumenCard(Table grid, String label, String value,
                                DeviceRgb bg, DeviceRgb textColor) {
        Cell cell = new Cell()
            .setBackgroundColor(bg).setBorder(Border.NO_BORDER).setPadding(10).setMargin(3);
        cell.add(new Paragraph(label).setFontSize(8).setFontColor(TEXT_GRAY).setBold());
        cell.add(new Paragraph(value).setFontSize(16).setFontColor(textColor).setBold().setMarginTop(2));
        grid.addCell(cell);
    }

    private void addCell(Table tabla, String value, Color bg, TextAlignment align, boolean bold) {
        Paragraph p = new Paragraph(value != null && !value.isBlank() ? value : VACIO).setFontSize(7.5f);
        if (bold) p.setBold();
        tabla.addCell(celda(bg, align).add(p));
    }

    private void addStockCell(Table tabla, ReporteInventarioLineaDto l, Color bg) {
        DeviceRgb color = l.getStock().signum() <= 0 ? RED_TEXT : GREEN_TEXT;
        tabla.addCell(celda(bg, TextAlignment.CENTER)
            .add(new Paragraph(cantidad(l.getStock())).setFontSize(7.5f).setBold().setFontColor(color)));
    }

    /** Nombre del proveedor y, debajo, a cuánto lo vende. */
    private void addProveedorCell(Table tabla, String nombre, BigDecimal precio, DeviceRgb color, Color bg) {
        if (nombre == null) {
            addCell(tabla, null, bg, TextAlignment.LEFT, false);
            return;
        }
        tabla.addCell(celda(bg, TextAlignment.LEFT)
            .add(new Paragraph(nombre).setFontSize(7.5f))
            .add(new Paragraph(formatCOP(precio)).setFontSize(7.5f).setBold().setFontColor(color)));
    }

    private void addEstadoCell(Table tabla, ReporteInventarioLineaDto l, Color bg) {
        DeviceRgb color = GREEN_TEXT;
        if (!Boolean.TRUE.equals(l.getActivo())) color = TEXT_GRAY;
        else if (sinStock(l)) color = AMBER_TEXT;
        tabla.addCell(celda(bg, TextAlignment.CENTER)
            .add(new Paragraph(estado(l)).setFontSize(7).setBold().setFontColor(color)));
    }

    private static Cell celda(Color bg, TextAlignment align) {
        return new Cell().setBackgroundColor(bg).setBorder(Border.NO_BORDER).setPadding(4).setTextAlignment(align);
    }

    private void addFooter(Document document) {
        document.add(new Paragraph("\n\n"));
        document.add(new Table(UnitValue.createPercentArray(1)).useAllAvailableWidth()
            .setBorder(new SolidBorder(LIGHT_BG, 0.5f)));
        document.add(new Paragraph("Este reporte es de uso interno. Impulsado por Aura POS — Gestión Inteligente")
            .setTextAlignment(TextAlignment.CENTER).setFontSize(8).setFontColor(TEXT_GRAY).setMarginTop(8));
    }

    // ── Helpers comunes ───────────────────────────────────────
    private static String formatCOP(BigDecimal v) {
        return String.format(ES_CO, "$ %,.0f", v != null ? v : BigDecimal.ZERO);
    }

    /** Cantidad sin ceros de relleno: 12, 1.250,5. */
    private static String cantidad(BigDecimal v) {
        NumberFormat f = NumberFormat.getNumberInstance(ES_CO);
        f.setMaximumFractionDigits(4);
        return f.format(v != null ? v : BigDecimal.ZERO);
    }
}
