package com.example.consenzy.journeys

import `in`.onfinance.consent.core.ConsentSession
import `in`.onfinance.consent.core.DataRequest
import `in`.onfinance.consent.core.DataRequestDetails
import `in`.onfinance.consent.core.RequestStatus
import `in`.onfinance.consent.core.RequestType

/**
 * Data Principal rights requests (the Privacy centre's "Your rights" and "My requests"). `DataRequestDetails` applies
 * the server's limits in its constructors (bad input fails early with IllegalArgumentException), and every filing
 * carries an automatic Idempotency-Key. Requests filed through the SDK are recorded with channel `app`.
 */
object RightsRequests {
    /** s.11: a summary of my personal data. */
    suspend fun fileAccess(session: ConsentSession, note: String?): DataRequest =
        session.fileDataRequest(DataRequestDetails.Access(note = note.orNullIfBlank()))

    /** s.12(1): correct one field. `Correction` also covers COMPLETION and UPDATING, so the type is passed explicitly. */
    suspend fun fileCorrection(session: ConsentSession, field: String, value: String, note: String?): DataRequest =
        session.fileDataRequest(
            RequestType.CORRECTION,
            DataRequestDetails.Correction.of(mapOf(field.trim() to value), note = note.orNullIfBlank()),
        )

    /** s.12(3): erase my data. */
    suspend fun fileErasure(session: ConsentSession, reason: String?): DataRequest =
        session.fileDataRequest(DataRequestDetails.Erasure(reason = reason.orNullIfBlank()))

    /** s.13: a grievance, optionally about one of my earlier requests. */
    suspend fun fileGrievance(session: ConsentSession, description: String, relatedRequestId: String?): DataRequest =
        session.fileDataRequest(DataRequestDetails.Grievance(description, relatedRequestId = relatedRequestId))

    /** s.14: nominate someone to exercise my rights on death or incapacity (an email or an E.164 phone is required). */
    suspend fun fileNomination(session: ConsentSession, name: String, relationship: String, phone: String?, email: String?): DataRequest =
        session.fileDataRequest(
            DataRequestDetails.Nomination(
                nomineeName = name,
                relationship = relationship,
                nomineeEmail = email.orNullIfBlank(),
                nomineePhone = normalisePhone(phone),
            ),
        )

    /**
     * `GET /v1/me/data-requests`, newest first: every request of this customer, including ones your backend recorded
     * from WhatsApp, email, a branch and so on (`channel`, `channelReference`).
     */
    suspend fun history(session: ConsentSession): List<DataRequest> = session.listDataRequests()

    /** e.g. "erasure · in_progress · whatsapp · 2026-11-22T…" */
    fun summary(r: DataRequest): String =
        listOfNotNull(r.requestType.wire, r.status.wire, r.channel, r.dueAt).joinToString(" · ")

    /** The five rights rows of the Privacy centre, in order. */
    enum class Right(val title: String, val type: RequestType, val testTag: String) {
        ACCESS("Get a copy of my data", RequestType.ACCESS, "rights-row-access"),
        CORRECTION("Correct my details", RequestType.CORRECTION, "rights-row-correction"),
        ERASURE("Erase my data", RequestType.ERASURE, "rights-row-erasure"),
        GRIEVANCE("Raise a grievance", RequestType.GRIEVANCE, "rights-row-grievance"),
        NOMINATION("Nominate someone", RequestType.NOMINATION, "rights-row-nomination"),
    }

    /** What the customer typed into one rights form. */
    data class Form(
        val right: Right,
        val note: String = "",
        val fieldName: String = "",
        val value: String = "",
        val nomineeName: String = "",
        val relationship: String = "",
        val phone: String = "",
        val email: String = "",
    ) {
        /** Why the form cannot be sent yet, or null when every required field is filled. */
        val missing: String?
            get() = when (right) {
                Right.CORRECTION -> when {
                    fieldName.isBlank() || value.isBlank() -> "Enter the detail to correct and its new value."
                    fieldKey(fieldName) == null -> "Name the detail with letters and numbers, e.g. Address."
                    else -> null
                }
                Right.GRIEVANCE -> if (note.isBlank()) "Tell us what went wrong." else null
                Right.NOMINATION -> when {
                    nomineeName.isBlank() || relationship.isBlank() -> "Enter your nominee's name and relationship."
                    phone.isBlank() && email.isBlank() -> "Add a mobile number or an email for your nominee."
                    else -> null
                }
                Right.ACCESS, Right.ERASURE -> null
            }
    }

