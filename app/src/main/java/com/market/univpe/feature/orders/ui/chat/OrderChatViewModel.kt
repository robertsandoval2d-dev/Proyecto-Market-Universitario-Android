package com.market.univpe.feature.orders.ui.chat

import android.net.Uri
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.market.univpe.feature.auth.domain.usecases.GetCurrentUserIdUseCase
import com.market.univpe.feature.catalog.domain.usecases.ObserveFacultiesUseCase
import com.market.univpe.feature.orders.domain.repositories.AudioPlayer
import com.market.univpe.feature.orders.domain.repositories.AudioRecorder
import com.market.univpe.feature.orders.domain.repositories.OrderRepository
import com.market.univpe.feature.orders.domain.usecases.GetMessagesForOrderUseCase
import com.market.univpe.feature.orders.domain.usecases.GetOrderUseCase
import com.market.univpe.feature.orders.domain.usecases.SendTextMessageUseCase
import com.market.univpe.feature.orders.domain.usecases.SendVoiceMessageUseCase
import com.market.univpe.feature.orders.domain.usecases.UpdateMeetingPointUseCase
import com.market.univpe.feature.orders.domain.usecases.VerifyOrderPinUseCase
import com.market.univpe.feature.orders.domain.models.OrderStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class OrderChatViewModel @Inject constructor(
    private val getMessagesForOrderUseCase: GetMessagesForOrderUseCase,
    private val getOrderUseCase: GetOrderUseCase,
    private val sendTextMessageUseCase: SendTextMessageUseCase,
    private val sendVoiceMessageUseCase: SendVoiceMessageUseCase,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val updateMeetingPointUseCase: UpdateMeetingPointUseCase,
    private val verifyOrderPinUseCase: VerifyOrderPinUseCase,
    private val observeFacultiesUseCase: ObserveFacultiesUseCase,
    private val orderRepository: OrderRepository,
    private val audioRecorder: AudioRecorder,
    private val audioPlayer: AudioPlayer,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    /** Público (solo lectura) para que la pantalla registre qué chat está visible. */
    val orderId: String = checkNotNull(savedStateHandle["orderId"])
    private var currentAudioFile: File? = null
    private var recordingJob: Job? = null
    private var recordingStartTime = 0L

    private val _state = MutableStateFlow(OrderChatState())
    val state = _state.asStateFlow()

    init {
        loadCurrentUser()
        loadOrder()
        loadMessages()
        observeLocatedFaculties()
    }

    private fun observeLocatedFaculties() {
        viewModelScope.launch {
            observeFacultiesUseCase(onlyActive = true)
                .catch { /* ignorar errores silenciosos */ }
                .collect { faculties ->
                    val located = faculties.filter { it.isActive && it.latitude != null && it.longitude != null }
                    _state.update { it.copy(locatedFaculties = located) }
                }
        }
    }

    private fun loadCurrentUser() {
        val userId = getCurrentUserIdUseCase()
        if (!userId.isNullOrBlank()) {
            _state.update { it.copy(currentUserId = userId) }
        }
    }

    private fun loadOrder() {
        // 1. Carga inmediata desde Room (Offline-first)
        viewModelScope.launch {
            val localOrder = orderRepository.getOrderById(orderId)
            if (localOrder != null) {
                _state.update { it.copy(order = localOrder) }
            }
        }

        // 2. Escucha en tiempo real desde Firestore
        viewModelScope.launch {
            getOrderUseCase(orderId).collect { remoteOrder ->
                if (remoteOrder != null) {
                    _state.update { it.copy(order = remoteOrder) }
                }
            }
        }
    }

    fun onEvent(event: OrderChatEvent) {
        when (event) {
            is OrderChatEvent.MessageTextChanged -> {
                _state.update { it.copy(messageText = event.text) }
            }
            is OrderChatEvent.SendMessage -> {
                sendMessage()
            }
            is OrderChatEvent.SendVoiceMessage -> {
                sendVoiceMessage(event.audioUri)
            }
            is OrderChatEvent.StartRecording -> {
                onStartRecording()
            }
            is OrderChatEvent.StopRecording -> {
                onStopRecording()
            }
            is OrderChatEvent.PlayAudio -> {
                playAudio(event.url)
            }
            is OrderChatEvent.StopAudio -> {
                stopAudio()
            }
            is OrderChatEvent.BackClicked -> {
                // Manejado en la navegación de UI
            }
            is OrderChatEvent.UpdateMeetingPoint -> {
                viewModelScope.launch {
                    _state.update { it.copy(isUpdatingMeetingPoint = true) }
                    updateMeetingPointUseCase(state.value.order.id, event.meetingPoint)
                        .onSuccess {
                            val updated = orderRepository.getOrderById(state.value.order.id) ?: state.value.order
                            _state.update { it.copy(order = updated, isUpdatingMeetingPoint = false) }

                            val detailText = if (event.meetingPoint.addressDetail.isNotBlank()) {
                                " (${event.meetingPoint.addressDetail})"
                            } else ""
                            sendTextMessageUseCase(
                                orderId = updated.id,
                                senderId = state.value.currentUserId,
                                text = "📍 Punto de encuentro propuesto: ${event.meetingPoint.referenceName}$detailText"
                            )
                        }
                        .onFailure { error ->
                            _state.update {
                                it.copy(
                                    isUpdatingMeetingPoint = false,
                                    error = error.message ?: "No se pudo actualizar el punto de encuentro"
                                )
                            }
                        }
                }
            }

            is OrderChatEvent.VerifyDeliveryPin -> {
                viewModelScope.launch {
                    _state.update { it.copy(isVerifyingPin = true, pinError = null) }
                    verifyOrderPinUseCase(state.value.order.id, event.pin)
                        .onSuccess {
                            val updated = orderRepository.getOrderById(state.value.order.id) ?: state.value.order
                            _state.update {
                                it.copy(order = updated, isVerifyingPin = false, pinError = null)
                            }
                        }
                        .onFailure { error ->
                            _state.update {
                                it.copy(
                                    isVerifyingPin = false,
                                    pinError = error.message ?: "PIN incorrecto"
                                )
                            }
                        }
                }
            }

            is OrderChatEvent.CompleteLegacyOrder -> {
                viewModelScope.launch {
                    orderRepository.updateOrderStatus(state.value.order.id, OrderStatus.COMPLETED)
                        .onSuccess {
                            val updated = orderRepository.getOrderById(state.value.order.id) ?: state.value.order
                            _state.update { it.copy(order = updated) }
                        }
                        .onFailure { error ->
                            _state.update {
                                it.copy(error = error.message ?: "No se pudo completar el pedido")
                            }
                        }
                }
            }

            is OrderChatEvent.ClearPinError -> {
                _state.update { it.copy(pinError = null) }
            }
        }
    }

    private fun playAudio(url: String) {
        _state.update { it.copy(playingAudioUrl = url) }
        audioPlayer.play(url) {
            _state.update { it.copy(playingAudioUrl = null) }
        }
    }

    private fun stopAudio() {
        audioPlayer.stop()
        _state.update { it.copy(playingAudioUrl = null) }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.stop()
    }

    private fun onStartRecording() {
        if (_state.value.isRecording) return
        recordingStartTime = System.currentTimeMillis()
        currentAudioFile = audioRecorder.startRecording()
        if (currentAudioFile == null) return
        _state.update { it.copy(isRecording = true) }

        // Límite de 40 segundos para la grabación de voz
        recordingJob = viewModelScope.launch {
            delay(40_000L.milliseconds) // 40 segundos
            onStopRecording()
        }
    }

    private fun onStopRecording() {
        if (!_state.value.isRecording) return
        // Cancelamos el job del temporizador si el usuario soltó el botón antes de los 40s
        recordingJob?.cancel()
        recordingJob = null

        _state.update { it.copy(isRecording = false) }

        val elapsed = System.currentTimeMillis() - recordingStartTime
        val file = audioRecorder.stopRecording()

        // Si la grabación duró menos de 1 segundo (toque accidental), descartamos el archivo
        if (elapsed < 1000L) {
            file?.delete()
            currentAudioFile?.delete()
            currentAudioFile = null
            return
        }

        file?.let {
            if (it.exists() && it.length() > 0) {
                Log.d("OrderChatViewModel", "Archivo de audio generado: ${it.absolutePath}")
                onEvent(OrderChatEvent.SendVoiceMessage(Uri.fromFile(it)))
            }
        } ?: run {
            currentAudioFile?.let {
                if (it.exists() && it.length() > 0) {
                    Log.d("OrderChatViewModel", "Archivo de audio generado: ${it.absolutePath}")
                    onEvent(OrderChatEvent.SendVoiceMessage(Uri.fromFile(it)))
                }
            }
        }
        currentAudioFile = null
    }

    private fun loadMessages() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            getMessagesForOrderUseCase(orderId).collect { messageList ->
                if (messageList.isNotEmpty()) {
                    _state.update { it.copy(messages = messageList, isLoading = false) }
                } else {
                    _state.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    private fun sendMessage() {
        val text = _state.value.messageText.trim()
        if (text.isBlank()) return

        val orderId = _state.value.order.id
        val senderId = _state.value.currentUserId

        // Limpiamos el input de texto en el estado inmediatamente
        _state.update { it.copy(messageText = "") }

        viewModelScope.launch {
            sendTextMessageUseCase(orderId = orderId, senderId = senderId, text = text)
                .onFailure { error ->
                    _state.update { it.copy(error = error.message) }
                }
        }
    }

    private fun sendVoiceMessage(audioUri: Uri) {
        val orderId = _state.value.order.id
        val senderId = _state.value.currentUserId

        viewModelScope.launch {
            sendVoiceMessageUseCase(orderId = orderId, senderId = senderId, audioUri = audioUri)
                .onFailure { error ->
                    _state.update { it.copy(error = error.message) }
                }
        }
    }
}
