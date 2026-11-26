package com.example.inspectrack.presentation.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.presentation.ErrorTipo
import com.example.inspectrack.presentation.UiState
import com.example.inspectrack.presentation.components.ConnectivityBanner
import com.example.inspectrack.presentation.components.PrimaryBottomButton
import com.example.inspectrack.presentation.theme.InspecTrackTheme
import com.example.inspectrack.presentation.theme.PrimaryBlue

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoginExitoso: (Usuario) -> Unit,
    modifier: Modifier = Modifier
) {
    val emailInput by viewModel.emailInput.collectAsState()
    val claveInput by viewModel.claveInput.collectAsState()
    val mostrarClave by viewModel.mostrarClave.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val sinConexion by viewModel.sinConexion.collectAsState()
    val recuperacion by viewModel.recuperacion.collectAsState()
    val emailRecuperacion by viewModel.emailRecuperacion.collectAsState()

    RecuperarClaveDialog(
        estado = recuperacion,
        email = emailRecuperacion,
        onEmailChange = viewModel::actualizarEmailRecuperacion,
        onEnviar = viewModel::enviarRecuperacion,
        onCerrar = viewModel::cerrarRecuperacion
    )

    LaunchedEffect(uiState) {
        if (uiState is UiState.Content) {
            val usuario = (uiState as UiState.Content<Usuario?>).data
            if (usuario != null) {
                onLoginExitoso(usuario)
            }
        }
    }

    LoginContent(
        emailInput = emailInput,
        claveInput = claveInput,
        mostrarClave = mostrarClave,
        uiState = uiState,
        sinConexion = sinConexion,
        onEmailChange = viewModel::actualizarEmail,
        onClaveChange = viewModel::actualizarClave,
        onToggleMostrarClave = viewModel::toggleMostrarClave,
        onIngresar = viewModel::ingresar,
        onOlvideClave = viewModel::abrirRecuperacion,
        modifier = modifier
    )
}

/**
 * "¿Olvidaste tu contraseña?": pide el email y manda el mail de Firebase para restablecerla.
 * No se muestra si [estado] es [EstadoRecuperacion.Oculto].
 */
