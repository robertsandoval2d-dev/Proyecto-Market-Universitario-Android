package com.market.univpe.feature.orders.ui.chat

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.market.univpe.core.theme.MarketUniversitarioTheme
import com.market.univpe.feature.orders.domain.models.Message
import com.market.univpe.feature.orders.domain.models.OrderStatus
import com.market.univpe.feature.orders.ui.components.BuyerDeliveryPinCard
import com.market.univpe.feature.orders.ui.components.CampusMeetingPointPickerDialog
import com.market.univpe.feature.orders.ui.components.SafeMeetingPointCard
import com.market.univpe.feature.orders.ui.components.VerifyDeliveryPinDialog
import com.market.univpe.feature.notifications.ui.ActiveChatTracker
import com.market.univpe.feature.notifications.ui.NotificationPresenter
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrderChatRoute(
    viewModel: OrderChatViewModel = hiltViewModel(),
    onBackClick: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val orderId = viewModel.orderId

    // Mientras este chat esté visible (resumed) no se notifican sus mensajes;
    // al minimizar la app o salir del chat, vuelven a notificarse.
    LifecycleResumeEffect(orderId) {
        ActiveChatTracker.onChatVisible(orderId)
        NotificationPresenter.cancelChatNotification(context, orderId)
        onPauseOrDispose { ActiveChatTracker.onChatHidden(orderId) }
    }

    OrderChatScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderChatScreen(
    state: OrderChatState,
    onEvent: (OrderChatEvent) -> Unit,
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val isBuyer = state.order.buyerId.isBlank() || state.order.buyerId == state.currentUserId
    var isSafePanelExpanded by remember { mutableStateOf(true) }
    var showMapPicker by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    // Cierra automáticamente el diálogo de PIN si la verificación tuvo éxito
    LaunchedEffect(state.order.isPinVerified, state.order.status) {
        if (state.order.isPinVerified || state.order.status == OrderStatus.COMPLETED) {
            showPinDialog = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            onEvent(OrderChatEvent.StartRecording)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isBuyer) state.order.businessName else state.order.buyerName,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (state.order.productName.isNotBlank()) {
                            Text(
                                text = "${state.order.productName} · S/ ${"%.2f".format(state.order.totalPrice)}",
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        onEvent(OrderChatEvent.BackClicked)
                        onBackClick()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        bottomBar = {
            if (state.order.status == OrderStatus.PENDING) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Esperando que el vendedor acepte el pedido para activar el chat.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            } else {
                ChatInputBar(
                    messageText = state.messageText,
                    isRecording = state.isRecording,
                    onTextChanged = { onEvent(OrderChatEvent.MessageTextChanged(it)) },
                    onSendMessage = { onEvent(OrderChatEvent.SendMessage) },
                    onStartRecording = {
                        val permissionCheck = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        )
                        if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
                            onEvent(OrderChatEvent.StartRecording)
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onStopRecording = {
                        onEvent(OrderChatEvent.StopRecording)
                    }
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Panel desplegable de Encuentro Seguro UNMSM y Validación por PIN
            if (state.order.id.isNotBlank()) {
                Surface(
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        if (state.isLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isSafePanelExpanded = !isSafePanelExpanded }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Entrega segura UNMSM",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Icon(
                                    imageVector = if (isSafePanelExpanded) {
                                        Icons.Default.ExpandLess
                                    } else {
                                        Icons.Default.ExpandMore
                                    },
                                    contentDescription = if (isSafePanelExpanded) "Ocultar" else "Mostrar"
                                )
                            }

                            AnimatedVisibility(visible = isSafePanelExpanded) {
                                Column(
                                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SafeMeetingPointCard(
                                        order = state.order,
                                        isBuyer = isBuyer,
                                        onEditMeetingPointClick = { showMapPicker = true }
                                    )

                                    if (isBuyer && state.order.status != OrderStatus.PENDING) {
                                        BuyerDeliveryPinCard(
                                            deliveryPin = state.order.deliveryPin,
                                            isPinVerified = state.order.isPinVerified
                                        )
                                    } else if (
                                        state.order.status == OrderStatus.PREPARING && !state.order.isPinVerified
                                    ) {
                                        Button(
                                            onClick = {
                                                if (state.order.deliveryPin.isBlank()) {
                                                    onEvent(OrderChatEvent.CompleteLegacyOrder)
                                                } else {
                                                    showPinDialog = true
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Completar entrega con PIN")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Lista de mensajes del chat
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.messages) { message ->
                    val isFromMe = message.senderId == state.currentUserId
                    MessageBubble(
                        message = message,
                        isFromMe = isFromMe,
                        playingAudioUrl = state.playingAudioUrl,
                        onPlayAudio = { url -> onEvent(OrderChatEvent.PlayAudio(url)) },
                        onStopAudio = { onEvent(OrderChatEvent.StopAudio) }
                    )
                }
            }
        }

        if (showMapPicker) {
            CampusMeetingPointPickerDialog(
                initialMeetingPoint = state.order.meetingPoint,
                locatedFaculties = state.locatedFaculties,
                isSaving = state.isUpdatingMeetingPoint,
                onDismiss = { showMapPicker = false },
                onConfirm = { newPoint ->
                    onEvent(OrderChatEvent.UpdateMeetingPoint(newPoint))
                    showMapPicker = false
                }
            )
        }

        if (showPinDialog) {
            VerifyDeliveryPinDialog(
                isVerifying = state.isVerifyingPin,
                errorMessage = state.pinError,
                onDismiss = {
                    onEvent(OrderChatEvent.ClearPinError)
                    showPinDialog = false
                },
                onConfirmPin = { enteredPin ->
                    onEvent(OrderChatEvent.VerifyDeliveryPin(enteredPin))
                }
            )
        }
    }
}

@Composable
fun MessageBubble(
    message: Message,
    isFromMe: Boolean,
    playingAudioUrl: String?,
    onPlayAudio: (String) -> Unit,
    onStopAudio: () -> Unit
) {
    val alignment = if (isFromMe) Alignment.End else Alignment.Start
    val backgroundColor = if (isFromMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.inversePrimary
    val textColor = if (isFromMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.inverseSurface

    val shape = RoundedCornerShape(16.dp)
    val isPlaying = playingAudioUrl == message.audioUrl

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .background(color = backgroundColor, shape = shape)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (message.type == "AUDIO" && !message.audioUrl.isNullOrEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (isPlaying) {
                                onStopAudio()
                            } else {
                                onPlayAudio(message.audioUrl)
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Detener audio" else "Reproducir audio",
                            tint = textColor
                        )
                    }
                    Text(
                        text = if (isPlaying) "Reproduciendo... 🔊" else "Nota de voz 🎙️",
                        fontSize = 14.sp,
                        color = textColor,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                message.text?.let {
                    Text(
                        text = it,
                        fontSize = 14.sp,
                        color = textColor,
                        lineHeight = 18.sp
                    )
                }
            }
        }
        Text(
            text = formatTime(message.createdAt),
            fontSize = 11.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
        )
    }
}

@Composable
fun ChatInputBar(
    messageText: String,
    isRecording: Boolean,
    onTextChanged: (String) -> Unit,
    onSendMessage: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    val micScale by animateFloatAsState(
        targetValue = if (isRecording) 1.5f else 1f,
        label = "micScale"
    )
    val micColor by animateColorAsState(
        targetValue = if (isRecording) Color.Red else Color.Gray,
        label = "micColor"
    )
    val micBgColor by animateColorAsState(
        targetValue = if (isRecording) Color.Red.copy(alpha = 0.1f) else Color.Transparent,
        label = "micBgColor"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(color = micBgColor, shape = CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onStartRecording()

                            try {
                                awaitRelease()
                            } finally {
                                onStopRecording()
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = "Grabar audio",
                tint = micColor,
                modifier = Modifier
                    .size(24.dp)
                    .scale(micScale)
            )
        }

        OutlinedTextField(
            value = messageText,
            onValueChange = onTextChanged,
            placeholder = { Text("Escribe tu mensaje...", color = Color.Gray, fontSize = 14.sp) },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .padding(horizontal = 8.dp),
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = MaterialTheme.colorScheme.scrim,
                unfocusedTextColor = MaterialTheme.colorScheme.scrim,
                cursorColor = MaterialTheme.colorScheme.outline,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = Color(0xFFF5F5F5),
                unfocusedContainerColor = Color(0xFFF5F5F5)
            ),
            singleLine = true
        )

        IconButton(onClick = {
            if (messageText.isNotBlank()) {
                onSendMessage()
            }
        }) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Enviar",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

private fun formatTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
    return sdf.format(Date(timestamp))
}

@Preview(showBackground = true)
@Composable
fun OrderChatScreenPreview() {
    MarketUniversitarioTheme(darkTheme = false) {
        OrderChatScreen(
            state = OrderChatState(),
            onEvent = {}
        )
    }
}
