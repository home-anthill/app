package eu.homeanthill.api.model

data class ControllerCommand(
  val commandId: String,
  val status: String,
  val expiresAt: Long,
  val message: String,
)
