// SendEmailScreen.kt - Updated with PDF attachment display
package com.example.automatemailer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.automatemailer.utils.SendingMethod

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendEmailScreen(
    templateId: Int,
    onNavigateBack: () -> Unit,
    viewModel: SendEmailViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    // Load template when screen opens
    LaunchedEffect(templateId) {
        viewModel.loadTemplate(templateId)
    }

    // Handle navigation events
    LaunchedEffect(uiState.navigateBack) {
        if (uiState.navigateBack) {
            onNavigateBack()
        }
    }

    // Show toast messages
    uiState.message?.let { message ->
        LaunchedEffect(message) {
            // Show toast here if needed
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Send Email",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Preview Button
                    IconButton(onClick = { viewModel.togglePreview() }) {
                        Icon(Icons.Default.Preview, contentDescription = "Preview")
                    }

                    // Config Button (for direct sending)
                    if (uiState.sendingMethod == SendingMethod.DIRECT) {
                        IconButton(onClick = { viewModel.toggleEmailConfig() }) {
                            Icon(Icons.Default.Settings, contentDescription = "Email Config")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Template Info Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Using Template: ${uiState.templateName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Original Subject: ${uiState.originalSubject}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // NEW: PDF Attachment Info Card
                if (uiState.hasPdfAttachment) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AttachFile,
                                contentDescription = "PDF Attachment",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "PDF Attachment Included",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Your profile PDF will be attached to this email",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Confirmed",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                } else {
                    // Show info that no PDF is attached
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Info",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "No PDF attachment - Update your profile to add one",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Sending Method Selection
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Choose Sending Method",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SendingMethod.values().forEach { method ->
                                FilterChip(
                                    selected = uiState.sendingMethod == method,
                                    onClick = { viewModel.updateSendingMethod(method) },
                                    label = { Text(method.displayName) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Method description
                        Text(
                            text = uiState.sendingMethod.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Email Configuration (for direct sending)
                if (uiState.sendingMethod == SendingMethod.DIRECT && uiState.showEmailConfig) {
                    EmailConfigCard(
                        emailConfig = uiState.emailConfig,
                        configError = uiState.configError,
                        onEmailChange = { viewModel.updateEmailConfig(senderEmail = it) },
                        onPasswordChange = { viewModel.updateEmailConfig(senderPassword = it) },
                        onNameChange = { viewModel.updateEmailConfig(senderName = it) },
                        onClearError = { viewModel.clearConfigError() }
                    )
                }

                // Recipient Email
                OutlinedTextField(
                    value = uiState.recipientEmail,
                    onValueChange = viewModel::updateRecipientEmail,
                    label = { Text("Recipient Email") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = uiState.recipientEmailError != null,
                    supportingText = uiState.recipientEmailError?.let { { Text(it) } },
                    placeholder = { Text("example@email.com") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) }
                )

                // Placeholder Values Section
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Customize Template Values",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        // Recipient Name
                        OutlinedTextField(
                            value = uiState.recipientName,
                            onValueChange = viewModel::updateRecipientName,
                            label = { Text("Recipient Name") },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("John Doe") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) }
                        )

                        // Sender Name
                        OutlinedTextField(
                            value = uiState.senderName,
                            onValueChange = viewModel::updateSenderName,
                            label = { Text("Your Name") },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Your Name") },
                            leadingIcon = { Icon(Icons.Default.AccountCircle, contentDescription = null) }
                        )

                        // Custom Variables (if any found in template)
                        uiState.customVariables.forEach { variable ->
                            OutlinedTextField(
                                value = uiState.customValues[variable] ?: "",
                                onValueChange = { value ->
                                    viewModel.updateCustomValue(variable, value)
                                },
                                label = { Text(variable.replace("{", "").replace("}", "")) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Enter value for $variable") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) }
                            )
                        }
                    }
                }

                // Preview Section (when enabled)
                if (uiState.showPreview) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Preview, contentDescription = null)
                                Text(
                                    text = "Email Preview",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Preview Subject
                            Text(
                                text = "Subject:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = uiState.previewSubject,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            HorizontalDivider()

                            // Preview Body
                            Text(
                                text = "Body:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = uiState.previewBody,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            // NEW: Show attachment info in preview
                            if (uiState.hasPdfAttachment) {
                                HorizontalDivider()

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AttachFile,
                                        contentDescription = "Attachment",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "PDF attachment will be included",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Send Button
                Button(
                    onClick = { viewModel.sendEmail(context) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isSending && uiState.recipientEmail.isNotBlank()
                ) {
                    if (uiState.isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = if (uiState.sendingMethod == SendingMethod.INTENT)
                                Icons.Default.OpenInNew else Icons.Default.Send,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    // NEW: Update button text to show attachment status
                    Text(
                        if (uiState.isSending) "Sending..."
                        else if (uiState.sendingMethod == SendingMethod.INTENT) {
                            if (uiState.hasPdfAttachment) "Open Email App (with PDF)" else "Open Email App"
                        }
                        else {
                            if (uiState.hasPdfAttachment) "Send Email with PDF" else "Send Email Directly"
                        }
                    )
                }

                // Success/Error Message
                uiState.message?.let { message ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (uiState.isError) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.isError) Icons.Default.Error else Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (uiState.isError)
                                    MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Help Card for Direct Sending
                if (uiState.sendingMethod == SendingMethod.DIRECT) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null)
                                Text(
                                    text = "Direct Sending Tips",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = "• For Gmail: Use App Password instead of regular password",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "• Enable 2-Factor Authentication first, then generate App Password",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "• SMTP settings are auto-detected based on your email provider",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            // NEW: Add info about PDF attachments
                            if (uiState.hasPdfAttachment) {
                                Text(
                                    text = "• Your PDF attachment will be included automatically",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmailConfigCard(
    emailConfig: com.example.automatemailer.data.model.EmailConfig,
    configError: String?,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onClearError: () -> Unit
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Settings, contentDescription = null)
                Text(
                    text = "Email Configuration",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Error message
            configError?.let { error ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Error,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearError) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss")
                        }
                    }
                }
            }

            // Sender Email
            OutlinedTextField(
                value = emailConfig.senderEmail,
                onValueChange = onEmailChange,
                label = { Text("Your Email Address") },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("your.email@gmail.com") },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) }
            )

            // Sender Password/App Password
            OutlinedTextField(
                value = emailConfig.senderPassword,
                onValueChange = onPasswordChange,
                label = { Text("App Password") },
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password"
                        )
                    }
                }
            )

            // Sender Name (Optional)
            OutlinedTextField(
                value = emailConfig.senderName,
                onValueChange = onNameChange,
                label = { Text("Display Name (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Your Name") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) }
            )

            // SMTP Info Display
            if (emailConfig.senderEmail.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "SMTP: ${emailConfig.smtpHost}:${emailConfig.smtpPort}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (emailConfig.isValid()) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Configured",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}