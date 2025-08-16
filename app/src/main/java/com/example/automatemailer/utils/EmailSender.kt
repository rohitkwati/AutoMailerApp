// Enhanced EmailSender.kt with PDF attachment support
package com.example.automatemailer.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.*
import javax.mail.*
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage
import javax.mail.internet.MimeMultipart
import javax.mail.internet.MimeBodyPart
import javax.activation.DataHandler
import javax.activation.FileDataSource

object EmailSender {

    private const val TAG = "EmailSender"

    /**
     * Sends email using Android Intent with PDF attachment
     */
    fun sendEmailViaIntent(
        context: Context,
        recipientEmail: String,
        subject: String,
        body: String,
        pdfUri: Uri? = null,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        try {
            Log.d(TAG, "Attempting to send email via Intent to: $recipientEmail")

            val emailIntent = Intent(Intent.ACTION_SEND).apply {
                type = if (pdfUri != null) "application/pdf" else "text/plain"
                putExtra(Intent.EXTRA_EMAIL, arrayOf(recipientEmail))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)

                // Add PDF attachment if provided
                pdfUri?.let { uri ->
                    putExtra(Intent.EXTRA_STREAM, uri)
                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                    Log.d(TAG, "Added PDF attachment: $uri")
                }
            }

            // Check if there's an email app available
            if (emailIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(Intent.createChooser(emailIntent, "Send Email"))
                onSuccess()
            } else {
                onError("No email app found on this device")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error opening email app", e)
            onError("Error opening email app: ${e.message}")
        }
    }

