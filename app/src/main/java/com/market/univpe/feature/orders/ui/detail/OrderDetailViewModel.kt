package com.market.univpe.feature.orders.ui.detail

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.market.univpe.feature.auth.domain.repositories.AuthRepository
import com.market.univpe.feature.orders.domain.models.MeetingPoint
import com.market.univpe.feature.orders.domain.models.Message
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.models.OrderStatus
import com.market.univpe.feature.orders.domain.repositories.OrderRepository
import com.market.univpe.feature.orders.domain.usecases.UpdateMeetingPointUseCase
import com.market.univpe.feature.orders.domain.usecases.VerifyOrderPinUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OrderDetailUiState(
    val order: Order? = null,
    val currentUserId: String = "",
    val isBuyer: Boolean = false,
    val messages: List<Message> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,

    // Estados de Punto de Encuentro Seguro y Validación por PIN (Etapa 4)
    val showMapPicker: Boolean = false,
    val isSavingMeetingPoint: Boolean = false,
    val showPinDialog: Boolean = false,
    val isVerifyingPin: Boolean = false,
    val pinError: String? = null
)

@HiltViewModel
class OrderDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val orderRepository: OrderRepository,
    private val authRepository: AuthRepository,
    private val updateMeetingPointUseCase: UpdateMeetingPointUseCase,
    private val verifyOrderPinUseCase: VerifyOrderPinUseCase
) : ViewModel() {

    private val orderId: String = savedStateHandle.get<String>("orderId").orEmpty()

    private val _uiState = MutableStateFlow(OrderDetailUiState())
    val uiState: StateFlow<OrderDetailUiState> = _uiState.asStateFlow()

    init {
        val uid = authRepository.getCurrentUserId().orEmpty()
        _uiState.update { it.copy(currentUserId = uid) }

        if (orderId.isNotBlank()) {
            loadOrder(orderId, uid)
            observeMessages(orderId)
        }
    }

    fun loadOrder(targetOrderId: String = orderId, uid: String = _uiState.value.currentUserId) {
        // 1. Carga inmediata desde Room (Offline-first)
        viewModelScope.launch {
            val localOrder = orderRepository.getOrderById(targetOrderId)
            if (localOrder != null) {
                _uiState.update {
                    it.copy(
                        order = localOrder,
                        isBuyer = localOrder.buyerId == uid,
                        isLoading = false
                    )
                }
            }
        }

        // 2. Escucha en tiempo real desde Firestore para reflejar cambios de la contraparte
        viewModelScope.launch {
            orderRepository.getOrder(targetOrderId)
                .catch { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = e.message ?: "Error al cargar el pedido"
                        )
                    }
                }
                .collect { remoteOrder ->
                    if (remoteOrder != null) {
                        _uiState.update {
                            it.copy(
                                order = remoteOrder,
                                isBuyer = remoteOrder.buyerId == uid,
                                isLoading = false
                            )
                        }
                    }
                }
        }
    }

    private fun observeMessages(targetOrderId: String) {
        viewModelScope.launch {
            orderRepository.getMessagesForOrder(targetOrderId)
                .collect { msgs ->
                    _uiState.update { it.copy(messages = msgs) }
                }
        }
    }

    // --- Cambio de estado estándar (PREPARING, READY_FOR_PICKUP, REJECTED) ---

    fun updateOrderStatus(newStatus: OrderStatus) {
        val currentOrder = _uiState.value.order ?: return
        viewModelScope.launch {
            orderRepository.updateOrderStatus(currentOrder.id, newStatus)
                .onSuccess {
                    refreshLocalOrder(currentOrder.id)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(errorMessage = error.message ?: "No se pudo actualizar el estado")
                    }
                }
        }
    }

    // --- Punto de Encuentro Seguro (Comprador) ---

    fun onOpenMeetingPointPicker() {
        _uiState.update { it.copy(showMapPicker = true) }
    }

    fun onDismissMeetingPointPicker() {
        _uiState.update { it.copy(showMapPicker = false) }
    }

    fun onConfirmMeetingPoint(meetingPoint: MeetingPoint) {
        val currentOrder = _uiState.value.order ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingMeetingPoint = true) }
            updateMeetingPointUseCase(currentOrder.id, meetingPoint)
                .onSuccess {
                    refreshLocalOrder(currentOrder.id)
                    _uiState.update {
                        it.copy(
                            isSavingMeetingPoint = false,
                            showMapPicker = false
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSavingMeetingPoint = false,
                            errorMessage = error.message ?: "No se pudo guardar el punto de encuentro"
                        )
                    }
                }
        }
    }

    // --- Validación de Entrega con PIN de 4 dígitos (Vendedor) ---

    fun onRequestCompleteOrder() {
        val currentOrder = _uiState.value.order ?: return
        if (currentOrder.deliveryPin.isBlank()) {
            // Compatibilidad con pedidos antiguos creados antes de implementar el PIN
            updateOrderStatus(OrderStatus.COMPLETED)
        } else {
            _uiState.update { it.copy(showPinDialog = true, pinError = null) }
        }
    }

    fun onDismissPinDialog() {
        _uiState.update { it.copy(showPinDialog = false, pinError = null) }
    }

    fun onSubmitDeliveryPin(enteredPin: String) {
        val currentOrder = _uiState.value.order ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifyingPin = true, pinError = null) }
            verifyOrderPinUseCase(currentOrder.id, enteredPin)
                .onSuccess {
                    refreshLocalOrder(currentOrder.id)
                    _uiState.update {
                        it.copy(
                            isVerifyingPin = false,
                            showPinDialog = false,
                            pinError = null
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isVerifyingPin = false,
                            pinError = error.message ?: "PIN incorrecto"
                        )
                    }
                }
        }
    }

    // --- Mensajería del pedido ---

    fun sendTextMessage(message: Message) {
        viewModelScope.launch {
            orderRepository.sendTextMessage(message)
                .onFailure { error ->
                    _uiState.update {
                        it.copy(errorMessage = error.message ?: "Error al enviar el mensaje")
                    }
                }
        }
    }

    fun sendVoiceMessage(message: Message, localAudioUri: Uri) {
        viewModelScope.launch {
            orderRepository.sendVoiceMessage(message, localAudioUri)
                .onFailure { error ->
                    _uiState.update {
                        it.copy(errorMessage = error.message ?: "Error al enviar el audio")
                    }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private suspend fun refreshLocalOrder(targetOrderId: String) {
        val updated = orderRepository.getOrderById(targetOrderId) ?: return
        val uid = _uiState.value.currentUserId
        _uiState.update {
            it.copy(
                order = updated,
                isBuyer = updated.buyerId == uid
            )
        }
    }
}