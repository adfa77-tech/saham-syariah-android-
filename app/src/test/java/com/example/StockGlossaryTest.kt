package com.example

import com.example.domain.glossary.GlossaryCategory
import com.example.domain.glossary.StockGlossaryRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StockGlossaryTest {

  @Test
  fun glossaryHasComprehensiveUniqueTermsAcrossAllCategories() {
    val terms = StockGlossaryRepository.allTerms
    assertTrue("Expected at least 60 terms, got ${terms.size}", terms.size >= 60)

    val uniqueIds = terms.map { it.id }.toSet()
    assertEquals("Glossary term IDs must be unique", terms.size, uniqueIds.size)

    GlossaryCategory.entries
      .filter { it != GlossaryCategory.ALL }
      .forEach { cat ->
        assertTrue(
          "Category ${cat.name} must contain at least 4 terms",
          terms.count { it.category == cat } >= 4
        )
      }

    terms.forEach { item ->
      assertTrue("${item.id}: term must not be blank", item.term.isNotBlank())
      assertTrue("${item.id}: definition must not be blank", item.definition.isNotBlank())
      assertTrue("${item.id}: example must not be blank", item.example.isNotBlank())
    }
  }
}
