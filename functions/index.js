const functions = require("firebase-functions");
const admin = require("firebase-admin");
const nodemailer = require("nodemailer");
const axios = require("axios");

admin.initializeApp();

/**
 * Cloud Function to send SMS via Semaphore API.
 * Triggered via HTTPS Callable from the Android app.
 *
 * Required Environment Variables:
 * semaphore.apikey="your-semaphore-api-key"
 */
exports.sendSms = functions.https.onCall(async (data, context) => {
    if (!context.auth) {
        throw new functions.https.HttpsError("unauthenticated", "Authentication required.");
    }

    const { number, message, senderName } = data;
    const apiKey = functions.config().semaphore.apikey;

    if (!apiKey) {
        throw new functions.https.HttpsError("failed-precondition", "Semaphore API key not configured.");
    }

    try {
        const response = await axios.post("https://api.semaphore.co/api/v4/messages", {
            apikey: apiKey,
            number: number,
            message: message,
            sendername: senderName || undefined
        });
        return response.data;
    } catch (error) {
        console.error("SMS Error:", error.response ? error.response.data : error.message);
        throw new functions.https.HttpsError("internal", "Failed to send SMS.");
    }
});

/**
 * Cloud Function to send payment confirmation emails.
 */
exports.sendPaymentEmail = functions.https.onCall(async (data, context) => {
    // ... existing implementation remains mostly the same, but let's keep it consistent
    if (!context.auth) {
        throw new functions.https.HttpsError("unauthenticated", "Authentication required.");
    }

    const { recipientEmail, patientName, treatmentName, paymentAmount, totalPaid, remainingBalance, paymentMethod, date } = data;

    const emailConfig = functions.config().email;
    const transporter = nodemailer.createTransport({
        service: emailConfig.service || undefined,
        host: emailConfig.host || "smtp.gmail.com",
        port: 465,
        secure: true,
        auth: { user: emailConfig.user, pass: emailConfig.pass },
    });

    const mailOptions = {
        from: `"Avenido Dental Clinic" <${emailConfig.user}>`,
        to: recipientEmail,
        subject: "Payment Confirmation - Avenido Dental Clinic",
        text: `Hello ${patientName},\n\nThank you for your payment at Avenido Dental Clinic.\n\nPayment Details:\nTreatment: ${treatmentName}\nPayment Received: ₱${paymentAmount}\nTotal Paid: ₱${totalPaid}\nRemaining Balance: ₱${remainingBalance}\nPayment Method: ${paymentMethod}\nDate: ${date}\n\nThank you for choosing Avenido Dental Clinic.`,
    };

    try {
        await transporter.sendMail(mailOptions);
        return { success: true };
    } catch (error) {
        console.error("Email Error:", error);
        throw new functions.https.HttpsError("internal", "Failed to send email.");
    }
});

/**
 * Cloud Function to send welcome emails.
 */
exports.sendWelcomeEmail = functions.https.onCall(async (data, context) => {
    if (!context.auth) {
        throw new functions.https.HttpsError("unauthenticated", "Authentication required.");
    }

    const { recipientEmail, patientName, clinicName, clinicAddress, clinicContact } = data;

    const emailConfig = functions.config().email;
    const transporter = nodemailer.createTransport({
        service: emailConfig.service || undefined,
        host: emailConfig.host || "smtp.gmail.com",
        port: 465,
        secure: true,
        auth: { user: emailConfig.user, pass: emailConfig.pass },
    });

    const mailOptions = {
        from: `"${clinicName}" <${emailConfig.user}>`,
        to: recipientEmail,
        subject: `Welcome to ${clinicName}!`,
        text: `Dear ${patientName},\n\nWelcome to ${clinicName}!\n\nThank you for choosing our clinic. We are happy to have you as one of our patients.\n\nIf you have any questions, concerns, or would like to schedule a visit, please feel free to contact us.\n\nClinic: ${clinicName}\nAddress: ${clinicAddress}\nContact: ${clinicContact}\n\nWe look forward to taking care of your smile!\n\nBest regards,\n${clinicName}`,
    };

    try {
        await transporter.sendMail(mailOptions);
        return { success: true };
    } catch (error) {
        console.error("Welcome Email Error:", error);
        throw new functions.https.HttpsError("internal", "Failed to send welcome email.");
    }
});
