package com.example.scpd_tracker.model

/** The two roles that use the Android app. The s-CPD office (admin) works in the backend console only. */
enum class AccountRole(val label: String) {
    Student("Student"),
    Committee("Club Committee"),
}

/**
 * One university account. A student who also sits on a club committee has a [studentId] and [clubIds],
 * so the same email signs in to either side; the role picked on the sign-in screen decides which.
 */
data class UserProfile(
    val uid: String,
    val displayName: String,
    val email: String,
    val role: AccountRole,
    val studentId: String? = null,
    /** Clubs a committee account manages. Empty for students. */
    val clubIds: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    /** False until the student has been through "Make it yours" once. */
    val hasChosenInterests: Boolean = false,
    /** The committee seat behind each entry of [clubIds], read from clubs/{clubId}/members/{uid}. */
    val memberships: List<ClubMembership> = emptyList(),
) {
    fun canUse(requestedRole: AccountRole): Boolean = when (requestedRole) {
        AccountRole.Student -> studentId != null
        AccountRole.Committee -> clubIds.isNotEmpty()
    }

    /** The club the committee side works on: the first one the office linked. */
    val primaryMembership: ClubMembership? get() = memberships.firstOrNull { it.clubId == clubIds.firstOrNull() } ?: memberships.firstOrNull()
}

/** What the committee can do in the app; mirrors the `role` field the Firestore rules check. */
enum class CommitteeAccess(val label: String) {
    Owner("Club lead"),
    Committee("Committee member"),
    Scanner("Check-in crew"),
    ;

    companion object {
        fun from(value: String?): CommitteeAccess = entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: Committee
    }
}

/** One club a student helps run. [position] is the title the office records, for example "Vice President". */
data class ClubMembership(val clubId: String, val clubName: String, val position: String, val access: CommitteeAccess)

sealed interface SignInResult {
    data class Success(val user: UserProfile) : SignInResult
    data object InvalidCredentials : SignInResult
    /** The account exists but its role is not the one picked on the role screen. */
    data object RoleNotAllowed : SignInResult
    data object Offline : SignInResult
}
