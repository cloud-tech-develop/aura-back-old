package com.cloud_technological.aura_pos.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.cloud_technological.aura_pos.dto.empresas.EmpresaDto;
import com.cloud_technological.aura_pos.dto.reportes.PrecioProveedorProductoDto;
import com.cloud_technological.aura_pos.dto.reportes.ReporteInventarioLineaDto;
import com.cloud_technological.aura_pos.repositories.compras.PrecioProveedorQueryRepository;
import com.cloud_technological.aura_pos.repositories.reportes.ReporteInventarioQueryRepository;
import com.cloud_technological.aura_pos.utils.SecurityUtils;

class ReporteInventarioServiceTest {

    private static final int EMPRESA = 1;

    private ReporteInventarioService service;

    @BeforeEach
    void preparar() {
        SecurityUtils seguridad = mock(SecurityUtils.class);
        when(seguridad.getEmpresaId()).thenReturn(EMPRESA);

        EmpresaDto empresa = new EmpresaDto();
        empresa.setRazonSocial("Ferretería de prueba");
        empresa.setNit("900123456");
        IEmpresaService empresas = mock(IEmpresaService.class);
        when(empresas.obtenerEmpresaActual(any(), any(), any())).thenReturn(empresa);

        PrecioProveedorProductoDto precios = new PrecioProveedorProductoDto();
        precios.setProductoId(1L);
        precios.setProveedores(2);
        precios.setBaratoProveedorNombre("Distribuidora del Norte S.A.S.");
        precios.setBaratoPrecio(new BigDecimal("9500"));
        precios.setBaratoPrecioConIva(new BigDecimal("11305"));
        precios.setBaratoFecha(LocalDate.of(2026, 12, 1));
        precios.setCaroProveedorNombre("Comercial Andina LTDA");
        precios.setCaroPrecio(new BigDecimal("12000"));
        precios.setCaroPrecioConIva(new BigDecimal("14280"));

        ReporteInventarioQueryRepository inventario = mock(ReporteInventarioQueryRepository.class);
        when(inventario.lineas(EMPRESA)).thenReturn(List.of(
                linea(1L, "7701234567890123456789", "Martillo de uña 16 oz"), linea(2L, null, "Sin compras")));
        PrecioProveedorQueryRepository proveedores = mock(PrecioProveedorQueryRepository.class);
        when(proveedores.extremosPorProducto(EMPRESA)).thenReturn(Map.of(1L, precios));

        service = new ReporteInventarioService(inventario, proveedores, seguridad, empresas);
    }

    private static ReporteInventarioLineaDto linea(long id, String sku, String nombre) {
        ReporteInventarioLineaDto l = new ReporteInventarioLineaDto();
        l.setProductoId(id);
        l.setSku(sku);
        l.setNombre(nombre);
        l.setStock(new BigDecimal("12.5"));
        l.setCosto(new BigDecimal("10000"));
        l.setPrecio(new BigDecimal("18000"));
        l.setIvaPorcentaje(new BigDecimal("19"));
        l.setActivo(true);
        return l;
    }

    @Test
    void elExcelTraeCostoConIvaYProveedores() throws IOException {
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(service.generarExcel()))) {
            Row martillo = wb.getSheetAt(0).getRow(4);
            assertEquals(12.5, martillo.getCell(3).getNumericCellValue());
            assertEquals(11900, martillo.getCell(6).getNumericCellValue());
            assertEquals("Distribuidora del Norte S.A.S.", martillo.getCell(8).getStringCellValue());
            assertEquals(9500, martillo.getCell(9).getNumericCellValue());
            assertEquals("Comercial Andina LTDA", martillo.getCell(12).getStringCellValue());

            // Sin compras: vacío, no un 0 que parezca precio.
            assertEquals("", wb.getSheetAt(0).getRow(5).getCell(9).getStringCellValue());
        }
    }

    @Test
    void elPdfSeGeneraAunConProductosSinCompras() {
        byte[] pdf = service.generarPdf();
        assertTrue(pdf.length > 1000);
    }
}
