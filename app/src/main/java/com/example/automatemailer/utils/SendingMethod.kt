package com.example.automatemailer.utils

enum class SendingMethod(val displayName: String, val description: String) {
    INTENT("Review in Email App", "Opens your default email app to review and send"),
    DIRECT("Send Directly", "Sends email automatically using your configured account")
}