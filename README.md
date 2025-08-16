# 📧 AutoMate Mailer

A modern Android email automation app that simplifies creating and sending personalized emails with templates and PDF attachments.

## ✨ Project Highlights

- **Template-Based Email System**: Create reusable email templates with dynamic placeholders
- **PDF Attachment Support**: Automatically attach PDFs from user profiles
- **Dual Sending Options**: Email app integration or direct SMTP sending
- **Smart Personalization**: Dynamic variables like `{recipient_name}`, `{current_date}`, custom fields
- **Secure User Profiles**: Individual user accounts with session management
- **Modern Material Design**: Clean UI with Jetpack Compose

## 🛠️ Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose with Material 3
- **Architecture**: MVVM + Repository Pattern
- **Database**: Room (SQLite)
- **DI**: Hilt
- **Navigation**: Navigation Compose
- **Async**: Coroutines & Flow

## 🔄 How It Works

1. **Setup Profile**: Create account with email credentials and optional PDF attachment
2. **Create Templates**: Build reusable email templates with placeholders (`{recipient_name}`, `{company_name}`, etc.)
3. **Personalize & Send**: Fill in recipient details, preview personalized content, and send via:
   - **Email App**: Opens default email client with pre-filled content
   - **Direct SMTP**: Sends immediately using configured email credentials (supports Gmail App Passwords)

Perfect for job applications, business outreach, or any repetitive email communication needs.
