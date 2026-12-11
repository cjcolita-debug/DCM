# Billing and Payment System Implementation Plan

This plan outlines the steps to make the Billing module fully functional, ensuring data consistency across Firestore collections and providing a robust UI for staff to manage payments.

## User Review Required

> [!IMPORTANT]
> **Data Model Changes**: I will be updating `Invoice` and `Payment` models to include specific fields required for history and tracking (e.g., `treatmentId`, `recordedBy`, `paymentTime`). This may require updates to existing data in Firestore if you have any.

> [!WARNING]
> **Redundant Logic Removal**: I will remove manual balance updates in ViewModels in favor of the Firestore transactions already implemented in the Repository. This ensures that updates to the billing record, payment history, and patient balance are atomic and less prone to race conditions.

## Proposed Changes

### 1. Domain Layer (Models)
#### [MODIFY] [Invoice.kt](file:///Users/crisfeljhoncolita/AndroidStudioProjects/AvenidoDentalClinic/app/src/main/java/com/example/avenidodentalclinic/domain/model/Invoice.kt)
- Add `treatmentId: String`.

#### [MODIFY] [Payment.kt](file:///Users/crisfeljhoncolita/AndroidStudioProjects/AvenidoDentalClinic/app/src/main/java/com/example/avenidodentalclinic/domain/model/Payment.kt)
- Rename and add fields to match requirement #4:
    - `patientName: String`
    - `billingId: String` (mapped from `invoiceId`)
    - `treatmentId: String`
    - `treatmentName: String`
    - `paymentAmount: Double`
    - `paymentDate: String`
    - `paymentTime: String`
    - `paymentMethod: String`
    - `recordedBy: String`

### 2. Data Layer (Repository)
#### [MODIFY] [BillingRepositoryImpl.kt](file:///Users/crisfeljhoncolita/AndroidStudioProjects/AvenidoDentalClinic/app/src/main/java/com/example/avenidodentalclinic/data/repository/BillingRepositoryImpl.kt)
- Update `recordPayment` to use the new `Payment` fields.
- Ensure the transaction correctly updates the `Invoice` status and balance, and the `Patient` outstanding balance.

### 3. UI Layer (ViewModels)
#### [MODIFY] [BillingViewModel.kt](file:///Users/crisfeljhoncolita/AndroidStudioProjects/AvenidoDentalClinic/app/src/main/java/com/example/avenidodentalclinic/ui/billing/BillingViewModel.kt)
- Remove redundant patient balance update in `recordPayment` and `createInvoice` (transaction handles it).
- Inject `AuthRepository` to provide the current user's name for the `recordedBy` field.

#### [MODIFY] [PatientProfileViewModel.kt](file:///Users/crisfeljhoncolita/AndroidStudioProjects/AvenidoDentalClinic/app/src/main/java/com/example/avenidodentalclinic/ui/patient/PatientProfileViewModel.kt)
- Update `addTreatmentRecord` to pass `treatmentId` to the `Invoice`.
- Remove redundant patient balance update.

### 4. UI Layer (Screens & Dialogs)
#### [MODIFY] [RecordPaymentDialog.kt](file:///Users/crisfeljhoncolita/AndroidStudioProjects/AvenidoDentalClinic/app/src/main/java/com/example/avenidodentalclinic/ui/billing/RecordPaymentDialog.kt)
- Implement validation (no negatives, not greater than balance).
- Add a dropdown for `Payment Method` (Cash, GCash, Card, Bank Transfer).
- Add error messages for invalid input.
- Show a "Payment Successful" receipt after confirmation.

#### [MODIFY] [BillingScreen.kt](file:///Users/crisfeljhoncolita/AndroidStudioProjects/AvenidoDentalClinic/app/src/main/java/com/example/avenidodentalclinic/ui/billing/BillingScreen.kt)
- Update billing card to show the new status and formatted currency.
- Disable the "Pay" button if the balance is 0.

#### [MODIFY] [PatientProfileScreen.kt](file:///Users/crisfeljhoncolita/AndroidStudioProjects/AvenidoDentalClinic/app/src/main/java/com/example/avenidodentalclinic/ui/patient/PatientProfileScreen.kt)
- Ensure the Billing tab displays both the charges and the payment history for that specific patient.

## Verification Plan

### Automated Tests
- I will verify the transaction logic by reviewing the repository code.
- I will check the model mappings to ensure consistency.

### Manual Verification
1.  **Treatment to Billing**: Create a new treatment record and verify an invoice is generated and the patient balance increases.
2.  **Partial Payment**: Record a payment less than the balance. Verify:
    -   Billing record balance and status ("Partially Paid") update.
    -   Payment history record is created with correct details.
    -   Patient outstanding balance decreases.
3.  **Full Payment**: Record a second payment to clear the balance. Verify status becomes "Paid" and Pay button is disabled.
4.  **Validation**: Try entering a negative amount or an amount greater than the balance in the dialog; verify error messages appear and Confirm is disabled.
5.  **History**: Check the Patient Profile > Billing tab to see the full list of charges and payments.
