package com.yemg.ubik2admin

import com.yemg.ubik2admin.core.common.AppJson
import com.yemg.ubik2admin.core.common.asObj
import com.yemg.ubik2admin.core.common.items
import com.yemg.ubik2admin.core.common.statPairs
import com.yemg.ubik2admin.domain.Product
import com.yemg.ubik2admin.domain.StockState
import com.yemg.ubik2admin.domain.toProduct
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainTest {
    private fun product(json: String): Product = AppJson.parseToJsonElement(json).asObj()!!.toProduct()!!

    @Test fun unknownStockIsNeverInvented() {
        val p = product("""{"_id":"1","name":"A","price":5,"active":true,"authorized":true}""")
        assertEquals(StockState.UNKNOWN, p.stockState)
        assertEquals("Existencia desconocida", p.publicExclusion())
    }

    @Test fun outOfStockIsExcluded() {
        val p = product("""{"id":"1","name":"A","price":5,"stock":0,"authorized":true}""")
        assertEquals(StockState.OUT, p.stockState)
        assertEquals("Agotado", p.publicExclusion())
    }

    @Test fun reservedReducesAvailability() {
        val p = product("""{"id":"1","name":"A","price":5,"stock":10,"reserved":10}""")
        assertEquals(0, p.available)
        assertEquals(StockState.OUT, p.stockState)
    }

    @Test fun invalidPriceAndMissingAuthorizationAreExcluded() {
        assertEquals("Sin precio válido", product("""{"id":"1","stock":9,"authorized":true}""").publicExclusion())
        assertEquals("Sin autorización", product("""{"id":"1","stock":9,"price":3}""").publicExclusion())
        assertEquals("Desactivado", product("""{"id":"1","stock":9,"price":3,"active":false,"authorized":true}""").publicExclusion())
    }

    @Test fun eligibleProductHasNoExclusion() {
        assertNull(product("""{"id":"1","name":"A","price":3,"stock":20,"authorized":true}""").publicExclusion())
    }

    @Test fun itemsAcceptsArrayOrWrappedObject() {
        assertEquals(2, AppJson.parseToJsonElement("""[{"id":"1"},{"id":"2"}]""").items().size)
        assertEquals(1, AppJson.parseToJsonElement("""{"data":[{"id":"1"}]}""").items().size)
        assertTrue(AppJson.parseToJsonElement("""{"x":1}""").items().isEmpty())
    }

    @Test fun statPairsOnlyNumericFields() {
        val pairs = AppJson.parseToJsonElement("""{"visits":12,"name":"x","ok":true,"orders":{"total":3}}""").statPairs()
        assertEquals(listOf("Visits" to "12", "Orders · total" to "3"), pairs)
    }
}
