package com.market.univpe.feature.chatbot.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.market.univpe.R
import com.market.univpe.feature.chatbot.domain.policy.ChatbotPolicy

/**
 * @param isLlmPaused el asistente está en pausa por cuota: solo cambia el texto de ayuda.
 *   El envío NO se bloquea aquí, porque las búsquedas y los pedidos se resuelven localmente
 *   y el ViewModel decide si una consulta necesita al asistente.
 * @param focusRequester se aplica al CAMPO de texto (antes se aplicaba al contenedor y no enfocaba nada).
 */
@Composable
fun ChatInputBar(
    input: String,
    isThinking: Boolean,
    isLlmPaused: Boolean,
    onInputChanged: (String) -> Unit,
    onSendClicked: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val canSend = input.trim().isNotEmpty() && !isThinking

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChanged,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    placeholder = {
                        Text(
                            text = stringResource(
                                if (isLlmPaused) {
                                    R.string.chatbot_input_placeholder_paused
                                } else {
                                    R.string.chatbot_input_placeholder
                                }
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(20.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = { if (canSend) onSendClicked() }
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onSendClicked,
                    enabled = canSend,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.chatbot_cd_send)
                    )
                }
            }

            val counterDescription = stringResource(
                R.string.chatbot_cd_input_counter,
                input.length,
                ChatbotPolicy.INPUT_MAX_CHARS
            )
            Text(
                text = stringResource(
                    R.string.chatbot_input_counter,
                    input.length,
                    ChatbotPolicy.INPUT_MAX_CHARS
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 2.dp, end = 52.dp)
                    .semantics { contentDescription = counterDescription }
            )
        }
    }
}
