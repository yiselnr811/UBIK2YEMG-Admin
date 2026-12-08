package com.yemg.ubik2admin.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogExportTest {
    private fun p(n: String, price: Double, stock: Int, cat: String?, active: Boolean = true) =
        LProduct(n, n, price, stock, cat, active, 1, 0L)

    @Test fun excludesOutOfStockAndInactive() {
        val t = CatalogExport.text("Mi negocio", "CUP", listOf(
            p("Arroz", 250.0, 20, "Alimentos"), p("Frijoles", 400.0, 0, "Alimentos"),
            p("Jabón", 180.0, 15, "Higiene", active = false)), "08/12/2026")
        assertTrue(t.contains("Arroz — 250 CUP — Existencia: 20"))
        assertFalse(t.contains("Frijoles")); assertFalse(t.contains("Jabón")); assertFalse(t.contains("HIGIENE"))
        assertTrue(t.startsWith("CATÁLOGO — MI NEGOCIO")); assertTrue(t.endsWith("Actualizado: 08/12/2026"))
    }

    @Test fun reappearsWhenStockReturns() {
        val out = p("Azúcar", 300.0, 0, "Alimentos")
        assertFalse(CatalogExport.text("N", "CUP", listOf(out), "x").contains("Azúcar"))
        assertTrue(CatalogExport.text("N", "CUP", listOf(out.copy(stock = 8)), "x").contains("Azúcar"))
    }

    @Test fun operationTypes() {
        val a = p("A", 1.0, 1, null)
        assertEquals(OpType.CREATE, LocalCatalogRepository.typeFor(null, a))
        assertEquals(OpType.PRICE, LocalCatalogRepository.typeFor(a, a.copy(price = 2.0)))
        assertEquals(OpType.STOCK, LocalCatalogRepository.typeFor(a, a.copy(stock = 5)))
        assertEquals(OpType.DEACTIVATE, LocalCatalogRepository.typeFor(a, a.copy(active = false)))
        assertEquals(OpType.EDIT, LocalCatalogRepository.typeFor(a, a.copy(price = 2.0, stock = 5)))
    }
}
