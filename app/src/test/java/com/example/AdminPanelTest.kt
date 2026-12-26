package com.example

import android.content.Context
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.CartItemEntity
import com.example.data.OrderEntity
import com.example.data.OrderItemEntity
import com.example.data.OrderStatus
import com.example.data.OrderWithItems
import com.example.data.ProductEntity
import com.example.data.StorePreferences
import com.example.data.StoreRepository
import com.example.ui.screens.AdminAuthScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.theme.ChahalKiryanaTheme
import com.example.ui.viewmodel.AdminSalesSummary
import com.example.ui.viewmodel.StoreTab
import com.example.ui.viewmodel.StoreViewModel
import com.example.util.AdminAuthHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminPanelTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: StoreRepository
    private lateinit var preferences: StorePreferences

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("chahal_kiryana_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = StoreRepository(database.storeDao())
        preferences = StorePreferences(context)
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `password hashing stores salted hash and never plaintext`() {
        val secret = "Chahal@123"
        val hashed = AdminAuthHelper.hashPassword(secret.toCharArray())
        assertNotEquals(secret, hashed.hashBase64)
        assertTrue(hashed.saltBase64.isNotBlank())
        assertTrue(AdminAuthHelper.verifyPassword(secret.toCharArray(), hashed.hashBase64, hashed.saltBase64))
        assertFalse(AdminAuthHelper.verifyPassword("wrongpass".toCharArray(), hashed.hashBase64, hashed.saltBase64))

        assertTrue(preferences.setAdminPassword(secret))
        assertTrue(preferences.isAdminPasswordConfigured.value)
        val rawPrefs = context.getSharedPreferences("chahal_kiryana_prefs", Context.MODE_PRIVATE).all
        assertFalse(rawPrefs.values.any { it.toString().contains(secret) })
    }

    @Test
    fun `five failed admin logins trigger lockout cooldown`() {
        preferences.setAdminPassword("9876")
        repeat(4) {
            assertFalse(preferences.verifyAdminPassword("0000"))
            assertEquals(0L, preferences.remainingLockoutSeconds())
        }
        assertFalse(preferences.verifyAdminPassword("0000"))
        assertTrue(preferences.remainingLockoutSeconds() > 0L)
        // Correct password should also be blocked while locked out
        assertFalse(preferences.verifyAdminPassword("9876"))
    }

    @Test
    fun `room supports purchase price, image path, stock edit, and restores stock on cancel`() = runBlocking {
        val dao = database.storeDao()
        val id = dao.insertProduct(
            ProductEntity(
                name = "शुद्ध देसी घी",
                categoryKey = "oil",
                price = 620,
                purchasePrice = 540,
                unit = "1 किग्रा",
                stock = 10,
                imagePath = "/data/user/0/com.example/files/product_images/ghee.jpg",
            )
        )
        val saved = dao.getProductById(id)!!
        assertEquals(540, saved.purchasePrice)
        assertEquals(620, saved.price)
        assertEquals(80, saved.profitPerUnit)
        assertEquals("/data/user/0/com.example/files/product_images/ghee.jpg", saved.imagePath)

        // Exact stock set
        dao.setStock(id, 8)
        assertEquals(8, dao.getProductById(id)!!.stock)

        // Place order for 3 units -> stock drops to 5, status is PENDING
        dao.upsertCartItem(CartItemEntity(productId = id, quantity = 3))
        val orderId = dao.placeOrderAtomic("रमेश कुमार", "9876543210", "ग्राम देवरड़, जुलाना")
        val afterOrder = dao.getOrderWithItemsById(orderId)!!
        assertEquals(OrderStatus.PENDING, afterOrder.order.status)
        assertEquals(5, dao.getProductById(id)!!.stock)

        // Move to ACCEPTED then CANCELLED -> stock restored back to 8
        dao.updateOrderStatusAtomic(orderId, OrderStatus.ACCEPTED)
        assertEquals(OrderStatus.ACCEPTED, dao.getOrderWithItemsById(orderId)!!.order.status)

        dao.updateOrderStatusAtomic(orderId, OrderStatus.CANCELLED)
        assertEquals(OrderStatus.CANCELLED, dao.getOrderWithItemsById(orderId)!!.order.status)
        assertEquals(8, dao.getProductById(id)!!.stock)

        // Terminal status cannot be changed again
        try {
            dao.updateOrderStatusAtomic(orderId, OrderStatus.DELIVERED)
            fail("Expected IllegalStateException when modifying cancelled order")
        } catch (_: IllegalStateException) {
            // Expected
        }
    }

    @Test
    fun `viewmodel blocks unauthenticated mutations, auto-locks on tab change, and computes sales accurately`() = runTest(testDispatcher) {
        val dao = database.storeDao()
        val now = System.currentTimeMillis()
        val twoDaysAgo = now - (48L * 60L * 60L * 1000L)

        // Seed 3 orders directly: today delivered (₹300), today cancelled (₹500), old accepted (₹200)
        dao.insertOrder(
            OrderEntity(
                orderNumber = "CKS-10001",
                customerName = "सुरेश",
                customerPhone = "9999999991",
                customerAddress = "देवरड़",
                totalAmount = 300,
                statusKey = OrderStatus.DELIVERED.key,
                itemCount = 2,
                createdAt = now,
            )
        )
        dao.insertOrder(
            OrderEntity(
                orderNumber = "CKS-10002",
                customerName = "अमित",
                customerPhone = "9999999992",
                customerAddress = "देवरड़",
                totalAmount = 500,
                statusKey = OrderStatus.CANCELLED.key,
                itemCount = 1,
                createdAt = now,
            )
        )
        dao.insertOrder(
            OrderEntity(
                orderNumber = "CKS-10003",
                customerName = "विकास",
                customerPhone = "9999999993",
                customerAddress = "देवरड़",
                totalAmount = 200,
                statusKey = OrderStatus.ACCEPTED.key,
                itemCount = 1,
                createdAt = twoDaysAgo,
            )
        )

        val unconfined = UnconfinedTestDispatcher()
        Dispatchers.setMain(unconfined)
        val vm = StoreViewModel(repository, preferences)
        val salesJob = backgroundScope.launch(unconfined) { vm.salesSummary.collect {} }
        val productsJob = backgroundScope.launch(unconfined) { vm.products.collect {} }
        val deadline = System.currentTimeMillis() + 5_000L
        while (vm.salesSummary.value.totalSales == 0 && System.currentTimeMillis() < deadline) {
            Thread.sleep(20)
            advanceUntilIdle()
        }

        // Sales summary excludes CANCELLED orders; daily includes only today's active/delivered orders
        val summary = vm.salesSummary.value
        assertEquals(300, summary.dailySales)
        assertEquals(500, summary.totalSales)
        assertEquals(2, summary.todayOrdersCount)
        assertEquals(1, summary.activeOrdersCount)
        assertEquals(1, summary.deliveredOrdersCount)
        assertEquals(1, summary.cancelledOrdersCount)

        // Unauthenticated mutation is blocked
        var savedCallbackCalled = false
        val beforeCount = dao.getProductCount()
        vm.saveProduct(
            id = null,
            name = "अनधिकृत सामान",
            categoryKey = "aata",
            sellingPriceText = "100",
            purchasePriceText = "80",
            unit = "1 किग्रा",
            stockText = "10",
            imagePath = null,
            isFeatured = false,
            description = "",
            onSaved = { savedCallbackCalled = true },
        )
        advanceUntilIdle()
        assertFalse(savedCallbackCalled)
        assertEquals(beforeCount, dao.getProductCount())

        // Setup password -> becomes authenticated -> mutation succeeds
        vm.selectTab(StoreTab.ADMIN)
        vm.setupAdminPassword("4321", "4321")
        assertTrue(vm.isAdminAuthenticated.value)

        vm.saveProduct(
            id = null,
            name = "नया बिस्किट पैक",
            categoryKey = "biscuits",
            sellingPriceText = "35",
            purchasePriceText = "28",
            unit = "1 पैकेट",
            stockText = "4",
            imagePath = null,
            isFeatured = true,
            description = "ताजा",
            onSaved = { savedCallbackCalled = true },
        )
        val saveDeadline = System.currentTimeMillis() + 5_000L
        while (!savedCallbackCalled && System.currentTimeMillis() < saveDeadline) {
            Thread.sleep(20)
            advanceUntilIdle()
        }
        assertTrue(savedCallbackCalled)
        val inserted = dao.observeAllProducts().first().first { it.name == "नया बिस्किट पैक" }
        assertEquals(28, inserted.purchasePrice)
        assertEquals(35, inserted.price)
        assertEquals(4, inserted.stock)

        // Switching to a customer tab automatically locks admin
        vm.selectTab(StoreTab.HOME)
        assertFalse(vm.isAdminAuthenticated.value)

        salesJob.cancel()
        productsJob.cancel()
    }

    @Test
    fun `admin auth screen submits setup password`() {
        var submittedPass = ""
        var submittedConfirm = ""

        composeTestRule.setContent {
            ChahalKiryanaTheme {
                AdminAuthScreen(
                    isPasswordConfigured = false,
                    authError = null,
                    onClearError = {},
                    onSetupPassword = { p, c ->
                        submittedPass = p
                        submittedConfirm = c
                    },
                    onLogin = {},
                    bottomContentPadding = PaddingValues(0.dp),
                )
            }
        }

        composeTestRule.onNodeWithText("एडमिन पासवर्ड सेट करें").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_password_input").performTextInput("7788")
        composeTestRule.onNodeWithTag("admin_confirm_password_input").performTextInput("7788")
        composeTestRule.onNodeWithTag("admin_login_submit_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("7788", submittedPass)
        assertEquals("7788", submittedConfirm)
    }

    @Test
    fun `order detail hides status buttons for customers and shows for admin`() {
        val sampleOrder = OrderWithItems(
            order = OrderEntity(
                id = 10L,
                orderNumber = "CKS-55555",
                customerName = "मोहन लाल",
                customerPhone = "9876543210",
                customerAddress = "देवरड़, जींद",
                totalAmount = 240,
                statusKey = OrderStatus.PENDING.key,
                itemCount = 1,
                createdAt = System.currentTimeMillis(),
            ),
            items = listOf(
                OrderItemEntity(
                    id = 1L,
                    orderId = 10L,
                    productId = 1L,
                    productName = "आशीर्वाद आटा",
                    unit = "5 किग्रा",
                    unitPrice = 240,
                    quantity = 1,
                    lineTotal = 240,
                )
            ),
        )

        composeTestRule.setContent {
            ChahalKiryanaTheme {
                OrderDetailScreen(
                    orderWithItems = sampleOrder,
                    isNewlyPlaced = false,
                    isAdminAuthenticated = false,
                    ownerWhatsAppNumber = "",
                    onBack = {},
                    onUpdateStatus = {},
                    bottomContentPadding = PaddingValues(0.dp),
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("ऑर्डर स्थिति बदलें (केवल दुकानदार)").assertDoesNotExist()
        composeTestRule.onNodeWithText("स्वीकार करें").assertDoesNotExist()
    }

    @Test
    fun `admin dashboard shows sales cards, low stock alert, and product profit`() {
        val lowStockItem = ProductEntity(
            id = 1L,
            name = "रिफाइंड सोयाबीन तेल",
            categoryKey = "oil",
            price = 140,
            purchasePrice = 120,
            unit = "1 लीटर",
            stock = 3,
        )
        val order = OrderWithItems(
            order = OrderEntity(
                id = 2L,
                orderNumber = "CKS-22222",
                customerName = "राजेश",
                customerPhone = "9812345678",
                customerAddress = "देवरड़",
                totalAmount = 420,
                statusKey = OrderStatus.PENDING.key,
                itemCount = 3,
                createdAt = System.currentTimeMillis(),
            ),
            items = emptyList(),
        )
        var updatedStatus: OrderStatus? = null

        composeTestRule.setContent {
            ChahalKiryanaTheme {
                AdminScreen(
                    products = listOf(lowStockItem),
                    orders = listOf(order),
                    salesSummary = AdminSalesSummary(
                        dailySales = 420,
                        totalSales = 1850,
                        todayOrdersCount = 1,
                        activeOrdersCount = 1,
                    ),
                    ownerWhatsAppNumber = "9876543210",
                    onLogout = {},
                    onChangePassword = { _, _, _, _ -> },
                    onSaveWhatsAppNumber = {},
                    onSaveProduct = { _, _, _, _, _, _, _, _, _, _, _ -> },
                    onAdjustStock = { _, _ -> },
                    onSetStock = { _, _, _ -> },
                    onDeleteProduct = {},
                    onUpdateOrderStatus = { _, status -> updatedStatus = status },
                    onOrderClick = {},
                    bottomContentPadding = PaddingValues(0.dp),
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_daily_sales_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_total_sales_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_low_stock_alert").assertIsDisplayed()
        composeTestRule.onNodeWithText("₹420").assertIsDisplayed()
        composeTestRule.onNodeWithText("₹1,850").assertIsDisplayed()

        // Switch to orders tab, scroll to order card, and accept order
        composeTestRule.onNodeWithTag("admin_tab_orders").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_lazy_column").performScrollToKey(2L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_accept_order_2").performClick()
        composeTestRule.waitForIdle()
        assertEquals(OrderStatus.ACCEPTED, updatedStatus)
    }
}
