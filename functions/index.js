const functions = require("firebase-functions");
const admin = require("firebase-admin");
const nodemailer = require("nodemailer");

admin.initializeApp();

const VALID_CLINIC_ROLES = new Set(["ADMIN", "DENTIST", "STAFF", "RECEPTIONIST"]);

/**
 * Verify that the caller is an authenticated and active clinic staff/admin account.
 */
async function requireActiveClinicUser(context) {
    if (!context.auth || !context.auth.uid) {
        throw new functions.https.HttpsError("unauthenticated", "Authentication required.");
    }
    const userSnap = await admin.firestore().collection("users").doc(context.auth.uid).get();
    if (!userSnap.exists) {
        throw new functions.https.HttpsError("permission-denied", "Clinic user profile not found.");
    }
    const userData = userSnap.data() || {};
    if (userData.isActive !== true) {
        throw new functions.https.HttpsError("permission-denied", "This clinic account has been deactivated.");
    }
    if (!VALID_CLINIC_ROLES.has(userData.role)) {
        throw new functions.https.HttpsError("permission-denied", "Authorized clinic role required.");
    }
    return userData;
}

function createMailTransporter() {
    const emailConfig = (functions.config && functions.config().email) || {};
    if (!emailConfig.user || !emailConfig.pass) {
        throw new functions.https.HttpsError("failed-precondition", "Email credentials are not configured.");
    }
    return {
        emailConfig,
        transporter: nodemailer.createTransport({
            service: emailConfig.service || undefined,
            host: emailConfig.host || "smtp.gmail.com",
            port: 465,
            secure: true,
            auth: { user: emailConfig.user, pass: emailConfig.pass },
        }),
    };
}

/**
 * Cloud Function to send payment confirmation emails.
 */
exports.sendPaymentEmail = functions.https.onCall(async (data, context) => {
    await requireActiveClinicUser(context);

    const { recipientEmail, patientName, treatmentName, paymentAmount, totalPaid, remainingBalance, paymentMethod, date } = data || {};
    if (!recipientEmail) {
        throw new functions.https.HttpsError("invalid-argument", "Recipient email is required.");
    }

    const { emailConfig, transporter } = createMailTransporter();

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
        console.error("Email Error:", error.message);
        throw new functions.https.HttpsError("internal", "Failed to send email.");
    }
});

/**
 * Cloud Function to send welcome emails.
 */
exports.sendWelcomeEmail = functions.https.onCall(async (data, context) => {
    await requireActiveClinicUser(context);

    const { recipientEmail, patientName, clinicName, clinicAddress, clinicContact } = data || {};
    if (!recipientEmail) {
        throw new functions.https.HttpsError("invalid-argument", "Recipient email is required.");
    }

    const { emailConfig, transporter } = createMailTransporter();

    const safeClinicName = clinicName || "Avenido Dental Clinic";
    const mailOptions = {
        from: `"${safeClinicName}" <${emailConfig.user}>`,
        to: recipientEmail,
        subject: `Welcome to ${safeClinicName}!`,
        text: `Dear ${patientName},\n\nWelcome to ${safeClinicName}!\n\nThank you for choosing our clinic. We are happy to have you as one of our patients.\n\nIf you have any questions, concerns, or would like to schedule a visit, please feel free to contact us.\n\nClinic: ${safeClinicName}\nAddress: ${clinicAddress}\nContact: ${clinicContact}\n\nWe look forward to taking care of your smile!\n\nBest regards,\n${safeClinicName}`,
    };

    try {
        await transporter.sendMail(mailOptions);
        return { success: true };
    } catch (error) {
        console.error("Welcome Email Error:", error.message);
        throw new functions.https.HttpsError("internal", "Failed to send welcome email.");
    }
});
