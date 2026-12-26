package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        ProductEntity::class,
        CartItemEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun storeDao(): StoreDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        private val seedMutex = Mutex()

        /**
         * Non-destructive migration adding purchasePrice & imagePath to products,
         * and normalizing legacy order status values.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN purchasePrice INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE products ADD COLUMN imagePath TEXT")
                db.execSQL("UPDATE orders SET statusKey = 'PENDING' WHERE statusKey = 'PLACED'")
                db.execSQL("UPDATE orders SET statusKey = 'ACCEPTED' WHERE statusKey = 'PACKED'")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "chahal_kiryana_store.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            INSTANCE?.let { database ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    seedIfEmpty(database.storeDao())
                                }
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun seedIfEmpty(dao: StoreDao) {
            seedMutex.withLock {
                if (dao.getProductCount() == 0) {
                    dao.insertProducts(defaultCatalog())
                }
            }
        }

        private fun defaultCatalog(): List<ProductEntity> = listOf(
            // आटा (Aata)
            ProductEntity(
                name = "आशीर्वाद शुद्ध चक्की आटा",
                categoryKey = StoreCategory.AATA.key,
                price = 240,
                purchasePrice = 212,
                unit = "5 किग्रा",
                stock = 25,
                isFeatured = true,
                description = "100% शुद्ध गेहूं का मुलायम चक्की आटा।",
            ),
            ProductEntity(
                name = "ताज़ा चक्की गेहूं आटा",
                categoryKey = StoreCategory.AATA.key,
                price = 420,
                purchasePrice = 375,
                unit = "10 किग्रा",
                stock = 18,
                description = "पूरे परिवार के लिए रोज़ाना रोटी का ताज़ा आटा।",
            ),
            ProductEntity(
                name = "फॉर्च्यून चक्की फ्रेश आटा",
                categoryKey = StoreCategory.AATA.key,
                price = 225,
                purchasePrice = 198,
                unit = "5 किग्रा",
                stock = 14,
                description = "नरम और फूली-फूली रोटियों के लिए बढ़िया आटा।",
            ),

            // चावल (Rice)
            ProductEntity(
                name = "प्रीमियम बासमती चावल",
                categoryKey = StoreCategory.RICE.key,
                price = 115,
                purchasePrice = 96,
                unit = "1 किग्रा",
                stock = 30,
                isFeatured = true,
                description = "लंबा दाना और खुशबूदार बासमती चावल।",
            ),
            ProductEntity(
                name = "शाही बासमती चावल पैक",
                categoryKey = StoreCategory.RICE.key,
                price = 560,
                purchasePrice = 490,
                unit = "5 किग्रा",
                stock = 12,
                description = "पुलाव, बिरयानी और खास मौके के लिए।",
            ),
            ProductEntity(
                name = "रोज़ाना सफेद चावल",
                categoryKey = StoreCategory.RICE.key,
                price = 55,
                purchasePrice = 44,
                unit = "1 किग्रा",
                stock = 40,
                description = "दाल-चावल और खिचड़ी के लिए एकदम सही।",
            ),

            // तेल (Oil)
            ProductEntity(
                name = "कच्ची घानी सरसों तेल",
                categoryKey = StoreCategory.OIL.key,
                price = 165,
                purchasePrice = 145,
                unit = "1 लीटर",
                stock = 22,
                isFeatured = true,
                description = "शुद्ध व तेज़ खुशबू वाला सरसों का तेल।",
            ),
            ProductEntity(
                name = "रिफाइंड सोया कुकिंग तेल",
                categoryKey = StoreCategory.OIL.key,
                price = 145,
                purchasePrice = 128,
                unit = "1 लीटर",
                stock = 20,
                description = "हल्का और रोज़ाना खाना बनाने के लिए।",
            ),
            ProductEntity(
                name = "सरसों तेल छोटा पैक",
                categoryKey = StoreCategory.OIL.key,
                price = 85,
                purchasePrice = 73,
                unit = "500 मि.ली.",
                stock = 15,
                description = "छोटे परिवार के लिए सुविधाजनक बोतल।",
            ),

            // बिस्किट (Biscuits)
            ProductEntity(
                name = "पार्ले-जी ग्लूकोज़ बिस्किट",
                categoryKey = StoreCategory.BISCUITS.key,
                price = 10,
                purchasePrice = 8,
                unit = "पैकेट",
                stock = 60,
                isFeatured = true,
                description = "चाय के साथ बच्चों और बड़ों की पहली पसंद।",
            ),
            ProductEntity(
                name = "मैरी गोल्ड बिस्किट",
                categoryKey = StoreCategory.BISCUITS.key,
                price = 30,
                purchasePrice = 24,
                unit = "पैकेट",
                stock = 35,
                description = "हल्के, कुरकुरे और कम मीठे बिस्किट।",
            ),
            ProductEntity(
                name = "गुड डे काजू बिस्किट",
                categoryKey = StoreCategory.BISCUITS.key,
                price = 35,
                purchasePrice = 28,
                unit = "पैकेट",
                stock = 28,
                description = "मक्खन और काजू के स्वाद वाले स्वादिष्ट बिस्किट।",
            ),

            // नमकीन (Namkeen)
            ProductEntity(
                name = "बीकानेरी भुजिया सेव",
                categoryKey = StoreCategory.NAMKEEN.key,
                price = 55,
                purchasePrice = 44,
                unit = "200 ग्राम",
                stock = 30,
                isFeatured = true,
                description = "चटपटा और कुरकुरा असली भुजिया स्वाद।",
            ),
            ProductEntity(
                name = "आलू भुजिया नमकीन",
                categoryKey = StoreCategory.NAMKEEN.key,
                price = 20,
                purchasePrice = 16,
                unit = "पैकेट",
                stock = 45,
                description = "मसालेदार आलू भुजिया, तुरंत स्नैक के लिए।",
            ),
            ProductEntity(
                name = "खट्टा-मीठा मिक्स नमकीन",
                categoryKey = StoreCategory.NAMKEEN.key,
                price = 50,
                purchasePrice = 40,
                unit = "200 ग्राम",
                stock = 24,
                description = "मूंगफली, सेव और किशमिश का स्वादिष्ट मिश्रण।",
            ),

            // चिप्स (Chips)
            ProductEntity(
                name = "क्लासिक सॉल्टेड आलू चिप्स",
                categoryKey = StoreCategory.CHIPS.key,
                price = 20,
                purchasePrice = 16,
                unit = "पैकेट",
                stock = 40,
                isFeatured = true,
                description = "हल्के नमक वाले कुरकुरे ताज़ा आलू चिप्स।",
            ),
            ProductEntity(
                name = "मैजिक मसाला चिप्स",
                categoryKey = StoreCategory.CHIPS.key,
                price = 20,
                purchasePrice = 16,
                unit = "पैकेट",
                stock = 35,
                description = "तीखा और चटपटा देसी मसाला फ्लेवर।",
            ),
            ProductEntity(
                name = "पुदीना फ्लेवर चिप्स",
                categoryKey = StoreCategory.CHIPS.key,
                price = 10,
                purchasePrice = 8,
                unit = "पैकेट",
                stock = 50,
                description = "ताज़गी भरा पुदीना स्वाद, छोटा पैक।",
            ),

            // कुरकुरे (Kurkure)
            ProductEntity(
                name = "मसाला मंच कुरकुरे",
                categoryKey = StoreCategory.KURKURE.key,
                price = 20,
                purchasePrice = 16,
                unit = "पैकेट",
                stock = 45,
                isFeatured = true,
                description = "सबका पसंदीदा टेढ़ा है पर मेरा है स्नैक।",
            ),
            ProductEntity(
                name = "ग्रीन चटनी कुरकुरे",
                categoryKey = StoreCategory.KURKURE.key,
                price = 20,
                purchasePrice = 16,
                unit = "पैकेट",
                stock = 30,
                description = "हरी चटनी जैसा चटपटा और मज़ेदार स्वाद।",
            ),
            ProductEntity(
                name = "चिली चटका कुरकुरे",
                categoryKey = StoreCategory.KURKURE.key,
                price = 10,
                purchasePrice = 8,
                unit = "पैकेट",
                stock = 50,
                description = "तीखे प्रेमियों के लिए छोटा पैकेट।",
            ),

            // साबुन (Soap)
            ProductEntity(
                name = "नीम तुलसी नहाने का साबुन",
                categoryKey = StoreCategory.SOAP.key,
                price = 38,
                purchasePrice = 31,
                unit = "125 ग्राम",
                stock = 32,
                isFeatured = true,
                description = "त्वचा की सफाई और ताज़गी के लिए सुरक्षित।",
            ),
            ProductEntity(
                name = "मिल्क क्रीम ब्यूटी साबुन",
                categoryKey = StoreCategory.SOAP.key,
                price = 42,
                purchasePrice = 34,
                unit = "100 ग्राम",
                stock = 28,
                description = "कोमल और निखरी त्वचा के लिए।",
            ),
            ProductEntity(
                name = "कपड़े धोने का साबुन",
                categoryKey = StoreCategory.SOAP.key,
                price = 25,
                purchasePrice = 20,
                unit = "बार",
                stock = 40,
                description = "ज़िद्दी दाग हटाने वाला असरदार साबुन।",
            ),

            // शैंपू (Shampoo)
            ProductEntity(
                name = "हर्बल सिल्क शैंपू बोतल",
                categoryKey = StoreCategory.SHAMPOO.key,
                price = 145,
                purchasePrice = 122,
                unit = "180 मि.ली.",
                stock = 16,
                isFeatured = true,
                description = "मुलायम और चमकदार बालों के लिए।",
            ),
            ProductEntity(
                name = "शैंपू पाउच स्ट्रिप (10 पैक)",
                categoryKey = StoreCategory.SHAMPOO.key,
                price = 20,
                purchasePrice = 16,
                unit = "10 पाउच",
                stock = 55,
                description = "रोज़ाना उपयोग के लिए किफ़ायती पैक।",
            ),
            ProductEntity(
                name = "एंटी-डैंड्रफ शैंपू",
                categoryKey = StoreCategory.SHAMPOO.key,
                price = 175,
                purchasePrice = 148,
                unit = "180 मि.ली.",
                stock = 4,
                description = "रूसी से राहत और ठंडी ताज़गी।",
            ),

            // टॉफी (Toffee)
            ProductEntity(
                name = "कच्चा आम खट्टी-मीठी टॉफी",
                categoryKey = StoreCategory.TOFFEE.key,
                price = 25,
                purchasePrice = 19,
                unit = "पैकेट",
                stock = 40,
                isFeatured = true,
                description = "बचपन की याद दिलाने वाला कच्चा आम स्वाद।",
            ),
            ProductEntity(
                name = "चॉकलेट एक्लेयर्स टॉफी",
                categoryKey = StoreCategory.TOFFEE.key,
                price = 50,
                purchasePrice = 40,
                unit = "पैकेट",
                stock = 25,
                description = "बाहर से कारमेल और अंदर मीठी चॉकलेट।",
            ),
            ProductEntity(
                name = "मिक्स फ्रूट कैंडी जार",
                categoryKey = StoreCategory.TOFFEE.key,
                price = 100,
                purchasePrice = 80,
                unit = "जार",
                stock = 10,
                description = "संतरा, आम और स्ट्रॉबेरी स्वाद का बड़ा जार।",
            ),
        )
    }
}
