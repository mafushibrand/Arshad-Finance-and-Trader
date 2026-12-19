package com.example.business

import com.example.data.model.UserAccount

data class ClientProfileInput(
  val shop: String, val city: String, val name: String, val mobile: String, val email: String, val cnic: String
)

object ClientProfilePolicy {
  fun update(previous: UserAccount, input: ClientProfileInput): UserAccount? {
    val shop = input.shop.trim()
    if (shop.isEmpty()) return null
    val editable = previous.copy(shopName = shop, cityRegion = input.city.trim())
    if (previous.identityLocked) return editable
    val name = previous.ownerName.ifBlank { input.name.trim() }
    val mobile = previous.mobileNumber.ifBlank { input.mobile }.replace(Regex("[\\s()-]"), "")
    val email = previous.email.ifBlank { input.email.trim() }
    val cnic = input.cnic.replace(Regex("[\\s-]"), "")
    if (name.isBlank() || !mobile.matches(Regex("\\+?[0-9]{10,15}")) ||
      !email.matches(Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) ||
      cnic.isNotEmpty() && !cnic.matches(Regex("[0-9]{13}"))) return null
    return editable.copy(
      ownerName = name, mobileNumber = mobile, email = email,
      cnicLastFour = cnic.takeLast(4), identityLocked = true
    )
  }
}
