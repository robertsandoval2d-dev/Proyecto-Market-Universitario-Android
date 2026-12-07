package com.market.univpe.core.util

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.market.univpe.feature.business.data.models.BusinessEntity
import com.market.univpe.feature.business.data.models.ProductEntity
import com.market.univpe.feature.business.domain.models.BusinessCategory
import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductCategory
import com.market.univpe.feature.user.data.models.UserEntity
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.tasks.await
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class TestDataSeeder @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val auth = FirebaseAuth.getInstance()
    private val hasRunInSession = AtomicBoolean(false)

    /** Plantilla de producto con soporte opcional de URL de imagen en Storage. */
    private data class SeedItem(
        val name: String,
        val description: String,
        val price: Double,
        val category: ProductCategory,
        val tags: List<String>,
        val imageUrl: String? = null,
        val type: ItemType = ItemType.PRODUCT,
        val stock: Int? = null
    ) {
        init {
            require(category.tags.containsAll(tags)) {
                "Tags inválidos para '$name' en ${category.name}: ${tags - category.tags.toSet()}"
            }
        }
    }

    /** Catálogo para el usuario 1 (15 productos). */
    private val catalogUser1: List<SeedItem> by lazy {
        listOf(
            SeedItem(
                "Menú Universitario del Día", "Almuerzo completo con entrada, segundo y refresco.", 12.0,
                ProductCategory.FOOD_BEVERAGES, listOf("Menú", "Bebidas"), stock = 50
            ),
            SeedItem(
                "Brownies Caseros (pack x4)", "Brownies de chocolate recién horneados, ideales para el break.", 8.0,
                ProductCategory.FOOD_BEVERAGES, listOf("Postres", "Dulces", "Snacks"),
                imageUrl = "https://firebasestorage.googleapis.com/v0/b/univpe-80b0f.firebasestorage.app/o/seed%2Fproduct_images%2Fbrownies.jpg?alt=media&token=105e79cd-a1a1-49fa-811a-309dee9a5577",
                stock = 30
            ),
            SeedItem(
                "Bowl Vegano de Quinua", "Bowl de quinua con verduras salteadas y palta.", 14.0,
                ProductCategory.FOOD_BEVERAGES, listOf("Comida Saludable/Vegana", "Menú"),
                imageUrl = "https://firebasestorage.googleapis.com/v0/b/univpe-80b0f.firebasestorage.app/o/seed%2Fproduct_images%2Fbowl%20vegano.jpg?alt=media&token=420a0549-f775-4ee6-a6f7-580eea4e8809",
                stock = 20
            ),
            SeedItem(
                "Módulo ESP32 DevKit", "Microcontrolador con WiFi y Bluetooth para proyectos de IoT.", 40.0,
                ProductCategory.TECH_ELECTRONICS, listOf("Componentes (Arduino/ESP32)"), stock = 15
            ),
            SeedItem(
                "Audífonos Bluetooth con Micrófono", "Inalámbricos, 20 horas de batería, ideales para clases virtuales.", 65.0,
                ProductCategory.TECH_ELECTRONICS, listOf("Audífonos", "Cargadores"), stock = 12
            ),
            SeedItem(
                "Separata de Cálculo II", "Separata completa con teoría y problemas resueltos del ciclo.", 15.0,
                ProductCategory.ACADEMIC_MATERIAL, listOf("Copias y Separatas", "Resúmenes"), stock = 40
            ),
            SeedItem(
                "Banco de Exámenes Pasados - Física I", "Parciales y finales de los últimos 4 ciclos.", 10.0,
                ProductCategory.ACADEMIC_MATERIAL, listOf("Exámenes Pasados"),
                imageUrl = "https://firebasestorage.googleapis.com/v0/b/univpe-80b0f.firebasestorage.app/o/seed%2Fproduct_images%2Fbanco%20examenes%20pasados.jpg?alt=media&token=2362e4c0-6218-46d8-aef9-eea21c712c1d",
                stock = 25
            ),
            SeedItem(
                "Polo Oficial de Facultad", "Polo de algodón con el escudo de la facultad. Tallas S a XL.", 35.0,
                ProductCategory.CLOTHING_MERCH, listOf("Polos", "Merch Universitario (Pines/Tazas)"), stock = 60
            ),
            SeedItem(
                "Mochila Impermeable para Laptop", "Resistente al agua, con compartimiento acolchado para laptop de 15\".", 90.0,
                ProductCategory.CLOTHING_MERCH, listOf("Mochilas"), stock = 18
            ),
            SeedItem(
                "Asesoría de Programación (1 hora)", "Tutoría personalizada en Python, Java o Kotlin.", 30.0,
                ProductCategory.SERVICES_TUTORING, listOf("Asesorías Académicas", "Clases Particulares"),
                imageUrl = "https://firebasestorage.googleapis.com/v0/b/univpe-80b0f.firebasestorage.app/o/seed%2Fproduct_images%2Fasesoria%20programacion.jpg?alt=media&token=b41ab1e2-bf60-41e0-be26-4dab9ba0dbf7",
                type = ItemType.SERVICE
            ),
            SeedItem(
                "Reparación y Formateo de Laptops", "Diagnóstico, formateo e instalación de programas. Entrega en 24 horas.", 50.0,
                ProductCategory.SERVICES_TUTORING, listOf("Reparación de PC/Laptops", "Formateo"), type = ItemType.SERVICE
            ),
            SeedItem(
                "Tablero de Dibujo A3 con Escuadras", "Tablero con juego de escuadras y reglas para arquitectura.", 55.0,
                ProductCategory.STATIONERY_SUPPLIES, listOf("Tableros de Dibujo", "Reglas"), stock = 10
            ),
            SeedItem(
                "Hervidor Eléctrico 1.7L", "Acero inoxidable, casi nuevo. Ideal para cuarto de estudiante.", 45.0,
                ProductCategory.HOUSING_LIVING, listOf("Hervidores"), stock = 5
            ),
            SeedItem(
                "Entrada Fiesta de Facultad", "Entrada general para la fiesta de integración.", 20.0,
                ProductCategory.TICKETS_EVENTS, listOf("Fiestas de Facultad"), stock = 100
            ),
            SeedItem(
                "Pelota de Vóley Oficial", "Tamaño oficial, usada solo una temporada.", 38.0,
                ProductCategory.SPORTS_FITNESS, listOf("Pelotas"), stock = 8
            )
        )
    }

    /** Catálogo para el usuario 2 (15 productos). */
    private val catalogUser2: List<SeedItem> by lazy {
        listOf(
            SeedItem(
                "Desayuno Energético", "Sándwich de pollo, jugo de naranja y fruta picada.", 9.0,
                ProductCategory.FOOD_BEVERAGES, listOf("Desayunos", "Bebidas"),
                imageUrl = "https://firebasestorage.googleapis.com/v0/b/univpe-80b0f.firebasestorage.app/o/seed%2Fproduct_images%2FDesayuno%20Energetico.jpg?alt=media&token=d157ba52-db1e-49d1-abef-990b1b4a5c98",
                stock = 35
            ),
            SeedItem(
                "Pack de Snacks Saludables", "Mix de frutos secos, barras de cereal y chips de plátano.", 11.0,
                ProductCategory.FOOD_BEVERAGES, listOf("Snacks", "Comida Saludable/Vegana"), stock = 45
            ),
            SeedItem(
                "Calculadora Científica Casio fx-991", "Calculadora con más de 500 funciones, ideal para ingeniería.", 85.0,
                ProductCategory.TECH_ELECTRONICS, listOf("Calculadoras Científicas"),
                imageUrl = "https://firebasestorage.googleapis.com/v0/b/univpe-80b0f.firebasestorage.app/o/seed%2Fproduct_images%2FCalculador%20cientifica%20casio.webp?alt=media&token=cb9694e9-e3c5-42df-94c3-8c84212dc30e",
                stock = 14
            ),
            SeedItem(
                "Laptop Core i5 Reacondicionada", "8 GB de RAM, SSD de 256 GB, batería en buen estado.", 1200.0,
                ProductCategory.TECH_ELECTRONICS, listOf("Laptops", "Accesorios PC"),
                imageUrl = "https://firebasestorage.googleapis.com/v0/b/univpe-80b0f.firebasestorage.app/o/seed%2Fproduct_images%2Flaptop.jpg?alt=media&token=be80468c-d9b2-420b-a1fa-3a8369d93fef",
                stock = 2
            ),
            SeedItem(
                "Cargador Rápido USB-C 30W", "Cargador de pared compatible con celulares y tablets.", 35.0,
                ProductCategory.TECH_ELECTRONICS, listOf("Cargadores", "Celulares"), stock = 25
            ),
            SeedItem(
                "Diccionario Inglés-Español Oxford", "Edición actualizada, tapa dura, casi sin uso.", 40.0,
                ProductCategory.ACADEMIC_MATERIAL, listOf("Diccionarios", "Libros"), stock = 6
            ),
            SeedItem(
                "Guía de Laboratorio de Química General", "Guía impresa con prácticas y formatos de informe.", 12.0,
                ProductCategory.ACADEMIC_MATERIAL, listOf("Guías de Laboratorio", "Copias y Separatas"), stock = 30
            ),
            SeedItem(
                "Casaca Universitaria Bordada", "Casaca con cierre y logo bordado de la universidad.", 75.0,
                ProductCategory.CLOTHING_MERCH, listOf("Casacas", "Merch Universitario (Pines/Tazas)"), stock = 22
            ),
            SeedItem(
                "Zapatillas Urbanas Blancas", "Zapatillas cómodas para el día a día, tallas 38 a 43.", 120.0,
                ProductCategory.CLOTHING_MERCH, listOf("Zapatillas"), stock = 16
            ),
            SeedItem(
                "Impresiones y Anillados", "Impresión a color o blanco y negro, anillado en el día.", 5.0,
                ProductCategory.SERVICES_TUTORING, listOf("Impresiones y Anillados"), type = ItemType.SERVICE
            ),
            SeedItem(
                "Diseño de Presentaciones y Posters", "Diseño gráfico profesional para exposiciones y congresos.", 45.0,
                ProductCategory.SERVICES_TUTORING, listOf("Diseño Gráfico"), type = ItemType.SERVICE
            ),
            SeedItem(
                "Pack de Cuadernos y Lapiceros", "5 cuadernos cuadriculados y 10 lapiceros de colores.", 28.0,
                ProductCategory.STATIONERY_SUPPLIES, listOf("Cuadernos", "Lapiceros"),
                imageUrl = "https://firebasestorage.googleapis.com/v0/b/univpe-80b0f.firebasestorage.app/o/seed%2Fproduct_images%2Fcuadernos%20y%20lapiceros.jpg?alt=media&token=1410784b-bd6c-45c8-8512-1d8c73aac38c",
                stock = 40
            ),
            SeedItem(
                "Microondas Compacto 20L", "Funciona perfecto, ideal para departamento de estudiantes.", 150.0,
                ProductCategory.HOUSING_LIVING, listOf("Microondas"), stock = 1
            ),
            SeedItem(
                "Entrada Seminario de Ingeniería", "Acceso al seminario anual con certificado de asistencia.", 25.0,
                ProductCategory.TICKETS_EVENTS, listOf("Seminarios", "Conferencias"), stock = 80
            ),
            SeedItem(
                "Bicicleta de Montaña Aro 26", "Bicicleta con 21 velocidades, revisada y lista para usar.", 380.0,
                ProductCategory.SPORTS_FITNESS, listOf("Bicicletas"), stock = 1
            )
        )
    }

    /** Asocia cada cuenta de prueba con su banner en Storage y su catálogo. */
    private val catalogsByUid: Map<String, Pair<String, List<SeedItem>>> by lazy {
        mapOf(
            SEED_UID_1 to (BANNER_NEGOCIO_1 to catalogUser1),
            SEED_UID_2 to (BANNER_NEGOCIO_2 to catalogUser2)
        )
    }

    private fun seedProductId(userId: String, index: Int) =
        "seed_${userId}_${(index + 1).toString().padStart(2, '0')}"

    private fun authUidFlow(): Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    /**
     * Se dispara automáticamente en MainActivity apenas cualquier usuario inicia sesión.
     */
    suspend fun seedOnLogin(force: Boolean = false) {
        authUidFlow().filterNotNull().collect {
            if (!force && !hasRunInSession.compareAndSet(false, true)) return@collect
            seedAllNow(force).onFailure {
                hasRunInSession.set(false)
                Log.e(TAG, "Error ejecutando data semilla", it)
            }
        }
    }

    /** Método directo reutilizable (desde MainActivity o desde un botón en Admin). */
    suspend fun seedAllNow(force: Boolean = false): Result<Unit> = runCatching {
        catalogsByUid.forEach { (targetUserId, bannerAndCatalog) ->
            val (bannerUrl, catalog) = bannerAndCatalog
            injectTestProductsForUser(targetUserId, bannerUrl, catalog, force).getOrThrow()
        }
    }

    private suspend fun injectTestProductsForUser(
        userId: String,
        bannerUrl: String,
        catalog: List<SeedItem>,
        force: Boolean
    ): Result<Unit> = runCatching {
        if (!force) {
            val alreadySeeded = firestore.collection("products")
                .document(seedProductId(userId, 0))
                .get().await().exists()
            if (alreadySeeded) {
                Log.d(TAG, "Data semilla ya existe para $userId. Omitiendo.")
                return@runCatching
            }
        }

        val userRef = firestore.collection("users").document(userId)
        val userSnap = userRef.get().await()

        val userName = if (userSnap.exists()) {
            userSnap.toObject(UserEntity::class.java)?.name ?: "Emprendedor UNMSM"
        } else {
            val defaultName = if (userId == SEED_UID_1) "Emprendedor FISI" else "Emprendedor San Marcos"
            userRef.set(
                UserEntity(
                    id = userId,
                    email = if (userId == SEED_UID_1) "emprendedor1@unmsm.edu.pe" else "emprendedor2@unmsm.edu.pe",
                    name = defaultName,
                    isProfileComplete = true
                )
            ).await()
            defaultName
        }

        val existingBusinessId = userSnap.getString("businessId")
        val hasBusiness = userSnap.getBoolean("hasBusiness") == true

        val (currentBusinessId, businessName) =
            if (hasBusiness && !existingBusinessId.isNullOrEmpty()) {
                val bizRef = firestore.collection("businesses").document(existingBusinessId)
                val name = bizRef.get().await().getString("name") ?: "Negocio de $userName"
                bizRef.update("bannerUrl", bannerUrl).await()
                existingBusinessId to name
            } else {
                val newBusinessId = "biz_seed_$userId"
                val newBusinessRef = firestore.collection("businesses").document(newBusinessId)
                val name = "Negocio de $userName"
                newBusinessRef.set(
                    BusinessEntity(
                        id = newBusinessId,
                        ownerId = userId,
                        name = name,
                        description = "Emprendimiento universitario verificado en Ciudad Universitaria UNMSM",
                        bannerUrl = bannerUrl,
                        categories = BusinessCategory.entries.map { it.id }
                    )
                ).await()
                userRef.update("hasBusiness", true, "businessId", newBusinessId).await()
                newBusinessId to name
            }

        val products = catalog.mapIndexed { index, item ->
            val random = Random(seed = "$userId-$index".hashCode())
            ProductEntity(
                id = seedProductId(userId, index),
                businessId = currentBusinessId,
                businessName = businessName,
                name = item.name,
                description = item.description,
                price = item.price,
                type = item.type.name,
                category = item.category.id,
                tags = item.tags,
                images = listOfNotNull(item.imageUrl),
                stock = item.stock,
                isAvailable = true,
                views = random.nextInt(10, 500),
                salesCount = random.nextInt(0, 60)
            )
        }

        val batch = firestore.batch()
        products.forEach { batch.set(firestore.collection("products").document(it.id), it) }
        batch.commit().await()
        Log.d(TAG, "Inyectados ${products.size} productos semilla para $userId")
    }

    companion object {
        private const val TAG = "TestDataSeeder"
        const val SEED_UID_1 = "zVWZ5ADAXhgyzx3oBB73wy6zIk32"
        const val SEED_UID_2 = "KIF9PyTx5XYokhfGTFZf0IH0A5f1"

        private const val BANNER_NEGOCIO_1 =
            "https://firebasestorage.googleapis.com/v0/b/univpe-80b0f.firebasestorage.app/o/seed%2Fbusiness_banners%2Fbanner_negocio1.jpg?alt=media&token=646ee9a4-a730-41f0-87ff-4454d8a80f36"
        private const val BANNER_NEGOCIO_2 =
            "https://firebasestorage.googleapis.com/v0/b/univpe-80b0f.firebasestorage.app/o/seed%2Fbusiness_banners%2Fbanner_negocio2.jpg?alt=media&token=af3349b3-dad1-4291-bf2c-21d73928d0ea"
    }
}