    /** Files [form] with the SDK call for its right. */
    suspend fun file(session: ConsentSession, form: Form): DataRequest = when (form.right) {
        Right.ACCESS -> fileAccess(session, form.note)
        Right.CORRECTION -> fileCorrection(session, fieldKey(form.fieldName) ?: form.fieldName, form.value.trim(), note = null)
        Right.ERASURE -> fileErasure(session, form.note)
        Right.GRIEVANCE -> fileGrievance(session, form.note.trim(), relatedRequestId = null)
        Right.NOMINATION -> fileNomination(session, form.nomineeName.trim(), form.relationship.trim(), form.phone, form.email)
    }

    /** "Address line 1" → "address_line_1" (the SDK wants lower snake_case field names); null when nothing is left. */
    fun fieldKey(input: String): String? {
        val key = input.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        if (key.isEmpty()) return null
        return (if (key.first().isLetter()) key else "field_$key").take(64)
    }

    /** Indian mobile numbers to E.164: "98123 45678" → "+919812345678". Anything else is passed through trimmed. */
    fun normalisePhone(input: String?): String? {
        val raw = input?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val digits = raw.filter { it.isDigit() }
        return when {
            raw.startsWith("+") -> "+$digits"
            digits.length == 10 -> "+91$digits"
            digits.length == 11 && digits.startsWith("0") -> "+91${digits.drop(1)}"
            digits.length == 12 && digits.startsWith("91") -> "+$digits"
            else -> raw
        }
    }

    /** How a request status is shown: the pill colours. */
    enum class Tone { NEUTRAL, WARNING, SUCCESS, DANGER }

    fun statusLabel(status: RequestStatus): String = when (status) {
        RequestStatus.RECEIVED -> "Received"
        RequestStatus.IN_PROGRESS -> "In progress"
        RequestStatus.AWAITING_PRINCIPAL -> "Awaiting you"
        RequestStatus.COMPLETED -> "Completed"
        RequestStatus.REJECTED -> "Rejected"
        RequestStatus.WITHDRAWN -> "Withdrawn"
        RequestStatus.UNKNOWN -> "Pending"
    }

    fun statusTone(status: RequestStatus): Tone = when (status) {
        RequestStatus.RECEIVED, RequestStatus.UNKNOWN -> Tone.NEUTRAL
        RequestStatus.IN_PROGRESS, RequestStatus.AWAITING_PRINCIPAL -> Tone.WARNING
        RequestStatus.COMPLETED -> Tone.SUCCESS
        RequestStatus.REJECTED, RequestStatus.WITHDRAWN -> Tone.DANGER
    }

    fun typeLabel(type: RequestType): String = when (type) {
        RequestType.ACCESS -> "Copy of my data"
        RequestType.CORRECTION -> "Correction"
        RequestType.COMPLETION -> "Completion"
        RequestType.UPDATING -> "Update"
        RequestType.ERASURE -> "Erasure"
        RequestType.GRIEVANCE -> "Grievance"
        RequestType.NOMINATION -> "Nomination"
        RequestType.UNKNOWN -> "Request"
    }

    /** "app", "WhatsApp", "email", "branch"… for `via <channel>`. */
    fun channelLabel(channel: String?): String = when (val c = channel?.trim()?.lowercase()) {
        null, "" -> "app"
        "app", "mobile_app" -> "app"
        "whatsapp" -> "WhatsApp"
        "sms" -> "SMS"
        else -> c.replace('_', ' ')
    }

    private fun String?.orNullIfBlank(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}
