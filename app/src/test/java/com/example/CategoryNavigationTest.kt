package com.example

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.unit.dp
import com.example.data.ProductEntity
import com.example.data.StoreCategory
import com.example.ui.screens.CategoriesProductsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.ChahalKiryanaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CategoryNavigationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleProducts = listOf(
        ProductEntity(id = 1, name = "आशीर्वाद शुद्ध चक्की आटा", categoryKey = "aata", price = 240, unit = "5 किग्रा", stock = 20, isFeatured = true),
        ProductEntity(id = 2, name = "प्रीमियम बासमती चावल", categoryKey = "rice", price = 115, unit = "1 किग्रा", stock = 20, isFeatured = true),
        ProductEntity(id = 3, name = "कच्ची घानी सरसों तेल", categoryKey = "oil", price = 165, unit = "1 लीटर", stock = 20, isFeatured = true),
        ProductEntity(id = 4, name = "पार्ले-जी ग्लूकोज़ बिस्किट", categoryKey = "biscuits", price = 10, unit = "पैकेट", stock = 50, isFeatured = true),
        ProductEntity(id = 5, name = "बीकानेरी भुजिया सेव", categoryKey = "namkeen", price = 55, unit = "200 ग्राम", stock = 30, isFeatured = true),
    )

    @Test
    fun `clicking all five category cards opens corresponding products and adds to cart`() {
        var selectedCategory by mutableStateOf<StoreCategory?>(null)
        var onCategoriesScreen by mutableStateOf(false)
        var lastAddedProductId: Long? = null

        composeTestRule.setContent {
            ChahalKiryanaTheme {
                if (!onCategoriesScreen) {
                    HomeScreen(
                        products = sampleProducts,
                        cartQuantities = emptyMap(),
                        searchQuery = "",
                        onSearchQueryChange = {},
                        onCategoryClick = { cat ->
                            selectedCategory = cat
                            onCategoriesScreen = true
                        },
                        onSeeAllCategories = {
                            selectedCategory = null
                            onCategoriesScreen = true
                        },
                        onAddToCart = { lastAddedProductId = it.id },
                        onIncrementCart = {},
                        onDecrementCart = {},
                        bottomContentPadding = PaddingValues(0.dp),
                    )
                } else {
                    CategoriesProductsScreen(
                        products = sampleProducts,
                        selectedCategory = selectedCategory,
                        cartQuantities = emptyMap(),
                        onSelectCategory = { selectedCategory = it },
                        onBackClick = {
                            selectedCategory = null
                            onCategoriesScreen = false
                        },
                        onAddToCart = { lastAddedProductId = it.id },
                        onIncrementCart = {},
                        onDecrementCart = {},
                        bottomContentPadding = PaddingValues(0.dp),
                    )
                }
            }
        }

        val checks = listOf(
            Triple(StoreCategory.AATA, "आशीर्वाद शुद्ध चक्की आटा", "₹240"),
            Triple(StoreCategory.RICE, "प्रीमियम बासमती चावल", "₹115"),
            Triple(StoreCategory.OIL, "कच्ची घानी सरसों तेल", "₹165"),
            Triple(StoreCategory.BISCUITS, "पार्ले-जी ग्लूकोज़ बिस्किट", "₹10"),
            Triple(StoreCategory.NAMKEEN, "बीकानेरी भुजिया सेव", "₹55"),
        )

        checks.forEach { (category, expectedName, expectedPrice) ->
            // Scroll vertical Home feed to Categories section, then scroll horizontal row to target card
            composeTestRule.onNodeWithTag("home_lazy_column")
                .performScrollToKey("home_categories_section")
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("home_categories_lazy_row")
                .performScrollToKey(category.key)
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("category_tile_${category.key}")
                .performClick()
            composeTestRule.waitForIdle()

            assertTrue("Expected category screen to open for ${category.key}", onCategoriesScreen)
            assertEquals(category, selectedCategory)
            composeTestRule.onNodeWithText(expectedName).assertIsDisplayed()
            composeTestRule.onNodeWithText(expectedPrice).assertIsDisplayed()

            val expectedProduct = sampleProducts.first { it.category == category }
            composeTestRule.onNodeWithTag("add_to_cart_${expectedProduct.id}").performClick()
            composeTestRule.waitForIdle()
            assertEquals(expectedProduct.id, lastAddedProductId)

            composeTestRule.onNodeWithTag("category_back_button").performClick()
            composeTestRule.waitForIdle()
            assertTrue("Expected back button to return to Home", !onCategoriesScreen)
        }
    }
}