    /**
     * Sends email directly using JavaMail API with PDF attachment
     */
    suspend fun sendEmailDirectly(
        context: Context,
        recipientEmail: String,
        subject: String,
        body: String,
        senderEmail: String,
        senderPassword: String,
        senderName: String = "",
        smtpHost: String = "smtp.gmail.com",
        smtpPort: Int = 587,
        pdfUri: Uri? = null,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting direct email send with attachment: ${pdfUri != null}")
            Log.d(TAG, "Recipient: $recipientEmail")
            Log.d(TAG, "Sender: $senderEmail")
            Log.d(TAG, "SMTP Host: $smtpHost:$smtpPort")

            // Validate inputs
            if (!isValidEmail(recipientEmail)) {
                withContext(Dispatchers.Main) {
                    onError("Invalid recipient email address: $recipientEmail")
                }
                return@withContext
            }

            if (!isValidEmail(senderEmail)) {
                withContext(Dispatchers.Main) {
                    onError("Invalid sender email address: $senderEmail")
                }
                return@withContext
            }

            if (senderPassword.isBlank()) {
                withContext(Dispatchers.Main) {
                    onError("Sender password cannot be empty")
                }
                return@withContext
            }

            // Configure mail server properties
            val properties = Properties().apply {
                put("mail.smtp.host", smtpHost)
                put("mail.smtp.port", smtpPort.toString())
                put("mail.smtp.auth", "true")
                put("mail.smtp.starttls.enable", "true")
                put("mail.smtp.starttls.required", "true")
                put("mail.smtp.ssl.protocols", "TLSv1.2")
                put("mail.smtp.ssl.trust", smtpHost)
                put("mail.smtp.ssl.checkserveridentity", "true")
                put("mail.smtp.connectiontimeout", "10000")
                put("mail.smtp.timeout", "10000")
                put("mail.smtp.writetimeout", "10000")
                put("mail.debug", "true")
            }

            Log.d(TAG, "SMTP Properties configured")

            // Create authenticator
            val authenticator = object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    Log.d(TAG, "Authenticating with email: $senderEmail")
                    return PasswordAuthentication(senderEmail, senderPassword)
                }
            }

            // Create session
            val session = Session.getInstance(properties, authenticator)
            session.debug = true

            Log.d(TAG, "Session created, creating message...")

            // Create message
            val message = MimeMessage(session).apply {
                setFrom(InternetAddress(senderEmail, senderName.ifBlank { senderEmail }))
                setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail))
                setSubject(subject, "UTF-8")
                sentDate = Date()
                setHeader("X-Priority", "3")
                setHeader("X-Mailer", "Automate Mailer App")
            }

            // Create multipart content for text and attachment
            val multipart = MimeMultipart()

            // Add text part
            val textPart = MimeBodyPart().apply {
                setText(body, "UTF-8")
            }
            multipart.addBodyPart(textPart)

            // Add PDF attachment if provided
            pdfUri?.let { uri ->
                try {
                    Log.d(TAG, "Processing PDF attachment: $uri")

                    // Convert URI to file for JavaMail
                    val attachmentFile = createTempFileFromUri(context, uri)

                    if (attachmentFile != null && attachmentFile.exists()) {
                        val attachmentPart = MimeBodyPart().apply {
                            dataHandler = DataHandler(FileDataSource(attachmentFile))
                            fileName = getFileNameFromUri(context, uri) ?: "attachment.pdf"
                        }
                        multipart.addBodyPart(attachmentPart)
                        Log.d(TAG, "PDF attachment added successfully")
                    } else {
                        Log.w(TAG, "Could not process PDF attachment")
                        withContext(Dispatchers.Main) {
                            onError("Could not process PDF attachment")
                        }
                        return@withContext
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error processing PDF attachment", e)
                    withContext(Dispatchers.Main) {
                        onError("Error processing PDF attachment: ${e.message}")
                    }
                    return@withContext
                }
            }

            // Set content
            message.setContent(multipart)

            Log.d(TAG, "Message created, attempting to send...")

            // Send message
            Transport.send(message)

            Log.d(TAG, "Email sent successfully!")

            withContext(Dispatchers.Main) {
                onSuccess()
            }

        } catch (e: AuthenticationFailedException) {
            Log.e(TAG, "Authentication failed", e)
            withContext(Dispatchers.Main) {
                onError(buildAuthenticationErrorMessage(senderEmail, e))
            }
        } catch (e: MessagingException) {
            Log.e(TAG, "Messaging exception", e)
            withContext(Dispatchers.Main) {
                onError(buildMessagingErrorMessage(e))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error", e)
            withContext(Dispatchers.Main) {
                onError("Unexpected error: ${e.message}")
            }
        }
    }

    /**
     * Creates a temporary file from URI for JavaMail attachment
     */
    private suspend fun createTempFileFromUri(context: Context, uri: Uri): File? = withContext(Dispatchers.IO) {
        try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            if (inputStream != null) {
                // Create temp file in cache directory
                val tempFile = File(context.cacheDir, "temp_attachment_${System.currentTimeMillis()}.pdf")
                val outputStream = FileOutputStream(tempFile)

                inputStream.copyTo(outputStream)
                inputStream.close()
                outputStream.close()

                Log.d(TAG, "Temp file created: ${tempFile.absolutePath}")
                tempFile
            } else {
                Log.e(TAG, "Could not open input stream for URI: $uri")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error creating temp file from URI", e)
            null
        }
    }

    /**
     * Gets file name from URI
     */
    private fun getFileNameFromUri(context: Context, uri: Uri): String? {
        var fileName: String? = null

        // Try to get filename from content resolver
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1 && cursor.moveToFirst()) {
                fileName = cursor.getString(nameIndex)
            }
        }

        // Fallback to last path segment
        if (fileName == null) {
            fileName = uri.lastPathSegment
        }

        // Ensure it has .pdf extension
        if (fileName != null && !fileName!!.endsWith(".pdf", ignoreCase = true)) {
            fileName += ".pdf"
        }

        return fileName
    }

    /**
     * Build detailed authentication error message
     */
    private fun buildAuthenticationErrorMessage(senderEmail: String, e: AuthenticationFailedException): String {
        return when {
            senderEmail.contains("@gmail.com", ignoreCase = true) -> {
                "Gmail Authentication Failed!\n\n" +
                        "Solutions:\n" +
                        "1. Use App Password instead of regular password\n" +
                        "2. Enable 2-Factor Authentication first\n" +
                        "3. Go to Google Account → Security → App Passwords\n" +
                        "4. Generate new App Password for 'Mail'\n\n" +
                        "Error: ${e.message}"
            }
            senderEmail.contains("@outlook.com", ignoreCase = true) ||
                    senderEmail.contains("@hotmail.com", ignoreCase = true) -> {
                "Outlook Authentication Failed!\n\n" +
                        "Solutions:\n" +
                        "1. Enable 2-Factor Authentication\n" +
                        "2. Generate App Password\n" +
                        "3. Use App Password instead of regular password\n\n" +
                        "Error: ${e.message}"
            }
            else -> {
                "Authentication Failed!\n\n" +
                        "Please check:\n" +
                        "1. Email address is correct\n" +
                        "2. Password is correct\n" +
                        "3. Account allows SMTP access\n" +
                        "4. Use App Password if 2FA is enabled\n\n" +
                        "Error: ${e.message}"
            }
        }
    }

    /**
     * Build detailed messaging error message
     */
    private fun buildMessagingErrorMessage(e: MessagingException): String {
        return when {
            e.message?.contains("550", ignoreCase = true) == true -> {
                "Email rejected by server (550 error).\n\n" +
                        "Possible causes:\n" +
                        "• Recipient email doesn't exist\n" +
                        "• Sender reputation issues\n" +
                        "• Content blocked as spam\n\n" +
                        "Error: ${e.message}"
            }
            e.message?.contains("553", ignoreCase = true) == true -> {
                "Email rejected (553 error).\n\n" +
                        "Possible causes:\n" +
                        "• Invalid recipient address\n" +
                        "• Mailbox full\n" +
                        "• Domain doesn't accept mail\n\n" +
                        "Error: ${e.message}"
            }
            e.message?.contains("connection", ignoreCase = true) == true -> {
                "Connection failed.\n\n" +
                        "Please check:\n" +
                        "• Internet connection\n" +
                        "• SMTP server settings\n" +
                        "• Firewall/proxy settings\n\n" +
                        "Error: ${e.message}"
            }
            else -> {
                "Email sending failed.\n\n" +
                        "Error: ${e.message}\n\n" +
                        "Please check all settings and try again."
            }
        }
    }

    /**
     * Enhanced email validation
     */
    fun isValidEmail(email: String): Boolean {
        if (email.isBlank()) return false

        val pattern = android.util.Patterns.EMAIL_ADDRESS
        val isValidPattern = pattern.matcher(email).matches()

        val hasValidDomain = email.contains(".") &&
                email.substringAfter("@").contains(".") &&
                !email.endsWith(".") &&
                !email.startsWith(".")

        Log.d(TAG, "Email validation for '$email': pattern=$isValidPattern, domain=$hasValidDomain")

        return isValidPattern && hasValidDomain
    }

    /**
     * Gets SMTP settings for common email providers
     */
    fun getSmtpSettings(email: String): Pair<String, Int> {
        val settings = when {
            email.contains("@gmail.com", ignoreCase = true) ->
                Pair("smtp.gmail.com", 587)
            email.contains("@outlook.com", ignoreCase = true) ||
                    email.contains("@hotmail.com", ignoreCase = true) ||
                    email.contains("@live.com", ignoreCase = true) ->
                Pair("smtp-mail.outlook.com", 587)
            email.contains("@yahoo.com", ignoreCase = true) ->
                Pair("smtp.mail.yahoo.com", 587)
            email.contains("@icloud.com", ignoreCase = true) ||
                    email.contains("@me.com", ignoreCase = true) ->
                Pair("smtp.mail.me.com", 587)
            email.contains("@aol.com", ignoreCase = true) ->
                Pair("smtp.aol.com", 587)
            else -> Pair("smtp.gmail.com", 587)
        }

        Log.d(TAG, "SMTP settings for $email: ${settings.first}:${settings.second}")
        return settings
    }

    /**
     * Test SMTP connection without sending email
     */
    suspend fun testSmtpConnection(
        senderEmail: String,
        senderPassword: String,
        smtpHost: String = "",
        smtpPort: Int = 0,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        try {
            val (host, port) = if (smtpHost.isBlank() || smtpPort == 0) {
                getSmtpSettings(senderEmail)
            } else {
                Pair(smtpHost, smtpPort)
            }

            val properties = Properties().apply {
                put("mail.smtp.host", host)
                put("mail.smtp.port", port.toString())
                put("mail.smtp.auth", "true")
                put("mail.smtp.starttls.enable", "true")
                put("mail.smtp.connectiontimeout", "5000")
                put("mail.smtp.timeout", "5000")
            }

            val session = Session.getInstance(properties, object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(senderEmail, senderPassword)
                }
            })

            val transport = session.getTransport("smtp")
            transport.connect()
            transport.close()

            withContext(Dispatchers.Main) {
                onSuccess()
            }

        } catch (e: Exception) {
            Log.e(TAG, "SMTP connection test failed", e)
            withContext(Dispatchers.Main) {
                onError("Connection test failed: ${e.message}")
            }
        }
    }
}