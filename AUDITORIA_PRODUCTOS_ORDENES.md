# Auditoría Técnica Profunda: Ciclo de Vida de Productos, Inventario y Órdenes

Este documento presenta una auditoría técnica exhaustiva del ciclo de vida de los **Productos**, el **Inventario** (`stock`, `reservedStock`, `isAvailable`), las **Ventas** (`salesCount`) y su interacción con las **Órdenes**, **Edición de Productos**, **Workers de Sincronización**, **Reseñas** y **Administración** en el proyecto **Market Universitario**.

---

## 1. Mapa Completo de Campos de Producto (`feature/business/`)

A continuación se detalla la estructura de datos del producto a lo largo de sus capas (`Product` en dominio, `ProductEntity` en Firestore y `ProductRoomEntity` en Room):

| Campo | Tipo | Valor por Defecto | Dónde Vive | Flujo / Módulo que lo Modifica |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `String` | `""` | Dominio / Firestore / Room | Generado por Firestore (`DocumentId`) o UUID en Room (creación offline). |
| `businessId` | `String` | `""` | Dominio / Firestore / Room | Asignado automáticamente por `CreateProductUseCase` / `UpdateProductUseCase`. |
| `businessName` | `String` | `""` | Dominio / Firestore / Room | Asignado por `CreateProductUseCase` / `UpdateProductUseCase` y actualizado en cascada por `UpdateBusinessNameInProducts`. |
| `name` | `String` | `""` | Dominio / Firestore / Room | Creado y editado por el emprendedor en [`EditItemViewModel.kt`](file:///app/src/main/java/com/market/univpe/feature/business/ui/edit_item/EditItemViewModel.kt). |
| `description` | `String` | `""` | Dominio / Firestore / Room | Creado y editado en [`EditItemViewModel.kt`](file:///app/src/main/java/com/market/univpe/feature/business/ui/edit_item/EditItemViewModel.kt). |
| `price` | `Double` | `0.0` | Dominio / Firestore / Room | Creado y editado en [`EditItemViewModel.kt`](file:///app/src/main/java/com/market/univpe/feature/business/ui/edit_item/EditItemViewModel.kt). Validado (S/ 0.01 a S/ 5,000). |
| `type` | `String` | `ItemType.PRODUCT.name` | Dominio / Firestore / Room | `PRODUCT` o `SERVICE`. |
| `category` | `String` | `""` | Dominio / Firestore / Room | Seleccionado desde [`ProductCategory`](file:///app/src/main/java/com/market/univpe/feature/business/domain/models/ProductCategory.kt). |
| `images` | `List<String>` / `String` | `emptyList()` / `""` | Dominio / Firestore / Room | URLs de imágenes. Las imágenes locales se suben a Firebase Storage mediante [`SyncProductWorker.kt`](file:///app/src/main/java/com/market/univpe/feature/business/data/workers/SyncProductWorker.kt). |
| `stock` | `Int?` | `null` | Dominio / Firestore / Room | Cantidad disponible. `null` para servicios (stock ilimitado). Decrementado en órdenes y restaurado en cancelaciones. |
| `reservedStock` | `Int?` | `0` | Dominio / Firestore / Room | Unidades retenidas por pedidos activos (`PENDING`, `PREPARING`, `READY_FOR_PICKUP`). |
| `isAvailable` | `Boolean` | `true` | Dominio / Firestore / Room | Calculado automáticamente: `stock > 0` para productos, `true` para servicios. |
| `tags` | `List<String>` / `String` | `emptyList()` / `""` | Dominio / Firestore / Room | Etiquetas de filtrado para búsqueda y recomendación IA. |
| `views` | `Int` | `0` | Dominio / Firestore / Room | Incrementado remotamente mediante [`IncrementProductViewUseCase`](file:///app/src/main/java/com/market/univpe/feature/business/domain/usecases/IncrementProductViewUseCase.kt) al visualizar detalles. |
| `salesCount` | `Int` | `0` | Dominio / Firestore / Room | Conteo de ventas exitosas. Incrementado al completar pedidos. |
| `createdAt` | `Long` | `System.currentTimeMillis()` | Dominio / Firestore / Room | Timestamp de creación inicial. |
| `isSynced` | `Boolean` | `false` (en Room) | Solo en Room (`ProductRoomEntity`) | Control de sincronización offline con WorkManager. |
| `isNew` | `Boolean` | `false` (en Room) | Solo en Room (`ProductRoomEntity`) | Distingue creación nueva offline vs. edición de producto existente. |

> [!NOTE]
> **Sobre Reseñas y Calificaciones:** Las reseñas de los usuarios se almacenan en una subcolección de Firestore (`products/{productId}/reviews`), y las calificaciones promedio (`rating`) y conteo total de reseñas (`totalReviews`) se almacenan a nivel de **Negocio** (`businesses/{businessId}`), no directamente como campos en el documento del producto.

---

## 2. Flujo de Creación y Edición de Productos (`feature/business/`)

### 2.1 Análisis del ViewModel y Casos de Uso
Cuando un emprendedor edita un producto existente en [`EditItemViewModel.kt`](file:///app/src/main/java/com/market/univpe/feature/business/ui/edit_item/EditItemViewModel.kt), los datos se cargan desde la base de datos local y se muestran en los campos del formulario. Al pulsar en guardar, se invoca [`UpdateProductUseCase.kt`](file:///app/src/main/java/com/market/univpe/feature/business/domain/usecases/UpdateProductUseCase.kt):

```kotlin
// Extracto de UpdateProductUseCase.kt
val isAvailable = if (product.type == ItemType.PRODUCT.name) ((product.stock ?: 0) > 0) else true
val reservedStockToKeep = product.reservedStock ?: existingProduct.reservedStock ?: 0

val productToUpdate = product.copy(
    businessId = business.id,
    businessName = business.name,
    reservedStock = reservedStockToKeep,
    isAvailable = isAvailable
)

return productRepository.updateProduct(productToUpdate)
```

### 2.2 Bugs y Riesgos Detectados en la Edición
1. **Pérdida de `salesCount`, `views` y `createdAt` al editar**:
   En [`EditItemViewModel.kt`](file:///app/src/main/java/com/market/univpe/feature/business/ui/edit_item/EditItemViewModel.kt), al construir el objeto `Product` para enviarlo a `updateProductUseCase(product)`, **no se recuperan** los valores originales de `salesCount`, `views` ni `createdAt`. Dado que el constructor data class define valores por defecto:
   - `salesCount` se reinicia a `0`.
   - `views` se reinicia a `0`.
   - `createdAt` se sobrescribe con `System.currentTimeMillis()`.
   Esto corrompe severamente las métricas analíticas e históricas del producto cada vez que el emprendedor edita un campo (ej. cambiar el precio o la descripción).

2. **Edición de Stock con Órdenes Activas**:
   Aunque `UpdateProductUseCase` preserva `reservedStock` (`existingProduct.reservedStock`), **no valida si el nuevo `stock` ingresado por el emprendedor es menor que el `reservedStock` actual**. Esto puede generar inconsistencias lógicas donde el stock disponible físico disminuya por debajo de lo ya reservado en pedidos pendientes.

3. **Comportamiento de `SyncProductWorker` en Offline vs. Online**:
   [`SyncProductWorker.kt`](file:///app/src/main/java/com/market/univpe/feature/business/data/workers/SyncProductWorker.kt) sincroniza los cambios pendientes en SQLite con Firestore usando `remoteDataSource.updateProduct(productToUpload.toEntity())`, el cual ejecuta un `set()` en Firestore. Si un producto fue modificado remotamente o si el estado local carecía de contadores actualizados (como `salesCount` o `views`), el `set()` sobrescribirá y borrará los incrementos remotos realizados por transacciones de órdenes concurrentes.

---

## 3. Flujo Completo de Órdenes e Inventario (`feature/orders/`)

### 3.1 Transacciones Atómicas en Creación de Órdenes (`OrderRemoteDataSource.kt`)
Cuando un comprador solicita un producto mediante [`CreateOrderRequestUseCase.kt`](file:///app/src/main/java/com/market/univpe/feature/orders/domain/usecases/CreateOrderRequestUseCase.kt), [`OrderRemoteDataSource.createOrder`](file:///app/src/main/java/com/market/univpe/feature/orders/data/datasources/OrderRemoteDataSource.kt) ejecuta una transacción en Firestore:
- **Verifica existencia**: Si el producto no existe, aborta.
- **Validación de Stock**: Si `stock != null` y `stock < quantity`, lanza excepción (`"Stock insuficiente o producto agotado"`).
- **Actualización de Inventario**:
  - `stock` = `stock - quantity`
  - `reservedStock` = `reservedStock + quantity`
  - `isAvailable` = `newAvailable > 0`

### 3.2 Transiciones de Estado e Inventario (`OrderStatus`)

| Transición de Estado | Acción sobre Stock / ReservedStock / SalesCount | Dónde Ocurre |
| :--- | :--- | :--- |
| **`PENDING` ➔ `PREPARING` / `READY_FOR_PICKUP`** | Ningún cambio en inventario. El stock sigue descontado y reservado. | [`OrderRemoteDataSource.updateOrderStatus`](file:///app/src/main/java/com/market/univpe/feature/orders/data/datasources/OrderRemoteDataSource.kt) |
| **Cualquier estado ➔ `REJECTED` / `CANCELLED`** | - `reservedStock` se decrementa en `quantity` (mínimo 0).<br>- `stock` se **restaura** sumando `quantity`.<br>- `isAvailable` se establece en `true`. | [`OrderRemoteDataSource.updateOrderStatus`](file:///app/src/main/java/com/market/univpe/feature/orders/data/datasources/OrderRemoteDataSource.kt) |
| **Cualquier estado ➔ `COMPLETED` (Flujo Estándar)** | - `reservedStock` se decrementa en `quantity`.<br>- **Incrementa `salesCount`** del producto en `+quantity` (ejecutado por [`UpdateOrderStatusUseCase`](file:///app/src/main/java/com/market/univpe/feature/orders/domain/usecases/UpdateOrderStatusUseCase.kt)). | [`OrderRemoteDataSource.updateOrderStatus`](file:///app/src/main/java/com/market/univpe/feature/orders/data/datasources/OrderRemoteDataSource.kt) & [`UpdateOrderStatusUseCase.kt`](file:///app/src/main/java/com/market/univpe/feature/orders/domain/usecases/UpdateOrderStatusUseCase.kt) |
| **`COMPLETED` vía PIN (`confirmDeliveryWithPin`)** | - `reservedStock` se decrementa en `quantity`.<br>- Se marca `isPinVerified = true`.<br>- ⚠️ **BUG CRÍTICO:** **No incrementa `salesCount`**. | [`OrderRemoteDataSource.confirmDeliveryWithPin`](file:///app/src/main/java/com/market/univpe/feature/orders/data/datasources/OrderRemoteDataSource.kt) & [`SyncOrderWorker.kt`](file:///app/src/main/java/com/market/univpe/feature/orders/data/workers/SyncOrderWorker.kt) |

### 3.3 El Bug Crítico del Incremento de `salesCount` en Validación por PIN
Cuando el vendedor completa la entrega escaneando o ingresando el PIN de 4 dígitos mediante [`VerifyOrderPinUseCase.kt`](file:///app/src/main/java/com/market/univpe/feature/orders/domain/usecases/VerifyOrderPinUseCase.kt), este invoca `orderRepository.confirmDeliveryWithPin(orderId)`. 
- El repositorio ejecuta `localDataSource.confirmDeliveryWithPin` y encola `SyncOrderWorker`.
- `SyncOrderWorker` ejecuta `remoteDataSource.confirmDeliveryWithPin(...)`.
- **Inconsistencia**: A diferencia de `UpdateOrderStatusUseCase` (que llama explícitamente a `productRepository.incrementSalesCount(order.productId)`), **ningún componente al validar el PIN incrementa el contador de ventas (`salesCount`) ni actualiza las métricas de afinidad del producto**. Por lo tanto, las compras completadas mediante el flujo principal de entrega segura (PIN) no suman ventas al catálogo ni retroalimentan los algoritmos de recomendación de IA.

---

## 4. Otros Módulos que Leen o Mutan Datos

1. **Módulo de Reseñas (`feature/reviews/`)**:
   [`ReviewRemoteDataSource.saveReview`](file:///app/src/main/java/com/market/univpe/feature/reviews/data/datasources/ReviewRemoteDataSource.kt) actualiza de forma transaccional el documento del negocio (`businesses/{businessId}`) recalculando el promedio de calificación (`rating`) y el total de reseñas (`totalReviews`).
2. **Módulo de Análisis (`feature/analytics/`)**:
   [`ProductsAnalyticsViewModel.kt`](file:///app/src/main/java/com/market/univpe/feature/analytics/ui/products/ProductsAnalyticsViewModel.kt) observa el flujo de productos para calcular métricas agregadas (total de productos, servicios, productos agotados y distribución por categorías).

---

## 5. Diagnóstico Consolidado de Bugs, Inconsistencias y Riesgos

| # | Severidade | Descripción del Bug / Riesgo | Archivo Afectado | Método / Componente | Código Actual / Problema |
|:---|:---|:---|:---|:---|:---|
| **1** | 🔴 **CRÍTICO** | **Pérdida de métricas (`salesCount`, `views`, `createdAt`) al editar un producto**. | [`EditItemViewModel.kt`](file:///app/src/main/java/com/market/univpe/feature/business/ui/edit_item/EditItemViewModel.kt) | `saveItem()` | Al reconstruir el objeto `Product` para actualizarlo, no se preservan los valores previos de `salesCount`, `views` ni `createdAt`, reiniciándolos a `0` y timestamp actual. |
| **2** | 🔴 **CRÍTICO** | **`salesCount` no se incrementa al completar una orden mediante validación de PIN**. | [`SyncOrderWorker.kt`](file:///app/src/main/java/com/market/univpe/feature/orders/data/workers/SyncOrderWorker.kt) / [`OrderRemoteDataSource.kt`](file:///app/src/main/java/com/market/univpe/feature/orders/data/datasources/OrderRemoteDataSource.kt) | `confirmDeliveryWithPin` | El flujo de entrega por PIN (`VerifyOrderPinUseCase`) no llama a `productRepository.incrementSalesCount(order.productId)`, dejando las ventas de productos entregados por PIN sin registrar en estadísticas. |
| **3** | 🟡 **MODERADO** | **Falta de validación entre `stock` nuevo y `reservedStock` existente al editar**. | [`UpdateProductUseCase.kt`](file:///app/src/main/java/com/market/univpe/feature/business/domain/usecases/UpdateProductUseCase.kt) | `invoke()` | Si un emprendedor reduce el stock de un producto por debajo de la cantidad que ya tiene reservada en pedidos activos, el sistema no lo impide. |
| **4** | 🟡 **MODERADO** | **Sobrescritura potencial de contadores remotos por `SyncProductWorker`**. | [`SyncProductWorker.kt`](file:///app/src/main/java/com/market/univpe/feature/business/data/workers/SyncProductWorker.kt) / [`ProductRemoteDataSource.kt`](file:///app/src/main/java/com/market/univpe/feature/business/data/datasources/ProductRemoteDataSource.kt) | `doWork()` | El uso de `set(productEntity)` en Firestore desde el worker puede sobrescribir contadores incrementados concurrentemente en el servidor (como `views` o `salesCount`). |