@Composable
fun RecuperarClaveDialog(
    estado: EstadoRecuperacion,
    email: String,
    onEmailChange: (String) -> Unit,
    onEnviar: () -> Unit,
    onCerrar: () -> Unit
) {
    if (estado is EstadoRecuperacion.Oculto) return
    val enviando = estado is EstadoRecuperacion.Enviando

    AlertDialog(
        onDismissRequest = { if (!enviando) onCerrar() },
        title = { Text("Recuperar contraseña", fontWeight = FontWeight.Bold) },
        text = {
            if (estado is EstadoRecuperacion.Enviado) {
                Text(
                    "Listo. Si ${estado.email} tiene una cuenta en InspecTrack, te llegó un mail con un " +
                        "link para crear una contraseña nueva. Revisá también la carpeta de spam."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Escribí tu email y te mandamos un link para crear una contraseña nueva.")
                    val error = (estado as? EstadoRecuperacion.Editando)?.error
                    OutlinedTextField(
                        value = email,
                        onValueChange = onEmailChange,
                        label = { Text("Email") },
                        singleLine = true,
                        enabled = !enviando,
                        isError = error != null,
                        supportingText = error?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { onEnviar() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (estado is EstadoRecuperacion.Enviado) {
                TextButton(onClick = onCerrar, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Text("Cerrar")
                }
            } else {
                TextButton(
                    onClick = onEnviar,
                    enabled = !enviando,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(if (enviando) "Enviando…" else "Enviar")
                }
            }
        },
        dismissButton = {
            if (estado !is EstadoRecuperacion.Enviado) {
                TextButton(
                    onClick = onCerrar,
                    enabled = !enviando,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Cancelar")
                }
            }
        }
    )
}

@Composable
fun LoginContent(
    emailInput: String,
    claveInput: String,
    mostrarClave: Boolean,
    uiState: UiState<Usuario?>,
    sinConexion: Boolean,
    onEmailChange: (String) -> Unit,
    onClaveChange: (String) -> Unit,
    onToggleMostrarClave: () -> Unit,
    onIngresar: () -> Unit,
    modifier: Modifier = Modifier,
    onOlvideClave: () -> Unit = {}
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {
                PrimaryBottomButton(
                    texto = if (uiState is UiState.Loading) "Ingresando..." else "Ingresar",
                    enabled = uiState !is UiState.Loading,
                    onClick = onIngresar
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (sinConexion) {
                // En el Login todavía no hay datos guardados que mostrar.
                ConnectivityBanner(mensaje = "Sin conexión")
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.height(24.dp))

                // Logo / Ícono InspecTrack
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(PrimaryBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "InspecTrack Logo",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(56.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "InspecTrack",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryBlue
                )

                Text(
                    text = "Gestión de Inspecciones",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(36.dp))

                // Campo Email
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = onEmailChange,
                    label = { Text("Email") },
                    placeholder = { Text("Ej. jperez@esetec.com.ar") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Campo Contraseña
                OutlinedTextField(
                    value = claveInput,
                    onValueChange = onClaveChange,
                    label = { Text("Contraseña") },
                    placeholder = { Text("••••••••") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = onToggleMostrarClave) {
                            Icon(
                                imageVector = if (mostrarClave) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (mostrarClave) "Ocultar contraseña" else "Mostrar contraseña"
                            )
                        }
                    },
                    singleLine = true,
                    visualTransformation = if (mostrarClave) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                )

                TextButton(
                    onClick = onOlvideClave,
                    enabled = uiState !is UiState.Loading,
                    modifier = Modifier
                        .align(Alignment.End)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("¿Olvidaste tu contraseña?")
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Mensajes de Error / Loading
                when (uiState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(36.dp),
                            color = PrimaryBlue
                        )
                    }

                    is UiState.Error -> {
                        Text(
                            text = uiState.mensaje,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    else -> {
                        // Si se ve el Login es porque no hay sesión guardada: sin internet no se puede
                        // entrar, así que se avisa antes de que el inspector intente.
                        if (sinConexion) {
                            Text(
                                text = MENSAJE_PRIMER_INGRESO_SIN_CONEXION,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

// PREVIEWS

@Preview(showBackground = true)
@Composable
fun LoginScreenEdicionPreview() {
    InspecTrackTheme {
        LoginContent(
            emailInput = "jperez@esetec.com.ar",
            claveInput = "1234",
            mostrarClave = false,
            uiState = UiState.Empty,
            sinConexion = false,
            onEmailChange = {},
            onClaveChange = {},
            onToggleMostrarClave = {},
            onIngresar = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun LoginScreenLoadingPreview() {
    InspecTrackTheme {
        LoginContent(
            emailInput = "jperez@esetec.com.ar",
            claveInput = "1234",
            mostrarClave = false,
            uiState = UiState.Loading,
            sinConexion = false,
            onEmailChange = {},
            onClaveChange = {},
            onToggleMostrarClave = {},
            onIngresar = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun LoginScreenErrorCredencialesPreview() {
    InspecTrackTheme {
        LoginContent(
            emailInput = "jperez@esetec.com.ar",
            claveInput = "0000",
            mostrarClave = false,
            uiState = UiState.Error("Email o contraseña incorrectos", ErrorTipo.GENERICO),
            sinConexion = false,
            onEmailChange = {},
            onClaveChange = {},
            onToggleMostrarClave = {},
            onIngresar = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun LoginScreenPrimerIngresoSinConexionPreview() {
    InspecTrackTheme {
        LoginContent(
            emailInput = "jperez@esetec.com.ar",
            claveInput = "1234",
            mostrarClave = false,
            uiState = UiState.Error(
                mensaje = MENSAJE_PRIMER_INGRESO_SIN_CONEXION,
                tipo = ErrorTipo.PRIMER_INGRESO_SIN_CONEXION
            ),
            sinConexion = true,
            onEmailChange = {},
            onClaveChange = {},
            onToggleMostrarClave = {},
            onIngresar = {}
        )
    }
}
